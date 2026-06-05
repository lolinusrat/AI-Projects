"""Tab 1 — Data Upload: CSV upload, validation, and preview."""

from __future__ import annotations

import streamlit as st

from utils.data_processing import CSVValidationError, parse_transactions


def render() -> None:
    st.header("📂 Data Upload")
    st.caption(
        "Upload your transaction history as a CSV with headers: "
        "`ticker, date, transaction_type, quantity, price`."
    )

    uploaded = st.file_uploader("Transaction history (CSV)", type=["csv"])

    if uploaded is None:
        if st.session_state.get("transactions") is not None:
            st.success("✅ Transactions already loaded this session.")
            st.dataframe(
                st.session_state["transactions"], width="stretch"
            )
        else:
            st.info("Awaiting a CSV upload to begin.")
        return

    try:
        df = parse_transactions(uploaded)
    except CSVValidationError as exc:
        st.error(f"❌ {exc}")
        return

    st.session_state["transactions"] = df
    st.success(f"✅ Loaded {len(df)} transactions across {df['ticker'].nunique()} tickers.")

    c1, c2, c3 = st.columns(3)
    c1.metric("Transactions", len(df))
    c2.metric("Tickers", df["ticker"].nunique())
    c3.metric(
        "Date range",
        f"{df['date'].min():%Y-%m-%d} → {df['date'].max():%Y-%m-%d}",
    )

    st.subheader("Parsed transactions")
    st.dataframe(df, width="stretch", hide_index=True)
