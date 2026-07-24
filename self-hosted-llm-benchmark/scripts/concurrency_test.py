#!/usr/bin/env python3
"""Concurrency benchmark: how latency & throughput scale at 1/2/4/8 in-flight
requests, for MLX (mlx_lm.server, batched) vs Ollama.

Why this matters: single-stream latency (benchmark.py) is only half the story.
A serving engine's real value is aggregate throughput under load. vLLM's headline
feature is continuous batching; MLX's server supports batched decode via
--decode-concurrency / --prompt-concurrency. This test drives C identical
requests concurrently and reports:

  - aggregate throughput  = sum(output_tokens) / wall_time_of_the_batch
  - per-request latency    (mean / p50 / max)  - does each user wait longer?
  - mean TTFT              - responsiveness under load

Representative model: llama3.1:8b-equivalent (concurrency scaling is an engine
property, largely independent of which same-size model is loaded). max_tokens is
fixed so each request does equal work.

Usage:  python concurrency_test.py
"""
import argparse, json, os, signal, statistics, subprocess, time
from concurrent.futures import ThreadPoolExecutor
from bench_common import stream_chat, wait_http_ok

MLX_PORT = 8082
MLX_BASE = f"http://127.0.0.1:{MLX_PORT}/v1"
OLLAMA_BASE = "http://localhost:11434/v1"
MLX_REPO = "mlx-community/Meta-Llama-3.1-8B-Instruct-4bit"
OLLAMA_TAG = "llama3.1:8b"

LEVELS = [1, 2, 4, 8]
MAX_TOKENS = 256
PROMPT = "Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning."


def run_level(base, model, c):
    """Fire `c` identical requests concurrently; return aggregate metrics."""
    def worker(_):
        return stream_chat(base, model, PROMPT, max_tokens=MAX_TOKENS)
    t0 = time.perf_counter()
    with ThreadPoolExecutor(max_workers=c) as ex:
        reps = list(ex.map(worker, range(c)))
    wall = time.perf_counter() - t0
    lat = sorted(r["total"] for r in reps)
    ttfts = [r["ttft"] for r in reps if r["ttft"] is not None]
    out = sum(r["out_tokens"] for r in reps)
    return {
        "concurrency": c,
        "wall_s": wall,
        "agg_throughput_tps": out / wall,
        "per_req_tps_mean": statistics.mean(r["decode_tps"] for r in reps),
        "latency_mean_s": statistics.mean(lat),
        "latency_p50_s": lat[len(lat)//2],
        "latency_max_s": lat[-1],
        "ttft_mean_s": statistics.mean(ttfts) if ttfts else None,
        "total_out_tokens": out,
    }


def sweep(base, model, warmup=True):
    if warmup:
        stream_chat(base, model, "Warm up.", max_tokens=8)
    rows = []
    for c in LEVELS:
        r = run_level(base, model, c)
        rows.append(r)
        print(f"    C={c}: wall={r['wall_s']:.2f}s agg={r['agg_throughput_tps']:.1f}tok/s "
              f"lat_mean={r['latency_mean_s']:.2f}s lat_max={r['latency_max_s']:.2f}s "
              f"ttft={r['ttft_mean_s']:.3f}s")
    return rows


def free_port(port):
    subprocess.run(["bash", "-c", f"lsof -ti tcp:{port} | xargs kill -9 2>/dev/null"], capture_output=True)
    time.sleep(0.5)


def launch_mlx():
    """Launch mlx server with batching enabled (decode/prompt concurrency = 8)."""
    free_port(MLX_PORT)
    proc = subprocess.Popen(
        ["mlx_lm.server", "--model", MLX_REPO, "--port", str(MLX_PORT),
         "--host", "127.0.0.1", "--log-level", "WARNING",
         "--decode-concurrency", "8", "--prompt-concurrency", "8"],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, preexec_fn=os.setsid)
    wait_http_ok(f"{MLX_BASE}/models", timeout_s=180)
    return proc


def kill(proc):
    try:
        os.killpg(os.getpgid(proc.pid), signal.SIGTERM); proc.wait(timeout=20)
    except Exception:
        try: proc.kill()
        except Exception: pass
    free_port(MLX_PORT); time.sleep(2)


def main():
    try: import sys; sys.stdout.reconfigure(line_buffering=True)
    except Exception: pass
    ap = argparse.ArgumentParser()
    ap.add_argument("--engine", choices=["mlx", "ollama", "both"], default="both")
    ap.add_argument("--out", default="concurrency_results.json")
    args = ap.parse_args()

    results = {"levels": LEVELS, "max_tokens": MAX_TOKENS, "prompt": PROMPT,
               "model": "llama3.1:8b (int4)", "mlx": None, "ollama": None}

    if args.engine in ("mlx", "both"):
        print("=== MLX (mlx_lm.server, decode/prompt-concurrency=8) ===")
        proc = launch_mlx()
        try:
            results["mlx"] = sweep(MLX_BASE, MLX_REPO)
        finally:
            kill(proc)

    if args.engine in ("ollama", "both"):
        print("=== Ollama (OLLAMA_NUM_PARALLEL from server env) ===")
        # ensure model resident
        stream_chat(OLLAMA_BASE, OLLAMA_TAG, "hi", max_tokens=1)
        results["ollama"] = sweep(OLLAMA_BASE, OLLAMA_TAG)

    with open(args.out, "w") as f:
        json.dump(results, f, indent=2)
    print(f"\nWrote {args.out}")


if __name__ == "__main__":
    main()
