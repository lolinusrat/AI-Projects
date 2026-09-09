"""Figure 3 — end-to-end lending scenario: execution represented vs reasoning implicit.

Drawn on a 6in canvas so that at the 4.8in LNCS text width the labels land at
roughly 8pt effective, rather than the ~5pt of the earlier 12in canvas.
Style matched to Figures 1, 2 and 4: rounded rectangles, slate strokes,
blue accent for the reasoning overlay, uppercase tracked headers.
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
BLUE_FILL = "#eaf1fa"

for fam in ("Arial", "DejaVu Sans"):  # Helvetica.ttc has no separate bold face
    try:
        matplotlib.font_manager.findfont(fam, fallback_to_default=False)
        plt.rcParams["font.family"] = fam
        break
    except Exception:
        continue

ROWS = [
    ("Customer submits a lending application",
     "Which claims are asserted, and which are verified"),
    ("LLM interprets the application and documents",
     "Probabilistic interpretation — confidence and its downstream effect"),
    ("Knowledge graph and retrieval assemble evidence",
     "Provenance and recency of the evidence relied upon"),
    ("Policy engine applies limits and lending rules",
     "Veto authority over models — and where that authority ends"),
    ("Fraud and credit risk models return scores",
     "Advisory versus binding status of an estimate"),
    ("Credit officer reviews and may override",
     "Accountable judgement as a participant, not as a user"),
    ("Decision committed to the core banking system",
     "Which reasoning the commitment actually rests on"),
    ("Audit, explanation and appeal",
     "Obligation to justify the conclusion afterwards"),
]

WRAP_L, WRAP_R = 30, 34

fig, ax = plt.subplots(figsize=(6.0, 5.9))
ax.set_xlim(0, 100)
ax.set_ylim(0, 100)
ax.axis("off")

ax.text(24, 97, "E X E C U T I O N  —  R E P R E S E N T E D  T O D A Y",
        ha="center", va="center", color=SLATE_LIGHT, fontsize=6.6, fontweight="bold")
ax.text(75.5, 97, "R E A S O N I N G  —  L E F T  I M P L I C I T",
        ha="center", va="center", color=BLUE, fontsize=6.6, fontweight="bold")
ax.plot([49.5, 49.5], [12.5, 94.5], color="#d6dae1", lw=0.9)

top, bottom = 93.0, 15.0
n = len(ROWS)
pitch = (top - bottom) / n
box_h = pitch * 0.78

for i, (left, right) in enumerate(ROWS):
    cy = top - pitch * (i + 0.5)
    ax.add_patch(FancyBboxPatch(
        (2.5, cy - box_h / 2), 43.5, box_h,
        boxstyle="round,pad=0,rounding_size=1.4",
        linewidth=0.9, edgecolor=SLATE, facecolor="white"))
    ax.text(24.25, cy, textwrap.fill(left, WRAP_L), ha="center", va="center",
            color="#1c232d", fontsize=8.0, linespacing=1.25)

    if i < n - 1:
        ny = top - pitch * (i + 1.5)
        ax.add_patch(FancyArrowPatch(
            (24.25, cy - box_h / 2), (24.25, ny + box_h / 2 + 0.2),
            arrowstyle="-|>", mutation_scale=7, linewidth=0.9,
            color=SLATE_LIGHT, shrinkA=0, shrinkB=0))

    ax.add_patch(FancyBboxPatch(
        (53.0, cy - box_h / 2), 44.5, box_h,
        boxstyle="round,pad=0,rounding_size=1.4",
        linewidth=0.9, edgecolor=BLUE, facecolor=BLUE_FILL,
        linestyle=(0, (3.5, 2.4))))
    ax.text(75.25, cy, textwrap.fill(right, WRAP_R), ha="center", va="center",
            color="#12314f", fontsize=7.4, linespacing=1.25)

ax.add_patch(FancyBboxPatch(
    (2.5, 2.5), 95.0, 8.0,
    boxstyle="round,pad=0,rounding_size=1.4",
    linewidth=1.1, edgecolor=BLUE, facecolor="white",
    linestyle=(0, (4, 2.6))))
ax.text(50.0, 6.5, "Where, in this architecture, is the reasoning described?",
        ha="center", va="center", color=BLUE, fontsize=9.2, fontweight="bold")

OUT = pathlib.Path(__file__).resolve().parent
DOC = OUT.parent / "media"

fig.tight_layout(pad=0.25)
# PNG for the manuscript; PDF and SVG stay editable for derived papers and slides
fig.savefig(DOC / "image4.png", dpi=400, facecolor="white")
fig.savefig(OUT / "figure3_lending_chain.pdf", facecolor="white")
fig.savefig(OUT / "figure3_lending_chain.svg", facecolor="white")
print("wrote", DOC / "image4.png", "and figure3_lending_chain.pdf/.svg")
