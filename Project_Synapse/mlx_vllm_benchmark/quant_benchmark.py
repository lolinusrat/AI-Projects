#!/usr/bin/env python3
"""Enterprise LLM Quantization Benchmark — Llama-3.1-8B at bf16 vs INT8 vs INT4.

Measures the performance/accuracy trade-off of quantization on Apple Silicon (MLX):

  - TTFT              first-token latency (in-process, warm)
  - Throughput        decode tokens/sec (MLX generation_tps)
  - Memory            weights footprint + peak Metal memory + on-disk size
  - Quality           perplexity on a fixed passage (lower = closer to full precision)
                      + token agreement vs the bf16 reference (greedy decode)

bf16 is Llama-3.1's native training precision, so it is the lossless reference.
INT8 / INT4 are MLX affine quantizations (analogous to GGUF Q8_0 / Q4_K).

Runs in-process (not via the server) because perplexity needs logits and the MLX
memory API gives an exact Metal footprint. One model resident at a time.

Usage:  python quant_benchmark.py   ->  quant_results.json
"""
import json, os, time, gc
import mlx.core as mx
from mlx_lm import load, stream_generate

MODELS = {  # label -> (repo, bits)
    "bf16": ("mlx-community/Meta-Llama-3.1-8B-Instruct-bf16", 16),
    "INT8": ("mlx-community/Meta-Llama-3.1-8B-Instruct-8bit", 8),
    "INT4": ("mlx-community/Meta-Llama-3.1-8B-Instruct-4bit", 4),
}
PROMPTS = [
    "Explain Project Synapse architecture.",
    "Summarize Project Synapse in five bullet points.",
    "Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning.",
]
REPS = 3
GEN_TOKENS = 128        # for latency/throughput

# Fixed coherent passage for perplexity (relative comparison across precisions).
PPL_TEXT = (
    "Enterprise knowledge is relational by nature but stored as disconnected prose. "
    "The questions leadership asks are multi-hop: who approved a decision, which tool it "
    "involved, and who has the skill that a campaign relied upon. Classic retrieval finds "
    "the most similar chunks of text, yet it misses the connective tissue between them and "
    "offers no way to verify whether the answer was actually grounded in the source. A graph "
    "retrieval system instead walks explicit relationships, so an answer can be traced along "
    "the exact path of entities and edges that produced it, which makes the result auditable."
)

def _reset_peak():
    for fn in ("reset_peak_memory",):
        if hasattr(mx, fn):
            getattr(mx, fn)(); return
    if hasattr(mx, "metal") and hasattr(mx.metal, "reset_peak_memory"):
        mx.metal.reset_peak_memory()

def _active_gb():
    for fn in ("get_active_memory",):
        if hasattr(mx, fn):
            return getattr(mx, fn)() / 1e9
    return mx.metal.get_active_memory() / 1e9 if hasattr(mx, "metal") else 0.0

def disk_gb(repo):
    d = os.path.expanduser("~/.cache/huggingface/hub/models--" + repo.replace("/", "--"))
    tot = 0
    for root, _, files in os.walk(d):
        for f in files:
            fp = os.path.join(root, f)
            if not os.path.islink(fp) and os.path.exists(fp):
                tot += os.path.getsize(fp)
    return tot / 1e9

def perplexity_and_preds(model, ids):
    """Perplexity on a fixed passage + the model's argmax next-token predictions.

    `ids` are pre-tokenized ONCE and shared across all precisions: the quantized
    repos ship slightly different tokenizer configs (e.g. BOS handling) that would
    otherwise shift the sequences by a token and destroy alignment. All three
    models share an identical vocabulary, so feeding identical ids is both correct
    and fair. Predictions are teacher-forced (conditioned on the true prefix), so
    the agreement vs bf16 is cascade-free — one early divergence does not poison
    the rest.
    """
    logits = model(ids[:, :-1])
    lp = logits - mx.logsumexp(logits, axis=-1, keepdims=True)
    tgt = ids[:, 1:]
    tl = mx.take_along_axis(lp, tgt[..., None], axis=-1).squeeze(-1)
    ppl = float(mx.exp(-tl.mean()))
    preds = mx.argmax(logits, axis=-1).squeeze(0).tolist()  # top-1 per position
    return ppl, int(tgt.shape[1]), preds

def latency(model, tok, prompt, n):
    pids = tok.apply_chat_template([{"role": "user", "content": prompt}], add_generation_prompt=True)
    t0 = time.perf_counter(); ttft = None; last = None
    for resp in stream_generate(model, tok, pids, max_tokens=n):
        if ttft is None:
            ttft = time.perf_counter() - t0
        last = resp
    return ttft, last.generation_tps, last.generation_tokens

def bench(label, repo, bits, ref_preds, ppl_ids):
    print(f"\n=== {label} ({repo}) ===")
    _reset_peak()
    t0 = time.perf_counter()
    model, tok = load(repo)
    load_s = time.perf_counter() - t0
    weights_gb = _active_gb()
    # warm-up (compiles kernels; excluded from timings)
    for _ in stream_generate(model, tok, tok.apply_chat_template(
            [{"role": "user", "content": "Warm up."}], add_generation_prompt=True), max_tokens=8):
        pass
    _reset_peak()
    # latency / throughput
    lat = {"ttft": [], "tps": [], "gen_tokens": []}
    for p in PROMPTS:
        for _ in range(REPS):
            ttft, tps, gt = latency(model, tok, p, GEN_TOKENS)
            lat["ttft"].append(ttft); lat["tps"].append(tps); lat["gen_tokens"].append(gt)
    peak_gb = mx.get_peak_memory() / 1e9 if hasattr(mx, "get_peak_memory") else 0.0
    # quality: perplexity + cascade-free next-token agreement vs bf16 reference.
    # Tokenize the passage once (on the first model) and reuse for all precisions.
    if ppl_ids is None:
        ppl_ids = mx.array(tok.encode(PPL_TEXT))[None]
    ppl, ppl_tokens, preds = perplexity_and_preds(model, ppl_ids)
    agree = None
    if ref_preds is not None:
        tot = len(preds)
        agree = sum(x == y for x, y in zip(preds, ref_preds)) / tot if tot else None
    mean = lambda xs: sum(xs) / len(xs)
    res = {
        "repo": repo, "bits": bits,
        "load_s": load_s, "weights_gb": weights_gb, "peak_gb": peak_gb,
        "disk_gb": disk_gb(repo),
        "ttft_mean": mean(lat["ttft"]), "ttft_min": min(lat["ttft"]),
        "tps_mean": mean(lat["tps"]), "tps_min": min(lat["tps"]), "tps_max": max(lat["tps"]),
        "gen_tokens_mean": mean(lat["gen_tokens"]),
        "perplexity": ppl, "ppl_tokens": ppl_tokens,
        "agreement_vs_bf16": agree,
    }
    print(f"  load={load_s:.1f}s weights={weights_gb:.2f}GB peak={peak_gb:.2f}GB disk={res['disk_gb']:.2f}GB")
    print(f"  ttft={res['ttft_mean']:.3f}s tps={res['tps_mean']:.1f} ppl={ppl:.2f} agree={agree}")
    del model, tok
    if hasattr(mx, "clear_cache"): mx.clear_cache()
    gc.collect()
    return res, preds, ppl_ids

def main():
    results = {
        "model_family": "Meta-Llama-3.1-8B-Instruct",
        "hardware": "Apple M5, 10-core GPU, 24GB unified memory, Metal 4",
        "mlx_version": mx.__version__,
        "reps": REPS, "gen_tokens": GEN_TOKENS,
        "ppl_text_chars": len(PPL_TEXT), "prompts": PROMPTS,
        "quality_method": "perplexity + cascade-free teacher-forced next-token agreement vs bf16",
        "note": "bf16 = native full precision (reference). INT8/INT4 = MLX affine quant.",
        "precisions": {},
    }
    ref_preds = None; ppl_ids = None
    for label in ("bf16", "INT8", "INT4"):   # bf16 first = reference
        repo, bits = MODELS[label]
        res, preds, ppl_ids = bench(label, repo, bits, ref_preds, ppl_ids)
        if label == "bf16":
            ref_preds = preds
        results["precisions"][label] = res
    with open("quant_results.json", "w") as f:
        json.dump(results, f, indent=2)
    print("\nWrote quant_results.json")

if __name__ == "__main__":
    main()
