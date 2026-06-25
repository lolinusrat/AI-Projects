"""LangSmith tracing helpers for non-LLM **tool** spans.

LLM calls are already traced automatically: every model client is a LangChain
`ChatOpenAI`/`ChatAnthropic`, and LangGraph + LangChain emit the run tree (per-node
spans, latency, token usage) to LangSmith whenever tracing is enabled via env —
the graph threads each node's `RunnableConfig` into `.invoke()` so the parallel
fan-out and nested loops stay correctly parented (see graph.py).

What LangChain does NOT see are the plain-Python **tool** calls: the Git/FS MCP
tools and the E2B sandbox validation. `trace_tool(...)` wraps those so they show
up as `tool` spans (with inputs, outputs, and latency) nested under the active
run — making the trace genuinely end-to-end (LLM calls *and* tool use).

Everything here degrades to a zero-overhead no-op when tracing is off or the
`langsmith` SDK is unavailable, so it is always safe to call.
"""

from __future__ import annotations

import os
from contextlib import contextmanager
from typing import Any, Callable, Dict, Iterator

try:  # langsmith is a hard dep in practice, but stay import-safe regardless.
    from langsmith import trace as _ls_trace
except Exception:  # pragma: no cover - SDK missing -> tracing becomes a no-op
    _ls_trace = None

_TRUTHY = {"1", "true", "yes", "on"}


def tracing_enabled() -> bool:
    """True when LangSmith tracing is both requested and credentialed.

    Accepts the legacy ``LANGCHAIN_*`` and the newer ``LANGSMITH_*`` env names,
    mirroring the badge logic in app.py.
    """
    flag = (os.getenv("LANGCHAIN_TRACING_V2") or os.getenv("LANGSMITH_TRACING") or "").lower()
    has_key = bool(os.getenv("LANGCHAIN_API_KEY") or os.getenv("LANGSMITH_API_KEY"))
    return flag in _TRUTHY and has_key


@contextmanager
def trace_tool(name: str, inputs: Dict[str, Any]) -> Iterator[Callable[[Any], None]]:
    """Open a LangSmith ``tool`` span named `name`.

    Yields a setter; call it with the tool's return value to record outputs:

        with trace_tool("git_clone", {"repo_url": url}) as set_output:
            result = do_clone(url)
            set_output(result)

    No-op (yields a do-nothing setter) when tracing is disabled or the SDK is
    missing, so callers need no conditional logic of their own.
    """
    if _ls_trace is None or not tracing_enabled():
        yield lambda _output: None
        return

    with _ls_trace(name=name, run_type="tool", inputs=inputs) as run_tree:
        def _set_output(output: Any) -> None:
            try:
                run_tree.add_outputs({"result": output})
            except Exception:  # noqa: BLE001 — tracing must never break the call
                pass

        yield _set_output
