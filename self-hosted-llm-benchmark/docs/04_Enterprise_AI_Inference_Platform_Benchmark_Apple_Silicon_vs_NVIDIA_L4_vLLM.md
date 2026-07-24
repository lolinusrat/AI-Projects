# Enterprise AI Inference Platform Benchmark
## Apple Silicon (MLX & Ollama) vs NVIDIA L4 GPU (vLLM)
*Version 1.0 · Author: Nusrat · 2026-07-24*

---

## 1. Executive Summary
This study benchmarks three open-weight 7–8B models across two self-hosted inference platforms using one frozen methodology: Apple Silicon (M5) with MLX and Ollama, and a cloud NVIDIA L4 GPU with vLLM. The goal is an enterprise-grade, apples-to-apples read on where each platform fits — developer workstation, AI engineering, and production serving.
Key Findings: on single-stream decode the Apple int4 runtimes lead (MLX ~27.7 tok/s) while the L4 running fp16 delivers ~17.8 tok/s — decode is memory-bandwidth-bound, and fp16 moves ~4x the bytes of int4. The picture inverts under load: vLLM's continuous batching scales aggregate throughput ~7.6x to ~135 tok/s at 8 concurrent requests while holding time-to-first-token near 0.15 s — the datacenter serving advantage. All requests succeeded; GPU utilisation was a sustained 100%.

> **Evaluation Scope.** Meta-Llama-3.1-8B-Instruct benchmarking was initiated but could not be completed because access to the gated Hugging Face repository was still pending approval at the time of testing. The deployment framework, authentication, and vLLM serving pipeline were successfully validated using Qwen2.5-7B and Mistral-7B. The Llama benchmark will be added once repository access is approved.


### Key Takeaways
- Apple Silicon (MLX) delivers the highest single-stream inference performance for local AI engineering.
- vLLM on NVIDIA L4 provides the best multi-user production serving through continuous batching.
- OpenAI-compatible APIs let applications move between MLX, Ollama and vLLM without application changes.
- Platform selection should be driven by deployment stage rather than raw tokens per second.

## 2. Business Context
Enterprises increasingly need to serve LLMs on infrastructure they control. Self-hosting addresses data privacy (no prompt/response egress), cost predictability, latency, and vendor independence. The common enabler is the OpenAI-compatible API: every runtime here (MLX, Ollama, vLLM) exposes the same /v1 contract, so applications and evaluation harnesses port across platforms without code changes. The engineering question is not 'which is fastest' in the abstract, but which platform matches each stage of the AI lifecycle — prototyping on a laptop, engineering iteration, and multi-user production serving.

## 3. Test Environment

|  | Apple Silicon | NVIDIA (cloud) |
|---|---|---|
| Hardware | Apple M5, 10-core GPU, 24 GB unified | NVIDIA L4, 23034 MiB VRAM |
| Host / OS | macOS (arm64) | Brev (GCP, Ubuntu 22.04, x86_64) |
| Runtimes | MLX (mlx-lm 0.31) · Ollama 0.32.3 | vLLM 0.25.1 (Docker) |
| Driver / CUDA | Metal 4 | Driver 595.71.05 · CUDA 13.2 |
| Container | n/a (native) | Docker 29.6.2 · vllm/vllm-openai |
| Precision | int4 | fp16 (dtype auto) |
| Serving config | OpenAI /v1, ctx 4096 | dtype auto (fp16), max-model-len 4096, gpu-memory-utilization 0.80, port 8000 |

*vLLM image digest: sha256:e4f88a835143...766089 (image label reports vLLM v0.25.1). Supporting benchmark evidence — nvidia-smi, system_info, docker/vLLM versions, image digest — is in the evidence/ directory.*

## 4. Models
Three widely-deployed open-weight instruction models, chosen for comparability with the earlier Apple-Silicon phases and for covering the mainstream 7–8B enterprise size class:
- Meta-Llama-3.1-8B-Instruct — the de-facto open baseline (gated on Hugging Face).
- Qwen2.5-7B-Instruct — strong multilingual/coding model; ungated.
- Mistral-7B-Instruct-v0.3 — efficient, concise generations; ungated.
Identical models were used on both platforms; only the serving precision differs (int4 on Apple, fp16 on the L4) — see Methodology.

## 5. Methodology
The methodology is frozen to the Apple-Silicon Phase 2 benchmark so results are scientifically comparable. Identical across platforms:
- Prompts: the same three Project Synapse prompts (P1 explain / P2 summarize / P3 reasoning).
- Latency: 3 prompts × 3 reps after a warm-up, max_tokens 512, temperature 0, streaming (SSE).
- Concurrency: prompt P3, levels 1/2/4/8, max_tokens 256; aggregate throughput = Σ tokens ÷ batch wall-time.
- Decode tok/s = output_tokens / (total − TTFT); end-to-end tok/s = output_tokens / total.
- Deployment Readiness Time: container start → /v1/models healthy, incl. uncached weight download.

> **Documented deviations (unavoidable, per platform).** (1) Precision: Apple ran int4, the L4 ran fp16 (dtype auto; no quantization this session), so single-stream tok/s is NOT precision-matched — the fair comparisons are architecture/workflow and concurrency scaling (an engine property). (2) GPU telemetry: nvidia-smi (mem/util/power/temp) on the L4 vs process RSS / Metal peak on Apple. (3) The Apple concurrency sweep used Llama-3.1; the L4 sweep used Qwen2.5 and Mistral (Llama pending access) — scaling shape is still comparable.


## 6. Benchmark Results (measured)

### 6.1  NVIDIA L4 + vLLM — single-stream latency

| Model | Prompt | TTFT (s) | Total (s) | Decode tok/s | Out tokens |
|---|---|---|---|---|---|
| Qwen2.5-7B | P1 | 0.0706 | 28.974 | 17.72 | 512 |
| Qwen2.5-7B | P2 | 0.1033 | 7.909 | 17.81 | 139 |
| Qwen2.5-7B | P3 | 0.087 | 28.988 | 17.72 | 512 |
| Mistral-7B | P1 | 0.1171 | 25.716 | 17.85 | 457 |
| Mistral-7B | P2 | 0.117 | 12.123 | 17.91 | 215 |
| Mistral-7B | P3 | 0.1189 | 24.652 | 17.85 | 438 |


### 6.2  NVIDIA L4 + vLLM — concurrency (aggregate throughput)

| Model | Concurrency | Agg tok/s | Latency mean (s) | Latency max (s) | TTFT mean (s) |
|---|---|---|---|---|---|
| Qwen2.5-7B | 1 | 17.7 | 14.49 | 14.49 | 0.07 |
| Qwen2.5-7B | 2 | 34.4 | 14.84 | 14.87 | 0.105 |
| Qwen2.5-7B | 4 | 68.6 | 14.91 | 14.93 | 0.128 |
| Qwen2.5-7B | 8 | 135.8 | 15.07 | 15.08 | 0.146 |
| Mistral-7B | 1 | 17.8 | 14.38 | 14.38 | 0.07 |
| Mistral-7B | 2 | 34.3 | 14.91 | 14.93 | 0.102 |
| Mistral-7B | 4 | 68.1 | 15.02 | 15.04 | 0.127 |
| Mistral-7B | 8 | 134.8 | 15.18 | 15.19 | 0.146 |


### 6.3  NVIDIA L4 — GPU telemetry & deployment readiness

| Model | GPU mem | GPU util | Power | Temp | Deployment readiness |
|---|---|---|---|---|---|
| Qwen2.5-7B | 18476 MB | 100% | 72.2–73.2 W | 76–80 °C | 271s (uncached) |
| Mistral-7B | 18732 MB | 100% | 72.0–73.0 W | 76–78 °C | 283s / 192s cached |

GPU memory (~18.5 GB) is dominated by vLLM's KV-cache reservation (gpu-memory-utilization 0.80 × 23 GB), not the model's minimal footprint. GPU utilisation sits at a sustained 100% during inference — this is expected and desirable: it means the benchmark fully saturated the GPU rather than leaving it idle. Power tracks the L4's 72 W cap.

### 6.4  Apple Silicon (Phase 2, int4) — for comparison

| Engine | Model | Decode tok/s | TTFT (s) | Cold start | GPU mem |
|---|---|---|---|---|---|
| MLX | llama3.1:8b | 26.3 | 0.168 | 3.7s | 4562 MB |
| MLX | qwen2.5:7b | 27.7 | 0.165 | 4.0s | 4313 MB |
| MLX | mistral:7b | 27.8 | 0.171 | 3.8s | 4125 MB |
| OLLAMA | llama3.1:8b | 24.3 | 0.182 | 8.3s | 100% GPU |
| OLLAMA | qwen2.5:7b | 25.4 | 0.16 | 2.4s | 100% GPU |
| OLLAMA | mistral:7b | 25.6 | 0.095 | 2.0s | 100% GPU |


## 7. Comparative Analysis
Following the enterprise-engineering lens, compare the operational trade-offs first, then the measured metrics.

### 7.1  Engineering trade-offs

| Dimension | Apple · MLX | Apple · Ollama | NVIDIA L4 · vLLM |
|---|---|---|---|
| Deployment workflow | pip + launch server | one command (pull & run) | Docker + HF auth + config (heaviest) |
| Operational complexity | low–medium | lowest (daemon, model registry, keep-alive) | highest, but production-grade |
| OpenAI compatibility | yes (/v1) | yes (/v1) | yes (/v1) — reference implementation |
| Batching | batched decode | serial by default (NUM_PARALLEL) | continuous batching (PagedAttention) |
| Memory model | unified, int4 ~4.5 GB | unified, int4 ~4.7 GB | dedicated VRAM; 80% pre-reserved for KV |
| Serving architecture | on-device / single user | on-device / small team | multi-user datacenter serving |
| Deployment readiness | ~3.7 s | ~2–8 s | ~271s (uncached) / 192s cached |
| Best-fit stage | AI engineering iteration | prototyping / desktop | production inference |


### 7.2  Measured performance
Single-stream decode (same models, different precision): MLX int4 ~27.7 tok/s and Ollama int4 ~25.4 tok/s lead the L4's fp16 ~17.8 tok/s. This is not the L4 being 'slow' — decode is bandwidth-bound, and fp16 weights (~14 GB) move roughly 4x the bytes of int4 (~4.5 GB). A precision-matched L4 (int4/AWQ) would be markedly faster; quantization was out of scope here.
Concurrency tells the opposite story. vLLM on the L4 scales aggregate throughput ~7.6x from 1→8 in-flight to ~135 tok/s while TTFT stays ~0.15 s. On Apple, MLX (Llama) reaches ~102.9 tok/s at C8, while Ollama serialises — throughput stays flat (~24.5 tok/s) and TTFT balloons to ~37 s. Continuous batching is exactly what makes vLLM the production-serving choice.

| Concurrency | L4 vLLM (Qwen) agg tok/s | L4 vLLM (Mistral) agg tok/s | Apple MLX (Llama) agg tok/s | Apple Ollama (Llama) agg tok/s |
|---|---|---|---|---|
| 1 | 17.7 | 17.8 | 25.5 | 24.0 |
| 2 | 34.4 | 34.3 | 50.8 | 24.3 |
| 4 | 68.6 | 68.1 | 97.6 | 24.3 |
| 8 | 135.8 | 134.8 | 102.9 | 24.5 |


## 8. Architecture Comparison
All three runtimes implement the same request path — Client → OpenAI /v1 API → inference runtime → model → GPU — behind one contract, which is what makes them interchangeable to the application layer. They differ in the runtime: MLX batched Metal kernels, Ollama's llama.cpp (serial by default), and vLLM's continuous batching with PagedAttention.

```mermaid
flowchart TD
  C[Client] --> A[OpenAI /v1 API]
  A --> R{Inference Runtime}
  R -->|MLX / Metal| M1[7-8B int4] --> G1[Apple M5 Metal GPU]
  R -->|Ollama / llama.cpp| M2[7-8B int4 GGUF] --> G2[Apple M5 Metal GPU]
  R -->|vLLM / PagedAttention| M3[7B fp16] --> G3[NVIDIA L4 GPU]
```


## 9. Enterprise Recommendations
- Developer workstation / prototyping: Apple Silicon + Ollama — one-command deploy, model registry, zero GPU ops.
- AI engineering iteration: Apple Silicon + MLX — fastest single-stream int4 on-device, OpenAI-compatible.
- Enterprise inference / production serving: NVIDIA + vLLM — continuous batching, high throughput ceiling, standard /v1 API.
- Private AI (no data egress): any of the three self-hosted stacks; choose by scale — Apple for single-user/edge, L4+vLLM for multi-user.
- Cost/latency-sensitive multi-tenant serving: L4+vLLM, because aggregate throughput — not single-stream speed — sets cost per token under load.
This benchmark demonstrates that enterprise AI platform selection should consider operational characteristics, deployment workflows and concurrency behaviour — not just single-stream inference speed. By evaluating identical workloads across multiple runtimes using a common OpenAI-compatible interface, organisations can make informed decisions about developer productivity, infrastructure utilisation and production AI serving strategies.

## 10. Limitations
- Single NVIDIA L4, single node — no multi-GPU or distributed serving.
- No TensorRT-LLM and no Triton — stock vLLM only (per scope).
- L4 ran fp16 (no quantization this session), so single-stream tok/s is not precision-matched to Apple int4.
- Llama-3.1-8B not benchmarked on the L4 (gated-repo access pending) — see Evaluation Scope.
- The concurrency sweeps used different models per platform (Apple: Llama; L4: Qwen/Mistral).
- Short benchmark duration; three reps — indicative, not a statistical population.

## 11. Future Work
- Complete the Llama-3.1-8B L4 run once Hugging Face access is approved.
- Precision-matched L4 run (int4 / AWQ / GPTQ) for a like-for-like single-stream comparison.
- Evaluate TensorRT-LLM and NVIDIA Triton Inference Server as additional production inference backends.
- Multi-GPU and multi-node serving; tensor/pipeline parallelism.
- Model Gateway with dynamic routing (cost/latency/privacy policy) across cloud + self-hosted.
- Speculative decoding and KV-cache optimisation; enterprise orchestration (autoscaling, canary).

## 12. Appendix
Docker / vLLM deployment (frozen config):
```bash
docker run -d --gpus all --ipc=host -p 8000:8000 \
  -v $HOME/.cache/huggingface:/root/.cache/huggingface -e HF_TOKEN=$HF_TOKEN \
  vllm/vllm-openai:v0.25.1 --model <hf-model> --served-model-name <name> \
  --dtype auto --max-model-len 4096 --gpu-memory-utilization 0.80
```
- GPU: NVIDIA L4 · VRAM 23034 MiB · Driver 595.71.05 · CUDA 13.2
- Docker 29.6.2 · vLLM 0.25.1 · image sha256:e4f88a835143...766089
- CSV references: results/benchmark_qwen25_7b.csv, results/benchmark_mistral7b.csv, results/combined_results.csv. Supporting benchmark evidence in evidence/.

---
*All benchmark values are measured. Apple figures from Phase 2 (int4); L4 figures from this run (fp16).*
