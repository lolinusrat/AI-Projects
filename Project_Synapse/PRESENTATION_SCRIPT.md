# Project Synapse — 3–4 Minute Recording Script

**Format:** screen recording of the Streamlit app + a few slides/voiceover.
**Total runtime:** ~4:10 core (≈5:10 with the retrieval-experiment beat, ≈7:10 with the Advanced GraphRAG + LangSmith beats). Spoken lines are in quotes; `[ACTION]` cues are stage directions.
**Tip:** start the app first (`uv run streamlit run ui.py`) and pre-click Scenario 2 once so the FAISS index is warm.

---

## 0:00 – 0:25 — Hook & the problem
`[ON SCREEN: title — "Project Synapse: Creative Media GraphRAG Workspace"]`

> "Creative agencies run on relationships — who approved a decision, which designer has a skill, what tool a campaign used. But that knowledge is scattered across briefs, decision logs, and people's heads.
>
> The questions leadership asks are *multi-hop*: 'Who approved the virtual-sets call on the Lumina launch, and what tool did it involve?' The answer lives across three different records. Standard search often can't connect them."

## 0:25 – 0:55 — What Project Synapse is
`[ON SCREEN: the app's split-screen layout]`

> "Project Synapse answers those questions and proves *how* it got the answer. It runs the same question through two pipelines, side by side:
>
> On the left, a classic **Vector RAG** baseline — embed everything, retrieve the most similar text chunks.
>
> On the right, a **stateful GraphRAG** pipeline — it builds a knowledge graph of the agency and *traverses relationships* to find the answer."

## 0:55 – 1:40 — Architecture
`[ON SCREEN: a simple architecture diagram or the DESIGN.md component map]`

> "Under the hood: generation runs on **Nebius**, using Llama-3.3-70B. Embeddings run **locally** with FastEmbed, into a FAISS store.
>
> The GraphRAG side is a three-step **LangGraph** state machine. First, an LLM extracts the entities and relationships from your question. Second, a linker matches them to nodes in a NetworkX knowledge graph — 55 nodes, 75 typed edges — and does a **two-hop traversal** to gather the connected facts. Third, it blends those graph facts with supporting documents and generates a grounded answer.
>
> And every answer is scored by an **independent judge** — a different model, Qwen-3-32B on Nebius — so it isn't grading its own work."

## 1:40 – 3:00 — Live demo
`[ACTION: click "Scenario 2" in the app]`

> "Let's run a real multi-hop question: *'We want to use Spark AR Filter Design — which talent has this skill, and what campaign did they use it on?'*"

`[ACTION: point to the 📊 Comparison table as it renders]`

> "Here's the scoreboard. Look at **recall**. GraphRAG hits **100%** — it found the designer, the skill, and the campaign. Vector RAG only manages **33%**."

`[ACTION: expand the "Gold targets" breakdown]`

> "This breakdown shows exactly why. Vector RAG retrieved the skill, but **missed Elena Rostova and the Neon Pulse campaign** — those facts were in chunks that ranked just below the cutoff. GraphRAG didn't depend on similarity ranking; it walked the graph edges straight to them."

`[ACTION: scroll to the PyVis graph on the right]`

> "And this is the actual reasoning path — the live two-hop subgraph the answer was built from. You can see the skill connecting to the person, connecting to the campaign."

### [OPTIONAL +60s — retrieval experiment; skip for the tight 4-min cut]
`[ACTION: stay on Scenario 2; in the sidebar toggle "Cross-encoder rerank" ON]`

> "Could we just strengthen the baseline instead? A cross-encoder reranker — no change; the embedding order was already optimal."

`[ACTION: toggle "Hybrid (BM25 + dense)" ON — watch Scenario 2 flip to 100%]`

> "But hybrid retrieval — BM25 plus dense — recovers it. Lexical matching surfaces the chunk that pure similarity buried, so Scenario 2 jumps to 100%."

`[ACTION: click "Run all scenarios (suite aggregate)"]`

> "Across the whole suite that lifts the baseline from about 83 to 94 percent — stronger, but GraphRAG still leads at 100, because it never depended on retrieval ranking in the first place."

`[ACTION: toggle Hybrid + Rerank back OFF to reset state]`

`[ACTION: click Scenario 1 or 3 briefly]`

> "On simpler questions where the answer sits in one document, both pipelines tie — which is the honest result. GraphRAG's edge shows up on the *hard*, multi-hop ones."

`[ACTION: click "Scenario 4" — the out-of-bounds question]`

> "And just as important: what happens when the answer *isn't* in the data? Scenario 4 asks about a 'quantum cryptography lab' that doesn't exist here. Both pipelines **refuse cleanly — no hallucination**. GraphRAG does it *deterministically*: zero matching nodes, so it never even calls the model. We treat that refusal path as a first-class requirement, not an afterthought."

### [OPTIONAL +90s — Advanced GraphRAG showcase; skip for the tight 4-min cut]
`[ACTION: in the sidebar, switch "Query mode" to "Global (community summaries)"]`

> "Local two-hop search is great for pointed questions, but it can't answer *global* ones — like 'what are the operational bottlenecks across all our Q4 projects?' There's no single entity to anchor on.
>
> So Synapse also does **global GraphRAG**: it detects communities in the graph, has the LLM summarize each one, then map-reduces those summaries into an answer."

`[ACTION: expand "Detected communities", then run the bottlenecks question]`

> "Here are the seven communities it found — Immersive Production, Brand Revitalization, and so on. And here's the global answer, with a table showing exactly which communities contributed and how relevant each was. That's map-reduce over the whole graph, fully auditable."

`[ACTION: show terminal — 'uv run python graph_builder.py']`

> "One more thing on ingestion. That graph isn't hand-drawn — `graph_builder.py` extracts the typed edges from raw briefs using an LLM with structured output. Curated or LLM-discovered, the pipeline traverses it the same way."

`[ACTION: show terminal — 'uv run python compare.py', scroll to the drift chart]`

> "And to prove the evaluation isn't brittle, the benchmark includes **adversarial** queries — false premises, false attributions, ambiguous questions. The drift-resistance chart shows both pipelines hold at 100%: they correct the bad premise instead of parroting it."

### [OPTIONAL +30s — LangSmith judge tuning]
`[ACTION: open LangSmith → the "project-synapse" project → click a judge run]`

> "The grader is itself an AI — Qwen-3-32B — so I tuned it with **LangSmith**. Every judge call is traced. My first prompt rubber-stamped everything 100; the traces showed it never penalized unsupported claims. I tightened the prompt to dock each hallucinated fact, and the traces also caught the judge emitting scores as strings, which I fixed with a coercion validator. Using one AI to fine-tune the grading of another — and keeping the receipts."

## 3:00 – 3:30 — Results & honest takeaway
`[ON SCREEN: the head-to-head comparison table (DESIGN.md §6.7) — recall, faithfulness/relevance, token cost, robustness]`

> "Across the suite, GraphRAG averages **100% recall** versus Vector RAG's **78%**, with both staying faithful and relevant per the independent judge.
>
> The trade-off is cost: GraphRAG uses roughly **four times the tokens**, because it feeds structured facts *and* supporting prose to the model.
>
> So the takeaway isn't 'graphs always win.' It's that when answers are scattered across relationships — exactly the creative-agency case — graph traversal is robust where similarity search silently drops facts."

## 3:30 – 3:55 — Production architecture
`[ON SCREEN: the in-memory vs production table from DESIGN.md §10, or a simple two-column diagram]`

> "And this isn't just a notebook demo. The exact same two-pipeline design runs on enterprise services with a one-file swap: **Pinecone** for the vector store, **Neo4j** for the knowledge graph, and **Gemini** embeddings — generation stays on Nebius. The graph traversal becomes a native two-hop **Cypher** query instead of in-memory Python. The same benchmark runs against the live services — GraphRAG still hits 100% recall, the baseline trails, and both honor the refusal path. The evaluation holds from prototype to production."

## 3:55 – 4:10 — Close
`[ON SCREEN: title card again]`

> "Project Synapse turns scattered agency knowledge into answers you can trust — locally or in the cloud — and shows the receipts. Thanks for watching."

---

### Quick reference — numbers to say correctly
- Knowledge graph: **55 nodes, 75 edges**, 13 relationship types.
- Retrieval budget in the demo: **top-2** (`RETRIEVER_K = 2`).
- Headline (in-memory): GraphRAG **100%** recall vs Vector RAG **77.8%**; Scenario 2 is **100% vs 33%**.
- Refusal scenario (4): **both pipelines refuse ✅** the out-of-bounds query; GraphRAG refuses deterministically (no LLM call).
- Models (in-memory): generation **Nebius Llama-3.3-70B**, embeddings **local FastEmbed (bge-small)**, judge **Nebius Qwen3-32B**.
- Cost: GraphRAG ≈ **4× tokens** of Vector RAG.
- Production stack: **Pinecone** (vectors) + **Neo4j/Aura** (graph) + **Gemini** `gemini-embedding-001` (embeddings); seed with `db_setup.py`, benchmark with `compare_production.py`.
- Production result (verified): GraphRAG **100%** recall vs Vector RAG **91.7%**; both refuse Scenario 4. (Vector higher than in-memory because prod uses `k=3` + Gemini 3072-dim. 93.8% is the *in-memory hybrid* number — don't confuse the two.)
- Retrieval experiments (optional talking point): cross-encoder **rerank = no lift** (embedding order already optimal); **hybrid BM25+dense = lift** (in-memory k=2 Vector RAG 83.3% → 93.8%, recovers Scenario 2). Both are live toggles in the UI sidebar. GraphRAG stays 100% regardless — it doesn't depend on retrieval ranking.
- Advanced GraphRAG (optional beats): **dynamic ingestion** (`graph_builder.py`, `DYNAMIC_GRAPH=true`) — LLM extracts ~125 typed edges from raw briefs; **global community search** (`community.py`, Local/Global sidebar toggle) — **7 communities** detected, map-reduced for corpus-wide questions; **adversarial eval** (`compare.py`) — 3 stress scenarios, both pipelines hold **100% drift resistance**.
- LangSmith judge tuning: enable with `LANGCHAIN_TRACING_V2=true`; traces drove three fixes — stop the v1 rubber-stamp (now docks the baseline to 95), coerce string scores to int, and add a separate drift judge. Show a `_judge_chain` run in the `project-synapse` project.
