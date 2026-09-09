"""Figure 4 — proposed research progression.

Recreated to match media/image3.png, with two changes: the conditional artefact is
relabelled "Prototype / reference implementation" (design science: the prototype
supports evaluation, it is not the contribution), and the canvas is sized so the
labels stay legible at the 4.8in LNCS text width.
"""
import pathlib

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

SLATE = "#3f4b5b"
SLATE_LIGHT = "#6b7686"
BLUE = "#1f5faa"
BLUE_FILL = "#eaf1fa"
GREY_TEXT = "#6b7686"

for fam in ("Arial", "DejaVu Sans"):  # Helvetica.ttc has no separate bold face
    try:
        matplotlib.font_manager.findfont(fam, fallback_to_default=False)
        plt.rcParams["font.family"] = fam
        break
    except Exception:
        continue

fig, ax = plt.subplots(figsize=(6.0, 3.2))
ax.set_xlim(0, 100)
ax.set_ylim(0, 100)
ax.axis("off")

LX, LW = 3.0, 44.0          # left column
CX = LX + LW / 2
BH = 14.0


def box(cy, title, sub=None, accent=False, dashed=False,
        x=LX, w=LW, h=BH, bold=False):
    ax.add_patch(FancyBboxPatch(
        (x, cy - h / 2), w, h,
        boxstyle="round,pad=0,rounding_size=1.6",
        linewidth=1.1,
        edgecolor=BLUE if accent else SLATE,
        facecolor=BLUE_FILL if accent else "white",
        linestyle=(0, (4, 2.6)) if dashed else "solid"))
    if sub:
        ax.text(x + w / 2, cy + 2.6, title, ha="center", va="center",
                color="#1c232d", fontsize=8.4,
                fontweight="bold" if bold else "normal")
        ax.text(x + w / 2, cy - 3.4, sub, ha="center", va="center",
                color=GREY_TEXT, fontsize=7.0)
    else:
        ax.text(x + w / 2, cy, title, ha="center", va="center",
                color="#1c232d", fontsize=8.4,
                fontweight="bold" if bold else "normal")


def arrow(x0, y0, x1, y1, dashed=False):
    ax.add_patch(FancyArrowPatch(
        (x0, y0), (x1, y1), arrowstyle="-|>", mutation_scale=8,
        linewidth=1.0, color=SLATE_LIGHT, shrinkA=0, shrinkB=0,
        linestyle=(0, (3.5, 2.4)) if dashed else "solid"))


rows = [92.0, 74.0, 56.0, 38.0]
box(rows[0], "Research problem")
box(rows[1], "Evidence-based research position")
box(rows[2], "Architectural contribution",
    "principles, abstractions, conceptual model", accent=True, bold=True)
box(rows[3], "Reference architecture", accent=True, bold=True)
box(8.0, "Evaluation", "scenarios · comparison · expert review")

for a, b in zip(rows, rows[1:]):
    arrow(CX, a - BH / 2, CX, b + BH / 2 + 0.2)
arrow(CX, rows[3] - BH / 2, CX, 8.0 + BH / 2 + 0.2)

# conditional prototype, off to the right
PX, PW = 53.0, 45.0
box(23.0, "Prototype / reference implementation",
    "provisional, where appropriate", dashed=True, x=PX, w=PW)

ax.plot([LX + LW, 50.5], [rows[3], rows[3]], color=SLATE_LIGHT, lw=1.0,
        linestyle=(0, (3.5, 2.4)))
ax.plot([50.5, 50.5], [rows[3], 23.0], color=SLATE_LIGHT, lw=1.0,
        linestyle=(0, (3.5, 2.4)))
arrow(50.5, 23.0, PX - 0.3, 23.0, dashed=True)
ax.text(62.0, 33.5, "W H E R E   A P P R O P R I A T E", ha="left", va="center",
        color=SLATE_LIGHT, fontsize=6.0, fontweight="bold")

ax.plot([PX + PW / 2, PX + PW / 2], [23.0 - BH / 2, 8.0], color=SLATE_LIGHT,
        lw=1.0, linestyle=(0, (3.5, 2.4)))
arrow(PX + PW / 2, 8.0, LX + LW + 0.3, 8.0, dashed=True)
ax.text(78.0, 12.5, "S U P P O R T S   E V A L U A T I O N", ha="left", va="center",
        color=SLATE_LIGHT, fontsize=6.0, fontweight="bold")

OUT = pathlib.Path(__file__).resolve().parent
DOC = OUT.parent / "media"

fig.tight_layout(pad=0.25)
# PNG for the manuscript; PDF and SVG stay editable for derived papers and slides
fig.savefig(DOC / "image3.png", dpi=400, facecolor="white")
fig.savefig(OUT / "figure4_research_progression.pdf", facecolor="white")
fig.savefig(OUT / "figure4_research_progression.svg", facecolor="white")
print("wrote", DOC / "image3.png", "and figure4_research_progression.pdf/.svg")
