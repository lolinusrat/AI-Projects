#!/usr/bin/env python3
"""Figure 4 — worked Reasoning View for the lending decision.

Transcribed from the frozen worked instance in reasoning-viewpoint-spec.md §7.
No new analysis; this is a rendering of an existing specified example.

The organising idea is the metamodel's own claim that a reasoning structure has
TWO paths converging on one outcome — an evidential path (Participant produces
Contribution, which reliesOn Evidence) and an authority path (Participant
holdsAuthority, which governs the Outcome) — and that C5 requires both to be
reconstructable. Conventional component-and-workflow views draw the first and
not the second. The figure is laid out to make that split legible at a glance.
"""
import os
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch
from matplotlib.lines import Line2D

FIGDIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "media")
plt.rcParams.update({"font.family": "serif",
                     "font.serif": ["Times New Roman", "DejaVu Serif"],
                     "pdf.fonttype": 42, "svg.fonttype": "none"})

fig, ax = plt.subplots(figsize=(7.1, 4.5))
ax.set_xlim(0, 100); ax.set_ylim(0, 64); ax.axis("off")

def box(x, y, w, h, lines, fc="white", ec="black", lw=0.7, ls="-", fs=5.9, tc="black"):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.5,rounding_size=1.2",
                                facecolor=fc, edgecolor=ec, linewidth=lw, linestyle=ls))
    ax.text(x + w/2, y + h/2, "\n".join(lines), ha="center", va="center",
            fontsize=fs, linespacing=1.32, color=tc)
    return (x, y, w, h)

def edge(a, b, style="-", lw=0.7, color="black", rad=0.0, label=None, lx=0.5, dy=0.9,
         anchor=None):
    """anchor: None = auto by relative position; or an explicit (side_a, side_b) pair
    from {"L","R","T","B"}. Auto-routing never crosses a box interior."""
    ax1, ay1, aw, ah = a; bx1, by1, bw, bh = b
    acx, acy = ax1 + aw/2, ay1 + ah/2
    bcx, bcy = bx1 + bw/2, by1 + bh/2
    def pt(nx, ny, nw, nh, side):
        return {"L": (nx, ny + nh/2), "R": (nx + nw, ny + nh/2),
                "T": (nx + nw/2, ny + nh), "B": (nx + nw/2, ny)}[side]
    if anchor:
        sa, sb = anchor
    elif abs(bcx - acx) >= abs(bcy - acy):
        sa, sb = ("R", "L") if bcx > acx else ("L", "R")
    else:
        sa, sb = ("T", "B") if bcy > acy else ("B", "T")
    p1 = pt(ax1, ay1, aw, ah, sa); p2 = pt(bx1, by1, bw, bh, sb)
    ax.add_patch(FancyArrowPatch(p1, p2, arrowstyle="-|>", mutation_scale=7,
                                 linewidth=lw, linestyle=style, color=color,
                                 connectionstyle=f"arc3,rad={rad}",
                                 shrinkA=1.5, shrinkB=1.5))
    if label:
        mx = p1[0] + (p2[0]-p1[0])*lx; my = p1[1] + (p2[1]-p1[1])*lx + dy
        ax.text(mx, my, label, fontsize=4.9, style="italic", ha="center",
                va="center", color=color,
                bbox=dict(boxstyle="round,pad=0.10", fc="white", ec="none"))

# ---------------- band labels ----------------
ax.text(1, 60.5, "EVIDENTIAL PATH", fontsize=6.2, weight="bold", color="0.35")
ax.text(1, 15.6, "AUTHORITY PATH", fontsize=6.2, weight="bold", color="0.35")
ax.plot([0, 100], [20.5, 20.5], color="0.8", lw=0.6, ls=(0, (4, 3)))

# ---------------- evidence ----------------
E1 = box(1, 48.5, 17.5, 8.4, ["Evidence  E1", "Application documents",
                              "provenance: applicant submission", "asAt: submission timestamp"], fc="0.955")
E2 = box(1, 38.2, 17.5, 8.4, ["Evidence  E2", "Customer history",
                              "provenance: knowledge layer", "asAt: as-of date"], fc="0.955")
E3 = box(1, 27.9, 17.5, 8.4, ["Evidence  E3", "Exposure records",
                              "provenance: core banking", "asAt: as-of date"], fc="0.955")

# ---------------- contributions ----------------
C1 = box(24, 49.2, 21, 7.4, ["$\\bf{LLM\\ interpreter}$  (model)", "StructuredCase",
                             "inference · confidence reported"])
C2 = box(24, 39.6, 21, 7.4, ["$\\bf{Credit\\!-\\!risk\\ model}$  (model)", "CreditRiskEstimate",
                             "estimate · confidence required"])
C3 = box(24, 30.0, 21, 7.4, ["$\\bf{Fraud\\ model}$  (model)", "FraudIndicator",
                             "estimate · confidence required"])
C4 = box(24, 21.4, 21, 6.6, ["$\\bf{Policy\\ engine}$  (deterministic)", "EligibilityConstraint",
                             "constraint · policy version"])
C5 = box(52.5, 39.6, 20, 7.4, ["$\\bf{Decision\\ service}$", "DecisionOrReferral",
                               "assertion"])
C6 = box(52.5, 49.2, 20, 7.4, ["$\\bf{Credit\\ officer}$  (human)", "OfficerJudgment",
                               "judgment · accountability:", "delegated-decision"])

# ---------------- containment ----------------
B = box(77.5, 30.0, 20.5, 17.0,
        ["$\\bf{Containment\\ boundaries}$", "",
         "B1  policy enforcement", "deterministic · non-bypassable", "",
         "B2  referral rules", "deterministic · non-bypassable", "",
         "B3  officer approval", "accountable-human"], fc="0.90", lw=1.1)

# ---------------- outcome ----------------
O = box(77.5, 19.0, 20.5, 8.6, ["$\\bf{Outcome}$   LendingDecision",
                                "committedTo: core banking",
                                "accountableParticipant: credit officer",
                                "(referred) / lending governance"], lw=1.3)

# ---------------- authority ----------------
A1 = box(24, 9.8, 21, 7.2, ["Authority  A1  —  policy engine", "level: binding · limit: none",
                            "grantedBy: credit risk committee"], ls=(0, (3, 2)), fc="0.97")
A2 = box(48.5, 9.8, 24, 7.2, ["Authority  A2  —  decision service",
                              "level: determinative · limit: must not",
                              "commit where referral triggered"], ls=(0, (3, 2)), fc="0.97")
A3 = box(24, 0.6, 48.5, 7.2, ["Authority  A3  —  credit officer      level: delegated · "
                              "limit: referred cases only; may not override A1",
                              "grantedBy: lending delegation framework"], ls=(0, (3, 2)), fc="0.97")

# ---------------- edges ----------------
for c, e, r in ((C1, E1, 0.0), (C2, E2, 0.0), (C2, E3, -0.16),
                (C3, E2, 0.14), (C3, E1, 0.30)):
    edge(c, e, style=(0, (2.5, 2)), rad=r, color="0.45", anchor=("L", "R"))
ax.text(21.2, 57.6, "reliesOn", fontsize=5.0, style="italic", color="0.45", ha="center")

edge(C1, C2, rad=0.0, anchor=("B", "T"), label="contributesTo", lx=0.5, dy=0.0)
edge(C1, C3, rad=-0.34, anchor=("R", "R"))
edge(C2, C5, label="contributesTo", lx=0.45, dy=1.2)
edge(C3, C5, rad=-0.10, anchor=("R", "B"))
edge(C4, C5, style=(0, (1, 1.6)), lw=0.9, anchor=("R", "B"),
     label="constrains", lx=0.42, dy=1.1)
edge(C5, C6, rad=0.0, anchor=("T", "B"), label="escalatesTo", lx=0.5, dy=0.0)
edge(C6, B, lw=1.0, color="0.25", anchor=("R", "T"))
edge(C5, B, lw=1.0, color="0.25", anchor=("R", "L"),
     label="passesThrough", lx=0.5, dy=1.3)
edge(B, O, lw=1.1, color="0.25", anchor=("B", "T"))
edge(A1, O, style=(0, (3, 2)), color="0.35", rad=-0.10, anchor=("R", "B"))
edge(A2, O, style=(0, (3, 2)), color="0.35", rad=-0.12, anchor=("R", "B"))
edge(A3, O, style=(0, (3, 2)), color="0.35", rad=-0.22, anchor=("R", "B"))
ax.text(88.0, 14.2, "holdsAuthority · governs", fontsize=5.0, style="italic",
        color="0.35", ha="center",
        bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none"))

# ---------------- legend ----------------
ax.legend(handles=[
    Line2D([], [], color="black", lw=0.8, label="contributesTo"),
    Line2D([], [], color="0.3", lw=0.8, ls=(0, (2.5, 2)), label="reliesOn"),
    Line2D([], [], color="black", lw=0.9, ls=(0, (1, 1.6)), label="constrains"),
    Line2D([], [], color="0.25", lw=1.1, label="passesThrough"),
    Line2D([], [], color="0.3", lw=0.8, ls=(0, (3, 2)), label="holdsAuthority / governs"),
], loc="lower right", bbox_to_anchor=(1.005, -0.055), ncol=5, frameon=False,
   fontsize=5.6, handlelength=2.1, columnspacing=1.3)

fig.subplots_adjust(left=0.004, right=0.996, top=0.995, bottom=0.055)
for ext in ("pdf", "svg"):
    fig.savefig(os.path.join(FIGDIR, f"figure4_lending_view.{ext}"), bbox_inches="tight")
fig.savefig(os.path.join(FIGDIR, "figure4_lending_view.png"), dpi=600, bbox_inches="tight")
print("wrote figure4_lending_view.{pdf,svg,png}")
