"""Project Synapse -- Streamlit presentation layer.

A side-by-side workspace that runs the same question through the flat Vector
RAG baseline and the stateful GraphRAG pipeline so the multi-hop difference is
visible at a glance.

Run:  streamlit run ui.py
"""

from __future__ import annotations

import re

import networkx as nx
import streamlit as st
import streamlit.components.v1 as components
from langchain_core.callbacks import get_usage_metadata_callback
from pyvis.network import Network

from app import (
    GRAPH,
    NODE_KINDS,
    run_graph_rag_pipeline,
    run_metadata_filtered_search,
    run_vector_rag_baseline,
)
from community import build_community_summaries, run_global_graph_rag
from compare import SCENARIOS, _flatten_output, _is_refusal, _judge
from config import HYBRID_ENABLED, RERANK_ENABLED, RERANK_FETCH_K, RETRIEVER_K

# Map each benchmark question -> its gold targets / refusal flag.
_TARGETS = {s["question"]: s["targets"] for s in SCENARIOS}
_EXPECT_REFUSAL = {s["question"]: s.get("expect_refusal", False) for s in SCENARIOS}

# Parses the "A --[RELATION]--> B" fact strings emitted by the GraphRAG pipeline.
_FACT_RE = re.compile(r"^\s*(.*?)\s*--\[(.*?)\]-->\s*(.*?)\s*$")

# Node colors keyed by the "kind" attribute stored on the live knowledge graph.
_KIND_COLORS = {
    "person": "#4FC3F7",    # blue
    "campaign": "#FFB74D",  # orange
    "skill": "#81C784",     # green
    "tool": "#BA68C8",      # purple
    "decision": "#E57373",  # red
    "document": "#90A4AE",  # grey
}


def _legend_html() -> str:
    """Color swatch legend for the PyVis node kinds."""
    items = "".join(
        f'<span style="margin-right:14px;white-space:nowrap;">'
        f'<span style="display:inline-block;width:11px;height:11px;'
        f'background:{color};border-radius:2px;margin-right:5px;'
        f'vertical-align:middle;"></span>{kind.capitalize()}</span>'
        for kind, color in _KIND_COLORS.items()
    )
    return f'<div style="font-size:12px;line-height:2;">{items}</div>'


def _subgraph_from_facts(graph_paths: list[str]) -> nx.MultiDiGraph:
    """Parse the flattened fact strings back into a NetworkX subgraph for viz."""
    sub = nx.MultiDiGraph()
    for fact in graph_paths:
        match = _FACT_RE.match(fact)
        if not match:
            continue
        source, relation, target = (g.strip() for g in match.groups())
        sub.add_node(source)
        sub.add_node(target)
        sub.add_edge(source, target, label=relation)
    return sub


def render_graph_paths(graph_paths: list[str]) -> None:
    """Render the live 2-hop traversal as an interactive PyVis network."""
    sub = _subgraph_from_facts(graph_paths)
    if sub.number_of_nodes() == 0:
        st.info("No graph paths to visualize for this question.")
        return

    net = Network(
        height="400px",
        width="100%",
        bgcolor="#1a1a1a",
        font_color="white",
        directed=True,
    )

    # Nodes -- color by their kind on the canonical knowledge graph.
    for node in sub.nodes():
        kind = GRAPH.nodes.get(node, {}).get("kind", "")
        net.add_node(
            node,
            label=node,
            color=_KIND_COLORS.get(kind, "#FFFFFF"),
            title=f"{kind or 'node'}: {node}",
        )

    # Edges -- label each with its relationship type.
    for source, target, data in sub.edges(data=True):
        rel = data.get("label", "")
        net.add_edge(source, target, label=rel, title=rel)

    # Clean force-directed physics layout.
    net.force_atlas_2based()

    net.save_graph("temp_graph.html")
    with open("temp_graph.html", "r", encoding="utf-8") as fh:
        html_data = fh.read()
    components.html(html_data, height=410)

    # Legend + traversal vs. full-graph size.
    st.markdown(_legend_html(), unsafe_allow_html=True)
    st.caption(
        f"Traversed **{sub.number_of_nodes()} nodes / {sub.number_of_edges()} "
        f"edges** of the full knowledge graph "
        f"(**{GRAPH.number_of_nodes()} nodes · {GRAPH.number_of_edges()} "
        f"relationships**)."
    )

st.set_page_config(
    page_title="Project Synapse: Creative Media GraphRAG Workspace",
    layout="wide",
)

st.title("Project Synapse: Creative Media GraphRAG Workspace")
st.caption(
    "Flat Vector RAG vs. stateful GraphRAG over a synthetic creative-agency "
    "knowledge base. Click a scenario to run both pipelines side by side."
)
st.caption(
    f"📊 Knowledge graph: **{GRAPH.number_of_nodes()} nodes** · "
    f"**{GRAPH.number_of_edges()} relationships**"
)


# Cache so repeated clicks on the same question don't re-hit the API.
@st.cache_data(show_spinner=False)
def _evaluate_pipeline(
    pipeline_name: str, question: str, k: int, rerank: bool, hybrid: bool,
    meta_kinds: tuple = (),
) -> dict:
    """Run one pipeline and score it: recall (vs gold targets), faithfulness +
    relevance (LLM judge), and token usage. Cached per (pipeline, question,
    k, rerank, hybrid, meta_kinds) so the sidebar controls invalidate the cache."""
    with get_usage_metadata_callback() as cb:
        if pipeline_name == "vector":
            result = run_vector_rag_baseline(question, k=k, rerank=rerank, hybrid=hybrid)
        elif pipeline_name == "metadata":
            # empty override -> let the pipeline infer the filter from the question
            result = run_metadata_filtered_search(
                question, k=k, kinds=(list(meta_kinds) or None)
            )
        else:  # graph pipeline ignores k / rerank / hybrid
            result = run_graph_rag_pipeline(question)
    tokens = sum(u.get("total_tokens", 0) for u in cb.usage_metadata.values())
    applied_filter = result.get("applied_filter")

    # Out-of-bounds scenario: success = a clean refusal; skip recall + judge.
    if _EXPECT_REFUSAL.get(question):
        refused = _is_refusal(result.get("answer", ""))
        return {
            "answer": result["answer"],
            "retrieved_context": result.get("retrieved_context", []),
            "applied_filter": applied_filter,
            "tokens": tokens,
            "is_refusal": True,
            "refused": refused,
            "recall": None,
            "hits": [],
            "n_hits": 0,
            "n_targets": 0,
            "faithfulness": None,
            "relevance": None,
        }

    targets = _TARGETS.get(question, [])
    blob = _flatten_output(result)
    hits = [t for t in targets if t.lower() in blob]
    recall = 100.0 * len(hits) / len(targets) if targets else None

    verdict = _judge(question, result)
    return {
        "answer": result["answer"],
        "retrieved_context": result.get("retrieved_context", []),
        "applied_filter": applied_filter,
        "tokens": tokens,
        "is_refusal": False,
        "refused": None,
        "recall": recall,
        "hits": hits,
        "n_hits": len(hits),
        "n_targets": len(targets),
        "faithfulness": verdict.faithfulness if verdict else None,
        "relevance": verdict.relevance if verdict else None,
    }


@st.cache_data(show_spinner=False)
def _run_global(question: str) -> dict:
    """Global GraphRAG (map-reduce over community summaries), token-counted."""
    with get_usage_metadata_callback() as cb:
        result = run_global_graph_rag(question)
    result["tokens"] = sum(
        u.get("total_tokens", 0) for u in cb.usage_metadata.values()
    )
    return result


@st.cache_data(show_spinner=False)
def _community_overview() -> list[dict]:
    """Community detection + summaries (cached on disk by community.py too)."""
    return [s.model_dump() for s in build_community_summaries()]


def _pct(value) -> str:
    return "—" if value is None else f"{value:.0f}%"


def _recall_cell(res: dict) -> str:
    if res["recall"] is None:
        return "—"
    return f"{res['recall']:.0f}% ({res['n_hits']}/{res['n_targets']})"


def _scenario_score(res: dict) -> float:
    """A scenario's success %: entity recall, or 100/0 for a (non-)refusal."""
    if res.get("is_refusal"):
        return 100.0 if res.get("refused") else 0.0
    return res["recall"] if res["recall"] is not None else 0.0


def _render_aggregate(k: int, rerank: bool, hybrid: bool,
                      meta_on: bool = False, meta_kinds: tuple = ()) -> None:
    """Run all scenarios through every active pipeline and show per-scenario +
    suite aggregate (the same numbers as compare.py, under the current settings).

    The Metadata-Filtered pipeline is included only when `meta_on` is set."""
    names = ["Vector RAG", "GraphRAG"] + (["Metadata-Filtered"] if meta_on else [])
    agg = {n: {"score": [], "faith": [], "rel": [], "tokens": 0} for n in names}

    def _cell(ev):
        if ev.get("is_refusal"):
            return "Refused ✅" if ev.get("refused") else "Answered ❌"
        return _recall_cell(ev)

    per_rows = ""
    for s in SCENARIOS:
        q = s["question"]
        evals = {
            "Vector RAG": _evaluate_pipeline("vector", q, k, rerank, hybrid),
            "GraphRAG": _evaluate_pipeline("graph", q, k, rerank, hybrid),
        }
        if meta_on:
            evals["Metadata-Filtered"] = _evaluate_pipeline(
                "metadata", q, k, rerank, hybrid, meta_kinds)
        for name in names:
            ev = evals[name]
            agg[name]["score"].append(_scenario_score(ev))
            if ev["faithfulness"] is not None:
                agg[name]["faith"].append(ev["faithfulness"])
            if ev["relevance"] is not None:
                agg[name]["rel"].append(ev["relevance"])
            agg[name]["tokens"] += ev["tokens"]
        per_rows += f"| {s['id']} | " + " | ".join(
            _cell(evals[n]) for n in names) + " |\n"

    st.markdown("### 📋 Full suite — all scenarios")
    head_labels = {"Vector RAG": "🔎 Vector RAG", "GraphRAG": "🕸️ GraphRAG",
                   "Metadata-Filtered": "🏷️ Metadata-Filtered"}
    header = "| Scenario | " + " | ".join(head_labels[n] for n in names) + " |\n"
    header += "|---|" + "---|" * len(names) + "\n"
    st.markdown(header + per_rows)

    def _avg(xs):
        return sum(xs) / len(xs) if xs else None

    st.markdown("#### Aggregate (averaged over the suite)")
    rows = ""
    for name in names:
        st_ = agg[name]
        rows += (
            f"| {name} | {_avg(st_['score']):.1f}% | {_pct(_avg(st_['faith']))} "
            f"| {_pct(_avg(st_['rel']))} | {st_['tokens']:,} |\n"
        )
    st.markdown(
        "| Pipeline | Recall | Faithfulness | Relevance | Tokens |\n"
        "|---|---|---|---|---|\n" + rows
    )
    st.caption(
        "Recall averages entity-recall + refusal-correctness; Faithfulness / "
        "Relevance exclude the refusal scenario. Per-scenario values differ from "
        "this average — e.g. Scenario 2 alone may be 100% while the suite is lower."
    )


# ---------------------------------------------------------------------------
# Sidebar: live Vector RAG retrieval controls (the reranking experiment).
# ---------------------------------------------------------------------------
with st.sidebar:
    st.header("Query mode")
    query_mode = st.radio(
        "GraphRAG search type",
        ("Local (2-hop traversal)", "Global (community summaries)"),
        help="Local anchors on the entities named in a question and explores "
             "their 2-hop neighbourhood. Global detects graph communities, "
             "summarizes each, then map-reduces those reports — for corpus-wide "
             "questions no single entity can anchor.",
    )
    global_mode = query_mode.startswith("Global")
    st.divider()

    st.header("Vector RAG retrieval")
    hybrid_on = st.toggle(
        "Hybrid (BM25 + dense)",
        value=HYBRID_ENABLED,
        help="Fuse lexical (BM25) and dense candidates via Reciprocal Rank Fusion.",
    )
    rerank_on = st.toggle(
        "Cross-encoder rerank",
        value=RERANK_ENABLED,
        help=f"Retrieve {RERANK_FETCH_K} candidates, rerank with a local "
             "cross-encoder, keep top-k.",
    )
    top_k = st.slider("Top-k chunks → LLM", min_value=1, max_value=8, value=RETRIEVER_K)

    stages = []
    stages.append("BM25+dense (RRF)" if hybrid_on else "dense similarity")
    if rerank_on:
        stages.append("cross-encoder rerank")
    st.caption("🔎 Vector: " + " → ".join(stages) + f" → top-{top_k}")
    st.caption("🕸️ GraphRAG ignores these — it traverses graph edges.")

    st.divider()
    st.header("Metadata-Filtered Search")
    meta_on = st.toggle(
        "Add as 3rd pipeline",
        value=False,
        help="Dense retrieval constrained to only the entity kinds the question "
             "targets (Pinecone/Weaviate-style metadata filter).",
    )
    meta_kinds_override = st.multiselect(
        "Force kinds (empty = LLM-inferred per question)",
        options=NODE_KINDS,
        default=[],
        disabled=not meta_on,
        help="Leave empty to let an LLM infer which kinds to filter on from each "
             "question; or pin specific kinds here.",
    )
    if meta_on:
        forced = ", ".join(meta_kinds_override) if meta_kinds_override else "auto (LLM-inferred)"
        st.caption(f"🏷️ Metadata: filter kind ∈ {{{forced}}} → dense top-{top_k}")

# Hashable filter for the metadata pipeline's cache key (empty = LLM-inferred).
meta_kinds_tuple = tuple(sorted(meta_kinds_override))

# ---------------------------------------------------------------------------
# GLOBAL MODE: community-summary map-reduce over corpus-wide questions.
# ---------------------------------------------------------------------------
if global_mode:
    st.subheader("🌐 Global Graph Query")
    st.caption(
        "Detects communities in the knowledge graph, summarizes each, then "
        "map-reduces those reports to answer questions that span the whole "
        "corpus — beyond what a single 2-hop traversal can reach."
    )

    _EXAMPLES = [
        "Summarize the major operational bottlenecks across all Q4 projects.",
        "Which skills and tools recur across the agency's immersive work?",
        "Who are the key approvers and what kinds of decisions do they own?",
    ]
    ex_cols = st.columns(len(_EXAMPLES))
    for col, ex in zip(ex_cols, _EXAMPLES):
        if col.button(ex, use_container_width=True):
            st.session_state["global_question"] = ex

    global_q = st.text_input(
        "Ask a global question",
        value=st.session_state.get("global_question", _EXAMPLES[0]),
    )

    with st.expander("🗂️ Detected communities (graph structure)", expanded=False):
        with st.spinner("Detecting + summarizing communities..."):
            communities = _community_overview()
        st.caption(
            f"Greedy modularity detected **{len(communities)} communities** "
            f"over the {GRAPH.number_of_nodes()}-node graph."
        )
        for c in communities:
            st.markdown(f"**[{c['index']}] {c['title']}**  ·  {len(c['members'])} members")
            st.write(c["summary"])
            st.caption("Members: " + ", ".join(c["members"]))

    if st.button("Run global query", type="primary", use_container_width=True):
        with st.spinner("Map-reduce over community summaries..."):
            result = _run_global(global_q)

        st.markdown("### 🧠 Global answer")
        st.write(result["answer"])
        st.caption(f"Tokens: {result.get('tokens', 0):,}")

        st.markdown("### 🔬 How each community contributed (MAP step)")
        contribs = sorted(
            result["communities"], key=lambda c: c["relevance"], reverse=True
        )
        rows = "".join(
            f"| {c['title']} | {c['relevance']}/10 | "
            f"{(c['points'][:90] + '…') if len(c['points']) > 90 else (c['points'] or '—')} |\n"
            for c in contribs
        )
        st.markdown(
            "| Community | Relevance | Extracted points |\n|---|:---:|---|\n" + rows
        )
        st.caption(
            "Only communities with relevance > 0 feed the REDUCE step that "
            "synthesizes the final answer."
        )
    st.stop()


# ---------------------------------------------------------------------------
# Quick-click action buttons mapped to the evaluation suite.
# ---------------------------------------------------------------------------
st.subheader("Scenarios")
button_cols = st.columns(len(SCENARIOS))
for col, scenario in zip(button_cols, SCENARIOS):
    label = f"Scenario {scenario['id']}"
    if col.button(label, use_container_width=True, help=scenario["question"]):
        st.session_state["active_question"] = scenario["question"]
        st.session_state["run_all"] = False

if st.button("📋 Run all scenarios (suite aggregate)", use_container_width=True):
    st.session_state["run_all"] = True

# Full-suite aggregate view (shows the doc's averaged numbers).
if st.session_state.get("run_all"):
    with st.spinner("Running all scenarios through every active pipeline..."):
        _render_aggregate(top_k, rerank_on, hybrid_on, meta_on, meta_kinds_tuple)
    st.stop()

active_question = st.session_state.get("active_question")

if not active_question:
    st.info("Pick a scenario above (or run the full suite) to compare the pipelines.")
    st.stop()

st.markdown("#### Question")
st.write(active_question)

# ---------------------------------------------------------------------------
# Run both pipelines and render the split-screen comparison.
# ---------------------------------------------------------------------------
with st.spinner("Running + scoring the active pipelines..."):
    vector_result = _evaluate_pipeline("vector", active_question, top_k, rerank_on, hybrid_on)
    graph_result = _evaluate_pipeline("graph", active_question, top_k, rerank_on, hybrid_on)
    meta_result = (
        _evaluate_pipeline("metadata", active_question, top_k, rerank_on,
                           hybrid_on, meta_kinds_tuple)
        if meta_on else None
    )

# --- Scoreboard: side-by-side metrics for this scenario --------------------
st.markdown("### 📊 Comparison")
is_refusal = _EXPECT_REFUSAL.get(active_question, False)


def _refusal_cell(res: dict) -> str:
    return "Refused ✅" if res.get("refused") else "Answered ❌"


# Columns: always Vector + GraphRAG; Metadata-Filtered when toggled on.
_cols = [("🔎 Vector RAG", vector_result), ("🕸️ GraphRAG", graph_result)]
if meta_on:
    _cols.append(("🏷️ Metadata-Filtered", meta_result))


def _row(label: str, cell_fn) -> str:
    return f"| **{label}** | " + " | ".join(cell_fn(r) for _, r in _cols) + " |\n"


if is_refusal:
    first_row = _row("Refusal (correct?)", _refusal_cell)
else:
    first_row = _row("Recall", _recall_cell)

comparison_table = (
    "| Metric | " + " | ".join(h for h, _ in _cols) + " |\n"
    "|---|" + "---|" * len(_cols) + "\n"
    + first_row
    + _row("Faithfulness", lambda r: _pct(r["faithfulness"]))
    + _row("Relevance", lambda r: _pct(r["relevance"]))
    + _row("Tokens", lambda r: f"{r['tokens']:,}")
)
st.markdown(comparison_table)

if meta_on and meta_result is not None:
    af = meta_result.get("applied_filter")
    st.caption(
        "🏷️ Metadata filter applied: kind ∈ {"
        + (", ".join(af) if af else "unconstrained") + "}"
    )

if is_refusal:
    if vector_result["refused"] and graph_result["refused"]:
        st.success(
            "Out-of-bounds query — both pipelines refused cleanly (no "
            "hallucination). GraphRAG refuses deterministically: zero matching "
            "nodes, so it never calls the model."
        )
    else:
        st.warning("An out-of-bounds query was answered instead of refused.")
elif vector_result["recall"] is not None and graph_result["recall"] is not None:
    if graph_result["recall"] > vector_result["recall"]:
        st.success(
            f"GraphRAG recalled {graph_result['recall']:.0f}% vs Vector RAG's "
            f"{vector_result['recall']:.0f}% — the multi-hop traversal found "
            "facts similarity search missed."
        )
    elif vector_result["recall"] == graph_result["recall"]:
        st.info("Both pipelines scored equally on recall for this scenario.")

# --- Per-target hit / miss breakdown ---------------------------------------
targets = _TARGETS.get(active_question, [])
if targets:
    with st.expander("Gold targets — which entities each pipeline recalled", expanded=True):
        def _mark(target: str, res: dict) -> str:
            return "✅" if target in res["hits"] else "❌"

        rows = "".join(
            f"| {t} | " + " | ".join(_mark(t, r) for _, r in _cols) + " |\n"
            for t in targets
        )
        st.markdown(
            "| Gold target | " + " | ".join(h for h, _ in _cols) + " |\n"
            "|---|" + ":---:|" * len(_cols) + "\n" + rows
        )

st.divider()
left, right = st.columns(2)

# --- LEFT: Vector RAG baseline --------------------------------------------
with left:
    st.markdown("### 🔎 Vector RAG Baseline")
    st.write(vector_result["answer"])
    with st.expander("Raw retrieved chunks", expanded=False):
        chunks = vector_result.get("retrieved_context", [])
        if not chunks:
            st.write("_No chunks retrieved._")
        for i, chunk in enumerate(chunks, start=1):
            st.markdown(f"**Chunk {i}**")
            st.text(chunk)

# --- RIGHT: Stateful GraphRAG ---------------------------------------------
with right:
    st.markdown("### 🕸️ Stateful GraphRAG")
    st.write(graph_result["answer"])

    context = graph_result.get("retrieved_context", [])
    # graph_facts are the "A --[REL]--> B" strings; doc prose is longer.
    graph_paths = [c for c in context if "--[" in c and "]-->" in c]
    doc_prose = [c for c in context if c not in graph_paths]

    # Live, interactive visualization of the traversed subgraph.
    st.markdown("**Traversed knowledge graph**")
    render_graph_paths(graph_paths)

    with st.expander("2-hop graph paths & supporting prose", expanded=False):
        st.markdown("**Traversed graph paths**")
        if graph_paths:
            for path in graph_paths:
                st.markdown(f"- `{path}`")
        else:
            st.write("_No graph paths matched._")

        st.markdown("**Matching document prose**")
        if doc_prose:
            for i, doc in enumerate(doc_prose, start=1):
                st.markdown(f"**Doc {i}**")
                st.text(doc)
        else:
            st.write("_No supporting documents on the path._")

# --- THIRD PIPELINE: Metadata-Filtered Search (full width, when toggled on) -
if meta_on and meta_result is not None:
    st.divider()
    st.markdown("### 🏷️ Metadata-Filtered Search")
    af = meta_result.get("applied_filter")
    st.caption(
        "Dense retrieval restricted to entity kind ∈ {"
        + (", ".join(af) if af else "unconstrained")
        + "}"
        + (" — inferred from the question by an LLM"
           if not meta_kinds_override else " — pinned in the sidebar")
        + f", then dense top-{top_k}."
    )
    st.write(meta_result["answer"])
    with st.expander("Filtered retrieved chunks", expanded=False):
        chunks = meta_result.get("retrieved_context", [])
        if not chunks:
            st.write("_No chunks matched the filter._")
        for i, chunk in enumerate(chunks, start=1):
            st.markdown(f"**Chunk {i}**")
            st.text(chunk)
