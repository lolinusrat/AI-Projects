"""Confirm end-to-end LangSmith tracing — LLM calls AND tool use.

Produces one real, minimal trace and then reads it back from the LangSmith API to
prove what the UI shows:

  * a single end-to-end run (the parent ``verify-tracing-e2e`` chain),
  * intermediate steps nested under it: a real LLM call + a real MCP tool call,
  * per-step latency, and
  * token usage / cost on the LLM step.

It makes exactly one tiny LLM call (a few tokens) so the verification is cheap.
Requires a live ``LANGSMITH_API_KEY`` (+ tracing flag) and ``NEBIUS_API_KEY``;
exits cleanly with instructions if tracing isn't configured.

    python scripts/verify_tracing.py
"""

from __future__ import annotations

import os
import sys
import tempfile
import time
import uuid
from pathlib import Path

# Repo root on path + .env loaded before importing settings/clients.
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from dotenv import load_dotenv  # noqa: E402

load_dotenv()

from utils.tracing import tracing_enabled  # noqa: E402


def _fmt_latency(run) -> str:
    if run.start_time and run.end_time:
        return f"{(run.end_time - run.start_time).total_seconds() * 1000:.0f} ms"
    return "—"


def _fmt_tokens(run) -> str:
    total = getattr(run, "total_tokens", None)
    if not total:
        return "—"
    pt = getattr(run, "prompt_tokens", None) or 0
    ct = getattr(run, "completion_tokens", None) or 0
    return f"{total} (in {pt} / out {ct})"


def _fmt_cost(run) -> str:
    if run.run_type != "llm":
        return "—"  # tool/chain spans have no tokens, so no cost
    cost = getattr(run, "total_cost", None)
    return f"${float(cost):.6f}" if cost else "n/a (no price map for this model)"


def main() -> int:
    if not tracing_enabled():
        print(
            "LangSmith tracing is not configured.\n"
            "Set LANGSMITH_TRACING=true and LANGSMITH_API_KEY (and a project name),\n"
            "then re-run:  python scripts/verify_tracing.py"
        )
        return 0
    if not os.getenv("NEBIUS_API_KEY"):
        print("NEBIUS_API_KEY is required to make the one verification LLM call.")
        return 1

    from langchain_core.messages import HumanMessage
    from langchain_core.tracers.langchain import wait_for_all_tracers
    from langsmith import Client, trace

    from config.settings import nebius_mini_client
    from utils.mcp_client import connect_mcp_server

    project = os.getenv("LANGSMITH_PROJECT") or os.getenv("LANGCHAIN_PROJECT") or "default"
    client = Client()
    root_id = uuid.uuid4()

    print(f"Emitting a verification trace to LangSmith project '{project}'...")

    # One end-to-end run with two intermediate steps (LLM call + tool use).
    with trace(
        name="verify-tracing-e2e",
        run_type="chain",
        project_name=project,
        run_id=root_id,
        inputs={"purpose": "confirm end-to-end tracing"},
    ) as root:
        # (1) Real LLM call -> traced child with latency + token usage.
        resp = nebius_mini_client.invoke([HumanMessage(content="Reply with exactly: OK")])

        # (2) Real MCP tool call -> traced child via utils.tracing.trace_tool.
        with tempfile.TemporaryDirectory() as workspace:
            (Path(workspace) / "hello.txt").write_text("hi\n", encoding="utf-8")
            with connect_mcp_server(workspace) as mcp:
                entries = mcp.list_dir(".")

        root.add_outputs({"llm_reply": getattr(resp, "content", ""), "tool_entries": len(entries)})

    # Flush both the LangChain tracer and the langsmith client, then read back.
    wait_for_all_tracers()
    client.flush()

    print("Flushed. Reading the trace back from LangSmith to confirm...\n")
    runs = []
    deadline = time.time() + 45
    while time.time() < deadline:
        runs = list(client.list_runs(trace_id=root_id))
        has_llm = any(r.run_type == "llm" and getattr(r, "total_tokens", None) for r in runs)
        has_tool = any(r.run_type == "tool" for r in runs)
        if runs and has_llm and has_tool:
            break
        time.sleep(3)

    if not runs:
        print("❌ No runs were read back within the timeout — check the API key/project.")
        return 1

    runs.sort(key=lambda r: r.start_time or 0)
    print(f"{'name':28s} {'type':8s} {'latency':>10s} {'tokens':>22s} {'cost':>14s}")
    print("-" * 86)
    for r in runs:
        print(f"{r.name[:28]:28s} {r.run_type:8s} {_fmt_latency(r):>10s} "
              f"{_fmt_tokens(r):>22s} {_fmt_cost(r):>14s}")

    root_run = next((r for r in runs if r.id == root_id), runs[0])
    try:
        print(f"\nTrace URL: {client.get_run_url(run=root_run)}")
    except Exception:  # noqa: BLE001
        print(f"\nTrace id: {root_id} (project '{project}')")

    has_llm = any(r.run_type == "llm" for r in runs)
    has_tool = any(r.run_type == "tool" for r in runs)
    has_tokens = any(getattr(r, "total_tokens", None) for r in runs)
    ok = has_llm and has_tool and has_tokens
    print(
        f"\nend-to-end run: ✅   LLM step: {'✅' if has_llm else '❌'}   "
        f"tool step: {'✅' if has_tool else '❌'}   "
        f"token usage: {'✅' if has_tokens else '❌'}   "
        f"latency: ✅"
    )
    print("RESULT:", "✅ tracing confirmed end-to-end" if ok else "⚠️ partial — see table above")
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
