"""Render a clean layered architecture diagram to architecture.png."""

from __future__ import annotations

from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyArrowPatch, FancyBboxPatch

OUT = Path(__file__).resolve().parent.parent / "architecture.png"

# Color palette.
C_USER = "#1f2937"
C_UI = "#2563eb"
C_UI_FILL = "#dbeafe"
C_LOGIC = "#7c3aed"
C_LOGIC_FILL = "#ede9fe"
C_EXT = "#059669"
C_EXT_FILL = "#d1fae5"
C_CFG = "#b45309"
C_CFG_FILL = "#fef3c7"


def box(ax, x, y, w, h, title, lines, edge, fill, title_color=None):
    ax.add_patch(
        FancyBboxPatch(
            (x, y),
            w,
            h,
            boxstyle="round,pad=0.02,rounding_size=0.06",
            linewidth=1.6,
            edgecolor=edge,
            facecolor=fill,
            zorder=2,
        )
    )
    ax.text(
        x + 0.12,
        y + h - 0.22,
        title,
        fontsize=10.5,
        fontweight="bold",
        color=title_color or edge,
        zorder=3,
        va="top",
    )
    if lines:
        ax.text(
            x + 0.12,
            y + h - 0.5,
            "\n".join(lines),
            fontsize=7.6,
            color="#374151",
            zorder=3,
            va="top",
            family="DejaVu Sans Mono",
        )


def arrow(ax, p1, p2, label=None, color="#6b7280", lx=0.0, ly=0.0):
    ax.add_patch(
        FancyArrowPatch(
            p1,
            p2,
            arrowstyle="-|>",
            mutation_scale=14,
            linewidth=1.4,
            color=color,
            zorder=1,
            shrinkA=2,
            shrinkB=2,
        )
    )
    if label:
        mx, my = (p1[0] + p2[0]) / 2 + lx, (p1[1] + p2[1]) / 2 + ly
        ax.text(
            mx,
            my,
            label,
            fontsize=6.8,
            color=color,
            style="italic",
            ha="center",
            va="center",
            bbox=dict(boxstyle="round,pad=0.15", fc="white", ec="none", alpha=0.85),
            zorder=4,
        )


def main() -> None:
    fig, ax = plt.subplots(figsize=(10, 8.4), dpi=200)
    ax.set_xlim(0, 12)
    ax.set_ylim(0, 12)
    ax.axis("off")

    # Title.
    ax.text(
        6,
        11.6,
        "Personal Stock Analyst Agent — Architecture",
        fontsize=13.5,
        fontweight="bold",
        color=C_USER,
        ha="center",
    )
    ax.text(
        6,
        11.2,
        "Streamlit · yfinance · Groq · uv",
        fontsize=9,
        color="#6b7280",
        ha="center",
    )

    # USER.
    box(ax, 1.5, 10.0, 9.0, 0.9, "USER",
        ["uploads transactions.csv   ·   views tabs   ·   chats with the AI analyst"],
        C_USER, "#f3f4f6", title_color=C_USER)

    # UI LAYER container.
    box(ax, 0.5, 6.0, 11.0, 3.4,
        "UI LAYER   —   app.py + components/   (all Streamlit rendering)", [],
        C_UI, C_UI_FILL)
    box(ax, 0.9, 7.55, 3.3, 1.3, "app.py",
        ["page config", "builds 4 tabs", "routes render()"], C_UI, "white")
    box(ax, 4.45, 7.55, 3.4, 1.3, "components/ tabs",
        ["tab_upload  (1)", "tab_portfolio (2)", "tab_performance (3)", "tab_chat (4)"],
        C_UI, "white")
    box(ax, 8.1, 7.55, 3.0, 1.3, "state.py",
        ["compute_", "portfolio_state()", "shared by tabs 2-4"], C_UI, "white")
    ax.text(6.0, 6.35, "session_state['transactions']  →  computed portfolio state",
            fontsize=7.6, color=C_UI, ha="center", style="italic")

    # LOGIC LAYER container.
    box(ax, 0.5, 2.3, 11.0, 3.2,
        "LOGIC LAYER   —   utils/   (pure Python · no Streamlit · unit-testable)", [],
        C_LOGIC, C_LOGIC_FILL)
    box(ax, 0.9, 2.7, 3.3, 2.05, "data_processing.py",
        ["parse_transactions()", "fetch_current_prices()", "fetch_day_changes()",
         "(yfinance, cached)"], C_LOGIC, "white")
    box(ax, 4.45, 2.7, 3.4, 2.05, "portfolio_math.py",
        ["compute_fifo_holdings()", "build_holdings_table()", "total_realized_pl()",
         "lifetime_metrics()", "compute_xirr()"], C_LOGIC, "white")
    box(ax, 8.1, 2.7, 3.0, 2.05, "llm_agent.py",
        ["get_client()", "build_portfolio_", "  context()", "summarize_...()",
         "stream_chat()"], C_LOGIC, "white")

    # EXTERNAL services.
    box(ax, 0.5, 0.3, 3.1, 1.45, "yfinance",
        ["latest close price", "day-over-day % move", "(HTTP, cached 10m)"],
        C_EXT, C_EXT_FILL)
    box(ax, 4.45, 0.3, 3.4, 1.45, "Groq API",
        ["llama-3.3-70b-", "  versatile", "summary + streamed chat"],
        C_EXT, C_EXT_FILL)
    box(ax, 8.7, 0.3, 2.8, 1.45, ".env",
        ["python-dotenv", "GROQ_API_KEY", "(read at startup)"],
        C_CFG, C_CFG_FILL)

    # Arrows between layers.
    arrow(ax, (6.0, 10.0), (6.0, 9.4), color=C_USER)          # user -> UI
    arrow(ax, (6.0, 6.0), (6.0, 5.5), "portfolio state", color=C_LOGIC, lx=1.3)  # UI -> logic
    arrow(ax, (2.4, 2.3), (2.05, 1.75), "HTTP", color=C_EXT, lx=-0.5)  # data_proc -> yfinance
    arrow(ax, (9.5, 2.7), (6.6, 1.75), "HTTPS", color=C_EXT, lx=0.4, ly=0.2)  # llm -> groq
    arrow(ax, (9.6, 2.7), (9.9, 1.75), color=C_CFG)           # llm -> .env

    fig.tight_layout(pad=0.5)
    fig.savefig(OUT, bbox_inches="tight", facecolor="white")
    print(f"Wrote {OUT} ({OUT.stat().st_size:,} bytes)")


if __name__ == "__main__":
    main()
