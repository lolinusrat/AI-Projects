# Phase 4 — NVIDIA L4 + vLLM Benchmark

Extends the Apple-Silicon series (Phases 1–3) to a cloud **NVIDIA L4 (24 GB)** GPU
running **vLLM**, so the same three models can be compared **Apple vs NVIDIA**.
Feeds document **04 — Enterprise AI Inference Platform Benchmark: Apple Silicon
(MLX & Ollama) vs NVIDIA L4 GPU (vLLM)**.

> **Methodology is frozen to Phase 2** — same prompts, token limits, warm-up,
> concurrency levels, temperature, and metric definitions — so results are
> scientifically comparable. Platform-specific deviations (GPU telemetry source,
> async transport, per-level batches) are documented in `benchmark.py`.

## Models (served sequentially, one at a time)

| key | HF model | served-name | CSV | gated? |
|---|---|---|---|---|
| `qwen`    | `Qwen/Qwen2.5-7B-Instruct`              | `qwen25-vllm`   | `benchmark_qwen25_7b.csv`  | no |
| `llama`   | `meta-llama/Meta-Llama-3.1-8B-Instruct` | `llama31-vllm`  | `benchmark_llama31_8b.csv` | **yes** |
| `mistral` | `mistralai/Mistral-7B-Instruct-v0.3`    | `mistral7b-vllm`| `benchmark_mistral7b.csv`  | **yes** |

Gated models need a Hugging Face token: `export HF_TOKEN=hf_xxxxx` (after accepting
their licenses). `qwen` is ungated — start with it.

## Files

| file | purpose |
|---|---|
| `setup_vllm.sh`   | verify env (nvidia-smi, docker+GPU), install `httpx`, save `*_info` files |
| `run_vllm.sh`     | deploy vLLM for a model → wait healthy → benchmark → tear down container |
| `benchmark.py`    | frozen Phase 2 harness (TTFT, latency, tok/s, GPU mem/util/power/temp) |
| `requirements.txt`| client dep (`httpx`) — **not** the repo-root MLX requirements |
| `RUNBOOK.md`      | the same steps as manual copy-paste commands |

## Quick start (on the Brev L4 terminal)

```bash
# fetch this folder
git clone --depth 1 -b eval-harness-triage-optimization \
  https://github.com/lolinusrat/AI-Projects.git
cd AI-Projects/self-hosted-llm-benchmark/phase4-nvidia-l4
chmod +x setup_vllm.sh run_vllm.sh

# 1) verify env + install deps  (writes nvidia_smi.txt, system_info.txt, docker_version.txt)
./setup_vllm.sh

# 2) benchmark — ungated first, then gated (needs HF_TOKEN)
cd ~/vllm-benchmark
./run_vllm.sh qwen
export HF_TOKEN=hf_xxxxx
./run_vllm.sh llama mistral
# (or just: ./run_vllm.sh    to attempt all three in order)
```

Each `run_vllm.sh <model>` deploys with the frozen config
(`--dtype auto --max-model-len 4096 --gpu-memory-utilization 0.80`, port 8000),
waits until `/v1/models` is healthy, records cold-start seconds, runs the
benchmark, and removes the container before the next model.

## Methodology (identical to Phase 2)

- Prompts: the 3 *Project Synapse* prompts (P1 explain / P2 summarize / P3 reasoning).
- `temperature=0`, streaming (SSE), `max-model-len 4096`.
- **Latency:** 3 prompts × 3 reps after 1 warm-up, `max_tokens=512`.
- **Concurrency:** prompt P3, levels **1/2/4/8**, `max_tokens=256`.
- Decode tok/s `= output_tokens / (total − ttft)`; end-to-end tok/s `= output_tokens / total`.
- GPU mem/util/power/temp sampled from `nvidia-smi` during each measured window.

## Outputs → send these back

`nvidia_smi.txt`, `system_info.txt`, `docker_version.txt`, `vllm_version.txt`,
`benchmark_llama31_8b.csv`, `benchmark_qwen25_7b.csv`, `benchmark_mistral7b.csv`,
`combined_results.csv`.

These measured results are combined with the existing Apple-Silicon (MLX + Ollama)
numbers to produce the doc-04 whitepaper (`.docx` + `.pdf`). **Only measured values
are used — nothing is fabricated.**

## Constraints (per the brief)

No TensorRT, no Triton, no quantization, no multi-GPU, one model at a time. Stop
the container between models; the VM is torn down only after doc 04 is approved.
