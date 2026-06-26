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
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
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


def _limitations(doc: Document, items: list[dict]) -> None:
    """Render two-tier limitation bullets: a main point plus sub-items whose
    leading label (e.g. 'Future Work (...):') is bold."""
    for item in items:
        doc.add_paragraph(item["main"], style="List Bullet")
        for label, text in item.get("subs", []):
            p = doc.add_paragraph(style="List Bullet 2")
            run = p.add_run(label)
            run.bold = True
            p.add_run(text)


def _numbers(doc: Document, items: list[str]) -> None:
    for item in items:
        doc.add_paragraph(item, style="List Number")


def _insert_static_toc(doc: Document) -> None:
    """Insert a STATIC table of contents (renders in any viewer, no field update).

    Built AFTER the body so it scans the real headings — every level-1 / level-2
    section (their numbers are already in the heading text) — and inserts itself
    right before "1. Overview", followed by a page break.
    """
    entries = [
        (p.style.name, p.text)
        for p in doc.paragraphs
        if p.style.name in ("Heading 1", "Heading 2")
    ]
    first_h1 = next(p for p in doc.paragraphs if p.style.name == "Heading 1")

    title = first_h1.insert_paragraph_before("Table of Contents")
    title.runs[0].bold = True
    title.runs[0].font.size = Pt(16)

    for style, text in entries:
        is_sub = style == "Heading 2"
        line = first_h1.insert_paragraph_before(("\t" if is_sub else "") + text)
        run = line.runs[0]
        run.font.size = Pt(10) if is_sub else Pt(11)
        run.bold = not is_sub

    pb = first_h1.insert_paragraph_before()
    pb.add_run().add_break(WD_BREAK.PAGE)


# --- document body ----------------------------------------------------------


def build() -> None:
    doc = Document()

    # Title page
    title = doc.add_heading("Adaptive Multi-Agent Code Review System", level=0)
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub = doc.add_paragraph("Design Document — Advanced Agentic Cycles + MCP Ingestion")
    sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub.runs[0].bold = True
    sub.runs[0].font.size = Pt(14)
    sub.runs[0].font.color.rgb = RGBColor(0x40, 0x40, 0x40)
    meta = doc.add_paragraph(f"Version 3.0  ·  {_dt.date.today():%B %d, %Y}")
    meta.alignment = WD_ALIGN_PARAGRAPH.CENTER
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
    doc.add_paragraph(
        "Repository ingestion is decoupled into a dedicated Git/Filesystem MCP "
        "server (Model Context Protocol, stdio JSON-RPC). Rather than passing the "
        "whole codebase into the graph as one monolithic string, triage_node clones "
        "the repo into an isolated sandbox via the MCP git_clone tool and records a "
        "file_manifest; every downstream node then lazily reads only the files it "
        "needs via read_file. The full corpus never enters the checkpointed state — "
        "only serializable handles (workspace_path, file_manifest) — and the live "
        "MCP session is held on a worker thread, never serialized (see Section 3.6)."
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
            ["Human oversight", "Two interrupts: attestation before the Heavy matrix runs, then per-finding curation before the report is finalized."],
            ["Statefulness", "Config-swappable checkpointer (SqliteSaver by default <-> MemorySaver) + a per-session thread_id (UI)."],
            ["Provider flexibility", "LangChain BaseChatModel clients, tiered (sub / compiler / mini); an optional LiteLLM proxy (LITELLM_PROXY_URL) adds cross-provider fallback + load-balancing with no code changes (Section 3.7)."],
            ["Bounded cost / context", "Repo parsing caps file count, per-file size, and total bytes."],
            ["Decoupled ingestion / context isolation", "A Git/Filesystem MCP server owns clone + file reads; the graph holds only workspace_path + file_manifest, loading file contents lazily on demand (Section 3.6)."],
            ["Input safety", "The reviewed repo is untrusted: source is delimited and every agent prompt carries a prompt-injection guard, so crafted code cannot hijack the reviewer. The MCP server additionally confines every path to the sandbox (no ../symlink escape)."],
            ["Isolated patch validation", "Untrusted, model-generated patches are syntax-checked off-host in a disposable E2B micro-VM (opt-in via E2B_API_KEY) so they never execute on the host; degrades gracefully to the in-process check when E2B is unset (Section 3.9)."],
            ["Learning from human curation", "An optional Mem0 memory layer records the maintainer's rejected findings per repo, so the defender auto-dismisses recurring false positives on later runs of the same repo (Section 3.8)."],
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
        "(SqliteSaver by default for durable on-disk state, or MemorySaver via "
        "config), which is also what "
        "enables the interrupt/resume of the human-in-the-loop gate. The dashed "
        "envelope in Figure 1 marks this checkpointed shared state. Note that the "
        "source corpus is deliberately NOT in that envelope — only the "
        "workspace_path + file_manifest handles are checkpointed; file contents are "
        "pulled from the MCP sandbox on demand (Section 3.6), so the checkpoint "
        "stays small."
    )

    doc.add_paragraph(
        "Every key of that shared state is declared up front in one place "
        "(schema/state.py). The full TypedDict — the exact backbone every node "
        "reads from and writes to — is:"
    )
    _mono(
        doc,
        "class CodeReviewState(TypedDict, total=False):\n"
        "    # --- Inputs (seeded by the UI) ---\n"
        "    target_language: str                  # e.g. 'Python' (or inferred in triage)\n"
        "    repo_url: Optional[str]               # cloned via MCP + analytics\n"
        "\n"
        "    # --- MCP lazy-ingestion footprint ---\n"
        "    workspace_path: str                   # isolated MCP sandbox directory\n"
        "    file_manifest: List[str]              # code file paths (post-clone)\n"
        "    loaded_files_cache: Dict[str, str]    # path -> content (lazy read cache)\n"
        "    source_files: Dict[str, str]          # LEGACY: pasted-code path only\n"
        "\n"
        "    # --- Triage / complexity routing ---\n"
        "    complexity_profile: Optional[Dict[str, Any]]\n"
        "    route: Optional[str]                  # 'heavy' | 'light'\n"
        "\n"
        "    # --- Adversarial debate (heavy path) ---\n"
        "    raw_bug_claims: Optional[str]         # accuser's initial flags\n"
        "    debated_bug_findings: Optional[str]   # survivors of cross-examination\n"
        "\n"
        "    # --- Other specialist reviews (heavy path) ---\n"
        "    security_findings: Optional[str]\n"
        "    test_coverage_findings: Optional[str]\n"
        "\n"
        "    # --- Self-correction loop ---\n"
        "    files_to_correct: Dict[str, str]      # path -> code to auto-patch\n"
        "    correction_attempts: int              # loop counter (max 3)\n"
        "\n"
        "    # --- Structured findings (per-finding approval + notes) ---\n"
        "    structured_findings: List[StructuredFinding]\n"
        "\n"
        "    # --- Output + HITL ---\n"
        "    final_report: Optional[str]\n"
        "    approved_by_user: bool",
    )
    doc.add_paragraph(
        "total=False means every key is optional, so each node populates only "
        "the slice it owns and the parallel fan-out merges on disjoint keys "
        "without write conflicts. Section 3.4 expands this into a per-field "
        "table of types and the node that writes each key."
    )

    doc.add_heading("3.1 Graph Topology", level=2)
    _mono(
        doc,
        "START\n"
        "  │\n"
        "  ▼\n"
        "triage_node ─ zero-LLM complexity profile → heavy | light\n"
        "  │ route_by_complexity\n"
        "  │\n"
        "  ├─ HEAVY ─(ATTEST INTERRUPT)─┬─ accuser_node ─► defender_node ─┐\n"
        "  │                            ├─ security_reviewer_node ───────┼─► compiler_node  (defer = barrier)\n"
        "  │                            └─ test_reviewer_node ───────────┘         │\n"
        "  │                                                     │\n"
        "  └─ LIGHT ──── quick_review_node ──────────────────────┤\n"
        "                                                        ▼\n"
        "                                              route_to_patch  (files_to_correct?)\n"
        "                                                │           │\n"
        "                                          patch │           │ skip / done\n"
        "                                                ▼           │\n"
        "                          ┌────────► auto_patch_node        │\n"
        "                          │               │                 │\n"
        "            retry (syntax │ bad, < 3)      ▼                 │\n"
        "                          └──────── test_runner_node        │\n"
        "                                          │ done            │\n"
        "                                          ▼                 │\n"
        "                                       db_logger_node ◄──────┘\n"
        "                                          │\n"
        "                                          ▼\n"
        "                                     (INTERRUPT)  HITL curation: keep / reject + notes\n"
        "                                          │\n"
        "                                          ▼\n"
        "                                  route_after_approval\n"
        "                                     │             │\n"
        "                             approved │             │ rejected\n"
        "                                     ▼             ▼\n"
        "                               finalize_node     END (halt)\n"
        "                                     │\n"
        "                                     ▼\n"
        "                                    END",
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
            "files, auto_patch_node rewrites them and test_runner_node validates syntax (off-host "
            "in an E2B micro-VM when configured, §3.9); on failure it increments correction_attempts "
            "and cycles back (max 3). The patched code is appended to the report so the fix is visible.",
            "HITL gate #1 (cost) — on the HEAVY route the graph interrupts BEFORE the matrix "
            "(interrupt_before=HEAVY_PATH_GATE); the UI shows the escalation metrics and runs the "
            "expensive specialists only on human attestation. The LIGHT route is not gated.",
            "Analytics + HITL gate #2 (curation) — db_logger_node writes a SQLite row, then the "
            "graph interrupts again; on resume route_after_approval -> finalize_node (approve) or "
            "END (reject).",
        ],
    )

    doc.add_heading("3.2 Module Layout", level=2)
    _table(
        doc,
        ["Module", "Responsibility"],
        [
            ["app.py", "Streamlit UI: invoke (clone via MCP) -> display -> approve/reject"],
            ["graph.py", "Nodes, prompts, cycles, StateGraph wiring, checkpointer, lazy loader"],
            ["mcp_server.py", "Git/Filesystem MCP server (stdio): git_clone, list_directory, read_file"],
            ["schema/state.py", "CodeReviewState (TypedDict)"],
            ["config/settings.py", "nebius_sub_client, compiler_client, nebius_mini_client"],
            ["utils/mcp_client.py", "connect_mcp_server(workspace_path) — sync stdio MCP session"],
            ["utils/repo.py", "language detection + caps (shared by MCP server); legacy clone_and_parse_repo"],
            ["utils/complexity.py", "compute_complexity_profile (triage heuristic)"],
            ["utils/analytics.py", "read-back of review_history -> trends dashboard (pandas)"],
            ["utils/memory.py", "Mem0 agentic memory: record_rejections / recall_auto_reject_preferences (Section 3.8)"],
            ["utils/memory_dashboard.py", "Streamlit sidebar memory-audit panel: inspect / wipe stored memories (get_memories / delete_memory)"],
            ["utils/sandbox.py", "Optional E2B micro-VM: off-host syntax validation of patched files (Section 3.9)"],
            ["litellm_config.yaml", "Optional LiteLLM proxy config: tier aliases, cross-provider fallbacks, load-balancing (Section 3.7)"],
            ["scripts/", "design-doc + architecture-diagram generators"],
            ["tests/", "pytest suite (169 tests)"],
        ],
    )

    doc.add_heading("3.3 Compute Configuration (model tiers)", level=2)
    _table(
        doc,
        ["Client", "Model", "Used by"],
        [
            ["nebius_sub_client", "meta-llama/Llama-3.3-70B-Instruct", "accuser, security, tests"],
            ["compiler_client", "deepseek-ai/DeepSeek-V4-Pro (reasoning tier)", "defender, compiler, auto_patch"],
            ["nebius_mini_client", "Qwen/Qwen3-30B-A3B-Instruct-2507 (fast MoE)", "quick_review (light path)"],
        ],
    )
    doc.add_paragraph(
        "By default each client talks directly to Nebius (an OpenAI-compatible "
        "endpoint). Setting LITELLM_PROXY_URL transparently routes every tier "
        "through a LiteLLM proxy instead — adding cross-provider fallback and "
        "load-balancing without any change to graph.py (Section 3.7)."
    )

    doc.add_heading("3.4 State Schema (CodeReviewState)", level=2)
    _table(
        doc,
        ["Field", "Type", "Written by"],
        [
            ["repo_url", "Optional[str]", "caller (UI) — cloned via MCP + analytics"],
            ["workspace_path", "str", "caller (UI) — isolated MCP sandbox dir"],
            ["file_manifest", "List[str]", "triage_node — paths discovered post-clone"],
            ["loaded_files_cache", "Dict[str, str]", "reserved lazy-read cache (loader returns content transiently)"],
            ["source_files", "Dict[str, str]", "caller (UI) — LEGACY/transitional (pasted-code path)"],
            ["target_language", "str", "caller (UI) or inferred by triage_node from manifest"],
            ["complexity_profile", "Optional[Dict]", "triage_node"],
            ["route", "Optional[str] (heavy/light)", "triage_node"],
            ["raw_bug_claims", "Optional[str]", "accuser_node"],
            ["debated_bug_findings", "Optional[str]", "defender_node"],
            ["security_findings", "Optional[str]", "security_reviewer_node"],
            ["test_coverage_findings", "Optional[str]", "test_reviewer_node"],
            ["files_to_correct", "Dict[str, str]", "compiler / quick_review / auto_patch"],
            ["correction_attempts", "int", "test_runner_node"],
            ["structured_findings", "List[StructuredFinding]", "compiler / quick_review (structured output); UI-curated"],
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
            ["Human-in-the-loop (HITL) gate", "two interrupts: a pre-Heavy attestation gate (cost control) + a per-finding curation step before finalization."],
        ],
    )

    doc.add_heading("3.6 MCP Ingestion Layer (decoupled clone + lazy reads)", level=2)
    doc.add_paragraph(
        "Repository access is brokered by a dedicated Git/Filesystem MCP server "
        "(mcp_server.py) so the graph never holds the whole codebase as one string."
    )
    _bullets(
        doc,
        [
            "Server (mcp_server.py) — a stdio JSON-RPC MCP server (FastMCP) exposing three "
            "sandbox-scoped tools: git_clone(repo_url, branch?) (shallow-clones into the sandbox, "
            "returns the discovered file_manifest), list_directory(rel_path), and "
            "read_file(rel_path). Every path resolves inside the sandbox root; .., absolute paths, "
            "and symlink escapes are rejected. It reuses LANG_BY_EXT / SKIP_DIRS / MAX_FILE_BYTES "
            "from utils/repo.py so its notion of a reviewable file can't drift from the legacy "
            "parser. (Named mcp_server.py — not an mcp/ package — to avoid shadowing the installed "
            "mcp SDK.)",
            "Client (utils/mcp_client.py) — connect_mcp_server(workspace_path) is a context manager "
            "that spawns the server over stdio on a dedicated worker thread, holds the session open "
            "for the with block, and tears it down on exit. It exposes a synchronous facade (clone, "
            "list_dir, read). The live session lives only on that thread — never stored in state — "
            "so the SqliteSaver checkpointer only ever serializes plain handles.",
            "Loader (_load_review_files in graph.py) — the single chokepoint every review node uses "
            "to obtain source. It serves the in-state source_files bridge when present "
            "(legacy/pasted path, zero I/O) and otherwise lazily reads the file_manifest (or a "
            "subset of paths) from the sandbox via MCP. Because all consumers funnel through it, "
            "ingestion strategy is swappable in one place.",
        ],
    )
    doc.add_paragraph(
        "Checkpointer safety: triage clones and transiently reads contents to compute "
        "the zero-LLM score, but on the MCP path it persists only workspace_path + "
        "file_manifest — never the corpus. Downstream nodes re-read on demand. This "
        "keeps each SqliteSaver superstep small and survives interrupt/resume (the "
        "sandbox outlives the run until the UI cleans it up on reject / new review)."
    )

    doc.add_heading("3.7 Optional LiteLLM Proxy Routing (fallback + load-balancing)", level=2)
    doc.add_paragraph(
        "Each model tier is a LangChain ChatOpenAI client. By default it points "
        "directly at Nebius. Setting LITELLM_PROXY_URL routes every tier through a "
        "LiteLLM proxy — itself OpenAI-compatible — without touching graph.py: the "
        "clients reference stable model aliases (review-sub / review-compiler / "
        "review-mini) and the proxy (litellm_config.yaml) owns the provider "
        "credentials, fallbacks, and load-balancing. NEBIUS_API_KEY becomes optional "
        "in proxy mode (the proxy holds it). Because both modes yield a ChatOpenAI "
        "against an OpenAI-compatible endpoint, the graph and the tests (which "
        "monkeypatch the client objects) are unaffected."
    )
    _bullets(
        doc,
        [
            "Resolver (config/settings.py::_endpoint) — direct mode returns the Nebius model "
            "id + base URL + key; proxy mode returns the alias + proxy URL + master key. The "
            "selection is the only branch; client construction is otherwise identical.",
            "Cross-provider fallback — litellm_config.yaml wires the reasoning tier "
            "(review-compiler) to fail over to Claude (anthropic/claude-opus-4-8), then to the "
            "Nebius sub model; the sub tier degrades to the mini model. ANTHROPIC_API_KEY must "
            "be present in the proxy's environment to enable the Claude hop.",
            "Load-balancing — simple-shuffle across same-named deployments, with proxy-side "
            "num_retries + request_timeout; the master key (LITELLM_MASTER_KEY) gates client access.",
            "Run — pip install 'litellm[proxy]'; litellm --config litellm_config.yaml --port 4000, "
            "then set LITELLM_PROXY_URL + LITELLM_MASTER_KEY in .env.",
        ],
    )

    doc.add_heading("3.8 Agentic Memory Layer (Mem0 — learns from human curation)", level=2)
    doc.add_paragraph(
        "A dedicated long-term memory layer (Mem0, utils/memory.py) lets the system "
        "learn from the maintainer's HITL curation across runs of the same repository. "
        "The motivating case: if a senior developer repeatedly rejects the same kind of "
        "finding (e.g. a particular linter false positive) through the dashboard, the "
        "reviewer should stop surfacing it — without bothering the human again."
    )
    _bullets(
        doc,
        [
            "Write (finalize_node) — after approval, record_rejections(repo_url, rejected) "
            "persists each human-rejected finding as a memory scoped to that repository "
            "(user_id = repo). Stored as a raw event (infer=False) so repeat rejections are "
            "counted, not merged.",
            "Read (defender_node) — recall_auto_reject_preferences(repo_url) returns the "
            "finding types rejected at least MEM0_AUTO_REJECT_THRESHOLD times; the defender "
            "receives them as an authoritative auto-dismiss clause (system prompt) plus the "
            "preference list (data), and silently drops matching auditor flags. The threshold "
            "(e.g. 5) is what turns a one-off rejection into a learned preference.",
            "Backends — Mem0 Platform (hosted) via MEM0_API_KEY, or Mem0 OSS (MEM0_ENABLED) "
            "reusing the Nebius LLM + embedder with a local vector store. Per the project's "
            "fault-tolerance posture the layer is OPT-IN and GRACEFULLY DEGRADES: with no key "
            "or package it is a safe no-op, so the graph behaves exactly as before.",
            "Scope / safety — memories are partitioned per repository, so a preference learned "
            "on one repo never leaks into another; the analytics ledger (Section 8) remains a "
            "separate, counts-only store.",
        ],
    )

    doc.add_heading("3.9 Isolated Patch Validation (E2B sandbox — untrusted code never runs on the host)", level=2)
    doc.add_paragraph(
        "The self-correction loop rewrites the reviewed code with model-generated patches and "
        "then validates them. That validation — even a syntax / AST parse — is the one place the "
        "pipeline touches untrusted, machine-written code, so running it on the host is a "
        "security risk. A dedicated isolation layer (E2B, utils/sandbox.py) moves that check "
        "off-host into a disposable micro-VM, so a malicious or malformed patch can never execute "
        "on the machine running the reviewer."
    )
    _bullets(
        doc,
        [
            "How it helps — it closes the trust gap in the auto-patch loop: the accuser/defender "
            "review untrusted source (already prompt-injection-guarded), but test_runner_node was "
            "the first node to take model-authored code and act on it. Validating inside an "
            "ephemeral VM means even a crafted patch that abuses the checker stays contained.",
            "Flow (test_runner_node) — when E2B_API_KEY is set, validate_files(files, language) "
            "spins up one disposable sandbox per loop iteration, parses each patched file inside "
            "the VM (ast.parse shipped as a string literal — parsed, never executed), collects a "
            "{path: ok} map, and kills the micro-VM immediately. The result is stored on "
            "syntax_status for route_after_test and the Self-Correction report to reuse — the "
            "off-host call runs once per iteration, not once per reader.",
            "Graceful degradation — exactly like the other optional layers, it is OPT-IN and "
            "fault-tolerant: validate_files returns None (triggering the in-process syntax check) "
            "whenever E2B is disabled, the SDK is missing, the language is unsupported, or any "
            "sandbox/transport error occurs. Validation must never break a review.",
            "Bounds — each sandbox is capped by E2B_SANDBOX_TIMEOUT (default 60s) and self-"
            "destructs on completion, so no VM outlives the check it was created for. Precise "
            "AST validation is Python-only; other languages use the balanced-delimiter heuristic.",
        ],
    )

    # 4. Data Flow
    doc.add_heading("4. Data Flow", level=1)
    _numbers(
        doc,
        [
            "Input — the UI creates an isolated workspace_path sandbox and seeds "
            "CodeReviewState with repo_url + workspace_path (no pre-clone). Subfolder /tree/ URLs "
            "are still supported.",
            "Invoke — UI calls graph.invoke with build_run_config(thread_id, repo_url). triage_node "
            "clones via the MCP git_clone tool into the sandbox, records the file_manifest, and "
            "infers target_language from it.",
            "Triage — triage_node scores the (transiently read) files and sets route.",
            "Attestation gate (heavy only) — the graph interrupts BEFORE the matrix; the UI shows "
            "the escalation metrics and the expensive specialists run only after the human attests "
            "(invoke(None, config)). The light route skips this gate.",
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

    doc.add_heading("4.3 Resilience & Fault Tolerance", level=2)
    doc.add_paragraph(
        "The self-correction loop handles one failure mode — model-generated code "
        "that is syntactically invalid. The system is also hardened against the "
        "failures that happen before a node ever produces output: a flaky "
        "inference endpoint, a rate-limit, a hung request, an oversized file, or a "
        "failing analytics write. Each is contained so a single fault degrades the "
        "run gracefully instead of crashing it."
    )
    _table(
        doc,
        ["Failure mode", "Mitigation"],
        [
            ["Transient API / network failure to an inference client (rate-limit 429, 5xx, dropped connection)",
             "Every ChatOpenAI client (sub / compiler / mini) is constructed with max_retries=3; the underlying OpenAI client automatically re-issues failed requests with exponential backoff + jitter, so a transient Nebius hiccup is absorbed without surfacing to the graph. (This is the built-in equivalent of a tenacity retry decorator; tenacity can be swapped in if finer-grained policy is needed.)"],
            ["Sustained outage / rate-limit on a whole model tier (optional)",
             "When the LiteLLM proxy is enabled (LITELLM_PROXY_URL), litellm_config.yaml adds cross-provider fallback — the reasoning tier fails over to Claude then the Nebius sub model, the sub tier to the mini model — plus simple-shuffle load-balancing across deployments. Direct mode retains the per-client max_retries (Section 3.7)."],
            ["MCP server subprocess fails or hangs on startup",
             "connect_mcp_server retries the spawn (MCP_STARTUP_ATTEMPTS, default 2) and bounds the readiness wait (MCP_STARTUP_TIMEOUT, default 30s), surfacing the real underlying cause instead of a generic error — so a transient spawn flake under load self-recovers rather than aborting the run."],
            ["Hung / slow request (no response, stalled stream)",
             "Each client sets a per-tier request timeout (sub 120s, compiler 180s, mini 90s) so a stalled call fails fast into the retry path rather than blocking the run indefinitely."],
            ["Oversized file / context-window blow-up",
             "utils/repo.py enforces context safety before any data reaches the state machine: a per-file cap (MAX_FILE_BYTES = 80KB, checked pre-read so a huge file is never even opened) plus cumulative budgets (MAX_TOTAL_BYTES = 400KB, MAX_TOTAL_TOKENS = 120K, MAX_FILES = 80). A file is included only if it fits every remaining budget; overflow skips that file and keeps scanning, so the payload can never exceed the model's context window."],
            ["Runaway model output",
             "max_tokens bounds generation on the cost-sensitive tiers (compiler 8K, mini 2K), capping both spend and response size."],
            ["Repeated auto-patch failure",
             "The self-correction loop is bounded at MAX_CORRECTION_ATTEMPTS = 3; after that it stops retrying, keeps the last report, and proceeds rather than looping forever."],
            ["Analytics DB write failure",
             "db_logger_node wraps the SQLite insert in try/except — a logging failure is recorded but never raised, so a broken analytics DB cannot abort a completed review."],
            ["Unreadable / binary / non-UTF-8 file",
             "Repo parsing catches OSError / UnicodeDecodeError per file and skips it, so one bad file never fails ingestion of the whole repo."],
        ],
    )
    doc.add_paragraph(
        "Net effect: the happy path and the first tool failure share the same code "
        "path. Retries and timeouts keep a flaky endpoint from killing a run, the "
        "ingestion caps keep a large repo from overflowing context, and the "
        "best-effort analytics + bounded loops guarantee the review still reaches "
        "the HITL gate."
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
        "triggers in the route caption. The full pipeline has been validated "
        "end-to-end on both a Python project and a Java (Spring Boot) service "
        "with no language-specific configuration between runs."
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
            "accuser's claims — it does not re-scan for new issues. It also consults the agentic "
            "memory layer (Section 3.8): finding types the maintainer has repeatedly rejected on "
            "this repo are auto-dismissed without reaching the human.",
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
        "Function: the history file (code_review_history.db) is the system's "
        "cross-run memory — a compact, append-only ledger that records one row of "
        "metadata per completed review. It is the only state that persists between "
        "reviews, distinct from the per-run report (a single review's output) and "
        "the LangGraph checkpointer (mid-run state for HITL resume). Its purpose is "
        "longitudinal observability: tracking how many criticals/warnings a repo "
        "accrues over time, which languages and routes are exercised, and how "
        "review volume trends — without re-running or re-reading past reviews. It "
        "deliberately stores only severity counts and metadata, never source code "
        "or finding text, so the ledger stays tiny and carries no sensitive payload."
    )
    doc.add_paragraph(
        "db_logger_node connects via SQLAlchemy to a local SQLite DB "
        "(ANALYTICS_DB_URL, default sqlite:///code_review_history.db) using "
        "connect_args={\"check_same_thread\": False}, creates the table if absent, "
        "and inserts one row per run. It is the single chokepoint both paths pass "
        "through before the HITL interrupt, so every review is logged exactly once. "
        "Writes are best-effort (try/except) so analytics never break a review."
    )
    _mono(
        doc,
        "review_history(id, repo_url, target_language, route, created_at,\n"
        "               critical_count, warning_count)",
    )
    doc.add_paragraph(
        "Severity counts are parsed from the final report. Both sides are now "
        "implemented: db_logger_node appends a row per run (write side), and the "
        "Streamlit UI reads the ledger back via utils/analytics.py to render a "
        "Cross-Run Analytics & Trends dashboard — headline metrics (total runs, "
        "cumulative criticals/warnings, distinct repos), a findings-over-time line "
        "chart, and runs-by-language / heavy-vs-light bar charts. Reads are "
        "best-effort: a missing DB/table degrades to an empty-state caption rather "
        "than raising."
    )

    # 9. HITL
    doc.add_heading("9. Human-in-the-Loop Mechanism", level=1)
    doc.add_paragraph(
        "Two static interrupts, both surfaced during the active control flow. (9.1) "
        "Heavy-path attestation gate (interrupt_before=HEAVY_PATH_GATE): the graph "
        "interrupts BEFORE the Heavy fan-out (accuser/security/test) -- right after "
        "triage, before the ~70-80x-cost matrix runs. The Light path is not gated. On the "
        "pause the UI surfaces the exact zero-LLM triage metrics that drove the escalation "
        "(LOC, files, risk hits, API imports, the weighted score vs. the HEAVY_SCORE "
        "cutoff, and the triggers + matched risk keywords) plus an 'Attest & Run Heavy "
        "Review' button; only on attestation does invoke(None, config) resume and run the "
        "matrix. This makes the cost gate run during control flow, before any spend."
    )
    doc.add_paragraph(
        "(9.2) Post-draft curation gate (interrupt_after=[\"db_logger_node\"]) with "
        "per-finding curation rather than a single yes/no:"
    )
    _numbers(
        doc,
        [
            "compiler_node / quick_review_node call the model via "
            "with_structured_output(FinalReportSchema), so it returns findings as native "
            "JSON (no markdown parsing); these are mapped to structured_findings "
            "(StructuredFinding: id, severity, title, file_path, description, remediation, "
            "approved=True, approver_note=\"\").",
            "graph.invoke(initial, config) returns at the interrupt; the draft report and the "
            "structured findings are on the checkpointed state.",
            "The UI renders a curation panel — each finding in a bordered container with a "
            "Keep Finding checkbox and an Approver Note text box.",
            "Confirm: the UI writes the curated list back via update_state({structured_findings: "
            "curated, approved_by_user: True}), then invoke(None, config) resumes. finalize_node "
            "re-compiles final_report as a full curation record: a header tally (N kept, M rejected "
            "of T), the accepted findings (each approver_note as a blockquote), then a "
            "'Rejected by reviewer' section listing each deselected finding with its note — "
            "documenting what was decided, not just the accepted set. The Self-Correction block is "
            "preserved. The UI then exports the report plus the patches.",
            "Reject: the UI resets session_state and wipes the cloned repo + patch artifacts.",
        ],
    )
    doc.add_paragraph(
        "StructuredFinding and the new_finding() factory (which applies the "
        "approved=True / approver_note=\"\" defaults) live in schema/state.py, "
        "alongside the Pydantic FinalReportSchema / FindingSchema bound to the model. "
        "Because findings arrive as typed JSON, there is no fragile markdown parsing to "
        "fail; if the endpoint can't satisfy structured output the node degrades to an "
        "empty report and finalize_node falls back to the prior report."
    )

    # 9.3 Remediation & deployment workflow
    doc.add_heading("9.3 Remediation & Deployment Workflow", level=2)
    doc.add_paragraph(
        "The system is advisory: it emits artifacts and never writes to, commits "
        "to, or pushes to the reviewed repository. This preserves workspace trust "
        "and leaves the developer in full control of their own Git history. On "
        "approval the UI exports three artifacts (the first two also as one-click "
        "downloads):"
    )
    _table(
        doc,
        ["Artifact", "Name", "Role"],
        [
            ["Curated report", "CODE_REVIEW_FINDINGS_<id>.md",
             "Reviewer-approved, severity-ranked findings; the audit trail / PR description source."],
            ["Unified diff", "CODE_REVIEW_PATCHES_<id>.diff",
             "Auto-patch fixes for critical bugs, in git apply format (a/<path> -> b/<path>)."],
            ["Patched sources", "CODE_REVIEW_PATCHED_<id>/",
             "Full patched file contents at their original paths; a fallback if the diff won't apply cleanly."],
        ],
    )
    doc.add_paragraph(
        "Paths are relative to the repository root; for a /tree/<branch>/<subdir> "
        "review they include the subfolder prefix, so the diff is applied from the "
        "repo root (not from inside the subfolder). The engineering team then drives "
        "the fix through their own workflow — the review system is not in the path:"
    )
    _numbers(
        doc,
        [
            "Branch off main in their own clone (the tool never had write access).",
            "Dry-run git apply --check CODE_REVIEW_PATCHES.diff; on drift, fall back "
            "to --3way or the CODE_REVIEW_PATCHED_<id>/ files.",
            "Apply git apply CODE_REVIEW_PATCHES.diff.",
            "Review every hunk against the findings report (patches are "
            "LLM-generated) and handle any non-patched findings manually.",
            "Build and test with the project's real gates — the in-loop "
            "test_runner_node is only a syntax-level check, not the full suite.",
            "Commit referencing the report, open a PR, and paste the curated "
            "findings into the description.",
            "Deploy through the normal pipeline: human PR approval -> CI -> merge -> CD.",
        ],
    )
    doc.add_paragraph(
        "This yields two distinct human gates — in-app finding curation, then PR "
        "review — with a plain diff + Markdown handoff that needs no proprietary "
        "integration. The full step-by-step with commands lives in "
        "REMEDIATION_WORKFLOW.md."
    )

    # 10. Tech stack
    doc.add_heading("10. Technology Stack", level=1)
    _table(
        doc,
        ["Layer", "Choice"],
        [
            ["Orchestration", "LangGraph (StateGraph, conditional + cyclic edges, defer barrier, interrupt_after; SqliteSaver / MemorySaver via config)"],
            ["LLM abstraction", "LangChain (BaseChatModel)"],
            ["Sub-agent model", "Nebius meta-llama/Llama-3.3-70B-Instruct"],
            ["Reasoning tier", "Nebius deepseek-ai/DeepSeek-V4-Pro (defense / compile / patch)"],
            ["Mini model", "Nebius Qwen/Qwen3-30B-A3B-Instruct-2507 (light path)"],
            ["Optional model routing", "LiteLLM proxy (OpenAI-compatible) for cross-provider fallback + load-balancing; opt-in via LITELLM_PROXY_URL, configured in litellm_config.yaml"],
            ["Agentic memory", "Mem0 (mem0ai) — long-term, per-repo curation memory; hosted (MEM0_API_KEY) or OSS on Nebius. Opt-in, graceful no-op when unset (Section 3.8)"],
            ["Isolated execution", "E2B (e2b-code-interpreter) — disposable micro-VM for off-host patch syntax validation; opt-in via E2B_API_KEY, graceful local fallback when unset (Section 3.9)"],
            ["Analytics", "SQLAlchemy + SQLite (write); pandas + Streamlit charts (read-back trends)"],
            ["UI", "Streamlit"],
            ["Repo ingestion", "Model Context Protocol — mcp SDK (FastMCP, stdio) + langchain-mcp-adapters; server wraps git shallow clone + stdlib os.walk"],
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
            "Checkpointing — config-swappable via CHECKPOINTER_BACKEND: SqliteSaver (default, "
            "durable, file-local at CHECKPOINT_DB_PATH) or MemorySaver (in-process RAM).",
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
            ["Checkpointer memory", "The default SqliteSaver keeps each thread's state on disk (durable, low RAM, survives restarts, and live sessions don't accumulate in one heap). MemorySaver is the opt-out: state in process RAM (fast but ephemeral, lost on restart, all sessions share one heap) — a durability-vs-speed switch via CHECKPOINTER_BACKEND."],
            ["Model context memory (token budget)", "The reviewed repo is the dominant memory cost. The MCP server caps each read_file at MAX_FILE_BYTES, and the legacy parser caps MAX_FILES=80 / MAX_TOTAL_BYTES=400K / MAX_TOTAL_TOKENS=120K. Crucially the corpus is NOT carried in checkpointed state — nodes read files lazily via MCP — so per-superstep state stays small. The compiler then consolidates findings strings, not raw files."],
            ["Bounded loops", "The self-correction loop is capped at MAX_CORRECTION_ATTEMPTS = 3 (tracked by correction_attempts), so state can't grow unbounded through retries."],
            ["Cross-run memory (curation, not conversation)", "There is no per-message chat history. Two persistent stores exist, both compact: the SQLite analytics DB (one counts row per run, for trends) and an optional Mem0 agentic-memory layer (Section 3.8) that records the human's rejected findings per repo so the defender can auto-dismiss recurring false positives. Memory is opt-in and degrades to a no-op when unconfigured."],
            ["Per-session isolation", "Each browser session gets its own thread_id and state; Streamlit session_state holds only the current report/findings and resets on a new review, so UI memory stays bounded."],
        ],
    )
    doc.add_paragraph(
        "Scaling note: the default SqliteSaver already bounds heap growth by keeping "
        "session state on disk; high-concurrency or long-running deployments should "
        "keep it (or move to a shared external store) rather than the in-RAM "
        "MemorySaver, which holds every live session in one process's heap."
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
            ["COMPILER_MODEL", "No", "deepseek-ai/DeepSeek-V4-Pro (reasoning tier)"],
            ["NEBIUS_MINI_MODEL", "No", "Qwen/Qwen3-30B-A3B-Instruct-2507 (light path)"],
            ["HEAVY_SCORE_CUTOFF", "No", "composite-score cutoff for Heavy routing; default HEAVY_SCORE (8). Per-run override via configurable.heavy_cutoff"],
            ["ANALYTICS_DB_URL", "No", "sqlite:///code_review_history.db"],
            ["CHECKPOINTER_BACKEND", "No", "sqlite (default) or memory"],
            ["CHECKPOINT_DB_PATH", "No", "checkpoints.sqlite (used when backend is sqlite)"],
            ["ANTHROPIC_API_KEY", "No", "unset -> claude_client = None; required in the proxy env for the Claude fallback"],
            ["CLAUDE_MODEL", "No", "claude-opus-4-8"],
            ["LITELLM_PROXY_URL", "No", "unset -> direct Nebius; set -> route all tiers through a LiteLLM proxy"],
            ["LITELLM_MASTER_KEY", "No", "proxy auth key (proxy mode; matches litellm_config.yaml)"],
            ["LITELLM_SUB_MODEL / _COMPILER_MODEL / _MINI_MODEL", "No", "proxy model aliases (review-sub / review-compiler / review-mini)"],
            ["MCP_STARTUP_TIMEOUT", "No", "30 (seconds to wait for MCP server readiness)"],
            ["MCP_STARTUP_ATTEMPTS", "No", "2 (MCP server spawn attempts before failing)"],
            ["SANDBOX_MAX_AGE_HOURS", "No", "24 (prune .tmp_repos sandboxes older than this on startup)"],
            ["E2B_API_KEY", "No", "unset -> patch validation runs in-process; set -> validate in a disposable E2B micro-VM"],
            ["E2B_SANDBOX_TIMEOUT", "No", "60 (max seconds a validation sandbox may live before auto-kill)"],
            ["MEM0_API_KEY", "No", "unset -> memory disabled; set -> Mem0 Platform (hosted) agentic memory"],
            ["MEM0_ENABLED", "No", "true -> self-hosted Mem0 OSS on Nebius (when MEM0_API_KEY is unset)"],
            ["MEM0_AUTO_REJECT_THRESHOLD", "No", "3 (repeat rejections before the defender auto-dismisses a finding type)"],
        ],
    )

    doc.add_heading("13.1 Setup & Run", level=2)
    doc.add_paragraph(
        "Install dependencies and configure the environment (only NEBIUS_API_KEY is required):"
    )
    _mono(doc, "uv sync\ncp .env.example .env      # then set NEBIUS_API_KEY")
    doc.add_paragraph(
        "Launch the Streamlit UI (opens http://localhost:8501) — paste a public Git URL, "
        "attest the Heavy path if the codebase is escalated (§9.1), curate findings, then "
        "approve/export:"
    )
    _mono(doc, "uv run streamlit run app.py")
    doc.add_paragraph(
        "Or drive the graph directly: each invoke needs a thread_id; on the Heavy route the "
        "graph pauses at the attestation interrupt, so resume with invoke(None, config) to run "
        "the matrix, then again after the curation interrupt. Tests: 'uv run pytest'. Golden-set "
        "evals (zero-LLM, free): 'uv run python run_evals.py'."
    )

    # 14. Testing
    doc.add_heading("14. Testing", level=1)
    doc.add_paragraph("pytest suite under tests/ (169 tests):")
    _bullets(
        doc,
        [
            "test_repo.py — URL parsing, language detection, and clone_and_parse_repo with a "
            "mocked git clone (skip dirs, size caps, binary skip, subfolder scoping, error paths).",
            "test_complexity.py — the triage heuristic (risk keywords, inline SQL, large LOC, "
            "many imports, blank-line handling, empty input).",
            "test_mcp.py — the MCP ingestion layer over a real file:// clone: the server's "
            "_safe_path containment guard (escapes rejected), the sync client lifecycle "
            "(clone -> manifest, lazy read, reusable-then-torn-down session), the "
            "_load_review_files chokepoint (bridge / lazy-full / lazy-subset / missing-skip), and "
            "the triage MCP-path invariant that the corpus is not persisted to state.",
            "test_analytics.py — review_history read-back: typed load, summary metrics, "
            "per-language / per-route aggregation, findings-over-time ordering, and empty / "
            "missing-DB / no-table degradation.",
            "test_app_ui.py — the Streamlit UI flow via AppTest (graph singleton patched, no "
            "LLM/clone): initial render, the analytics dashboard reading a seeded ledger, the "
            "run -> draft -> curate -> approve path, the empty-repo error branch, and the "
            "startup pruning of stale clone sandboxes.",
            "test_memory.py — the Mem0 agentic-memory wrapper over a fake client (no network): "
            "the rejection-count threshold for recall, per-repo scoping, graceful no-op when "
            "disabled, raw-event recording, and the hosted-vs-OSS get_all fallback.",
            "test_sandbox.py — the E2B sandbox wrapper over a fake Sandbox (no network): off-host "
            "validation of valid vs broken patches, per-path results, micro-VM teardown, and the "
            "graceful None fallback when E2B is disabled, the SDK is missing, or the VM errors.",
            "test_graph.py — helpers (severity counts, file designation, syntax check, code-fence "
            "extraction), triage/router, the adversarial debate nodes, the light path, the "
            "compiler, the self-correction loop (patch / validate / retry / exhaust), the SQLite "
            "logger, HITL routing, and full heavy- and light-path integration over a real "
            "compiled graph with mocked clients.",
            "test_triage_eval.py — the offline eval gate for the zero-LLM triage router: "
            "exact-match routing accuracy (>=98%), sub-50 ms p95 decision latency, and $0.00 "
            "token cost (asserts the router invokes no LLM client).",
            "Run: uv run pytest.",
        ],
    )

    # 15. Evaluation & Observability
    doc.add_heading("15. Evaluation & Observability", level=1)
    doc.add_paragraph(
        "The zero-LLM control plane — the Triage Router (Section 5) and the MCP Ingestion "
        "Server (Section 3.6) — is evaluated deterministically against versioned golden "
        "datasets, with full LangSmith tracing of every run."
    )
    doc.add_heading("15.1 Golden Datasets & Code-Based Evaluators", level=2)
    doc.add_paragraph(
        "evals/Golden_dataset/ holds 80 labeled cases: triage_router_dataset.csv (50 "
        "LIGHT/HEAVY routing cases) and mcp_server_dataset.csv (30 sandbox-boundary cases — "
        "path traversal, symlink escape, byte/file caps). upload_datasets.py pushes them to "
        "LangSmith as idempotent key-value datasets. Because both layers are deterministic, "
        "run_evals.py scores them with exact-match evaluators (evaluate_routing_match, "
        "evaluate_mcp_action_match) via LangSmith evaluate() — no LLM-as-judge. The triage "
        "target reuses the production decision core (route_from_metrics); the MCP target "
        "simulates the sandbox boundaries over the same caps (MAX_FILES, MAX_FILE_BYTES, "
        "MAX_TOTAL_BYTES)."
    )
    _bullets(
        doc,
        [
            "Tool Selection Accuracy — exact-match route/action vs. golden label; pass bar >= 98%.",
            "Guardrail Compliance — risk-keyword forces HEAVY; '..'/symlink escapes rejected; "
            "byte/file caps enforced; pass bar 100%.",
            "p95 Routing Latency — perf_counter around compute_complexity_profile; pass bar < 50 ms.",
            "Cost / Token Usage — LangSmith trace roll-up + registered price map; routing decision $0.00.",
            "Offline $0 gate — tests/test_triage_eval.py asserts >=98% accuracy, sub-50 ms latency, "
            "and zero token cost on a generated golden set; evals/prototype_levers.py prototypes "
            "threshold changes across both golden sets before any production edit.",
        ],
    )
    doc.add_heading("15.2 Tracing & Cost Telemetry", level=2)
    doc.add_paragraph(
        "LLM calls auto-trace to LangSmith (nodes thread a RunnableConfig). Non-LLM tool use is "
        "traced via utils/tracing.py as 'tool' spans — mcp.git_clone / mcp.read_file / "
        "mcp.list_directory, e2b.validate_files, and sqlite.write_review_history — so each run is "
        "a genuinely end-to-end trace. scripts/register_model_prices.py registers the Nebius "
        "model prices in the LangSmith price map so USD cost populates (auto-runs on app startup "
        "when tracing is enabled); scripts/verify_tracing.py confirms an end-to-end trace and "
        "scripts/measure_review_costs.py captures real heavy-vs-light token/latency. The baseline "
        "-> optimized cycle (triage routing 96% -> 98%, MCP 100%, plus the Heavy-path "
        "attestation gate) is detailed in DAY3_FAILURE_ANALYSIS.md and "
        "DAY4_OPTIMIZATION_REPORT.md."
    )

    # 16. Limitations
    doc.add_heading("16. Limitations & Future Work", level=1)
    _limitations(
        doc,
        [
            {
                "main": "Cross-Language Syntax Precision — Validation is precise only for Python "
                "using the native 'ast' library; other languages degrade to a balanced-delimiter "
                "heuristic (verifying structural bracket balance rather than a full semantic parse). "
                "The practical consequence: a Java, JavaScript, or Go auto-patch containing balanced "
                "braces but an inherent language-specific syntax error (e.g., a missing semicolon or "
                "an invalid type declaration) can pass the heuristic check and exit the self-"
                "correction loop reported as valid.",
                "subs": [
                    ("Future Work (Tree-sitter Integration): ",
                     "Adopt Tree-sitter—a fast, language-agnostic parsing library with native C "
                     "bindings—to construct concrete syntax trees for polyglot codebases (Java, "
                     "JS/TS, Go, Rust). This transitions the self-healing verification loop from "
                     "structural sanity checking to strict, compile-ready semantic validation "
                     "without requiring heavy, language-specific runtimes installed inside the "
                     "local execution environment."),
                ],
            },
            {
                "main": "Checkpointer Durability — State persistence defaults to a file-local "
                "SqliteSaver instance (durable across process restarts), with an option to configure "
                "CHECKPOINTER_BACKEND=memory for an ephemeral, in-process saver. Neither "
                "configuration supports a shared, multi-replica distributed topology, binding the "
                "SQLite state to a single host's disk.",
                "subs": [
                    ("Future Work (Distributed State Clustering): ",
                     "Transition the checkpointer layer from a single-host SqliteSaver instance to a "
                     "centralized PostgreSQL checkpointer tier (PostgresSaver) to unlock "
                     "horizontally scalable, highly available, and multi-replica enterprise "
                     "deployments."),
                ],
            },
            {
                "main": "Analytics Writes are Best-Effort — To maximize execution velocity, the "
                "db_logger_node treats telemetry and analytics writes as non-blocking operations. "
                "Any analytical database write failure is trapped and logged rather than being "
                "raised as an exception, ensuring that backend infrastructure glitches never "
                "compromise an active graph run.",
            },
            {
                "main": "Triage Heuristic Over-Routing (Mitigated via Attestation Gate) — The "
                "zero-LLM triage gate relies on a deterministic structural formula: (risk_hits * 3) "
                "+ (api_imports * 2) + (LOC / 200) + (files / 5). During our initial baseline "
                "testing, this raw linear accumulation escalated some moderate multi-file codebases "
                "(e.g. TR-HP-10) to the Heavy path on score alone.",
                "subs": [
                    ("Day 4 Resolution (gate, not threshold detuning): ",
                     "We trialled raising HEAVY_SCORE 8->10 (which reaches 100% on the golden set) "
                     "but did NOT adopt it -- detuning the threshold trades away recall, and for a "
                     "review tool under-review is the worse failure. Instead we kept the eager "
                     "HEAVY_SCORE = 8 (recall) and added a human attestation interrupt before the "
                     "Heavy fan-out (Section 9.1) that surfaces the escalation metrics and gates the "
                     "spend (cost control). Over-escalation is now cheap to decline; triage sits at "
                     "a deliberate 98% (see Section 15 Evaluation)."),
                    ("Residual Limitation & Priority 1 Future Work (Two-Tiered Triage): ",
                     "The underlying linear-aggregation vulnerability still exists for unmodeled "
                     "extreme file layouts. To completely resolve this structurally, our primary "
                     "roadmap item remains a Two-Tiered Triage layer: using the zero-LLM formula as "
                     "a Stage-1 gate, then deferring ambiguous-threshold traffic to an "
                     "ultra-lightweight, local structural classifier (e.g., an ONNX-runtime "
                     "cross-encoder) to preserve sub-5ms routing at zero API cost."),
                ],
            },
            {
                "main": "Context Window Ingestion Density (No RAG) — Repository ingestion is "
                "decoupled via the Model Context Protocol (MCP) server to keep the global corpus out "
                "of the serialized state memory. However, downstream review agents still ingest the "
                "entirety of their assigned files directly in-prompt. There is currently no mid-tier "
                "semantic chunk retrieval layer.",
                "subs": [
                    ("Future Work (MCP-Driven Local Vector Search): ",
                     "Leverage the open-standard MCP server architecture to host an in-memory vector "
                     "storage layer (e.g., Chroma or Qdrant). Modifying the internal "
                     "_load_review_files node to execute local token-chunking and semantic embedding "
                     "retrieval allows the graph to inject only highly relevant code snippets, "
                     "helper functions, and local interfaces surrounding the targeted bug area. This "
                     "will drive token optimization further into the 90%+ range for "
                     "large-scale enterprise repositories."),
                ],
            },
            {
                "main": "Sandboxed Test Execution (Implemented, Opt-In) — Executing model-generated "
                "patches or command-line scripts directly on the host machine presents security "
                "vulnerabilities. To mitigate this risk, test_runner_node automatically validates "
                "code changes inside a disposable, secure E2B micro-VM when an E2B_API_KEY is "
                "present. These sandboxes boot in under a second and self-destruct upon loop "
                "completion, ensuring untrusted code never touches bare-metal storage "
                "(utils/sandbox.py).",
                "subs": [
                    ("Residual Limitation: ",
                     "If E2B is unconfigured, disabled, or fails, validation gracefully degrades "
                     "back to a host-level check on the local filesystem. Additionally, the system "
                     "currently evaluates syntax/AST validity rather than live behavioral test-suite "
                     "execution."),
                    ("Future Work (Strict-Isolation Mode): ",
                     "For enterprise production topologies, replace the graceful local filesystem "
                     "degradation with a rigid security policy: either enforce a hard-fail rule that "
                     "blocks execution entirely when E2B is unavailable, or trigger a local "
                     "restricted Docker container via the Docker SDK. This guarantees that "
                     "model-generated code remains strictly sandboxed under all infrastructure "
                     "conditions."),
                ],
            },
            {
                "main": "Episodic Auto-Reject Memory (Implemented, Opt-In) — When Mem0 is active, "
                "the defender node cross-references an organizational memory store to automatically "
                "dismiss finding types that a maintainer has manually rejected at least "
                "MEM0_AUTO_REJECT_THRESHOLD times on that specific repository (Section 3.8). The "
                "trade-off is a potential false-negative risk: a genuinely new bug matching a "
                "previously-dismissed pattern could be suppressed.",
                "subs": [
                    ("Mitigations & Future Work: ",
                     "Memory matches are isolated per-repository (preventing context leaks across "
                     "teams) and strictly threshold-gated. Future iterations will surface these "
                     "auto-dismissed items within a collapsed, auditable \"Suppressed by Memory\" "
                     "section in the Streamlit UI rather than filtering them out invisibly."),
                ],
            },
            {
                "main": "Automated Prompt-Regression Evaluation — The deterministic control plane "
                "(triage router + MCP server) now ships a LangSmith evaluation harness with "
                "code-based exact-match assertions and an offline $0 gate (Section 15). What "
                "remains future work is regression coverage for the non-deterministic LLM agent "
                "prompts (accuser/defender/compiler).",
                "subs": [
                    ("Future Work (CI/CD Prompt Validation): ",
                     "Introduce programmatic CI/CD evaluation using Promptfoo. Because incremental "
                     "modifications to the core accuser/defender prompts threaten behavioral "
                     "alignment, running automated test suites against a benchmark of ~50 known "
                     "codebase vulnerabilities prior to merging graph updates will safeguard token "
                     "efficiency and actively prevent precision/recall drift."),
                ],
            },
            {
                "main": "Structured-Output Endpoint Dependency — Extracting findings via LangChain's "
                "native with_structured_output(FinalReportSchema) eliminates fragile markdown "
                "parsing, but introduces a hard structural dependency on the chosen inference model. "
                "If a low-tier fallback model struggles to enforce native tool-calling or JSON "
                "schemas, the node degrades to an empty report to protect graph continuity rather "
                "than raising a fatal parsing exception.",
                "subs": [
                    ("Mitigation: ",
                     "When the optional LiteLLM proxy tier is active (Section 3.7), this limitation "
                     "is mitigated by automatic provider failover rules, allowing a schema-compliant "
                     "model (e.g., a Claude or OpenAI tier) to intercept the payload before the "
                     "empty-report degradation path is triggered."),
                ],
            },
        ],
    )

    doc.add_heading("17. Applicable References", level=1)
    doc.add_paragraph(
        "External frameworks, services, and standards this solution builds on (and "
        "the roadmap technologies named in Section 16)."
    )
    doc.add_heading("17.1 Core dependencies (shipped)", level=2)
    _table(
        doc,
        ["Technology", "Role in the solution", "Reference"],
        [
            ["LangGraph", "Stateful agent orchestration (StateGraph, cycles, defer barrier, interrupt, checkpointers)", "https://langchain-ai.github.io/langgraph/"],
            ["LangChain", "BaseChatModel clients + with_structured_output(FinalReportSchema)", "https://python.langchain.com/"],
            ["Model Context Protocol (MCP)", "Decoupled git clone + lazy file reads (Section 3.6)", "https://modelcontextprotocol.io/"],
            ["mcp / FastMCP", "stdio MCP server implementation", "https://github.com/modelcontextprotocol/python-sdk"],
            ["langchain-mcp-adapters", "Bridges MCP tools into the LangChain/LangGraph runtime", "https://github.com/langchain-ai/langchain-mcp-adapters"],
            ["Nebius AI Studio", "Managed, OpenAI-compatible model serving (all tiers)", "https://studio.nebius.com/"],
            ["LiteLLM", "Optional OpenAI-compatible proxy: cross-provider fallback + load-balancing (Section 3.7)", "https://docs.litellm.ai/"],
            ["Mem0 (mem0ai)", "Agentic memory layer for learned auto-reject preferences (Section 3.8)", "https://docs.mem0.ai/"],
            ["E2B (e2b-code-interpreter)", "Disposable micro-VM for off-host patch validation (Section 3.9)", "https://e2b.dev/docs"],
            ["Chroma", "Local vector store for self-hosted Mem0 OSS", "https://docs.trychroma.com/"],
            ["Streamlit", "Web UI, HITL curation panel, and memory-audit panel", "https://docs.streamlit.io/"],
            ["LangSmith", "Production tracing / telemetry of graph runs", "https://docs.smith.langchain.com/"],
            ["SQLAlchemy + SQLite", "Cross-run analytics ledger (write) and checkpointer backend", "https://docs.sqlalchemy.org/"],
            ["pandas", "Analytics read-back + trend aggregation", "https://pandas.pydata.org/docs/"],
            ["pytest", "Test suite (155 tests, incl. Streamlit AppTest UI flows)", "https://docs.pytest.org/"],
            ["python-docx / matplotlib", "Design-doc and architecture-diagram generators", "https://python-docx.readthedocs.io/"],
            ["uv", "Dependency + environment management", "https://docs.astral.sh/uv/"],
        ],
    )
    doc.add_heading("17.2 Roadmap references (future work, Section 16)", level=2)
    _table(
        doc,
        ["Technology", "Proposed role", "Reference"],
        [
            ["Tree-sitter", "Language-agnostic concrete-syntax-tree validation beyond Python", "https://tree-sitter.github.io/tree-sitter/"],
            ["PostgreSQL + langgraph PostgresSaver", "Distributed, multi-replica checkpointer tier", "https://langchain-ai.github.io/langgraph/how-tos/persistence_postgres/"],
            ["Docker SDK for Python", "Strict-isolation fallback when E2B is unavailable", "https://docker-py.readthedocs.io/"],
            ["ONNX Runtime", "Ultra-lightweight local Stage-2 triage classifier", "https://onnxruntime.ai/docs/"],
            ["scikit-learn", "Small Random Forest option for the two-tiered triage", "https://scikit-learn.org/stable/"],
            ["Qdrant", "Alternative vector store for MCP-driven local retrieval (RAG)", "https://qdrant.tech/documentation/"],
            ["Promptfoo", "CI/CD prompt-regression evaluation against a bug benchmark", "https://www.promptfoo.dev/docs/"],
        ],
    )

    _insert_static_toc(doc)  # built from the real headings, after the body
    doc.save(OUTPUT)
    print(f"Wrote {OUTPUT}")


if __name__ == "__main__":
    build()
