#!/usr/bin/env python3
"""Build MLX_vs_Ollama_Benchmark_Synapse.docx from results.json + concurrency_results.json.
Run with a python that has python-docx installed."""
import json, os, datetime
from docx import Document
from docx.shared import Pt, RGBColor, Inches
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT

HERE = os.path.dirname(os.path.abspath(__file__))

def _find(name):
    """Locate an input whether the layout is flat or docs/results/scripts/diagrams."""
    cands = [HERE, os.path.join(HERE, "..", "results"), os.path.join(HERE, "..", "diagrams"),
             os.path.join(HERE, ".."), os.getcwd()]
    for d in cands:
        p = os.path.join(d, name)
        if os.path.exists(p):
            return p
    return os.path.join(HERE, name)

R = json.load(open(_find("results.json")))
CCp = _find("concurrency_results.json")
CC = json.load(open(CCp)) if os.path.exists(CCp) else None
env = R["env"]
MODELS = list(R["mlx"].keys())
PKEYS = list(env["prompts"].keys())
PLABEL = {"P1_Explain": "Explain architecture", "P2_Summary": "Summarize (5 bullets)",
          "P3_Reasoning": "GraphRAG vs Vector RAG"}

NAVY = RGBColor(0x1F, 0x3A, 0x5F); GREY = RGBColor(0x55, 0x55, 0x55)
GREEN = RGBColor(0x1E, 0x7A, 0x3C); ORANGE = RGBColor(0xC0, 0x56, 0x21)

doc = Document()
doc.styles["Normal"].font.name = "Calibri"; doc.styles["Normal"].font.size = Pt(10.5)

def h(t, s, c=NAVY, before=10, after=4):
    p = doc.add_paragraph(); p.paragraph_format.space_before = Pt(before); p.paragraph_format.space_after = Pt(after)
    r = p.add_run(t); r.bold = True; r.font.size = Pt(s); r.font.color.rgb = c; return p
def body(t, italic=False, c=None, s=10.5):
    p = doc.add_paragraph(); p.paragraph_format.space_after = Pt(6)
    r = p.add_run(t); r.italic = italic; r.font.size = Pt(s)
    if c: r.font.color.rgb = c
    return p
def bullet(t):
    p = doc.add_paragraph(style="List Bullet"); p.paragraph_format.space_after = Pt(2); p.add_run(t)
def fmt(x, n=2): return "—" if x is None else f"{x:.{n}f}"
def style_table(t, hdr=1):
    t.style = "Light Grid Accent 1"; t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i in range(hdr):
        for c in t.rows[i].cells:
            for para in c.paragraphs:
                for run in para.runs: run.bold = True; run.font.size = Pt(9)
    for row in t.rows[hdr:]:
        for c in row.cells:
            for para in c.paragraphs:
                for run in para.runs: run.font.size = Pt(9)

# ---- Title ----
ti = doc.add_paragraph(); ti.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = ti.add_run("Enterprise Local LLM Serving Benchmark"); r.bold = True; r.font.size = Pt(22); r.font.color.rgb = NAVY
sub = doc.add_paragraph(); sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = sub.add_run("MLX vs Ollama on Apple Silicon"); r.bold = True; r.font.size = Pt(15); r.font.color.rgb = ORANGE
sub2 = doc.add_paragraph(); sub2.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = sub2.add_run(f"Apple M5 · 24 GB · Metal GPU · int4 · Project Synapse prompts   ·   {datetime.date.today().isoformat()}")
r.font.size = Pt(10.5); r.font.color.rgb = GREY

# ---- Business Context (Why this matters) ----
h("Business Context", 14)
body("Enterprise AI platforms increasingly require support for both cloud-hosted and "
     "self-hosted LLMs. This benchmark evaluates two local inference engines on Apple "
     "Silicon to understand their suitability for enterprise development workflows, "
     "latency-sensitive applications, and future production architecture decisions.")

# ---- Enterprise Architecture page (where this fits) ----
doc.add_page_break()
h("Enterprise Architecture — Where This Fits", 14)
body("This benchmark is one component of a broader enterprise AI platform. A Model Gateway "
     "in front of Synapse routes each request to a cloud-hosted or self-hosted backend based "
     "on cost, latency, and privacy policy. This study evaluates the self-hosted branch — "
     "specifically the MLX and Ollama inference engines on Apple Silicon.")
epng = _find("enterprise_architecture.png")
if os.path.exists(epng):
    doc.add_picture(epng, width=Inches(6.3))
    doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER
body("Two phases of the same engineering journey: Phase 1 evaluates local models "
     "(Llama, Qwen, Mistral); Phase 2 (this document) chooses the serving engine and measures "
     "concurrency. The cloud backends and the Model Gateway itself are future work.",
     italic=True, c=GREY, s=9.5)
doc.add_page_break()

# ---- Executive Summary ----
h("Executive Summary", 14)
def allmean(store, field):
    v = [store[m]["tasks"][pk][field] for m in MODELS for pk in PKEYS]; return sum(v)/len(v)
mlx_tps = allmean(R["mlx"], "decode_tps_mean"); oll_tps = allmean(R["ollama"], "decode_tps_mean")
mlx_ttft = allmean(R["mlx"], "ttft_mean"); oll_ttft = allmean(R["ollama"], "ttft_mean")
body(f"Mainline vLLM does not run on the Apple GPU (CPU-only, FP16, source build), so this "
     f"study benchmarks MLX — Apple's Metal-native, OpenAI-compatible engine — as the "
     f"Metal-native, OpenAI-compatible option, head-to-head with Ollama on identical int4 models and an identical "
     f"harness. Across all models and prompts, MLX averaged {mlx_tps:.1f} tok/s vs Ollama "
     f"{oll_tps:.1f} tok/s ({(mlx_tps/oll_tps-1)*100:+.0f}%), with mean TTFT "
     f"{mlx_ttft*1000:.0f} ms vs {oll_ttft*1000:.0f} ms. Both are sub-second to first token "
     f"and comparable on memory; the meaningful divergence appears under concurrency.")

# ---- Architecture diagram ----
h("1. Architecture", 14)
png = _find("architecture.png")
if os.path.exists(png):
    doc.add_picture(png, width=Inches(6.0))
    doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER
body("Both engines are driven by one OpenAI-compatible streaming client; because Ollama also "
     "exposes a /v1 endpoint, the comparison is controlled by construction.", italic=True, c=GREY, s=9.5)

# ---- Why MLX ----
h("2. Why MLX and not vLLM (Installation decision)", 14)
tw = doc.add_table(rows=1, cols=4)
for i, x in enumerate(["Option", "Metal GPU?", "Quantization", "Verdict on Apple Silicon"]):
    tw.rows[0].cells[i].paragraphs[0].add_run(x)
rows = [
    ("Mainline vLLM (macOS)", "No (CPU only)", "FP16 / FP32", "Source build; 8B≈16GB on CPU; ~10–50x slower — not comparable"),
    ("vllm-metal (community)", "via MLX", "int4", "Unofficial; wraps MLX anyway"),
    ("MLX / mlx-lm (chosen)", "Yes (Metal)", "int4", "Apple's official path; OpenAI server; matches Ollama int4+GPU"),
]
for a, b, c, d in rows:
    cells = tw.add_row().cells
    for i, v in enumerate([a, b, c, d]): cells[i].paragraphs[0].add_run(v)
style_table(tw)
body("vLLM's PagedAttention / continuous-batching kernels are CUDA-only; there is no Metal "
     "implementation, so on macOS it falls back to a portable CPU backend. MLX is the honest "
     "apples-to-apples substitute: same int4 weights, same Metal GPU, same API.", s=9.5, c=GREY)

# ---- Methodology ----
h("3. Methodology", 14)
bullet(f"{env['reps']} reps per prompt after a warm-up; streaming (SSE) so TTFT is measured directly.")
bullet(f"max_tokens={env['max_tokens']}, temperature=0 on both engines → equal, bounded work.")
bullet("Decode tok/s = out_tokens / (total − ttft), matching Ollama's eval_count/eval_duration.")
bullet("Memory = peak process RSS (0.25 s sampling); GPU memory = MLX Metal peak; Ollama 100% GPU via `ollama ps`.")
bullet("Cold start = process spawn / weight-load → first token.")
bullet("Prompts (verbatim; a performance test — models are not given Synapse context): "
       "(1) Explain Project Synapse architecture. (2) Summarize Project Synapse in five bullet "
       "points. (3) Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning.")

# ---- Results per model ----
h("4. Results — Latency & Throughput (mean of 3)", 14)
for m in MODELS:
    h(m, 12, c=GREEN, before=8, after=3)
    t = doc.add_table(rows=1, cols=6)
    for i, x in enumerate(["Prompt", "Engine", "TTFT (s)", "Total (s)", "tok/s", "Out tok"]):
        t.rows[0].cells[i].paragraphs[0].add_run(x)
    for pk in PKEYS:
        for eng, store in (("MLX", R["mlx"]), ("Ollama", R["ollama"])):
            tv = store[m]["tasks"][pk]
            vals = [PLABEL[pk], eng, fmt(tv["ttft_mean"], 3), fmt(tv["total_mean"]),
                    fmt(tv["decode_tps_mean"], 1), f"{tv['out_tokens_mean']:.0f}"]
            cells = t.add_row().cells
            for i, v in enumerate(vals): cells[i].paragraphs[0].add_run(v)
    style_table(t)

# ---- Memory/GPU/cold ----
h("5. Memory, GPU & Cold Start", 14)
mt = doc.add_table(rows=1, cols=5)
for i, x in enumerate(["Model", "Engine", "Peak RSS (MB)", "GPU", "Cold start (s)"]):
    mt.rows[0].cells[i].paragraphs[0].add_run(x)
for m in MODELS:
    mlx = R["mlx"][m]; oll = R["ollama"][m]
    for eng, peak, gpu, cold in [
        ("MLX", mlx["peak_rss_mb"], f"Metal peak {fmt(mlx.get('gpu_metal_peak_mb'),0)} MB", mlx["cold_start_s"]),
        ("Ollama", oll["peak_rss_mb"], oll.get("processor", "?"), oll["cold_start_s"])]:
        cells = mt.add_row().cells
        for i, v in enumerate([m, eng, fmt(peak, 0), gpu, fmt(cold)]): cells[i].paragraphs[0].add_run(v)
style_table(mt)

# ---- Concurrency ----
if CC:
    h("6. Concurrency (1 / 2 / 4 / 8 in-flight) — " + CC["model"], 14)
    body(f"Fixed max_tokens={CC['max_tokens']}. Aggregate throughput = Σ tokens ÷ batch wall-time.", italic=True, c=GREY, s=9.5)
    for eng, key in (("MLX (batched decode)", "mlx"), ("Ollama", "ollama")):
        if not CC.get(key): continue
        h(eng, 11, c=ORANGE, before=6, after=2)
        ct = doc.add_table(rows=1, cols=5)
        for i, x in enumerate(["Concurrency", "Agg tok/s", "Latency mean (s)", "Latency max (s)", "TTFT mean (s)"]):
            ct.rows[0].cells[i].paragraphs[0].add_run(x)
        for row in CC[key]:
            vals = [str(row["concurrency"]), fmt(row["agg_throughput_tps"], 1), fmt(row["latency_mean_s"]),
                    fmt(row["latency_max_s"]), fmt(row["ttft_mean_s"], 3)]
            cells = ct.add_row().cells
            for i, v in enumerate(vals): cells[i].paragraphs[0].add_run(v)
        style_table(ct)

# ---- Conclusions / recommendations ----
h("7. Conclusions", 14)
faster = "MLX" if mlx_tps > oll_tps else "Ollama"
bullet(f"Single-stream: {faster} leads on this M5, but both are in the same class (~20–30 tok/s, int4, Metal).")
bullet("TTFT is sub-second on both — both feel responsive interactively.")
bullet("Concurrency is where a batched serving engine earns its keep — see §6 for MLX batched scaling vs Ollama.")
bullet("vLLM proper was correctly ruled out on Apple Silicon; MLX is the right Metal-native comparison.")

h("8. Production Recommendations", 14)
bullet("Single-user / desktop / on-device: Ollama — simplest ops, model registry, keep-alive, competitive speed.")
bullet("Throughput-bound serving on Apple hardware: MLX (mlx_lm.server with --decode-concurrency) for batching.")
bullet("Real scale / NVIDIA GPUs: vLLM on CUDA — its home turf (PagedAttention, continuous batching, TP).")
bullet("Model choice: Mistral-7B concise/low-latency; Qwen2.5-7B thorough (more tokens); Llama-3.1-8B balanced.")

h("9. Limitations", 13)
bullet("Live GPU-utilisation % needs sudo powermetrics (password-gated) — not collected; GPU memory reported instead.")
bullet("3 reps on one machine (Apple M5 / 24 GB): indicative, not a statistical population.")
bullet("Serving performance only — answer quality is not evaluated.")

# ---- Future Work roadmap ----
h("10. Future Work", 14)
body("This benchmark establishes the self-hosted, Apple-Silicon baseline. The roadmap "
     "extends it toward full enterprise production serving:")
for item in [
    "NVIDIA GPU benchmark",
    "vLLM CUDA benchmark",
    "Multi-node serving",
    "LoRA adapters",
    "Quantized model comparison",
    "Model Gateway integration",
    "Enterprise evaluation framework",
]:
    p = doc.add_paragraph(); p.paragraph_format.space_after = Pt(2)
    r = p.add_run("✓  "); r.bold = True; r.font.color.rgb = GREEN; r.font.size = Pt(11)
    r2 = p.add_run(item); r2.font.size = Pt(10.5)

foot = doc.add_paragraph(); foot.paragraph_format.space_before = Pt(12)
r = foot.add_run(f"Generated from live MLX + Ollama runs. MLX {env.get('mlx_version','?')}. "
                 "Raw data: results.json, concurrency_results.json.")
r.italic = True; r.font.size = Pt(8.5); r.font.color.rgb = GREY

# Write into ../docs when the organized repo layout exists; else the canonical path.
_docs = os.path.join(HERE, "..", "docs")
if os.path.isdir(_docs):
    OUT = os.path.abspath(os.path.join(_docs, "02_Enterprise_Local_LLM_Serving_Benchmark_MLX_vs_Ollama.docx"))
else:
    OUT = "/Users/nusrat/Desktop/AI Projects/Project_Synapse/MLX_vs_Ollama_Benchmark_Synapse.docx"
doc.save(OUT); print("Saved", OUT)
