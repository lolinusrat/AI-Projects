# Enterprise Self-Hosted LLM Benchmark — Apple Silicon & NVIDIA

Enterprise evaluation of **self-hosted LLM inference**, in four phases: *which local
models* to run, *which serving engine* to run them on, *which quantization* to run
them at, and *how Apple Silicon compares to an NVIDIA GPU* running vLLM. All phases
share one measurement discipline (streaming TTFT, latency, throughput, memory, GPU)
against *Project Synapse* prompts.

![Enterprise AI Platform](diagrams/enterprise_architecture.png)

> A production AI platform serves both cloud-hosted and self-hosted models behind
> a **Model Gateway**. This repo evaluates the **self-hosted branch** on Apple
> Silicon — the foundation for later gateway routing and production decisions.

---

## Four documents, one engineering journey

The work is deliberately split into four self-contained reports rather than one
long document. Each answers a different question and builds on the last.

| Phase | Document | Question it answers | Focus |
|---|---|---|---|
| **1 — Baseline** | [`01_…_Ollama`](docs/01_Enterprise_Local_LLM_Benchmark_Ollama.pdf) | *Can you run and evaluate local LLMs?* | Llama 3.1 · Qwen 2.5 · Mistral on Ollama — TTFT, latency, throughput, memory, GPU |
| **2 — Serving** | [`02_…_MLX_vs_Ollama`](docs/02_Enterprise_Local_LLM_Serving_Benchmark_MLX_vs_Ollama.pdf) | *How would you choose an inference engine?* | MLX vs Ollama; concurrency, cold start, serving architecture |
| **3 — Quantization** | [`03_…_Quantization`](docs/03_Enterprise_LLM_Quantization_Benchmark.pdf) | *Which quantization to run at?* | Llama-3.1-8B at bf16 vs INT8 vs INT4 — performance/accuracy trade-off |
| **4 — Platform** | [`04_…_Apple_vs_NVIDIA_L4_vLLM`](docs/04_Enterprise_AI_Inference_Platform_Benchmark_Apple_Silicon_vs_NVIDIA_L4_vLLM.pdf) | *Apple Silicon or an NVIDIA GPU?* | MLX/Ollama (Apple, int4) vs vLLM (NVIDIA L4, fp16) — trade-offs & measured metrics |

```
 Phase 1                Phase 2               Phase 3                Phase 4
 ───────                ───────               ───────                ───────
 Models                 Inference engine      Quantization           Platform
   │                      │                     │                      │
 Llama·Qwen·Mistral     MLX · Ollama          bf16·INT8·INT4         Apple vs NVIDIA L4
   │                      │                     │                      │
 Benchmark              Concurrency           Perplexity·agreement    vLLM · batching
   │                      │                     │                      │
 Understand inference   Serving architecture  Perf/accuracy           Enterprise fit
```

---

## Key results

**Phase 2 — engine (serving).** Mainline **vLLM does not run on the Apple GPU**
(CPU-only, FP16, source build), so Phase 2 benchmarks **MLX** — Apple's
Metal-native, OpenAI-compatible engine — against Ollama on identical int4 models.

- **Single stream:** MLX ~27 tok/s vs Ollama ~25 tok/s; both sub-second TTFT.
- **Concurrency (the decider):** MLX's batched server scales throughput **~4×**
  (26 → 103 tok/s) from 1→8 in-flight while keeping TTFT ~0.45 s. Ollama
  (default `OLLAMA_NUM_PARALLEL=1`) **serializes** — throughput flat (~24 tok/s),
  TTFT balloons to **~37 s** at 8 concurrent.

**Phase 3 — quantization (Llama-3.1-8B).** The classic size/speed/accuracy trade-off:

| Precision | Weights | Throughput | Perplexity | Next-token agreement vs bf16 |
|---|---|---|---|---|
| bf16 | 16.1 GB | 7.7 tok/s | 48.3 | — (reference) |
| INT8 | 8.5 GB | 15.3 tok/s | 48.0 | **98%** (near-lossless) |
| INT4 | 4.5 GB | 27.5 tok/s | 51.5 | **80%** |

INT4 is ~3.5× smaller and fastest for a modest quality cost; INT8 is near-lossless
at half the memory. Full tables and the GGUF / Q4 / Q5 / Q8 explainer are in the
Phase 2/3 reports ([`docs/report.md`](docs/report.md), [`docs/quant_report.md`](docs/quant_report.md)).

**Phase 4 — platform (Apple vs NVIDIA L4).** Measured on a real Brev L4 (vLLM 0.25.1,
fp16). *Precision differs by platform: Apple int4 vs L4 fp16 — see doc 04.*

- **Single stream:** Apple int4 leads (MLX ~27.7 tok/s) vs L4 fp16 ~17.8 tok/s — decode
  is bandwidth-bound and fp16 moves ~4× the bytes of int4.
- **Concurrency (the datacenter win):** vLLM continuous batching scales aggregate
  throughput **~7.6×** (17.8 → ~135 tok/s) from 1→8 in-flight while holding TTFT ~0.15 s.
- **Deployment readiness:** L4 vLLM ~271 s uncached / ~192 s cached vs Apple ~2–8 s —
  heavier deploy, higher throughput ceiling. *(Llama-3.1 L4 run pending gated-repo access.)*

---

## Repository layout

```
self-hosted-llm-benchmark/
├── README.md
├── requirements.txt          # MLX stack; explains why vLLM is absent on macOS
├── docs/                      # the three reports (PDF + DOCX) + markdown
│   ├── 01_Enterprise_Local_LLM_Benchmark_Ollama.pdf / .docx
│   ├── 02_Enterprise_Local_LLM_Serving_Benchmark_MLX_vs_Ollama.pdf / .docx
│   ├── 03_Enterprise_LLM_Quantization_Benchmark.pdf / .docx
│   ├── report.md              # Phase 2 markdown
│   └── quant_report.md        # Phase 3 markdown
├── results/                  # raw benchmark output
│   ├── results.json           # Phase 2 latency
│   ├── concurrency_results.json
│   └── quant_results.json     # Phase 3 quantization
├── scripts/                  # the benchmark harness
│   ├── benchmark.py          # P2: TTFT, latency, tok/s, memory, GPU, cold start
│   ├── concurrency_test.py   # P2: 1/2/4/8 in-flight; latency + throughput
│   ├── bench_common.py       # shared OpenAI-compatible streaming client
│   ├── make_report.py / build_docx.py     # P2 report + docx
│   ├── quant_benchmark.py    # P3: bf16/INT8/INT4 — TTFT, tok/s, memory, perplexity, agreement
│   └── quant_content.py / quant_make_report.py / quant_build_docx.py  # P3 report + docx
└── diagrams/
    ├── architecture.svg / .png            # MLX serving stack
    └── enterprise_architecture.svg / .png # where this fits (Model Gateway)
```

---

## Why MLX and not vLLM

| Option | Metal GPU? | Quantization | Verdict on Apple Silicon |
|---|---|---|---|
| Mainline vLLM (macOS) | ❌ CPU only | FP16 / FP32 | Source build; 8B≈16 GB on CPU; ~10–50× slower — not comparable |
| vllm-metal (community) | ⚠️ via MLX | int4 | Unofficial; wraps MLX anyway |
| **MLX / `mlx-lm`** ✅ | ✅ Metal | int4 | Apple's official path; OpenAI server; matches Ollama int4+GPU |

vLLM's PagedAttention / continuous-batching kernels are CUDA-only. Comparing
CPU-FP16 vLLM to GPU-int4 Ollama would compare two different machines, so MLX is
the honest apples-to-apples substitute (same int4 weights, same Metal GPU, same
API). `vLLM on CUDA` is the right tool on NVIDIA hardware — see Future Work.

## Reproduce

Requires **macOS on Apple Silicon** (M1–M5). Ollama is never modified — it is a
standalone daemon reached over its own `/v1` endpoint.

```bash
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt

# int4 models matching the Ollama trio
hf download mlx-community/Meta-Llama-3.1-8B-Instruct-4bit
hf download mlx-community/Qwen2.5-7B-Instruct-4bit
hf download mlx-community/Mistral-7B-Instruct-v0.3-4bit

# launch the OpenAI-compatible MLX server (Metal GPU) and verify
mlx_lm.server --model mlx-community/Meta-Llama-3.1-8B-Instruct-4bit --port 8081 &
curl -s http://127.0.0.1:8081/v1/models | python3 -m json.tool

# run the benchmarks (scripts resolve results/ and diagrams/ automatically)
python scripts/benchmark.py            # -> results/results.json
python scripts/concurrency_test.py     # -> results/concurrency_results.json
python scripts/make_report.py          # -> docs/report.md
```

## Methodology (shared by both phases)

- **3 reps** per prompt after a **warm-up**; **streaming (SSE)** so TTFT is measured, not inferred.
- **max_tokens = 512**, **temperature = 0** → equal, bounded work across engines.
- **Decode tok/s** = `out_tokens / (total − ttft)` (decode-only, matching Ollama's `eval_count/eval_duration`).
- **Memory** = peak process RSS (0.25 s sampling); **GPU memory** = MLX Metal peak; Ollama `100% GPU` via `ollama ps`.
- Same three prompts, verbatim; a **performance** test — answer quality is not evaluated.

## Future Work

- [ ] NVIDIA GPU benchmark
- [ ] vLLM CUDA benchmark
- [ ] Multi-node serving
- [ ] LoRA adapters
- [x] Quantized model comparison — **done (Phase 3)**: bf16 vs INT8 vs INT4
- [ ] Model Gateway integration
- [ ] Enterprise evaluation framework

## Limitations

- Live GPU-utilisation % needs `sudo powermetrics` (password-gated) — not collected; GPU *memory* is reported instead, execution-on-GPU confirmed for both engines.
- Single machine (Apple M5 / 24 GB), 3 reps — indicative, not a statistical population.
