# Multi-Agent Code Review System

A language-agnostic, multi-agent code review system built with **LangGraph** and
**LangChain**, managed with **uv**. It reviews a public Git repo (or a single
subfolder of a monorepo), routes by complexity, runs an adversarial bug debate,
auto-patches critical bugs, logs cross-run analytics, and gates the final report
behind human approval.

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
CHECKPOINTER_BACKEND=memory   # default; or "sqlite" for durable, file-local state
CHECKPOINT_DB_PATH=checkpoints.sqlite
```

## Tests

```bash
uv run pytest          # 63 tests
```
