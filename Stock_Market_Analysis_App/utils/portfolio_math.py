"""Pure portfolio math: FIFO cost basis, P/L, lifetime metrics, and XIRR.

This module contains no Streamlit calls. Every function takes plain
DataFrames / dicts and returns plain DataFrames / dicts so it can be unit
tested and reused independently of the UI.
"""

from __future__ import annotations

from collections import deque
from datetime import datetime
from typing import Optional

import numpy as np
import pandas as pd


def compute_fifo_holdings(transactions: pd.DataFrame) -> pd.DataFrame:
    """Compute current holdings per ticker using FIFO cost basis.

    Sells consume the oldest open buy lots first. Whatever buy lots remain
    after all sells are applied represent the *current* position, and their
    weighted average price is the FIFO average cost basis.

    Returns a DataFrame indexed by ticker with columns:
        current_quantity, avg_cost_basis, total_cost, realized_pl
    Only tickers with a non-zero remaining quantity are included.
    """
    txns = transactions.sort_values("date").reset_index(drop=True)
    rows = []

    for ticker, group in txns.groupby("ticker"):
        # Each lot is [quantity_remaining, price].
        lots: deque[list[float]] = deque()
        realized_pl = 0.0

        for _, t in group.iterrows():
            qty = float(t["quantity"])
            price = float(t["price"])

            if t["transaction_type"] == "Buy":
                lots.append([qty, price])
            else:  # Sell
                sell_qty = qty
                while sell_qty > 1e-9 and lots:
                    lot = lots[0]
                    matched = min(lot[0], sell_qty)
                    realized_pl += matched * (price - lot[1])
                    lot[0] -= matched
                    sell_qty -= matched
                    if lot[0] <= 1e-9:
                        lots.popleft()
                # If sell_qty still > 0 the data oversells; we ignore the
                # excess rather than crash (surfaced as a warning upstream).

        current_qty = sum(lot[0] for lot in lots)
        total_cost = sum(lot[0] * lot[1] for lot in lots)
        avg_cost = total_cost / current_qty if current_qty > 1e-9 else 0.0

        rows.append(
            {
                "ticker": ticker,
                "current_quantity": round(current_qty, 6),
                "avg_cost_basis": avg_cost,
                "total_cost": total_cost,
                "realized_pl": realized_pl,
            }
        )

    holdings = pd.DataFrame(rows)
    if holdings.empty:
        return holdings.set_index(pd.Index([], name="ticker"))

    holdings = holdings.set_index("ticker")
    # Keep only open positions for the holdings view.
    return holdings[holdings["current_quantity"] > 1e-6].copy()


def total_realized_pl(transactions: pd.DataFrame) -> float:
    """Total realized P/L across ALL tickers using FIFO, including positions
    that have since been fully closed (which `compute_fifo_holdings` drops).
    """
    txns = transactions.sort_values("date").reset_index(drop=True)
    realized = 0.0

    for _, group in txns.groupby("ticker"):
        lots: deque[list[float]] = deque()
        for _, t in group.iterrows():
            qty = float(t["quantity"])
            price = float(t["price"])
            if t["transaction_type"] == "Buy":
                lots.append([qty, price])
            else:
                sell_qty = qty
                while sell_qty > 1e-9 and lots:
                    lot = lots[0]
                    matched = min(lot[0], sell_qty)
                    realized += matched * (price - lot[1])
                    lot[0] -= matched
                    sell_qty -= matched
                    if lot[0] <= 1e-9:
                        lots.popleft()
    return realized


def build_holdings_table(
    holdings: pd.DataFrame, prices: dict[str, float]
) -> pd.DataFrame:
    """Attach current prices and compute unrealized P/L for each holding."""
    if holdings.empty:
        return pd.DataFrame(
            columns=[
                "Ticker",
                "Current Quantity",
                "Avg Cost Basis",
                "Current Price",
                "Market Value",
                "Unrealized P/L ($)",
                "Unrealized P/L (%)",
            ]
        )

    table = holdings.copy()
    table["current_price"] = table.index.map(lambda t: prices.get(t, np.nan))
    table["market_value"] = table["current_quantity"] * table["current_price"]
    table["unrealized_pl"] = table["market_value"] - table["total_cost"]
    table["unrealized_pl_pct"] = np.where(
        table["total_cost"] > 0,
        table["unrealized_pl"] / table["total_cost"] * 100,
        np.nan,
    )

    out = table.reset_index().rename(
        columns={
            "ticker": "Ticker",
            "current_quantity": "Current Quantity",
            "avg_cost_basis": "Avg Cost Basis",
            "current_price": "Current Price",
            "market_value": "Market Value",
            "unrealized_pl": "Unrealized P/L ($)",
            "unrealized_pl_pct": "Unrealized P/L (%)",
        }
    )
    return out[
        [
            "Ticker",
            "Current Quantity",
            "Avg Cost Basis",
            "Current Price",
            "Market Value",
            "Unrealized P/L ($)",
            "Unrealized P/L (%)",
        ]
    ]


def total_portfolio_value(holdings_table: pd.DataFrame) -> float:
    """Sum of market value across all open holdings (NaN prices ignored)."""
    if holdings_table.empty:
        return 0.0
    return float(holdings_table["Market Value"].sum(skipna=True))


def lifetime_metrics(
    transactions: pd.DataFrame, current_value: float, total_realized_pl: float
) -> dict:
    """Compute lifetime performance metrics for the whole portfolio."""
    buys = transactions[transactions["transaction_type"] == "Buy"]
    sells = transactions[transactions["transaction_type"] == "Sell"]

    total_investment = float((buys["quantity"] * buys["price"]).sum())
    total_sells = float((sells["quantity"] * sells["price"]).sum())

    # Total return = proceeds already realized + value still held, minus the
    # total capital deployed.
    total_return_abs = (total_sells + current_value) - total_investment
    total_return_pct = (
        total_return_abs / total_investment * 100 if total_investment > 0 else np.nan
    )

    return {
        "total_investment": total_investment,
        "total_sells": total_sells,
        "current_value": current_value,
        "realized_pl": total_realized_pl,
        "total_return_abs": total_return_abs,
        "total_return_pct": total_return_pct,
    }


def _xnpv(rate: float, cashflows: list[tuple[datetime, float]]) -> float:
    """Net present value for irregularly spaced cashflows."""
    t0 = cashflows[0][0]
    return sum(
        cf / (1.0 + rate) ** ((t - t0).days / 365.0) for t, cf in cashflows
    )


def compute_xirr(
    transactions: pd.DataFrame,
    current_value: float,
    as_of: Optional[datetime] = None,
) -> Optional[float]:
    """Compute XIRR over the full portfolio timeline.

    Cashflows: Buys are outflows (negative), Sells are inflows (positive),
    and the current portfolio value is a final inflow dated `as_of` (today).
    Returns the annualized rate as a fraction (e.g. 0.18 = 18%), or None if
    it cannot be solved (e.g. all flows same sign, no convergence).
    """
    as_of = as_of or datetime.now()
    flows: list[tuple[datetime, float]] = []

    for _, t in transactions.iterrows():
        amount = float(t["quantity"]) * float(t["price"])
        signed = -amount if t["transaction_type"] == "Buy" else amount
        flows.append((pd.Timestamp(t["date"]).to_pydatetime(), signed))

    if current_value > 0:
        flows.append((as_of, float(current_value)))

    flows.sort(key=lambda x: x[0])

    if len(flows) < 2:
        return None
    # XIRR needs at least one inflow and one outflow.
    if not (any(cf > 0 for _, cf in flows) and any(cf < 0 for _, cf in flows)):
        return None

    # Try SciPy's bracketing solver first (robust), then fall back to Newton.
    try:
        from scipy.optimize import brentq

        return float(brentq(lambda r: _xnpv(r, flows), -0.9999, 10.0, maxiter=1000))
    except Exception:
        pass

    rate = 0.1
    for _ in range(100):
        try:
            npv = _xnpv(rate, flows)
            # Numerical derivative.
            d = (_xnpv(rate + 1e-6, flows) - npv) / 1e-6
            if abs(d) < 1e-12:
                return None
            new_rate = rate - npv / d
            if abs(new_rate - rate) < 1e-8:
                return float(new_rate)
            rate = new_rate
        except (OverflowError, ZeroDivisionError):
            return None
    return None


def allocation_by_value(holdings_table: pd.DataFrame) -> pd.DataFrame:
    """Return ticker / market value rows for the allocation pie chart."""
    if holdings_table.empty:
        return pd.DataFrame(columns=["Ticker", "Market Value"])
    df = holdings_table[["Ticker", "Market Value"]].copy()
    return df[df["Market Value"].notna() & (df["Market Value"] > 0)]
