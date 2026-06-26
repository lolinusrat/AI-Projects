"""Streamlit front-end for the multi-agent code review graph.

Drives the LangGraph human-in-the-loop flow:

  1. Create an isolated sandbox and seed state with `repo_url` + `workspace_path`;
     ingestion happens *inside* the graph — `triage_node` clones the repo through
     the Git/Filesystem MCP server and records a `file_manifest`. The full corpus
     is never passed in or checkpointed; nodes read files lazily via MCP.
  2. Invoke the graph; it interrupts *after* `db_logger_node` (per
     `interrupt_after=["db_logger_node"]` in graph.py), leaving a draft
     `final_report` on the checkpointed state.
  3. Show the draft and a Human-in-the-Loop approval panel.
       - Approve & Export -> set approved_by_user=True, resume to END, write
         CODE_REVIEW_FINDINGS.md (+ patch artifacts).
       - Reject & Clear   -> reset session state and wipe the sandbox.

The compiled `graph` is a module-level singleton with a config-selected
checkpointer (SqliteSaver by default); Streamlit reruns re-import the cached
module, so the checkpoint for our thread_id persists across button clicks.
"""

from __future__ import annotations

import os
import re
import shutil
import time
import uuid

import streamlit as st

from graph import (
    HEAVY_PATH_GATE,
    build_run_config,
    graph,
    handle_heavy_attestation,
    handle_override_to_light,
    load_review_files,
)
from utils.complexity import (
    FILES_PER_POINT,
    HEAVY_API_IMPORTS,
    HEAVY_FILE_COUNT,
    HEAVY_LOC,
    HEAVY_SCORE,
    LOC_PER_POINT,
    WEIGHT_API,
    WEIGHT_RISK,
)

from utils.analytics import (
    findings_over_time,
    load_review_history,
    runs_by_language,
    runs_by_route,
    summary_metrics,
)
from utils.memory_dashboard import render_memory_dashboard
from utils.patches import build_patch_diff

# --- Constants --------------------------------------------------------------
CLONE_ROOT = ".tmp_repos"
# Per-session clone sandboxes are never explicitly removed when a browser session
# ends, so they pile up under CLONE_ROOT. Prune ones older than this on startup.
SANDBOX_MAX_AGE_HOURS = float(os.getenv("SANDBOX_MAX_AGE_HOURS", "24"))

_DEFAULTS = {
    "phase": "idle",          # idle | awaiting_attestation | awaiting_approval | done
    "session_id": None,       # unique per browser session -> graph thread_id
    "final_report": None,
    "complexity_profile": None,
    "route": None,
    "repo_url": None,         # active repo identifier (scopes the memory panel)
    "repo_path": None,
    "source_files": None,
    "target_language": None,
    "patch_diff": None,       # unified diff of auto-patched files (export)
    "patched_dir": None,      # folder where patched files were written
    "structured_findings": None,  # per-finding objects for the curation panel
}


# --- Per-session helpers ----------------------------------------------------
def _new_session_id() -> str:
    return f"review-{uuid.uuid4().hex[:12]}"


def _config() -> dict:
    """LangGraph config scoped to this browser session's thread."""
    return {"configurable": {"thread_id": st.session_state.session_id}}


def _clone_dir() -> str:
    """Temp clone directory unique to this session (no cross-user collisions)."""
    return os.path.join(CLONE_ROOT, st.session_state.session_id)


def _report_path() -> str:
    """Per-session export path so concurrent exports don't overwrite each other."""
    return f"CODE_REVIEW_FINDINGS_{st.session_state.session_id}.md"


def _patches_diff_path() -> str:
    return f"CODE_REVIEW_PATCHES_{st.session_state.session_id}.diff"


def _patched_dir() -> str:
    return f"CODE_REVIEW_PATCHED_{st.session_state.session_id}"


_FENCE_OPEN = re.compile(r"^```([\w+.-]*)\s*$")  # a line that *is* a fence delimiter
_COLLAPSE_MIN_LINES = 12  # only collapse code blocks at least this long


def render_triage_metrics(profile: dict | None, route: str | None) -> None:
    """Render the exact zero-LLM triage metrics that drove the route decision.

    Surfaces the four raw signals, the transparent weighted-score breakdown vs. the
    Heavy cutoff, and the explicit human-readable triggers + matched risk keywords —
    so a reviewer can see *why* a codebase was (or wasn't) escalated to the Heavy path.
    """
    if not profile:
        return
    bd = profile.get("score_breakdown") or {}
    score = profile.get("score")
    loc = profile.get("total_loc", 0)
    files = profile.get("file_count", 0)
    risk = profile.get("risk_hits", 0)
    api = profile.get("api_imports", 0)
    cutoff = profile.get("heavy_score", HEAVY_SCORE)

    c1, c2, c3, c4 = st.columns(4)
    c1.metric("Lines of code", loc)
    c2.metric("Files", files)
    c3.metric("Risk-keyword hits", risk)
    c4.metric("External API imports", api)

    # Composite score, with the exact derivation of each weighted component.
    st.markdown(
        f"**Composite score {score}** = "
        f"risk {bd.get('risk', 0)} ({risk}×{WEIGHT_RISK}) + "
        f"api {bd.get('api', 0)} ({api}×{WEIGHT_API}) + "
        f"loc {bd.get('loc', 0)} ({loc}//{LOC_PER_POINT}) + "
        f"files {bd.get('files', 0)} ({files}//{FILES_PER_POINT})  ·  Heavy cutoff ≥ {cutoff}"
    )
    st.caption(
        f"How it's computed: `risk_hits×{WEIGHT_RISK} + api_imports×{WEIGHT_API} + "
        f"LOC//{LOC_PER_POINT} + files//{FILES_PER_POINT}`. Routes **HEAVY** if the score "
        f"reaches the cutoff (≥ {cutoff}) **or** any direct trigger fires — any risk keyword, "
        f"LOC > {HEAVY_LOC}, files > {HEAVY_FILE_COUNT}, or API imports ≥ {HEAVY_API_IMPORTS}."
    )

    triggers = profile.get("triggers") or []
    if triggers:
        st.markdown("**Escalation triggers:** " + "  ".join(f"`{t}`" for t in triggers))
    elif route == "light":
        st.caption("No Heavy trigger fired — routed Light.")

    keywords = profile.get("matched_risk_keywords") or []
    if keywords:
        # Render each matched pattern as inline code (cleanly handles trailing
        # spaces / "(" in patterns like `select `, `query(`, `insert into`).
        shown = " · ".join(f"`{k.strip()}`" for k in keywords[:12])
        more = f"  (+{len(keywords) - 12} more)" if len(keywords) > 12 else ""
        st.markdown(f"**Risk keywords matched:** {shown}{more}")


def render_report(markdown: str) -> None:
    """Render the report, collapsing only *large* code blocks into expanders.

    Fences are detected **line-based** (a delimiter is a whole line of ``` /
    ```lang), exactly like CommonMark — so triple-backticks that appear *inside*
    reviewed source (e.g. a regex literal) don't split a block and spill code
    out as raw Markdown. Prose and short snippets render as continuous Markdown;
    large code dumps and diffs are tucked under a 'Show code' expander.
    """
    lines = (markdown or "").split("\n")
    buffer: list[str] = []  # accumulates prose + short inline code

    def flush() -> None:
        text = "\n".join(buffer).strip("\n")
        if text.strip():
            st.markdown(text)
        buffer.clear()

    i, n = 0, len(lines)
    while i < n:
        m = _FENCE_OPEN.match(lines[i].strip())
        if not m:
            buffer.append(lines[i])
            i += 1
            continue

        lang = m.group(1) or None
        code_lines: list[str] = []
        j = i + 1
        while j < n and lines[j].strip() != "```":
            code_lines.append(lines[j])
            j += 1
        code = "\n".join(code_lines)
        count = len(code_lines)
        is_diff = (lang or "").lower() == "diff"

        if count >= _COLLAPSE_MIN_LINES or is_diff:
            flush()
            kind = "diff" if is_diff else "code"
            label = f"📄 Show {kind} ({lang}, {count} lines)" if lang else f"📄 Show {kind} ({count} lines)"
            with st.expander(label):
                st.code(code, language=lang)
        else:
            # Keep short snippets inline — re-emit the fenced block as Markdown.
            buffer.append(f"```{lang or ''}")
            buffer.extend(code_lines)
            buffer.append("```")
        i = j + 1  # skip past the closing fence

    flush()


# --- Sandbox housekeeping ---------------------------------------------------
def _prune_old_sandboxes() -> None:
    """Drop stale per-session clone sandboxes from CLONE_ROOT.

    Removes any ``.tmp_repos/<session_id>`` directory older than
    SANDBOX_MAX_AGE_HOURS (by mtime), skipping the current session's own dir.
    Best-effort: a sandbox still in use by a concurrent run, or any entry we
    can't stat/remove, is simply skipped — housekeeping must never break startup.
    """
    cutoff = time.time() - SANDBOX_MAX_AGE_HOURS * 3600
    current = st.session_state.get("session_id")
    try:
        entries = list(os.scandir(CLONE_ROOT))
    except FileNotFoundError:
        return
    for entry in entries:
        if not entry.is_dir() or entry.name == current:
            continue
        try:
            if entry.stat().st_mtime < cutoff:
                shutil.rmtree(entry.path, ignore_errors=True)
        except OSError:
            continue


# --- Session bootstrap ------------------------------------------------------
def _init_session() -> None:
    for key, value in _DEFAULTS.items():
        st.session_state.setdefault(key, value)
    if not st.session_state.session_id:
        st.session_state.session_id = _new_session_id()
    # Prune once per browser session, not on every Streamlit rerun.
    if not st.session_state.get("_sandboxes_pruned"):
        _prune_old_sandboxes()
        st.session_state["_sandboxes_pruned"] = True


def _reset_session() -> None:
    for key, value in _DEFAULTS.items():
        st.session_state[key] = value
    # Rotate to a fresh thread id so the next review starts from a clean
    # checkpoint instead of resuming this session's (possibly stale) state.
    st.session_state.session_id = _new_session_id()


# --- Actions ----------------------------------------------------------------
def run_analysis(repo_url: str) -> None:
    """Run the graph (which clones via MCP) up to the post-logging interrupt.

    Ingestion now lives inside the graph: triage clones the repo through the
    Git/FS MCP server into this session's sandbox and records the
    `file_manifest` + language on state. The full corpus is never passed in or
    checkpointed — downstream nodes read files lazily via MCP.
    """
    workspace_path = _clone_dir()
    # Start from a clean sandbox so the in-graph `git clone` succeeds.
    shutil.rmtree(workspace_path, ignore_errors=True)

    initial_state = {
        "repo_url": repo_url,
        "workspace_path": workspace_path,
        "target_language": None,        # inferred in-graph from the manifest
        "complexity_profile": None,
        "route": None,
        "raw_bug_claims": None,
        "debated_bug_findings": None,
        "security_findings": None,
        "test_coverage_findings": None,
        "files_to_correct": {},
        "correction_attempts": 0,
        "final_report": None,
        "approved_by_user": False,
    }

    with st.spinner("Cloning, triaging & reviewing repository…"):
        # thread_id + LangSmith metadata; triage score is filled in-graph. The
        # user-tuned heavy_cutoff is threaded into configurable for triage_node.
        run_config = build_run_config(
            st.session_state.session_id, repo_url,
            heavy_cutoff=int(st.session_state.heavy_cutoff),
        )
        # Returns when the graph interrupts after the chosen review path.
        graph.invoke(initial_state, run_config)

    snapshot = graph.get_state(_config())
    manifest = snapshot.values.get("file_manifest") or []
    if not manifest:
        st.error("No reviewable source files were found in that repository.")
        shutil.rmtree(workspace_path, ignore_errors=True)
        _reset_session()
        return

    st.session_state.complexity_profile = snapshot.values.get("complexity_profile")
    st.session_state.route = snapshot.values.get("route")
    st.session_state.target_language = snapshot.values.get("target_language")
    st.session_state.repo_path = workspace_path
    st.session_state.repo_url = repo_url

    # Heavy path: the graph pauses BEFORE the expensive adversarial matrix runs.
    # Surface the escalation metrics and wait for explicit human attestation; the
    # review work (and its token cost) only happens after `attest_heavy()` resumes.
    if set(snapshot.next or ()) & set(HEAVY_PATH_GATE):
        st.session_state.phase = "awaiting_attestation"
        return

    # Light path runs ungated, straight to the post-draft curation interrupt.
    st.session_state.final_report = snapshot.values.get("final_report")
    st.session_state.structured_findings = snapshot.values.get("structured_findings") or []
    st.session_state.phase = "awaiting_approval"


def _capture_draft(snapshot) -> None:
    """Pull the drafted report/findings off state and move to the curation gate."""
    st.session_state.final_report = snapshot.values.get("final_report")
    st.session_state.structured_findings = snapshot.values.get("structured_findings") or []
    st.session_state.route = snapshot.values.get("route")
    st.session_state.complexity_profile = snapshot.values.get("complexity_profile")
    st.session_state.phase = "awaiting_approval"


def attest_heavy() -> None:
    """Path A — attest: resume past the gate and run the Heavy matrix to a draft."""
    config = _config()
    with st.spinner("Attested — running the heavy adversarial review…"):
        handle_heavy_attestation(st.session_state.session_id)  # resume as-is
    _capture_draft(graph.get_state(config))


def override_to_light() -> None:
    """Path B — override: re-route to the Light path (skips the Heavy matrix), saving
    the ~70–80× cost, then run to a draft."""
    config = _config()
    with st.spinner("Overriding to the Light path…"):
        handle_override_to_light(st.session_state.session_id)  # reroute + resume
    _capture_draft(graph.get_state(config))


def _curated_findings() -> list[dict]:
    """Read the per-finding checkbox/note widgets back into finding objects."""
    updated = []
    for f in st.session_state.get("structured_findings") or []:
        nf = dict(f)
        nf["approved"] = bool(st.session_state.get(f"keep_{f['id']}", True))
        nf["approver_note"] = (st.session_state.get(f"note_{f['id']}", "") or "").strip()
        updated.append(nf)
    return updated


def approve_and_export() -> None:
    """Apply the human curation, resume the graph, persist report + patches."""
    config = _config()
    # Push the user's per-finding keep/reject toggles and notes into the
    # checkpointed state so finalize_node re-compiles from only accepted findings.
    graph.update_state(
        config,
        {"structured_findings": _curated_findings(), "approved_by_user": True},
    )
    with st.spinner("Finalizing approved report…"):
        final_state = graph.invoke(None, config)  # resume from the interrupt

    report = final_state.get("final_report") or st.session_state.final_report or ""
    with open(_report_path(), "w", encoding="utf-8") as fh:
        fh.write(report)

    # Export the self-correction loop's patches as applyable artifacts:
    #   1) the patched file contents, written under CODE_REVIEW_PATCHED_<id>/
    #   2) a unified diff (CODE_REVIEW_PATCHES_<id>.diff), appliable via git apply
    patched = final_state.get("files_to_correct") or {}
    # Originals for the diff: lazily load just the patched files from the sandbox
    # (or the in-state bridge on the legacy path) — the corpus isn't checkpointed.
    originals = load_review_files(final_state, paths=list(patched)) if patched else {}
    diff = build_patch_diff(originals, patched)
    if diff:
        for path, code in patched.items():
            dest = os.path.join(_patched_dir(), path)
            os.makedirs(os.path.dirname(dest) or _patched_dir(), exist_ok=True)
            with open(dest, "w", encoding="utf-8") as fh:
                fh.write(code)
        with open(_patches_diff_path(), "w", encoding="utf-8") as fh:
            fh.write(diff)
        st.session_state.patch_diff = diff
        st.session_state.patched_dir = _patched_dir()

    st.session_state.final_report = report
    st.session_state.phase = "done"


def reject_and_clear() -> None:
    """Wipe the cloned repo + any exported patch artifacts and reset the UI."""
    repo_path = st.session_state.get("repo_path")
    if repo_path and os.path.isdir(repo_path):
        shutil.rmtree(repo_path, ignore_errors=True)
    patched_dir = st.session_state.get("patched_dir")
    if patched_dir and os.path.isdir(patched_dir):
        shutil.rmtree(patched_dir, ignore_errors=True)
    _reset_session()


# --- Telemetry / LangSmith --------------------------------------------------
@st.cache_resource(show_spinner=False)
def _ensure_model_prices_registered() -> dict:
    """Register Nebius model pricing in the LangSmith price map, once per process.

    `st.cache_resource` makes this run a single time per server process (not on
    every Streamlit rerun). Idempotent and non-raising: it only POSTs missing
    entries, so a warm price map costs one GET. Without it, LangSmith shows token
    counts but no USD cost for our custom Nebius model ids.
    """
    from scripts.register_model_prices import register_model_prices

    return register_model_prices(verbose=True)


def verify_telemetry_environment() -> None:
    """Verify LangSmith tracing config and surface a non-blocking status badge.

    Never raises — missing env vars degrade to a sidebar warning (tracing
    requested but no key) or an 'off' caption. LangChain accepts either the
    legacy LANGCHAIN_* names or the newer LANGSMITH_* names; we check both.
    """
    try:
        tracing = (
            os.getenv("LANGCHAIN_TRACING_V2") or os.getenv("LANGSMITH_TRACING") or ""
        ).strip().lower() == "true"
        api_key = os.getenv("LANGCHAIN_API_KEY") or os.getenv("LANGSMITH_API_KEY")
        project = (
            os.getenv("LANGCHAIN_PROJECT") or os.getenv("LANGSMITH_PROJECT") or "default"
        )

        if not tracing:
            st.sidebar.caption("📊 LangSmith tracing: off")
            return

        if not api_key:
            message = (
                "LangSmith tracing is requested (LANGCHAIN_TRACING_V2=true) but no "
                "API key is set — traces will not be sent."
            )
            st.sidebar.warning(f"⚠️ {message}")
            print(f"[telemetry] {message}")
            return

        st.sidebar.success("📊 LangSmith Tracing Active")
        st.sidebar.caption(f"Project: {project}")

        # One-time: make sure our custom Nebius model prices are in the LangSmith
        # price map so the cost column populates. Never blocks/breaks the badge.
        pricing = _ensure_model_prices_registered()
        if pricing.get("error"):
            st.sidebar.caption("💲 Model pricing: not registered (see logs)")
        else:
            n_created = len(pricing.get("created", []))
            st.sidebar.caption(
                f"💲 Model pricing: registered ({n_created} new)" if n_created
                else "💲 Model pricing: up to date"
            )
    except Exception as exc:  # never let telemetry checks break startup
        print(f"[telemetry] verification skipped: {exc}")


# --- Cross-run analytics dashboard ------------------------------------------
def render_analytics_dashboard() -> None:
    """Read the `review_history` ledger back and render cross-run trend charts.

    This is the read-side counterpart to `db_logger_node`'s writes — the same
    SQLite analytics DB, surfaced as longitudinal trends. Empty/missing DB
    degrades to a friendly caption (the loader never raises).
    """
    df = load_review_history()
    with st.expander("📈 Cross-Run Analytics & Trends", expanded=False):
        metrics = summary_metrics(df)
        if metrics["total_runs"] == 0:
            st.caption(
                "No reviews logged yet — run an analysis to start building history."
            )
            return

        c1, c2, c3, c4 = st.columns(4)
        c1.metric("Total runs", metrics["total_runs"])
        c2.metric("Critical findings", metrics["total_critical"])
        c3.metric("Warnings", metrics["total_warning"])
        c4.metric("Repos reviewed", metrics["repos_reviewed"])

        st.markdown("**Findings over time** (per run)")
        st.line_chart(findings_over_time(df), color=["#c0392b", "#b45309"])

        left, right = st.columns(2)
        with left:
            st.markdown("**Runs by language**")
            st.bar_chart(runs_by_language(df))
        with right:
            st.markdown("**Heavy vs. light route**")
            st.bar_chart(runs_by_route(df))


# --- UI ---------------------------------------------------------------------
st.set_page_config(
    page_title="Adaptive Multi-Agent Code Review System", page_icon="🧑‍⚖️", layout="wide"
)
_init_session()
verify_telemetry_environment()
render_memory_dashboard(st.session_state.get("repo_url") or "")

st.title("🤖 Adaptive Multi-Agent Code Review System")
st.caption(
    "Bug, security, and test reviewers run in parallel; a compiler node "
    "synthesizes a severity-ranked report — with a human-in-the-loop gate."
)

# 1) Input + run
with st.container(border=True):
    busy = st.session_state.phase in ("awaiting_attestation", "awaiting_approval")
    # Widget-managed key (kept OUT of _DEFAULTS so _reset_session never hard-writes
    # it after the widget exists, which Streamlit forbids).
    st.session_state.setdefault("heavy_cutoff", HEAVY_SCORE)
    repo_url = st.text_input(
        "Public Git repository URL",
        placeholder="https://github.com/owner/repo",
        disabled=busy,
    )
    st.number_input(
        "Heavy-route score cutoff",
        min_value=1, max_value=50, step=1, key="heavy_cutoff", disabled=busy,
        help="Composite-score threshold to escalate to the Heavy path. Lower = more "
             "eager to escalate (recall); the attestation gate then controls cost.",
    )
    if st.button("🚀 Run Multi-Agent Analysis", type="primary", disabled=busy):
        if not repo_url.strip():
            st.error("Please enter a repository URL.")
        else:
            try:
                run_analysis(repo_url.strip())
                st.rerun()
            except RuntimeError as exc:
                st.error(str(exc))

# 1b) Cross-run analytics & trends (read-back of the SQLite history ledger)
render_analytics_dashboard()

# 2) Draft / final report
if st.session_state.final_report and st.session_state.phase in ("awaiting_approval", "done"):
    heading = "📋 Draft Report" if st.session_state.phase == "awaiting_approval" else "📋 Final Report"
    st.markdown(f"## {heading}")
    if st.session_state.target_language:
        st.caption(f"Target language: **{st.session_state.target_language}**")

    # Show the complexity-router decision + the exact metrics behind it.
    profile = st.session_state.complexity_profile
    route = st.session_state.route
    if route:
        label = (
            "🔴 Heavy path — adversarial matrix (accuser/defender + specialists)"
            if route == "heavy"
            else "🟢 Light path — single fast mini-model call"
        )
        st.caption(f"Triage route: **{label}**")
        with st.expander("🧮 Why this route? — zero-LLM triage metrics", expanded=False):
            render_triage_metrics(profile, route)

    render_report(st.session_state.final_report)

# 2b) Heavy-path attestation gate (active during the pre-matrix interrupt)
if st.session_state.phase == "awaiting_attestation":
    st.divider()
    with st.container(border=True):
        st.subheader("⚠️ Heavy review requires attestation")
        if st.session_state.target_language:
            st.caption(f"Target language: **{st.session_state.target_language}**")
        st.write(
            "The zero-LLM triage router escalated this codebase to the **Heavy path** — "
            "the full adversarial matrix (accuser/defender + security + test specialists), "
            "which is **~70–80× the cost** of the Light path. It has **not run yet**. "
            "Review the exact metrics that triggered the escalation, then attest to proceed."
        )
        render_triage_metrics(st.session_state.complexity_profile, st.session_state.route)

        attest_col, light_col, reject_col = st.columns(3)
        with attest_col:
            if st.button(
                "✅ Attest & Run Heavy Review", type="primary", use_container_width=True
            ):
                attest_heavy()  # Path A: resume as-is -> run matrix -> draft
                st.rerun()
        with light_col:
            if st.button("⚡ Override → Run as Light", use_container_width=True):
                override_to_light()  # Path B: re-route to light, skip the matrix
                st.rerun()
        with reject_col:
            if st.button("❌ Reject Run", use_container_width=True, key="reject_attest"):
                reject_and_clear()
                st.rerun()

# 3) Human-in-the-loop curation panel (active during the post-logging interrupt)
if st.session_state.phase == "awaiting_approval":
    st.divider()
    findings = st.session_state.get("structured_findings") or []
    with st.container(border=True):
        st.subheader("🧑‍⚖️ Curate Findings")
        if findings:
            st.write(
                f"**{len(findings)} finding(s)** parsed. Keep or reject each claim and "
                "add optional notes — only kept findings go into the final report."
            )
            for f in findings:
                with st.container(border=True):
                    loc = f" · `{f['file_path']}`" if f.get("file_path") else ""
                    st.markdown(f"**{f.get('severity', '')} — {f.get('title', 'Finding')}**{loc}")
                    if f.get("description"):
                        st.write(f["description"])
                    if f.get("remediation"):
                        st.caption(f"🔧 Remediation: {f['remediation']}")

                    # Seed each widget's initial value into session_state ONCE,
                    # then bind the widget by key only. Passing both `value=` and
                    # `key=` is a Streamlit footgun (value/key conflict warning, and
                    # the user's edits can fail to persist across reruns) — the
                    # setdefault + key-only pattern is the robust, recommended form.
                    keep_key, note_key = f"keep_{f['id']}", f"note_{f['id']}"
                    st.session_state.setdefault(keep_key, bool(f.get("approved", True)))
                    st.session_state.setdefault(note_key, f.get("approver_note", ""))

                    keep_col, note_col = st.columns([1, 2])
                    with keep_col:
                        st.checkbox("Keep Finding", key=keep_key)
                    with note_col:
                        st.text_area(
                            "Approver Note",
                            key=note_key,
                            height=68,
                            placeholder="Optional context, override, or rationale…",
                        )
        else:
            st.info(
                "No structured findings were parsed from the report — approving will "
                "finalize it as-is."
            )

        confirm_col, reject_col = st.columns(2)
        with confirm_col:
            if st.button(
                "✅ Confirm, Append Notes & Finalize",
                type="primary",
                use_container_width=True,
            ):
                approve_and_export()  # collects toggles/notes -> update_state -> resume
                st.rerun()
        with reject_col:
            if st.button("❌ Reject Entire Run", use_container_width=True):
                reject_and_clear()  # clears session + destroys temp folders
                st.rerun()

# 4) Done state
if st.session_state.phase == "done":
    st.success(f"Report approved and saved to `{_report_path()}`.")
    st.download_button(
        "⬇️ Download CODE_REVIEW_FINDINGS.md",
        data=st.session_state.final_report or "",
        file_name="CODE_REVIEW_FINDINGS.md",
        mime="text/markdown",
    )

    # Auto-patch artifacts (only when the self-correction loop changed files).
    if st.session_state.patch_diff:
        st.markdown("### 🔧 Auto-patched files")
        st.caption(
            f"Patched files written to `{st.session_state.patched_dir}/` · "
            "apply the diff with `git apply`."
        )
        st.download_button(
            "⬇️ Download patches (.diff)",
            data=st.session_state.patch_diff,
            file_name="CODE_REVIEW_PATCHES.diff",
            mime="text/x-diff",
        )
        with st.expander("View diff"):
            st.code(st.session_state.patch_diff, language="diff")

    if st.button("🔄 Start a new review"):
        reject_and_clear()
        st.rerun()
