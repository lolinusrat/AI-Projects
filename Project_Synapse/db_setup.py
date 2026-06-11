"""Project Synapse -- production database provisioning + seeding.

Standalone utility that migrates the in-memory corpus/graph (mock_data.py) into
two enterprise services:

    1. Pinecone  -- vector index "project-synapse" (1536-dim, cosine) seeded from
                    CREATIVE_DOCUMENTS using OpenAI text-embedding-3-small.
    2. Neo4j     -- the labelled property graph (People/Campaign/Skill/Tool/
                    Decision/Document) + typed relationships from RELATIONSHIPS.

Prerequisites
-------------
Environment (.env):
    PINECONE_API_KEY
    NEO4J_URI           # e.g. neo4j+s://xxxx.databases.neo4j.io
    NEO4J_USERNAME      # e.g. neo4j
    NEO4J_PASSWORD
    # Embeddings run locally (FastEmbed) -- no embedding API key needed.

Packages:
    uv add pinecone langchain-neo4j neo4j   # fastembed already in the project

Run:
    uv run python db_setup.py
"""

from __future__ import annotations

import os
import re
import time
from collections import defaultdict
from typing import Dict, List

from dotenv import load_dotenv

from neo4j import GraphDatabase
from pinecone import Pinecone, ServerlessSpec

from config import MODEL_EMBED_PROD
from embeddings_factory import make_embeddings
from mock_data import (
    CAMPAIGNS,
    CREATIVE_DECISIONS,
    CREATIVE_DOCUMENTS,
    CREATIVE_TALENT,
    CREATIVE_TOOLS,
    RELATIONSHIPS,
    SKILLS,
)

load_dotenv(override=True)

# ---------------------------------------------------------------------------
# Configuration
# ---------------------------------------------------------------------------
PINECONE_INDEX = os.getenv("PINECONE_INDEX", "project-synapse")
PINECONE_CLOUD = os.getenv("PINECONE_CLOUD", "aws")
PINECONE_REGION = os.getenv("PINECONE_REGION", "us-east-1")
# Production embedding model (Gemini by default). Dimension is derived at
# runtime so the index always matches the embedder.
EMBED_MODEL = os.getenv("PINECONE_EMBED_MODEL", MODEL_EMBED_PROD)

NEO4J_URI = os.getenv("NEO4J_URI")
NEO4J_USERNAME = os.getenv("NEO4J_USERNAME")
NEO4J_PASSWORD = os.getenv("NEO4J_PASSWORD")
# Aura names the database per-instance (e.g. "771a851d"); None => driver default.
NEO4J_DATABASE = os.getenv("NEO4J_DATABASE") or None

# A valid Cypher identifier (label / relationship type) -- guards the string
# interpolation we must do because Cypher cannot parameterize labels/rel-types.
_IDENT = re.compile(r"^[A-Za-z_][A-Za-z0-9_]*$")


# ===========================================================================
# PART 1 -- PINECONE
# ===========================================================================
def seed_pinecone() -> None:
    """Provision the project-synapse index (if absent) and upsert every document
    in CREATIVE_DOCUMENTS as a 1536-dim cosine vector."""
    print("\n=== PINECONE ===")
    pc = Pinecone(api_key=os.environ["PINECONE_API_KEY"])
    embeddings = make_embeddings(EMBED_MODEL)
    print(f"embedding model: {EMBED_MODEL}")

    # Derive the embedding dimension from the model itself (model-agnostic).
    embed_dim = len(embeddings.embed_query("dimension probe"))

    # Connect to an existing index. If its dimension no longer matches the
    # embedder (e.g. switched models), drop and recreate it.
    existing = [idx["name"] for idx in pc.list_indexes()]
    if PINECONE_INDEX in existing:
        current_dim = pc.describe_index(PINECONE_INDEX).dimension
        if current_dim != embed_dim:
            print(
                f"index dim {current_dim} != embedder dim {embed_dim}; "
                f"recreating '{PINECONE_INDEX}'..."
            )
            pc.delete_index(PINECONE_INDEX)
            while PINECONE_INDEX in [i["name"] for i in pc.list_indexes()]:
                time.sleep(1)
            existing.remove(PINECONE_INDEX)
    if PINECONE_INDEX not in existing:
        print(f"creating index '{PINECONE_INDEX}' ({embed_dim}d, cosine)...")
        pc.create_index(
            name=PINECONE_INDEX,
            dimension=embed_dim,
            metric="cosine",
            spec=ServerlessSpec(cloud=PINECONE_CLOUD, region=PINECONE_REGION),
        )
        while not pc.describe_index(PINECONE_INDEX).status["ready"]:
            time.sleep(1)
    else:
        print(f"index '{PINECONE_INDEX}' already exists -- reusing it.")

    index = pc.Index(PINECONE_INDEX)

    # Vectorize every document body in one batched embedding call.
    texts = [doc["content"] for doc in CREATIVE_DOCUMENTS]
    vectors = embeddings.embed_documents(texts)

    items = []
    for doc, vec in zip(CREATIVE_DOCUMENTS, vectors):
        items.append(
            {
                "id": doc["id"],
                "values": vec,
                "metadata": {
                    "id": doc["id"],
                    "title": doc.get("title", doc["id"]),
                    "type": "document",
                    # store the raw text so PineconeVectorStore can rehydrate
                    # page_content on retrieval (default text_key="text").
                    "text": doc["content"],
                },
            }
        )

    index.upsert(vectors=items)
    print(f"upserted {len(items)} document vectors into '{PINECONE_INDEX}'.")
    print("index stats:", index.describe_index_stats())


# ===========================================================================
# PART 2 -- NEO4J
# ===========================================================================
# Map each mock_data list to a Neo4j label and the properties we persist.
_NODE_SPECS = [
    ("Person", CREATIVE_TALENT, ["id", "role", "department", "bio"]),
    ("Campaign", CAMPAIGNS, ["id", "client", "year", "summary"]),
    ("Skill", SKILLS, ["id", "category", "description"]),
    ("Tool", CREATIVE_TOOLS, ["id", "vendor", "use_case"]),
    ("Decision", CREATIVE_DECISIONS, ["id", "rationale", "status"]),
    ("Document", CREATIVE_DOCUMENTS, ["id", "content"]),
]


def _rows(items: List[dict], keys: List[str]) -> List[dict]:
    """Project each item down to the persisted property keys."""
    return [{k: item[k] for k in keys if k in item} for item in items]


def _merge_nodes(tx, label: str, rows: List[dict]) -> None:
    """Optimized bulk MERGE: one UNWIND round-trip for the whole label."""
    if not _IDENT.match(label):
        raise ValueError(f"unsafe label: {label!r}")
    query = (
        f"UNWIND $rows AS row "
        f"MERGE (n:{label} {{id: row.id}}) "
        f"SET n += row"
    )
    tx.run(query, rows=rows)


def _merge_relationships(tx, rel_type: str, pairs: List[Dict[str, str]]) -> None:
    """Optimized bulk MERGE of one relationship type via UNWIND. Nodes are
    matched by their `id` property regardless of label."""
    if not _IDENT.match(rel_type):
        raise ValueError(f"unsafe relationship type: {rel_type!r}")
    query = (
        f"UNWIND $pairs AS p "
        f"MATCH (a {{id: p.src}}), (b {{id: p.dst}}) "
        f"MERGE (a)-[:{rel_type}]->(b)"
    )
    tx.run(query, pairs=pairs)


def seed_neo4j() -> None:
    """Clear the database, MERGE all nodes, then build the typed edges from
    RELATIONSHIPS (e.g. WORKED_ON, USES_TOOL, APPROVED_BY)."""
    print("\n=== NEO4J ===")
    if not all([NEO4J_URI, NEO4J_USERNAME, NEO4J_PASSWORD]):
        raise RuntimeError("NEO4J_URI / NEO4J_USERNAME / NEO4J_PASSWORD missing.")

    driver = GraphDatabase.driver(NEO4J_URI, auth=(NEO4J_USERNAME, NEO4J_PASSWORD))
    try:
        with driver.session(database=NEO4J_DATABASE) as session:
            # 1) wipe
            session.run("MATCH (n) DETACH DELETE n")
            print("cleared existing graph.")

            # 2) nodes (one bulk UNWIND per label)
            total_nodes = 0
            for label, items, keys in _NODE_SPECS:
                rows = _rows(items, keys)
                session.execute_write(_merge_nodes, label, rows)
                total_nodes += len(rows)
                print(f"  merged {len(rows):>3} :{label} nodes")
            print(f"total nodes: {total_nodes}")

            # 3) relationships, grouped by verb (one bulk UNWIND per type)
            grouped: Dict[str, List[Dict[str, str]]] = defaultdict(list)
            for source, rel_type, target in RELATIONSHIPS:
                grouped[rel_type].append({"src": source, "dst": target})

            total_edges = 0
            for rel_type, pairs in grouped.items():
                session.execute_write(_merge_relationships, rel_type, pairs)
                total_edges += len(pairs)
                print(f"  merged {len(pairs):>3} [:{rel_type}] edges")
            print(f"total edges: {total_edges}")
    finally:
        driver.close()


# ===========================================================================
# ENTRYPOINT
# ===========================================================================
def main() -> None:
    print("#" * 70)
    print("#  PROJECT SYNAPSE -- production DB provisioning + seeding")
    print("#" * 70)
    seed_pinecone()
    seed_neo4j()
    print("\nDone. Pinecone + Neo4j are seeded and ready for app_production.py.")


if __name__ == "__main__":
    main()
