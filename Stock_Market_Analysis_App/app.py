"""Stock Analyst Agent — main Streamlit entry point.

Wires page config and routes the four tabs. All business logic lives in
`utils/` and all rendering in `components/`.
"""

from __future__ import annotations

import streamlit as st

from components import tab_chat, tab_performance, tab_portfolio, tab_upload

st.set_page_config(
    page_title="Stock Analyst Agent",
    page_icon="📈",
    layout="wide",
)


def main() -> None:
    st.title("📈 Personal Stock Analyst Agent")
    st.caption(
        "Upload your US-equity transaction history and get FIFO cost basis, "
        "live valuation, lifetime performance, and an AI analyst — powered by "
        "yfinance + Groq."
    )

    tab1, tab2, tab3, tab4 = st.tabs(
        [
            "1 · Data Upload",
            "2 · Portfolio View",
            "3 · Historical Performance",
            "4 · AI Analyst",
        ]
    )

    with tab1:
        tab_upload.render()
    with tab2:
        tab_portfolio.render()
    with tab3:
        tab_performance.render()
    with tab4:
        tab_chat.render()


if __name__ == "__main__":
    main()
