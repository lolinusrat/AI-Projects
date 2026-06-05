"""Tab 2 — Consolidated Portfolio View: allocation, holdings, AI health note."""

from __future__ import annotations

import plotly.express as px
import streamlit as st

from components.state import compute_portfolio_state, require_transactions
from utils import llm_agent
from utils import portfolio_math as pm


def _style_table(df):
    """Format and color-code the holdings table for display."""
    fmt = {
        "Current Quantity": "{:g}",
        "Avg Cost Basis": "${:,.2f}",
        "Current Price": "${:,.2f}",
        "Market Value": "${:,.2f}",
        "Unrealized P/L ($)": "${:,.2f}",
        "Unrealized P/L (%)": "{:+.2f}%",
    }

    def color_pl(val):
        if val is None or val != val:  # NaN check
            return ""
        return "color: #16a34a" if val >= 0 else "color: #dc2626"

    return (
        df.style.format(fmt, na_rep="N/A")
        .map(color_pl, subset=["Unrealized P/L ($)", "Unrealized P/L (%)"])
    )


def render() -> None:
    st.header("📊 Consolidated Portfolio View")

    txns = require_transactions()
    if txns is None:
        return

    with st.spinner("Fetching live prices…"):
        state = compute_portfolio_state(txns)

    table = state["holdings_table"]
    if table.empty:
        st.warning("No open positions — every holding has been fully sold.")
        return

    if state["missing_prices"]:
        st.warning(
            "Could not fetch live prices for: "
            + ", ".join(state["missing_prices"])
            + ". They are excluded from value calculations."
        )

    # --- Top row: metric + pie chart ---
    left, right = st.columns([1, 2])
    with left:
        st.metric("Total Current Portfolio Value", f"${state['current_value']:,.2f}")
    with right:
        alloc = pm.allocation_by_value(table)
        if not alloc.empty:
            fig = px.pie(
                alloc,
                names="Ticker",
                values="Market Value",
                title="Allocation by current value",
                hole=0.4,
            )
            fig.update_traces(textposition="inside", textinfo="percent+label")
            fig.update_layout(margin=dict(t=40, b=0, l=0, r=0), height=320)
            st.plotly_chart(fig, width="stretch")

    # --- Holdings breakdown ---
    st.subheader("Holdings breakdown")
    st.dataframe(_style_table(table), width="stretch", hide_index=True)

    # --- AI health summary ---
    st.subheader("🤖 AI Portfolio Health")
    with st.container(border=True):
        client = llm_agent.get_client()
        if client is None:
            st.info("Set `GROQ_API_KEY` to enable AI insights.")
        else:
            with st.spinner("Analyzing portfolio health…"):
                context = llm_agent.build_portfolio_context(
                    table, state["metrics"], state["xirr"], txns
                )
                summary = llm_agent.summarize_portfolio_health(client, context)
            st.write(summary)
