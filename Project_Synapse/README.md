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
| Eval judge | Nebius Qwen3-32B (independent) | — |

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
lift here. Full analysis in [DESIGN.md §6.7](DESIGN.md).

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

## Run

**In-memory:**
```bash
uv run python compare.py        # benchmark table (recall / faithfulness / relevance / tokens)
uv run streamlit run ui.py      # interactive split-screen workspace
```

**Production (Pinecone + Neo4j + Gemini):**
```bash
uv run python db_setup.py         # provision + seed both databases
uv run python app_production.py   # smoke-test both production pipelines
```

## Files

| File | Purpose |
|------|---------|
| app.py | In-memory engine: `run_vector_rag_baseline` (FAISS LCEL) + `run_graph_rag_pipeline` (LangGraph) |
| compare.py | Benchmark harness over 3 multi-hop scenarios + LLM judge |
| ui.py | Streamlit side-by-side comparison UI (scoreboard + PyVis graph) |
| config.py | Models and tunable parameters |
| mock_data.py | Entities, documents, and graph relationships |
| db_setup.py | Provision + seed Pinecone & Neo4j from `mock_data.py` |
| app_production.py | Production engine: Pinecone retriever + Neo4j 2-hop Cypher |
| embeddings_factory.py | Selects Gemini vs local FastEmbed embeddings |

See [DESIGN.md](DESIGN.md) for the full architecture, evaluation results, and
operational notes.
