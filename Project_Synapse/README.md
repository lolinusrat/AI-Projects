# Project Synapse

Creative-media **GraphRAG workspace**: compares a flat **Vector RAG baseline**
against a **stateful GraphRAG pipeline** (LangGraph) over a synthetic
creative-agency knowledge base — with a live scoreboard (recall / faithfulness /
relevance / tokens) and an interactive graph visualization.

Two interchangeable stacks:

| | In-memory (default) | Production |
|---|---|---|
| Vector store | FAISS (local) | Pinecone |
| Knowledge graph | NetworkX | Neo4j (Aura) |
| Embeddings | local FastEmbed `bge-small` | Google Gemini `gemini-embedding-001` |
| Generation | Nebius Llama-3.3-70B | Nebius Llama-3.3-70B |
| Eval judge | Nebius Qwen3-32B (independent) | Nebius Qwen3-32B (same, via `compare_production.py`) |

## Vector RAG vs GraphRAG (at a glance)

| | Vector RAG | GraphRAG |
|---|---|---|
| Multi-hop recall | 77.8% (k=2) · 91.7% (prod k=3) | **100%** |
| Faithfulness / Relevance | 98 / 98 | 100 / 100 |
| Token cost / query | **1×** | ~3–4× |
| Robust to tight-k / scale | ✗ drops facts | ✓ deterministic traversal |
| Out-of-bounds refusal | prompt-enforced | deterministic (no LLM call) |
| Interpretability | chunk list | reasoning path + live graph |

**Takeaway:** GraphRAG wins on recall + robustness + explainability at ~4× the
tokens; Vector RAG (especially **hybrid BM25+dense**, which lifts it to ~93.8%)
is the cheaper default when answers are locally retrievable. Reranking gave no
lift here. Full analysis in [DESIGN.md §7.7](DESIGN.md); a comparison of **all**
techniques (every retrieval pipeline + ingestion/eval/infra, with trade-offs) is
in [DESIGN.md §13](DESIGN.md).

### All three retrieval pipelines (measured, k=2, 7-scenario suite)

Run `uv run python compare.py` (independent Qwen3-32B judge):

| Pipeline | Recall | Faith / Rel | Tokens | Drift |
|---|---|---|---|---|
| 🔎 Vector RAG | 83.3% | 99 / 99 | 1,840 (1×) | 100% |
| 🏷️ Metadata-Filtered | 92.9% | 99 / 99 | 4,385 (~2.4×) | 100% |
| 🕸️ GraphRAG (local) | **100%** | 100 / 100 | 7,919 (~4.3×) | 100% |

Recall tracks token cost in reverse: metadata filtering recovers a multi-hop case
Vector misses (focusing retrieval by entity kind) without GraphRAG's full cost.

## Setup

This is a [uv](https://docs.astral.sh/uv/) project:

```bash
uv sync                  # creates .venv from uv.lock and installs everything
cp .env.example .env     # fill in keys (see below)
```

**Keys:** the in-memory stack needs only `NEBIUS_API_KEY` (embeddings run
locally, no key). The production stack also needs `GEMINI_API_KEY`,
`PINECONE_API_KEY`, and `NEO4J_URI` / `NEO4J_USERNAME` / `NEO4J_PASSWORD` /
`NEO4J_DATABASE`.

## Advanced GraphRAG features

* **Dynamic graph ingestion** — `graph_builder.py` discovers the graph edges
  from the raw briefs at runtime with an LLM under a Pydantic schema, instead of
  reading the curated `RELATIONSHIPS` table. Set `DYNAMIC_GRAPH=true` to make the
  whole pipeline traverse the *discovered* graph. Run `uv run python
  graph_builder.py` to extract live and see recall vs. the curated ground truth.
* **Global community summaries** — `community.py` adds Microsoft-GraphRAG-style
  *global* search: it detects graph communities (greedy modularity), writes one
  LLM report per community, then map-reduces those reports to answer corpus-wide
  questions ("what are the major operational bottlenecks across all Q4
  projects?") that no single 2-hop traversal can reach. Toggle **Local vs.
  Global** in the Streamlit sidebar.
* **Metadata-filtered search** — `run_metadata_filtered_search` (in `app.py`) is
  a third retrieval pipeline: each chunk is tagged with structured metadata (its
  node *kind* + facets), an LLM infers which kinds a question targets, and dense
  search is constrained to only those kinds (Pinecone/Weaviate-style filtering).
  Toggle **Metadata-Filtered Search** in the Streamlit sidebar to add it as a
  third side-by-side panel (with an optional manual kind override).
* **Adversarial evaluation** — `compare.py` includes false-premise,
  false-attribution, and under-specified scenarios and scores **drift
  resistance** (does the system reject the bad premise and surface the truth?),
  rendered as a stress bar chart.
* **LangSmith-tuned judge** — the Qwen3-32B eval judge is traced via LangSmith
  (`LANGCHAIN_TRACING_V2=true`); those traces drove the judge-prompt iteration
  (stop rubber-stamping, coerce string scores, add a drift judge). See
  [DESIGN.md §7.9](DESIGN.md).

## Run

**In-memory:**
```bash
uv run python compare.py        # benchmark + adversarial drift chart
uv run python graph_builder.py  # dynamic LLM graph extraction (vs curated edges)
uv run python community.py      # global community-summary map-reduce
uv run streamlit run ui.py      # interactive split-screen workspace (Local/Global toggle)
```

**Production (Pinecone + Neo4j + Gemini):**
```bash
uv run python db_setup.py            # provision + seed both databases
uv run python app_production.py      # smoke-test both production pipelines
uv run python compare_production.py  # same benchmark + independent judge vs live Pinecone/Neo4j
```

## Files

| File | Purpose |
|------|---------|
| app.py | In-memory engine: `run_vector_rag_baseline` (FAISS LCEL) + `run_graph_rag_pipeline` (LangGraph) |
| graph_builder.py | Dynamic ingestion: LLM extracts typed graph edges from raw briefs (replaces curated `RELATIONSHIPS`) |
| community.py | Global GraphRAG: community detection + summaries + map-reduce over the whole graph |
| compare.py | Benchmark harness: multi-hop + out-of-bounds + adversarial scenarios, LLM judge, drift chart |
| compare_production.py | Runs the same `compare.py` suite + judge against the live Pinecone/Neo4j pipelines |
| ui.py | Streamlit comparison UI (scoreboard + PyVis graph + Local/Global query toggle) |
| config.py | Models and tunable parameters |
| mock_data.py | Entities, documents, and graph relationships |
| db_setup.py | Provision + seed Pinecone & Neo4j from `mock_data.py` |
| app_production.py | Production engine: Pinecone retriever + Neo4j 2-hop Cypher |
| embeddings_factory.py | Selects Gemini vs local FastEmbed embeddings |

See [DESIGN.md](DESIGN.md) for the full architecture, evaluation results, and
operational notes.
