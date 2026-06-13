"""Project Synapse -- core execution engine.

Implements two retrieval-augmented-generation pipelines over the same synthetic
creative-agency knowledge base:

    1. run_vector_rag_baseline(question)  -> flat FAISS vector RAG (LCEL)
    2. run_graph_rag_pipeline(question)   -> stateful GraphRAG (LangGraph +
       NetworkX), with LLM entity extraction, 2-hop subgraph traversal, and a
       context-blending generator.

Both return: {"answer": str, "retrieved_context": list[str]}
"""

from __future__ import annotations

import difflib
import hashlib
from pathlib import Path
from typing import List, Optional

from typing_extensions import TypedDict

try:  # load credentials from a local .env if python-dotenv is installed
    from dotenv import load_dotenv

    # override=True so the project's .env wins over any stale GROQ_API_KEY that
    # may already be exported in the shell (e.g. from ~/.zshrc).
    load_dotenv(override=True)
except ImportError:  # pragma: no cover - dotenv is optional
    pass

import networkx as nx
from pydantic import BaseModel, Field

from langchain_core.documents import Document
from langchain_core.output_parsers import StrOutputParser
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.runnables import RunnablePassthrough
from langchain_text_splitters import RecursiveCharacterTextSplitter
from langchain_community.vectorstores import FAISS
from langchain_core.runnables import RunnableLambda
from langchain_nebius import ChatNebius
from langchain_community.embeddings import FastEmbedEmbeddings
from langgraph.graph import StateGraph, START, END

from config import (
    CHUNK_OVERLAP,
    CHUNK_SIZE,
    DYNAMIC_GRAPH,
    FUZZY_CUTOFF,
    GRAPH_HOPS,
    HYBRID_ENABLED,
    MODEL_EMBED,
    MODEL_LLM,
    RERANK_ENABLED,
    RERANK_FETCH_K,
    RERANK_MODEL,
    RETRIEVER_K,
    RRF_K,
    TEMPERATURE,
)
from mock_data import (
    CAMPAIGNS,
    CREATIVE_DECISIONS,
    CREATIVE_DOCUMENTS,
    CREATIVE_TALENT,
    CREATIVE_TOOLS,
    PRIMARY_LISTS,
    RELATIONSHIPS,
    SKILLS,
    TOPIC_FALLBACKS,
)

# ---------------------------------------------------------------------------
# Shared model wrappers (constructed once; API calls happen lazily on invoke)
# ---------------------------------------------------------------------------
llm = ChatNebius(model=MODEL_LLM, temperature=TEMPERATURE)
embeddings = FastEmbedEmbeddings(model_name=MODEL_EMBED)

# Fast lookup from document id -> full prose content.
DOC_CONTENT = {doc["id"]: doc["content"] for doc in CREATIVE_DOCUMENTS}

# The relation vocabulary, surfaced to the extractor LLM for guidance.
RELATION_TYPES = sorted({rel for _, rel, _ in RELATIONSHIPS})


# ===========================================================================
# PART 1 -- VECTOR RAG BASELINE
# ===========================================================================

_VECTOR_SYSTEM_PROMPT = (
    "You are an assistant answering questions about an organization using only "
    "the retrieved context below. Be precise -- name every person, project, "
    "tool, and decision the question asks about. If the context is "
    "insufficient, say so explicitly rather than guessing."
)


def _describe_person(p: dict) -> str:
    return (
        f"PERSON: {p['id']} is a {p['role']} in the {p['department']} "
        f"department. {p['bio']}"
    )


def _describe_campaign(c: dict) -> str:
    return (
        f"CAMPAIGN: {c['id']} (client: {c['client']}, year: {c['year']}). "
        f"{c['summary']}"
    )


def _describe_skill(s: dict) -> str:
    return f"SKILL: {s['id']} ({s['category']}). {s['description']}"


def _describe_tool(t: dict) -> str:
    return f"TOOL: {t['id']} by {t['vendor']}. Used for: {t['use_case']}"


def _describe_decision(d: dict) -> str:
    return (
        f"DECISION: '{d['id']}' (status: {d['status']}). Rationale: "
        f"{d['rationale']}"
    )


def _build_corpus_texts() -> List[str]:
    """Flatten every primary list into descriptive blocks, then append chunked
    document prose. Returns one flat list of strings ready for embedding."""
    texts: List[str] = []
    texts.extend(_describe_person(p) for p in CREATIVE_TALENT)
    texts.extend(_describe_campaign(c) for c in CAMPAIGNS)
    texts.extend(_describe_skill(s) for s in SKILLS)
    texts.extend(_describe_tool(t) for t in CREATIVE_TOOLS)
    texts.extend(_describe_decision(d) for d in CREATIVE_DECISIONS)

    # Documents -> LangChain Document objects -> recursive character chunks.
    docs = [
        Document(page_content=doc["content"], metadata={"source": doc["id"]})
        for doc in CREATIVE_DOCUMENTS
    ]
    splitter = RecursiveCharacterTextSplitter(
        chunk_size=CHUNK_SIZE, chunk_overlap=CHUNK_OVERLAP
    )
    chunks = splitter.split_documents(docs)
    texts.extend(chunk.page_content for chunk in chunks)
    return texts


def _format_docs(docs: List[Document]) -> str:
    return "\n\n".join(doc.page_content for doc in docs)


# Lazy singletons so we only pay the embedding cost (and build FAISS) once.
_baseline_cache: dict = {}

# On-disk FAISS cache so the (slow, hosted) corpus embedding happens ONCE and is
# reused across process restarts. Keyed on a hash of the corpus + embedding
# model, so it auto-rebuilds whenever the data or model changes.
_FAISS_CACHE_DIR = Path(__file__).parent / ".faiss_cache"


def _corpus_fingerprint(texts: List[str]) -> str:
    """Stable short hash of the corpus + embedding model identity."""
    h = hashlib.sha256()
    h.update(MODEL_EMBED.encode())
    for t in texts:
        h.update(b"\x00")
        h.update(t.encode())
    return h.hexdigest()[:16]


def _load_or_build_store(texts: List[str]) -> FAISS:
    """Load the FAISS index from disk if cached for this exact corpus + model,
    otherwise embed the corpus, persist it, and return the new store."""
    cache_path = _FAISS_CACHE_DIR / _corpus_fingerprint(texts)
    if cache_path.exists():
        return FAISS.load_local(
            str(cache_path),
            embeddings,
            allow_dangerous_deserialization=True,  # we wrote this file ourselves
        )
    store = FAISS.from_texts(texts, embedding=embeddings)
    cache_path.parent.mkdir(parents=True, exist_ok=True)
    store.save_local(str(cache_path))
    return store


# Lazy cross-encoder reranker (local FastEmbed, ONNX).
_reranker_cache: dict = {}


def _get_reranker():
    if "model" not in _reranker_cache:
        from fastembed.rerank.cross_encoder import TextCrossEncoder

        _reranker_cache["model"] = TextCrossEncoder(model_name=RERANK_MODEL)
    return _reranker_cache["model"]


def _rerank(question: str, docs: List[Document], top_n: int) -> List[Document]:
    """Cross-encoder rerank: score each candidate against the query, keep top_n."""
    if not docs:
        return docs
    scores = list(_get_reranker().rerank(question, [d.page_content for d in docs]))
    ranked = sorted(zip(scores, docs), key=lambda pair: pair[0], reverse=True)
    return [doc for _, doc in ranked[:top_n]]


# Lazy BM25 (sparse / lexical) retriever over the same corpus texts.
_bm25_cache: dict = {}


def _get_bm25(fetch_k: int):
    from langchain_community.retrievers import BM25Retriever

    if "retriever" not in _bm25_cache:
        _bm25_cache["retriever"] = BM25Retriever.from_texts(_build_corpus_texts())
    bm25 = _bm25_cache["retriever"]
    bm25.k = fetch_k
    return bm25


def _rrf_fuse(ranked_lists: List[List[Document]], top_n: int) -> List[Document]:
    """Reciprocal Rank Fusion of several ranked document lists -> top_n docs."""
    scores: dict = {}
    by_key: dict = {}
    for docs in ranked_lists:
        for rank, doc in enumerate(docs):
            key = doc.page_content
            scores[key] = scores.get(key, 0.0) + 1.0 / (RRF_K + rank)
            by_key[key] = doc
    ordered = sorted(scores, key=scores.get, reverse=True)
    return [by_key[key] for key in ordered[:top_n]]


def _get_baseline(k: int = RETRIEVER_K, rerank: bool = RERANK_ENABLED,
                  fetch_k: int = RERANK_FETCH_K, hybrid: bool = HYBRID_ENABLED):
    """Build (and cache per-config) the retriever + LCEL chain. The FAISS store
    is shared; only the retrieval strategy varies with k / rerank / fetch_k /
    hybrid, so the UI can toggle these live without re-embedding the corpus.

    Stages compose: [dense | dense+BM25 (RRF)] -> [optional rerank] -> top-k.
    """
    key = (k, rerank, fetch_k, hybrid)
    if key not in _baseline_cache:
        store = _load_or_build_store(_build_corpus_texts())
        # When a 2nd stage will trim later, fetch a wider candidate pool.
        candidate_k = fetch_k if (rerank or hybrid) else k
        dense = store.as_retriever(search_kwargs={"k": candidate_k})

        if hybrid:
            # Fuse dense (FAISS) + sparse (BM25 lexical) via RRF, then optionally
            # rerank, then keep k.
            bm25 = _get_bm25(candidate_k)

            def _retrieve(q):
                fused = _rrf_fuse([dense.invoke(q), bm25.invoke(q)],
                                  top_n=(fetch_k if rerank else k))
                return _rerank(q, fused, k) if rerank else fused

            retriever = RunnableLambda(_retrieve)
        elif rerank:
            retriever = RunnableLambda(lambda q: _rerank(q, dense.invoke(q), k))
        else:
            retriever = dense

        prompt = ChatPromptTemplate.from_messages(
            [
                ("system", _VECTOR_SYSTEM_PROMPT),
                ("human", "Context:\n{context}\n\nQuestion: {question}"),
            ]
        )
        chain = (
            {"context": retriever | _format_docs, "question": RunnablePassthrough()}
            | prompt
            | llm
            | StrOutputParser()
        )
        _baseline_cache[key] = (retriever, chain)
    return _baseline_cache[key]


def run_vector_rag_baseline(
    question: str,
    *,
    k: int = RETRIEVER_K,
    rerank: bool = RERANK_ENABLED,
    fetch_k: int = RERANK_FETCH_K,
    hybrid: bool = HYBRID_ENABLED,
) -> dict:
    """Flat vector RAG: retrieve top-k (optionally hybrid BM25+dense and/or
    cross-encoder reranked), answer."""
    retriever, chain = _get_baseline(k, rerank, fetch_k, hybrid)
    answer = chain.invoke(question)
    retrieved_docs = retriever.invoke(question)
    return {
        "answer": answer,
        "retrieved_context": [doc.page_content for doc in retrieved_docs],
    }


# ===========================================================================
# PART 1b -- METADATA-FILTERED SEARCH
# ===========================================================================
# Same dense embeddings as the Vector baseline, but each document carries
# structured metadata (its node "kind", plus facets like department / year /
# vendor). At query time an LLM infers which entity kinds the question targets
# and the retriever is constrained to ONLY those kinds -- so similarity search
# never even considers off-type chunks. This is the production pattern used by
# Pinecone/Weaviate metadata filters, shown here on the in-memory FAISS store.

# The metadata facets the demo can constrain on (node kinds drive the filter).
NODE_KINDS = list(PRIMARY_LISTS.keys())


def _build_corpus_documents() -> List[Document]:
    """Like _build_corpus_texts, but returns Documents tagged with metadata
    (kind + a type-specific facet + source) so retrieval can be filtered."""
    docs: List[Document] = []
    for p in CREATIVE_TALENT:
        docs.append(Document(page_content=_describe_person(p),
                             metadata={"kind": "person",
                                       "department": p["department"],
                                       "source": p["id"]}))
    for c in CAMPAIGNS:
        docs.append(Document(page_content=_describe_campaign(c),
                             metadata={"kind": "campaign", "client": c["client"],
                                       "year": c["year"], "source": c["id"]}))
    for s in SKILLS:
        docs.append(Document(page_content=_describe_skill(s),
                             metadata={"kind": "skill", "category": s["category"],
                                       "source": s["id"]}))
    for t in CREATIVE_TOOLS:
        docs.append(Document(page_content=_describe_tool(t),
                             metadata={"kind": "tool", "vendor": t["vendor"],
                                       "source": t["id"]}))
    for d in CREATIVE_DECISIONS:
        docs.append(Document(page_content=_describe_decision(d),
                             metadata={"kind": "decision", "status": d["status"],
                                       "source": d["id"]}))

    # Document prose -> chunks; split_documents preserves the metadata.
    raw = [
        Document(page_content=doc["content"],
                 metadata={"kind": "document", "source": doc["id"]})
        for doc in CREATIVE_DOCUMENTS
    ]
    splitter = RecursiveCharacterTextSplitter(
        chunk_size=CHUNK_SIZE, chunk_overlap=CHUNK_OVERLAP
    )
    docs.extend(splitter.split_documents(raw))
    return docs


def _docs_fingerprint(docs: List[Document]) -> str:
    """Stable short hash of the metadata-tagged corpus + embedding model."""
    h = hashlib.sha256()
    h.update(b"meta-v1")
    h.update(MODEL_EMBED.encode())
    for d in docs:
        h.update(b"\x00")
        h.update(d.page_content.encode())
        h.update(repr(sorted(d.metadata.items())).encode())
    return h.hexdigest()[:16]


_meta_cache: dict = {}


def _get_meta_store() -> FAISS:
    """Build (once, cached on disk) the metadata-aware FAISS store."""
    if "store" not in _meta_cache:
        docs = _build_corpus_documents()
        cache_path = _FAISS_CACHE_DIR / _docs_fingerprint(docs)
        if cache_path.exists():
            store = FAISS.load_local(
                str(cache_path), embeddings,
                allow_dangerous_deserialization=True,
            )
        else:
            store = FAISS.from_documents(docs, embedding=embeddings)
            cache_path.parent.mkdir(parents=True, exist_ok=True)
            store.save_local(str(cache_path))
        _meta_cache["store"] = store
    return _meta_cache["store"]


# --- LLM filter extractor: which entity kinds does the question target? -----
class MetadataFilter(BaseModel):
    """Structured metadata filter inferred from a question."""

    kinds: List[str] = Field(
        default_factory=list,
        description=(
            "The entity KINDS the question is about, used to restrict retrieval. "
            "Choose only from: " + ", ".join(NODE_KINDS) + ". Include every kind "
            "the answer would need (e.g. a 'who approved X' question needs person "
            "and decision). ALSO include 'document' whenever the question involves "
            "relationships, approvals, or who-did-what, because those connecting "
            "facts live in narrative prose. Leave empty only if truly "
            "unconstrained."
        ),
    )


_meta_filter_prompt = ChatPromptTemplate.from_messages(
    [
        ("system",
         "You translate a question about a creative-media agency into a metadata "
         "filter for retrieval. Identify which entity kinds ({kinds}) the answer "
         "requires so search can be restricted to them."),
        ("human", "Question: {question}"),
    ]
)
_meta_filter_chain = _meta_filter_prompt | llm.with_structured_output(MetadataFilter)


def infer_metadata_kinds(question: str) -> List[str]:
    """LLM-infer the entity kinds a question targets (deduped, validated)."""
    try:
        result: MetadataFilter = _meta_filter_chain.invoke(
            {"question": question, "kinds": ", ".join(NODE_KINDS)}
        )
    except Exception:  # pragma: no cover - inference is best-effort
        return []
    seen, out = set(), []
    for k in result.kinds:
        kl = k.strip().lower()
        if kl in NODE_KINDS and kl not in seen:
            seen.add(kl)
            out.append(kl)
    return out


_meta_gen_chain = (
    ChatPromptTemplate.from_messages(
        [
            ("system", _VECTOR_SYSTEM_PROMPT),
            ("human", "Context:\n{context}\n\nQuestion: {question}"),
        ]
    )
    | llm
    | StrOutputParser()
)


def run_metadata_filtered_search(
    question: str,
    *,
    k: int = RETRIEVER_K,
    kinds: Optional[List[str]] = None,
) -> dict:
    """Dense retrieval constrained to the entity kinds the question targets.

    `kinds=None` -> infer the filter from the question with the LLM; pass an
    explicit list to force it (e.g. from a UI control). Returns the usual
    {answer, retrieved_context} plus `applied_filter` for transparency.
    """
    store = _get_meta_store()
    applied = (
        [k_ for k_ in kinds if k_ in NODE_KINDS]
        if kinds is not None
        else infer_metadata_kinds(question)
    )
    flt = {"kind": applied} if applied else None
    # fetch_k spans the whole corpus so the filter can find the top-k in-kind.
    fetch_k = store.index.ntotal
    docs = store.similarity_search(question, k=k, filter=flt, fetch_k=fetch_k)

    answer = _meta_gen_chain.invoke(
        {"context": _format_docs(docs), "question": question}
    )
    return {
        "answer": answer,
        "retrieved_context": [d.page_content for d in docs],
        "applied_filter": applied,
    }


# ===========================================================================
# PART 2 -- STATEFUL GRAPHRAG (LangGraph + NetworkX)
# ===========================================================================

_GRAPH_SYSTEM_PROMPT = (
    "You are an assistant answering questions about an organization. Treat the "
    "structured graph facts as the primary source of truth and use document "
    "snippets only for supporting prose detail. Be precise -- name every "
    "person, project, tool, and decision the question asks about. If the "
    "context is insufficient, say so explicitly rather than guessing."
)


def _build_graph() -> nx.MultiDiGraph:
    """Construct the directed knowledge graph.

    Two ingestion modes (selected by ``DYNAMIC_GRAPH``):

    * curated (default) -- read the hand-authored ``RELATIONSHIPS`` table and
      decorate each node with the properties from its source list;
    * dynamic           -- discover the edges from raw briefs at runtime with an
      LLM (``graph_builder.build_graph_from_briefs``). Realistic ingestion: no
      curated relationship table is consulted for the edges.
    """
    if DYNAMIC_GRAPH:
        from graph_builder import build_graph_from_briefs

        return build_graph_from_briefs()

    g = nx.MultiDiGraph()

    # Add nodes with rich properties so downstream prompts can describe them.
    for kind, items in PRIMARY_LISTS.items():
        for item in items:
            node_id = item["id"]
            props = {k: v for k, v in item.items() if k != "id"}
            g.add_node(node_id, kind=kind, **props)

    # Add directed, typed edges. add_edge will auto-create any node that was
    # not already declared above (keeps the graph robust to data drift).
    for source, relation, target in RELATIONSHIPS:
        g.add_edge(source, target, relation=relation)

    return g


GRAPH = _build_graph()
# Lowercase index for fast/fuzzy node matching.
_NODE_LOWER = {nid.lower(): nid for nid in GRAPH.nodes()}


# --- Pydantic schema for structured extraction (Node 1) --------------------
class ExtractedQuery(BaseModel):
    """Structured view of a natural-language question."""

    keywords: List[str] = Field(
        default_factory=list,
        description=(
            "All concrete entities mentioned or strongly implied by the "
            "question: people, campaigns/projects, skills, tools, and "
            "decisions. Use the most specific noun phrases possible."
        ),
    )
    relations: List[str] = Field(
        default_factory=list,
        description=(
            "Relationship types the question is probing. Choose from: "
            + ", ".join(RELATION_TYPES)
        ),
    )


# --- LangGraph state -------------------------------------------------------
class GraphRAGState(TypedDict):
    question: str
    extracted_entities: List[str]
    extracted_relations: List[str]
    seed_nodes: List[str]
    graph_facts: List[str]
    document_contexts: List[str]
    final_answer: str


# --- Node 1: LLM extractor -------------------------------------------------
_extractor_prompt = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You extract structured search terms from a question about a "
            "creative-media agency. Identify the concrete entities to look up "
            "and the relationship types being probed. Known relationship "
            "types: {relations}.",
        ),
        ("human", "Question: {question}"),
    ]
)
_extractor_chain = _extractor_prompt | llm.with_structured_output(ExtractedQuery)


def extract_entities_node(state: GraphRAGState) -> dict:
    """Node 1 -- LLM structured extraction of keywords + relation types."""
    result: ExtractedQuery = _extractor_chain.invoke(
        {"question": state["question"], "relations": ", ".join(RELATION_TYPES)}
    )
    return {
        "extracted_entities": result.keywords,
        "extracted_relations": result.relations,
    }


# --- Node 2: linker + 2-hop subgraph traversal -----------------------------
def _match_to_nodes(keywords: List[str], question: str) -> set:
    """Resolve free-text keywords to canonical graph node ids using exact,
    substring, fuzzy-character, and TOPIC_FALLBACKS strategies."""
    seeds: set = set()
    q_lower = question.lower()

    for raw in keywords:
        kw = raw.lower().strip()
        if not kw:
            continue

        # 1) exact id match
        if kw in _NODE_LOWER:
            seeds.add(_NODE_LOWER[kw])
            continue

        # 2) substring match in either direction
        substring_hits = [
            nid for low, nid in _NODE_LOWER.items() if kw in low or low in kw
        ]
        if substring_hits:
            seeds.update(substring_hits)
            continue

        # 3) fuzzy character similarity
        close = difflib.get_close_matches(
            kw, list(_NODE_LOWER.keys()), n=1, cutoff=FUZZY_CUTOFF
        )
        if close:
            seeds.add(_NODE_LOWER[close[0]])
            continue

        # 4) colloquial topic fallback
        for topic, node_id in TOPIC_FALLBACKS.items():
            if topic in kw or kw in topic:
                seeds.add(node_id)

    # 5) safety net -- scan the whole question against the fallback phrases so
    #    that even a weak extraction still anchors onto the right subgraph.
    for topic, node_id in TOPIC_FALLBACKS.items():
        if topic in q_lower:
            seeds.add(node_id)

    return {s for s in seeds if s in GRAPH}


def _bfs_n_hop(seeds: set, hops: int) -> set:
    """Breadth-first expansion outward from `seeds`, following both successor
    and predecessor edges (treating the directed graph as undirected for
    reachability) up to `hops` levels."""
    visited = set(seeds)
    frontier = set(seeds)
    for _ in range(hops):
        next_frontier: set = set()
        for node in frontier:
            if node not in GRAPH:
                continue
            next_frontier.update(GRAPH.successors(node))
            next_frontier.update(GRAPH.predecessors(node))
        next_frontier -= visited
        visited |= next_frontier
        frontier = next_frontier
        if not frontier:
            break
    return visited


def link_and_traverse_node(state: GraphRAGState) -> dict:
    """Node 2 -- match keywords to node ids, run a 2-hop traversal, and gather
    both the typed edge facts and any document prose hanging off the path."""
    seeds = _match_to_nodes(state["extracted_entities"], state["question"])
    subgraph_nodes = _bfs_n_hop(seeds, GRAPH_HOPS)

    # Collect every typed edge whose endpoints both lie within the subgraph.
    graph_facts: List[str] = []
    seen_edges = set()
    for u, v, data in GRAPH.edges(data=True):
        if u in subgraph_nodes and v in subgraph_nodes:
            fact = f"{u} --[{data['relation']}]--> {v}"
            if fact not in seen_edges:
                seen_edges.add(fact)
                graph_facts.append(fact)

    # Grab prose for any CREATIVE_DOCUMENTS nodes encountered on the path.
    document_contexts = [
        DOC_CONTENT[node] for node in subgraph_nodes if node in DOC_CONTENT
    ]

    return {
        "seed_nodes": sorted(seeds),
        "graph_facts": graph_facts,
        "document_contexts": document_contexts,
    }


# --- Node 3: context blender + generator -----------------------------------
_generator_prompt = ChatPromptTemplate.from_messages(
    [
        ("system", _GRAPH_SYSTEM_PROMPT),
        (
            "human",
            "STRUCTURED GRAPH FACTS (primary source of truth):\n{graph_facts}\n\n"
            "SUPPORTING DOCUMENT SNIPPETS:\n{documents}\n\n"
            "Question: {question}",
        ),
    ]
)
_generator_chain = _generator_prompt | llm | StrOutputParser()


_REFUSAL_MESSAGE = (
    "I don't have enough information to answer that. No matching entities or "
    "relationships were found in the knowledge graph, and no supporting "
    "documents were retrieved."
)


def generate_answer_node(state: GraphRAGState) -> dict:
    """Node 3 -- blend the traversed graph paths and document prose into one
    structured context window, then generate the final grounded answer."""
    graph_facts = state["graph_facts"]
    documents = state["document_contexts"]

    # Deterministic refusal: with an empty context window there is nothing to
    # ground on, so return a clean refusal WITHOUT calling the LLM -- the model
    # never gets a chance to invent relational facts.
    if not graph_facts and not documents:
        return {"final_answer": _REFUSAL_MESSAGE}

    facts_block = (
        "\n".join(f"- {fact}" for fact in graph_facts)
        if graph_facts
        else "(no graph facts matched)"
    )
    docs_block = (
        "\n\n".join(documents) if documents else "(no supporting documents)"
    )

    answer = _generator_chain.invoke(
        {
            "graph_facts": facts_block,
            "documents": docs_block,
            "question": state["question"],
        }
    )
    return {"final_answer": answer}


# --- Assemble + compile the StateGraph -------------------------------------
def _build_graph_app():
    workflow = StateGraph(GraphRAGState)
    workflow.add_node("extract", extract_entities_node)
    workflow.add_node("link", link_and_traverse_node)
    workflow.add_node("generate", generate_answer_node)

    workflow.add_edge(START, "extract")
    workflow.add_edge("extract", "link")
    workflow.add_edge("link", "generate")
    workflow.add_edge("generate", END)

    return workflow.compile()


_graph_app = _build_graph_app()


def run_graph_rag_pipeline(question: str) -> dict:
    """Run the compiled LangGraph machine end-to-end for one question."""
    final_state = _graph_app.invoke({"question": question})
    retrieved = list(final_state.get("graph_facts", [])) + list(
        final_state.get("document_contexts", [])
    )
    return {
        "answer": final_state.get("final_answer", ""),
        "retrieved_context": retrieved,
    }


# ---------------------------------------------------------------------------
# Manual smoke test:  python app.py
# ---------------------------------------------------------------------------
if __name__ == "__main__":
    q = (
        "Who approved the creative decision to switch to virtual sets on the "
        "Lumina Electric SUV campaign, and what specialized software tool did "
        "that decision involve?"
    )
    print("=" * 70)
    print("QUESTION:", q)
    print("\n--- VECTOR RAG BASELINE ---")
    print(run_vector_rag_baseline(q)["answer"])
    print("\n--- GRAPHRAG PIPELINE ---")
    print(run_graph_rag_pipeline(q)["answer"])
