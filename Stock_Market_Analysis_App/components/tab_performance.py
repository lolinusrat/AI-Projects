"""Tab 3 — Historical Performance: lifetime metrics and XIRR."""

from __future__ import annotations

import pandas as pd
import streamlit as st

from components.state import compute_portfolio_state, require_transactions


def render() -> None:
    st.header("📈 Historical Performance")

    txns = require_transactions()
    if txns is None:
        return

    with st.spinner("Computing lifetime performance…"):
        state = compute_portfolio_state(txns)

    m = state["metrics"]
    xirr = state["xirr"]

    c1, c2, c3 = st.columns(3)
    c1.metric("Total Investment (lifetime)", f"${m['total_investment']:,.2f}")
    c2.metric("Total Sells (lifetime proceeds)", f"${m['total_sells']:,.2f}")
    c3.metric("Current Portfolio Value", f"${m['current_value']:,.2f}")

    c4, c5, c6 = st.columns(3)
    tr_pct = m["total_return_pct"]
    tr_pct_str = f"{tr_pct:+.2f}%" if pd.notna(tr_pct) else "N/A"
    c4.metric(
        "Total Return",
        f"${m['total_return_abs']:,.2f}",
        delta=tr_pct_str,
    )
    c5.metric("Realized P/L", f"${m['realized_pl']:,.2f}")
    c6.metric("Portfolio XIRR", f"{xirr * 100:.2f}%" if xirr is not None else "N/A")

    st.divider()
    st.caption(
        "**Total Return** = (sell proceeds + current value) − total invested. "
        "**XIRR** annualizes all dated cashflows: buys as outflows, sells as "
        "inflows, and today's portfolio value as a final inflow."
    )

    with st.expander("Cashflow timeline used for XIRR"):
        flows = txns.copy()
        flows["cashflow"] = flows.apply(
            lambda t: -(t["quantity"] * t["price"])
            if t["transaction_type"] == "Buy"
            else (t["quantity"] * t["price"]),
            axis=1,
        )
        view = flows[["date", "ticker", "transaction_type", "cashflow"]].copy()
        st.dataframe(
            view.style.format({"cashflow": "${:,.2f}", "date": "{:%Y-%m-%d}"}),
            width="stretch",
            hide_index=True,
        )
        st.caption(
            f"+ Final inflow today: ${m['current_value']:,.2f} (current value)"
        )
