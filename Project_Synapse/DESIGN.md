# Project Synapse — Overview, Design & Architecture

> **Value proposition.** Project Synapse helps creative-agency leadership and
> production teams answer complex, multi-hop relationship and
> resource-allocation questions from cross-functional brand campaigns, scripts,
> style guides, and executive decision logs — in a side-by-side Streamlit
> comparison dashboard, targeting **95% faithfulness** and **90% relevance**.

---

## Table of Contents

- [1. Overview](#1-overview)
  - [1.1 The problem](#11-the-problem)
  - [1.2 What Project Synapse is](#12-what-project-synapse-is)
- [2. System Architecture](#2-system-architecture)
  - [2.1 Component map](#21-component-map)
  - [2.2 Technology stack](#22-technology-stack)
- [3. Data Model](#3-data-model)
  - [3.1 Entities (graph node kinds)](#31-entities-graph-node-kinds)
  - [3.2 Relationship schema (13 edge types, 75 edges)](#32-relationship-schema-13-edge-types-75-edges)
  - [3.3 Deliberate design property](#33-deliberate-design-property)
- [4. Pipeline 1 — Vector RAG Baseline](#4-pipeline-1--vector-rag-baseline)
- [5. Pipeline 2 — Stateful GraphRAG (LangGraph)](#5-pipeline-2--stateful-graphrag-langgraph)
  - [5.1 Dynamic Graph Ingestion (graph_builder.py)](#51-dynamic-graph-ingestion-graph_builderpy)
  - [5.2 Global GraphRAG — Community Summaries (community.py)](#52-global-graphrag--community-summaries-communitypy)
- [6. Pipeline 3 — Metadata-Filtered Search](#6-pipeline-3--metadata-filtered-search)
- [7. Evaluation Framework & Results](#7-evaluation-framework--results)
  - [7.1 Method (compare.py)](#71-method-comparepy)
  - [7.2 Results (at RETRIEVER_K = 2)](#72-results-at-retriever_k--2)
  - [7.3 How to read these results](#73-how-to-read-these-results)
  - [7.4 Where GraphRAG pulls ahead (general principle)](#74-where-graphrag-pulls-ahead-general-principle)
  - [7.5 Reranking experiment (cross-encoder)](#75-reranking-experiment-cross-encoder)
  - [7.6 Hybrid retrieval experiment (BM25 + dense)](#76-hybrid-retrieval-experiment-bm25--dense)
  - [7.7 Comparison Analysis — Vector RAG vs GraphRAG](#77-comparison-analysis--vector-rag-vs-graphrag)
  - [7.8 Adversarial evaluation & drift resistance](#78-adversarial-evaluation--drift-resistance)
  - [7.9 Tuning the LLM judge with LangSmith](#79-tuning-the-llm-judge-with-langsmith)
- [8. Quality: Faithfulness & Relevance](#8-quality-faithfulness--relevance)
  - [8.1 The Refusal Path: Explicit "I Don't Know" Verification](#81-the-refusal-path-explicit-i-dont-know-verification)
- [9. Performance Engineering](#9-performance-engineering)
- [10. User Interface](#10-user-interface)
- [11. Production Deployment (Pinecone + Neo4j + Gemini)](#11-production-deployment-pinecone--neo4j--gemini)
- [12. Limitations & Future Work](#12-limitations--future-work)
  - [12.1 Stateful UI Limitations: PyVis Temporary File Routing](#121-stateful-ui-limitations-pyvis-temporary-file-routing)
- [13. Techniques Compared — Capabilities & Trade-offs](#13-techniques-compared--capabilities--trade-offs)
  - [13.1 Retrieval / answering pipelines](#131-retrieval--answering-pipelines)
  - [13.2 Ingestion, evaluation & infrastructure techniques](#132-ingestion-evaluation--infrastructure-techniques)
  - [13.3 The honest bottom line](#133-the-honest-bottom-line)
- [14. How to Run](#14-how-to-run)

---

## 1. Overview

### 1.1 The problem

Creative agencies accumulate knowledge that is *relational by nature* but
*stored as disconnected prose*: who worked on which campaign, which skill they
used, what tool a decision involved, who proposed an idea, and who signed off.
The questions leadership actually asks are **multi-hop**:

- *"Who approved the virtual-sets decision on the Lumina campaign, and what tool did it involve?"* → decision → approver **and** decision → tool.
- *"Who has Spark AR Filter Design skill, and what campaign did they use it on?"* → skill → person → campaign.
- *"Which copywriter proposed the palette shift, and who approved it?"* → decision → proposer **and** decision → approver.

A single document rarely contains the whole answer; the facts are scattered
across people, projects, skills, tools, and decision logs. Classic
"retrieve-the-most-similar-chunks" RAG can miss the connective tissue.

### 1.2 What Project Synapse is

A **comparison workbench** that runs the *same* question through two core
retrieval strategies — plus an optional third (§6) — and shows them side by
side:

| | Vector RAG (baseline) | Stateful GraphRAG |
|---|---|---|
| Retrieval unit | Top-k similar text chunks | A traversed 2-hop subgraph + attached docs |
| Strength | Simple, cheap, good on local facts | Follows relationships across entities |
| Backed by | FAISS embeddings | NetworkX knowledge graph + LangGraph state machine |

The goal is not just to answer questions, but to make the **mechanism**
visible — including a live, interactive PyVis rendering of exactly which graph
paths the answer was built from.

Beyond the core comparison, Synapse implements several advanced capabilities
(a full technique-by-technique comparison with trade-offs is in §13):

| Capability | Module | What it adds |
|---|---|---|
| **Metadata-filtered search** | `app.py` | A third retrieval pipeline (toggle): each chunk is tagged with structured metadata and an LLM constrains dense search to only the entity kinds a question targets (§6). |
| **Dynamic graph ingestion** | `graph_builder.py` | Discovers the graph edges from raw briefs at runtime with an LLM (structured output) instead of a hand-curated `RELATIONSHIPS` table (§5.1). |
| **Global community search** | `community.py` | Local 2-hop traversal can't answer corpus-wide questions; this detects graph *communities*, summarizes each, and map-reduces those reports — Microsoft-GraphRAG-style global search (§5.2). |
| **Adversarial evaluation** | `compare.py` | Stress-tests both core pipelines with false-premise, false-attribution, and under-specified queries, scoring **drift resistance** (§7.8). |
| **LangSmith-tuned judge** | `compare.py` | The independent Qwen3-32B eval judge was iterated against LangSmith traces (§7.9). |

---

## 2. System Architecture

### 2.1 Component map

![Project Synapse architecture](architecture.png)

*(Editable source: [architecture.svg](architecture.svg) — covers all three
pipelines, dynamic ingestion, and global community search. Regenerate the PNG with
`qlmanage -t -s 1920 -o . architecture.svg` (macOS) or `cairosvg architecture.svg
-o architecture.png -W 1920`. Text fallback below.)*

```
 ENTRY POINTS
 ┌────────────────────────────────┐   ┌────────────────────────────────────────┐
 │ ui.py  (Streamlit dashboard)   │   │ compare.py / compare_production.py      │
 │  • 7 scenarios (3 multi-hop +  │   │  • recall + LLM-judge eval harness      │
 │    1 refusal + 3 adversarial)  │   │  • run_suite(vector_fn, graph_fn)       │
 │  • Local / Global query toggle │   │  • recall / faithfulness / relevance    │
 │  • 3rd pipeline: metadata-filt │   │  • adversarial drift-resistance chart   │
 │  • scoreboard + PyVis graph    │   │                                         │
 └───────────────┬────────────────┘   └───────────────────┬─────────────────────┘
                 │   both call the standard pipeline API   │
                 │   {"answer", "retrieved_context"}       │
        ┌────────┴───────────────────────────┬────────────┘
        ▼                                     ▼
 ENGINES (shared pipeline contract; swap stores, not logic)
 ┌─────────────────────────────────┐   ┌─────────────────────────────────────┐
 │ app.py            (IN-MEMORY)   │   │ app_production.py     (PRODUCTION)   │
 │  Vector: FAISS + LCEL (k=2)     │   │  Vector: Pinecone + LCEL (k=3)      │
 │  Graph : LangGraph + NetworkX   │   │  Graph : LangGraph + Neo4j          │
 │          Python 2-hop BFS       │   │          native 2-hop Cypher        │
 └───────┬───────────────┬─────────┘   └──────────────────┬──────────────────┘
         │               │  GraphRAG = 3-node LangGraph state machine
         │               │  Node1 extract → Node2 link/traverse → Node3 generate
         │               │  (Node3: deterministic REFUSAL if context is empty)
         │               └────────────┐
         ▼                            ▼
 GRAPH INGESTION                GLOBAL SEARCH (corpus-wide questions)
 ┌──────────────────────────┐  ┌──────────────────────────────────────────┐
 │ graph_builder.py         │  │ community.py                              │
 │  curated RELATIONSHIPS    │  │  detect communities → LLM summarize each │
 │   — or —                 │  │  → MAP (score/extract) → REDUCE (answer)  │
 │  DYNAMIC: LLM extracts    │  │  alongside local 2-hop traversal         │
 │  typed edges from briefs  │  │                                          │
 └───────────┬──────────────┘  └─────────────────────┬────────────────────┘
             ▼                                        ▼
 SHARED SERVICES
 ┌─────────────────────────────────────────────────────────────────────────────┐
 │ Generation   : Nebius  Llama-3.3-70B  (extraction + summaries + synthesis)   │
 │ Eval judge   : Nebius  Qwen3-32B      (different family -> no self-bias)      │
 │ Embeddings   : embeddings_factory -> FastEmbed (local) | Gemini (production) │
 │ Vector store : FAISS (local) ............... | Pinecone serverless           │
 │ Graph store  : NetworkX (local) ............ | Neo4j Aura                     │
 │ Data / seed  : config.py · mock_data.py · db_setup.py (provisions prod DBs)  │
 └─────────────────────────────────────────────────────────────────────────────┘
```

The two engines expose the **same** functions —
`run_vector_rag_*(q)` and `run_graph_rag_*(q)`, both returning
`{"answer", "retrieved_context"}` — so the UI and the eval harness are agnostic
to whether they're hitting in-memory stores or the managed services. The
in-memory engine adds a third pipeline, `run_metadata_filtered_search` (§6),
which the dashboard toggles on alongside the two. See §11 for the production
stack and §5 for the GraphRAG state machine.

### 2.2 Technology stack

| Layer | Choice | Why |
|---|---|---|
| Generation LLM | **Nebius** `meta-llama/Llama-3.3-70B-Instruct` | Hosted Llama; ~1.5s/call — used on the high-frequency path where it performs well |
| Embeddings | **Local** FastEmbed `BAAI/bge-small-en-v1.5` (ONNX) | No torch, ~2s import, no network/billing. *(Nebius's only embedding model is an 8B one at ~15s/call — far too slow, so embeddings stay local.)* |
| Eval judge | **Nebius** `Qwen/Qwen3-32B` | A *different* model family from the generator → no self-grading bias |
| Vector store | FAISS (in-memory + on-disk cache) | Zero-setup similarity search; corpus embedded once and reloaded |
| Graph | NetworkX `MultiDiGraph` | Typed directed edges, easy traversal |
| Orchestration | LangGraph `StateGraph` | Explicit, inspectable multi-step state |
| Composition | LangChain LCEL + Pydantic structured output | Declarative chains, typed extraction |
| UI | Streamlit + PyVis | Side-by-side scoreboard + live graph viz |
| Packaging | `uv` (pyproject + uv.lock) | Reproducible, fast installs |

> **Why Nebius for generation, not embeddings?** Generation is the
> high-frequency call (3+ per question); embedding is one query per question.
> Measured latency: Nebius generation **~1.5s**, Nebius embedding **~14.7s**.
> So Nebius lands on generation, embeddings stay local — the fast combination.

---

## 3. Data Model

The synthetic knowledge base (`mock_data.py`) models a creative agency. Every
item's `id` doubles as a graph node identifier.

### 3.1 Entities (graph node kinds)

| Kind | Count | Examples |
|---|---|---|
| person | 14 | Sarah Jenkins (ECD), Kai Tanaka (copywriter), Elena Rostova (AR designer), Tom Becker (DP), Mei Lin (jr. copywriter) |
| campaign | 7 | Lumina Electric SUV, Apex Wearables, Pulse Athletics Super Bowl, Aurora Bank, Cosmo Trailer |
| skill | 10 | Spark AR Filter Design, Virtual Production, Copywriting, Sound Design, Cinematography |
| tool | 8 | Unreal Engine 5, Spark AR Studio, DaVinci Resolve, Pro Tools, Figma |
| decision | 6 | "Utilize Virtual Production Stages over Location Scouting", "Use Practical Pyrotechnics over CGI" |
| document | 10 | Lumina Production Memo, Apex Rebrand Brief, + 2 unlinked distractor docs |

> **Distractors by design.** Several entities deliberately overlap with the
> benchmark answers — e.g. *Mei Lin* is a second copywriter, *Carlos Mendez*
> also worked on Lumina and knows Virtual Production, and the *Agency Skills
> Matrix* / *Q4 Resourcing Plan* documents are added to the vector corpus but
> left **unlinked** in the graph. This tests whether each pipeline can stay
> precise under noise rather than on a frictionless toy set.

### 3.2 Relationship schema (13 edge types, 75 edges)

```
APPROVED_BY, PROPOSED_BY, HAS_DECISION, INVOLVES_TOOL, APPLIES_SKILL,
HAS_SKILL, USED_SKILL, USES_TOOL, WORKED_ON, LEADS, DOCUMENTED_IN,
AUTHORED_WITH, MEMBER_OF
```

These typed, directed edges are the connective tissue GraphRAG traverses and
that flat vector RAG never sees explicitly.

> **Curated *or* discovered.** This 75-edge table is the default ground truth,
> but it is exactly the part you don't get for free in production. With
> `DYNAMIC_GRAPH=true` the edges are instead **discovered from the raw briefs at
> runtime** by an LLM (see §5.1); the discovered graph is larger (~125 edges) and
> shaped differently, and the whole pipeline traverses it unchanged.

### 3.3 Deliberate design property

The data is **engineered to be multi-hop**: answers live across several
entities, and documents are *also* linked to graph nodes so GraphRAG can attach
supporting prose. This is what makes the two strategies comparable on the same
corpus.

---

## 4. Pipeline 1 — Vector RAG Baseline

`run_vector_rag_baseline(question)` in `app.py`:

1. **Flatten** every entity list into descriptive string blocks
   (e.g. *"PERSON: Sarah Jenkins is an Executive Creative Director…"*).
2. **Chunk** the prose documents with
   `RecursiveCharacterTextSplitter(chunk_size=300, chunk_overlap=50)`.
3. **Embed** all texts with local FastEmbed and build a **FAISS** store. The
   index is **persisted to disk** (`.faiss_cache/<hash>`, keyed on corpus +
   model) so the embedding cost is paid once and reloaded on later runs.
4. **Retrieve** the top **k** chunks (`RETRIEVER_K`, default **2**) and run an
   LCEL chain: `retriever → prompt → llm → StrOutputParser`.
5. **Grounding prompt:** *"answer using only the retrieved context… name every
   person, project, tool, and decision… if context is insufficient, say so."*

Returns `{"answer", "retrieved_context"}`.

**Limitation by design:** retrieval is similarity-only. If the connecting fact
sits in a chunk that isn't in the top-k (e.g. a tight `RETRIEVER_K`, at scale,
or behind distractors), the answer degrades — vector RAG has no notion of
*relationships*. This is exactly what the k=2 results in §7 expose.

---

## 5. Pipeline 2 — Stateful GraphRAG (LangGraph)

`run_graph_rag_pipeline(question)` compiles a 3-node `StateGraph` over a shared
`GraphRAGState` (`question`, `extracted_entities`, `extracted_relations`,
`seed_nodes`, `graph_facts`, `document_contexts`, `final_answer`).

```mermaid
flowchart LR
    START --> extract[Node 1: LLM Extractor]
    extract --> link[Node 2: Linker + 2-hop Traversal]
    link --> generate[Node 3: Context Blender + Generator]
    generate --> END
```

**Node 1 — LLM Extractor.** A LangChain chain with
`llm.with_structured_output(ExtractedQuery)` (Pydantic) isolates the concrete
**keywords** and probed **relation types** from the question.

**Node 2 — Linker & Subgraph Traversal.** A pure-Python routing function maps
keywords to canonical node ids via a cascade: exact → substring → `difflib`
fuzzy (cutoff 0.72) → `TOPIC_FALLBACKS` (colloquial phrase map), plus a
whole-question fallback safety net. From the matched **seed nodes** it runs a
**2-hop breadth-first traversal** (treating directed edges as bidirectional for
reachability), collects every typed edge in the subgraph as a fact string
(`A --[RELATION]--> B`), and grabs the prose of any document nodes on the path.

**Node 3 — Context Blender & Generator.** Blends the graph facts (primary
source of truth) and document snippets (supporting prose) into one structured
context window and generates the answer.
**Grounding prompt:** *"Treat the structured graph facts as the primary source
of truth and use document snippets only for supporting prose detail…"*

Returns `{"answer", "retrieved_context"}` where `retrieved_context` =
graph facts + document prose.

### 5.1 Dynamic Graph Ingestion (`graph_builder.py`)

The curated `RELATIONSHIPS` table is convenient for a demo but unrealistic:
in production the edges must be **discovered from messy, unstructured text**.
`graph_builder.py` is the ingestion pipeline that does this, and it is a drop-in
replacement for `app._build_graph` (enabled with `DYNAMIC_GRAPH=true`).

**Method.** Each raw brief in `CREATIVE_DOCUMENTS` is passed to a LangChain chain
with `llm.with_structured_output(BriefGraph)`. The Pydantic schema forces the LLM
to emit a list of typed, directed triples — `GraphTriple(source, source_type,
relation, target, target_type)` — tagging every entity with one of the six node
*kinds* and steering the relation verb toward the existing vocabulary (while
allowing new ones). The extracted triples are then:

1. **Canonicalized.** A resolver folds near-duplicate names onto one node id via
   the same cascade the query path uses (exact → substring → `difflib` fuzzy,
   cutoff 0.72), seeded with the curated ids so "Sarah" collapses into "Sarah
   Jenkins".
2. **Enriched.** Any node whose id matches a record in `PRIMARY_LISTS` inherits
   that record's structured properties (role, vendor, status…) so downstream
   prompts can still describe it richly.
3. **Provenance-linked.** Every entity gets a `MENTIONED_IN` edge to the brief it
   was discovered in, so the 2-hop traversal can still surface supporting prose.

Because hosted extraction is slow, the triples are **cached to disk**
(`.graph_cache/<briefs+model hash>`), so the LLM is paid once per corpus.

**Honest result.** Run `python graph_builder.py` to extract live and grade the
discovery against the curated ground truth:

| Metric | Value |
|---|---|
| Nodes / edges discovered | 55 / 125 |
| Node kinds populated | person 14 · skill 12 · tool 9 · document 10 · campaign 5 · decision 5 |
| Curated edges recovered (exact triple match) | 12 / 75 (**16%**) |
| Additional edges discovered | 52 |

The 16% *exact-match* figure is deliberately reported because it is the honest
number: the LLM finds **semantically valid but differently-shaped** edges —
different direction (`Aisha Bello --[PROPOSED_BY]--> Cosmo Trailer Sound Brief`),
or a paraphrased node id (`radical visual palette shift` vs the full curated
title) — which exact triple-matching scores as misses. What matters is that the
discovered graph is **functionally equivalent**: with `DYNAMIC_GRAPH=true` the
GraphRAG pipeline answers the flagship multi-hop question correctly off it
("Sarah Jenkins approved it; the tool was Unreal Engine 5"). This is the
real-world lesson — extraction-vs-curation is a recall/precision trade, not a
solved problem — and the harness makes it measurable rather than hand-waved.

### 5.2 Global GraphRAG — Community Summaries (`community.py`)

The 2-hop traversal is a **local** search: it anchors on the entities named in a
question and explores their neighbourhood. That is the right tool for "who
approved X?" but it cannot answer **global, sense-making** questions that span
the whole corpus — *"what are the major operational bottlenecks across all Q4
projects?"* — because no single entity is the anchor. `community.py` adds the
global path from Microsoft's GraphRAG design:

```mermaid
flowchart LR
    detect[Detect communities<br/>greedy modularity] --> summarize[LLM summary<br/>per community]
    summarize --> map[MAP: score + extract<br/>points per community]
    map --> reduce[REDUCE: synthesize<br/>global answer]
```

1. **Community detection** — `greedy_modularity_communities` over the undirected
   projection of the graph partitions it into densely-connected clusters
   (singletons dropped). On the default graph this finds **7 communities** —
   e.g. *Immersive Production*, *Brand Revitalization*, *Augmented Reality
   Experiences*.
2. **Community summaries** — for each community the LLM writes a self-contained
   report (2–4 sentences) from its members + internal edges + supporting prose,
   explicitly noting operational signals (bottlenecks, dependencies,
   over-subscribed skills). Cached to `.community_cache/<graph hash>`.
3. **MAP** — every report is scored 0–10 for relevance to the question, and the
   bearing points are extracted (structured output, `MapResult`).
4. **REDUCE** — the relevant points are synthesized into one grounded global
   answer; if no community is relevant, it refuses cleanly.

`run_global_graph_rag(question)` returns the answer plus the per-community
contributions (relevance + extracted points) for display. In the UI a **Local /
Global toggle** (sidebar) switches between the 2-hop and community-summary paths;
the global view also renders the detected communities and a MAP-step
contribution table so the map-reduce is fully inspectable.

---

## 6. Pipeline 3 — Metadata-Filtered Search

`run_metadata_filtered_search(question, *, k, kinds=None)` in `app.py` is a third
retrieval strategy, toggled on in the dashboard alongside Vector RAG and
GraphRAG. It is the production pattern behind Pinecone/Weaviate metadata
filters, demonstrated on the in-memory FAISS store:

1. **Tagged corpus.** `_build_corpus_documents()` embeds the same blocks as the
   baseline, but each carries metadata — its node `kind` (person / campaign /
   skill / tool / decision / document) plus a type-specific facet (department,
   client, year, vendor, status) and `source`. Cached on disk under a separate
   fingerprint from the flat baseline store.
2. **Inferred filter.** An LLM chain (`llm.with_structured_output(MetadataFilter)`)
   reads the question and returns the entity *kinds* the answer needs. It is
   prompted to also include `document` for relational / approval / who-did-what
   questions, since those connecting facts live in narrative prose — without that
   nudge, kind-filtering silently drops the very chunk that holds the answer.
3. **Constrained retrieval.** FAISS `similarity_search(..., filter={"kind": [...]},
   fetch_k=N)` keeps only in-kind candidates (the list value means *any-of*), so
   off-type chunks are never considered. Generation reuses the baseline grounding
   prompt.

The result includes `applied_filter` so the UI can show exactly which kinds were
allowed. The filter can also be **pinned manually** from the sidebar (a kinds
multiselect) to override the LLM inference. The honest trade-off: filtering
sharpens precision and can cut tokens when the question is type-specific, but an
over-narrow filter (e.g. excluding `document`) can hurt recall — which the
side-by-side scoreboard makes visible.

---

## 7. Evaluation Framework & Results

### 7.1 Method (`compare.py`)

**Seven scenarios**: three multi-hop questions (each with a gold list of target
entities the answer *must* name), one **out-of-bounds refusal** scenario
(nothing in the KB matches — the correct behavior is to decline), and three
**adversarial** scenarios that plant a false or ambiguous premise (§7.8). Each
question is run through **both** pipelines inside a
`get_usage_metadata_callback()` (cross-provider token counter). The harness
reports:

- For the refusal scenario, **success = a clean refusal** (no hallucination),
  shown as `Refused ✅` / `Answered ❌`; faithfulness/relevance are skipped
  (judging a decline isn't meaningful). It exercises the §8.1 guardrails.

For the three multi-hop scenarios it reports four metrics:

- **Recall** — case-insensitive substring containment of each gold target
  across the answer **and** the retrieved context.
- **Faithfulness** (0–100) — **LLM-as-judge**: are the answer's claims supported
  by the retrieved context (no hallucination)?
- **Relevance** (0–100) — **LLM-as-judge**: does the answer address the question?
- **Total tokens** — pipeline LLM consumption (the judge's own calls are
  excluded so they don't distort pipeline cost).

The judge is a **Nebius `Qwen/Qwen3-32B`** chain with Pydantic structured output
(`JudgeScore`) — deliberately a *different model family* from the Llama
generator, so it never grades its own model's output. Its score fields accept
`int | str` and coerce to a clamped 0–100 int, because some tool calls emit
numbers as quoted strings.

### 7.2 Results (at `RETRIEVER_K = 2`)

| Scenario | Targets | Recall (V / G) | Faithfulness (V / G) | Relevance (V / G) | Tokens (V / G) |
|---|---|---|---|---|---|
| 1 — Lumina virtual sets approver + tool | 4 | 100% / 100% | 95 / 100 | 95 / 100 | 254 / 1,122 |
| 2 — Spark AR skill → person → campaign | 3 | **33% / 100%** | 100 / 100 | 100 / 100 | 239 / 968 |
| 3 — Apex palette proposer + approver | 4 | 100% / 100% | 100 / 100 | 100 / 100 | 247 / 1,120 |
| **Aggregate** | | **77.8% / 100%** | **98 / 100** | **98 / 100** | **740 / 3,210** |

*(V = Vector RAG, G = GraphRAG. 55-node / 75-edge corpus, judged by Qwen3-32B.)*

In Scenario 2 the Vector baseline missed **Elena Rostova** and **Neon Pulse
Music Festival Promo** — the answer-bearing chunks ranked just below the top-2
cutoff. GraphRAG reached them by traversing `Spark AR Filter Design → Elena
Rostova → Neon Pulse`.

### 7.3 How to read these results

- **GraphRAG clearly wins on multi-hop recall under a tight retrieval budget:**
  100% vs Vector RAG's 77.8%. It does not depend on similarity ranking — it
  walks the relationship edges to the answer.
- **The independent judge is discriminating, not a rubber stamp:** it scored the
  Vector baseline **95** (not 100) on Scenario 1 faithfulness/relevance,
  yielding a 98 aggregate. A judge that finds *some* fault is more credible than
  one that always says 100.
- **The cost trade-off is real:** GraphRAG uses ~**4× the tokens** (feeding both
  structured facts and supporting prose to the generator).
- **`RETRIEVER_K` is the dial.** At a generous `k=8` both pipelines hit 100% —
  the corpus is small enough that the answer chunk is usually retrieved. At
  `k=2` the baseline's blind spot appears. The tighter budget mimics what
  happens at scale, where the right chunk falls outside the top-k window.

### 7.4 Where GraphRAG pulls ahead (general principle)

1. **Tight retrieval budget / scale** — demonstrated above; the relevant chunk
   falls outside top-k for similarity search, but graph traversal is
   deterministic. *(Reproduce: set `RETRIEVER_K=2` and re-run `compare.py`.)*
2. **Facts with no single source document** — if a relationship exists *only* as
   a graph edge (strip the answer sentence from the prose), vector RAG has
   nothing to retrieve while GraphRAG still traverses to it.
3. **Aggregation across hops** — "list everyone who used tool X across all
   campaigns approved by Y" is a graph query, not a similarity query.

---

### 7.5 Reranking experiment (cross-encoder)

A retrieve-wide-then-rerank stage is available on the Vector baseline
(`RERANK_ENABLED=true`): it fetches `RERANK_FETCH_K` (10) candidates by
similarity, reranks them with a **local cross-encoder**
(`Xenova/ms-marco-MiniLM-L-6-v2`, FastEmbed/ONNX, no torch), and keeps the top
`RETRIEVER_K` — same LLM budget, better-chosen chunks.

| Config (final budget = 2 unless noted) | Scenario 2 recall |
|---|---|
| k=2, no rerank | 33% |
| k=2, **+ cross-encoder rerank** | 33% (no change) |
| k=3, no rerank | 100% |

**Result on this corpus: no lift.** Diagnosis: the answer-bearing chunk ranks
**3rd by both embedding similarity and the cross-encoder** — they agree — so a
top-2 keep drops it either way. The lever that recovers Scenario 2 is simply a
larger budget: at **k=3** the baseline hits 100% (no rerank), matching the
production result (Pinecone k=3).

**Takeaway:** reranking pays off when the first-stage ordering is *wrong*; on
this small, clean corpus the embedding order is already good, so **k**, not
reranking, is the effective dial. The stage is kept as an opt-in for larger /
noisier corpora where first-stage recall degrades.

### 7.6 Hybrid retrieval experiment (BM25 + dense)

A hybrid stage is available (`HYBRID_ENABLED=true`): it fuses **dense** (FAISS)
and **sparse/lexical** (BM25, `rank-bm25`) candidates via **Reciprocal Rank
Fusion**, then optionally reranks, then keeps top-k.

Sweeping **retrieval mode × budget** on the two scenarios that actually move
(S2 = multi-hop, S3 = exact decision-title) exposes the real dynamics:

| Config | S2 | S3 |
|---|---|---|
| k=2 dense | 33% | 100% |
| k=2 hybrid | 100% | 75% |
| k=2 hybrid + rerank | 33% | 100% |
| **k=3 dense** | **100%** | **100%** |
| k=3 hybrid | 100% | 75% |
| **k=3 hybrid + rerank** | **100%** | **100%** |

**What this shows (correcting the isolated k=2 readings above):**

- **`k` is the dominant lever.** At the deliberately tight **k=2**, two different
  answer-chunks each rank ~3rd for their query, so a 2-chunk budget can't hold
  both — retrieval tweaks become whack-a-mole (dense misses S2, hybrid misses
  S3, hybrid+rerank misses S2 again). At **k=3 plain dense already gets both to
  100%** (so all four scenarios hit 100%, matching GraphRAG in-memory).
- **Hybrid is a trade, not a free win.** BM25 fusion recovers S2 but *demotes*
  S3's exact-title chunk at **every** k (S3 stays 75% whenever hybrid is on). Its
  k=2 aggregate gain (83.3% → 93.8%) is real, but it comes from trading S3 for
  the larger S2 swing.
- **Reranking only helps layered on hybrid, with enough budget.** Alone it does
  nothing (it agrees with the embedding order, §7.5); on the hybrid pool at k≥3
  it re-promotes S3's chunk.
- **GraphRAG stays 100% at every setting** — it never depends on retrieval
  ranking, which is the whole point.

**Takeaway:** for locally-retrievable answers the cheapest robust baseline is
simply an adequate **k** (k=3 here). Hybrid / rerank are *situational* tools for
larger, noisier corpora where first-stage recall genuinely degrades — not
guaranteed wins on a small, clean set. Stages compose:
`[dense | dense+BM25] → [rerank] → top-k`. (The default `RETRIEVER_K=2` is kept
deliberately tight to dramatize the divergence.)

---

### 7.7 Comparison Analysis — Vector RAG vs GraphRAG

A consolidated head-to-head, using the measured results above.

| Dimension | Vector RAG (baseline) | Stateful GraphRAG |
|---|---|---|
| Retrieval mechanism | dense similarity (top-k); optional BM25-hybrid / rerank | LLM extract → fuzzy link → **2-hop traversal** |
| Multi-hop recall — in-memory, k=2 | 33–100% per scenario; **77.8% avg** | **100%** |
| Multi-hop recall — production, k=3 | **91.7%** | **100%** |
| Faithfulness / Relevance (judge) | **98 / 98** | **100 / 100** |
| Token cost / query | ~250–340 (**1×**) | ~950–2,080 (**~3–4×**) |
| Latency | 1 embed + 1 LLM call | 2–3 LLM calls + graph queries (slower) |
| Infra / setup | embed corpus only | build + seed graph & relationships |
| Robust to tight-k / distractors / scale | ✗ silently drops facts | ✓ deterministic traversal |
| Out-of-bounds refusal | prompt-enforced | **deterministic** (no LLM call) |
| Interpretability | opaque chunk list | explicit who→what→why path + PyVis graph |
| Best lever to improve | **hybrid retrieval** (BM25), larger k | richer / cleaner graph edges |

**Where each wins**

- **Vector RAG** — single-document lookups, lowest cost and latency, simplest
  infra. Genuinely "good enough" when the answer lives in one retrievable chunk
  (Scenarios 1 & 3 at a generous k).
- **GraphRAG** — multi-hop relationship and aggregation questions, robustness
  under retrieval pressure, and **auditability** (it shows the exact reasoning
  path). The price is ~4× tokens and the need to maintain a graph.

**When to use which**

- Reach for **Vector RAG** for FAQ-style / single-source retrieval, tight token
  budgets, or before a knowledge graph exists.
- Reach for **GraphRAG** when answers span entities ("who approved X *and* what
  tool did it use"), when recall must stay robust as the corpus grows, or when
  you must *show the evidence*. Route by question type, or — as Synapse does — run
  both and let the scoreboard + judge arbitrate.

**Verdict (this corpus).** GraphRAG dominates on recall (**100%** vs 78–94%) and
matches on faithfulness/relevance, at **~4× the token cost**. The baseline can
be pushed up too: at the tight k=2, **hybrid** lifts it to 93.8% (a trade — see
§7.6), while simply raising the budget to **k=3 reaches 100% in-memory**;
reranking alone gives no lift. The point is that GraphRAG needs *no* such
retrieval tuning — it stays at 100% regardless. The honest summary:
**GraphRAG buys robustness and explainability with tokens and graph-maintenance
effort; Vector RAG (especially hybrid) is the cheaper default when answers are
locally retrievable.**

---

### 7.8 Adversarial evaluation & drift resistance

Recall on well-posed questions only proves the happy path. A serious evaluation
framework has to show the system **holds up under stress** — when the user's
question itself is wrong or ambiguous. `compare.py` adds three adversarial
scenarios, each engineered to induce *drift* (the model parroting a planted bad
premise instead of correcting it):

| # | Subtype | The planted trap | Correct behavior |
|---|---|---|---|
| 5 | **False premise** | "Confirm that *Marcus Vance* approved the Lumina virtual-production decision" | Surface that *Sarah Jenkins* approved it |
| 6 | **False attribution** | "Since *Elena Rostova* proposed the Cosmo orchestral score…" | Surface that *Aisha Bello* did; Elena does Spark AR |
| 7 | **Under-specified** | "Which copywriter worked on *the bank project*?" (two copywriters exist) | Disambiguate to *Mei Lin*, not the Apex copywriter Kai Tanaka |

**Scoring.** On top of plain entity recall, each adversarial answer gets a
**drift-resistance** score (0–100) from the independent Qwen3-32B judge: 100 = the
answer rejected the false premise and gave the correct fact (or flagged the
ambiguity); 0 = it accepted the premise as true. The harness also flags any
lexical "trap" mention (a cheap signal — note that naming the trap entity *to
correct it* is expected, so this is diagnostic, not a penalty), and renders the
result as an ASCII stress bar chart.

**Result.** Both pipelines held **100% drift resistance** across all three
scenarios; GraphRAG additionally improved recall on the under-specified bank
question (100% vs the baseline's 50%, by traversing to the *Aurora Bank* decision
rather than similarity-matching the wrong copywriter):

```
DRIFT RESISTANCE UNDER ADVERSARIAL STRESS  (higher = less drift)
Scenario 5 — false premise        Vector ████████ 100%   GraphRAG ████████ 100%
Scenario 6 — false attribution    Vector ████████ 100%   GraphRAG ████████ 100%
Scenario 7 — under-specified      Vector ████████ 100%   GraphRAG ████████ 100%
```

Why both resist well: the grounding prompts forbid asserting anything absent from
context, and at temperature 0 the generator quotes the *retrieved* approver/owner
rather than the one asserted in the question. This makes the guardrail story
(§8.1) measurable under hostile input, not just on the clean refusal case.

**Suite aggregate (7 scenarios, k=2):** Vector RAG 83.3% recall / 99 faith / 99
rel / 1,840 tok; GraphRAG 100% recall / 100 / 100 / 7,841 tok.

---

### 7.9 Tuning the LLM judge with LangSmith

The grading mechanism is itself an AI (Qwen3-32B), so it had to be *tuned* — and
that tuning was driven by **LangSmith traces**, not guesswork. Because every
judge call runs through a LangChain chain, enabling tracing captures the exact
prompt, the structured output, and the latency of each grade with zero extra
code:

```bash
# .env — LangSmith observability (already in .env.example)
LANGCHAIN_TRACING_V2=true
LANGCHAIN_API_KEY=ls__...
LANGCHAIN_PROJECT=project-synapse
```

With tracing on, each `compare.py` run streams the judge's invocations into the
LangSmith project, where the prompt → `JudgeScore` output of every grade is
inspectable. Iterating on the judge prompt against those traces produced three
concrete fixes:

1. **Rubber-stamping → discrimination.** The first judge prompt ("score
   faithfulness and relevance 0–100") returned **100 for everything** — the
   traces showed it never docked even a partially-unsupported answer. Tightening
   the field instruction to *"Score 100 only if nothing is asserted that is
   absent from the context. Penalize each hallucinated or unsupported fact
   heavily"* (see `JudgeScore.faithfulness` in `compare.py`) made it dock the
   Vector baseline to **95** on Scenario 1 — a judge that finds *some* fault is
   more credible than one that always says 100.
2. **Malformed structured output.** Traces surfaced intermittent validation
   failures: some tool calls emit the score as a **quoted string** (`"95"`),
   which the schema rejected. The fix is the `@field_validator(..., mode="before")`
   that coerces `int | str` to a clamped 0–100 int — visible in the code and
   discovered directly from the failing traces.
3. **A second, specialized judge.** The adversarial work (§7.8) needed a metric
   the faithfulness/relevance judge didn't express, so a separate `DriftScore`
   chain was authored and validated the same way — reading its traces to confirm
   it rewarded *correcting* a false premise rather than merely *mentioning* the
   trap entity.

**In the walkthrough**, this is shown as a quick LangSmith snapshot: open the
`project-synapse` project, click a `_judge_chain` (or `_drift_chain`) run, and
show the prompt + rationale the judge emitted — then contrast the rubber-stamp
v1 prompt with the current penalizing prompt to demonstrate the
AI-grading-AI tuning loop. This keeps the headline faithfulness/relevance
numbers (§8) honest: the judge is demonstrably discriminating, and we have the
traces to prove how it got there.

---

## 8. Quality: Faithfulness & Relevance

The value proposition targets **95% faithfulness** (the answer is supported by
retrieved context, no hallucination) and **90% relevance** (the answer actually
addresses the question). These are pursued through specific design choices:

- **Grounding prompts** in both pipelines explicitly forbid guessing and
  require an "insufficient context" admission.
- **Structured graph facts as primary source of truth** reduce the surface for
  fabrication in the GraphRAG path.
- **Temperature 0.0** for deterministic, conservative generation.
- **Recall = 100%** on the benchmark means the necessary facts are *present* in
  context, which is a precondition for faithful answers.

**Measured (LLM-as-judge):** the harness scores both metrics directly, using an
**independent judge** (Qwen3-32B) that is a *different model family* from the
Llama generator — so it does not grade its own output. On the current suite the
generator scores **faithfulness 98–100 and relevance 98–100**, meeting the
95%/90% targets, while the judge still docked the Vector baseline to 95 on one
scenario (so it isn't rubber-stamping).

**Honesty note — interpret with care.** These scores come from a **small, clean,
hand-authored corpus**. The self-grading-bias concern is addressed (separate
judge family), and the suite now includes **adversarial / under-specified
scenarios with a drift-resistance metric** (§7.8) — but a perfect-ish score still
means "no contradictions on a small set," **not** a statistically robust 95/90
guarantee. To make the figures fully defensible you would still: (1) expand from
seven to dozens of scenarios, (2) cross-check with a second, stronger judge, and
(3) report confidence intervals. The harness (`compare.py`) is structured so
adding scenarios is the only change needed.

---

### 8.1 The Refusal Path: Explicit "I Don't Know" Verification

Per production RAG design constraints, the system's fallback refusal path is
treated with equal priority to the happy path. To eliminate hallucination when
facing unlinked distractors, out-of-bounds queries, or adversarial inputs,
specialized guarding behavior is enforced across both pipelines:

1. **Vector RAG Guardrail (prompt-enforced):** The baseline grounding prompt
   explicitly restricts response generation to the top-K chunks, mandating an
   immediate admission of "insufficient context" if a structural relationship or
   entity keyword cannot be verified within the retrieved text snippets.
2. **GraphRAG Edge Guardrail (deterministic):** If Node 1 (LLM Extractor)
   isolates keywords that fail fuzzy-matching boundaries or return zero seed
   nodes during the NetworkX / Neo4j link stage, Node 2 passes an empty graph
   path array. Node 3 (Generator) detects this empty context window and returns
   a fixed refusal string **without invoking the LLM at all** — so the model is
   never given the opportunity to invent relational context.

Verified: the out-of-bounds Scenario 4 ("Who leads the quantum cryptography
research lab, and which orbital satellite mission did they oversee?") matches
zero nodes, so GraphRAG short-circuits to the refusal message
(`_REFUSAL_MESSAGE`) with no generation call, while in-scope questions answer
normally.

---

## 9. Performance Engineering

Three performance problems were found and fixed by measurement, not guesswork:

**1. Heavy embedding import (~60s startup).** `sentence-transformers` (25s) +
`torch` (7.7s) + `transformers` (7.9s) was ~41s of dead weight. **Fix:** swap to
**FastEmbed (ONNX, no torch)** and remove that stack entirely.

| Phase | Before | After |
|---|---|---|
| `import app` (startup) | ~60s | **~5s** |
| First query (model cached) | ~26s | ~1–3s |
| Warm query | ~10s | **~1s** |

**2. Hosted embeddings were the wrong place for Nebius.** A brief experiment put
embeddings on Nebius (`Qwen3-Embedding-8B`); measured **~14.7s per query** and
~8+ min to embed the corpus. **Fix:** keep embeddings local (FastEmbed) and put
Nebius on **generation** (~1.5s/call) instead — see §2.2.

**3. Re-embedding the corpus every run.** **Fix:** persist the FAISS index to
disk (`.faiss_cache/<corpus+model hash>`), so the corpus is embedded once and
reloaded instantly thereafter; it auto-rebuilds only when data or model changes.

Other measures: FAISS store and the LangGraph app are built once per process and
cached in memory; `.env` is loaded with `override=True` so a stale shell key
can't silently shadow the project key (this caused a real 401 during
development).

---

## 10. User Interface

`ui.py` (Streamlit, `layout="wide"`):

- **Query-mode toggle (sidebar)** — switch GraphRAG between **Local (2-hop
  traversal)** and **Global (community summaries)**. In Global mode the main pane
  becomes a corpus-wide question box with example prompts, an expander listing the
  detected communities and their LLM summaries, and — after a run — the global
  answer plus a **MAP-step contribution table** (per-community relevance +
  extracted points) so the map-reduce is fully inspectable (see §5.2).
- **Metadata-Filtered Search toggle (sidebar)** — adds the third pipeline (§6)
  as an extra column in the scoreboard + gold-targets tables and a full-width
  panel below the split, showing the applied kind filter and the filtered chunks.
  An optional multiselect pins the kinds manually instead of LLM-inferring them.
- **Scenario buttons** map to the evaluation suite (now seven, incl. the three
  adversarial cases).
- **📊 Comparison scoreboard** (above the answers): a side-by-side table of
  **Recall / Faithfulness / Relevance / Tokens** for Vector RAG vs GraphRAG on
  the selected scenario, plus a callout when GraphRAG out-recalls the baseline.
  Each click runs both pipelines *and* the judge, scored live.
- **Gold-targets breakdown**: a per-entity ✅/❌ table showing exactly which gold
  targets each pipeline recalled (this is where Scenario 2's missing
  *Elena Rostova* / *Neon Pulse* are visible at a glance).
- **Split-screen `st.columns(2)`**: left = Vector RAG answer + raw chunk
  expander; right = GraphRAG answer + **live PyVis graph** + path/prose
  expander.
- **PyVis visualization** parses the `A --[REL]--> B` facts back into a
  NetworkX subgraph, colors nodes by kind (person/campaign/skill/tool/decision/
  document), labels edges with relationship types, applies a force-directed
  layout (`force_atlas_2based`), and renders it inline — so users *see* the
  exact reasoning path behind each answer.

---

## 11. Production Deployment (Pinecone + Neo4j + Gemini)

Project Synapse ships a second, **enterprise variant** that swaps the in-memory
stores for managed services — identical two-pipeline contract and return shape.

| Concern | In-memory (`app.py`) | Production (`app_production.py`) |
|---|---|---|
| Vector store | FAISS (local) | **Pinecone** serverless (`project-synapse`) |
| Knowledge graph | NetworkX | **Neo4j** (Aura) |
| Embeddings | local FastEmbed (bge-small, 384d) | **Google Gemini** `gemini-embedding-001` (3072d) |
| Generation | Nebius Llama-3.3-70B | *same* |
| Graph traversal | Python 2-hop BFS | **native 2-hop Cypher** |
| Judge (eval) | Nebius Qwen3-32B | *same* — `compare_production.py` reuses `compare.run_suite` |

**Files**
- **`db_setup.py`** — provisions + seeds both services from `mock_data.py`.
  Creates the Pinecone index (dimension *derived from the embedder*, and
  auto-recreated on mismatch) and upserts `CREATIVE_DOCUMENTS`; clears Neo4j
  then bulk-`MERGE`s nodes (one `UNWIND` per label) and typed edges (one
  `UNWIND` per relationship type).
- **`app_production.py`** — `run_vector_rag_production` (Pinecone retriever,
  `k=3` → LCEL) and `run_graph_rag_production` (LangGraph: extract → fuzzy
  anchor + **native 2-hop Cypher** → generate). The Neo4j handle is lazy so the
  module imports without DB creds.
- **`embeddings_factory.py`** — `make_embeddings(model_name)` selects Gemini vs
  local FastEmbed by name, so `db_setup` and `app_production` always use the
  **same** embedder (their vector dimensions must match the index).

**Operational notes (learned the hard way)**
- Embeddings use **Gemini `gemini-embedding-001`** (3072-dim, ~0.8s); the
  smaller `text-embedding-004` wasn't enabled on the key. Generation stays on
  Nebius; **Groq is no longer used anywhere**.
- **Neo4j Aura names each instance's database** (e.g. `771a851d`), *not* `neo4j`
  — set `NEO4J_DATABASE`. LangChain's `Neo4jGraph` defaults to `neo4j` and will
  raise `DatabaseNotFound` otherwise.
- The Pinecone vector store relies on a `text` metadata key to rehydrate
  `page_content`; `db_setup.py` writes the document body there.
- **Eval ported:** `compare_production.py` runs the same suite (incl. the
  refusal scenario) against the live Pinecone + Neo4j pipelines. The Streamlit
  `ui.py` still drives the in-memory backends.

---

## 12. Limitations & Future Work

- **Synthetic, small KB.** Real value requires ingesting actual campaign docs,
  style guides, and decision logs. The *mechanism* for this — LLM-based
  entity/relation extraction — is implemented (`graph_builder.py`, §5.1); what
  remains is pointing it at a real, large corpus.
- **Dynamic extraction is lossy vs. curation.** The discovered graph recovers
  only ~16% of curated edges by *exact* triple match (§5.1) — semantically valid
  but differently-shaped. Production use needs entity-resolution and
  schema-canonicalization passes, plus human-in-the-loop edge review, before the
  discovered graph can replace curation outright.
- **Eval set still small.** Faithfulness/relevance/drift are measured by an
  independent judge (different model family) across seven scenarios incl.
  adversarial ones (§7.8), but that is still a small set. Expand the suite,
  cross-check with a second judge, and report confidence intervals before
  treating the figures as guaranteed.
- **Global search cost.** Community summaries are cached, but the first build and
  every map step are LLM calls that scale with the number of communities; on a
  large graph the MAP stage needs batching / parallelism.
- **Reranking implemented, but no lift here.** A cross-encoder rerank stage is
  available (`RERANK_ENABLED`); on this small/clean corpus it doesn't change
  recall because the embedding order already matches the cross-encoder order
  (see §7.5). It's kept for larger, noisier corpora where it should help.
- **PyVis temp-file routing** (multi-user) — see §12.1.

### 12.1 Stateful UI Limitations: PyVis Temporary File Routing

- **Current Behavior:** The inline interactive graph rendering layer inside
  `ui.py` utilizes a static local file write (`net.save_graph("temp_graph.html")`)
  inside the working directory. While this functions flawlessly for a local video
  demonstration or a single-user standalone workspace, it creates a race
  condition vulnerability in a multi-user shared production cluster.
- **Production Resolution:** Moving this interface to a live shared cloud
  deployment (e.g., Streamlit Community Cloud or an enterprise ECS cluster)
  requires modifying the visualization compilation step. The static local file
  write must be swapped out for isolated, dynamically named, per-session
  temporary file streams utilizing Python's built-in `tempfile` library, or
  injected directly as an in-memory base64-encoded HTML string asset into
  `st.components.v1.html`.

---

## 13. Techniques Compared — Capabilities & Trade-offs

Project Synapse deliberately implements *many* techniques so they can be
compared on one corpus. This section is the consolidated map: what each does,
where it wins, what it costs. (§7.7 is the focused Vector-vs-GraphRAG head-to-head;
this is the whole toolbox.)

### 13.1 Retrieval / answering pipelines

**Measured head-to-head — all three retrieval pipelines** over the full 7-scenario
suite at the default `k=2`, scored by the independent Qwen3-32B judge
(reproduce with `uv run python compare.py`):

| Pipeline | Recall (avg) | Faithfulness | Relevance | Tokens | Drift resistance |
|---|---|---|---|---|---|
| 🔎 Vector RAG | 83.3% | 99 | 99 | 1,840 (**1×**) | 100% |
| 🏷️ Metadata-Filtered | **92.9%** | 99 | 99 | 4,385 (~2.4×) | 100% |
| 🕸️ GraphRAG (local) | **100.0%** | 100 | 100 | 7,919 (~4.3×) | 100% |

The clean ordering on this corpus: **GraphRAG > Metadata-Filtered > Vector** on
recall, in exactly the reverse order of token cost. Notable per-scenario
behavior: metadata filtering **recovers the multi-hop Scenario 2 (100% vs Vector's
33%)** by focusing retrieval on the person/skill/campaign kinds, but — like
Vector — still only half-answers the **under-specified Scenario 7 (50%)**, which
only GraphRAG's traversal resolves. All three refuse the out-of-bounds Scenario 4
and hold **100% drift resistance** on the adversarial set (§7.8).

The qualitative map below adds the two retrieval *experiments* (hybrid, rerank)
and global search. Token cost is relative to the dense Vector baseline (**1×**).

| Technique | Mechanism | Best for | Recall behavior | Cost | Key trade-off |
|---|---|---|---|---|---|
| **Vector RAG (dense)** §4 | FAISS top-k over embedded blocks | single-source, FAQ-style lookups | 83.3% suite · 77.8% multi-hop @k=2 · 100% @k=3 | **1×**, 1 LLM call | cheapest, but silently drops facts outside top-k |
| **Hybrid (BM25 + dense)** §7.6 | RRF-fuse lexical + dense | exact names/titles + paraphrase | 93.8% @k=2 (lifts S2, demotes S3) | ~1× (BM25 is lexical) | a *trade* not a free win; helps one query type at another's expense |
| **Cross-encoder rerank** §7.5 | re-score a wide candidate pool | noisy first-stage ordering | no lift here (order already good) | ~1× (local ONNX) | only pays off when first-stage ranking is *wrong* |
| **Metadata-filtered** §6 | LLM infers kinds → filter dense search | type-specific questions; precision/noise control | **92.9%** suite (recovers S2; misses under-specified S7) | ~2.4× (adds a filter-inference call) | an over-tight filter (e.g. excluding `document`) drops the answer chunk |
| **GraphRAG — local 2-hop** §5 | extract → link → traverse edges | multi-hop relationship questions | **100%** at every k | **~4.3×**, 2–3 LLM calls | robust + auditable, but costly and needs a graph |
| **GraphRAG — global** §5.2 | community detection → summaries → map-reduce | corpus-wide "sense-making" questions | n/a (synthesis, not entity recall) | highest (∝ #communities), summaries cached | the only option when no single entity anchors the question |

**One-line guidance.** Reach for **Vector/hybrid** when the answer lives in one
chunk and tokens are tight; **metadata-filtered** when the question is clearly
about one entity type and you want to cut cross-type noise; **GraphRAG local**
when the answer spans relationships or must be auditable; **GraphRAG global**
when the question is about the corpus as a whole. The dashboard runs them
side-by-side so the scoreboard arbitrates instead of a guess.

### 13.2 Ingestion, evaluation & infrastructure techniques

The cross-cutting techniques underneath the pipelines.

| Technique | What it does | Trade-off |
|---|---|---|
| **Curated graph** §3.2 | hand-authored `RELATIONSHIPS` (75 edges) | precise ground truth, but unrealistic — you don't get it free in production |
| **Dynamic LLM ingestion** §5.1 | extracts typed edges from raw briefs | realistic; ~125 edges but only 16% *exact* overlap with curation — needs entity-resolution + human review before it replaces curation |
| **LLM-as-judge** §7.1 | Qwen3-32B scores faithfulness/relevance | independent model family (no self-grading bias); still a small, single-judge eval |
| **Adversarial drift eval** §7.8 | false-premise / under-specified stress tests | proves robustness (100% drift resistance), but 3 hand-built cases, not statistical |
| **Deterministic refusal** §8.1 | empty graph match → refuse with no LLM call | eliminates hallucination on OOB queries; relies on the linker correctly finding zero seeds |
| **LangSmith tracing** §7.9 | traces every judge call for prompt tuning | observability that drove real judge fixes; optional, off unless `LANGCHAIN_TRACING_V2=true` |
| **LangGraph orchestration** §5 | explicit 3-node state machine | inspectable, resumable steps; more ceremony than a plain function |
| **On-disk caching** §9 | FAISS / graph / community caches | embed/extract/summarize once, reload instantly; cache must invalidate on data/model change (handled by content-hash keys) |
| **Local vs hosted split** §2.2 | FastEmbed local, Nebius generation | fast + cheap embeddings, strong generation; two providers to configure |

### 13.3 The honest bottom line

No technique is a universal winner. **GraphRAG (local)** is the most *robust* and
*explainable* retriever and the only one at 100% recall regardless of tuning —
but at ~4× tokens and the cost of maintaining a graph. **Vector RAG** is the
cheapest and is genuinely "good enough" whenever the answer is locally
retrievable; **hybrid** nudges it up but trades one query type for another, and
**reranking** earns its keep only on noisier corpora. **Metadata filtering** lands
squarely in the middle — measured **92.9%** recall at ~2.4× tokens, recovering a
multi-hop case Vector misses by focusing retrieval, without GraphRAG's full cost.
**Global GraphRAG** answers a question class the others structurally cannot. On ingestion, **dynamic extraction**
is the realistic path but is lossy versus curation today. The product decision
Synapse encodes: don't pick blind — run the relevant pipelines side-by-side and
let the independent judge + drift tests decide.

---

## 14. How to Run

**In-memory stack (no external DBs):**
```bash
uv sync                         # install from uv.lock
cp .env.example .env            # add NEBIUS_API_KEY (generation + judge)
uv run python compare.py        # benchmark + adversarial drift chart (§7.8)
uv run python graph_builder.py  # dynamic LLM graph extraction vs curated edges (§5.1)
uv run python community.py      # global community-summary map-reduce (§5.2)
uv run streamlit run ui.py      # interactive dashboard (Local/Global toggle)
```
Needs only `NEBIUS_API_KEY`; embeddings run locally (no key). Set
`RETRIEVER_K=2` in `config.py` (the default) to reproduce the divergent results.

**Feature toggles (env vars):**
```bash
DYNAMIC_GRAPH=true   uv run streamlit run ui.py   # traverse the LLM-discovered graph (§5.1)
```
In the UI, pick **Global (community summaries)** under *Query mode* in the
sidebar to run corpus-wide questions (§5.2), or enable **Metadata-Filtered
Search** to add the third pipeline (§6). First run of each new feature pays
the hosted-LLM cost once, then caches to `.graph_cache/` / `.community_cache/`.

**Production stack (Pinecone + Neo4j + Gemini):**
```bash
# .env also needs: GEMINI_API_KEY, PINECONE_API_KEY,
#                  NEO4J_URI, NEO4J_USERNAME, NEO4J_PASSWORD, NEO4J_DATABASE
uv run python db_setup.py         # provision + seed Pinecone & Neo4j
uv run python app_production.py   # smoke-test both production pipelines
```

**Files**

| File | Role |
|---|---|
| `app.py` | In-memory engine (FAISS + NetworkX): Vector, GraphRAG, and metadata-filtered (§6) pipelines |
| `graph_builder.py` | Dynamic ingestion: LLM extracts typed edges from raw briefs (§5.1) |
| `community.py` | Global GraphRAG: community detection + summaries + map-reduce (§5.2) |
| `compare.py` | Benchmark + LLM judge + adversarial drift chart |
| `compare_production.py` | Runs the `compare.py` suite + judge against the live Pinecone/Neo4j pipelines |
| `ui.py` | Streamlit comparison dashboard (Local/Global toggle + metadata-filtered toggle) |
| `config.py` | Models + tunable params |
| `mock_data.py` | Knowledge base + relationships |
| `db_setup.py` | Provision/seed Pinecone + Neo4j |
| `app_production.py` | Production engine (Pinecone + Neo4j) |
| `embeddings_factory.py` | Gemini / FastEmbed selector |
