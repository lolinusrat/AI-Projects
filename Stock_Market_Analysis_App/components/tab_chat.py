"""Tab 4 — AI Analyst: chat over the full portfolio context via Groq."""

from __future__ import annotations

import streamlit as st

from components.state import compute_portfolio_state, require_transactions
from utils import data_processing as dp
from utils import llm_agent

SUGGESTIONS = [
    "Summarize my historical trading performance.",
    "Why is my portfolio down today?",
    "What is my biggest concentration risk?",
]


def render() -> None:
    st.header("💬 AI Analyst")

    txns = require_transactions()
    if txns is None:
        return

    client = llm_agent.get_client()
    if client is None:
        st.warning("Set `GROQ_API_KEY` in your environment to chat with the analyst.")
        return

    state = compute_portfolio_state(txns)
    day_changes = dp.fetch_day_changes(state["tickers"])
    context = llm_agent.build_portfolio_context(
        state["holdings_table"],
        state["metrics"],
        state["xirr"],
        txns,
        day_changes=day_changes,
    )

    if "chat_history" not in st.session_state:
        st.session_state["chat_history"] = []

    st.caption("Ask anything about your holdings, performance, or today's moves.")
    cols = st.columns(len(SUGGESTIONS))
    clicked = None
    for col, s in zip(cols, SUGGESTIONS):
        if col.button(s, width="stretch"):
            clicked = s

    # Replay history.
    for msg in st.session_state["chat_history"]:
        with st.chat_message(msg["role"]):
            st.markdown(msg["content"])

    prompt = st.chat_input("Ask your stock analyst…") or clicked

    if prompt:
        st.session_state["chat_history"].append({"role": "user", "content": prompt})
        with st.chat_message("user"):
            st.markdown(prompt)

        with st.chat_message("assistant"):
            stream = llm_agent.stream_chat(
                client, context, st.session_state["chat_history"]
            )
            full = st.write_stream(stream)
        st.session_state["chat_history"].append(
            {"role": "assistant", "content": full}
        )

    if st.session_state["chat_history"]:
        if st.button("🗑️ Clear conversation"):
            st.session_state["chat_history"] = []
            st.rerun()
