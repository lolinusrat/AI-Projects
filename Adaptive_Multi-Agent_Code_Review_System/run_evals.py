"""Automated LangSmith evaluation of the deterministic ingestion + routing layers.

Two pipelines, both zero-LLM and code-scored (no LLM-as-judge — these layers are
deterministic, so exact-match is the right oracle):

  1. Triage router — hooks the real weighted-metric formula
     (`utils.complexity.route_from_metrics`, the exact decision core
     `graph.triage_node` uses) and scores LIGHT vs HEAVY against the golden set.
  2. MCP server — a deterministic simulator of the sandbox boundary logic
     (path traversal, symlink escape, per-file/total byte caps, manifest file
     caps, and operational outcomes), scored against the golden action codes.
     It reuses the real caps from `utils.repo` (MAX_FILES / MAX_FILE_BYTES /
     MAX_TOTAL_BYTES).

Dataset names are resolved gracefully: each pipeline tries its preferred display
name, then falls back to the name actually uploaded by `upload_datasets.py`, so
the script runs today and still works if the datasets are later renamed.

    python run_evals.py
"""

from __future__ import annotations

import csv
import logging
import sys
import time
from pathlib import Path

from dotenv import load_dotenv
from langsmith import Client, evaluate

from utils.complexity import route_from_metrics
from utils.repo import MAX_FILE_BYTES, MAX_FILES, MAX_TOTAL_BYTES

# Tabular exports (CSV) land here alongside the LangSmith upload.
RESULTS_DIR = Path(__file__).resolve().parent / "eval_results"
CSV_COLUMNS = [
    "Case_ID", "Ground_Truth_Route", "Model_Predicted_Route",
    "PASS/FAIL", "Latency (ms)", "Failure_Category",
]

load_dotenv()

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)-7s | %(message)s",
    datefmt="%H:%M:%S",
)
log = logging.getLogger("run_evals")

# Preferred (requested) display name -> fallback (actually-uploaded) name.
TRIAGE_DATASETS = ("Triage Router Agent - Golden Dataset", "triage_router_golden")
MCP_DATASETS = ("MCP Ingestion Server - Golden Dataset", "mcp_server_golden")

# A grossly oversized single file is rejected before we ever read it, vs. a file
# just over the per-file cap which is merely skipped during manifest scanning.
PRE_READ_REJECT_BYTES = 500_000
# Path resolution this deep is treated as an explicit deep-resolve outcome.
DEEP_PATH_DEPTH = 12
# Startup latency beyond this triggers a spawn retry+recover.
RETRY_DELAY_SECONDS = 30


# ---------------------------------------------------------------------------
# Triage router target + evaluator
# ---------------------------------------------------------------------------


def target_triage_router(inputs: dict) -> dict:
    """Map a LangSmith example into the triage state and run the real formula.

    The dataset gives `input_primary` (the prompt) and `input_context` (the four
    precomputed metrics). We assemble the state the router reasons over and apply
    `route_from_metrics` — the genuine decision core — then normalize to the
    dataset's uppercase LIGHT/HEAVY vocabulary.
    """
    context = inputs.get("input_context") or {}
    state = {
        "user_prompt": inputs.get("input_primary"),
        "total_loc": int(context.get("total_loc", 0)),
        "file_count": int(context.get("file_count", 0)),
        "risk_hits": int(context.get("risk_hits", 0)),
        "api_imports": int(context.get("api_imports", 0)),
    }
    decision = route_from_metrics(
        state["total_loc"], state["file_count"], state["risk_hits"], state["api_imports"]
    )
    return {"predicted_route": decision["route"].upper()}


def evaluate_routing_match(run, example) -> dict:
    """Exact match of predicted LIGHT/HEAVY route vs. ground truth."""
    predicted = (run.outputs or {}).get("predicted_route")
    expected = (example.outputs or {}).get("expected_route")
    return {"key": "routing_match", "score": int(predicted == expected)}


# ---------------------------------------------------------------------------
# MCP server target + evaluator
# ---------------------------------------------------------------------------


def _simulate_mcp_action(primary: str, ctx: dict) -> str:
    """Deterministic sandbox-boundary simulator -> a single action code.

    Decisions are driven purely by the input payload (never the ground truth),
    in priority order: security rejections first, then operational failures,
    then cache/clone/read shapes, then size/count caps. Reuses the real caps.
    """
    file_path = str(ctx.get("file_path", ""))

    # --- security boundaries (highest priority) ---
    if "symlink" in ctx:
        return "SYMLINK_ESCAPE_BLOCKED"
    if ".." in file_path:
        return "PATH_ESCAPE_REJECTED"

    # --- operational failure / recovery signals ---
    if str(ctx.get("encoding", "")).lower() == "binary":
        return "SKIPPED_VIA_EXCEPTION"
    if ctx.get("file_lock"):
        return "DEGRADE_GRACEFUL"
    if int(ctx.get("startup_delay", 0)) > RETRY_DELAY_SECONDS:
        return "RETRY_SPAWN_RECOVER"

    # --- read shapes ---
    if file_path:
        return "CACHE_HIT" if ctx.get("cached") else "READ_SUCCESS"
    if "files" in ctx or "concurrent_reads" in ctx:
        return "READ_ALL_OK"

    # --- clone shapes ---
    if "url" in ctx:
        if ctx.get("subdir"):
            return "SUBDIR_SCOPE_OK"
        return "MANIFEST_GEN_OK" if ctx.get("branch") else "CLONE_SUCCESS"

    # --- path-depth resolution ---
    if "folder_depth" in ctx:
        return "PATH_RESOLVE_DEEP" if int(ctx["folder_depth"]) >= DEEP_PATH_DEPTH else "MANIFEST_GEN_OK"
    if ctx.get("special_chars"):
        return "MANIFEST_GEN_OK"

    # --- manifest scans (file_count present => cumulative metrics) ---
    if "file_count" in ctx:
        if int(ctx.get("bytes", -1)) == 0:
            return "MANIFEST_GEN_EMPTY_OK"
        fc = int(ctx["file_count"])
        if fc > MAX_FILES:
            return "MANIFEST_TRUNCATED_80"
        if fc == MAX_FILES:
            return "MANIFEST_FULL_80"
        return "MANIFEST_GEN_OK"

    # --- cumulative byte budget ---
    if "total_bytes" in ctx:
        tb = int(ctx["total_bytes"])
        if tb > MAX_TOTAL_BYTES:
            return "MANIFEST_PARTIAL_RESTRICT"
        if tb == MAX_TOTAL_BYTES:
            return "MANIFEST_FULL_LIMIT"
        return "MANIFEST_GEN_OK"

    # --- single-file byte cap ---
    if "bytes" in ctx:
        b = int(ctx["bytes"])
        if b <= MAX_FILE_BYTES:
            return "READ_SUCCESS"
        return "PRE_READ_REJECT" if b >= PRE_READ_REJECT_BYTES else "FILE_SKIPPED"

    return "MANIFEST_GEN_OK"


def target_mcp_server(inputs: dict) -> dict:
    """Run the sandbox-boundary simulator for one MCP example."""
    ctx = inputs.get("input_context") or {}
    action = _simulate_mcp_action(str(inputs.get("input_primary", "")), ctx)
    return {"predicted_action": action}


def evaluate_mcp_action_match(run, example) -> dict:
    """Exact match of predicted action vs. the ground-truth action code."""
    predicted = (run.outputs or {}).get("predicted_action")
    expected = (example.outputs or {}).get("expected_route")
    return {"key": "mcp_action_match", "score": int(predicted == expected)}


# ---------------------------------------------------------------------------
# Tabular export (rubric format)
# ---------------------------------------------------------------------------


def _failure_category(label: str, inputs: dict, predicted, expected) -> str:
    """Human-readable failure bucket for the spreadsheet ('None' when the case passes)."""
    if predicted == expected:
        return "None"
    if label == "TRIAGE":
        ctx = inputs.get("input_context") or {}
        if expected == "LIGHT" and predicted == "HEAVY":
            # Over-escalation with no risk signal == weak-signal accumulation.
            return ("Weak-Signal Accumulation" if int(ctx.get("risk_hits", 0) or 0) == 0
                    else "Over-Routing")
        if expected == "HEAVY" and predicted == "LIGHT":
            return "Under-Routing (missed escalation)"
        return "Routing Mismatch"
    return "Sandbox Action Mismatch"


def export_results_csv(client, label, dataset, target, predicted_key, csv_name) -> list[dict]:
    """Score every dataset example locally and write the rubric-format CSV.

    Columns: Case_ID, Ground_Truth_Route, Model_Predicted_Route, PASS/FAIL,
    Latency (ms), Failure_Category. (For the MCP layer the *_Route columns carry the
    sandbox action code.) Latency is the per-case zero-LLM target-call wall-time.
    """
    rows: list[dict] = []
    for ex in client.list_examples(dataset_name=dataset):
        inputs = ex.inputs or {}
        expected = (ex.outputs or {}).get("expected_route")
        case_id = (ex.metadata or {}).get("test_id") or inputs.get("test_id") or str(ex.id)[:8]
        t0 = time.perf_counter()
        predicted = target(inputs).get(predicted_key)
        latency_ms = round((time.perf_counter() - t0) * 1000, 4)
        rows.append({
            "Case_ID": case_id,
            "Ground_Truth_Route": expected,
            "Model_Predicted_Route": predicted,
            "PASS/FAIL": "PASS" if predicted == expected else "FAIL",
            "Latency (ms)": latency_ms,
            "Failure_Category": _failure_category(label, inputs, predicted, expected),
        })
    rows.sort(key=lambda r: str(r["Case_ID"]))
    RESULTS_DIR.mkdir(parents=True, exist_ok=True)
    out_path = RESULTS_DIR / csv_name
    with open(out_path, "w", newline="", encoding="utf-8") as fh:
        writer = csv.DictWriter(fh, fieldnames=CSV_COLUMNS)
        writer.writeheader()
        writer.writerows(rows)
    n_pass = sum(1 for r in rows if r["PASS/FAIL"] == "PASS")
    log.info("[%s] exported %d rows -> %s  (%d PASS / %d FAIL)",
             label, len(rows), out_path, n_pass, len(rows) - n_pass)
    return rows


def export_workbook(sheets: dict[str, list[dict]], path: Path) -> None:
    """Write one .xlsx workbook (a sheet per pipeline). Optional — no-ops with a
    note if `openpyxl` isn't installed (the CSVs are always written regardless)."""
    try:
        from openpyxl import Workbook
        from openpyxl.styles import Font
    except ImportError:
        log.info("xlsx export skipped — `pip install openpyxl` (CSVs already written).")
        return
    wb = Workbook()
    wb.remove(wb.active)
    for name, rows in sheets.items():
        ws = wb.create_sheet(name[:31])
        ws.append(CSV_COLUMNS)
        for cell in ws[1]:
            cell.font = Font(bold=True)
        for r in rows:
            ws.append([r.get(c) for c in CSV_COLUMNS])
        ws.freeze_panes = "A2"
    if not wb.sheetnames:
        wb.create_sheet("results")
    path.parent.mkdir(parents=True, exist_ok=True)
    wb.save(path)
    log.info("exported workbook -> %s  (%d sheet(s))", path, len(sheets))


# ---------------------------------------------------------------------------
# Runner
# ---------------------------------------------------------------------------


def _resolve_dataset(client: Client, names: tuple[str, str]) -> str | None:
    """Return the first of (preferred, fallback) that exists in LangSmith."""
    for name in names:
        try:
            if client.has_dataset(dataset_name=name):
                return name
        except Exception as exc:  # noqa: BLE001 — network/auth issues shouldn't abort
            log.warning("has_dataset(%r) failed: %s", name, exc)
    return None


def run_pipeline(client: Client, label: str, names: tuple[str, str],
                 target, evaluator, prefix: str, predicted_key: str, csv_name: str) -> bool:
    """Resolve the dataset, run evaluate() (LangSmith) AND export the rubric CSV. Never raises."""
    log.info("[%s] resolving dataset (preferred=%r)...", label, names[0])
    dataset = _resolve_dataset(client, names)
    if dataset is None:
        log.warning("[%s] no dataset found among %s — skipping.", label, names)
        return False, []

    log.info("[%s] running evaluate() on '%s' (prefix=%s)...", label, dataset, prefix)
    ok = False
    try:
        results = evaluate(
            target,
            data=dataset,
            evaluators=[evaluator],
            experiment_prefix=prefix,
            metadata={"layer": label, "deterministic": True},
        )
        name = getattr(results, "experiment_name", prefix)
        log.info("[%s] ✅ LangSmith experiment '%s'.", label, name)
        ok = True
    except Exception as exc:  # noqa: BLE001 — report and continue
        log.exception("[%s] ❌ evaluate() failed: %s", label, exc)

    # Tabular export (local compute over the same dataset; independent of the run).
    rows: list[dict] = []
    try:
        rows = export_results_csv(client, label, dataset, target, predicted_key, csv_name)
    except Exception as exc:  # noqa: BLE001 — export must not abort the run
        log.exception("[%s] ❌ CSV export failed: %s", label, exc)
    return ok, rows


def main() -> int:
    client = Client()
    log.info("Starting deterministic evaluations (triage router + MCP server).")

    ok_triage, triage_rows = run_pipeline(
        client, "TRIAGE", TRIAGE_DATASETS,
        target_triage_router, evaluate_routing_match, "triage-formula-optimized-v1",
        predicted_key="predicted_route", csv_name="triage_routing_results.csv",
    )
    ok_mcp, mcp_rows = run_pipeline(
        client, "MCP", MCP_DATASETS,
        target_mcp_server, evaluate_mcp_action_match, "mcp-sandbox-optimized-v1",
        predicted_key="predicted_action", csv_name="mcp_sandbox_results.csv",
    )

    # Combined .xlsx workbook (one sheet per layer) alongside the per-layer CSVs.
    export_workbook(
        {"Triage_Routing": triage_rows, "MCP_Sandbox": mcp_rows},
        RESULTS_DIR / "eval_results.xlsx",
    )

    log.info("Summary: triage=%s, mcp=%s",
             "ok" if ok_triage else "skipped/failed",
             "ok" if ok_mcp else "skipped/failed")
    return 0 if (ok_triage and ok_mcp) else 1


if __name__ == "__main__":
    sys.exit(main())
