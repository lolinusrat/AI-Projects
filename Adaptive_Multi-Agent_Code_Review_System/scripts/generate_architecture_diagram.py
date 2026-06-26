"""Render the architecture diagram as a PNG.

Node TYPE is encoded by colour (see legend):
  * Agentic node       — makes an LLM call   (purple)
  * Deterministic node — no LLM              (slate)
  * State boundary     — dashed              (checkpointed state + HITL pause)

Run: uv run python scripts/generate_architecture_diagram.py
Output: assets/architecture_diagram.png
"""

from __future__ import annotations

from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Circle, FancyArrowPatch, FancyBboxPatch

OUT = Path(__file__).resolve().parents[1] / "assets" / "architecture_diagram.png"

INK = "#1f2933"
MUTE = "#6b7280"
AGENTIC = "#6d28d9"
AGENTIC_BG = "#f1ecfe"
DET = "#334155"
DET_BG = "#eaeff4"
EXT = "#1f9d57"
EXT_BG = "#e9f7ee"
STATE = "#0ea5e9"
PAUSE = "#b45309"


def _box(ax, x, y, w, h, *, fc="white", ec="#d0d5dd", lw=1.3, radius=0.8, ls="-"):
    ax.add_patch(
        FancyBboxPatch(
            (x, y), w, h,
            boxstyle=f"round,pad=0.02,rounding_size={radius}",
            facecolor=fc, edgecolor=ec, linewidth=lw, linestyle=ls, zorder=2,
        )
    )


def _text(ax, x, y, s, *, size=9, color=INK, weight="normal", ha="center", va="center", style="normal"):
    ax.text(x, y, s, fontsize=size, color=color, fontweight=weight, ha=ha, va=va,
            zorder=5, fontstyle=style)


def _badge(ax, x, y, n, color):
    ax.add_patch(Circle((x, y), 1.25, facecolor=color, edgecolor="white", linewidth=1.6, zorder=6))
    _text(ax, x, y, str(n), size=8, color="white", weight="bold")


def _node(ax, cx, cy, w, h, title, sub, ntype, *, number=None):
    """Centred typed node. ntype in {'agentic','deterministic','external'}."""
    palette = {"agentic": (AGENTIC, AGENTIC_BG), "deterministic": (DET, DET_BG), "external": (EXT, EXT_BG)}
    ec, fc = palette[ntype]
    x, y = cx - w / 2, cy - h / 2
    _box(ax, x, y, w, h, fc=fc, ec=ec, lw=1.6)
    if number is not None:
        _badge(ax, x + 1.7, y + h - 0.2, number, ec)
    _text(ax, cx, cy + (1.2 if sub else 0), title, size=9.2, weight="bold", color=INK)
    if sub:
        _text(ax, cx, cy - 1.7, sub, size=7, color=MUTE)


def _arrow(ax, p0, p1, *, color="#9aa3af", lw=1.5, rad=0.0):
    ax.add_patch(
        FancyArrowPatch(
            p0, p1, arrowstyle="-|>", mutation_scale=12, color=color, linewidth=lw,
            zorder=1, shrinkA=3, shrinkB=3, connectionstyle=f"arc3,rad={rad}",
        )
    )


def _swatch(ax, x, y, fc, ec, label, *, dashed=False):
    _box(ax, x, y, 3.4, 2.4, fc=fc, ec=ec, lw=1.5, radius=0.5, ls="--" if dashed else "-")
    _text(ax, x + 4.2, y + 1.2, label, size=8, ha="left")


def build() -> None:
    OUT.parent.mkdir(parents=True, exist_ok=True)
    fig, ax = plt.subplots(figsize=(14, 14))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis("off")

    _text(ax, 50, 97.8, "Adaptive Multi-Agent Code Review System", size=15, weight="bold")
    # Legend — node-type swatches (row 1) + the numbered-badge meaning (row 2).
    _swatch(ax, 9, 94.3, AGENTIC_BG, AGENTIC, "Agentic node (LLM)")
    _swatch(ax, 38, 94.3, DET_BG, DET, "Deterministic node (no LLM)")
    _swatch(ax, 72, 94.3, "white", STATE, "State boundary / pause", dashed=True)
    _badge(ax, 10.2, 91.2, "1", AGENTIC)
    _text(ax, 12.5, 91.2, "numbered badge = step order within the chosen path  (heavy: 1→2→3 · light: 1)",
          size=7.5, ha="left")

    # External input — brokered by the Git/Filesystem MCP server
    _node(ax, 50, 87, 34, 5, "Git/Filesystem MCP Server", "git_clone · list_directory · read_file (stdio)", "external")
    _arrow(ax, (50, 84.5), (50, 82.2))
    _text(ax, 50, 83.4, "lazy reads (no corpus in state)", size=6.5, color=MUTE, style="italic")

    # Checkpointed-state envelope
    _box(ax, 4, 11, 92, 71, fc="none", ec=STATE, lw=1.8, radius=1.5, ls="--")
    _text(ax, 6, 80.2, "CodeReviewState  ·  checkpointed (SqliteSaver / MemorySaver)  ·  handles only: workspace_path + file_manifest",
          size=7.4, color=STATE, weight="bold", ha="left")

    # Triage (deterministic router) — also clones via MCP + builds the manifest
    _node(ax, 50, 76.5, 32, 5.5, "triage_node", "MCP clone → manifest · score → heavy | light", "deterministic")
    _text(ax, 50, 72.9, "route_by_complexity", size=7, color=MUTE, style="italic")
    # LIGHT branch — ungated, straight to quick_review.
    _arrow(ax, (61, 75.5), (80, 68.7), color=AGENTIC)
    _text(ax, 84, 71, "LIGHT", size=8, color=AGENTIC, weight="bold")

    # HEAVY branch — a human ATTESTATION INTERRUPT gates the matrix (own clear lane).
    _text(ax, 6.5, 70.0, "HEAVY", size=8, color=AGENTIC, weight="bold")
    _arrow(ax, (40, 73.6), (34, 71.9), color=AGENTIC)   # triage -> attestation gate
    _box(ax, 12, 68.2, 52, 3.6, fc="#fdf3e2", ec=PAUSE, lw=1.7, radius=0.8, ls="--")
    _text(ax, 38, 70.7, "HITL #1  ·  ATTEST GATE — pauses before the Heavy matrix",
          size=7.4, color=PAUSE, weight="bold")
    _text(ax, 38, 69.0, "attest  ·  override→light  ·  reject",
          size=6.3, color=PAUSE, style="italic")
    _arrow(ax, (20, 68.2), (15, 66.1), color=PAUSE)     # gate -> heavy specialists

    # Heavy path — four specialists in a clean row (dropped to clear the gate lane)
    sy = 62.5
    _node(ax, 13, sy, 14, 7, "accuser", "nebius_sub", "agentic", number=1)
    _node(ax, 29, sy, 14, 7, "defender", "compiler tier", "agentic", number=2)
    _node(ax, 45, sy, 14, 7, "security", "nebius_sub", "agentic")
    _node(ax, 59, sy + 0.1, 13, 7, "tests", "nebius_sub", "agentic")
    _arrow(ax, (20, sy), (22, sy), color=AGENTIC)
    _text(ax, 21, sy + 4.4, "debate", size=6.5, color=AGENTIC, weight="bold")

    # Compiler (barrier) — agentic, centred under the heavy cluster
    _node(ax, 33, 54, 32, 7, "compiler_node  (barrier)", "consolidate → findings + report", "agentic", number=3)
    _arrow(ax, (29, 59), (28, 57.5), color=AGENTIC)   # defender
    _arrow(ax, (45, 59), (34, 57.5), color=AGENTIC)   # security
    _arrow(ax, (59, 59), (40, 57.5), color=AGENTIC)   # tests

    # Light path — single agent
    _node(ax, 80, 64, 26, 9, "quick_review_node", "nebius_mini · single pass\n→ findings + report", "agentic", number=1)

    # Convergence — deterministic gate
    _node(ax, 50, 47, 28, 5, "route_to_patch", "Critical, file-specific bugs?", "deterministic")
    _arrow(ax, (33, 50.5), (44, 49.5))   # compiler -> route
    _arrow(ax, (80, 59.5), (61, 49.5))   # quick -> route

    # Self-correction loop — kept on the left so the 'skip' lane stays clear
    _node(ax, 22, 38, 20, 6.5, "auto_patch_node", "compiler tier · rewrite", "agentic")
    _node(ax, 46, 38, 20, 6.5, "test_runner_node", "syntax check · E2B micro-VM", "deterministic")
    _arrow(ax, (41, 44.5), (27, 41.3))   # route -> auto_patch
    _text(ax, 37, 43.4, "patch", size=6.5, color=MUTE)
    _arrow(ax, (32, 38), (36, 38), color=PAUSE)           # auto_patch -> test_runner
    _arrow(ax, (46, 41.3), (22, 41.3), color=PAUSE, rad=-0.3)  # retry
    _text(ax, 25, 43.8, "retry (max 3)", size=6.5, color=PAUSE, weight="bold")

    # Mem0 agentic memory (optional, per-repo) — left lane. Read feeds the
    # defender (auto-dismiss learned rejections); write is fed by HITL curation.
    _node(ax, 11, 46, 14, 6, "Mem0 memory", "per-repo curation · opt-in", "external")
    _arrow(ax, (12, 49), (23, 60.5), color=EXT, rad=-0.15)   # recall -> defender
    _text(ax, 8.5, 56, "recall:\nauto-reject", size=6, color=EXT, style="italic", ha="left")
    _arrow(ax, (9, 21.5), (9, 43), color=EXT, rad=0.0)       # curation -> learn
    _text(ax, 6.2, 32, "rejected\nfindings", size=6, color=EXT, style="italic", ha="left")

    # Analytics (deterministic) — 'skip' runs down a clear right-hand lane
    _node(ax, 50, 28.5, 34, 6, "db_logger_node", "SQLite analytics + Self-Correction block", "deterministic")
    _arrow(ax, (61, 44.5), (61, 31.5))   # route -> db_logger (skip)
    _text(ax, 63.5, 38, "skip", size=6.5, color=MUTE)
    _arrow(ax, (50, 34.7), (52, 31.5))   # test_runner -> db_logger (done)
    _text(ax, 54, 33.2, "done", size=6.5, color=MUTE)

    # Interrupt — state pause boundary
    _arrow(ax, (50, 25.5), (50, 23), color=PAUSE, lw=2)
    _box(ax, 8, 18.3, 84, 4.4, fc="#fdf3e2", ec=PAUSE, lw=1.8, radius=0.9, ls="--")
    _text(ax, 50, 20.5, "CURATE INTERRUPT (HITL #2)  ·  state pause after db_logger  —  keep / reject findings + notes",
          size=8, color=PAUSE, weight="bold")

    # Finalize (deterministic) on approve; reject halts the run
    _arrow(ax, (50, 18.3), (50, 16), color=PAUSE, lw=2)
    _text(ax, 53.5, 16.9, "approve", size=6.5, color=PAUSE)
    _arrow(ax, (78, 18.3), (87, 15.2), color="#c0392b")
    _text(ax, 87, 13.6, "reject → END", size=6.5, color="#c0392b", weight="bold")
    _node(ax, 50, 14, 36, 4.6, "finalize_node", "re-compile report from accepted findings", "deterministic")

    # External output
    _arrow(ax, (50, 11.7), (50, 9.4), color=EXT)
    _node(ax, 50, 6, 40, 4.8, "Export  (no repo writes)", "report .md + patched files + .diff", "external")

    # Model-routing aside (optional) — every agentic node's LLM call goes direct to
    # Nebius, or through a LiteLLM proxy for cross-provider fallback + load-balancing.
    _box(ax, 68, 85.6, 30, 6.8, fc="#f7f7fb", ec=MUTE, lw=1.2, radius=0.6, ls="--")
    _text(ax, 83, 90.5, "Model routing (optional)", size=7, weight="bold")
    _text(ax, 83, 87.5,
          "every tier → Nebius direct, or via a LiteLLM\nproxy: cross-provider fallback (→ Claude) + load-balancing",
          size=5.4, color=MUTE)

    fig.savefig(OUT, dpi=160, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    build()
