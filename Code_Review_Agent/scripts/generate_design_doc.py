"""Generate the design document as a .docx file.

Run: uv run python scripts/generate_design_doc.py
Output: DESIGN_DOCUMENT.docx (repo root)

Kept in sync with ARCHITECTURE.md and the new advanced-cycles solution. Embeds
the rendered architecture diagram (assets/architecture_diagram.png) and a Word
table of contents.
"""

from __future__ import annotations

import datetime as _dt
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor

OUTPUT = Path(__file__).resolve().parents[1] / "DESIGN_DOCUMENT.docx"
DIAGRAM = Path(__file__).resolve().parents[1] / "assets" / "architecture_diagram.png"


# --- formatting helpers -----------------------------------------------------


def _mono(doc: Document, text: str) -> None:
    p = doc.add_paragraph()
    run = p.add_run(text)
    run.font.name = "Courier New"
    run.font.size = Pt(8.5)
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(8)


def _table(doc: Document, headers: list[str], rows: list[list[str]]) -> None:
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Light Grid Accent 1"
    for i, h in enumerate(headers):
        cell = table.rows[0].cells[i]
        cell.text = ""
        run = cell.paragraphs[0].add_run(h)
        run.bold = True
    for row in rows:
        cells = table.add_row().cells
        for i, val in enumerate(row):
            cells[i].text = val
    doc.add_paragraph()


def _bullets(doc: Document, items: list[str]) -> None:
    for item in items:
        doc.add_paragraph(item, style="List Bullet")


def _numbers(doc: Document, items: list[str]) -> None:
    for item in items:
        doc.add_paragraph(item, style="List Number")


def _add_toc(doc: Document) -> None:
    heading = doc.add_paragraph("Table of Contents")
    heading.runs[0].bold = True
    heading.runs[0].font.size = Pt(14)
    p = doc.add_paragraph()
    run = p.add_run()
    begin = OxmlElement("w:fldChar")
    begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = 'TOC \\o "1-3" \\h \\z \\u'
    sep = OxmlElement("w:fldChar")
    sep.set(qn("w:fldCharType"), "separate")
    placeholder = OxmlElement("w:t")
    placeholder.text = "Right-click → Update Field (or press F9) to build the table of contents."
    end = OxmlElement("w:fldChar")
    end.set(qn("w:fldCharType"), "end")
    for el in (begin, instr, sep, placeholder, end):
        run._r.append(el)


def _set_update_fields_on_open(doc: Document) -> None:
    settings = doc.settings.element
    update = OxmlElement("w:updateFields")
    update.set(qn("w:val"), "true")
    settings.append(update)


# --- document body ----------------------------------------------------------


def build() -> None:
    doc = Document()

    # Title page
    title = doc.add_heading("Multi-Agent Code Review System", level=0)
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub = doc.add_paragraph("Design Document — Advanced Agentic Cycles")
    sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub.runs[0].bold = True
    sub.runs[0].font.size = Pt(14)
    sub.runs[0].font.color.rgb = RGBColor(0x40, 0x40, 0x40)
    meta = doc.add_paragraph(f"Version 2.0  ·  {_dt.date.today():%B %d, %Y}")
    meta.alignment = WD_ALIGN_PARAGRAPH.CENTER
    doc.add_page_break()

    _add_toc(doc)
    doc.add_page_break()

    # 1. Overview
    doc.add_heading("1. Overview", level=1)
    doc.add_paragraph(
        "A language-agnostic, multi-agent system that reviews a public Git "
        "repository (or a single subfolder of a monorepo) and produces a "
        "severity-ranked Markdown report, gated by a human-in-the-loop (HITL) "
        "approval step. A zero-LLM triage node profiles each repo and routes it "
        "to either a heavy adversarial matrix (an accuser/defender debate plus "
        "parallel specialists, consolidated by a heavier reasoning model) or a "
        "light single-pass review on a fast mini model. A self-correction loop "
        "then auto-patches critical bugs and validates the result syntactically, "
        "and a SQLite analytics logger records every run for cross-run trends. A "
        "Streamlit UI drives the stateful LangGraph execution."
    )

    # 2. Design Goals
    doc.add_heading("2. Design Goals", level=1)
    _table(
        doc,
        ["Goal", "How it's met"],
        [
            ["Separation of concerns", "Specialist agents (accuser, defender, security, tests) + a consolidating compiler."],
            ["Cost / latency optimization", "Zero-LLM triage routes simple repos to a single mini-model call."],
            ["Adversarial precision", "The accuser over-reports; the defender cross-examines and drops false positives."],
            ["Self-correction", "An auto-patch + syntax-validated retry loop (max 3) fixes critical bugs automatically."],
            ["Cross-run analytics", "A SQLite logger records repo/language/severity counts per run for historical trends."],
            ["Human oversight", "A static interrupt after logging; the report is finalized only on approval."],
            ["Statefulness", "Config-swappable checkpointer (MemorySaver <-> SqliteSaver) + a per-session thread_id (UI)."],
            ["Provider flexibility", "LangChain BaseChatModel clients, tiered (sub / compiler / mini)."],
            ["Bounded cost / context", "Repo parsing caps file count, per-file size, and total bytes."],
            ["Input safety", "The reviewed repo is untrusted: source is delimited and every agent prompt carries a prompt-injection guard, so crafted code cannot hijack the reviewer."],
        ],
    )

    # 3. Architecture
    doc.add_heading("3. Architecture", level=1)
    if DIAGRAM.exists():
        pic = doc.add_paragraph()
        pic.alignment = WD_ALIGN_PARAGRAPH.CENTER
        pic.add_run().add_picture(str(DIAGRAM), width=Inches(6.6))
        cap = doc.add_paragraph(
            "Figure 1 — Complexity-routed agentic pipeline: triage, adversarial "
            "debate (heavy), fast single pass (light), self-correction loop, "
            "analytics, and the HITL gate."
        )
        cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cap.runs[0].italic = True
        cap.runs[0].font.size = Pt(8)
        cap.runs[0].font.color.rgb = RGBColor(0x60, 0x60, 0x60)

    doc.add_paragraph(
        "Shared state: every block in Figure 1 passes data through a single, "
        "unified CodeReviewState dictionary — there are no side channels. That "
        "state is tracked across the whole run by a LangGraph checkpointer backend "
        "(MemorySaver by default, or SqliteSaver via config), which is also what "
        "enables the interrupt/resume of the human-in-the-loop gate. The dashed "
        "envelope in Figure 1 marks this checkpointed shared state."
    )

    doc.add_heading("3.1 Graph Topology", level=2)
    _mono(
        doc,
        "  START\n"
        "    └─> triage_node            (zero-LLM complexity profile -> heavy | light)\n"
        "          | route_by_complexity\n"
        "          | heavy: accuser_node -> defender_node ─┐\n"
        "          |        security_reviewer_node ────────┼─> compiler_node (defer=barrier)\n"
        "          |        test_reviewer_node ────────────┘          |\n"
        "          | light: quick_review_node ─────────────────────────┤\n"
        "          |                                                    v  route_to_patch\n"
        "          |                            files_to_correct? ──────┤\n"
        "          |               patch -> auto_patch_node -> test_runner_node\n"
        "          |                            ^ retry (syntax bad, <3) |\n"
        "          |                            └───────────────────────-┘\n"
        "          |        skip / done -> db_logger_node --(INTERRUPT)--> route_after_approval\n"
        "          |                                          approved -> finalize_node -> END\n"
        "          |                                          rejected -> END (halt)",
    )
    _bullets(
        doc,
        [
            "Triage / complexity router — triage_node computes a deterministic profile "
            "(no LLM); route_by_complexity routes heavy (score >= 8 or a risk keyword) or light.",
            "Adversarial debate (heavy) — accuser_node over-reports raw bug claims; "
            "defender_node cross-examines them against the source and emits filtered "
            "debated_bug_findings, alongside security and test specialists.",
            "Barrier fan-in — compiler_node is declared defer=True so it waits for the "
            "longer accuser->defender chain AND the parallel specialists before consolidating, "
            "rather than firing early on the shorter paths.",
            "Light path — quick_review_node makes one fast mini-model call producing the report "
            "directly; it stays a single call for clean code but still enters the self-correction "
            "loop if that review surfaces Critical, file-specific bugs.",
            "Self-correction loop — on either path, if the report has Critical findings tied to "
            "files, auto_patch_node rewrites them and test_runner_node validates syntax; on failure "
            "it increments correction_attempts and cycles back (max 3). The patched code is "
            "appended to the report so the fix is visible.",
            "Analytics + HITL — db_logger_node writes a SQLite row, then the graph interrupts; "
            "on resume route_after_approval -> finalize_node (approve) or END (reject).",
        ],
    )

    doc.add_heading("3.2 Module Layout", level=2)
    _table(
        doc,
        ["Module", "Responsibility"],
        [
            ["app.py", "Streamlit UI: clone -> invoke -> display -> approve/reject"],
            ["graph.py", "Nodes, prompts, cycles, StateGraph wiring, MemorySaver"],
            ["schema/state.py", "CodeReviewState (TypedDict)"],
            ["config/settings.py", "nebius_sub_client, compiler_client, nebius_mini_client"],
            ["utils/repo.py", "clone_and_parse_repo + URL parsing + language detection"],
            ["utils/complexity.py", "compute_complexity_profile (triage heuristic)"],
            ["scripts/", "design-doc + architecture-diagram generators"],
            ["tests/", "pytest suite (52 tests)"],
        ],
    )

    doc.add_heading("3.3 Compute Configuration (model tiers)", level=2)
    _table(
        doc,
        ["Client", "Model", "Used by"],
        [
            ["nebius_sub_client", "meta-llama/Llama-3.3-70B-Instruct", "accuser, security, tests"],
            ["compiler_client", "deepseek-ai/DeepSeek-V3.2 (reasoning tier)", "defender, compiler, auto_patch"],
            ["nebius_mini_client", "Qwen/Qwen3-30B-A3B-Instruct-2507 (fast MoE)", "quick_review (light path)"],
        ],
    )

    doc.add_heading("3.4 State Schema (CodeReviewState)", level=2)
    _table(
        doc,
        ["Field", "Type", "Written by"],
        [
            ["source_files", "Dict[str, str]", "caller (UI)"],
            ["target_language", "str", "caller (UI)"],
            ["repo_url", "Optional[str]", "caller (UI) — analytics"],
            ["complexity_profile", "Optional[Dict]", "triage_node"],
            ["route", "Optional[str] (heavy/light)", "triage_node"],
            ["raw_bug_claims", "Optional[str]", "accuser_node"],
            ["debated_bug_findings", "Optional[str]", "defender_node"],
            ["security_findings", "Optional[str]", "security_reviewer_node"],
            ["test_coverage_findings", "Optional[str]", "test_reviewer_node"],
            ["files_to_correct", "Dict[str, str]", "compiler / quick_review / auto_patch"],
            ["correction_attempts", "int", "test_runner_node"],
            ["structured_findings", "List[StructuredFinding]", "compiler / quick_review (parsed); UI-curated"],
            ["final_report", "Optional[str]", "compiler / quick_review / test_runner / finalize"],
            ["approved_by_user", "bool", "caller (UI, via update_state)"],
        ],
    )

    doc.add_heading("3.5 Multi-Agent Definitions & Design Patterns", level=2)
    doc.add_paragraph(
        "An agent here is an LLM-backed node with a fixed role/persona, its own "
        "system prompt, and a bounded task; it reasons over the shared state and "
        "returns a result. Deterministic (no-LLM) nodes orchestrate, verify, and "
        "persist. The agent roster (the purple nodes in Figure 1):"
    )
    _table(
        doc,
        ["Agent", "Role / persona", "Model tier"],
        [
            ["accuser", "hyper-critical auditor — maximize recall", "nebius_sub"],
            ["defender", "original developer — cross-examine, drop false positives", "compiler (reasoning)"],
            ["security_reviewer", "application-security specialist", "nebius_sub"],
            ["test_reviewer", "test-coverage / testability specialist", "nebius_sub"],
            ["compiler", "lead reviewer — consolidate into one report", "compiler (reasoning)"],
            ["quick_review", "fast generalist (light path, single pass)", "nebius_mini"],
            ["auto_patch", "coding agent — rewrite flagged files", "compiler (reasoning)"],
        ],
    )
    doc.add_paragraph("Design patterns used:")
    _table(
        doc,
        ["Pattern", "Where / how it's applied"],
        [
            ["Router / dynamic dispatch", "triage_node + route_by_complexity route heavy vs light by a deterministic score — a zero-LLM router."],
            ["Orchestrator-Workers (fan-out / fan-in, map->reduce)", "the heavy path fans out to parallel specialist workers; compiler_node is the aggregator that reduces their outputs into one report."],
            ["Multi-agent debate (generator-critic)", "accuser (generator, high recall) vs defender (critic, high precision) — an adversarial recall->precision pass."],
            ["Reflection + tool-verified self-correction (generator-evaluator loop)", "auto_patch (generator) <-> test_runner (deterministic evaluator/verifier via ast), cycling until valid or MAX_CORRECTION_ATTEMPTS."],
            ["Tool use / deterministic verification", "syntax checking, complexity scoring, diffing, analytics are deterministic tools — agents propose, tools verify."],
            ["Model cascade / tiered routing", "three model tiers (nebius_sub / compiler reasoning / nebius_mini) matched to task difficulty."],
            ["Blackboard / shared state", "every node reads and writes one CodeReviewState (LangGraph channels), with disjoint keys to avoid write conflicts."],
            ["Barrier synchronization", "compiler_node is declared defer=True so it waits for all heavy branches before reducing."],
            ["Human-in-the-loop (HITL) gate", "a static interrupt + per-finding curation step before finalization."],
        ],
    )

    # 4. Data Flow
    doc.add_heading("4. Data Flow", level=1)
    _numbers(
        doc,
        [
            "Input — clone_and_parse_repo shallow-clones the repo (subfolder /tree/ URLs "
            "supported), skips vendored/build dirs and binaries, and returns {path: content} "
            "+ the dominant target_language.",
            "Invoke — UI seeds CodeReviewState (incl. repo_url) and calls graph.invoke with a "
            "per-session thread_id.",
            "Triage — triage_node sets route.",
            "Review — heavy: accuser -> defender debate + security/tests, consolidated by "
            "compiler_node. light: one quick_review_node call.",
            "Self-correction — if files are designated, auto_patch_node <-> test_runner_node "
            "loop until syntax passes or 3 attempts are spent.",
            "Analytics — db_logger_node appends a row to the SQLite history DB; the graph "
            "interrupts.",
            "HITL — UI shows the draft; approve -> resume -> finalize -> export; reject -> halt "
            "+ cleanup.",
        ],
    )

    # 5. Complexity router
    doc.add_heading("5. Complexity-Based Router (Triage)", level=1)
    doc.add_paragraph(
        "compute_complexity_profile turns the parsed files into deterministic "
        "metrics (no LLM). A single risk-keyword hit, or large / import-heavy "
        "code, forces the heavy path."
    )
    _table(
        doc,
        ["Metric", "Description"],
        [
            ["total_loc", "Non-blank lines of code across all files."],
            ["risk_hits", "Security keywords (password, eval, exec, subprocess, pickle, inline SQL, ...)."],
            ["api_imports", "External/network/DB imports (requests, boto3, sqlalchemy, sockets, ...)."],
            ["file_count", "Number of reviewed files."],
            ["score", "Composite: risk_hits*3 + api_imports*2 + loc/200 + files/5."],
            ["route", "heavy if any risk hit OR loc>800 OR files>15 OR api_imports>=3 OR score>=8; else light."],
        ],
    )
    doc.add_paragraph(
        "The profile is fully explainable: it also returns score_breakdown "
        "(per-category points), triggers (the reasons heavy was chosen), and "
        "matched_risk_keywords. API-import and risk-keyword detection are "
        "language-agnostic (Python, JS/TS, Go, Java, shell); the UI surfaces the "
        "triggers in the route caption."
    )

    # 6. Adversarial debate
    doc.add_heading("6. Adversarial Debate Cycle (heavy path)", level=1)
    doc.add_paragraph(
        "This is a sequential debate (reflection), not a parallel review: the "
        "accuser runs first and the defender runs on its output, then the result "
        "fans into the compiler alongside the security/test specialists. In "
        "Figure 1 the accuser->defender pair sits inside the heavy-path block for "
        "that reason."
    )
    _bullets(
        doc,
        [
            "accuser_node (nebius_sub_client) — a hyper-critical auditor that over-reports every "
            "plausible logical error and structural anti-pattern into raw_bug_claims. Recall is "
            "favored over precision.",
            "defender_node (compiler_client) — is handed the accuser's raw_bug_claims AND the "
            "source, and evaluates each specific claim: playing the original developer, it "
            "cross-examines that flag against the actual code, dismisses the false positives, and "
            "keeps/sharpens the genuine ones into debated_bug_findings. It only judges the "
            "accuser's claims — it does not re-scan for new issues.",
            "This recall-then-precision split surfaces more real bugs while filtering noise "
            "before consolidation.",
        ],
    )

    # 7. Self-correction loop
    doc.add_heading("7. Self-Correction Loop", level=1)
    _bullets(
        doc,
        [
            "route_to_patch — enters the loop only if the report producer (compiler_node on the "
            "heavy path, or quick_review_node on the light path) designated files_to_correct "
            "(Critical findings referencing specific files).",
            "auto_patch_node (compiler_client) — rewrites each designated file with fixes "
            "applied; strips Markdown code fences from the model output.",
            "test_runner_node — validates each patched file: Python via ast.parse, other "
            "languages via a balanced-delimiter heuristic. On failure it increments "
            "correction_attempts and route_after_test cycles back; it stops at success or "
            "MAX_CORRECTION_ATTEMPTS = 3, appending an Auto-Patch Results section to the report.",
        ],
    )

    # 8. Analytics DB
    doc.add_heading("8. Historical Analytics DB", level=1)
    doc.add_paragraph(
        "db_logger_node connects via SQLAlchemy to a local SQLite DB "
        "(ANALYTICS_DB_URL, default sqlite:///code_review_history.db) using "
        "connect_args={\"check_same_thread\": False}, creates the table if absent, "
        "and inserts one row per run. Writes are best-effort (try/except) so "
        "analytics never break a review."
    )
    _mono(
        doc,
        "review_history(id, repo_url, target_language, route, created_at,\n"
        "               critical_count, warning_count)",
    )
    doc.add_paragraph(
        "Severity counts are parsed from the final report so the UI can show "
        "historical trends later."
    )

    # 9. HITL
    doc.add_heading("9. Human-in-the-Loop Mechanism", level=1)
    doc.add_paragraph(
        "Static interrupt (interrupt_after=[\"db_logger_node\"]) with per-finding "
        "curation rather than a single yes/no:"
    )
    _numbers(
        doc,
        [
            "compiler_node / quick_review_node parse the model report into structured_findings "
            "(StructuredFinding: id, severity, title, file_path, description, remediation, "
            "approved=True, approver_note=\"\").",
            "graph.invoke(initial, config) returns at the interrupt; the draft report and the "
            "structured findings are on the checkpointed state.",
            "The UI renders a curation panel — each finding in a bordered container with a "
            "Keep Finding checkbox and an Approver Note text box.",
            "Confirm: the UI writes the curated list back via update_state({structured_findings: "
            "curated, approved_by_user: True}), then invoke(None, config) resumes. finalize_node "
            "drops rejected findings, re-compiles final_report from only the accepted ones, "
            "appends each approver_note as a blockquote, and preserves the Self-Correction block. "
            "The UI then exports the report plus the patches.",
            "Reject: the UI resets session_state and wipes the cloned repo + patch artifacts.",
        ],
    )
    doc.add_paragraph(
        "StructuredFinding and the new_finding() factory (which applies the "
        "approved=True / approver_note=\"\" defaults) live in schema/state.py. The "
        "markdown->findings parser (_extract_findings) is heuristic; if nothing parses, "
        "finalize_node falls back to the prior report."
    )

    # 10. Tech stack
    doc.add_heading("10. Technology Stack", level=1)
    _table(
        doc,
        ["Layer", "Choice"],
        [
            ["Orchestration", "LangGraph (StateGraph, conditional + cyclic edges, defer barrier, interrupt_after; MemorySaver / SqliteSaver via config)"],
            ["LLM abstraction", "LangChain (BaseChatModel)"],
            ["Sub-agent model", "Nebius meta-llama/Llama-3.3-70B-Instruct"],
            ["Reasoning tier", "Nebius deepseek-ai/DeepSeek-V3.2 (defense / compile / patch)"],
            ["Mini model", "Nebius Qwen/Qwen3-30B-A3B-Instruct-2507 (light path)"],
            ["Analytics", "SQLAlchemy + SQLite"],
            ["UI", "Streamlit"],
            ["Repo ingestion", "git shallow clone + stdlib os.walk"],
            ["Config", "python-dotenv"],
            ["Packaging / env", "uv + pyproject.toml"],
            ["Tests / tooling", "pytest, matplotlib (diagram), python-docx (design doc)"],
        ],
    )

    # 11. Performance
    doc.add_heading("11. Performance Characteristics", level=1)
    _bullets(
        doc,
        [
            "Zero-LLM stages — triage_node and db_logger_node make no model calls.",
            "LLM calls per analysis — light: 1 (quick_review) for clean code, plus the "
            "self-correction loop only when Critical bugs are found. heavy: 5 (accuser + defender "
            "+ security + tests + compiler). On either path the loop adds up to 3 x (designated "
            "files) patch calls.",
            "Correct fan-in — compiler_node's defer=True barrier prevents premature consolidation "
            "when the accuser->defender path is longer than the specialists.",
            "Adversarial trade-off — the debate adds one call (defender) to raise bug precision; "
            "the loop adds calls only when Critical, file-specific bugs exist.",
            "Token + byte bounds — utils/repo.py enforces MAX_FILES=80, MAX_FILE_BYTES=80,000, "
            "MAX_TOTAL_BYTES=400,000, and MAX_TOTAL_TOKENS=120,000 (~4 chars/token estimate). A "
            "file is included only if it fits within every remaining budget; overflow skips the "
            "file and keeps scanning, so the payload never exceeds any cap.",
            "Checkpointing — config-swappable via CHECKPOINTER_BACKEND: MemorySaver (default, "
            "in-process RAM) or SqliteSaver (durable, file-local at CHECKPOINT_DB_PATH).",
        ],
    )

    # 12. Memory Considerations
    doc.add_heading("12. Memory Considerations", level=1)
    doc.add_paragraph(
        "This is a short-lived, single-review workload — there is no long-term or "
        "conversational agent memory. Memory is managed at several levels:"
    )
    _table(
        doc,
        ["Concern", "Approach"],
        [
            ["Working memory (one run)", "A single shared CodeReviewState dict (the blackboard) holds everything passed between nodes. Nodes write disjoint keys, so the parallel fan-out merges without copies or write conflicts — only the slices actually needed are kept."],
            ["Checkpointer memory", "MemorySaver keeps each thread's state in process RAM (fast, ephemeral; lost on restart, and all live sessions share one process heap). SqliteSaver moves it to disk (durable, lower RAM, survives restarts) — a memory-vs-durability switch via CHECKPOINTER_BACKEND."],
            ["Model context memory (token budget)", "The reviewed repo is the dominant memory cost. utils/repo.py caps it hard (MAX_FILES=80, MAX_FILE_BYTES=80K, MAX_TOTAL_BYTES=400K, MAX_TOTAL_TOKENS=120K) so the payload and the model's context-window usage can never blow up. The compiler then consolidates findings strings, not raw files."],
            ["Bounded loops", "The self-correction loop is capped at MAX_CORRECTION_ATTEMPTS = 3 (tracked by correction_attempts), so state can't grow unbounded through retries."],
            ["No conversational memory", "Each review is independent — no chat history or context accumulated across runs. The only persistent memory is the compact SQLite analytics DB (one small row per run), used for trends, not agent context."],
            ["Per-session isolation", "Each browser session gets its own thread_id and state; Streamlit session_state holds only the current report/findings and resets on a new review, so UI memory stays bounded."],
        ],
    )
    doc.add_paragraph(
        "Scaling note: because MemorySaver keeps every live session's state in one "
        "process's RAM, high-concurrency or long-running deployments should prefer "
        "SqliteSaver (or a shared external store) to bound heap growth."
    )

    # 13. Configuration
    doc.add_heading("13. Configuration", level=1)
    doc.add_paragraph("Environment (via .env, see .env.example):")
    _table(
        doc,
        ["Variable", "Required", "Default / Effect"],
        [
            ["NEBIUS_API_KEY", "Yes", "—"],
            ["NEBIUS_BASE_URL", "No", "https://api.studio.nebius.com/v1/"],
            ["NEBIUS_MODEL", "No", "meta-llama/Llama-3.3-70B-Instruct (sub-agents)"],
            ["COMPILER_MODEL", "No", "deepseek-ai/DeepSeek-V3.2 (reasoning tier)"],
            ["NEBIUS_MINI_MODEL", "No", "Qwen/Qwen3-30B-A3B-Instruct-2507 (light path)"],
            ["ANALYTICS_DB_URL", "No", "sqlite:///code_review_history.db"],
            ["CHECKPOINTER_BACKEND", "No", "memory (default) or sqlite"],
            ["CHECKPOINT_DB_PATH", "No", "checkpoints.sqlite (used when backend is sqlite)"],
            ["ANTHROPIC_API_KEY", "No", "unset -> claude_client = None"],
            ["CLAUDE_MODEL", "No", "claude-opus-4-8"],
        ],
    )

    # 13. Testing
    doc.add_heading("14. Testing", level=1)
    doc.add_paragraph("pytest suite under tests/ (52 tests):")
    _bullets(
        doc,
        [
            "test_repo.py — URL parsing, language detection, and clone_and_parse_repo with a "
            "mocked git clone (skip dirs, size caps, binary skip, subfolder scoping, error paths).",
            "test_complexity.py — the triage heuristic (risk keywords, inline SQL, large LOC, "
            "many imports, blank-line handling, empty input).",
            "test_graph.py — helpers (severity counts, file designation, syntax check, code-fence "
            "extraction), triage/router, the adversarial debate nodes, the light path, the "
            "compiler, the self-correction loop (patch / validate / retry / exhaust), the SQLite "
            "logger, HITL routing, and full heavy- and light-path integration over a real "
            "compiled graph with mocked clients.",
            "Run: uv run pytest.",
        ],
    )

    # 14. Limitations
    doc.add_heading("15. Limitations & Future Work", level=1)
    _bullets(
        doc,
        [
            "Syntax validation is precise only for Python (ast); other languages use a "
            "balanced-delimiter heuristic (no full parse).",
            "Checkpointer durability — defaults to in-memory (per-process); switch to SqliteSaver "
            "(CHECKPOINTER_BACKEND=sqlite) for file-local durability. Neither is a shared "
            "multi-replica backend.",
            "Analytics writes are best-effort — a DB failure is logged, not raised.",
            "Triage heuristic is keyword/size-based (risk_hits*3 + api_imports*2 + loc/200 + "
            "files/5) and may over-route to heavy on false positives (safe but costlier). "
            "Priority 1 future work: upgrade the zero-LLM keyword/score formula to an "
            "ultra-lightweight semantic / embedding classifier to eliminate over-routing expense "
            "while keeping triage near-zero-latency and LLM-free in the hot path.",
            "No retrieval (RAG) — the whole (capped) file set is sent each call.",
            "Findings parser is heuristic — _extract_findings parses the model's markdown into "
            "StructuredFinding objects, so odd formatting can split title/description/remediation "
            "imperfectly. The robust upgrade is to have the compiler emit findings as JSON "
            "(structured output) and render from that — no change to the curation panel or "
            "finalize_node.",
        ],
    )

    _set_update_fields_on_open(doc)
    doc.save(OUTPUT)
    print(f"Wrote {OUTPUT}")


if __name__ == "__main__":
    build()
