# MLX vs Ollama — Local LLM Serving Benchmark (Apple Silicon)

Benchmarks a **Metal-native, OpenAI-compatible inference server on Apple Silicon (MLX)**
and compares it head-to-head with **Ollama**, using an identical measurement
harness and the same three prompts about *Project Synapse*.

> **TL;DR on vLLM:** mainline **vLLM does not run on the Apple GPU**. On macOS it
> is CPU-only, must be built from source, and supports only FP16/FP32 (no int4).
> The officially recommended high-performance Apple-Silicon path is **MLX**
> (Apple's own ML framework), which ships an OpenAI-compatible server
> (`mlx_lm.server`) that uses the **Metal GPU**. This project benchmarks MLX as
> the vLLM-equivalent and explains the substitution. See
> [Why MLX and not vLLM](#1-why-mlx-and-not-vllm).

---

## Contents

- [1. Why MLX and not vLLM](#1-why-mlx-and-not-vllm)
- [2. Architecture](#2-architecture)
- [3. Installation](#3-installation)
- [4. Running the server + curl verification](#4-running-the-server--curl-verification)
- [5. Benchmark methodology](#5-benchmark-methodology)
- [6. How to run](#6-how-to-run)
- [7. Files](#7-files)
- [8. Results & report](#8-results--report)
- [9. Limitations](#9-limitations)

---

## 1. Why MLX and not vLLM

The task was "benchmark vLLM on Apple Silicon." After confirming the current
state of support, that is **not the right tool on this hardware**, and forcing it
would produce a misleading comparison. The reasoning:

| Option | GPU (Metal)? | Quantization | Install | Verdict on M-series |
|---|---|---|---|---|
| **Mainline vLLM** (macOS) | ❌ CPU-only | FP16 / FP32 only | Build from source (XCode, Clang ≥15) | 8B in FP16 ≈ 16 GB, on CPU — ~10–50× slower; **not comparable to Ollama** |
| `vllm-metal` (community) | ⚠️ via MLX | int4 | Unofficial fork | Wraps MLX anyway; not upstream-supported |
| **MLX / `mlx-lm`** ✅ | ✅ Metal GPU | int4 (and more) | `pip install mlx-lm` | Apple's official path; OpenAI-compatible server; **matches Ollama's int4+GPU** |

vLLM's design (PagedAttention, continuous batching) targets **NVIDIA CUDA**. Its
kernels have no Metal implementation, so on a Mac it falls back to a portable CPU
backend. Benchmarking CPU-FP16 vLLM against GPU-int4 Ollama would compare two
different machines, not two serving engines.

**MLX is the honest apples-to-apples choice:** same quantization (int4), same
compute device (Metal GPU), same API surface (OpenAI `/v1/chat/completions`).
Where MLX's batched serving stands in for vLLM's continuous batching, that is
called out explicitly.

## 2. Architecture

```
                 identical OpenAI-compatible client (bench_common.stream_chat, SSE)
                 ┌───────────────────────────────────────────────────────────┐
                 │                                                             │
   benchmark.py ─┤  http://127.0.0.1:8081/v1   mlx_lm.server  ──► Metal GPU   │  (MLX, int4)
                 │  http://localhost:11434/v1  ollama daemon  ──► Metal GPU   │  (Ollama, int4)
                 └───────────────────────────────────────────────────────────┘
concurrency_test.py ─► same two endpoints at 1/2/4/8 in-flight requests
```

- **One client, two servers.** Because Ollama *also* exposes an OpenAI-compatible
  `/v1` endpoint, the exact same streaming client measures both engines. The
  comparison is therefore controlled by construction — no per-engine code paths
  in the measurement.
- **MLX server** is launched per model by `benchmark.py` (so cold-start is
  measured cleanly and only one model is resident at a time).
- **Models** are int4 MLX conversions matching the Ollama trio:
  `Meta-Llama-3.1-8B-Instruct-4bit`, `Qwen2.5-7B-Instruct-4bit`,
  `Mistral-7B-Instruct-v0.3-4bit`.

## 3. Installation

Requires **macOS on Apple Silicon** (M1–M5). Isolated from any existing Ollama /
Python setup — Ollama is a standalone daemon and is never modified.

```bash
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt

# Pre-download the int4 models (keeps network time out of cold-start numbers)
hf download mlx-community/Meta-Llama-3.1-8B-Instruct-4bit
hf download mlx-community/Qwen2.5-7B-Instruct-4bit
hf download mlx-community/Mistral-7B-Instruct-v0.3-4bit
```

## 4. Running the server + curl verification

```bash
# Launch the OpenAI-compatible MLX server (Metal GPU)
mlx_lm.server --model mlx-community/Meta-Llama-3.1-8B-Instruct-4bit \
              --port 8081 --host 127.0.0.1

# Verify it (in another shell)
curl -s http://127.0.0.1:8081/v1/models | python3 -m json.tool

curl -s http://127.0.0.1:8081/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{"model":"mlx-community/Meta-Llama-3.1-8B-Instruct-4bit",
       "messages":[{"role":"user","content":"Say hello in 5 words."}],
       "max_tokens":32,"temperature":0}'
```

## 5. Benchmark methodology

**Metrics** (per model, per prompt, mean of 3 reps after a warm-up):

| Metric | Definition |
|---|---|
| **TTFT** | wall-clock from request send → first streamed content token |
| **Total completion time** | wall-clock from send → last token |
| **Decode throughput (tok/s)** | `output_tokens / (total − ttft)` — decode only, matching Ollama's `eval_count/eval_duration` |
| **Memory** | peak RSS of the serving process(es), sampled every 0.25 s |
| **GPU memory** | MLX-native Metal peak (`mx.get_peak_memory()`); Ollama GPU/CPU split from `ollama ps` |
| **Cold start** | process spawn / model-load → first token of the first request |

**Controls for a fair comparison:**

- **Same prompts**, verbatim (see below), as user messages, no injected context.
- **`max_tokens = 512`** fixed on both engines → equal work, bounded runtime.
- **`temperature = 0`** → deterministic-ish decoding.
- **int4 + Metal GPU** on both engines.
- **Warm-up request** before timed reps → excludes one-off kernel compilation.
- **Streaming** on both → TTFT is a real measurement, not inferred.

**Prompts:**

1. `Explain Project Synapse architecture.`
2. `Summarize Project Synapse in five bullet points.`
3. `Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning.`

> These measure **serving performance**, not answer quality — the models are not
> given Synapse context, so outputs are illustrative. Speed/throughput/memory are
> what's under test.

**Concurrency** (`concurrency_test.py`): C ∈ {1,2,4,8} identical in-flight
requests (`max_tokens=256`), reporting aggregate throughput
(`Σ tokens / batch wall-time`), per-request latency (mean/p50/max), and TTFT
under load. The MLX server is launched with `--decode-concurrency 8
--prompt-concurrency 8` to enable batched decode (the MLX analogue of vLLM
continuous batching).

## 6. How to run

```bash
source .venv/bin/activate
python benchmark.py            # both engines, 3 models  -> results.json
python concurrency_test.py     # both engines, llama3.1  -> concurrency_results.json
python make_report.py          # -> report.md  (+ the .docx is built separately)
```

Flags: `python benchmark.py --engine mlx --models llama3.1:8b`.

## 7. Files

| File | Purpose |
|---|---|
| `benchmark.py` | Latency/throughput/memory/cold-start benchmark, both engines |
| `concurrency_test.py` | 1/2/4/8 concurrency sweep, latency + aggregate throughput |
| `bench_common.py` | Shared OpenAI-compatible streaming client + samplers |
| `make_report.py` | Renders `report.md` from the JSON results |
| `requirements.txt` | MLX stack (pinned); explains why vLLM is absent |
| `results.json` | Raw latency benchmark results |
| `concurrency_results.json` | Raw concurrency results |
| `report.md` | Full written report (methodology, results, comparison, recommendations) |

## 8. Results & report

See **[report.md](report.md)** for the full write-up: methodology, per-model
tables, MLX-vs-Ollama comparison, concurrency scaling, conclusions, and
production recommendations. Raw numbers live in `results.json` /
`concurrency_results.json`.

## 9. Limitations

- **Live GPU-utilisation %** (per-core Metal busy time) requires
  `sudo powermetrics`, which needs a password; it was not collected. GPU
  *memory* is reported instead (MLX-native peak), and both engines are confirmed
  to execute on the Metal GPU (Ollama via `ollama ps` → `100% GPU`; MLX by
  design).
- **Single machine, single run set** (3 reps): figures are indicative of this
  Apple M5 / 24 GB configuration, not a population.
- **Answer quality is not evaluated** — this is a serving-performance benchmark.
