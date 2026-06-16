"""Render the architecture diagram as a PNG (lane-based schematic).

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

# Palette
INK = "#1f2933"
MUTE = "#6b7280"
BLUE = "#1f6fd6"
BLUE_BG = "#eaf2fd"
GREEN = "#1f9d57"
GREEN_BG = "#e9f7ee"
AMBER = "#b9770e"
AMBER_BG = "#fdf3e2"
GREY_BG = "#f3f4f6"


def _box(ax, x, y, w, h, *, fc="white", ec="#d0d5dd", lw=1.2, radius=0.6):
    ax.add_patch(
        FancyBboxPatch(
            (x, y), w, h,
            boxstyle=f"round,pad=0.02,rounding_size={radius}",
            facecolor=fc, edgecolor=ec, linewidth=lw, zorder=2,
        )
    )


def _text(ax, x, y, s, *, size=8.5, color=INK, weight="normal", ha="center", va="center"):
    ax.text(x, y, s, fontsize=size, color=color, fontweight=weight, ha=ha, va=va, zorder=4)


def _badge(ax, x, y, n, color):
    ax.add_patch(Circle((x, y), 1.15, facecolor=color, edgecolor="white", linewidth=1.5, zorder=5))
    _text(ax, x, y, str(n), size=8, color="white", weight="bold")


def _card(ax, x, y, w, h, title, sub, *, accent, fc, number=None):
    _box(ax, x, y, w, h, fc=fc, ec=accent, lw=1.3)
    if number is not None:
        _badge(ax, x + w / 2, y + h - 0.3, number, accent)
    _text(ax, x + w / 2, y + h - 2.4, title, size=8.6, weight="bold", color=INK)
    _text(ax, x + w / 2, y + h / 2 - 1.4, sub, size=6.6, color=MUTE)


def _chip(ax, x, y, label, color):
    _box(ax, x, y, len(label) * 0.62 + 3, 2.6, fc=color, ec=color, radius=1.2)
    _text(ax, x + (len(label) * 0.62 + 3) / 2, y + 1.3, label, size=8.2, color="white", weight="bold")


def _arrow(ax, p0, p1, *, color="#9aa3af", lw=1.4, style="-|>"):
    ax.add_patch(
        FancyArrowPatch(
            p0, p1, arrowstyle=style, mutation_scale=11,
            color=color, linewidth=lw, zorder=1,
            shrinkA=2, shrinkB=2, connectionstyle="arc3,rad=0",
        )
    )


def build() -> None:
    OUT.parent.mkdir(parents=True, exist_ok=True)
    fig, ax = plt.subplots(figsize=(13.2, 9.2))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis("off")

    # Title
    _text(ax, 50, 97.5, "Multi-Agent Code Review — Complexity-Routed Agentic Pipeline",
          size=15.5, weight="bold")
    _text(ax, 50, 94, "Triage routes each repo to a heavy adversarial matrix or a fast single-pass review; "
                      "a self-correction loop patches critical bugs.", size=8.4, color=MUTE)

    # Input
    _box(ax, 33, 88, 34, 4.2, fc=GREY_BG, ec="#c7ccd4", radius=1.0)
    _text(ax, 50, 90.8, "Repository Input", size=9, weight="bold")
    _text(ax, 50, 89.0, "public Git URL  →  clone & parse  →  {source_files, target_language}", size=6.8, color=MUTE)
    _arrow(ax, (50, 88), (50, 85.4))

    # Triage / router
    _box(ax, 24, 80.5, 52, 4.6, fc="#eef2ff", ec="#6366f1", radius=1.0)
    _text(ax, 50, 83.5, "Triage / Complexity Router   ·   zero-LLM", size=9, weight="bold")
    _text(ax, 50, 81.7, "composite score ≥ 8  OR  critical keywords  →  HEAVY      ·      otherwise  →  LIGHT",
          size=6.8, color=MUTE)

    # Lane headers
    _arrow(ax, (38, 80.5), (30, 76.6), color=BLUE, lw=1.6)
    _arrow(ax, (66, 80.5), (82, 76.6), color=GREEN, lw=1.6)

    # ---- Heavy lane ----
    _box(ax, 4, 44, 60, 31.5, fc="#f8fbff", ec=BLUE, lw=1.4, radius=1.2)
    _chip(ax, 7, 73.2, "Heavy Path · Adversarial Matrix", BLUE)

    # Debate row
    _card(ax, 7, 60, 16, 9.5, "Accuser", "nebius_sub · hyper-critical\nauditor flags everything", accent=BLUE, fc=BLUE_BG, number=1)
    _card(ax, 25, 60, 16, 9.5, "Defender", "compiler · cross-examines,\ndrops false positives", accent=BLUE, fc=BLUE_BG, number=2)
    _arrow(ax, (23, 64.7), (25, 64.7), color=BLUE)
    _text(ax, 24, 70.6, "debate", size=6.2, color=BLUE, weight="bold")

    # Parallel specialists
    _card(ax, 45, 64.5, 15.5, 5.4, "Security", "nebius_sub", accent=BLUE, fc=BLUE_BG)
    _card(ax, 45, 58.2, 15.5, 5.4, "Tests", "nebius_sub", accent=BLUE, fc=BLUE_BG)
    _text(ax, 52.7, 71.2, "parallel specialists", size=6.2, color=BLUE, weight="bold")

    # Compiler (barrier)
    _card(ax, 19, 46.5, 26, 8.5, "Compiler  (defer=barrier)",
          "compiler · consolidate →\nseverity-ranked Markdown report", accent=BLUE, fc="#dbeafe", number=3)
    _arrow(ax, (33, 60), (33, 55), color=BLUE)            # defender -> compiler
    _arrow(ax, (45, 60.2), (40, 55), color=BLUE)          # security/tests -> compiler

    # ---- Light lane ----
    _box(ax, 68, 44, 28, 31.5, fc="#f7fdf9", ec=GREEN, lw=1.4, radius=1.2)
    _chip(ax, 71, 73.2, "Light Path · Fast Pass", GREEN)
    _card(ax, 73, 57, 18, 10, "Quick Review", "nebius_mini · one cheap\nsingle-pass call → report", accent=GREEN, fc=GREEN_BG, number=1)
    _text(ax, 82, 49.5, "1 call (+ patch if Critical)", size=6.4, color=GREEN, weight="bold")

    # ---- Advanced band: self-correction + analytics ----
    _box(ax, 4, 24.5, 92, 16, fc="#fbfdfb", ec="#cdebd9", lw=1.3, radius=1.2)
    _text(ax, 8, 38.2, "Advanced Agentic Cycles", size=9.5, weight="bold", color=GREEN, ha="left")

    # Self-correction loop
    _box(ax, 7, 26, 52, 10.5, fc=AMBER_BG, ec=AMBER, radius=1.0)
    _text(ax, 33, 34.7, "Self-Correction Loop  (max 3)", size=8.6, weight="bold", color=AMBER)
    _card(ax, 9.5, 26.8, 19, 6.6, "auto_patch", "compiler · rewrite\nflagged files", accent=AMBER, fc="white")
    _card(ax, 35.5, 26.8, 19, 6.6, "test_runner", "validate syntax\n(ast / delimiter)", accent=AMBER, fc="white")
    _arrow(ax, (28.5, 30.1), (35.5, 30.1), color=AMBER)
    _arrow(ax, (45, 33.4), (45, 35.0), color=AMBER)
    _arrow(ax, (45, 35.0), (19, 35.0), color=AMBER)
    _arrow(ax, (19, 35.0), (19, 33.4), color=AMBER)
    _text(ax, 32, 35.8, "retry if syntax fails", size=6.0, color=AMBER, weight="bold")

    # Analytics DB
    _box(ax, 62, 26, 31, 10.5, fc="#eef4ff", ec=BLUE, radius=1.0)
    _text(ax, 77.5, 34.7, "Historical Analytics", size=8.6, weight="bold", color=BLUE)
    _card(ax, 65, 26.8, 25, 6.6, "db_logger", "SQLAlchemy → SQLite review_history\n(repo, language, counts, route)", accent=BLUE, fc="white")

    # arrows compiler -> self-correction ; quick -> analytics
    _arrow(ax, (32, 46.5), (24, 36.5), color=BLUE)        # compiler -> auto_patch
    _arrow(ax, (50, 26.8), (74, 33.4), color="#9aa3af")   # loop done -> db_logger
    _arrow(ax, (82, 57), (80, 36.5), color=GREEN)         # quick -> db_logger

    # ---- HITL band ----
    _box(ax, 4, 6.5, 92, 14.5, fc=GREY_BG, ec="#c7ccd4", radius=1.2)
    _text(ax, 8, 18.6, "Human-in-the-Loop Gate  (static interrupt after db_logger)", size=9.2, weight="bold", ha="left")
    _card(ax, 8, 8.5, 19, 7.2, "INTERRUPT", "graph pauses;\nUI shows draft", accent="#6b7280", fc="white")
    _card(ax, 31, 8.5, 19, 7.2, "Approve", "approved_by_user=True\n→ resume", accent=GREEN, fc=GREEN_BG)
    _card(ax, 54, 8.5, 19, 7.2, "finalize", "stamp banner →\nexport report", accent=GREEN, fc=GREEN_BG)
    _card(ax, 77, 8.5, 15, 7.2, "Reject", "halt →\nclear", accent="#c0392b", fc="#fdecea")
    _arrow(ax, (27, 12.1), (31, 12.1))
    _arrow(ax, (50, 12.1), (54, 12.1), color=GREEN)
    _arrow(ax, (74, 9.5), (77, 9.5), color="#c0392b")
    _arrow(ax, (77, 26), (77, 21), color="#9aa3af")        # analytics -> HITL band

    fig.savefig(OUT, dpi=170, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    build()
