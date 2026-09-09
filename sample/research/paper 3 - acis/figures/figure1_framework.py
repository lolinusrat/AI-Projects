"""Figure 1 — how the six dimensions integrate four separate evaluation streams.

The figure has to earn its space by showing *integration*, not a relabelling of
concerns that already had names. It therefore shows three things a list of six
boxes cannot:

  left    the four literature streams (plus engineering practice) that today
          evaluate an enterprise AI system one component at a time
  centre  the compound system on which all of them actually depend, so the
          reader sees why the streams are not independent
  right   the six dimensions, each tagged with the streams it draws on. The
          tags are deliberately many-to-many: one stream feeds several
          dimensions and most dimensions draw on more than one stream, which
          is what distinguishes integration from renaming
  arrows  double-headed connectors between neighbouring dimensions - the
          trade-offs that only become visible once the concerns are assessed
          on one system
  bottom  the continuous evaluation lifecycle

Run with the interpreter that has matplotlib:
  "…/Adaptive_Multi-Agent_Code_Review_System/.venv/bin/python3" figure1_framework.py
"""
import pathlib
import textwrap

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

SLATE, SLATE_LIGHT, INK = "#3f4b5b", "#6b7686", "#1c232d"
HAIR = "#d6dae1"

# one colour per evidence stream; reused for the tags inside the dimensions
STREAMS = [
    ("M", "Model\nevaluation",            "#1f5faa", "#e8f0fe"),
    ("R", "RAG\nevaluation",              "#0f766e", "#ccfbf1"),
    ("G", "Responsible AI\nand governance", "#b45309", "#fef3c7"),
    ("O", "Operations\nand SRE",          "#15803d", "#dcfce7"),
    ("P", "Engineering\npractice",           "#475569", "#f1f5f9"),
]
SC = {k: (edge, fill) for k, _, edge, fill in STREAMS}

# dimension -> streams it draws on (deliberately many-to-many)
DIMS = [
    ("Quality",                       ["M", "R"]),
    ("Knowledge and\nEvidence",       ["R", "P"]),
    ("Trust and\nControl",            ["G", "P"]),
    ("Performance",                   ["O"]),
    ("Reliability",                   ["O", "P"]),
    ("Economic and\nBusiness Value",  ["O", "P"]),
]

for fam in ("Arial", "DejaVu Sans"):
    try:
        matplotlib.font_manager.findfont(fam, fallback_to_default=False)
        plt.rcParams["font.family"] = fam
        break
    except Exception:
        continue

# drawn at the width it is placed at in the manuscript (6.3in), so that no
# annotation is shrunk below a legible print size
fig, ax = plt.subplots(figsize=(6.3, 3.2))
ax.set_xlim(0, 100)
ax.set_ylim(0, 100)
ax.axis("off")


def chip(x, y, key, w=3.6, h=3.2, fs=4.6):
    """Small tag identifying an evidence stream."""
    edge, fill = SC[key]
    ax.add_patch(FancyBboxPatch(
        (x, y), w, h, boxstyle="round,pad=0,rounding_size=0.7",
        linewidth=0.7, edgecolor=edge, facecolor=fill, zorder=3))
    ax.text(x + w / 2, y + h / 2, key, ha="center", va="center", fontsize=fs,
            color=edge, fontweight="bold", zorder=4)


# ---------------------------------------------------------------- headings
ax.text(12.0, 96.5, "E V A L U A T E D   S E P A R A T E L Y", ha="center",
        va="center", fontsize=5.8, color=SLATE_LIGHT, fontweight="bold")
ax.text(70.0, 96.5, "A S S E S S E D   T O G E T H E R   O N   O N E   S Y S T E M",
        ha="center", va="center", fontsize=5.8, color="#1f5faa", fontweight="bold")

# ------------------------------------------- left: today's evidence streams
sw, sh, sgap = 21.0, 7.2, 1.9
sx, stop = 1.5, 92.0
stream_mid = []
for i, (key, label, edge, fill) in enumerate(STREAMS):
    y = stop - i * (sh + sgap)
    ax.add_patch(FancyBboxPatch(
        (sx, y - sh), sw, sh, boxstyle="round,pad=0,rounding_size=1.1",
        linewidth=0.9, edgecolor=edge, facecolor=fill))
    chip(sx + 1.2, y - sh / 2 - 1.6, key)
    ax.text(sx + 6.4, y - sh / 2, label, ha="left", va="center", fontsize=5.8,
            color=INK, linespacing=1.2)
    stream_mid.append(y - sh / 2)
BOT = stop - 4 * (sh + sgap) - sh          # = 48.4

# ------------------------------------- centre: the one system they all touch
CX, CW = 25.5, 13.2
ax.add_patch(FancyBboxPatch(
    (CX, BOT), CW, stop - BOT, boxstyle="round,pad=0,rounding_size=1.3",
    linewidth=1.2, edgecolor=SLATE, facecolor="white"))
ax.text(CX + CW / 2, stop - 4.4, "Enterprise\nAI system", ha="center", va="center",
        fontsize=6.8, color=INK, fontweight="bold", linespacing=1.25)
ax.plot([CX + 2.0, CX + CW - 2.0], [stop - 8.6, stop - 8.6], color=HAIR, lw=0.8)
PARTS = ["foundation model", "retrieval and index", "agents and tools",
         "enterprise data", "policy guardrails", "infrastructure"]
for i, p in enumerate(PARTS):
    ax.text(CX + CW / 2, stop - 12.2 - i * 5.2, textwrap.fill(p, 15),
            ha="center", va="center", fontsize=5.0, color=SLATE, linespacing=1.15)

# each stream inspects a slice of that one system
for y in stream_mid:
    ax.add_patch(FancyArrowPatch(
        (sx + sw + 0.4, y), (CX - 0.5, y), arrowstyle="-|>", mutation_scale=4.6,
        linewidth=0.7, color=SLATE_LIGHT, shrinkA=0, shrinkB=0,
        linestyle=(0, (2.4, 1.8))))

# ------------------------------------ right: six dimensions, tagged and linked
dw, dh, dgx, dgy = 18.0, 17.6, 1.7, 3.6
dx0, dy0 = 41.5, 92.0
cells = []
for i, (name, keys) in enumerate(DIMS):
    r, c = divmod(i, 3)
    x = dx0 + c * (dw + dgx)
    y = dy0 - r * (dh + dgy)
    ax.add_patch(FancyBboxPatch(
        (x, y - dh), dw, dh, boxstyle="round,pad=0,rounding_size=1.2",
        linewidth=1.0, edgecolor="#1f5faa", facecolor="#f7faff"))
    ax.text(x + dw / 2, y - 6.6, name, ha="center", va="center", fontsize=6.6,
            color=INK, fontweight="bold", linespacing=1.2)
    ax.plot([x + 2.4, x + dw - 2.4], [y - dh + 6.9, y - dh + 6.9],
            color=HAIR, lw=0.7)
    ax.text(x + dw / 2, y - dh + 4.7, "draws on", ha="center", va="center",
            fontsize=4.8, color=SLATE_LIGHT, style="italic")
    cw_ = len(keys) * 3.6 + (len(keys) - 1) * 1.0
    for j, k in enumerate(keys):
        chip(x + dw / 2 - cw_ / 2 + j * 4.6, y - dh + 0.8, k)
    cells.append((x, y, r, c))

# the system feeds the whole set, not one dimension at a time
JOIN = dx0 - 2.0
ax.plot([CX + CW, JOIN], [(stop + BOT) / 2] * 2, color=SLATE_LIGHT, lw=1.1)
ax.plot([JOIN, JOIN], [dy0 - dh / 2, dy0 - dh - dgy - dh / 2],
        color=SLATE_LIGHT, lw=1.1)
for x, y, r, c in cells:
    if c == 0:
        ax.add_patch(FancyArrowPatch(
            (JOIN, y - dh / 2), (x - 0.4, y - dh / 2), arrowstyle="-|>",
            mutation_scale=5.0, linewidth=1.1, color=SLATE_LIGHT,
            shrinkA=0, shrinkB=0))

# trade-offs between neighbouring dimensions
TRADE = "#94a3b8"
for r in (0, 1):
    for c in (0, 1):
        x = dx0 + c * (dw + dgx) + dw
        y = dy0 - r * (dh + dgy) - dh / 2
        ax.add_patch(FancyArrowPatch(
            (x + 0.15, y), (x + dgx - 0.15, y), arrowstyle="<|-|>",
            mutation_scale=4.6, linewidth=0.9, color=TRADE,
            shrinkA=0, shrinkB=0))
for c in (0, 1, 2):
    x = dx0 + c * (dw + dgx) + dw / 2
    ax.add_patch(FancyArrowPatch(
        (x, dy0 - dh - 0.15), (x, dy0 - dh - dgy + 0.15), arrowstyle="<|-|>",
        mutation_scale=4.6, linewidth=0.9, color=TRADE, shrinkA=0, shrinkB=0))

# one legend line, so nothing collides at print size
ax.text(50.0, BOT - 3.6,
        "one unit of analysis   ·   M R G O P = the evidence stream each dimension "
        "draws on   ·   double-headed arrow = trade-off, so dimensions are scored jointly",
        ha="center", va="center", fontsize=5.0, color=SLATE_LIGHT, style="italic")

# --------------------------------------------------- lifecycle band beneath
ax.plot([1.5, 98.5], [40.0, 40.0], color=HAIR, lw=0.9)
ax.text(50, 36.6, "A L L   S I X ,   A T   E V E R Y   L I F E C Y C L E   S T A G E",
        ha="center", va="center", fontsize=5.8, color=SLATE_LIGHT,
        fontweight="bold")

stages = ["Development", "Testing", "Pre-Production", "Production", "Monitoring"]
bw, bgap = 17.5, 2.6
bx = (100 - (len(stages) * bw + (len(stages) - 1) * bgap)) / 2
for i, s in enumerate(stages):
    x = bx + i * (bw + bgap)
    ax.add_patch(FancyBboxPatch(
        (x, 19.5), bw, 10.5, boxstyle="round,pad=0,rounding_size=1.2",
        linewidth=0.9, edgecolor=SLATE, facecolor="white"))
    ax.text(x + bw / 2, 24.7, textwrap.fill(s, 12), ha="center", va="center",
            fontsize=6.4, color=INK, linespacing=1.15)
    if i < len(stages) - 1:
        ax.add_patch(FancyArrowPatch(
            (x + bw, 24.7), (x + bw + bgap - 0.3, 24.7), arrowstyle="-|>",
            mutation_scale=5.2, linewidth=0.9, color=SLATE_LIGHT,
            shrinkA=0, shrinkB=0))

last_c = bx + 4 * (bw + bgap) + bw / 2
first_c = bx + bw / 2
ax.plot([last_c, last_c], [19.5, 12.5], color=SLATE_LIGHT, lw=0.9, ls=(0, (3.2, 2.2)))
ax.plot([last_c, first_c], [12.5, 12.5], color=SLATE_LIGHT, lw=0.9, ls=(0, (3.2, 2.2)))
ax.add_patch(FancyArrowPatch(
    (first_c, 12.5), (first_c, 19.2), arrowstyle="-|>", mutation_scale=5.2,
    linewidth=0.9, color=SLATE_LIGHT, shrinkA=0, shrinkB=0,
    linestyle=(0, (3.2, 2.2))))
ax.text(50, 9.4, "measurements feed back into the next iteration", ha="center",
        va="center", fontsize=5.2, color=SLATE_LIGHT, style="italic")

OUT = pathlib.Path(__file__).resolve().parent
DOC = OUT.parent / "media"
DOC.mkdir(exist_ok=True)
fig.tight_layout(pad=0.12)
fig.savefig(DOC / "figure1_framework.png", dpi=400, facecolor="white")
fig.savefig(OUT / "figure1_framework.pdf", facecolor="white")
fig.savefig(OUT / "figure1_framework.svg", facecolor="white")
print("wrote figure1_framework (png/pdf/svg)")
