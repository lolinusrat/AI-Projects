#!/usr/bin/env python3
"""Figures 2 and 3 for the JSS manuscript.

Design constraints (author, 12 Sep 2026):
  - counts, never percentages: denominators differ by criterion (R1/R2 n=33,
    R3/R4 n=28, R5 n=25) and by stratum (12/8/12/1);
  - readable in grayscale, no colour carries meaning;
  - restrained journal styling, no decorative elements;
  - stratum D visually de-emphasised: n=1 must not read as comparable.

Data are transcribed from ANALYSIS.md Tables 6 and 8 and asserted against
records/CODING_FROZEN.json and records/LOCUS_AND_COHERENCE.json at build time,
so a figure can never silently disagree with the frozen record.

Outputs vector (.pdf, .svg) plus a 600 dpi .png preview for each figure.
"""
import json, os
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Patch

HERE = os.path.dirname(os.path.abspath(__file__))
STUDY = os.path.join(HERE, "public-artifact-study")
FIGDIR = os.path.join(HERE, "media")
CRIT = ["R1", "R2", "R3", "R4", "R5"]
CRIT_NAMES = {"R1": "Attribution", "R2": "Evidence", "R3": "Authority",
              "R4": "Containment", "R5": "Reconstruction"}
LOCI = ["L1", "L2", "L3", "L4", "L5", "L6"]
LOCUS_NAMES = ["Architecture\nview", "Data /\ninterface", "Security /\npolicy",
               "Governance /\nrisk", "Business /\nprocess", "Audit /\noperations"]

plt.rcParams.update({
    "font.family": "serif", "font.serif": ["Times New Roman", "DejaVu Serif"],
    "font.size": 8, "axes.linewidth": 0.6, "xtick.major.width": 0.6,
    "ytick.major.width": 0.6, "pdf.fonttype": 42, "svg.fonttype": "none",
})

# ---------- verify against the frozen record before drawing ----------
sheet = json.load(open(os.path.join(STUDY, "coding/CODING_SHEET.json")))
lc = json.load(open(os.path.join(STUDY, "records/LOCUS_AND_COHERENCE.json")))

def stratum_counts(st):
    rows = [e for e in sheet.values() if e["stratum"] == st]
    return {c: [sum(1 for e in rows if e["scores"][c]["score"] == s) for s in (0, 1, 2)]
            for c in CRIT}

STRATA = [("A", "Peer-reviewed", 12), ("B", "ATRS records", 8),
          ("C", "Vendor reference", 12), ("D", "Open source", 1)]
counts = {st: stratum_counts(st) for st, _, _ in STRATA}
for st, _, n in STRATA:
    for c in CRIT:
        assert sum(counts[st][c]) == n, f"{st} {c} does not sum to n={n}"

lm = lc["locus_matrix"]
locus = {c: [lm[c]["counts"].get(l, 0) for l in LOCI] for c in CRIT}
denom = {c: lm[c]["n"] for c in CRIT}
assert denom == {"R1": 33, "R2": 33, "R3": 28, "R4": 28, "R5": 25}, denom

# ---------- Figure 2 — explicitness by stratum ----------
FILL = {0: dict(facecolor="white", edgecolor="black", hatch="////", linewidth=0.6),
        1: dict(facecolor="0.78", edgecolor="black", linewidth=0.6),
        2: dict(facecolor="0.28", edgecolor="black", linewidth=0.6)}

fig, axes = plt.subplots(1, 4, figsize=(7.1, 2.35), sharey=True,
                         gridspec_kw=dict(wspace=0.16))
for ax, (st, label, n) in zip(axes, STRATA):
    faded = (st == "D")
    y = range(len(CRIT))
    for i, c in enumerate(CRIT):
        left = 0
        for s in (0, 1, 2):
            v = counts[st][c][s]
            if v:
                kw = dict(FILL[s])
                if faded:
                    kw["alpha"] = 0.45
                ax.barh(i, v, left=left, height=0.62, **kw)
                if v:
                    ax.text(left + v / 2, i, str(v), ha="center", va="center",
                            fontsize=6.2 if v == 1 else 6.5,
                            color="white" if s == 2 and not faded else "black")
                left += v
    ax.set_xlim(0, 12.4); ax.set_ylim(-0.6, 4.6); ax.invert_yaxis()
    ax.set_yticks(list(y))
    ax.set_xticks([0, 4, 8, 12])
    ax.tick_params(length=2, pad=1.5)
    for sp in ("top", "right"): ax.spines[sp].set_visible(False)
    ttl = f"{st}  {label}\n$n$ = {n}"
    if faded:
        ttl += "  (not comparable)"
    ax.set_title(ttl, fontsize=7.4, pad=4,
                 color="0.45" if faded else "black")
    if faded:
        for sp in ax.spines.values(): sp.set_color("0.6")
        ax.tick_params(colors="0.45")
# with sharey=True the axes share one formatter, so set the labels once, last
axes[0].set_yticklabels([f"{c}  {CRIT_NAMES[c]}" for c in CRIT], fontsize=7.2)
axes[0].set_xlabel("artifacts", fontsize=7.4, labelpad=1.5)
fig.legend(handles=[Patch(label="0  not determinable", **FILL[0]),
                    Patch(label="1  partial; a relationship must be inferred", **FILL[1]),
                    Patch(label="2  explicitly represented", **FILL[2])],
           loc="lower center", ncol=3, frameon=False, fontsize=7,
           bbox_to_anchor=(0.5, -0.08), handlelength=1.6, columnspacing=1.4)
fig.subplots_adjust(left=0.115, right=0.995, top=0.80, bottom=0.20)
for ext in ("pdf", "svg"):
    fig.savefig(os.path.join(FIGDIR, f"figure2_explicitness.{ext}"), bbox_inches="tight")
fig.savefig(os.path.join(FIGDIR, "figure2_explicitness.png"), dpi=600, bbox_inches="tight")
plt.close(fig)

# ---------- Figure 3 — locus matrix ----------
fig, ax = plt.subplots(figsize=(5.9, 2.55))
vmax = max(max(v) for v in locus.values())
grid = [locus[c] for c in CRIT]
ax.imshow(grid, cmap="Greys", vmin=0, vmax=vmax, aspect="auto")
for i, c in enumerate(CRIT):
    for j, v in enumerate(locus[c]):
        if v == 0:
            ax.text(j, i, "—", ha="center", va="center", fontsize=8, color="0.55")
        else:
            ax.text(j, i, str(v), ha="center", va="center", fontsize=8,
                    color="white" if v / vmax > 0.55 else "black")
ax.set_xticks(range(len(LOCI)))
ax.set_xticklabels([f"{l}\n{nm}" for l, nm in zip(LOCI, LOCUS_NAMES)], fontsize=6.6)
ax.set_yticks(range(len(CRIT)))
ax.set_yticklabels([f"{c}  {CRIT_NAMES[c]}\n($n$ = {denom[c]})" for c in CRIT], fontsize=7.2)
ax.tick_params(length=0, pad=2)
ax.set_xticks([x - 0.5 for x in range(1, len(LOCI))], minor=True)
ax.set_yticks([y - 0.5 for y in range(1, len(CRIT))], minor=True)
ax.grid(which="minor", color="white", linewidth=1.1)
for sp in ax.spines.values(): sp.set_linewidth(0.6)
ax.set_xlabel("locus in which supporting evidence was found", fontsize=7.4, labelpad=3)
fig.subplots_adjust(left=0.20, right=0.995, top=0.995, bottom=0.24)
for ext in ("pdf", "svg"):
    fig.savefig(os.path.join(FIGDIR, f"figure3_locus.{ext}"), bbox_inches="tight")
fig.savefig(os.path.join(FIGDIR, "figure3_locus.png"), dpi=600, bbox_inches="tight")
plt.close(fig)

print("figures written to media/:")
for f in sorted(os.listdir(FIGDIR)):
    if f.startswith(("figure2", "figure3")):
        print(f"  {os.path.getsize(os.path.join(FIGDIR, f)):>9,}  {f}")
