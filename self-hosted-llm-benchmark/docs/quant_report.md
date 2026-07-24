# Enterprise LLM Quantization Benchmark

**Memory, Throughput and Accuracy Trade-offs for Open-Weight LLMs**

*Meta-Llama-3.1-8B-Instruct · bf16 vs INT8 vs INT4 · Apple M5, 10-core GPU, 24GB unified memory, Metal 4 · 2026-07-24*

---

## Business Context

Quantization is the primary lever for making open-weight LLMs affordable to self-host. Fewer bits per weight means less memory, lower bandwidth per token (hence higher throughput), and the ability to fit larger models on the same hardware — but at some cost to accuracy. Choosing a quantization level is therefore a direct performance/accuracy/cost trade-off that every enterprise self-hosting decision must make. This study quantifies that trade-off for Llama-3.1-8B across bf16, INT8, and INT4 on Apple Silicon.

## 1. What is quantization?

An LLM's weights are numbers. At full precision each weight is a 16-bit bfloat16 (bf16) value — Llama-3.1's native training precision — so an 8B-parameter model needs ~16 GB just for weights.

Quantization stores each weight in fewer bits (8-bit, 4-bit, ...) with small per-group scale/offset factors. This shrinks the model on disk and in memory, and because decoding a token is memory-bandwidth-bound, smaller weights also decode faster. The cost is a small loss of numerical fidelity that can lower answer quality.

Two ecosystems dominate. MLX (Apple) uses affine int4/int8 quantization on the Metal GPU — what this benchmark measures. llama.cpp / Ollama use the GGUF file format with a family of schemes named Q4, Q5, Q8, etc. The two are directly analogous: MLX INT8 ≈ GGUF Q8_0, MLX INT4 ≈ GGUF Q4_K.

## 2. GGUF and the Q4 / Q5 / Q8 levels

The llama.cpp / Ollama world ships quantized weights in the **GGUF** format, named by bit-width. Common levels and how they map to MLX:

| Format | Bits/weight | ~Size (8B) | Quality vs full precision |
|---|---|---|---|
| bf16 / FP16 | 16 | ~16 GB | Reference (lossless) |
| Q8_0  (≈ MLX INT8) | ~8.5 | ~8.5 GB | Near-lossless; safest quantization |
| Q6_K | ~6.6 | ~6.6 GB | Effectively lossless in practice |
| Q5_K_M | ~5.5 | ~5.7 GB | Minimal, rarely noticeable loss |
| Q4_K_M  (≈ MLX INT4) | ~4.5 | ~4.9 GB | Small but measurable loss; the popular default |
| Q4_0 | ~4.5 | ~4.7 GB | Older 4-bit; slightly worse than Q4_K_M |
| Q3_K / Q2_K | ~2–3.5 | ~3–4 GB | Quality drops sharply; avoid for production |

Ollama's default `llama3.1:8b` is Q4_K_M. The '_K' schemes are 'K-quants' that spend more bits on the layers that matter most, so Q4_K_M beats the older Q4_0 at the same nominal size. Rule of thumb: Q8 ≈ lossless, Q5/Q6 ≈ negligible loss, Q4 ≈ small acceptable loss, below Q4 the loss becomes real.

## 3. Methodology

- Model: Meta-Llama-3.1-8B-Instruct, the same open-weight model at three precisions (bf16 full precision, MLX INT8, MLX INT4), all on the Apple M5 Metal GPU via MLX.
- Latency & throughput: in-process generation, warm (kernels pre-compiled), 3 prompts × 3 reps, 128 tokens each. TTFT is wall-clock to the first token; throughput is MLX's reported decode tokens/sec.
- Memory: weights footprint and peak Metal memory come from the MLX memory API; on-disk size is the downloaded model.
- Quality — two measures: (1) perplexity on a fixed passage (lower = the quantized model tracks full precision more closely); (2) next-token agreement vs the bf16 reference — at each position in the passage, does the quantized model's top-1 prediction match bf16's? This is teacher-forced (conditioned on the true prefix), so it is cascade-free: unlike free-running greedy decode, one early divergence does not poison every later token. bf16 is the reference, so its agreement is 100%.

## 4. Results

| Precision | Bits | TTFT (s) | Throughput (tok/s) | Weights (GB) | Peak mem (GB) | Perplexity ↓ | Agreement vs bf16 ↑ |
|---|---|---|---|---|---|---|---|
| bf16 | 16 | 0.489 | 7.7 | 16.06 | 16.13 | 48.25 | 100% |
| INT8 | 8 | 0.324 | 15.3 | 8.53 | 8.66 | 48.00 | 98% |
| INT4 | 4 | 0.256 | 27.5 | 4.52 | 4.69 | 51.50 | 80% |

Disk: bf16 16.1 GB · INT8 8.5 GB · INT4 4.5 GB. Perplexity and agreement on a fixed 110-token passage; agreement = share of positions where the model's top-1 next token matches bf16 (teacher-forced, cascade-free).

## 5. Trade-off analysis

- **Memory:** INT4 uses ~3.6× less weight memory than bf16 (4.5 GB vs 16.1 GB); INT8 ≈ half of bf16.
- **Throughput:** INT4 27.5 tok/s vs bf16 7.7 tok/s (~3.6× faster) — decode is memory-bandwidth-bound.
- **Quality:** perplexity 48.25 (bf16) → 48.00 (INT8) → 51.50 (INT4); agreement with bf16 98% (INT8), 80% (INT4). INT4's cost is modest but real; INT8 is near-lossless.
- **Net:** INT4 wins on memory + speed for a modest quality cost; INT8 is the near-lossless middle; bf16 buys little for inference.

## 6. Production Recommendations

- Default to INT4 / Q4_K_M for self-hosting: it is ~3.5× smaller than bf16 and the fastest to decode, for a modest and usually-acceptable quality cost — the best all-round size/speed trade-off. Validate it on your own task before committing.
- Use INT8 / Q8_0 when quality is critical or the workload is accuracy-sensitive (structured extraction, evaluation judges): near-lossless at ~half the memory of bf16.
- Reserve bf16 for reference, distillation, or fine-tuning — rarely worth it for inference serving given the memory and throughput penalty.
- Right-size to the hardware: INT4 lets an 8B model run comfortably in ~5 GB, leaving unified memory for context (KV cache) and concurrency; bf16's ~16 GB leaves little headroom on a 24 GB machine.
- Avoid sub-4-bit (Q3/Q2) for production — the perplexity cost is disproportionate.

## 7. Future Work

- [ ] Per-task accuracy eval (not just perplexity) with an LLM judge
- [ ] GGUF Q5_K_M / Q6_K coverage via Ollama for a full Q-level sweep
- [ ] Larger models (70B) where INT4 is the only way to fit on a single node
- [ ] Quantized KV-cache and its effect on long-context memory
- [ ] Speculative decoding on top of quantized models

## 8. Limitations

- Perplexity on one passage is a relative signal, not a task-accuracy benchmark; the agreement metric complements it but both measure fidelity-to-bf16, not correctness.
- Single machine (Apple M5 / 24 GB), 3 reps — indicative, not a statistical population.
- MLX affine quantization is analogous to, but not byte-identical with, GGUF K-quants; the Q-level mapping is approximate.

