# Governed Banking Policy Assistant

An internal, staff-facing multi-agent assistant that answers questions about **synthetic**
banking policies. Built as a thin vertical slice under a three-hour timebox.

The point of the system is not the answer — it is the governance around the answer:
evidence-grounded responses, an independent risk review, deterministic escalation for
consequential actions, and abstention when the policy corpus does not support a question.

> **Synthetic data only.** The policy corpus in `app/policies/` is invented for this exercise.
> No real customer data, no real institutional policy, and nothing here is banking advice.

---

## Architecture

```
Streamlit UI ──HTTP──▶ FastAPI /ask ──▶ LangGraph pipeline
                                          │
              retrieve ─▶ policy ─▶ risk ─▶ guardrail ─▶ respond
              (det.)      (LLM)    (LLM)    (det.)       (LLM)
```

| Stage | Kind | Responsibility |
|---|---|---|
| **Retrieval** | deterministic | Keyword scan over the policy corpus. Below the score threshold the run abstains before any LLM call. |
| **Policy Agent** | LLM | Extracts policy evidence and the required procedures; proposes guidance. |
| **Risk Agent** | LLM | Independently reviews the proposed guidance. Rates risk and raises concerns; cannot rewrite the guidance. |
| **Guardrail** | deterministic | Rule table over the question and policy output. Flags consequential banking actions for human review. |
| **Response Agent** | LLM | Composes the final grounded, cited, staff-facing answer. |

### Governance invariants

These are enforced in code, not in prompts:

1. **No evidence → no answer.** Retrieval below threshold returns `ABSTAINED`.
2. **The deterministic guardrail cannot be overruled by a model.** The Risk Agent may
   *escalate* to human review; it can never clear something the guardrail flagged.
3. **Citations must resolve.** Any citation in the final response that does not map to a
   retrieved policy is stripped, and the response is downgraded rather than shipped.

Every response carries a `trace` of the nodes that ran and the decisions they made.

### Response statuses

| Status | Meaning |
|---|---|
| `ANSWERED` | Grounded in retrieved policy, no consequential action detected. |
| `NEEDS_HUMAN_REVIEW` | Consequential action detected. The answer is a **draft for a human reviewer**, not an instruction to act. |
| `ABSTAINED` | The policy corpus does not support the question. |

---

## Repository layout

```
app/
  config.py       environment-backed settings
  contracts.py    all Pydantic contracts exchanged between agents
  llm.py          LLMClient protocol + Groq and Fake implementations
  retrieval.py    deterministic keyword retrieval
  guardrail.py    deterministic human-review rule table
  agents.py       policy / risk / response node functions
  graph.py        LangGraph wiring
  api.py          FastAPI application
  policies/       synthetic banking policy documents
ui/
  streamlit_app.py
tests/
```

---

## LLM provider

The application talks to an `LLMClient` protocol, not to Groq. `LLM_PROVIDER=groq` uses
Groq; `LLM_PROVIDER=fake` runs the whole pipeline deterministically with no network access,
which is how the tests exercise the graph. Swapping providers means adding one class in
`app/llm.py`.

---

## Getting started

Requires [uv](https://docs.astral.sh/uv/).

```bash
uv sync                     # create .venv and install
cp .env.example .env        # then add your GROQ_API_KEY
```

Run the API:

```bash
uv run uvicorn app.api:app --reload
```

Run the UI (in a second terminal):

```bash
uv run streamlit run ui/streamlit_app.py
```

Run the tests:

```bash
uv run pytest
```

Tests default to `LLM_PROVIDER=fake` and need no API key or network.

---

## Configuration

All configuration is environment-driven; see `.env.example`.

| Variable | Purpose |
|---|---|
| `LLM_PROVIDER` | `groq` or `fake` |
| `GROQ_API_KEY` | Groq credentials — never committed |
| `GROQ_MODEL` | Groq model id |
| `RETRIEVAL_TOP_K` | Policy chunks passed to the Policy Agent |
| `ABSTAIN_SCORE_THRESHOLD` | Retrieval score below which the system abstains |
| `API_BASE_URL` | Where the Streamlit UI reaches the API |

`.env` is gitignored. Do not commit secrets.

---

## Known limitations

Deliberate consequences of the timebox, listed so they are not mistaken for design:

- **Keyword retrieval, not embeddings.** Weaker recall, but zero infrastructure and fully
  explainable. The abstain threshold is a number you can reason about, not a model.
- **The Risk Agent shares a model with the other agents.** Its independence is structural
  (separate prompt, separate contract, no ability to rewrite guidance), not architectural.
  True independence would need a different model or provider.
- **The guardrail over-triggers.** A keyword rule table produces false positives. In a
  regulated setting over-escalation is the correct failure direction.
- **No persistence.** No audit log store and no human-review queue — the audit trail lives
  in the response `trace`. Durable storage is the first thing to add after the timebox.
- **Three sequential LLM calls per question.** Fine for internal staff tooling; too slow for
  a customer-facing path.

## Status

Skeleton only. Agents, graph, API, UI and policy corpus are not yet implemented.
