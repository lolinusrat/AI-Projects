# Self-Hosted LLM Benchmark — Apple Silicon

Enterprise evaluation of **self-hosted LLM inference** on Apple Silicon, in two
phases: first *which local models* to run, then *which serving engine* to run
them on. Both phases use the same measurement discipline (streaming TTFT,
latency, throughput, memory, GPU) against *Project Synapse* prompts.

![Enterprise AI Platform](diagrams/enterprise_architecture.png)

> A production AI platform serves both cloud-hosted and self-hosted models behind
> a **Model Gateway**. This repo evaluates the **self-hosted branch** on Apple
> Silicon — the foundation for later gateway routing and production decisions.

---

## Two documents, one engineering journey

The work is deliberately split into two self-contained reports rather than one
25–30 page document. Each answers a different question and builds on the last.

| | Phase 1 — Baseline | Phase 2 — Serving |
|---|---|---|
| **Document** | [`01_Enterprise_Local_LLM_Benchmark_Ollama`](docs/01_Enterprise_Local_LLM_Benchmark_Ollama.pdf) | [`02_Enterprise_Local_LLM_Serving_Benchmark_MLX_vs_Ollama`](docs/02_Enterprise_Local_LLM_Serving_Benchmark_MLX_vs_Ollama.pdf) |
| **Question** | *Can you run and evaluate local LLMs?* | *How would you choose an inference engine?* |
| **Focus** | Compare Llama 3.1, Qwen 2.5, Mistral on Ollama | Compare inference engines (MLX vs Ollama); serving architecture |
| **Metrics** | TTFT, latency, throughput, memory, GPU | + concurrency, cold start, production recommendations |
| **Engine** | Ollama | MLX (`mlx_lm.server`) vs Ollama |

```
 Phase 1                         Phase 2
 ───────                         ───────
 Models                          Inference engine
   │                                │
 Llama · Qwen · Mistral          MLX  ·  Ollama
   │                                │
 Benchmark                        Concurrency
   │                                │
 Understand local inference       Serving architecture
                                    │
                                  Production recommendations
```

---

## Key result (Phase 2)

Mainline **vLLM does not run on the Apple GPU** (CPU-only, FP16, source build),
so Phase 2 benchmarks **MLX** — Apple's Metal-native, OpenAI-compatible engine —
as the vLLM-class option, against Ollama on identical int4 models and an
identical harness.

- **Single stream:** MLX ~27 tok/s vs Ollama ~25 tok/s; both sub-second TTFT.
- **Concurrency (the decider):** MLX's batched server scales throughput **~4×**
  (26 → 103 tok/s) from 1→8 in-flight while keeping TTFT ~0.45 s. Ollama
  (default `OLLAMA_NUM_PARALLEL=1`) **serializes** — throughput stays flat
  (~24 tok/s) and TTFT balloons to **~37 s** at 8 concurrent.

Full tables, methodology, and production recommendations are in
[`docs/report.md`](docs/report.md) and the Phase 2 PDF.

---

## Repository layout

```
self-hosted-llm-benchmark/
├── README.md
├── requirements.txt          # MLX stack; explains why vLLM is absent on macOS
├── docs/                      # the two reports (PDF + DOCX) + markdown
│   ├── 01_Enterprise_Local_LLM_Benchmark_Ollama.pdf / .docx
│   ├── 02_Enterprise_Local_LLM_Serving_Benchmark_MLX_vs_Ollama.pdf / .docx
│   └── report.md
├── results/                  # raw benchmark output
│   ├── results.json
│   └── concurrency_results.json
├── scripts/                  # the benchmark harness
│   ├── benchmark.py          # TTFT, latency, tok/s, memory, GPU, cold start
│   ├── concurrency_test.py   # 1/2/4/8 in-flight; latency + throughput
│   ├── bench_common.py       # shared OpenAI-compatible streaming client
│   ├── make_report.py        # results.json -> report.md
│   └── build_docx.py         # results.json -> Phase 2 .docx (with diagrams)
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
- [ ] Quantized model comparison
- [ ] Model Gateway integration
- [ ] Enterprise evaluation framework

## Limitations

- Live GPU-utilisation % needs `sudo powermetrics` (password-gated) — not collected; GPU *memory* is reported instead, execution-on-GPU confirmed for both engines.
- Single machine (Apple M5 / 24 GB), 3 reps — indicative, not a statistical population.
