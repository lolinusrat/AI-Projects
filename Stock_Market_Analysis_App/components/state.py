"""Shared helpers for the UI layer: compute the full portfolio state once
from the session's transactions and reuse across tabs.
"""

from __future__ import annotations

from typing import Optional

import pandas as pd
import streamlit as st

from utils import data_processing as dp
from utils import portfolio_math as pm


def get_transactions() -> Optional[pd.DataFrame]:
    """Return the uploaded transactions DataFrame, or None if not uploaded."""
    return st.session_state.get("transactions")


def require_transactions() -> Optional[pd.DataFrame]:
    """Render an info prompt and return None if no transactions are loaded."""
    txns = get_transactions()
    if txns is None or txns.empty:
        st.info("📂 Upload your transaction history in **Tab 1 — Data Upload** first.")
        return None
    return txns


def compute_portfolio_state(transactions: pd.DataFrame) -> dict:
    """Compute holdings, priced table, metrics, and XIRR from transactions.

    Network-dependent (prices) but cheap thanks to cached fetches. Returns a
    dict bundling everything the portfolio/performance/chat tabs need.
    """
    holdings = pm.compute_fifo_holdings(transactions)
    tickers = tuple(sorted(holdings.index.tolist()))

    prices = dp.fetch_current_prices(tickers)
    holdings_table = pm.build_holdings_table(holdings, prices)
    current_value = pm.total_portfolio_value(holdings_table)

    # Realized P/L must include positions that have been fully closed (those
    # are dropped from `holdings`), so compute it across all tickers.
    total_realized = pm.total_realized_pl(transactions)

    metrics = pm.lifetime_metrics(transactions, current_value, total_realized)
    xirr = pm.compute_xirr(transactions, current_value)

    missing = [t for t in tickers if t not in prices]

    return {
        "holdings": holdings,
        "holdings_table": holdings_table,
        "current_value": current_value,
        "metrics": metrics,
        "xirr": xirr,
        "tickers": tickers,
        "missing_prices": missing,
    }
