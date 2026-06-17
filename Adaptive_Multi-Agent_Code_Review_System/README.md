# Adaptive Multi-Agent Code Review System

A language-agnostic, multi-agent code review system built with **LangGraph** and
**LangChain**, managed with **uv**. It reviews a public Git repo (or a single
subfolder of a monorepo), routes by complexity, runs an adversarial bug debate,
auto-patches critical bugs, logs cross-run analytics, and gates the final report
behind human approval.

The pipeline is **language-agnostic** — triage, debate, patching, and reporting
operate on source text and structural signals, not a single grammar. It has been
validated end-to-end on both a **Python** project and a **Java (Spring Boot)**
service, with no code changes between runs.

```
  START
    └─> triage_node            (zero-LLM complexity profile -> heavy | light)
          │ heavy: accuser -> defender ┐
          │        security ───────────┼─> compiler (defer barrier)
          │        tests ──────────────┘        │
          │ light: quick_review ─────────────────┤
          │                                       ▼  route_to_patch
          │            auto_patch <-> test_runner (max 3) -> db_logger
          │                                              (INTERRUPT) -> approve/finalize | reject/halt
```

See [ARCHITECTURE.md](ARCHITECTURE.md) and `DESIGN_DOCUMENT.docx` for the full
design (incl. the architecture diagram).

## Highlights

- **Complexity routing** — a zero-LLM triage scores LOC, file count, external API
  imports, and safety-risk keywords to route heavy vs light.
- **Adversarial debate** — an accuser over-reports bugs; a defender filters false
  positives (recall → precision).
- **Self-correction loop** — auto-patches critical bugs and validates syntax,
  retrying up to 3 times.
- **Historical analytics** — every run is logged to SQLite via SQLAlchemy.
- **Human-in-the-loop curation** — the graph interrupts after logging; you keep
  or reject each finding individually and add notes, and the report is
  re-compiled from only the findings you accept.
- **Non-invasive remediation** — the system never writes to your repo; it exports
  a `git apply`-able diff + curated report you ship through your own branch/PR/CI.
  See [REMEDIATION_WORKFLOW.md](REMEDIATION_WORKFLOW.md).

## Model tiers (Nebius, OpenAI-compatible)

| Client | Model | Used by |
|--------|-------|---------|
| `nebius_sub_client` | `meta-llama/Llama-3.3-70B-Instruct` | accuser, security, tests |
| `compiler_client` | `deepseek-ai/DeepSeek-V3.2` | defender, compiler, auto_patch |
| `nebius_mini_client` | `Qwen/Qwen3-30B-A3B-Instruct-2507` | light path |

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

Or drive the graph directly — every `invoke` needs a `thread_id`:

```python
from graph import graph

config = {"configurable": {"thread_id": "run-1"}}
graph.invoke({
    "source_files": {"app.py": "..."},
    "target_language": "Python",
    "repo_url": "https://github.com/owner/repo",
    "files_to_correct": {},
    "correction_attempts": 0,
    "approved_by_user": False,
}, config)

draft = graph.get_state(config).values["final_report"]   # paused at HITL interrupt
graph.update_state(config, {"approved_by_user": True})
final = graph.invoke(None, config)["final_report"]
```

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

The project is created on the first traced run; only runs executed **after** the
key is set are captured.

## Tests

```bash
uv run pytest          # 89 tests
```
