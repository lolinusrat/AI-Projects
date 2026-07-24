#!/usr/bin/env python3
"""Phase 4 — NVIDIA L4 + vLLM benchmark (methodology frozen to match Phase 2).

Runs ONE model at a time against a vLLM OpenAI-compatible server and records the
SAME metrics, prompts, token limits, warm-up, and concurrency levels used in the
Apple-Silicon Phase 2 benchmark, so results are directly comparable.

  Latency phase:      3 Synapse prompts x 3 reps after 1 warm-up, max_tokens=512
  Concurrency phase:  prompt P3, levels [1,2,4,8], max_tokens=256
  Common:             temperature=0, streaming (SSE), max-model-len 4096 (server)
  Decode tok/s      = output_tokens / (total - ttft)   (decode only, as Phase 2)
  End-to-end tok/s  = output_tokens / total

FROZEN METHODOLOGY — do not "optimize for NVIDIA". The prompts, token limits,
temperature, warm-up, rep counts, and concurrency levels are copied from Phase 2
(bench_common.py / concurrency_test.py).

DEVIATIONS FROM PHASE 2 (unavoidable, platform-specific, documented per the brief):
  1. GPU telemetry: Apple used process RSS + MLX Metal peak / `ollama ps`; here we
     sample `nvidia-smi` (memory.used, utilization.gpu, power.draw, temperature.gpu).
     Different sources because the platforms expose different counters — the timing
     metrics (TTFT, latency, tok/s) are computed identically.
  2. Transport: Phase 2 used sync urllib + threads; here async httpx (per the brief).
     The measurement DEFINITIONS are unchanged (wall-clock TTFT from first content
     token; total to last token; usage.completion_tokens for token counts).
  3. Concurrency reps: Phase 2 measured ONE batch per level; here we measure 3
     batches/level and report per-batch rows (batch=1 remains directly comparable).
     Justified: noise reduction, applied identically across levels.
  4. Cold start -> logged as "first deployment readiness time": container start ->
     /v1/models healthy, INCLUDING uncached model download on first use (the vLLM
     image itself is pre-pulled in setup_vllm.sh, so image download is excluded).
     Written as a `deployment_readiness` row with the weights cache state. Separately,
     the `cold` phase row here is the first *inference* request (vLLM CUDA-graph
     warm-up) — not the same thing as deployment readiness.

Usage (run once per model, after its vLLM container is healthy):
  python benchmark.py --model-name qwen-vllm --model-label Qwen2.5-7B \
      --csv benchmark_qwen25_7b.csv --gpu "NVIDIA L4" [--cold-start-s 42.1]

Deps: pip install httpx    (plus Python 3.9+ stdlib)
"""
import argparse, asyncio, csv, json, os, subprocess, threading, time, datetime
import httpx

# ----------------------------- FROZEN CONFIG (Phase 2) -----------------------------
PROMPTS = {
    "P1": "Explain Project Synapse architecture.",
    "P2": "Summarize Project Synapse in five bullet points.",
    "P3": "Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning.",
}
TEMPERATURE = 0.0
MAX_TOKENS_LATENCY = 512
MAX_TOKENS_CONC = 256
LATENCY_REPS = 3
CONC_LEVELS = [1, 2, 4, 8]      # Phase 2 concurrency levels
CONC_BATCHES = 3                # batches per level (deviation #3, documented)
CONC_PROMPT = "P3"
RETRIES = 3

CSV_FIELDS = ["timestamp", "platform", "gpu", "model", "phase", "prompt_id",
              "concurrency", "batch", "request_number", "ttft_s", "total_latency_s",
              "output_tokens", "decode_tps", "e2e_tps", "gpu_mem_used_mb",
              "gpu_util_pct", "power_w", "temp_c", "success", "error"]


# ------------------------------- GPU sampler (nvidia-smi) -------------------------------
class GpuSampler(threading.Thread):
    """Poll nvidia-smi; expose peak mem/util/power/temp since last reset()."""
    Q = "memory.used,utilization.gpu,power.draw,temperature.gpu"
    def __init__(self, interval=0.25):
        super().__init__(daemon=True)
        self.interval = interval
        self._stopped = False
        self.available = self._probe()
        self.peak = dict(mem=0.0, util=0.0, power=0.0, temp=0.0)
    def _probe(self):
        try:
            subprocess.run(["nvidia-smi"], capture_output=True, check=True)
            return True
        except Exception:
            return False
    def _sample(self):
        out = subprocess.run(
            ["nvidia-smi", f"--query-gpu={self.Q}", "--format=csv,noheader,nounits"],
            capture_output=True, text=True).stdout.strip().splitlines()
        if not out:
            return None
        mem, util, power, temp = [x.strip() for x in out[0].split(",")]
        return float(mem), float(util), float(power), float(temp)
    def reset(self):
        self.peak = dict(mem=0.0, util=0.0, power=0.0, temp=0.0)
    def run(self):
        if not self.available:
            return
        while not self._stopped:
            s = self._sample()
            if s:
                self.peak["mem"] = max(self.peak["mem"], s[0])
                self.peak["util"] = max(self.peak["util"], s[1])
                self.peak["power"] = max(self.peak["power"], s[2])
                self.peak["temp"] = max(self.peak["temp"], s[3])
            time.sleep(self.interval)
    def stop(self):
        self._stopped = True


# ------------------------------- one streaming request -------------------------------
async def stream_chat(client, model, prompt, max_tokens):
    """One streaming chat completion with retry. Returns a metrics dict."""
    body = {
        "model": model,
        "messages": [{"role": "user", "content": prompt}],
        "max_tokens": max_tokens, "temperature": TEMPERATURE,
        "stream": True, "stream_options": {"include_usage": True},
    }
    last_err = None
    for attempt in range(1, RETRIES + 1):
        try:
            start = time.perf_counter()
            ttft = None
            n_content = 0
            usage_out = None
            async with client.stream("POST", "/v1/chat/completions", json=body,
                                     timeout=300) as resp:
                resp.raise_for_status()
                async for line in resp.aiter_lines():
                    if not line.startswith("data:"):
                        continue
                    data = line[5:].strip()
                    if data == "[DONE]":
                        break
                    obj = json.loads(data)
                    if obj.get("usage"):
                        usage_out = obj["usage"].get("completion_tokens")
                    ch = obj.get("choices") or []
                    if ch and (ch[0].get("delta", {}).get("content")):
                        if ttft is None:
                            ttft = time.perf_counter() - start
                        n_content += 1
            total = time.perf_counter() - start
            out_tokens = usage_out if usage_out else n_content
            gen = max(total - (ttft or 0), 1e-9)
            return {"ttft": ttft, "total": total, "out_tokens": out_tokens,
                    "decode_tps": out_tokens / gen, "e2e_tps": out_tokens / max(total, 1e-9),
                    "success": True, "error": ""}
        except Exception as e:  # noqa: BLE001
            last_err = f"{type(e).__name__}: {e}"
            await asyncio.sleep(1.5 * attempt)
    return {"ttft": None, "total": None, "out_tokens": 0, "decode_tps": 0.0,
            "e2e_tps": 0.0, "success": False, "error": last_err}


# ------------------------------- CSV row helper -------------------------------
def make_row(args, phase, prompt_id, concurrency, batch, req_no, m, gpu_peak):
    return {
        "timestamp": datetime.datetime.now().isoformat(timespec="seconds"),
        "platform": args.platform, "gpu": args.gpu, "model": args.model_label,
        "phase": phase, "prompt_id": prompt_id, "concurrency": concurrency,
        "batch": batch, "request_number": req_no,
        "ttft_s": None if m["ttft"] is None else round(m["ttft"], 4),
        "total_latency_s": None if m["total"] is None else round(m["total"], 4),
        "output_tokens": m["out_tokens"],
        "decode_tps": round(m["decode_tps"], 2), "e2e_tps": round(m["e2e_tps"], 2),
        "gpu_mem_used_mb": round(gpu_peak["mem"]) if gpu_peak else None,
        "gpu_util_pct": round(gpu_peak["util"]) if gpu_peak else None,
        "power_w": round(gpu_peak["power"], 1) if gpu_peak else None,
        "temp_c": round(gpu_peak["temp"]) if gpu_peak else None,
        "success": m["success"], "error": m["error"],
    }


async def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-url", default="http://localhost:8000")
    ap.add_argument("--model-name", required=True, help="served-model-name in vLLM")
    ap.add_argument("--model-label", required=True, help="human label for CSV")
    ap.add_argument("--csv", required=True, help="per-model CSV path")
    ap.add_argument("--combined", default="combined_results.csv")
    ap.add_argument("--gpu", default="NVIDIA L4")
    ap.add_argument("--platform", default="NVIDIA L4 vLLM")
    ap.add_argument("--cold-start-s", type=float, default=None,
                    help="First deployment readiness time (s): container start -> /v1/models "
                         "healthy, incl. uncached model download on first use (logged).")
    ap.add_argument("--cached", default="unknown",
                    help="were the model weights already cached before deploy? yes/no/unknown")
    args = ap.parse_args()

    rows = []
    sampler = GpuSampler(); sampler.start()
    if not sampler.available:
        print("WARNING: nvidia-smi not found — GPU columns will be blank. "
              "(This script is meant to run on the L4 instance.)")

    def gpeek():
        return dict(sampler.peak) if sampler.available else None

    async with httpx.AsyncClient(base_url=args.base_url) as client:
        print(f"\n=== {args.model_label} ({args.model_name}) on {args.platform} ===")

        # --- cold: first inference request (vLLM CUDA-graph warm-up) ---
        sampler.reset()
        m = await stream_chat(client, args.model_name, PROMPTS["P1"], MAX_TOKENS_LATENCY)
        rows.append(make_row(args, "cold", "P1", 1, 0, 0, m, gpeek()))
        print(f"  cold first-request: ttft={m['ttft']} total={m['total']} ok={m['success']}")

        # --- warm-up (not counted in stats, but logged) ---
        await stream_chat(client, args.model_name, PROMPTS["P1"], MAX_TOKENS_LATENCY)

        # --- LATENCY: 3 prompts x 3 reps, max_tokens=512, concurrency=1 ---
        print("  latency phase (3 prompts x 3 reps, max_tokens=512)")
        for pid, prompt in PROMPTS.items():
            for rep in range(1, LATENCY_REPS + 1):
                sampler.reset()
                m = await stream_chat(client, args.model_name, prompt, MAX_TOKENS_LATENCY)
                rows.append(make_row(args, "latency", pid, 1, rep, rep, m, gpeek()))
                print(f"    {pid} rep{rep}: ttft={m['ttft']} total={m['total']} "
                      f"tok={m['out_tokens']} decode_tps={m['decode_tps']:.1f}")

        # --- warm-up before concurrency ---
        await stream_chat(client, args.model_name, PROMPTS[CONC_PROMPT], MAX_TOKENS_CONC)

        # --- CONCURRENCY: levels [1,2,4,8], prompt P3, max_tokens=256 ---
        print("  concurrency phase (levels 1/2/4/8, max_tokens=256)")
        for level in CONC_LEVELS:
            for batch in range(1, CONC_BATCHES + 1):
                sampler.reset()
                t0 = time.perf_counter()
                results = await asyncio.gather(*[
                    stream_chat(client, args.model_name, PROMPTS[CONC_PROMPT], MAX_TOKENS_CONC)
                    for _ in range(level)])
                wall = time.perf_counter() - t0
                peak = gpeek()
                for i, m in enumerate(results):
                    rows.append(make_row(args, "concurrency", CONC_PROMPT, level, batch, i, m, peak))
                agg = sum(r["out_tokens"] for r in results) / max(wall, 1e-9)
                oks = sum(r["success"] for r in results)
                print(f"    C={level} batch{batch}: wall={wall:.2f}s agg_tps={agg:.1f} ok={oks}/{level}")

    sampler.stop()

    # attach optional runbook cold-start to a summary row's field via a note row
    if args.cold_start_s is not None:
        note = {k: "" for k in CSV_FIELDS}
        note.update({"platform": args.platform, "gpu": args.gpu, "model": args.model_label,
                     "phase": "deployment_readiness", "prompt_id": f"cached={args.cached}",
                     "total_latency_s": args.cold_start_s,
                     "timestamp": datetime.datetime.now().isoformat(timespec="seconds"),
                     "success": True})
        rows.append(note)

    # write per-model CSV
    with open(args.csv, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=CSV_FIELDS); w.writeheader(); w.writerows(rows)
    # append to combined
    new = not os.path.exists(args.combined)
    with open(args.combined, "a", newline="") as f:
        w = csv.DictWriter(f, fieldnames=CSV_FIELDS)
        if new:
            w.writeheader()
        w.writerows(rows)
    print(f"\nWrote {args.csv} ({len(rows)} rows) and appended to {args.combined}")


if __name__ == "__main__":
    asyncio.run(main())
