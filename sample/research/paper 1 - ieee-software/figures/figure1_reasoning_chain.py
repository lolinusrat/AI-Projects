"""Figure 1 (IEEE Software edition) — the lending chain, column width.

Nine stages matching the revised article: knowledge/evidence layer → assessments →
policy constraints → decision service → conditional human review → core banking →
audit. Each stage carries beneath it the reasoning the outcome depends on.

Drawn 1:1 at the 3.4in IEEE column width so labels keep their true point size.
Box heights are computed from wrapped line counts so no space is wasted.

Run with the interpreter that has matplotlib:
  "…/Adaptive_Multi-Agent_Code_Review_System/.venv/bin/python3" figure1_reasoning_chain.py
"""
import pathlib
import textwrap

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

SLATE = "#3f4b5b"
SLATE_LIGHT = "#6b7686"
BLUE = "#1f5faa"
BLUE_FILL = "#eef4fb"

for fam in ("Arial", "DejaVu Sans"):  # Helvetica.ttc carries no separate bold face
    try:
        matplotlib.font_manager.findfont(fam, fallback_to_default=False)
        plt.rcParams["font.family"] = fam
        break
    except Exception:
        continue

ROWS = [
    ("1. Customer submits personal loan application",
     "what is asserted by the applicant?"),
    ("2. LLM interprets application and supporting documents into a structured case",
     "how confident, and what may rely on it?"),
    ("3. Knowledge/evidence layer assembles relevant information",
     "what provenance, and how current?"),
    ("4. Fraud, affordability and credit-risk assessments contribute",
     "estimates, advice, or binding constraints?"),
    ("5. Policy engine applies lending and regulatory constraints",
     "what outcomes are permitted?"),
    ("6. Decision service combines contributions",
     "how are disagreement and uncertainty resolved?"),
    ("7. Referred cases are reviewed by a credit officer",
     "what delegated authority and accountability apply?"),
    ("8. Decision committed to core banking",
     "what reasoning is retained?"),
    ("9. Audit, explanation and appeal",
     "can the decision be reconstructed later?"),
]

WRAP_STAGE, WRAP_Q = 40, 44
STAGE_FS, Q_FS = 6.3, 5.7

wrapped = [(textwrap.fill(s, WRAP_STAGE), textwrap.fill(q, WRAP_Q)) for s, q in ROWS]
lines = [(t.count("\n") + 1, u.count("\n") + 1) for t, u in wrapped]

# layout budget in axis units (0-100)
TOP, BOTTOM = 96.0, 11.5          # chain occupies this band
BANNER_H, GAP = 7.4, 1.5
LINE_U = 2.55                     # vertical units per text line
PAD = 2.4                         # padding inside a box

heights = [PAD + LINE_U * (a + b) for a, b in lines]
total = sum(heights) + GAP * (len(heights) - 1)
scale = (TOP - BOTTOM) / total
heights = [h * scale for h in heights]
gap = GAP * scale

W, H = 3.4, 6.65
fig, ax = plt.subplots(figsize=(W, H))
ax.set_xlim(0, 100)
ax.set_ylim(0, 100)
ax.axis("off")

ax.text(50, 98.6, "E X E C U T I O N   /   R E A S O N I N G   L E F T   I M P L I C I T",
        ha="center", va="center", color=SLATE_LIGHT, fontsize=5.2, fontweight="bold")

y = TOP
for i, ((stage, question), h) in enumerate(zip(wrapped, heights)):
    ax.add_patch(FancyBboxPatch(
        (1.5, y - h), 97.0, h, boxstyle="round,pad=0,rounding_size=2.0",
        linewidth=0.8, edgecolor=SLATE, facecolor=BLUE_FILL))
    a, b = lines[i]
    span = LINE_U * (a + b) * scale
    stage_cy = y - PAD * scale / 2 - (LINE_U * a * scale) / 2 - (h - PAD * scale - span) / 2
    ax.text(50, stage_cy, stage, ha="center", va="center", color="#1c232d",
            fontsize=STAGE_FS, linespacing=1.2)
    ax.text(50, stage_cy - (LINE_U * (a + b) * scale) / 2 - 0.1, question,
            ha="center", va="center", color=BLUE, fontsize=Q_FS,
            style="italic", linespacing=1.2)
    if i < len(heights) - 1:
        ax.add_patch(FancyArrowPatch(
            (50, y - h), (50, y - h - gap + 0.15), arrowstyle="-|>",
            mutation_scale=4.5, linewidth=0.8, color=SLATE_LIGHT,
            shrinkA=0, shrinkB=0))
    y -= h + gap

ax.add_patch(FancyBboxPatch(
    (1.5, 1.5), 97.0, BANNER_H, boxstyle="round,pad=0,rounding_size=2.0",
    linewidth=1.0, edgecolor=BLUE, facecolor="white",
    linestyle=(0, (3.5, 2.2))))
ax.text(50, 1.5 + BANNER_H / 2, "Where is the reasoning described?",
        ha="center", va="center", color=BLUE, fontsize=6.8, fontweight="bold")

OUT = pathlib.Path(__file__).resolve().parent
DOC = OUT.parent / "media"

fig.tight_layout(pad=0.12)
fig.savefig(DOC / "figure1_reasoning_chain.png", dpi=400, facecolor="white")
fig.savefig(OUT / "figure1_reasoning_chain_600dpi.png", dpi=600, facecolor="white")
fig.savefig(OUT / "figure1_reasoning_chain.eps", format="eps", facecolor="white")
fig.savefig(OUT / "figure1_reasoning_chain.pdf", facecolor="white")
fig.savefig(OUT / "figure1_reasoning_chain.svg", facecolor="white")
print(f"wrote figure1_reasoning_chain  ({W}in x {H}in, 9 stages)")
