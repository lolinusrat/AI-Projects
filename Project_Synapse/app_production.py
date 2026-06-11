"""Project Synapse -- PRODUCTION execution engine (Pinecone + Neo4j).

The production counterpart to app.py. Same two-pipeline contract, but backed by
enterprise services instead of in-memory FAISS / NetworkX:

    run_vector_rag_production(question)  -> Pinecone vector RAG (LCEL)
    run_graph_rag_production(question)   -> LangGraph + native Neo4j 2-hop Cypher

Both return: {"answer": str, "retrieved_context": list[str]}

Providers
---------
    Embeddings  : local FastEmbed bge-small (no key; must match the seeded index)
    Vector DB   : Pinecone ("project-synapse")
    Graph DB    : Neo4j (LangChain Neo4jGraph wrapper)
    Generation  : Nebius Llama-3.3-70B (project standard)

Env (.env): PINECONE_API_KEY, NEO4J_URI, NEO4J_USERNAME, NEO4J_PASSWORD,
            NEBIUS_API_KEY   (embeddings are local -> no embedding key needed)

Packages: uv add pinecone langchain-pinecone langchain-neo4j neo4j
Run a smoke test:  uv run python app_production.py
"""

from __future__ import annotations

import os
import re
from typing import List

from typing_extensions import TypedDict

from dotenv import load_dotenv
from pydantic import BaseModel, Field

from langchain_core.output_parsers import StrOutputParser
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.runnables import RunnablePassthrough
from langchain_pinecone import PineconeVectorStore
from langchain_neo4j import Neo4jGraph
from langchain_nebius import ChatNebius
from langgraph.graph import StateGraph, START, END

from config import MODEL_EMBED_PROD, MODEL_LLM, TEMPERATURE
from embeddings_factory import make_embeddings
from mock_data import RELATIONSHIPS, TOPIC_FALLBACKS

load_dotenv(override=True)

# ---------------------------------------------------------------------------
# Shared handles
# ---------------------------------------------------------------------------
PINECONE_INDEX = os.getenv("PINECONE_INDEX", "project-synapse")
EMBED_MODEL = os.getenv("PINECONE_EMBED_MODEL", MODEL_EMBED_PROD)

llm = ChatNebius(model=MODEL_LLM, temperature=TEMPERATURE)
embeddings = make_embeddings(EMBED_MODEL)

# Relation vocabulary surfaced to the extractor (derived from the seed data).
RELATION_TYPES = sorted({rel for _, rel, _ in RELATIONSHIPS})


# ===========================================================================
# PART 1 -- ENTERPRISE PINECONE VECTOR RAG
# ===========================================================================
_VECTOR_SYSTEM_PROMPT = (
    "You are an assistant answering questions about an organization using only "
    "the retrieved context below. Be precise -- name every person, project, "
    "tool, and decision the question asks about. If the context is "
    "insufficient, say so explicitly rather than guessing."
)

_vector_cache: dict = {}


def _format_docs(docs) -> str:
    return "\n\n".join(doc.page_content for doc in docs)


def _get_vector_chain():
    """Build (once) the Pinecone-backed retriever + LCEL generation chain."""
    if "chain" not in _vector_cache:
        store = PineconeVectorStore.from_existing_index(
            index_name=PINECONE_INDEX,
            embedding=embeddings,
            text_key="text",
        )
        retriever = store.as_retriever(search_kwargs={"k": 3})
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
        _vector_cache["retriever"] = retriever
        _vector_cache["chain"] = chain
    return _vector_cache["retriever"], _vector_cache["chain"]


def run_vector_rag_production(question: str) -> dict:
    """Vector RAG against the live Pinecone index (top-3 retrieval)."""
    retriever, chain = _get_vector_chain()
    answer = chain.invoke(question)
    retrieved_docs = retriever.invoke(question)
    return {
        "answer": answer,
        "retrieved_context": [doc.page_content for doc in retrieved_docs],
    }


# ===========================================================================
# PART 2 -- PRODUCTION LANGGRAPH + NEO4J WORKFLOW
# ===========================================================================
_GRAPH_SYSTEM_PROMPT = (
    "You are an assistant answering questions about an organization. Treat the "
    "structured graph facts as the primary source of truth and use document "
    "snippets only for supporting prose detail. Be precise -- name every "
    "person, project, tool, and decision the question asks about. If the "
    "context is insufficient, say so explicitly rather than guessing."
)

# Live Neo4j handle (LangChain primitive), built lazily so the module imports
# without Neo4j creds and the Pinecone pipeline can run independently.
# .query() returns list[dict].
_graph_db_cache: dict = {}


def _get_graph_db() -> Neo4jGraph:
    if "db" not in _graph_db_cache:
        _graph_db_cache["db"] = Neo4jGraph(
            url=os.getenv("NEO4J_URI"),
            username=os.getenv("NEO4J_USERNAME"),
            password=os.getenv("NEO4J_PASSWORD"),
            # Aura names each instance's database (e.g. "771a851d"), not "neo4j".
            database=os.getenv("NEO4J_DATABASE", "neo4j"),
        )
    return _graph_db_cache["db"]

# Native 2-hop traversal from an anchor node (undirected so it follows
# both incoming and outgoing typed edges).
_TWO_HOP_CYPHER = """
MATCH (n {id: $entity_id})-[r1]-(m)-[r2]-(p)
RETURN n.id AS n, type(r1) AS r1, m.id AS m, type(r2) AS r2, p.id AS p
LIMIT 20
"""

# Fuzzy anchor lookup: match any node whose id contains one of the query words
# (word-level CONTAINS), so multi-word phrases like "Lumina Electric SUV
# campaign" still anchor onto "Lumina Electric SUV Global Launch".
_FUZZY_CYPHER = (
    "UNWIND $words AS w "
    "MATCH (n) WHERE toLower(n.id) CONTAINS w "
    "RETURN DISTINCT n.id AS id LIMIT 25"
)

# Generic words that shouldn't drive matching (they'd over-match or no-match).
_STOPWORDS = {
    "the", "and", "for", "with", "what", "who", "which", "that", "this",
    "creative", "decision", "decisions", "project", "projects", "campaign",
    "campaigns", "software", "tool", "tools", "skill", "skills", "team",
    "teams", "talent", "previous", "historical", "based", "using", "use",
    "involve", "involved", "approved", "approve", "proposed", "propose",
    "gave", "final", "approval", "spin", "need",
}

# Pull document bodies for any node ids encountered on the paths.
_DOC_CYPHER = (
    "MATCH (d:Document) WHERE d.id IN $ids RETURN d.id AS id, d.content AS content"
)


# --- Pydantic schema for structured extraction (Node 1, identical to app.py)
class ExtractedQuery(BaseModel):
    """Structured view of a natural-language question."""

    keywords: List[str] = Field(
        default_factory=list,
        description=(
            "All concrete entities mentioned or implied by the question: "
            "people, campaigns/projects, skills, tools, and decisions. Use the "
            "most specific noun phrases possible."
        ),
    )
    relations: List[str] = Field(
        default_factory=list,
        description=(
            "Relationship types the question is probing. Choose from: "
            + ", ".join(RELATION_TYPES)
        ),
    )


class GraphRAGState(TypedDict):
    question: str
    extracted_entities: List[str]
    extracted_relations: List[str]
    seed_nodes: List[str]
    graph_facts: List[str]
    document_contexts: List[str]
    final_answer: str


# --- Node 1: LLM extractor (unchanged design) ------------------------------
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


# --- Node 2: Linker + native Neo4j 2-hop traversal -------------------------
def link_and_traverse_node(state: GraphRAGState) -> dict:
    """Node 2 -- fuzzy-match keywords to anchor nodes in Neo4j, run a native
    2-hop Cypher traversal from each, and collect path facts + document text."""
    graph_db = _get_graph_db()
    question_lower = state["question"].lower()

    # 1) Word-level fuzzy lookup in Neo4j: split keywords into significant words.
    words = set()
    for term in state["extracted_entities"]:
        for word in re.findall(r"[a-z0-9]+", (term or "").lower()):
            if len(word) >= 4 and word not in _STOPWORDS:
                words.add(word)

    anchors: List[str] = []
    if words:
        for row in graph_db.query(_FUZZY_CYPHER, {"words": sorted(words)}):
            anchors.append(row["id"])

    # 2) Colloquial topic fallbacks (e.g. "virtual sets" -> the decision node),
    #    matched against both the keywords and the whole question.
    haystacks = [question_lower] + [
        (t or "").lower() for t in state["extracted_entities"]
    ]
    for phrase, node_id in TOPIC_FALLBACKS.items():
        if any(phrase in h for h in haystacks):
            anchors.append(node_id)

    anchors = list(dict.fromkeys(anchors))  # dedupe, preserve order

    # 2-hop traversal from each anchor.
    graph_facts: List[str] = []
    seen_facts = set()
    encountered_ids = set(anchors)
    for entity_id in anchors:
        for row in graph_db.query(_TWO_HOP_CYPHER, {"entity_id": entity_id}):
            encountered_ids.update([row["n"], row["m"], row["p"]])
            fact = (
                f"{row['n']} --[{row['r1']}]-- {row['m']} "
                f"--[{row['r2']}]-- {row['p']}"
            )
            if fact not in seen_facts:
                seen_facts.add(fact)
                graph_facts.append(fact)

    # Pull prose for any Document nodes on the paths.
    document_contexts: List[str] = []
    if encountered_ids:
        for row in graph_db.query(_DOC_CYPHER, {"ids": list(encountered_ids)}):
            if row.get("content"):
                document_contexts.append(row["content"])

    return {
        "seed_nodes": anchors,
        "graph_facts": graph_facts,
        "document_contexts": document_contexts,
    }


# --- Node 3: Context blender + generator -----------------------------------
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
    """Node 3 -- blend Cypher path results + document payloads, then generate."""
    facts = state["graph_facts"]
    docs = state["document_contexts"]

    # Deterministic refusal: empty context window -> clean refusal, no LLM call,
    # so the model cannot invent relational facts for unmatched queries.
    if not facts and not docs:
        return {"final_answer": _REFUSAL_MESSAGE}

    facts_block = (
        "\n".join(f"- {f}" for f in facts) if facts else "(no graph facts matched)"
    )
    docs_block = "\n\n".join(docs) if docs else "(no supporting documents)"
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


def run_graph_rag_production(question: str) -> dict:
    """Run the Neo4j-backed LangGraph machine end-to-end for one question."""
    final_state = _graph_app.invoke({"question": question})
    retrieved = list(final_state.get("graph_facts", [])) + list(
        final_state.get("document_contexts", [])
    )
    return {
        "answer": final_state.get("final_answer", ""),
        "retrieved_context": retrieved,
    }


# ---------------------------------------------------------------------------
# Smoke test:  python app_production.py   (requires seeded Pinecone + Neo4j)
# ---------------------------------------------------------------------------
if __name__ == "__main__":
    q = (
        "Who approved the creative decision to switch to virtual sets on the "
        "Lumina Electric SUV campaign, and what specialized software tool did "
        "that decision involve?"
    )
    print("QUESTION:", q)
    print("\n--- PINECONE VECTOR RAG ---")
    print(run_vector_rag_production(q)["answer"])
    print("\n--- NEO4J GRAPHRAG ---")
    print(run_graph_rag_production(q)["answer"])
