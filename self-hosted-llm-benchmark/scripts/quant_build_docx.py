#!/usr/bin/env python3
"""Build the Enterprise LLM Quantization Benchmark .docx from quant_results.json."""
import json, os, datetime
from docx import Document
from docx.shared import Pt, RGBColor, Inches
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
import quant_content as C

HERE = os.path.dirname(os.path.abspath(__file__))

def _find(name):
    for d in [HERE, os.path.join(HERE, "..", "results"), os.path.join(HERE, ".."), os.getcwd()]:
        p = os.path.join(d, name)
        if os.path.exists(p):
            return p
    return os.path.join(HERE, name)

R = json.load(open(_find("quant_results.json")))
P = R["precisions"]
ORDER = ["bf16", "INT8", "INT4"]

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
        for cell in t.rows[i].cells:
            for para in cell.paragraphs:
                for run in para.runs: run.bold = True; run.font.size = Pt(9)
    for row in t.rows[hdr:]:
        for cell in row.cells:
            for para in cell.paragraphs:
                for run in para.runs: run.font.size = Pt(9)

# Title
ti = doc.add_paragraph(); ti.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = ti.add_run(C.TITLE); r.bold = True; r.font.size = Pt(22); r.font.color.rgb = NAVY
sub = doc.add_paragraph(); sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = sub.add_run(C.SUBTITLE); r.bold = True; r.font.size = Pt(14); r.font.color.rgb = ORANGE
sub2 = doc.add_paragraph(); sub2.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = sub2.add_run(f"{R['model_family']} · bf16 vs INT8 vs INT4 · {R['hardware']}   ·   {datetime.date.today().isoformat()}")
r.font.size = Pt(10.5); r.font.color.rgb = GREY

h("Business Context", 14)
body(C.BUSINESS_CONTEXT)

h("1. What is quantization?", 14)
for para in C.WHAT_IS:
    body(para)

h("2. GGUF and the Q4 / Q5 / Q8 levels", 14)
body("The llama.cpp / Ollama world ships quantized weights in the GGUF format, whose "
     "schemes are named by bit-width. The common levels, and how they map to what this "
     "benchmark runs in MLX:")
gt = doc.add_table(rows=1, cols=4)
for i, x in enumerate(C.GGUF_TABLE_HEADER):
    gt.rows[0].cells[i].paragraphs[0].add_run(x)
for row in C.GGUF_TABLE:
    cells = gt.add_row().cells
    for i, v in enumerate(row): cells[i].paragraphs[0].add_run(v)
style_table(gt)
body(C.GGUF_NOTES, s=9.5, c=GREY)

h("3. Methodology", 14)
for m in C.METHODOLOGY:
    bullet(m)

h("4. Results", 14)
body("Llama-3.1-8B-Instruct, same prompts, three precisions on the M5 Metal GPU.", italic=True, c=GREY, s=9.5)
rt = doc.add_table(rows=1, cols=8)
cols = ["Precision", "Bits", "TTFT (s)", "Throughput (tok/s)", "Weights (GB)", "Peak mem (GB)", "Perplexity ↓", "Agreement vs bf16 ↑"]
for i, x in enumerate(cols):
    rt.rows[0].cells[i].paragraphs[0].add_run(x)
for label in ORDER:
    d = P[label]
    ag = "100%" if d["agreement_vs_bf16"] is None else f"{d['agreement_vs_bf16']*100:.0f}%"
    vals = [label, str(d["bits"]), fmt(d["ttft_mean"], 3), fmt(d["tps_mean"], 1),
            fmt(d["weights_gb"], 2), fmt(d["peak_gb"], 2), fmt(d["perplexity"], 2), ag]
    cells = rt.add_row().cells
    for i, v in enumerate(vals): cells[i].paragraphs[0].add_run(v)
style_table(rt)
body(f"Disk footprint: bf16 {fmt(P['bf16']['disk_gb'],1)} GB · INT8 {fmt(P['INT8']['disk_gb'],1)} GB · "
     f"INT4 {fmt(P['INT4']['disk_gb'],1)} GB. Perplexity and agreement measured on a fixed "
     f"{R['precisions']['bf16']['ppl_tokens']}-token passage; agreement = share of positions where the "
     f"model's top-1 next token matches bf16 (teacher-forced, cascade-free).", s=9.5, c=GREY)

h("5. Trade-off analysis", 14)
b16, i8, i4 = P["bf16"], P["INT8"], P["INT4"]
bullet(f"Memory: INT4 uses {b16['weights_gb']/max(i4['weights_gb'],1e-9):.1f}× less weight memory than bf16 "
       f"({fmt(i4['weights_gb'],1)} GB vs {fmt(b16['weights_gb'],1)} GB); INT8 about half of bf16.")
bullet(f"Throughput: INT4 decodes at {fmt(i4['tps_mean'],1)} tok/s vs bf16 {fmt(b16['tps_mean'],1)} tok/s "
       f"({i4['tps_mean']/max(b16['tps_mean'],1e-9):.1f}× faster) — decode is memory-bandwidth-bound, so fewer bits = more tokens/sec.")
bullet(f"Quality: perplexity rises from {fmt(b16['perplexity'],2)} (bf16) to {fmt(i8['perplexity'],2)} (INT8) "
       f"to {fmt(i4['perplexity'],2)} (INT4); token agreement with bf16 is "
       f"{'100%' if i8['agreement_vs_bf16'] is None else str(round(i8['agreement_vs_bf16']*100))+'%'} (INT8) and "
       f"{round(i4['agreement_vs_bf16']*100)}% (INT4). The accuracy cost of INT4 is modest but real; INT8 is near-lossless.")
bullet("Net: INT4 wins on memory and speed for a modest quality cost; INT8 is the safe near-lossless "
       "middle; bf16 buys little for inference at a large memory/throughput penalty.")

h("6. Production Recommendations", 14)
for rec in C.RECOMMENDATIONS:
    bullet(rec)

h("7. Future Work", 14)
for item in C.FUTURE_WORK:
    p = doc.add_paragraph(); p.paragraph_format.space_after = Pt(2)
    r = p.add_run("✓  "); r.bold = True; r.font.color.rgb = GREEN; r.font.size = Pt(11)
    p.add_run(item).font.size = Pt(10.5)

h("8. Limitations", 13)
for lim in C.LIMITATIONS:
    bullet(lim)

foot = doc.add_paragraph(); foot.paragraph_format.space_before = Pt(12)
r = foot.add_run(f"Generated from live MLX runs. MLX {R.get('mlx_version','?')}. Raw data: quant_results.json.")
r.italic = True; r.font.size = Pt(8.5); r.font.color.rgb = GREY

_docs = os.path.join(HERE, "..", "docs")
if os.path.isdir(_docs):
    OUT = os.path.abspath(os.path.join(_docs, "03_Enterprise_LLM_Quantization_Benchmark.docx"))
else:
    OUT = "/Users/nusrat/Desktop/AI Projects/Project_Synapse/Enterprise_LLM_Quantization_Benchmark.docx"
doc.save(OUT); print("Saved", OUT)
