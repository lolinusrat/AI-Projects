# Project Synapse

**A GraphRAG platform that answers multi-hop enterprise questions — and proves it,
with an evaluation harness, adversarial testing, and visible reasoning paths.**

Project Synapse runs the *same* question through three retrieval architectures
side-by-side — **Vector RAG**, **Metadata-Filtered Search**, and **Stateful
GraphRAG** — scores each with an independent LLM judge, and renders the exact
graph path an answer was built from. It ships in two interchangeable stacks: a
zero-setup in-memory engine and a managed-service production engine.

`LangGraph` · `LangChain` · `FAISS` / `Pinecone` · `NetworkX` / `Neo4j` ·
`FastEmbed` / `Gemini` · `Streamlit` · `LangSmith`

---

## The problem

Enterprise knowledge is *relational by nature* but *stored as disconnected prose*:
who worked on which campaign, which skill they used, what tool a decision
involved, who signed off. The questions leadership actually asks are **multi-hop**:

> *"Who approved the virtual-sets decision on the Lumina campaign, and what tool did it involve?"*
> *"Who has Spark AR Filter Design skill, and what campaign did they use it on?"*

No single document holds the whole answer. Classic "retrieve-the-most-similar-chunks"
RAG misses the connective tissue — and gives you no way to check whether it did.

---

## Architecture

![Project Synapse architecture](architecture.png)

Three retrieval pipelines behind **one contract** — `{"answer", "retrieved_context"}` —
so the dashboard and the eval harness never learn whether they're hitting
in-memory stores or managed services. Swapping to production changes the stores,
not the logic.

| | In-memory (default) | Production |
|---|---|---|
| Vector store | FAISS (local, disk-cached) | **Pinecone** serverless |
| Knowledge graph | NetworkX `MultiDiGraph` | **Neo4j** Aura (native 2-hop Cypher) |
| Embeddings | local FastEmbed `bge-small` (no key) | **Google Gemini** `gemini-embedding-001` |
| Generation | Nebius Llama-3.3-70B | *same* |
| Eval judge | Nebius Qwen3-32B (independent family) | *same*, via `compare_production.py` |

---

## Key features

* **🕸️ Stateful GraphRAG** — a 3-node LangGraph state machine: LLM extractor →
  fuzzy linker + 2-hop traversal → context blender. Every intermediate is
  inspectable.
* **🏷️ Metadata-filtered retrieval** — an LLM infers which entity *kinds* a
  question targets and constrains dense search to them (the Pinecone/Weaviate
  production pattern).
* **🛡️ Deterministic refusal** — when traversal finds zero seed nodes, the system
  returns a fixed refusal **without calling the LLM at all**. The guardrail is
  control flow, not a prompt instruction.
* **⚖️ Independent LLM judge** — faithfulness and relevance scored by Qwen3-32B, a
  *different model family* from the Llama generator, so it never grades its own
  output.
* **🎯 Adversarial evaluation** — false-premise, false-attribution, and
  under-specified questions scored for **drift resistance**.
* **🔬 Dynamic graph ingestion** — an LLM discovers typed edges from raw briefs
  under a Pydantic schema, graded against curated ground truth.
* **🌐 Global community search** — Microsoft-GraphRAG-style community detection →
  summaries → map-reduce, for corpus-wide questions no 2-hop traversal can reach.
* **📊 Live comparison dashboard** — scoreboard, per-entity gold-target breakdown,
  and an interactive PyVis rendering of the reasoning path.

---

## Results

Full 7-scenario suite at the deliberately tight `RETRIEVER_K = 2`, scored by the
independent Qwen3-32B judge. Reproduce with `uv run python compare.py`:

| Pipeline | Recall | Faithfulness | Relevance | Drift resistance | Tokens |
|---|---|---|---|---|---|
| 🔎 Vector RAG | 83.3% | 99 | 99 | 100% | **1,840 (1×)** |
| 🏷️ Metadata-Filtered | 92.9% | 99 | 99 | 100% | 4,385 (~2.4×) |
| 🕸️ **GraphRAG (local)** | **100%** | **100** | **100** | 100% | 7,919 (~4.3×) |

**Recall tracks token cost in reverse.** GraphRAG reaches every gold entity by
traversing relationships instead of ranking similarity — and stays at 100%
regardless of retrieval tuning, which is the whole point.

**The honest findings**, all measured:

* **GraphRAG's real product is auditability, not accuracy.** Its recall lead is
  conditional on a tight budget and mostly closes at `k=3` — but the visible
  reasoning path never does.
* **Retrieval budget beats retrieval technique.** Cross-encoder reranking gave
  **zero lift**; raising `k` from 2 → 3 fixed what it couldn't.
* **Hybrid BM25 + dense is a trade, not a free win** — it lifted one scenario and
  demoted another at every budget tested.
* **Dynamic extraction recovered 16% of curated edges by exact match** — mostly
  semantically-valid-but-differently-shaped. Entity resolution is the real blocker.
* **The first LLM judge scored 100 for everything.** Only LangSmith traces
  revealed it; tightening the rubric produced a judge that docks a real answer to 95.

---

## Dashboard

The Streamlit workspace runs both pipelines *and* the judge on every click:
scenario buttons, a live **Recall / Faithfulness / Relevance / Tokens**
scoreboard, a per-entity ✅/❌ gold-target breakdown, and a split screen pairing
each answer with its evidence — raw chunks on the left, the **interactive PyVis
reasoning graph** on the right.

```bash
uv run streamlit run ui.py
```

<!-- Screenshots: capture the scoreboard + PyVis panel and drop them in as:
     ![Comparison scoreboard](docs/screenshot-scoreboard.png)
     ![Reasoning path](docs/screenshot-graph.png) -->

---

## Production architecture

A second engine (`app_production.py`) swaps the in-memory stores for managed
services behind the identical pipeline contract — Pinecone serverless, Neo4j
Aura with native 2-hop Cypher, and Gemini embeddings. `db_setup.py` provisions
and seeds both databases; `compare_production.py` reuses `compare.run_suite`
verbatim against the live stack.

What's production-ready today: evaluation harness, hallucination detection,
guardrails, adversarial robustness, LangSmith observability, content-hashed
caching, and managed-service deployment. What's deliberately deferred:
authentication, RBAC, CI/CD, and load testing — with a full readiness scorecard
(§11.1) and enterprise considerations (§11.2) in the
[design document](Project_Synapse_Design.docx).

---

## 📖 Detailed architecture & design

> For a comprehensive discussion of the architecture, architecture decision
> records, evaluation methodology, production deployment, cost engineering,
> trade-offs, and lessons learned, see the **Project Synapse Design Document**.

### 📄 [**Project Synapse — Design Document**](Project_Synapse_Design.docx) *(.docx, ~31 pages)*

*Also available as markdown: [DESIGN.md](DESIGN.md) — same content, rendered in-browser on GitHub.*

| Section | What's in it |
|---|---|
| Executive summary | One-page objective, contributions, results, learnings |
| §2.3 Architecture decisions | ADRs — why LangGraph, NetworkX/Neo4j, Pinecone, FastEmbed, and what was rejected |
| §2.4–2.5 Operational architecture | Runtime request path + the AI engineering lifecycle loop |
| §5 GraphRAG pipeline | The 3-node state machine, dynamic ingestion, global community search |
| §7 Evaluation framework | Method, results, reranking + hybrid experiments, adversarial testing, judge tuning |
| §7.10 Testing strategy | What's covered, what's a gap, and what to build next |
| §9.1 Cost engineering | Implemented and future levers for token cost |
| §11.1–11.2 Production readiness | Honest ✅/⚠️/❌ scorecard + enterprise considerations |
| §12.2 Roadmap | v1 shipped → v2 hardening → v3 capability |
| §14 Lessons learned | What building this changed my mind about |

---

## Project assets

| Asset | Location |
|---|---|
| 📄 **Design document** *(primary)* | [**Project_Synapse_Design.docx**](Project_Synapse_Design.docx) — ~31 pages · markdown source: [DESIGN.md](DESIGN.md) · rebuild: [build_design_docx.py](build_design_docx.py) |
| 🏗 Architecture diagram | [architecture.png](architecture.png) · [architecture.svg](architecture.svg) (editable) |
| 📊 Evaluation results | `uv run python compare.py` — scoreboard + drift chart |
| 🧪 Benchmark suite | [compare.py](compare.py) — 7 scenarios, gold targets, LLM judge |
| 🎥 Demo video | *future* |

---

## Repository structure

| File | Purpose |
|------|---------|
| `app.py` | In-memory engine: Vector RAG (FAISS + LCEL), GraphRAG (LangGraph), metadata-filtered search |
| `app_production.py` | Production engine: Pinecone retriever + Neo4j 2-hop Cypher |
| `graph_builder.py` | Dynamic ingestion — LLM extracts typed graph edges from raw briefs |
| `community.py` | Global GraphRAG — community detection + summaries + map-reduce |
| `compare.py` | Benchmark harness — multi-hop + refusal + adversarial scenarios, LLM judge, drift chart |
| `compare_production.py` | The same suite + judge against live Pinecone/Neo4j |
| `ui.py` | Streamlit comparison dashboard (scoreboard + PyVis graph + Local/Global toggle) |
| `db_setup.py` | Provision + seed Pinecone & Neo4j from `mock_data.py` |
| `embeddings_factory.py` | Selects Gemini vs local FastEmbed embeddings |
| `config.py` | Models and tunable parameters |
| `mock_data.py` | Entities, documents, and graph relationships |

---

## How to run

This is a [uv](https://docs.astral.sh/uv/) project.

```bash
uv sync                  # creates .venv from uv.lock and installs everything
cp .env.example .env     # add NEBIUS_API_KEY
```

**Keys:** the in-memory stack needs only `NEBIUS_API_KEY` — embeddings run
locally, no key required. The production stack also needs `GEMINI_API_KEY`,
`PINECONE_API_KEY`, and `NEO4J_URI` / `NEO4J_USERNAME` / `NEO4J_PASSWORD` /
`NEO4J_DATABASE`.

**In-memory (no external databases):**
```bash
uv run streamlit run ui.py      # interactive dashboard (Local/Global toggle)
uv run python compare.py        # benchmark + adversarial drift chart
uv run python graph_builder.py  # dynamic LLM graph extraction vs curated edges
uv run python community.py      # global community-summary map-reduce
```

**Production (Pinecone + Neo4j + Gemini):**
```bash
uv run python db_setup.py            # provision + seed both databases
uv run python app_production.py      # smoke-test both production pipelines
uv run python compare_production.py  # same benchmark + judge vs live stack
```

**Feature toggles:**
```bash
DYNAMIC_GRAPH=true   uv run streamlit run ui.py   # traverse the LLM-discovered graph
RERANK_ENABLED=true                               # cross-encoder rerank stage
HYBRID_ENABLED=true                               # BM25 + dense fusion (RRF)
LANGCHAIN_TRACING_V2=true                         # LangSmith tracing
```

In the UI, switch **Query mode → Global (community summaries)** for corpus-wide
questions, or enable **Metadata-Filtered Search** to add the third pipeline. The
first run of each feature pays the hosted-LLM cost once, then caches to
`.graph_cache/` / `.community_cache/`.
