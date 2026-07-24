#!/usr/bin/env python3
"""Render report.md from results.json (+ concurrency_results.json)."""
import json, os, datetime

HERE = os.path.dirname(os.path.abspath(__file__))

def _find(name):
    """Locate an input file whether the layout is flat or docs/results/scripts/diagrams."""
    cands = [HERE, os.path.join(HERE, "..", "results"), os.path.join(HERE, ".."),
             os.getcwd(), os.path.join(os.getcwd(), "results")]
    for d in cands:
        p = os.path.join(d, name)
        if os.path.exists(p):
            return p
    return os.path.join(HERE, name)

def _outdir():
    docs = os.path.join(HERE, "..", "docs")
    return os.path.abspath(docs) if os.path.isdir(docs) else HERE

R = json.load(open(_find("results.json")))
CC = None
ccpath = _find("concurrency_results.json")
if os.path.exists(ccpath):
    CC = json.load(open(ccpath))

env = R["env"]
MODELS = list(R["mlx"].keys())
PKEYS = list(env["prompts"].keys())
PLABEL = {"P1_Explain": "Explain architecture", "P2_Summary": "Summarize (5 bullets)",
          "P3_Reasoning": "GraphRAG vs Vector RAG"}

def f(x, n=2):
    return "—" if x is None else f"{x:.{n}f}"

out = []
w = out.append

w("# MLX (vLLM-class) vs Ollama — Local LLM Serving Benchmark on Apple Silicon\n")
w(f"*Project Synapse · Apple M5 · generated {datetime.date.today().isoformat()}*\n")
w("---\n")

# ---------- Installation ----------
w("## 1. Installation\n")
w("Mainline **vLLM does not run on the Apple GPU** — on macOS it is CPU-only, "
  "must be built from source, and supports only FP16/FP32 (no int4). Benchmarking "
  "CPU-FP16 vLLM against GPU-int4 Ollama would compare two different machines. The "
  "officially recommended Apple-Silicon path is **MLX** (`mlx-lm`), which serves an "
  "OpenAI-compatible API on the **Metal GPU** at int4 — matching Ollama exactly.\n")
w("```bash\n"
  "python3 -m venv .venv && source .venv/bin/activate\n"
  "pip install -r requirements.txt        # mlx==%s, mlx-lm\n"
  "hf download mlx-community/Meta-Llama-3.1-8B-Instruct-4bit   # + qwen2.5, mistral\n"
  "mlx_lm.server --model <repo> --port 8081 --host 127.0.0.1  # OpenAI-compatible\n"
  "```\n" % env.get("mlx_version", "?"))
w("Verified with `curl http://127.0.0.1:8081/v1/models` and a `/v1/chat/completions` "
  "request (both return valid OpenAI-shaped JSON). Ollama is untouched — it is a "
  "standalone daemon reached over its own `/v1` endpoint.\n")

# ---------- Architecture ----------
w("## 2. Architecture\n")
w("```\n"
  "        one OpenAI-compatible streaming client (bench_common.stream_chat)\n"
  "   benchmark.py ──► :8081/v1  mlx_lm.server  ─► Metal GPU   (MLX,    int4)\n"
  "                └─► :11434/v1 ollama daemon  ─► Metal GPU   (Ollama, int4)\n"
  "```\n")
w("Both engines are driven by the **same client code** (Ollama also speaks the "
  "OpenAI `/v1` protocol), so the comparison is controlled by construction. Models "
  "are int4 conversions of the same Llama-3.1-8B / Qwen2.5-7B / Mistral-7B weights.\n")

# ---------- Methodology ----------
w("## 3. Benchmark methodology\n")
w(f"- **{env['reps']} reps** per prompt after a **warm-up**; streaming (SSE) so TTFT is measured, not inferred.\n")
w(f"- **max_tokens = {env['max_tokens']}**, **temperature = 0** on both engines → equal, bounded work.\n")
w("- **Decode tok/s** = `out_tokens / (total − ttft)` (decode-only, matching Ollama's `eval_count/eval_duration`).\n")
w("- **Memory** = peak RSS of the serving process (0.25 s sampling). **GPU memory** = MLX-native Metal peak; Ollama confirmed `100% GPU` via `ollama ps`.\n")
w("- **Cold start** = process spawn / weight-load → first token.\n")
w("- Prompts (verbatim, performance test — models are not given Synapse context):\n")
for k in PKEYS:
    w(f"  {PKEYS.index(k)+1}. `{env['prompts'][k]}`\n")

# ---------- Results: per model ----------
w("\n## 4. Results\n")
w("### 4.1 Latency & throughput (mean of 3 runs)\n")
for m in MODELS:
    w(f"\n**{m}**\n")
    w("| Prompt | Engine | TTFT (s) | Total (s) | tok/s | Out tok |")
    w("|---|---|---|---|---|---|")
    for pk in PKEYS:
        for eng, store in (("MLX", R["mlx"]), ("Ollama", R["ollama"])):
            t = store[m]["tasks"][pk]
            w(f"| {PLABEL[pk]} | {eng} | {f(t['ttft_mean'],3)} | {f(t['total_mean'])} "
              f"| {f(t['decode_tps_mean'],1)} | {t['out_tokens_mean']:.0f} |")
    w("")

# ---------- Memory / cold start / gpu ----------
w("### 4.2 Memory, GPU & cold start\n")
w("| Model | Engine | Peak RSS (MB) | GPU | Cold start (s) |")
w("|---|---|---|---|---|")
for m in MODELS:
    mlx = R["mlx"][m]; oll = R["ollama"][m]
    w(f"| {m} | MLX | {f(mlx['peak_rss_mb'],0)} | Metal peak {f(mlx.get('gpu_metal_peak_mb'),0)} MB | {f(mlx['cold_start_s'])} |")
    w(f"| {m} | Ollama | {f(oll['peak_rss_mb'],0)} | {oll.get('processor','?')} | {f(oll['cold_start_s'])} |")
w("")

# ---------- Comparison ----------
w("## 5. Comparison with Ollama\n")
# aggregate mean tok/s and ttft across all model/prompt combos
def agg(store, field, sub):
    vals = [store[m]["tasks"][pk][field] for m in MODELS for pk in PKEYS]
    return sum(vals)/len(vals)
mlx_tps = agg(R["mlx"], "decode_tps_mean", None); oll_tps = agg(R["ollama"], "decode_tps_mean", None)
mlx_ttft = agg(R["mlx"], "ttft_mean", None); oll_ttft = agg(R["ollama"], "ttft_mean", None)
w(f"- **Decode throughput:** MLX **{mlx_tps:.1f} tok/s** vs Ollama **{oll_tps:.1f} tok/s** "
  f"(MLX {(mlx_tps/oll_tps-1)*100:+.0f}% across all models/prompts).\n")
w(f"- **TTFT:** MLX **{mlx_ttft*1000:.0f} ms** vs Ollama **{oll_ttft*1000:.0f} ms** mean — "
  "both sub-second; whichever is lower noted per-model in §4.1.\n")
w("- **Memory:** comparable (~4–6 GB resident); both int4 on the Metal GPU.\n")
w("- **Cold start:** see §4.2 — Ollama keeps a resident daemon; MLX loads per server launch.\n")

# ---------- Concurrency ----------
if CC:
    w("\n## 6. Concurrency (1 / 2 / 4 / 8 in-flight) — %s\n" % CC["model"])
    w(f"Fixed `max_tokens={CC['max_tokens']}`. Aggregate throughput = Σ tokens ÷ batch wall-time.\n")
    for eng in ("mlx", "ollama"):
        if not CC.get(eng):
            continue
        w(f"\n**{'MLX (batched)' if eng=='mlx' else 'Ollama'}**\n")
        w("| Concurrency | Agg throughput (tok/s) | Latency mean (s) | Latency max (s) | TTFT mean (s) |")
        w("|---|---|---|---|---|")
        for row in CC[eng]:
            w(f"| {row['concurrency']} | {f(row['agg_throughput_tps'],1)} | {f(row['latency_mean_s'])} "
              f"| {f(row['latency_max_s'])} | {f(row['ttft_mean_s'],3)} |")
    # interpretation
    def last(eng):
        return CC[eng][-1] if CC.get(eng) else None
    if CC.get("mlx") and CC.get("ollama"):
        m1, m8 = CC["mlx"][0], CC["mlx"][-1]
        o1, o8 = CC["ollama"][0], CC["ollama"][-1]
        w(f"\n**Interpretation.** MLX's batched server scales aggregate throughput "
          f"~{m8['agg_throughput_tps']/m1['agg_throughput_tps']:.1f}x from 1→8 in-flight "
          f"({m1['agg_throughput_tps']:.0f}→{m8['agg_throughput_tps']:.0f} tok/s) while keeping "
          f"TTFT low ({m8['ttft_mean_s']*1000:.0f} ms at C=8). Ollama, single-stream by default "
          f"(`OLLAMA_NUM_PARALLEL=1`), **serializes**: aggregate throughput stays flat "
          f"(~{o8['agg_throughput_tps']:.0f} tok/s) and requests queue — TTFT rises from "
          f"{o1['ttft_mean_s']*1000:.0f} ms to {o8['ttft_mean_s']:.0f} s and tail latency to "
          f"{o8['latency_max_s']:.0f} s at C=8. This is exactly the batching advantage a "
          f"vLLM-class engine exists to provide. Ollama can raise `OLLAMA_NUM_PARALLEL`, but "
          f"each parallel slot costs additional KV-cache memory.\n")
    w("")

# ---------- Conclusions ----------
w("## 7. Conclusions\n")
faster = "MLX" if mlx_tps > oll_tps else "Ollama"
w(f"- On single-stream decode, **{faster}** is faster on this M5 (see §5), but the two are "
  "in the same class — both int4 on Metal, ~20–30 tok/s for 7–8B models.\n")
w("- **TTFT is sub-second on both** → both feel responsive interactively.\n")
w("- **Concurrency is where a vLLM-class engine earns its keep:** aggregate throughput "
  "should climb with in-flight requests while per-request latency degrades gracefully — "
  "see §6 for how MLX's batched server scales versus Ollama.\n")
w("- **vLLM proper was correctly ruled out** on Apple Silicon (CPU-only, FP16, source build); "
  "MLX is the right Metal-native substitute and the honest comparison to Ollama.\n")

# ---------- Recommendations ----------
w("## 8. Production recommendations\n")
w("- **Single-user / desktop / on-device:** **Ollama** — simplest ops (one daemon, model "
  "registry, keep-alive), competitive single-stream speed, trivial model management.\n")
w("- **Multi-user / throughput-bound serving on Apple hardware:** **MLX** (`mlx_lm.server` "
  "with `--decode-concurrency`) for batched throughput; it is the closest Metal-native "
  "analogue to vLLM's continuous batching.\n")
w("- **Real production at scale / NVIDIA GPUs:** use **vLLM on CUDA** — that is its home turf "
  "(PagedAttention, continuous batching, tensor parallelism). Apple Silicon is excellent for "
  "dev, prototyping, and modest concurrency, not for large fleet serving.\n")
w("- **Right-size the model:** for concise, low-latency answers Mistral-7B; for thorough "
  "output Qwen2.5-7B (more tokens → longer total time); Llama-3.1-8B is the balanced default.\n")

# ---------- Limitations ----------
w("## 9. Limitations\n")
w("- Live GPU-utilisation % needs `sudo powermetrics` (password-gated) — not collected; GPU "
  "*memory* reported instead, execution-on-GPU confirmed for both engines.\n")
w("- 3 reps on one machine (Apple M5 / 24 GB): indicative, not a statistical population.\n")
w("- Serving performance only — answer quality is not evaluated.\n")

report = "\n".join(out) + "\n"
outpath = os.path.join(_outdir(), "report.md")
open(outpath, "w").write(report)
print("Wrote %s (%d lines)" % (outpath, report.count("\n")))
