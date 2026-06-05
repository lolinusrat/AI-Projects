"""Groq LLM helpers: client setup, portfolio context building, and chat.

Keeps all prompt construction in one place so the portfolio summary (Tab 2)
and the chat analyst (Tab 4) share a single source of truth about how the
portfolio is described to the model.
"""

from __future__ import annotations

import os
from typing import Iterator, Optional

import pandas as pd
from dotenv import load_dotenv

load_dotenv()

DEFAULT_MODEL = os.getenv("GROQ_MODEL", "llama-3.3-70b-versatile")

SYSTEM_PROMPT = (
    "You are a personal stock analyst assistant for a retail investor's US "
    "equity portfolio. You are given structured context describing the user's "
    "current holdings, lifetime performance metrics, and transaction history. "
    "Answer ONLY from the provided context plus general, well-established "
    "market knowledge. Never invent positions, prices, or numbers that are not "
    "in the context. If something cannot be determined from the context, say "
    "so plainly. Be concise, specific, and reference the actual figures."
)


def get_client():
    """Return a configured Groq client, or None if no API key is set."""
    api_key = os.getenv("GROQ_API_KEY")
    if not api_key:
        return None
    from groq import Groq

    return Groq(api_key=api_key)


def build_portfolio_context(
    holdings_table: pd.DataFrame,
    metrics: dict,
    xirr: Optional[float],
    transactions: pd.DataFrame,
    day_changes: Optional[dict[str, float]] = None,
) -> str:
    """Render the portfolio state into a compact text block for the LLM."""
    lines: list[str] = []

    lines.append("=== CURRENT HOLDINGS ===")
    if holdings_table is None or holdings_table.empty:
        lines.append("No open positions.")
    else:
        for _, r in holdings_table.iterrows():
            day = ""
            if day_changes and r["Ticker"] in day_changes:
                day = f", day change {day_changes[r['Ticker']]:+.2f}%"
            price = r["Current Price"]
            price_str = f"${price:,.2f}" if pd.notna(price) else "N/A"
            pl = r["Unrealized P/L ($)"]
            pl_pct = r["Unrealized P/L (%)"]
            pl_str = f"${pl:,.2f}" if pd.notna(pl) else "N/A"
            pl_pct_str = f"{pl_pct:+.2f}%" if pd.notna(pl_pct) else "N/A"
            lines.append(
                f"- {r['Ticker']}: qty {r['Current Quantity']:g}, "
                f"avg cost ${r['Avg Cost Basis']:,.2f}, price {price_str}{day}, "
                f"unrealized P/L {pl_str} ({pl_pct_str})"
            )

    lines.append("\n=== LIFETIME PERFORMANCE ===")
    lines.append(f"Total invested (all buys): ${metrics['total_investment']:,.2f}")
    lines.append(f"Total sell proceeds: ${metrics['total_sells']:,.2f}")
    lines.append(f"Current portfolio value: ${metrics['current_value']:,.2f}")
    lines.append(f"Realized P/L: ${metrics['realized_pl']:,.2f}")
    tr_pct = metrics["total_return_pct"]
    tr_pct_str = f"{tr_pct:+.2f}%" if pd.notna(tr_pct) else "N/A"
    lines.append(
        f"Total return: ${metrics['total_return_abs']:,.2f} ({tr_pct_str})"
    )
    lines.append(f"XIRR: {xirr * 100:.2f}%" if xirr is not None else "XIRR: N/A")

    lines.append("\n=== TRANSACTION HISTORY (most recent 50) ===")
    recent = transactions.sort_values("date").tail(50)
    for _, t in recent.iterrows():
        lines.append(
            f"- {pd.Timestamp(t['date']).date()} {t['transaction_type']} "
            f"{t['quantity']:g} {t['ticker']} @ ${t['price']:,.2f}"
        )

    return "\n".join(lines)


def summarize_portfolio_health(client, context: str, model: str = DEFAULT_MODEL) -> str:
    """Return a 2-3 sentence portfolio health & concentration-risk summary."""
    if client is None:
        return "⚠️ Set GROQ_API_KEY to enable AI insights."
    try:
        resp = client.chat.completions.create(
            model=model,
            temperature=0.3,
            max_tokens=220,
            messages=[
                {"role": "system", "content": SYSTEM_PROMPT},
                {
                    "role": "user",
                    "content": (
                        "Using the portfolio context below, write 2-3 sentences "
                        "on overall portfolio health and concentration risk "
                        "(call out any single position that dominates "
                        "allocation). Be specific with figures.\n\n" + context
                    ),
                },
            ],
        )
        return resp.choices[0].message.content.strip()
    except Exception as exc:  # noqa: BLE001
        return f"⚠️ Could not generate AI summary: {exc}"


def stream_chat(
    client,
    context: str,
    history: list[dict],
    model: str = DEFAULT_MODEL,
) -> Iterator[str]:
    """Stream a chat completion, yielding text chunks.

    `history` is a list of {"role": "user"|"assistant", "content": str}.
    The portfolio context is injected as a system message each call so the
    model always reasons over the latest figures.
    """
    if client is None:
        yield "⚠️ Set GROQ_API_KEY in your environment to chat with the analyst."
        return

    messages = [
        {"role": "system", "content": SYSTEM_PROMPT},
        {"role": "system", "content": "PORTFOLIO CONTEXT:\n" + context},
        *history,
    ]
    try:
        stream = client.chat.completions.create(
            model=model,
            temperature=0.4,
            max_tokens=900,
            stream=True,
            messages=messages,
        )
        for chunk in stream:
            delta = chunk.choices[0].delta.content
            if delta:
                yield delta
    except Exception as exc:  # noqa: BLE001
        yield f"\n\n⚠️ Chat error: {exc}"
