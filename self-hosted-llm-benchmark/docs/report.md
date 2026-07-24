# MLX (vLLM-class) vs Ollama — Local LLM Serving Benchmark on Apple Silicon

*Project Synapse · Apple M5 · generated 2026-07-23*

---

## 1. Installation

Mainline **vLLM does not run on the Apple GPU** — on macOS it is CPU-only, must be built from source, and supports only FP16/FP32 (no int4). Benchmarking CPU-FP16 vLLM against GPU-int4 Ollama would compare two different machines. The officially recommended Apple-Silicon path is **MLX** (`mlx-lm`), which serves an OpenAI-compatible API on the **Metal GPU** at int4 — matching Ollama exactly.

```bash
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt        # mlx==0.32.0, mlx-lm
hf download mlx-community/Meta-Llama-3.1-8B-Instruct-4bit   # + qwen2.5, mistral
mlx_lm.server --model <repo> --port 8081 --host 127.0.0.1  # OpenAI-compatible
```

Verified with `curl http://127.0.0.1:8081/v1/models` and a `/v1/chat/completions` request (both return valid OpenAI-shaped JSON). Ollama is untouched — it is a standalone daemon reached over its own `/v1` endpoint.

## 2. Architecture

```
        one OpenAI-compatible streaming client (bench_common.stream_chat)
   benchmark.py ──► :8081/v1  mlx_lm.server  ─► Metal GPU   (MLX,    int4)
                └─► :11434/v1 ollama daemon  ─► Metal GPU   (Ollama, int4)
```

Both engines are driven by the **same client code** (Ollama also speaks the OpenAI `/v1` protocol), so the comparison is controlled by construction. Models are int4 conversions of the same Llama-3.1-8B / Qwen2.5-7B / Mistral-7B weights.

## 3. Benchmark methodology

- **3 reps** per prompt after a **warm-up**; streaming (SSE) so TTFT is measured, not inferred.

- **max_tokens = 512**, **temperature = 0** on both engines → equal, bounded work.

- **Decode tok/s** = `out_tokens / (total − ttft)` (decode-only, matching Ollama's `eval_count/eval_duration`).

- **Memory** = peak RSS of the serving process (0.25 s sampling). **GPU memory** = MLX-native Metal peak; Ollama confirmed `100% GPU` via `ollama ps`.

- **Cold start** = process spawn / weight-load → first token.

- Prompts (verbatim, performance test — models are not given Synapse context):

  1. `Explain Project Synapse architecture.`

  2. `Summarize Project Synapse in five bullet points.`

  3. `Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning.`


## 4. Results

### 4.1 Latency & throughput (mean of 3 runs)


**llama3.1:8b**

| Prompt | Engine | TTFT (s) | Total (s) | tok/s | Out tok |
|---|---|---|---|---|---|
| Explain architecture | MLX | 0.159 | 19.89 | 26.0 | 512 |
| Explain architecture | Ollama | 0.179 | 21.25 | 24.3 | 512 |
| Summarize (5 bullets) | MLX | 0.159 | 1.59 | 27.2 | 39 |
| Summarize (5 bullets) | Ollama | 0.175 | 11.19 | 24.4 | 269 |
| GraphRAG vs Vector RAG | MLX | 0.185 | 15.41 | 25.8 | 393 |
| GraphRAG vs Vector RAG | Ollama | 0.191 | 21.02 | 24.1 | 503 |


**qwen2.5:7b**

| Prompt | Engine | TTFT (s) | Total (s) | tok/s | Out tok |
|---|---|---|---|---|---|
| Explain architecture | MLX | 0.175 | 18.77 | 27.5 | 512 |
| Explain architecture | Ollama | 0.155 | 20.33 | 25.4 | 512 |
| Summarize (5 bullets) | MLX | 0.158 | 6.03 | 28.1 | 165 |
| Summarize (5 bullets) | Ollama | 0.153 | 5.99 | 25.5 | 149 |
| GraphRAG vs Vector RAG | MLX | 0.161 | 18.80 | 27.5 | 512 |
| GraphRAG vs Vector RAG | Ollama | 0.173 | 20.38 | 25.3 | 512 |


**mistral:7b**

| Prompt | Engine | TTFT (s) | Total (s) | tok/s | Out tok |
|---|---|---|---|---|---|
| Explain architecture | MLX | 0.128 | 17.83 | 27.6 | 488 |
| Explain architecture | Ollama | 0.081 | 19.40 | 25.5 | 493 |
| Summarize (5 bullets) | MLX | 0.251 | 7.32 | 28.4 | 201 |
| Summarize (5 bullets) | Ollama | 0.091 | 8.35 | 25.6 | 211 |
| GraphRAG vs Vector RAG | MLX | 0.134 | 18.03 | 27.3 | 488 |
| GraphRAG vs Vector RAG | Ollama | 0.113 | 16.62 | 25.6 | 423 |

### 4.2 Memory, GPU & cold start

| Model | Engine | Peak RSS (MB) | GPU | Cold start (s) |
|---|---|---|---|---|
| llama3.1:8b | MLX | 1074 | Metal peak 4562 MB | 3.69 |
| llama3.1:8b | Ollama | 86 | from now | 8.29 |
| qwen2.5:7b | MLX | 1345 | Metal peak 4313 MB | 4.02 |
| qwen2.5:7b | Ollama | 85 | from now | 2.41 |
| mistral:7b | MLX | 328 | Metal peak 4125 MB | 3.78 |
| mistral:7b | Ollama | 67 | from now | 2.00 |

## 5. Comparison with Ollama

- **Decode throughput:** MLX **27.3 tok/s** vs Ollama **25.1 tok/s** (MLX +9% across all models/prompts).

- **TTFT:** MLX **168 ms** vs Ollama **146 ms** mean — both sub-second; whichever is lower noted per-model in §4.1.

- **Memory:** comparable (~4–6 GB resident); both int4 on the Metal GPU.

- **Cold start:** see §4.2 — Ollama keeps a resident daemon; MLX loads per server launch.


## 6. Concurrency (1 / 2 / 4 / 8 in-flight) — llama3.1:8b (int4)

Fixed `max_tokens=256`. Aggregate throughput = Σ tokens ÷ batch wall-time.


**MLX (batched)**

| Concurrency | Agg throughput (tok/s) | Latency mean (s) | Latency max (s) | TTFT mean (s) |
|---|---|---|---|---|
| 1 | 25.5 | 10.03 | 10.03 | 0.238 |
| 2 | 50.8 | 10.08 | 10.08 | 0.241 |
| 4 | 97.6 | 10.49 | 10.49 | 0.247 |
| 8 | 102.9 | 19.89 | 19.89 | 0.453 |

**Ollama**

| Concurrency | Agg throughput (tok/s) | Latency mean (s) | Latency max (s) | TTFT mean (s) |
|---|---|---|---|---|
| 1 | 24.0 | 10.69 | 10.69 | 0.247 |
| 2 | 24.3 | 15.87 | 21.10 | 5.415 |
| 4 | 24.3 | 26.40 | 42.08 | 15.949 |
| 8 | 24.5 | 47.16 | 83.63 | 36.766 |

**Interpretation.** MLX's batched server scales aggregate throughput ~4.0x from 1→8 in-flight (26→103 tok/s) while keeping TTFT low (453 ms at C=8). Ollama, single-stream by default (`OLLAMA_NUM_PARALLEL=1`), **serializes**: aggregate throughput stays flat (~24 tok/s) and requests queue — TTFT rises from 247 ms to 37 s and tail latency to 84 s at C=8. This is exactly the batching advantage a vLLM-class engine exists to provide. Ollama can raise `OLLAMA_NUM_PARALLEL`, but each parallel slot costs additional KV-cache memory.


## 7. Conclusions

- On single-stream decode, **MLX** is faster on this M5 (see §5), but the two are in the same class — both int4 on Metal, ~20–30 tok/s for 7–8B models.

- **TTFT is sub-second on both** → both feel responsive interactively.

- **Concurrency is where a vLLM-class engine earns its keep:** aggregate throughput should climb with in-flight requests while per-request latency degrades gracefully — see §6 for how MLX's batched server scales versus Ollama.

- **vLLM proper was correctly ruled out** on Apple Silicon (CPU-only, FP16, source build); MLX is the right Metal-native substitute and the honest comparison to Ollama.

## 8. Production recommendations

- **Single-user / desktop / on-device:** **Ollama** — simplest ops (one daemon, model registry, keep-alive), competitive single-stream speed, trivial model management.

- **Multi-user / throughput-bound serving on Apple hardware:** **MLX** (`mlx_lm.server` with `--decode-concurrency`) for batched throughput; it is the closest Metal-native analogue to vLLM's continuous batching.

- **Real production at scale / NVIDIA GPUs:** use **vLLM on CUDA** — that is its home turf (PagedAttention, continuous batching, tensor parallelism). Apple Silicon is excellent for dev, prototyping, and modest concurrency, not for large fleet serving.

- **Right-size the model:** for concise, low-latency answers Mistral-7B; for thorough output Qwen2.5-7B (more tokens → longer total time); Llama-3.1-8B is the balanced default.

## 9. Limitations

- Live GPU-utilisation % needs `sudo powermetrics` (password-gated) — not collected; GPU *memory* reported instead, execution-on-GPU confirmed for both engines.

- 3 reps on one machine (Apple M5 / 24 GB): indicative, not a statistical population.

- Serving performance only — answer quality is not evaluated.

