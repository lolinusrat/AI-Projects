#!/usr/bin/env python3
"""Render quant_report.md from quant_results.json."""
import json, os, datetime
import quant_content as C

HERE = os.path.dirname(os.path.abspath(__file__))

def _find(name):
    for d in [HERE, os.path.join(HERE, "..", "results"), os.path.join(HERE, ".."), os.getcwd()]:
        p = os.path.join(d, name)
        if os.path.exists(p):
            return p
    return os.path.join(HERE, name)

def _outdir():
    docs = os.path.join(HERE, "..", "docs")
    return os.path.abspath(docs) if os.path.isdir(docs) else HERE

R = json.load(open(_find("quant_results.json")))
P = R["precisions"]; ORDER = ["bf16", "INT8", "INT4"]
def f(x, n=2): return "—" if x is None else f"{x:.{n}f}"

o = []; w = o.append
w(f"# {C.TITLE}\n")
w(f"**{C.SUBTITLE}**\n")
w(f"*{R['model_family']} · bf16 vs INT8 vs INT4 · {R['hardware']} · {datetime.date.today().isoformat()}*\n")
w("---\n")

w("## Business Context\n")
w(C.BUSINESS_CONTEXT + "\n")

w("## 1. What is quantization?\n")
for para in C.WHAT_IS:
    w(para + "\n")

w("## 2. GGUF and the Q4 / Q5 / Q8 levels\n")
w("The llama.cpp / Ollama world ships quantized weights in the **GGUF** format, named by "
  "bit-width. Common levels and how they map to MLX:\n")
w("| " + " | ".join(C.GGUF_TABLE_HEADER) + " |")
w("|" + "|".join(["---"] * len(C.GGUF_TABLE_HEADER)) + "|")
for row in C.GGUF_TABLE:
    w("| " + " | ".join(row) + " |")
w("\n" + C.GGUF_NOTES + "\n")

w("## 3. Methodology\n")
for m in C.METHODOLOGY:
    w(f"- {m}")
w("")

w("## 4. Results\n")
w("| Precision | Bits | TTFT (s) | Throughput (tok/s) | Weights (GB) | Peak mem (GB) | Perplexity ↓ | Agreement vs bf16 ↑ |")
w("|---|---|---|---|---|---|---|---|")
for label in ORDER:
    d = P[label]
    ag = "100%" if d["agreement_vs_bf16"] is None else f"{d['agreement_vs_bf16']*100:.0f}%"
    w(f"| {label} | {d['bits']} | {f(d['ttft_mean'],3)} | {f(d['tps_mean'],1)} | "
      f"{f(d['weights_gb'],2)} | {f(d['peak_gb'],2)} | {f(d['perplexity'],2)} | {ag} |")
w(f"\nDisk: bf16 {f(P['bf16']['disk_gb'],1)} GB · INT8 {f(P['INT8']['disk_gb'],1)} GB · "
  f"INT4 {f(P['INT4']['disk_gb'],1)} GB. Perplexity and agreement on a fixed "
  f"{P['bf16']['ppl_tokens']}-token passage; agreement = share of positions where the model's top-1 "
  f"next token matches bf16 (teacher-forced, cascade-free).\n")

w("## 5. Trade-off analysis\n")
b16, i8, i4 = P["bf16"], P["INT8"], P["INT4"]
w(f"- **Memory:** INT4 uses ~{b16['weights_gb']/max(i4['weights_gb'],1e-9):.1f}× less weight memory than bf16 "
  f"({f(i4['weights_gb'],1)} GB vs {f(b16['weights_gb'],1)} GB); INT8 ≈ half of bf16.")
w(f"- **Throughput:** INT4 {f(i4['tps_mean'],1)} tok/s vs bf16 {f(b16['tps_mean'],1)} tok/s "
  f"(~{i4['tps_mean']/max(b16['tps_mean'],1e-9):.1f}× faster) — decode is memory-bandwidth-bound.")
w(f"- **Quality:** perplexity {f(b16['perplexity'],2)} (bf16) → {f(i8['perplexity'],2)} (INT8) → "
  f"{f(i4['perplexity'],2)} (INT4); agreement with bf16 "
  f"{'100%' if i8['agreement_vs_bf16'] is None else str(round(i8['agreement_vs_bf16']*100))+'%'} (INT8), "
  f"{round(i4['agreement_vs_bf16']*100)}% (INT4). INT4's cost is modest but real; INT8 is near-lossless.")
w("- **Net:** INT4 wins on memory + speed for a modest quality cost; INT8 is the near-lossless middle; "
  "bf16 buys little for inference.\n")

w("## 6. Production Recommendations\n")
for rec in C.RECOMMENDATIONS:
    w(f"- {rec}")
w("")
w("## 7. Future Work\n")
for item in C.FUTURE_WORK:
    w(f"- [ ] {item}")
w("")
w("## 8. Limitations\n")
for lim in C.LIMITATIONS:
    w(f"- {lim}")
w("")

report = "\n".join(o) + "\n"
outpath = os.path.join(_outdir(), "quant_report.md")
open(outpath, "w").write(report)
print("Wrote", outpath)
