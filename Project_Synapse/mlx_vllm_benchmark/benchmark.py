#!/usr/bin/env python3
"""Latency/throughput benchmark: MLX (mlx-lm) vs Ollama, identical harness.

Measures, per model per prompt (3 reps after a warm-up):
  - Time-To-First-Token (TTFT)      - wall clock to first streamed token
  - Total completion time           - wall clock to last token
  - Decode throughput (tokens/sec)  - out_tokens / (total - ttft)
  - Memory usage                    - peak RSS of the serving process(es)
  - GPU usage                       - Metal peak memory via MLX API (MLX only);
                                      GPU/CPU split via `ollama ps` (Ollama)
  - Cold start                      - process spawn / model-load -> first token

Why both engines run here: Ollama also exposes an OpenAI-compatible /v1 endpoint,
so the SAME client (bench_common.stream_chat) drives both -> a controlled compare.

Usage:
  python benchmark.py                # both engines, all 3 models
  python benchmark.py --engine mlx   # MLX only
  python benchmark.py --models llama3.1:8b
"""
import argparse, json, os, signal, subprocess, sys, time
import urllib.request
import mlx.core as mx
from bench_common import (PROMPTS, MAX_TOKENS, stream_chat, MemSampler,
                          get_rss_mb, ollama_pids, wait_http_ok)

REPS = 3
MLX_PORT = 8081
MLX_BASE = f"http://127.0.0.1:{MLX_PORT}/v1"
OLLAMA_BASE = "http://localhost:11434/v1"

# Friendly name -> (mlx repo, ollama tag). Friendly names match the Ollama run.
MODELS = {
    "llama3.1:8b": ("mlx-community/Meta-Llama-3.1-8B-Instruct-4bit", "llama3.1:8b"),
    "qwen2.5:7b":  ("mlx-community/Qwen2.5-7B-Instruct-4bit",        "qwen2.5:7b"),
    "mistral:7b":  ("mlx-community/Mistral-7B-Instruct-v0.3-4bit",   "mistral:7b"),
}


def peak_mb():
    """MLX Metal peak memory in MB (API moved across versions)."""
    for fn in ("get_peak_memory", ):
        if hasattr(mx, fn):
            return getattr(mx, fn)() / 1e6
    if hasattr(mx, "metal") and hasattr(mx.metal, "get_peak_memory"):
        return mx.metal.get_peak_memory() / 1e6
    return None


def reset_peak():
    for fn in ("reset_peak_memory",):
        if hasattr(mx, fn):
            getattr(mx, fn)(); return
    if hasattr(mx, "metal") and hasattr(mx.metal, "reset_peak_memory"):
        mx.metal.reset_peak_memory()


# ---------------- MLX server lifecycle ----------------
def free_port(port):
    """Kill anything already bound to `port` (e.g. a leaked server from a crash)."""
    subprocess.run(["bash", "-c", f"lsof -ti tcp:{port} | xargs kill -9 2>/dev/null"],
                   capture_output=True)
    time.sleep(0.5)


def launch_mlx(repo):
    """Spawn mlx_lm.server; return (proc, t_spawn, server_ready_s).

    NOTE: /v1/models responds as soon as the HTTP server is up, but mlx_lm loads
    the weights lazily on the first *completion*. So server_ready is only the
    HTTP-up time; true cold start (weights -> first token) is measured by the
    first real request in bench_mlx().
    """
    free_port(MLX_PORT)  # defensive: clear any leaked server before binding
    t0 = time.perf_counter()
    proc = subprocess.Popen(
        ["mlx_lm.server", "--model", repo, "--port", str(MLX_PORT),
         "--host", "127.0.0.1", "--log-level", "WARNING"],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
        preexec_fn=os.setsid)
    ready = wait_http_ok(f"{MLX_BASE}/models", timeout_s=180)
    return proc, t0, (ready if ready is not None else None)


def kill_mlx(proc):
    try:
        os.killpg(os.getpgid(proc.pid), signal.SIGTERM)
        proc.wait(timeout=20)
    except Exception:
        try: proc.kill()
        except Exception: pass
    free_port(MLX_PORT)  # ensure the port is actually released
    time.sleep(2)


# ---------------- Ollama cold start ----------------
def ollama_cold_start(tag):
    """Unload model, then time spawn+load to first token of a tiny request."""
    subprocess.run(["ollama", "stop", tag], capture_output=True)
    time.sleep(1)
    t0 = time.perf_counter()
    r = stream_chat(OLLAMA_BASE, tag, "hi", max_tokens=1)
    return time.perf_counter() - t0  # includes model load + first token


# ---------------- per-engine benchmark ----------------
def bench_prompts(base, model, pids_fn, skip_warmup=False):
    """Warm-up, then REPS x each prompt with memory sampling. Returns task dict."""
    if not skip_warmup:
        stream_chat(base, model, "Warm up.", max_tokens=8)  # warm-up (not recorded)
    tasks = {}
    sampler = MemSampler(pids_fn); sampler.start()
    for pkey, prompt in PROMPTS.items():
        reps = [stream_chat(base, model, prompt) for _ in range(REPS)]
        agg = lambda k: [r[k] for r in reps]
        tasks[pkey] = {
            "prompt": prompt,
            "ttft_mean": sum(agg("ttft")) / REPS, "ttft_min": min(agg("ttft")), "ttft_max": max(agg("ttft")),
            "total_mean": sum(agg("total")) / REPS, "total_min": min(agg("total")), "total_max": max(agg("total")),
            "decode_tps_mean": sum(agg("decode_tps")) / REPS,
            "out_tokens_mean": sum(agg("out_tokens")) / REPS,
            "words_mean": sum(agg("words")) / REPS,
            "sample": reps[0]["sample"],
        }
        print(f"    {pkey}: ttft={agg('ttft')} total={[round(x,2) for x in agg('total')]} "
              f"tok/s={agg('decode_tps')[0]:.1f}")
    peak = sampler.peak; sampler.stop()
    return tasks, peak


def bench_mlx(friendly, repo):
    print(f"\n=== MLX  {friendly}  ({repo}) ===")
    proc, t_spawn, ready = launch_mlx(repo)
    try:
        if ready is None:
            print("  !! server failed to start"); return None
        # First real request forces the lazy weight-load; time spawn -> first token.
        stream_chat(MLX_BASE, repo, "Warm up.", max_tokens=8)
        cold = (time.perf_counter() - t_spawn)  # spawn + http-up + weight-load + first token
        print(f"  http-up: {ready:.2f}s | cold start (spawn->first token): {cold:.2f}s  pid={proc.pid}")
        tasks, peak_rss = bench_prompts(MLX_BASE, repo, lambda: [proc.pid], skip_warmup=True)
        return {"engine": "MLX", "repo": repo, "cold_start_s": cold, "http_up_s": ready,
                "peak_rss_mb": peak_rss, "tasks": tasks}
    finally:
        kill_mlx(proc)  # always release the server + port, even on exception


def bench_ollama(friendly, tag):
    print(f"\n=== Ollama  {friendly}  ({tag}) ===")
    cold = ollama_cold_start(tag)
    print(f"  cold start (load->first token): {cold:.2f}s")
    tasks, peak_rss = bench_prompts(OLLAMA_BASE, tag, ollama_pids)
    # GPU split from ollama ps
    ps = subprocess.run(["ollama", "ps"], capture_output=True, text=True).stdout
    proc_split = next((l.split()[-2] + " " + l.split()[-1]
                       for l in ps.splitlines() if tag.split(":")[0] in l), "?")
    return {"engine": "Ollama", "tag": tag, "cold_start_s": cold,
            "peak_rss_mb": peak_rss, "processor": proc_split, "tasks": tasks}


def mlx_gpu_memory(repo):
    """Precise Metal GPU memory: load in-process, generate, read peak."""
    from mlx_lm import load, generate
    reset_peak()
    model, tok = load(repo)
    generate(model, tok, prompt="Explain Project Synapse architecture.",
             max_tokens=64, verbose=False)
    pk = peak_mb()
    del model, tok
    if hasattr(mx, "clear_cache"): mx.clear_cache()
    return pk


def main():
    try: sys.stdout.reconfigure(line_buffering=True)  # flush progress when backgrounded
    except Exception: pass
    ap = argparse.ArgumentParser()
    ap.add_argument("--engine", choices=["mlx", "ollama", "both"], default="both")
    ap.add_argument("--models", nargs="*", default=list(MODELS.keys()))
    ap.add_argument("--out", default="results.json")
    args = ap.parse_args()

    env = {
        "hardware": "Apple M5, 10-core GPU, 24GB unified memory, Metal 4",
        "mlx_version": mx.__version__,
        "max_tokens": MAX_TOKENS, "reps": REPS,
        "prompts": PROMPTS,
        "note": "Both engines int4, Metal GPU. Identical OpenAI-compatible harness.",
    }
    results = {"env": env, "mlx": {}, "ollama": {}}

    for friendly in args.models:
        repo, tag = MODELS[friendly]
        if args.engine in ("mlx", "both"):
            r = bench_mlx(friendly, repo)
            if r:
                try:
                    r["gpu_metal_peak_mb"] = mlx_gpu_memory(repo)
                    print(f"  MLX Metal peak memory: {r['gpu_metal_peak_mb']:.0f} MB")
                except Exception as e:
                    r["gpu_metal_peak_mb"] = None
                    print(f"  (gpu mem probe skipped: {e})")
                results["mlx"][friendly] = r
        if args.engine in ("ollama", "both"):
            results["ollama"][friendly] = bench_ollama(friendly, tag)

    with open(args.out, "w") as f:
        json.dump(results, f, indent=2)
    print(f"\nWrote {args.out}")


if __name__ == "__main__":
    main()
