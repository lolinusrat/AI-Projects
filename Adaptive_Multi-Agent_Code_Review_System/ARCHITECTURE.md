# Architecture & Design — Adaptive Multi-Agent Code Review System

## 1. Overview

A language-agnostic, multi-agent system that reviews a public Git repository (or
a single subfolder of a monorepo) and produces a severity-ranked Markdown report,
gated by a human-in-the-loop (HITL) approval step. A zero-LLM **triage** node
profiles each repo and routes it to either a **heavy adversarial matrix** (an
accuser/defender debate plus parallel specialists, consolidated by a heavier
reasoning model) or a **light single-pass** review on a fast mini model. A
**self-correction loop** then auto-patches critical bugs and validates the result
syntactically, and a **SQLite analytics logger** records every run for
cross-run trends. A Streamlit UI drives the stateful LangGraph execution.

Repository ingestion is decoupled into a dedicated **Git/Filesystem MCP server**
(Model Context Protocol over stdio JSON-RPC). Rather than passing the whole
codebase into the graph as one monolithic string, `triage_node` clones the repo
into an **isolated sandbox** via the MCP `git_clone` tool and records a
`file_manifest`; every downstream node then **lazily reads** only the files it
needs through `read_file`. The full corpus never enters the checkpointed state —
only serializable handles (`workspace_path`, `file_manifest`) — and the live MCP
session is held on a worker thread, never serialized (see §3.6).

## 2. Design Goals

| Goal | How it's met |
|------|--------------|
| **Separation of concerns** | Specialist agents (accuser, defender, security, tests) + a consolidating compiler. |
| **Cost / latency optimization** | Zero-LLM triage routes simple repos to a single mini-model call. |
| **Adversarial precision** | The accuser over-reports; the defender cross-examines and drops false positives → higher-precision bug findings. |
| **Self-correction** | An auto-patch + syntax-validated retry loop (max 3) fixes critical bugs automatically. |
| **Cross-run analytics** | A SQLite logger records repo/language/severity counts per run for historical trends. |
| **Human oversight** | A static interrupt after logging; the user curates findings *individually* (keep/reject + per-finding notes) and the report is finalized only on confirmation. |
| **Statefulness** | Config-swappable checkpointer (`SqliteSaver` by default ↔ `MemorySaver`) + a per-session `thread_id` (UI). |
| **Provider flexibility** | LangChain `BaseChatModel` clients, tiered (sub / compiler / mini); swapping providers is a one-line change. |
| **Bounded cost / context** | Repo parsing caps file count, per-file size, and total bytes. |
| **Decoupled ingestion / context isolation** | A Git/Filesystem **MCP server** owns clone + file reads; the graph holds only `workspace_path` + `file_manifest`, loading file contents lazily on demand (§3.6). |
| **Input safety** | The reviewed repo is untrusted: source is wrapped in `<untrusted_source_code>` delimiters and every agent prompt carries an injection guard, so crafted code (comments/strings/embedded prompts) can't hijack the reviewer. The MCP server additionally confines every path to the sandbox (no `..`/symlink escape). |
| **Isolated patch validation** | Untrusted, model-generated patches are syntax-checked **off-host** in a disposable **E2B micro-VM** (opt-in via `E2B_API_KEY`) so they never execute on the host; degrades gracefully to the in-process check when unset (§3.9). |
| **Learning from human curation** | An optional **Mem0** memory layer records the maintainer's rejected findings per repo, so the defender auto-dismisses recurring false positives on later runs of the same repo (§3.8). |

## 3. Architecture

See **Figure 1** (in `DESIGN_DOCUMENT.docx`) for the visual schematic.

> **Shared state.** Every block in Figure 1 passes data through a single,
> unified `CodeReviewState` dictionary — there are no side channels. That state
> is tracked across the whole run by a **LangGraph checkpointer backend**
> (`SqliteSaver` by default for durable on-disk state, or `MemorySaver` via
> config), which is also what
> enables the interrupt/resume of the human-in-the-loop gate. The dashed envelope
> in Figure 1 marks this checkpointed shared state. Note that the **source corpus
> is deliberately *not* in that envelope** — only the `workspace_path` +
> `file_manifest` handles are checkpointed; file contents are pulled from the MCP
> sandbox on demand (§3.6), so the checkpoint stays small.

### Graph topology

```
  START
    └─> triage_node                 (zero-LLM complexity profile -> heavy | light)
          │  route_by_complexity
          │
          │ heavy ─(ATTEST INTERRUPT)→ accuser_node ─> defender_node ┐
          │        security_reviewer_node ──────────────────┼─> compiler_node  (defer=barrier)
          │        test_reviewer_node ──────────────────────┘          │
          │ light: quick_review_node ────────────────────────┤
          │                                                   ▼  route_to_patch
          │                                  files_to_correct? │
          │                                     patch ─> auto_patch_node ─> test_runner_node
          │                                                 ▲ retry (syntax bad, <3) │
          │                                                 └───────────────────────-┘
          │                          skip / done ─> db_logger_node ─(CURATE INTERRUPT)─┐
          │                                                                       ▼
          │                                          route_after_approval(approved_by_user)
          │                                               approved ─> finalize_node ─> END
          │                                               rejected ─> END (halt)
```

- **Triage / complexity router** — `triage_node` computes a cheap deterministic
  profile (no LLM); `route_by_complexity` routes **heavy** (composite score ≥ 8
  or a risk keyword) or **light**.
- **Adversarial debate (heavy)** — `accuser_node` aggressively over-reports raw
  bug claims; `defender_node` cross-examines them against the source and emits
  filtered `debated_bug_findings`. Runs alongside `security_reviewer_node` and
  `test_reviewer_node`.
- **Barrier fan-in** — `compiler_node` is declared `defer=True` so it waits for
  the (longer) accuser→defender chain **and** the parallel specialists before
  consolidating, rather than firing early on the shorter paths.
- **Light path** — `quick_review_node` makes one fast mini-model call producing
  the report directly. It stays a single call for clean code, but still enters
  the self-correction loop if that review surfaces Critical, file-specific bugs.
- **Self-correction loop** — on **either** path, if the report has Critical
  findings tied to specific files, `auto_patch_node` rewrites them and
  `test_runner_node` validates syntax — **off-host in a disposable E2B micro-VM
  when configured** (§3.9), else in-process; on failure it increments
  `correction_attempts` and cycles back (max 3). The patched code is appended to
  the report so the fix is visible.
- **Analytics + HITL** — `db_logger_node` writes a row to SQLite, then the graph
  **interrupts**. On resume, `route_after_approval` → `finalize_node` (approve) or
  `END` (reject).

### Module layout

```
app.py                # Streamlit UI: invoke (clone via MCP) -> display -> approve/reject
graph.py              # Nodes, prompts, cycles, StateGraph wiring, checkpointer, lazy loader
mcp_server.py         # Git/Filesystem MCP server (stdio): git_clone, list_directory, read_file
schema/state.py       # CodeReviewState (TypedDict)
config/settings.py    # nebius_sub_client, compiler_client, nebius_mini_client (+ optional LiteLLM proxy)
utils/mcp_client.py   # connect_mcp_server(workspace_path) — sync stdio MCP session
utils/repo.py         # language detection + caps (shared by MCP server); legacy clone_and_parse_repo
utils/complexity.py   # compute_complexity_profile (triage heuristic)
utils/analytics.py    # read-back of review_history -> trends dashboard (pandas)
utils/memory.py       # Mem0 agentic memory: record_rejections / recall_auto_reject_preferences
utils/memory_dashboard.py # Streamlit sidebar memory-audit panel (get_memories / delete_memory)
utils/sandbox.py      # optional E2B micro-VM: off-host syntax validation of patched files
litellm_config.yaml   # optional LiteLLM proxy: tier aliases, fallbacks, load-balancing
scripts/              # design-doc + architecture-diagram generators
tests/                # pytest suite (169 tests)
```

### Compute configuration (model tiers)

| Client | Model | Used by |
|--------|-------|---------|
| `nebius_sub_client` | `meta-llama/Llama-3.3-70B-Instruct` | accuser, security, tests |
| `compiler_client` | `deepseek-ai/DeepSeek-V4-Pro` (heavier reasoning tier) | defender, compiler, auto_patch |
| `nebius_mini_client` | `Qwen/Qwen3-30B-A3B-Instruct-2507` (fast MoE) | quick_review (light path) |

By default each client talks directly to Nebius (OpenAI-compatible). Setting
`LITELLM_PROXY_URL` routes every tier through a **LiteLLM proxy** instead —
adding cross-provider fallback and load-balancing with no change to `graph.py`
(see [Optional LiteLLM proxy routing](#optional-litellm-proxy-routing-fallback--load-balancing)).

### State schema (`CodeReviewState`)

| Field | Type | Written by |
|-------|------|-----------|
| `repo_url` | `Optional[str]` | caller (UI) — cloned via MCP + analytics |
| `workspace_path` | `str` | caller (UI) — isolated MCP sandbox dir |
| `file_manifest` | `List[str]` | `triage_node` — paths discovered post-clone |
| `loaded_files_cache` | `Dict[str, str]` | reserved lazy-read cache (loader returns content transiently) |
| `source_files` | `Dict[str, str]` | caller (UI) — **legacy/transitional** (pasted-code path only) |
| `target_language` | `str` | caller (UI) or inferred by `triage_node` from the manifest |
| `complexity_profile` | `Optional[Dict]` | `triage_node` |
| `route` | `Optional[str]` (`heavy`/`light`) | `triage_node` |
| `raw_bug_claims` | `Optional[str]` | `accuser_node` |
| `debated_bug_findings` | `Optional[str]` | `defender_node` |
| `security_findings` | `Optional[str]` | `security_reviewer_node` |
| `test_coverage_findings` | `Optional[str]` | `test_reviewer_node` |
| `files_to_correct` | `Dict[str, str]` | `compiler_node` / `quick_review_node` / `auto_patch_node` |
| `correction_attempts` | `int` | `test_runner_node` |
| `structured_findings` | `List[StructuredFinding]` | `compiler_node` / `quick_review_node` (structured output); curated by the UI |
| `final_report` | `Optional[str]` | `compiler_node` / `quick_review_node` / `test_runner_node` / `finalize_node` |
| `approved_by_user` | `bool` | caller (UI, via `update_state`) |

### 3.5 Multi-Agent Definitions & Design Patterns

**What is an "agent" here?** An *agent* is an LLM-backed node with a fixed
role/persona, its own system prompt, and a bounded task; it reasons over the
shared state and returns a result. Deterministic (no-LLM) nodes orchestrate,
verify, and persist. The agent roster (the purple nodes in Figure 1):

| Agent | Role / persona | Model tier |
|-------|----------------|-----------|
| `accuser` | hyper-critical auditor — maximize recall | `nebius_sub` |
| `defender` | original developer — cross-examine, drop false positives | `compiler` (reasoning) |
| `security_reviewer` | application-security specialist | `nebius_sub` |
| `test_reviewer` | test-coverage / testability specialist | `nebius_sub` |
| `compiler` | lead reviewer — consolidate into one report | `compiler` (reasoning) |
| `quick_review` | fast generalist (light path, single pass) | `nebius_mini` |
| `auto_patch` | coding agent — rewrite flagged files | `compiler` (reasoning) |

**Design patterns used:**

| Pattern | Where / how it's applied |
|---------|--------------------------|
| **Router / dynamic dispatch** | `triage_node` + `route_by_complexity` route heavy vs light by a deterministic score — a *zero-LLM router*. |
| **Orchestrator–Workers (fan-out / fan-in, map→reduce)** | the heavy path fans out to parallel specialist *workers*; `compiler_node` is the *aggregator* that reduces their outputs into one report. |
| **Multi-agent debate (generator–critic)** | `accuser` (generator, high recall) vs `defender` (critic, high precision) — an adversarial recall→precision pass. |
| **Reflection + tool-verified self-correction (generator–evaluator loop)** | `auto_patch` (generator) ↔ `test_runner` (deterministic *evaluator/verifier* via `ast`, **off-host in an E2B micro-VM when configured**), cycling until valid or `MAX_CORRECTION_ATTEMPTS`. |
| **Tool use / deterministic verification** | syntax checking, complexity scoring, diffing, and analytics are deterministic tools — agents *propose*, tools *verify*. |
| **Model cascade / tiered routing** | three model tiers (`nebius_sub` / `compiler` reasoning / `nebius_mini`) matched to task difficulty. |
| **Blackboard / shared state** | every node reads and writes a single `CodeReviewState` (LangGraph channels) — the shared blackboard, with disjoint keys to avoid write conflicts. |
| **Barrier synchronization** | `compiler_node` is declared `defer=True` so it waits for all heavy branches before reducing. |
| **Human-in-the-loop (HITL) gate** | a static interrupt + per-finding curation step before finalization. |

### 3.6 MCP Ingestion Layer (decoupled clone + lazy reads)

Repository access is brokered by a dedicated **Git/Filesystem MCP server**
(`mcp_server.py`) so the graph never holds the whole codebase as one string.

- **Server (`mcp_server.py`)** — a stdio JSON-RPC MCP server (FastMCP) exposing
  three sandbox-scoped tools: `git_clone(repo_url, branch?)` (shallow-clones into
  the sandbox, returns the discovered `file_manifest`), `list_directory(rel_path)`,
  and `read_file(rel_path)`. Every path resolves *inside* the sandbox root; `..`,
  absolute paths, and symlink escapes are rejected. The server reuses
  `LANG_BY_EXT` / `SKIP_DIRS` / `MAX_FILE_BYTES` from `utils/repo.py` so its notion
  of "a reviewable file" can't drift from the legacy parser. (Named `mcp_server.py`
  — not an `mcp/` package — to avoid shadowing the installed `mcp` SDK.)
- **Client (`utils/mcp_client.py`)** — `connect_mcp_server(workspace_path)` is a
  context manager that spawns the server over stdio on a **dedicated worker
  thread**, holds the session open for the `with` block, and tears it down on
  exit. It exposes a synchronous facade (`clone`, `list_dir`, `read`). The live
  session lives only on that thread — it is **never stored in state**, so the
  `SqliteSaver` checkpointer only ever serializes plain handles.
- **Loader (`_load_review_files` in `graph.py`)** — the single chokepoint every
  review node uses to obtain source. It serves the in-state `source_files` bridge
  when present (legacy/pasted path, zero I/O) and otherwise lazily reads the
  `file_manifest` (or a subset of paths) from the sandbox via MCP. Because all
  consumers funnel through it, ingestion strategy is swappable in one place.

**Checkpointer safety.** Triage clones and *transiently* reads contents to compute
the zero-LLM score, but on the MCP path it persists only `workspace_path` +
`file_manifest` — never the corpus. Downstream nodes re-read on demand. This keeps
each `SqliteSaver` superstep small and survives interrupt/resume (the sandbox
outlives the run until the UI cleans it up on reject / new review).

### 3.7 Optional LiteLLM proxy routing (fallback + load-balancing)

Each model tier is a LangChain `ChatOpenAI` client that, by default, points
directly at Nebius. Setting `LITELLM_PROXY_URL` routes every tier through a
**LiteLLM proxy** — itself OpenAI-compatible — with no change to `graph.py`: the
clients reference stable model aliases (`review-sub` / `review-compiler` /
`review-mini`) and the proxy ([`litellm_config.yaml`](litellm_config.yaml)) owns
the provider credentials, fallbacks, and load-balancing. `NEBIUS_API_KEY` becomes
optional in proxy mode (the proxy holds it). Both modes yield a `ChatOpenAI`
against an OpenAI-compatible endpoint, so the graph and the tests (which
monkeypatch the client objects) are unaffected.

- **Resolver** (`config/settings.py::_endpoint`) — direct mode returns the Nebius
  model id + base URL + key; proxy mode returns the alias + proxy URL + master
  key. The selection is the only branch; client construction is otherwise identical.
- **Cross-provider fallback** — `litellm_config.yaml` wires the reasoning tier
  (`review-compiler`) to fail over to Claude (`anthropic/claude-opus-4-8`), then
  to the Nebius sub model; the sub tier degrades to the mini model.
  `ANTHROPIC_API_KEY` must be in the proxy's environment to enable the Claude hop.
- **Load-balancing** — `simple-shuffle` across same-named deployments, with
  proxy-side `num_retries` + `request_timeout`; `LITELLM_MASTER_KEY` gates access.
- **Run** — `litellm --config litellm_config.yaml --port 4000`, then set
  `LITELLM_PROXY_URL` + `LITELLM_MASTER_KEY` in `.env`.

### 3.8 Agentic memory layer (Mem0 — learns from human curation)

A dedicated long-term memory layer ([Mem0](https://mem0.ai), `utils/memory.py`)
lets the system learn from the maintainer's HITL curation across runs of the same
repository. The motivating case: if a senior developer repeatedly rejects the
same kind of finding (e.g. a particular linter false positive) through the
dashboard, the reviewer should stop surfacing it — without bothering the human.

- **Write** (`finalize_node`) — after approval, `record_rejections(repo_url,
  rejected)` persists each human-rejected finding as a memory scoped to that repo
  (`user_id = repo`), stored as a raw event (`infer=False`) so repeat rejections
  are *counted*, not merged.
- **Read** (`defender_node`) — `recall_auto_reject_preferences(repo_url)` returns
  the finding types rejected at least `MEM0_AUTO_REJECT_THRESHOLD` times; the
  defender gets them as an authoritative auto-dismiss clause (system prompt) plus
  the preference list (data) and silently drops matching auditor flags. The
  threshold (e.g. 5) is what turns a one-off rejection into a learned preference.
- **Backends** — Mem0 Platform (hosted) via `MEM0_API_KEY`, or Mem0 OSS
  (`MEM0_ENABLED`) reusing the Nebius LLM + embedder with a local vector store.
  Opt-in and **graceful**: with no key/package it is a safe no-op, so the graph
  behaves exactly as before.
- **Scope** — memories are partitioned per repository, so a preference learned on
  one repo never leaks into another; the analytics ledger stays a separate,
  counts-only store.

### 3.9 Isolated patch validation (E2B sandbox — untrusted code never runs on the host)

The self-correction loop rewrites the reviewed code with model-generated patches
and then validates them. That validation — even a syntax/AST parse — is the one
place the pipeline acts on untrusted, machine-written code, so running it on the
host is a security risk. A dedicated isolation layer ([E2B](https://e2b.dev),
`utils/sandbox.py`) moves the check **off-host** into a disposable micro-VM, so a
malicious or malformed patch can never execute on the machine running the reviewer.

- **How it helps** — it closes the trust gap in the auto-patch loop: the
  accuser/defender review untrusted *source* (already injection-guarded), but
  `test_runner_node` is the first node to take model-*authored* code and act on it.
  Validating inside an ephemeral VM keeps even a crafted patch contained.
- **Flow** (`test_runner_node`) — when `E2B_API_KEY` is set,
  `validate_files(files, language)` spins up one disposable sandbox per loop
  iteration, parses each patched file inside the VM (`ast.parse` shipped as a
  string literal — *parsed, never executed*), returns a `{path: ok}` map, and kills
  the micro-VM immediately. The result is stored on `syntax_status` so
  `route_after_test` and the Self-Correction report reuse it (validated once per
  iteration, not once per reader).
- **Graceful degradation** — opt-in and fault-tolerant like the other layers:
  `validate_files` returns `None` (falling back to the in-process check) whenever
  E2B is disabled, the SDK is missing, the language is unsupported, or any sandbox
  error occurs. Validation must never break a review.
- **Bounds** — each sandbox is capped by `E2B_SANDBOX_TIMEOUT` (default 60s) and
  self-destructs on completion; precise AST validation is Python-only (other
  languages use the balanced-delimiter heuristic).

## 4. Data Flow

1. **Input** — user enters a repo URL; the UI creates an isolated `workspace_path`
   sandbox and seeds `CodeReviewState` with `repo_url` + `workspace_path` (no
   pre-clone). Subfolder `/tree/<branch>/<subdir>` URLs are still supported.
2. **Invoke** — UI calls `graph.invoke(initial, build_run_config(thread_id, repo_url))`.
   `triage_node` clones via the MCP `git_clone` tool into the sandbox, records the
   `file_manifest`, and infers `target_language` from it.
3. **Triage** — `triage_node` scores the (transiently read) files and sets `route`.
4. **Review** — *heavy:* accuser → defender debate + security/tests, consolidated
   by `compiler_node`. *light:* one `quick_review_node` call.
5. **Self-correction** — if files are designated, `auto_patch_node` ↔
   `test_runner_node` loop until syntax passes or 3 attempts are spent.
6. **Analytics** — `db_logger_node` appends a row to the SQLite history DB; the
   graph interrupts.
7. **HITL** — UI shows a per-finding curation panel (keep/reject + notes);
   confirm → write curated findings → resume → `finalize_node` re-compiles from
   accepted findings → export; reject → halt + cleanup.

## 5. Complexity-Based Router (Triage)

`compute_complexity_profile` turns the parsed files into deterministic metrics
(no LLM). A single risk-keyword hit, or large/import-heavy code, forces heavy.

| Metric | Description |
|--------|-------------|
| `total_loc` | Non-blank lines of code across all files. |
| `risk_hits` | Security keywords (password, eval, exec, subprocess, pickle, inline SQL, …). |
| `api_imports` | External/network/DB imports (requests, boto3, sqlalchemy, sockets, …). |
| `file_count` | Number of reviewed files. |
| `score` | Composite: `risk_hits*3 + api_imports*2 + loc/200 + files/5`. |
| `route` | heavy if any risk hit OR loc>800 OR files>15 OR api_imports≥3 OR score≥8; else light. |

The profile is fully explainable: it also returns `score_breakdown` (per-category
points), `triggers` (the human-readable reasons heavy was chosen), and
`matched_risk_keywords`. API-import and risk-keyword detection are
**language-agnostic** (Python, JS/TS, Go, Java, shell). The UI surfaces the
triggers in the route caption. The full pipeline has been validated end-to-end
on both a Python project and a Java (Spring Boot) service — same code, no
language-specific configuration.

## 6. Adversarial Debate Cycle (heavy path)

This is a **sequential debate (reflection), not a parallel review**: the accuser
runs first and the defender runs on its output, *then* the result fans into the
compiler alongside the security/test specialists. In Figure 1 the
accuser→defender pair sits inside the heavy-path block for that reason.

- **`accuser_node`** (`nebius_sub_client`) — a hyper-critical auditor that
  over-reports every plausible logical error and structural anti-pattern into
  `raw_bug_claims`. Recall is favored over precision.
- **`defender_node`** (`compiler_client`) — is handed the accuser's
  `raw_bug_claims` **and** the source, and **evaluates each specific claim**:
  playing the original developer, it cross-examines that flag against the actual
  code, dismisses the false positives, and keeps/sharpens the genuine ones into
  `debated_bug_findings`. It only judges the accuser's claims — it does not
  re-scan for new issues. It also consults the agentic memory layer (§3.8):
  finding types the maintainer has repeatedly rejected on this repo are
  auto-dismissed without reaching the human.

This recall-then-precision split surfaces more real bugs while filtering noise
before consolidation.

## 7. Self-Correction Loop

- **`route_to_patch`** — enters the loop only if `compiler_node` designated
  `files_to_correct` (Critical findings referencing specific files).
- **`auto_patch_node`** (`compiler_client`) — rewrites each designated file with
  fixes applied; strips Markdown code fences from the model output.
- **`test_runner_node`** — validates each patched file: Python via `ast.parse`,
  other languages via a balanced-delimiter heuristic. On failure it increments
  `correction_attempts` and `route_after_test` cycles back to `auto_patch_node`;
  it stops at success or `MAX_CORRECTION_ATTEMPTS = 3`, appending an
  "Auto-Patch Results" section to the report.

## 8. Historical Analytics DB

**Function.** The history file (`code_review_history.db`) is the system's
**cross-run memory**: a compact, append-only ledger that records one row of
metadata per completed review. It is the *only* state that persists *between*
reviews — distinct from the per-run report (a single review's output) and the
LangGraph checkpointer (mid-run state for HITL resume). Its purpose is
longitudinal observability: tracking how many criticals/warnings a repo accrues
over time, which languages and routes are exercised, and how review volume
trends — without re-running or re-reading past reviews. It deliberately stores
**only severity counts and metadata, never source code or finding text**, so the
ledger stays tiny and carries no sensitive payload.

`db_logger_node` connects via SQLAlchemy to a local SQLite DB
(`ANALYTICS_DB_URL`, default `sqlite:///code_review_history.db`) using
`connect_args={"check_same_thread": False}`, creates the table if absent, and
inserts one row per run. It is the single chokepoint both paths pass through
before the HITL interrupt, so every review is logged exactly once. Writes are
best-effort (wrapped in try/except) so analytics never break a review.

```
review_history(id, repo_url, target_language, route, created_at,
               critical_count, warning_count)
```

Severity counts are parsed from the final report. **Both sides are implemented:**
`db_logger_node` appends a row per run (write side), and the Streamlit UI reads the
ledger back via `utils/analytics.py` to render a **Cross-Run Analytics & Trends**
dashboard — headline metrics (total runs, cumulative criticals/warnings, distinct
repos), a findings-over-time line chart, and runs-by-language / heavy-vs-light bar
charts. Reads are best-effort: a missing DB/table degrades to an empty-state
caption rather than raising.

## 9. Human-in-the-Loop Mechanism

There are **two static interrupts**, both surfaced *during* the active control flow
— a cost gate before the expensive path, and a curation gate before finalization.

### 9.1 Heavy-path attestation gate (`interrupt_before=HEAVY_PATH_GATE`)

The graph interrupts **before** the Heavy fan-out (`accuser` / `security` / `test`) —
right after `triage_node`, before the ~70–80×-cost adversarial matrix runs. The Light
path (`quick_review_node`) is **not** gated. On the pause the UI surfaces the exact
zero-LLM triage metrics that drove the escalation — the four raw signals (LOC, files,
risk-keyword hits, external API imports), the transparent weighted **score breakdown
vs. the Heavy cutoff** (`HEAVY_SCORE`), and the explicit triggers + matched risk
keywords — alongside an **Attest & Run Heavy Review** button. Only on attestation does
`invoke(None, config)` resume and execute the matrix; **Reject** clears the session.
This is the fix for "human can only approve after draft": the cost gate now runs
*during* the control flow, before any spend on the Heavy path.

Two resume handlers back the gate (in `graph.py`): **`handle_heavy_attestation`** (Path
A — resume as-is, run the matrix) and **`handle_override_to_light`** (Path B — re-route
to the Light path and skip the matrix, saving the ~70–80× cost). Path B is *not* a plain
state mutation: by the pause the `route_by_complexity` conditional edge has already
fired, so the handler writes `route="light"` with `update_state(..., as_node="triage_node")`
to re-evaluate the branch (without re-cloning), then resumes.

The composite-score cutoff is **dynamic**: `triage_node` reads a per-run
`configurable.heavy_cutoff` (or the `HEAVY_SCORE_CUTOFF` env), defaulting to
`HEAVY_SCORE` (8); the resolved cutoff is recorded on the profile (`heavy_score`) and a
UI control exposes it. So a reviewer can tune routing eagerness per run without code
changes — recall is the threshold's job, cost is the gate's.

### 9.2 Post-draft curation gate (`interrupt_after=["db_logger_node"]`)

The curation gate uses **per-finding curation** rather than a single yes/no:

1. `compiler_node` / `quick_review_node` call the model via
   `with_structured_output(FinalReportSchema)`, so findings come back as native
   JSON (no markdown parsing) and are mapped into `structured_findings` (a
   `List[StructuredFinding]`: `id`, `severity`, `title`, `file_path`,
   `description`, `remediation`, `approved=True`, `approver_note=""`).
2. `graph.invoke(initial, config)` returns when the interrupt fires; the draft
   report and the structured findings are on the checkpointed state.
3. The UI renders a **curation panel**: each finding in a bordered container with
   a **Keep Finding** checkbox and an **Approver Note** text box.
4. **Confirm:** the UI writes the curated list back —
   `update_state({"structured_findings": curated, "approved_by_user": True})` —
   then `invoke(None, config)` resumes. `finalize_node` re-compiles `final_report`
   as a **full curation record**: a header tally (`N kept, M rejected of T`), the
   accepted findings (each `approver_note` rendered as a `> 💬 Approver Note`
   blockquote), then a **`## 🚫 Rejected by reviewer`** section listing each
   deselected finding with its note — so the export documents *what was decided*,
   not just the accepted set. The orthogonal Self-Correction block is preserved.
   The UI exports the report **and** the patches
   (`CODE_REVIEW_PATCHED_<id>/` + a `git apply`-able `CODE_REVIEW_PATCHES_<id>.diff`).
5. **Reject:** the UI resets `session_state` and wipes the cloned repo + patch
   artifacts.

> `StructuredFinding` and the `new_finding()` factory (which applies the
> `approved=True` / `approver_note=""` defaults) live in `schema/state.py`,
> alongside the Pydantic `FinalReportSchema` / `FindingSchema` bound to the model.
> Findings arrive as typed JSON — there is no fragile markdown parsing to fail; if
> the endpoint can't satisfy structured output the node degrades to an empty report
> and `finalize_node` falls back to the prior report.

### 9.3 Remediation & Deployment Workflow (non-invasive by design)

The system is **advisory**: it emits artifacts and **never writes to, commits to,
or pushes to the reviewed repository**. This preserves workspace trust and leaves
the developer in full control of their own Git history. On approval the UI exports
three artifacts (the first two also as one-click downloads):

| Artifact | Name | Role |
|---|---|---|
| Curated report | `CODE_REVIEW_FINDINGS_<id>.md` | Reviewer-approved, severity-ranked findings — the audit trail / PR description source. |
| Unified diff | `CODE_REVIEW_PATCHES_<id>.diff` | Auto-patch fixes for critical bugs, in `git apply` format (`a/<path>` → `b/<path>`). |
| Patched sources | `CODE_REVIEW_PATCHED_<id>/` | Full patched file contents at their original paths — a fallback if the diff won't apply cleanly. |

Paths are relative to the **repository root**; for a `/tree/<branch>/<subdir>`
review they include the subfolder prefix, so the diff is applied from the repo
root (not from inside the subfolder).

The engineering team then drives the fix through their **own** workflow — the
review system is not in the path:

1. **Branch** off `main` in their own clone (the tool never had write access).
2. **Dry-run** `git apply --check CODE_REVIEW_PATCHES.diff`; on drift, fall back to
   `--3way` or the `CODE_REVIEW_PATCHED_<id>/` files.
3. **Apply** `git apply CODE_REVIEW_PATCHES.diff`.
4. **Review every hunk** against the findings report (patches are LLM-generated)
   and handle any non-patched findings manually.
5. **Build & test** with the project's real gates (the in-loop `test_runner_node`
   is only a syntax-level check, not the full suite).
6. **Commit** referencing the report, **open a PR**, and paste the curated
   findings into the description.
7. **Deploy** through the normal pipeline: human PR approval → CI → merge → CD.

This yields two distinct human gates — in-app finding curation, then PR review —
with a plain diff + Markdown handoff that needs no proprietary integration. See
[REMEDIATION_WORKFLOW.md](REMEDIATION_WORKFLOW.md) for the full step-by-step with
commands.

## 10. Tech Stack

| Layer | Choice |
|-------|--------|
| Orchestration | **LangGraph** (`StateGraph`, conditional + cyclic edges, `defer` barrier, `interrupt_after`; `SqliteSaver` / `MemorySaver` via config) |
| LLM abstraction | **LangChain** (`BaseChatModel`) |
| Sub-agent model | **Nebius** `meta-llama/Llama-3.3-70B-Instruct` |
| Reasoning tier (defense/compile/patch) | **Nebius** `deepseek-ai/DeepSeek-V4-Pro` |
| Mini model (light path) | **Nebius** `Qwen/Qwen3-30B-A3B-Instruct-2507` |
| Optional model routing | **LiteLLM proxy** (OpenAI-compatible) for cross-provider fallback + load-balancing; opt-in via `LITELLM_PROXY_URL`, configured in `litellm_config.yaml` |
| Agentic memory | **Mem0** (`mem0ai`) — long-term, per-repo curation memory; hosted (`MEM0_API_KEY`) or OSS on Nebius. Opt-in, graceful no-op when unset (§3.8) |
| Isolated execution | **E2B** (`e2b-code-interpreter`) — disposable micro-VM for off-host patch syntax validation; opt-in via `E2B_API_KEY`, graceful local fallback when unset (§3.9) |
| Analytics | **SQLAlchemy** + **SQLite** (write); **pandas** + Streamlit charts (read-back trends) |
| UI | **Streamlit** |
| Repo ingestion | **Model Context Protocol** — `mcp` SDK (FastMCP, stdio) + `langchain-mcp-adapters`; server wraps **git** shallow clone + stdlib `os.walk` |
| Config | **python-dotenv** |
| Packaging / env | **uv** + `pyproject.toml` |
| Tests / tooling | **pytest**, **matplotlib** (diagram), **python-docx** (design doc) |

## 11. Performance Characteristics

- **Zero-LLM stages** — `triage_node` and `db_logger_node` make no model calls.
- **LLM calls per analysis** — *light:* **1** (quick_review) for clean code, plus
  the self-correction loop only when Critical bugs are found. *heavy:* **5**
  (accuser + defender + security + tests + compiler). On either path the loop
  adds up to `3 × (designated files)` patch calls.
- **Correct fan-in** — `compiler_node`'s `defer=True` barrier prevents premature
  consolidation when the accuser→defender path is longer than the specialists.
- **Adversarial trade-off** — the debate adds one call (defender) to raise bug
  precision; the loop adds calls only when Critical, file-specific bugs exist.
- **Token + byte bounds** — `utils/repo.py` enforces `MAX_FILES=80`,
  `MAX_FILE_BYTES=80_000`, `MAX_TOTAL_BYTES=400_000`, and
  `MAX_TOTAL_TOKENS=120_000` (conservative ~4 chars/token estimate). A file is
  included only if it fits within **every** remaining budget; overflow skips the
  file and keeps scanning, so the payload never exceeds any cap.
- **Checkpointing** — config-swappable via `CHECKPOINTER_BACKEND`: `SqliteSaver`
  (default, durable, file-local at `CHECKPOINT_DB_PATH`; survives restarts) or
  `MemorySaver` (in-process RAM; survives Streamlit reruns, not restarts).

## 12. Memory Considerations

This is a **short-lived, single-review** workload — there is no long-term or
conversational agent memory. Memory is managed at several levels:

| Concern | Approach |
|---------|----------|
| **Working memory (one run)** | A single shared `CodeReviewState` dict (the blackboard) holds everything passed between nodes. Nodes write **disjoint keys**, so the parallel fan-out merges without copies or write conflicts — only the slices actually needed are kept. |
| **Checkpointer memory** | The default `SqliteSaver` keeps each thread's state on **disk** (durable, low RAM, survives restarts, and live sessions don't accumulate in one heap). `MemorySaver` is the opt-out: state in **process RAM** (fast but ephemeral, lost on restart, *all* sessions share one heap) — a durability-vs-speed switch via `CHECKPOINTER_BACKEND`. |
| **Model context memory (token budget)** | The reviewed repo is the dominant memory cost. The MCP server caps each `read_file` at `MAX_FILE_BYTES`, and the legacy parser caps `MAX_FILES=80` / `MAX_TOTAL_BYTES=400K` / `MAX_TOTAL_TOKENS=120K`. Crucially the corpus is **not** carried in checkpointed state — nodes read files lazily via MCP — so the per-superstep state stays small. The compiler then consolidates *findings strings*, not raw files, keeping downstream prompts small. |
| **Bounded loops** | The self-correction loop is capped at `MAX_CORRECTION_ATTEMPTS = 3` (tracked by `correction_attempts`), so state can't grow unbounded through retries. |
| **Cross-run memory (curation, not conversation)** | No per-message chat history. Two compact persistent stores: the **SQLite analytics DB** (one counts row per run, for trends) and an optional **Mem0 agentic-memory layer** (§3.8) recording the human's rejected findings per repo so the defender auto-dismisses recurring false positives. Memory is opt-in and degrades to a no-op when unconfigured. |
| **Per-session isolation** | Each browser session gets its own `thread_id` and state; Streamlit `session_state` holds only the current report/findings and is reset on a new review, so UI memory stays bounded. |

**Scaling note:** the default `SqliteSaver` already bounds heap growth by keeping
session state on disk; high-concurrency or long-running deployments should keep it
(or move to a shared external store) rather than the in-RAM `MemorySaver`, which
holds every live session in one process's heap.

## 13. Configuration

Environment (via `.env`, see `.env.example`):

| Variable | Required | Default / Effect |
|----------|----------|------------------|
| `NEBIUS_API_KEY` | ✅ | — |
| `NEBIUS_BASE_URL` | optional | `https://api.studio.nebius.com/v1/` |
| `NEBIUS_MODEL` | optional | `meta-llama/Llama-3.3-70B-Instruct` (sub-agents) |
| `COMPILER_MODEL` | optional | `deepseek-ai/DeepSeek-V4-Pro` (reasoning tier) |
| `NEBIUS_MINI_MODEL` | optional | `Qwen/Qwen3-30B-A3B-Instruct-2507` (light path) |
| `HEAVY_SCORE_CUTOFF` | optional | composite-score cutoff for Heavy routing; default `HEAVY_SCORE` (8). Per-run override via `configurable.heavy_cutoff` |
| `ANALYTICS_DB_URL` | optional | `sqlite:///code_review_history.db` |
| `CHECKPOINTER_BACKEND` | optional | `sqlite` (default) or `memory` |
| `CHECKPOINT_DB_PATH` | optional | `checkpoints.sqlite` (used when backend is `sqlite`) |
| `ANTHROPIC_API_KEY` | optional | unset → `claude_client = None`; required in the proxy env for the Claude fallback |
| `CLAUDE_MODEL` | optional | `claude-opus-4-8` |
| `LITELLM_PROXY_URL` | optional | unset → direct Nebius; set → route all tiers through a LiteLLM proxy |
| `LITELLM_MASTER_KEY` | optional | proxy auth key (proxy mode; matches `litellm_config.yaml`) |
| `LITELLM_SUB_MODEL` / `_COMPILER_MODEL` / `_MINI_MODEL` | optional | proxy aliases (`review-sub` / `review-compiler` / `review-mini`) |
| `MCP_STARTUP_TIMEOUT` | optional | `30` (seconds to wait for MCP server readiness) |
| `MCP_STARTUP_ATTEMPTS` | optional | `2` (MCP server spawn attempts before failing) |
| `SANDBOX_MAX_AGE_HOURS` | optional | `24` (prune `.tmp_repos` sandboxes older than this on startup) |
| `E2B_API_KEY` | optional | unset → patch validation runs in-process; set → validate in a disposable E2B micro-VM |
| `E2B_SANDBOX_TIMEOUT` | optional | `60` (max seconds a validation sandbox may live before auto-kill) |
| `MEM0_API_KEY` | optional | unset → memory disabled; set → Mem0 Platform (hosted) agentic memory |
| `MEM0_ENABLED` | optional | `true` → self-hosted Mem0 OSS on Nebius (when `MEM0_API_KEY` is unset) |
| `MEM0_AUTO_REJECT_THRESHOLD` | optional | `3` (repeat rejections before the defender auto-dismisses a finding type) |

## 14. Testing

`pytest` suite under `tests/` (169 tests):

- `test_repo.py` — URL parsing, language detection, and `clone_and_parse_repo`
  with a mocked `git clone` (skip dirs, size caps, binary skip, subfolder
  scoping, error paths).
- `test_complexity.py` — the triage heuristic (risk keywords, inline SQL, large
  LOC, many imports, blank-line handling, empty input).
- `test_mcp.py` — the MCP ingestion layer over a real `file://` clone: the
  server's `_safe_path` containment guard (in-sandbox allowed, `..`/abs/symlink
  escapes rejected), the sync client lifecycle (clone → manifest, lazy read,
  re-usable then torn-down session), the `_load_review_files` chokepoint
  (bridge / lazy-full / lazy-subset / missing-skip), and the triage MCP-path
  invariant that the corpus is **not** persisted to state.
- `test_analytics.py` — the `review_history` read-back: typed load, summary
  metrics, per-language / per-route aggregation, findings-over-time ordering,
  and empty/missing-DB/no-table degradation.
- `test_app_ui.py` — the Streamlit UI flow via `AppTest` (graph singleton patched,
  no LLM/clone): initial render, the analytics dashboard reading a seeded ledger,
  the run → draft → curate → approve path, the empty-repo error branch, and the
  startup pruning of stale clone sandboxes.
- `test_memory.py` — the Mem0 agentic-memory wrapper over a fake client (no
  network): the rejection-count threshold for recall, per-repo scoping, graceful
  no-op when disabled, raw-event recording, and the hosted-vs-OSS get_all fallback.
- `test_sandbox.py` — the E2B sandbox wrapper over a fake `Sandbox` (no network):
  off-host validation of valid vs broken patches, per-path results, micro-VM
  teardown, and the graceful `None` fallback when E2B is disabled, the SDK is
  missing, or the VM errors.
- `test_graph.py` — helpers (severity counts, file designation, syntax check,
  code-fence extraction), triage/router, the adversarial debate nodes, the
  light path, the compiler, the self-correction loop (patch / validate / retry /
  exhaust), the SQLite logger (writes a row to a temp DB), HITL routing, and full
  heavy- and light-path integration over a real compiled graph with mocked
  clients.
- `test_triage_eval.py` — the offline eval gate for the zero-LLM triage router:
  exact-match routing accuracy (≥98%), sub-50 ms p95 decision latency, and $0.00
  token cost (asserts the router invokes no LLM client).

Run: `uv run pytest`

## 15. Evaluation & Observability

The zero-LLM control plane — the **Triage Router** (§5) and the **MCP Ingestion
Server** (§3.6) — is evaluated deterministically against versioned golden datasets,
with full LangSmith tracing of every run.

### Golden datasets

`evals/Golden_dataset/` holds 80 labeled cases: `triage_router_dataset.csv` (50
LIGHT/HEAVY routing cases) and `mcp_server_dataset.csv` (30 sandbox-boundary cases —
path traversal, symlink escape, byte/file caps). `upload_datasets.py` pushes them to
LangSmith as idempotent key-value datasets (`test_id` carried in the inputs so each
case is identifiable in the experiment grid).

### Code-based evaluators (no LLM-as-judge)

Because both layers are deterministic, `run_evals.py` scores them with **exact-match**
evaluators — `evaluate_routing_match` and `evaluate_mcp_action_match` — via LangSmith
`evaluate()`. The triage target reuses the production decision core
(`route_from_metrics`); the MCP target is a deterministic sandbox-boundary simulator
over the same caps (`MAX_FILES`, `MAX_FILE_BYTES`, `MAX_TOTAL_BYTES`).

| Metric | Mechanism | Pass bar |
|--------|-----------|----------|
| Tool Selection Accuracy | exact-match route/action vs. golden label | ≥ 98% |
| Guardrail Compliance | risk-keyword → HEAVY; `..`/symlink rejected; caps enforced | 100% |
| p95 Routing Latency | `perf_counter` around `compute_complexity_profile` | < 50 ms |
| Cost / Token Usage | LangSmith trace roll-up + registered price map | routing $0.00 |

An offline `$0` gate — `tests/test_triage_eval.py` — scores a seeded generated golden
set and asserts ≥98% accuracy, sub-50 ms latency, and zero token cost.
`python -m evals.prototype_levers` prototypes threshold changes across both golden
sets before any production edit.

### Tracing & cost telemetry

LLM calls auto-trace to LangSmith (the nodes thread a `RunnableConfig`). Non-LLM
**tool use** is traced via `utils/tracing.py` as `tool` spans — `mcp.git_clone` /
`mcp.read_file` / `mcp.list_directory`, `e2b.validate_files`, and
`sqlite.write_review_history` — so each run is a genuinely end-to-end trace.
`scripts/register_model_prices.py` registers the Nebius model prices in the LangSmith
price map so USD cost populates (auto-runs on app startup when tracing is enabled);
`scripts/verify_tracing.py` confirms an end-to-end trace and
`scripts/measure_review_costs.py` captures real heavy-vs-light token/latency.

The baseline → optimized cycle (triage routing **96% → 98%**, MCP **100%**, plus the
Heavy-path attestation gate) is detailed in `DAY3_FAILURE_ANALYSIS.md` and
`DAY4_OPTIMIZATION_REPORT.md`.

## 16. Limitations & Future Work

- **Cross-Language Syntax Precision** — Validation is precise only for Python using
  the native `ast` library; other languages degrade to a balanced-delimiter heuristic
  (verifying structural bracket balance rather than a full semantic parse). The
  practical consequence: a Java, JavaScript, or Go auto-patch containing balanced
  braces but an inherent language-specific syntax error (e.g., a missing semicolon or
  an invalid type declaration) can pass the heuristic check and exit the
  self-correction loop reported as valid.
  - **Future Work (Tree-sitter Integration):** Adopt Tree-sitter — a fast,
    language-agnostic parsing library with native C bindings — to construct concrete
    syntax trees for polyglot codebases (Java, JS/TS, Go, Rust). This transitions the
    self-healing verification loop from structural sanity checking to strict,
    compile-ready semantic validation without requiring heavy, language-specific
    runtimes installed inside the local execution environment.
- **Checkpointer Durability** — State persistence defaults to a file-local
  `SqliteSaver` instance (durable across process restarts), with an option to
  configure `CHECKPOINTER_BACKEND=memory` for an ephemeral, in-process saver. Neither
  configuration supports a shared, multi-replica distributed topology, binding the
  SQLite state to a single host's disk.
  - **Future Work (Distributed State Clustering):** Transition the checkpointer layer
    from a single-host `SqliteSaver` instance to a centralized **PostgreSQL**
    checkpointer tier (`PostgresSaver`) to unlock horizontally scalable, highly
    available, and multi-replica enterprise deployments.
- **Analytics Writes are Best-Effort** — To maximize execution velocity, the
  `db_logger_node` treats telemetry and analytics writes as non-blocking operations.
  Any analytical database write failure is trapped and logged rather than being raised
  as an exception, ensuring that backend infrastructure glitches never compromise an
  active graph run.
- **Triage Heuristic Over-Routing** *(Mitigated via Attestation Gate)* — The zero-LLM
  triage gate relies on a deterministic structural formula:
  `(risk_hits * 3) + (api_imports * 2) + (LOC / 200) + (files / 5)`. During our initial
  baseline testing, this raw linear accumulation escalated some moderate multi-file
  codebases (e.g. `TR-HP-10`) to the Heavy path on score alone.
  - **Day 4 Resolution (gate, not threshold detuning):** We trialled raising
    `HEAVY_SCORE` 8→10 (which reaches 100% on the golden set) but **did not adopt it** —
    detuning the threshold trades away *recall*, and for a review tool *under*-review
    is the worse failure. Instead we kept the eager `HEAVY_SCORE = 8` (recall) and added
    a human **attestation interrupt** before the Heavy fan-out (§9.1) that surfaces the
    escalation metrics and gates the spend (cost control). Over-escalation is now cheap
    to decline; triage sits at a deliberate **98%** (see §15 Evaluation).
  - **Residual Limitation & Priority 1 Future Work (Two-Tiered Triage):** The underlying
    linear-aggregation vulnerability still exists for unmodeled extreme file layouts. To
    completely resolve this structurally, our primary roadmap item remains a Two-Tiered
    Triage layer: using the zero-LLM formula as a Stage-1 gate, then deferring
    ambiguous-threshold traffic to an ultra-lightweight, local structural classifier
    (e.g., an ONNX-runtime cross-encoder) to preserve sub-5 ms routing at zero API cost.
- **Context Window Ingestion Density (No RAG)** — Repository ingestion is decoupled
  via the Model Context Protocol (MCP) server to keep the global corpus out of the
  serialized state memory. However, downstream review agents still ingest the entirety
  of their assigned files directly in-prompt. There is currently no mid-tier semantic
  chunk retrieval layer.
  - **Future Work (MCP-Driven Local Vector Search):** Leverage the open-standard MCP
    server architecture to host an in-memory vector storage layer (e.g., Chroma or
    Qdrant). Modifying the internal `_load_review_files` node to execute local
    token-chunking and semantic embedding retrieval allows the graph to inject only
    highly relevant code snippets, helper functions, and local interfaces surrounding
    the targeted bug area. This will drive token optimization further into the 90%+
    range for large-scale enterprise repositories.
- **Sandboxed Test Execution** *(Implemented, Opt-In)* — Executing model-generated
  patches or command-line scripts directly on the host machine presents security
  vulnerabilities. To mitigate this risk, `test_runner_node` automatically validates
  code changes inside a disposable, secure E2B micro-VM when an `E2B_API_KEY` is
  present. These sandboxes boot in under a second and self-destruct upon loop
  completion, ensuring untrusted code never touches bare-metal storage
  (`utils/sandbox.py`).
  - **Residual Limitation:** If E2B is unconfigured, disabled, or fails, validation
    gracefully degrades back to a host-level check on the local filesystem.
    Additionally, the system currently evaluates syntax/AST validity rather than live
    behavioral test-suite execution.
  - **Future Work (Strict-Isolation Mode):** For enterprise production topologies,
    replace the graceful local filesystem degradation with a rigid security policy:
    either enforce a hard-fail rule that blocks execution entirely when E2B is
    unavailable, or trigger a local restricted **Docker** container via the Docker SDK.
    This guarantees that model-generated code remains strictly sandboxed under all
    infrastructure conditions.
- **Episodic Auto-Reject Memory** *(Implemented, Opt-In)* — When Mem0 is active, the
  `defender_node` cross-references an organizational memory store to automatically
  dismiss finding types that a maintainer has manually rejected at least
  `MEM0_AUTO_REJECT_THRESHOLD` times on that specific repository (§3.8). The trade-off
  is a potential false-negative risk: a genuinely new bug matching a
  previously-dismissed pattern could be suppressed.
  - **Mitigations & Future Work:** Memory matches are isolated per-repository
    (preventing context leaks across teams) and strictly threshold-gated. Future
    iterations will surface these auto-dismissed items within a collapsed, auditable
    "Suppressed by Memory" section in the Streamlit UI rather than filtering them out
    invisibly.
- **Automated Prompt-Regression Evaluation** — The deterministic control plane (triage
  router + MCP server) now ships a LangSmith evaluation harness with code-based
  exact-match assertions and an offline `$0` gate (§15). What remains future work is
  regression coverage for the **non-deterministic LLM agent prompts**
  (accuser/defender/compiler).
  - **Future Work (CI/CD Prompt Validation):** Introduce programmatic CI/CD evaluation
    using Promptfoo. Because incremental modifications to the core accuser/defender
    prompts threaten behavioral alignment, running automated test suites against a
    benchmark of ~50 known codebase vulnerabilities prior to merging graph updates will
    safeguard token efficiency and actively prevent precision/recall drift.
- **Structured-Output Endpoint Dependency** — Extracting findings via LangChain's
  native `with_structured_output(FinalReportSchema)` eliminates fragile markdown
  parsing, but introduces a hard structural dependency on the chosen inference model.
  If a low-tier fallback model struggles to enforce native tool-calling or JSON
  schemas, the node degrades to an empty report to protect graph continuity rather than
  raising a fatal parsing exception.
  - **Mitigation:** When the optional LiteLLM proxy tier is active (§3.7), this
    limitation is mitigated by automatic provider failover rules, allowing a
    schema-compliant model (e.g., a Claude or OpenAI tier) to intercept the payload
    before the empty-report degradation path is triggered.

## 17. Applicable References

External frameworks, services, and standards this solution builds on (and the
roadmap technologies named in §16).

### Core dependencies (shipped)

| Technology | Role in the solution | Reference |
|------------|----------------------|-----------|
| LangGraph | Stateful agent orchestration (StateGraph, cycles, defer barrier, interrupt, checkpointers) | https://langchain-ai.github.io/langgraph/ |
| LangChain | `BaseChatModel` clients + `with_structured_output(FinalReportSchema)` | https://python.langchain.com/ |
| Model Context Protocol (MCP) | Decoupled git clone + lazy file reads (§3.6) | https://modelcontextprotocol.io/ |
| mcp / FastMCP | stdio MCP server implementation | https://github.com/modelcontextprotocol/python-sdk |
| langchain-mcp-adapters | Bridges MCP tools into the LangChain/LangGraph runtime | https://github.com/langchain-ai/langchain-mcp-adapters |
| Nebius AI Studio | Managed, OpenAI-compatible model serving (all tiers) | https://studio.nebius.com/ |
| LiteLLM | Optional OpenAI-compatible proxy: cross-provider fallback + load-balancing (§3.7) | https://docs.litellm.ai/ |
| Mem0 (`mem0ai`) | Agentic memory for learned auto-reject preferences (§3.8) | https://docs.mem0.ai/ |
| E2B (`e2b-code-interpreter`) | Disposable micro-VM for off-host patch validation (§3.9) | https://e2b.dev/docs |
| Chroma | Local vector store for self-hosted Mem0 OSS | https://docs.trychroma.com/ |
| Streamlit | Web UI, HITL curation panel, and memory-audit panel | https://docs.streamlit.io/ |
| LangSmith | Production tracing / telemetry of graph runs | https://docs.smith.langchain.com/ |
| SQLAlchemy + SQLite | Cross-run analytics ledger (write) and checkpointer backend | https://docs.sqlalchemy.org/ |
| pandas | Analytics read-back + trend aggregation | https://pandas.pydata.org/docs/ |
| pytest | Test suite (169 tests, incl. Streamlit AppTest UI flows) | https://docs.pytest.org/ |
| python-docx / matplotlib | Design-doc and architecture-diagram generators | https://python-docx.readthedocs.io/ |
| uv | Dependency + environment management | https://docs.astral.sh/uv/ |

### Roadmap references (future work, §16)

| Technology | Proposed role | Reference |
|------------|---------------|-----------|
| Tree-sitter | Language-agnostic concrete-syntax-tree validation beyond Python | https://tree-sitter.github.io/tree-sitter/ |
| PostgreSQL + langgraph `PostgresSaver` | Distributed, multi-replica checkpointer tier | https://langchain-ai.github.io/langgraph/how-tos/persistence_postgres/ |
| Docker SDK for Python | Strict-isolation fallback when E2B is unavailable | https://docker-py.readthedocs.io/ |
| ONNX Runtime | Ultra-lightweight local Stage-2 triage classifier | https://onnxruntime.ai/docs/ |
| scikit-learn | Small Random Forest option for the two-tiered triage | https://scikit-learn.org/stable/ |
| Qdrant | Alternative vector store for MCP-driven local retrieval (RAG) | https://qdrant.tech/documentation/ |
| Promptfoo | CI/CD prompt-regression evaluation against a bug benchmark | https://www.promptfoo.dev/docs/ |
