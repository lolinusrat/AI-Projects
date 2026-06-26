# Adaptive Multi-Agent Code Review System

A language-agnostic, multi-agent code review system built with **LangGraph** and
**LangChain**, managed with **uv**. It reviews a public Git repo (or a single
subfolder of a monorepo), routes by complexity, runs an adversarial bug debate,
auto-patches critical bugs, logs cross-run analytics, and gates the final report
behind human approval.

Repository ingestion is decoupled into a dedicated **Git/Filesystem MCP server**
(Model Context Protocol, stdio JSON-RPC) exposing `git_clone`, `list_directory`,
and `read_file`. Triage clones into an isolated sandbox via MCP and records a
`file_manifest`; downstream nodes **lazily read** file contents on demand. The
full corpus is never checkpointed — only serializable handles (`workspace_path`,
`file_manifest`) live in state, and the live MCP session is confined to a worker
thread, never serialized.

The pipeline is **language-agnostic** — triage, debate, patching, and reporting
operate on source text and structural signals, not a single grammar. It has been
validated end-to-end on both a **Python** project and a **Java (Spring Boot)**
service, with no code changes between runs.

```
  START
    └─> triage_node            (MCP git_clone -> manifest; zero-LLM score -> heavy | light)
          │ heavy ─(ATTEST INTERRUPT: attest | override->light | reject)─> accuser -> defender ┐
          │        security ───────────────────────────────────────────────┼─> compiler (defer barrier)
          │        tests ──────────────────────────────────────────────────┘   │ (nodes lazily read via MCP)
          │ light: quick_review ────────────────────────────────────────────────┤
          │                                       ▼  route_to_patch
          │            auto_patch <-> test_runner (max 3) -> db_logger
          │                                              (CURATE INTERRUPT) -> approve/finalize | reject/halt
```

See [ARCHITECTURE.md](ARCHITECTURE.md) and `DESIGN_DOCUMENT.docx` for the full
design (incl. the architecture diagram).

## Highlights

- **MCP-driven lazy ingestion** — a dedicated Git/Filesystem MCP server clones the
  repo into a sandbox and serves `read_file` on demand, so the full codebase stays
  out of the checkpointed state and is loaded only when a node needs it.
- **Complexity routing** — a zero-LLM triage scores LOC, file count, external API
  imports, and safety-risk keywords to route heavy vs light, with a **dynamic
  `heavy_cutoff`** tunable per run (UI slider / `RunnableConfig`).
- **Heavy-path attestation gate (HITL #1)** — the graph interrupts *before* the
  expensive adversarial matrix (`interrupt_before=HEAVY_PATH_GATE`) and surfaces the
  exact escalation metrics, so a human can **Attest & Run Heavy**, **Override → Run
  as Light** (skip the ~70–80× cost), or **Reject** — before any tokens are spent.
- **Adversarial debate** — an accuser over-reports bugs; a defender filters false
  positives (recall → precision).
- **Self-correction loop** — auto-patches critical bugs and validates syntax
  (off-host in a disposable E2B micro-VM when enabled), retrying up to 3 times.
- **Historical analytics + trends dashboard** — every run is logged to SQLite via
  SQLAlchemy, and the UI reads it back into a **Cross-Run Analytics & Trends** panel
  (findings-over-time, runs-by-language, heavy-vs-light).
- **Human-in-the-loop curation (HITL #2)** — the graph interrupts again after
  logging; you keep or reject each finding individually and add notes, and the
  report is re-compiled from only the findings you accept.
- **Non-invasive remediation** — the system never writes to your repo; it exports
  a `git apply`-able diff + curated report you ship through your own branch/PR/CI.
  See [REMEDIATION_WORKFLOW.md](REMEDIATION_WORKFLOW.md).

## Model tiers (Nebius, OpenAI-compatible)

| Client | Model | Used by |
|--------|-------|---------|
| `nebius_sub_client` | `meta-llama/Llama-3.3-70B-Instruct` | accuser, security, tests |
| `compiler_client` | `deepseek-ai/DeepSeek-V4-Pro` | defender, compiler, auto_patch |
| `nebius_mini_client` | `Qwen/Qwen3-30B-A3B-Instruct-2507` | light path |

By default each client calls Nebius directly. To route every tier through a
**LiteLLM proxy** (for cross-provider fallback and load-balancing), start the
proxy and set `LITELLM_PROXY_URL` — no code change:

```bash
uv sync --group dev                              # installs litellm[proxy]
litellm --config litellm_config.yaml --port 4000 # proxy needs NEBIUS_API_KEY in its env
```

Then in `.env`: `LITELLM_PROXY_URL=http://localhost:4000` and
`LITELLM_MASTER_KEY=<your master key>`. Models, providers, fallbacks, and
load-balancing are then owned by [litellm_config.yaml](litellm_config.yaml); the
app references only the `review-sub` / `review-compiler` / `review-mini` aliases.

The reasoning tier (`review-compiler`) is wired to fail over cross-provider to
Claude (`claude-opus-4-8`), then to the Nebius sub model; the sub tier degrades
to the mini model. Set `ANTHROPIC_API_KEY` in the proxy's environment to enable
the Claude fallback.

## Agentic memory (optional)

The reviewer can **learn from your HITL curation** across runs of the same repo:
when a maintainer rejects the same kind of finding `MEM0_AUTO_REJECT_THRESHOLD`
times, the `defender_node` auto-dismisses it on future runs without asking again.
Backed by [Mem0](https://mem0.ai) — set `MEM0_API_KEY` (hosted) or `MEM0_ENABLED=true`
(self-hosted on Nebius). Opt-in; a safe no-op when unset. See [ARCHITECTURE.md](ARCHITECTURE.md) §3.8.

## Isolated patch validation (optional)

The self-correction loop acts on untrusted, model-generated patches, so validating
them — even a syntax/AST check — on the host is a security risk. Set `E2B_API_KEY`
and `test_runner_node` runs that check **off-host** in a disposable [E2B](https://e2b.dev)
micro-VM that boots in well under a second and self-destructs when the check
completes, so untrusted code never touches the host. Opt-in; degrades gracefully to
the in-process syntax check when unset. See [ARCHITECTURE.md](ARCHITECTURE.md) §3.9.

## Setup

```bash
uv sync
cp .env.example .env      # then set NEBIUS_API_KEY
```

Only `NEBIUS_API_KEY` is required. Optional overrides (models, checkpointer
backend, analytics DB) are documented in `.env.example`.

## Run

Streamlit UI (paste a public Git URL, review, approve/reject):

```bash
uv run streamlit run app.py
```

Or drive the graph directly — every `invoke` needs a `thread_id`. Under the MCP
model you pass a `repo_url` + an isolated `workspace_path`; triage clones via the
MCP server and downstream nodes read files lazily:

```python
from graph import (
    build_run_config, graph, handle_heavy_attestation, handle_override_to_light,
)

config = build_run_config("run-1", "https://github.com/owner/repo", heavy_cutoff=8)
graph.invoke({
    "repo_url": "https://github.com/owner/repo",
    "workspace_path": ".tmp_repos/run-1",   # isolated sandbox; cloned into via MCP
    "files_to_correct": {},
    "correction_attempts": 0,
    "approved_by_user": False,
}, config)

# HITL #1 — Heavy routes pause BEFORE the matrix at the attestation gate.
snap = graph.get_state(config)
if "accuser_node" in (snap.next or ()):          # escalated to Heavy
    handle_heavy_attestation("run-1")            # attest -> run the matrix
    # ...or skip the ~70-80x cost: handle_override_to_light("run-1")

# HITL #2 — curation gate after the draft is logged.
draft = graph.get_state(config).values["final_report"]
graph.update_state(config, {"approved_by_user": True})
final = graph.invoke(None, config)["final_report"]
```

> Pasted-code (no repo) still works via the legacy path: pass `source_files`
> (`{path: text}`) + `target_language` instead of `repo_url`/`workspace_path`.

## Configuration

Set the checkpointer backend in `.env`:

```
CHECKPOINTER_BACKEND=sqlite   # default; durable, file-local. Use "memory" for ephemeral in-process state
CHECKPOINT_DB_PATH=checkpoints.sqlite
```

## Observability — viewing traces in LangSmith

Every graph run can be traced to [LangSmith](https://smith.langchain.com) with no
code change — the nodes already thread a `RunnableConfig` (run name, tags, and
metadata) through every LLM call.

1. **Get a key** at [smith.langchain.com](https://smith.langchain.com) →
   *Settings → API Keys* (`lsv2_pt_…`).
2. **Add it to `.env`** (gitignored):

   ```
   LANGSMITH_TRACING=true
   LANGSMITH_API_KEY=lsv2_pt_...your key...
   LANGSMITH_PROJECT=Adaptive_Multi-Agent_Code_Review_System
   ```

   (Legacy names `LANGCHAIN_TRACING_V2` / `LANGCHAIN_API_KEY` /
   `LANGCHAIN_PROJECT` also work. EU users add
   `LANGSMITH_ENDPOINT=https://eu.api.smith.langchain.com`.)
3. **Restart** `uv run streamlit run app.py` — the sidebar shows
   **"📊 LangSmith Tracing Active"** (via `verify_telemetry_environment()`).
4. **Run a review**, then open
   [smith.langchain.com](https://smith.langchain.com) → **Projects →
   `Adaptive_Multi-Agent_Code_Review_System`**. Each run is a trace tree: triage → accuser/defender
   debate → parallel security/tests → compiler → self-correction loop.

Filter and compare runs by the attached metadata — `repository_url`,
`target_language`, `triage_score`, `execution_path` — and tags
(`code-review`, `heavy`/`light`, language). Each LLM call reports its own tokens
and latency, so you can see exactly what the debate vs. the compiler cost.

**Tool use is traced too**, not just LLM calls: the MCP tools (`mcp.git_clone`,
`mcp.read_file`, `mcp.list_directory`), the E2B sandbox check (`e2b.validate_files`),
and the analytics write (`sqlite.write_review_history`) appear as `tool` spans via
[utils/tracing.py](utils/tracing.py). Confirm an end-to-end trace (LLM call + tool
span, with latency and token cost) with `uv run python scripts/verify_tracing.py`.

**USD cost** populates only after the custom Nebius model ids are registered in the
LangSmith price map — run `uv run python scripts/register_model_prices.py` once (it
also auto-runs on app startup when tracing is enabled). Without it LangSmith shows
token counts but no dollar cost.

The project is created on the first traced run; only runs executed **after** the
key is set are captured.

## Evaluation (golden datasets + LangSmith)

The deterministic ingestion and routing layers are evaluated against versioned
golden datasets with **code-based exact-match** assertions — no LLM-as-judge, since
these layers are deterministic.

- **Golden datasets** live in [evals/Golden_dataset/](evals/Golden_dataset/):
  `triage_router_dataset.csv` (50 LIGHT/HEAVY routing cases) and
  `mcp_server_dataset.csv` (30 sandbox-boundary cases). Upload them to LangSmith as
  key-value datasets (idempotent — safe to re-run):

  ```bash
  uv run python upload_datasets.py
  ```

- **Run the evals** (triage formula + MCP sandbox simulator), scored by
  `routing_match` / `mcp_action_match`, creating LangSmith experiments:

  ```bash
  uv run python run_evals.py
  ```

- **Offline $0 gate** — [tests/test_triage_eval.py](tests/test_triage_eval.py) scores
  the triage router against a seeded, generated golden set
  ([evals/golden_dataset.py](evals/golden_dataset.py)) and asserts ≥98% accuracy,
  sub-50ms latency, and zero token cost. Prototype threshold changes across both
  golden sets with `python -m evals.prototype_levers`.

- **Real cost/latency** — `scripts/measure_review_costs.py` runs live heavy-vs-light
  reviews and reads measured token usage + p95 latency back from LangSmith.

See [DAY3_FAILURE_ANALYSIS.md](DAY3_FAILURE_ANALYSIS.md) and
[DAY4_OPTIMIZATION_REPORT.md](DAY4_OPTIMIZATION_REPORT.md) for the baseline→optimized
delta (triage 96%→98%, MCP 100%) and the Heavy-path attestation gate.

## Tests

```bash
uv run pytest          # 169 tests
```
