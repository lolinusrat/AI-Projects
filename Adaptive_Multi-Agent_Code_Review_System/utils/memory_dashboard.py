"""Streamlit memory-auditing panel for the Mem0 agentic-memory layer.

Renders a sidebar inspector for the episodic rejections / linter preferences the
graph has stored for one repository, with per-node wipe controls.

Defensive and backend-agnostic by design: it delegates all I/O to
`utils.memory` (hosted `MemoryClient` vs OSS `Memory`, graceful no-op when Mem0
is absent or unconfigured) and inherits the writer's per-repo scoping, so the
panel shows exactly what the agents persisted for the given identifier.
"""

from __future__ import annotations

import importlib.util

import streamlit as st

from utils.memory import delete_memory, get_memories

_TITLE_LEN = 50


def _truncate(text: str, limit: int = _TITLE_LEN) -> str:
    """One-line, whitespace-collapsed title for an expander header."""
    text = " ".join((text or "").split())
    return text if len(text) <= limit else text[: limit - 1] + "…"


def render_memory_dashboard(repo_id: str) -> None:
    """Render the Mem0 memory inspector for `repo_id` in the Streamlit sidebar.

    Safe to call unconditionally on every rerun: it no-ops cleanly when the
    `mem0` package is missing, the layer is unconfigured, or `repo_id` is empty.
    """
    # 1. Defensive initialization — Mem0 is an optional dependency.
    if importlib.util.find_spec("mem0") is None:
        st.sidebar.warning(
            "🧠 Memory layer unavailable — install `mem0ai` to enable the inspector."
        )
        return

    if not repo_id:
        return

    # Interaction gate (toggle on modern Streamlit, checkbox as a fallback).
    toggle = getattr(st.sidebar, "toggle", st.sidebar.checkbox)
    if not toggle("🧠 Open Memory Inspector", key=f"mem_inspector::{repo_id}"):
        return

    # 2. Context retrieval — backend-agnostic and guarded; get_memories() already
    #    traps connection/config errors and degrades to [], but we stay defensive.
    try:
        memories = get_memories(repo_id)
    except Exception as exc:  # noqa: BLE001 — never let the panel crash the app
        st.sidebar.error(f"Memory store unavailable: {exc}")
        return

    # 5. Empty-state handling.
    if not memories:
        st.sidebar.info(
            "No behavioral profiles or rejections captured for this repository yet."
        )
        return

    # 3. Interactive visualization.
    st.sidebar.success(f"🧠 Tracking {len(memories)} learned rule(s) for this repository.")
    for m in memories:
        mem_id = m.get("id")
        text = m.get("text") or m.get("memory") or ""
        with st.sidebar.expander(_truncate(text) or "(empty memory)"):
            st.markdown(text or "_no text recorded_")
            st.json(m.get("metadata") or {})

            # 4. State mutation — wipe a single memory node.
            if mem_id and st.button("🗑️ Wipe Memory Node", key=f"wipe::{mem_id}"):
                if delete_memory(mem_id):
                    getattr(st, "toast", lambda *a, **k: None)("🧠 Memory node wiped.")
                    st.rerun()
                else:
                    st.error("Could not wipe this memory node.")
