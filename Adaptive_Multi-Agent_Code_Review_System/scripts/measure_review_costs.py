"""Measure REAL heavy-vs-light review cost/latency from live LangSmith runs.

There were no genuine review runs traced (the LangGraph runs in the project are
test-suite executions with mocked clients -> 0 tokens). This runs the actual
graph with live model clients N times per path, then reads the measured token
usage, USD cost, and latency back from LangSmith.

Isolation (so we measure the LLM path, not infra noise):
  * in-memory checkpointer (no stray sqlite),
  * E2B disabled (local syntax check; no micro-VM latency),
  * Mem0 disabled (no memory-recall network hop).

    python scripts/measure_review_costs.py [N]
"""

from __future__ import annotations

import os
import statistics as st
import sys
import time
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from dotenv import load_dotenv

load_dotenv()

# Isolate to the pure LLM path BEFORE importing config/graph.
os.environ["CHECKPOINTER_BACKEND"] = "memory"
os.environ["E2B_API_KEY"] = ""
os.environ["MEM0_ENABLED"] = "false"
os.environ["MEM0_API_KEY"] = ""
# The configured compiler model (deepseek-ai/DeepSeek-V3.2) 404s on Nebius now;
# substitute the available DeepSeek tier so the heavy path can run end-to-end.
os.environ.setdefault("COMPILER_MODEL", "deepseek-ai/DeepSeek-V4-Pro")

# Per-1M-token USD prices by model id. Llama/Qwen are the real Nebius Base rates;
# DeepSeek-V4-Pro is priced as a documented PROXY (the prior DeepSeek tier rate),
# since the configured V3.2 model is unavailable and V4-Pro has no published rate.
PRICES = {
    "meta-llama/Llama-3.3-70B-Instruct": (0.13, 0.40),
    "Qwen/Qwen3-30B-A3B-Instruct-2507": (0.10, 0.30),
    "deepseek-ai/DeepSeek-V4-Pro": (0.50, 1.50),  # PROXY rate
}
_PER_1M = 1e-6


def _run_cost(prompt_t: int, completion_t: int, model: str) -> float:
    pin, pout = PRICES.get(model, (0.0, 0.0))
    return (prompt_t * pin + completion_t * pout) * _PER_1M

LIGHT_FILES = {"calc.py": "def add(a, b):\n    return a + b\n"}
HEAVY_FILES = {
    "app.py": (
        "def get_user(db, user_id):\n"
        "    q = \"SELECT * FROM users WHERE id = '\" + user_id + \"'\"\n"
        "    return db.execute(q)\n"
    ),
}


def _percentile(values, p):
    if not values:
        return 0.0
    ordered = sorted(values)
    k = max(0, min(len(ordered) - 1, int(round(p * (len(ordered) - 1)))))
    return ordered[k]


def main() -> int:
    n = int(sys.argv[1]) if len(sys.argv) > 1 else 5
    if not os.getenv("NEBIUS_API_KEY"):
        print("NEBIUS_API_KEY required for live review runs.")
        return 1

    from langchain_core.tracers.langchain import wait_for_all_tracers
    from langsmith import Client

    from graph import build_graph, build_run_config

    client = Client()
    project = os.getenv("LANGSMITH_PROJECT") or "default"
    # Batch measurement can't attest interactively — run Heavy end-to-end (one trace).
    graph = build_graph(attest_heavy=False)
    batch = uuid.uuid4().hex[:8]
    batch_start = time.time()

    print(f"Running {n} LIGHT + {n} HEAVY real reviews (batch {batch})...")
    for path, files in (("light", LIGHT_FILES), ("heavy", HEAVY_FILES)):
        for i in range(n):
            tid = f"measure-{batch}-{path}-{i}"
            cfg = build_run_config(tid, f"local://measure/{path}", files, "Python")
            cfg["metadata"]["measure_batch"] = batch
            cfg["tags"] = list(cfg.get("tags", [])) + [f"measure:{batch}"]
            state = {
                "source_files": files, "target_language": "Python",
                "repo_url": f"local://measure/{path}", "correction_attempts": 0,
                "files_to_correct": {}, "approved_by_user": False,
            }
            t0 = time.perf_counter()
            graph.invoke(state, cfg)  # runs to the HITL interrupt (after all LLM calls)
            print(f"  {path} #{i}: {(time.perf_counter()-t0):.1f}s wall")

    print("\nFlushing traces and reading measured metrics back from LangSmith...")
    wait_for_all_tracers()
    client.flush()

    from collections import Counter
    from datetime import datetime, timezone
    since = datetime.fromtimestamp(batch_start - 5, tz=timezone.utc)
    buckets = {"light": [], "heavy": []}
    deadline = time.time() + 120
    while time.time() < deadline:
        buckets = {"light": [], "heavy": []}
        for r in client.list_runs(project_name=project, start_time=since,
                                  filter=f'has(tags, "measure:{batch}")', is_root=True):
            md = (r.extra or {}).get("metadata") or {}
            route = md.get("execution_path")
            if route in buckets and r.end_time and r.start_time:
                buckets[route].append(r)
        if len(buckets["light"]) >= n and len(buckets["heavy"]) >= n:
            break
        time.sleep(5)

    def _trace_tokens_cost(root):
        """Sum tokens + cost over every LLM run in this trace (any depth)."""
        toks = 0
        cost = 0.0
        by_model = Counter()
        for lr in client.list_runs(project_name=project, trace_id=root.id, run_type="llm"):
            model = ((lr.extra or {}).get("metadata") or {}).get("ls_model_name", "?")
            pt = getattr(lr, "prompt_tokens", 0) or 0
            ct = getattr(lr, "completion_tokens", 0) or 0
            toks += (lr.total_tokens or (pt + ct))
            cost += _run_cost(pt, ct, model)
            by_model[model] += (lr.total_tokens or (pt + ct))
        return toks, cost, by_model

    print("\n=== MEASURED heavy-vs-light review cost (live Nebius runs) ===")
    print(f"{'path':6s} {'runs':>4s} {'avg_tokens':>11s} {'avg_cost':>11s} "
          f"{'med_lat':>9s} {'p95_lat':>9s}  {'calls/run':>9s}")
    summary = {}
    model_totals = {"light": Counter(), "heavy": Counter()}
    for path in ("light", "heavy"):
        runs = buckets[path]
        toks, costs, calls = [], [], []
        for r in runs:
            t, c, bm = _trace_tokens_cost(r)
            toks.append(t)
            costs.append(c)
            calls.append(sum(1 for _ in client.list_runs(
                project_name=project, trace_id=r.id, run_type="llm")))
            model_totals[path] += bm
        lats = [(r.end_time - r.start_time).total_seconds() for r in runs]
        summary[path] = {
            "n": len(runs),
            "avg_tokens": st.mean(toks) if toks else 0,
            "avg_cost": st.mean(costs) if costs else 0.0,
            "med_lat": st.median(lats) if lats else 0.0,
            "p95_lat": _percentile(lats, 0.95),
            "avg_calls": st.mean(calls) if calls else 0,
        }
        s = summary[path]
        print(f"{path:6s} {s['n']:>4d} {s['avg_tokens']:>11.0f} "
              f"${s['avg_cost']:>10.6f} {s['med_lat']:>8.2f}s {s['p95_lat']:>8.2f}s "
              f"{s['avg_calls']:>9.1f}")

    print("\nPer-model token totals:")
    for path in ("light", "heavy"):
        for model, t in model_totals[path].most_common():
            print(f"  {path:6s} {model:42s} {t}")

    if summary["light"]["n"] and summary["heavy"]["n"]:
        dc = summary["heavy"]["avg_cost"] - summary["light"]["avg_cost"]
        dl = summary["heavy"]["p95_lat"] - summary["light"]["p95_lat"]
        print(f"\nPer-misroute delta (heavy - light): +${dc:.6f} cost, +{dl:.2f}s p95 latency")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
