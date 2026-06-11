"""Project Synapse -- PRODUCTION benchmark harness.

Same evaluation as compare.py (recall / faithfulness / relevance / tokens over
the 3 multi-hop scenarios, with the independent Nebius Qwen3-32B judge), but run
against the live production pipelines instead of the in-memory ones:

    run_vector_rag_production  -> Pinecone
    run_graph_rag_production   -> Neo4j (native 2-hop Cypher)

Prerequisites: run db_setup.py first, and set the production keys in .env
(NEBIUS_API_KEY, GEMINI_API_KEY, PINECONE_API_KEY, NEO4J_*).

Run:  uv run python compare_production.py
"""

from __future__ import annotations

from app_production import (
    run_graph_rag_production,
    run_vector_rag_production,
)
from compare import run_suite


def main() -> None:
    run_suite(
        run_vector_rag_production,
        run_graph_rag_production,
        title="Pinecone Vector RAG  vs.  Neo4j GraphRAG  (PRODUCTION)",
    )


if __name__ == "__main__":
    main()
