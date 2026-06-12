"""Project Synapse -- dynamic unstructured-text -> knowledge-graph ingestion.

The hand-curated ``RELATIONSHIPS`` table in :mod:`mock_data` is convenient for a
demo but it is exactly the part of a real GraphRAG system you do NOT get for
free: in production the edges have to be *discovered* from raw, messy text.

This module does that. It feeds each raw creative brief (the prose blocks in
``CREATIVE_DOCUMENTS``) to an LLM under a strict Pydantic schema and asks it to
emit typed ``(source) --[RELATION]--> (target)`` triples, tagging every entity
with a node *kind*. The triples are then:

    1. canonicalized   -- near-duplicate entity names ("Sarah", "Sarah Jenkins")
                          are fused to one node id via fuzzy matching;
    2. enriched        -- nodes that match a record in ``PRIMARY_LISTS`` inherit
                          its structured properties (role, vendor, ...);
    3. assembled       -- into the same ``nx.MultiDiGraph`` shape ``app.py``
                          already traverses, so the rest of the pipeline is
                          unchanged.

Because hosted extraction is slow, the extracted triples are cached to disk
(keyed on a hash of the briefs + model), so the LLM is only paid once per corpus.

Run ``python graph_builder.py`` to extract live and see how the dynamically
discovered graph compares to the curated ground-truth edges.
"""

from __future__ import annotations

import difflib
import hashlib
import json
from pathlib import Path
from typing import Dict, List, Tuple

try:  # load .env so NEBIUS_API_KEY is available when run standalone
    from dotenv import load_dotenv

    load_dotenv(override=True)
except ImportError:  # pragma: no cover - dotenv is optional
    pass

import networkx as nx
from langchain_core.prompts import ChatPromptTemplate
from langchain_nebius import ChatNebius
from pydantic import BaseModel, Field

from config import FUZZY_CUTOFF, MODEL_LLM, TEMPERATURE
from mock_data import (
    CREATIVE_DOCUMENTS,
    PRIMARY_LISTS,
    RELATIONSHIPS,
)

# The node kinds the extractor is allowed to assign (same taxonomy app.py uses
# for graph colouring and node descriptions).
NODE_KINDS = list(PRIMARY_LISTS.keys())  # person, campaign, skill, tool, ...

# Relationship vocabulary surfaced to the LLM as *guidance*. The model may coin
# a new verb when nothing fits, but is steered toward this canonical set so the
# discovered graph stays queryable.
RELATION_VOCAB = sorted({rel for _, rel, _ in RELATIONSHIPS})

# Provenance edge linking an entity back to the brief it was discovered in. This
# is derived from ingestion (not curated), and lets the 2-hop traversal in
# app.py pull the supporting document prose for any matched entity.
MENTIONED_IN = "MENTIONED_IN"

llm = ChatNebius(model=MODEL_LLM, temperature=TEMPERATURE)

_CACHE_DIR = Path(__file__).parent / ".graph_cache"


# ---------------------------------------------------------------------------
# Structured-output schema
# ---------------------------------------------------------------------------
class GraphTriple(BaseModel):
    """One typed, directed edge discovered in the text."""

    source: str = Field(description="The head entity, as a concise proper name.")
    source_type: str = Field(
        description="Kind of the head entity. One of: " + ", ".join(NODE_KINDS)
    )
    relation: str = Field(
        description=(
            "UPPER_SNAKE_CASE verb describing how source relates to target. "
            "Strongly prefer one of: " + ", ".join(RELATION_VOCAB)
        )
    )
    target: str = Field(description="The tail entity, as a concise proper name.")
    target_type: str = Field(
        description="Kind of the tail entity. One of: " + ", ".join(NODE_KINDS)
    )


class BriefGraph(BaseModel):
    """Every entity-relationship triple extracted from a single brief."""

    triples: List[GraphTriple] = Field(default_factory=list)


_EXTRACT_PROMPT = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You are an information-extraction engine for a creative-media "
            "agency knowledge graph. Read the brief and extract EVERY factual "
            "relationship as a directed, typed triple.\n"
            "Rules:\n"
            "- Identify people, campaigns/projects, skills, tools, and "
            "decisions as entities; tag each with one kind from: {kinds}.\n"
            "- Use the most specific proper name for each entity (full names "
            "for people, full titles for campaigns and decisions).\n"
            "- Capture approvals, proposals, who worked on what, which skills "
            "and tools a decision or person involves, and which decision a "
            "campaign made.\n"
            "- Prefer these relation verbs where they fit: {relations}.\n"
            "- Do NOT invent facts that are not stated in the text.",
        ),
        ("human", "BRIEF (id: {doc_id}):\n{text}"),
    ]
)
_extract_chain = _EXTRACT_PROMPT | llm.with_structured_output(BriefGraph)


# ---------------------------------------------------------------------------
# Extraction + caching
# ---------------------------------------------------------------------------
def _fingerprint(documents: List[dict]) -> str:
    """Stable short hash of the briefs + model identity (cache key)."""
    h = hashlib.sha256()
    h.update(MODEL_LLM.encode())
    for doc in documents:
        h.update(b"\x00")
        h.update(doc["id"].encode())
        h.update(doc["content"].encode())
    return h.hexdigest()[:16]


def extract_triples(
    documents: List[dict] = CREATIVE_DOCUMENTS, use_cache: bool = True
) -> List[dict]:
    """Run the LLM extractor over every brief and return a flat list of triple
    dicts: ``{source, source_type, relation, target, target_type, doc_id}``.

    Results are cached to ``.graph_cache/<fingerprint>.json`` so the (slow,
    hosted) extraction happens once per corpus + model."""
    cache_path = _CACHE_DIR / f"{_fingerprint(documents)}.json"
    if use_cache and cache_path.exists():
        return json.loads(cache_path.read_text())

    all_triples: List[dict] = []
    for doc in documents:
        try:
            result: BriefGraph = _extract_chain.invoke(
                {
                    "kinds": ", ".join(NODE_KINDS),
                    "relations": ", ".join(RELATION_VOCAB),
                    "doc_id": doc["id"],
                    "text": doc["content"],
                }
            )
        except Exception as exc:  # pragma: no cover - extraction is best-effort
            print(f"  [extract error on {doc['id']}: {exc}]")
            continue
        for t in result.triples:
            all_triples.append({**t.model_dump(), "doc_id": doc["id"]})

    if use_cache:
        _CACHE_DIR.mkdir(parents=True, exist_ok=True)
        cache_path.write_text(json.dumps(all_triples, indent=2))
    return all_triples


# ---------------------------------------------------------------------------
# Entity resolution
# ---------------------------------------------------------------------------
def _canonicalizer(known_ids: List[str]):
    """Return a function that maps a raw entity name to a canonical node id.

    Curated ids (from PRIMARY_LISTS) are the preferred canonical forms; an
    extracted name fuzzy-matches onto one when close enough, otherwise it
    becomes its own new node. Newly minted names are also remembered so later
    mentions ("Sarah" after "Sarah Jenkins") fold into the same node."""
    registry: Dict[str, str] = {nid.lower(): nid for nid in known_ids}

    def resolve(raw: str) -> str:
        name = raw.strip()
        key = name.lower()
        if not key:
            return name
        if key in registry:
            return registry[key]
        # substring containment in either direction (handles "Sarah" vs full)
        for known_key, canon in registry.items():
            if key in known_key or known_key in key:
                registry[key] = canon
                return canon
        # fuzzy character similarity against everything seen so far
        close = difflib.get_close_matches(
            key, list(registry.keys()), n=1, cutoff=FUZZY_CUTOFF
        )
        if close:
            canon = registry[close[0]]
            registry[key] = canon
            return canon
        # brand-new entity -> register it as its own canonical id
        registry[key] = name
        return name

    return resolve


def _enrichment_index() -> Dict[str, Tuple[str, dict]]:
    """Map lowercase curated id -> (kind, properties) for node enrichment."""
    index: Dict[str, Tuple[str, dict]] = {}
    for kind, items in PRIMARY_LISTS.items():
        for item in items:
            props = {k: v for k, v in item.items() if k != "id"}
            index[item["id"].lower()] = (kind, props)
    return index


# ---------------------------------------------------------------------------
# Graph assembly
# ---------------------------------------------------------------------------
def build_graph_from_briefs(
    documents: List[dict] = CREATIVE_DOCUMENTS, use_cache: bool = True
) -> nx.MultiDiGraph:
    """Discover the knowledge graph dynamically from raw briefs.

    This is a drop-in replacement for ``app._build_graph`` that uses LLM-
    extracted triples instead of the curated ``RELATIONSHIPS`` table. The
    resulting graph has the same shape (typed ``relation`` edges, ``kind``-
    tagged nodes), so the downstream traversal and generator are unchanged."""
    triples = extract_triples(documents, use_cache=use_cache)

    # Seed the canonicalizer with the curated ids so extracted names snap onto
    # the same node identities the demo questions reference.
    curated_ids = [item["id"] for items in PRIMARY_LISTS.values() for item in items]
    resolve = _canonicalizer(curated_ids)
    enrich = _enrichment_index()

    g = nx.MultiDiGraph()

    def _add_node(name: str, kind: str) -> str:
        node_id = resolve(name)
        if node_id not in g:
            known_kind, props = enrich.get(node_id.lower(), (None, {}))
            g.add_node(node_id, kind=known_kind or kind, **props)
        elif not g.nodes[node_id].get("kind"):
            g.nodes[node_id]["kind"] = kind
        return node_id

    for t in triples:
        src = _add_node(t["source"], t.get("source_type", ""))
        tgt = _add_node(t["target"], t.get("target_type", ""))
        if src != tgt:
            g.add_edge(src, tgt, relation=t.get("relation", "RELATED_TO"))

    # Provenance: link every entity to the brief it was discovered in so the
    # traversal can surface that document's prose as supporting context.
    for doc in documents:
        doc_id = doc["id"]
        g.add_node(doc_id, kind="document")
        mentioned = {
            resolve(t["source"]) for t in triples if t["doc_id"] == doc_id
        } | {resolve(t["target"]) for t in triples if t["doc_id"] == doc_id}
        for entity in mentioned:
            if entity != doc_id and entity in g:
                g.add_edge(entity, doc_id, relation=MENTIONED_IN)

    return g


# ---------------------------------------------------------------------------
# Standalone: extract live and grade against the curated ground truth
# ---------------------------------------------------------------------------
def _edge_set(g: nx.MultiDiGraph) -> set:
    return {(u, data["relation"], v) for u, v, data in g.edges(data=True)}


def main() -> None:
    print("Extracting knowledge graph from raw briefs (LLM structured output)...")
    g = build_graph_from_briefs(use_cache=True)

    kinds: Dict[str, int] = {}
    for _, data in g.nodes(data=True):
        kinds[data.get("kind") or "?"] = kinds.get(data.get("kind") or "?", 0) + 1

    print("\n" + "=" * 70)
    print("DYNAMICALLY EXTRACTED GRAPH")
    print("=" * 70)
    print(f"Nodes: {g.number_of_nodes()}   Edges: {g.number_of_edges()}")
    print("Node kinds:", ", ".join(f"{k}={v}" for k, v in sorted(kinds.items())))

    # How much of the curated ground truth did dynamic extraction recover?
    curated = set(RELATIONSHIPS)
    discovered = _edge_set(g) - {
        e for e in _edge_set(g) if e[1] == MENTIONED_IN
    }
    recovered = curated & discovered
    print("\n" + "-" * 70)
    print("RECALL vs. curated RELATIONSHIPS (exact triple match)")
    print("-" * 70)
    print(
        f"Recovered {len(recovered)}/{len(curated)} curated edges "
        f"({100.0 * len(recovered) / len(curated):.0f}%); "
        f"plus {len(discovered) - len(recovered)} additional discovered edges."
    )
    print("\nSample discovered edges:")
    for u, rel, v in sorted(discovered)[:15]:
        print(f"  {u} --[{rel}]--> {v}")


if __name__ == "__main__":
    main()
