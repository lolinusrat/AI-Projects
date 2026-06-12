"""Project Synapse -- Global GraphRAG via community summaries.

The 2-hop traversal in :mod:`app` is a *local* search: it anchors on the
entities named in a question and explores their neighbourhood. That is the right
tool for "who approved X?" but it cannot answer *global*, sense-making questions
that span the whole corpus -- "what are the major operational bottlenecks across
all Q4 projects?" -- because no single entity is the anchor.

This module implements the global path from Microsoft's GraphRAG design:

    1. COMMUNITY DETECTION -- partition the graph into clusters of densely
       connected entities (greedy modularity maximization).
    2. COMMUNITY SUMMARIES -- the LLM writes one self-contained report per
       community from its members + internal edges (cached to disk).
    3. MAP    -- score every community report for relevance to the question and
       extract the points that bear on it.
    4. REDUCE -- synthesize the relevant points into a single global answer.

Local search reads a handful of edges; global search reads *summaries of the
entire graph*, which is what lets it reason about corpus-wide patterns.
"""

from __future__ import annotations

import hashlib
import json
from pathlib import Path
from typing import List

from networkx.algorithms import community as nx_comm
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.output_parsers import StrOutputParser
from pydantic import BaseModel, Field

from app import GRAPH, DOC_CONTENT, llm
from config import COMMUNITY_RESOLUTION

_CACHE_DIR = Path(__file__).parent / ".community_cache"


# ---------------------------------------------------------------------------
# 1. Community detection
# ---------------------------------------------------------------------------
def detect_communities(graph=GRAPH) -> List[List[str]]:
    """Partition the graph into communities of densely connected entities.

    Runs greedy modularity maximization on the undirected projection (edge
    direction is irrelevant for *grouping*). Singletons are dropped -- a
    community of one has nothing to summarize."""
    undirected = graph.to_undirected()
    communities = nx_comm.greedy_modularity_communities(
        undirected, resolution=COMMUNITY_RESOLUTION
    )
    return [sorted(c) for c in communities if len(c) > 1]


# ---------------------------------------------------------------------------
# 2. Community summaries (LLM, cached)
# ---------------------------------------------------------------------------
class CommunitySummary(BaseModel):
    """A self-contained report describing one community."""

    index: int
    title: str
    summary: str
    members: List[str]


def _describe_node(node: str) -> str:
    """One-line description of a node from its stored graph properties."""
    data = GRAPH.nodes.get(node, {})
    kind = data.get("kind") or "entity"
    bits = [f"{node} ({kind})"]
    for field in ("role", "department", "client", "category", "vendor", "status"):
        if data.get(field):
            bits.append(f"{field}: {data[field]}")
    return " — ".join(bits)


def _community_facts(members: set) -> List[str]:
    """Typed edges whose endpoints both lie inside the community."""
    facts = []
    for u, v, data in GRAPH.edges(data=True):
        if u in members and v in members:
            facts.append(f"{u} --[{data['relation']}]--> {v}")
    return facts


_SUMMARY_PROMPT = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You are summarizing one community of a creative-media agency's "
            "knowledge graph. Write a concise report (2-4 sentences) capturing "
            "what this cluster is about: the projects, people, decisions, "
            "skills, and tools involved and how they connect. Note any "
            "operational signals (bottlenecks, dependencies, approvals, "
            "over-subscribed skills) that the facts imply. Use only the facts "
            "given. Then propose a short TITLE for the community.",
        ),
        (
            "human",
            "ENTITIES:\n{entities}\n\nINTERNAL RELATIONSHIPS:\n{facts}\n\n"
            "SUPPORTING PROSE:\n{prose}\n\n"
            "Respond as:\nTITLE: <title>\nSUMMARY: <summary>",
        ),
    ]
)
_summary_chain = _SUMMARY_PROMPT | llm | StrOutputParser()


def _graph_fingerprint() -> str:
    h = hashlib.sha256()
    for u, v, data in sorted(
        GRAPH.edges(data=True), key=lambda e: (e[0], e[1], e[2].get("relation", ""))
    ):
        h.update(f"{u}|{data.get('relation')}|{v}".encode())
    return h.hexdigest()[:16]


def build_community_summaries(use_cache: bool = True) -> List[CommunitySummary]:
    """Detect communities and write one LLM report per community (cached)."""
    cache_path = _CACHE_DIR / f"{_graph_fingerprint()}.json"
    if use_cache and cache_path.exists():
        return [CommunitySummary(**c) for c in json.loads(cache_path.read_text())]

    summaries: List[CommunitySummary] = []
    for idx, members in enumerate(detect_communities()):
        member_set = set(members)
        entities = "\n".join(f"- {_describe_node(n)}" for n in members)
        facts = _community_facts(member_set)
        prose = "\n\n".join(
            DOC_CONTENT[n] for n in members if n in DOC_CONTENT
        ) or "(none)"
        raw = _summary_chain.invoke(
            {
                "entities": entities,
                "facts": "\n".join(f"- {f}" for f in facts) or "(none)",
                "prose": prose,
            }
        )
        title, summary = _parse_title_summary(raw, fallback_members=members)
        summaries.append(
            CommunitySummary(
                index=idx, title=title, summary=summary, members=members
            )
        )

    if use_cache:
        _CACHE_DIR.mkdir(parents=True, exist_ok=True)
        cache_path.write_text(
            json.dumps([s.model_dump() for s in summaries], indent=2)
        )
    return summaries


def _parse_title_summary(raw: str, fallback_members: List[str]) -> tuple:
    title, summary = "", raw.strip()
    for line in raw.splitlines():
        s = line.strip()
        if s.upper().startswith("TITLE:"):
            title = s.split(":", 1)[1].strip()
        elif s.upper().startswith("SUMMARY:"):
            summary = s.split(":", 1)[1].strip()
    if not title:
        title = ", ".join(fallback_members[:2])
    return title, summary


# ---------------------------------------------------------------------------
# 3. MAP -- score each community report against the question
# ---------------------------------------------------------------------------
class MapResult(BaseModel):
    """A community's contribution to one global question."""

    relevance: int = Field(
        description="0-10: how useful this community is for answering the question."
    )
    points: str = Field(
        description="Key points from this community that bear on the question "
        "(empty string if none)."
    )


_MAP_PROMPT = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You are assessing whether one community report helps answer a "
            "global question about an agency. Rate its relevance 0-10 and "
            "extract only the points from the report that bear on the question. "
            "If the report is irrelevant, score 0 and return empty points. Use "
            "only the report's content.",
        ),
        (
            "human",
            "QUESTION: {question}\n\nCOMMUNITY REPORT — {title}:\n{summary}",
        ),
    ]
)
_map_chain = _MAP_PROMPT | llm.with_structured_output(MapResult)


# ---------------------------------------------------------------------------
# 4. REDUCE -- synthesize relevant points into a final global answer
# ---------------------------------------------------------------------------
_REDUCE_PROMPT = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You answer a global question about a creative-media agency by "
            "synthesizing the most relevant points drawn from community "
            "reports across the whole knowledge graph. Be specific and name "
            "projects, people, skills, and tools. Ground every claim in the "
            "provided points; if they are insufficient, say so.",
        ),
        (
            "human",
            "QUESTION: {question}\n\nRELEVANT POINTS BY COMMUNITY:\n{points}",
        ),
    ]
)
_reduce_chain = _REDUCE_PROMPT | llm | StrOutputParser()


def run_global_graph_rag(question: str, use_cache: bool = True) -> dict:
    """Answer a global question via map-reduce over community summaries.

    Returns ``{answer, retrieved_context, communities}`` where ``communities``
    carries the per-community relevance + extracted points for display."""
    summaries = build_community_summaries(use_cache=use_cache)

    contributions = []
    for s in summaries:
        m: MapResult = _map_chain.invoke(
            {"question": question, "title": s.title, "summary": s.summary}
        )
        contributions.append(
            {
                "index": s.index,
                "title": s.title,
                "summary": s.summary,
                "members": s.members,
                "relevance": m.relevance,
                "points": m.points.strip(),
            }
        )

    relevant = [c for c in contributions if c["relevance"] > 0 and c["points"]]
    relevant.sort(key=lambda c: c["relevance"], reverse=True)

    if not relevant:
        answer = (
            "I don't have enough information to answer that. No community in the "
            "knowledge graph contained points relevant to the question."
        )
    else:
        points_block = "\n\n".join(
            f"[{c['title']} · relevance {c['relevance']}/10]\n{c['points']}"
            for c in relevant
        )
        answer = _reduce_chain.invoke(
            {"question": question, "points": points_block}
        )

    return {
        "answer": answer,
        "retrieved_context": [
            f"{c['title']}: {c['summary']}" for c in relevant
        ],
        "communities": contributions,
    }


# ---------------------------------------------------------------------------
# Standalone smoke test
# ---------------------------------------------------------------------------
if __name__ == "__main__":
    q = "Summarize the major operational bottlenecks across all Q4 projects."
    print("Building community summaries...")
    summaries = build_community_summaries()
    print(f"\nDetected {len(summaries)} communities:\n")
    for s in summaries:
        print(f"  [{s.index}] {s.title}  ({len(s.members)} members)")
        print(f"        {s.summary}\n")

    print("=" * 70)
    print("GLOBAL QUERY:", q)
    print("=" * 70)
    out = run_global_graph_rag(q)
    print(out["answer"])
