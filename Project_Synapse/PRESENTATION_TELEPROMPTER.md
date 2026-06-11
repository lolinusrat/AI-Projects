# Project Synapse — Teleprompter (spoken lines + micro-cues)

_Read top to bottom. Pauses = paragraph breaks. `‹cue›` = quick on-screen action, don't read aloud. ~4 min (≈5 with the optional retrieval-experiment beat)._

---

`‹title slide›`

Creative agencies run on relationships — who approved a decision, which designer has a skill, what tool a campaign used. But that knowledge is scattered across briefs, decision logs, and people's heads.

The questions leadership asks are multi-hop: "Who approved the virtual-sets call on the Lumina launch, and what tool did it involve?" The answer lives across three different records. Standard search often can't connect them.

---

`‹show app split-screen›`

Project Synapse answers those questions — and proves how it got the answer. It runs the same question through two pipelines, side by side.

On the left, a classic Vector RAG baseline: embed everything, retrieve the most similar text chunks.

On the right, a stateful GraphRAG pipeline: it builds a knowledge graph of the agency and traverses relationships to find the answer.

---

`‹architecture diagram›`

Under the hood, generation runs on Nebius — Llama 3.3 70B. Embeddings run locally with FastEmbed, into a FAISS store.

The GraphRAG side is a three-step LangGraph state machine. First, an LLM extracts the entities and relationships from your question. Second, a linker matches them to nodes in a knowledge graph — fifty-five nodes, seventy-five typed edges — and does a two-hop traversal to gather the connected facts. Third, it blends those graph facts with supporting documents and generates a grounded answer.

And every answer is scored by an independent judge — a different model, Qwen 3 32B — so it isn't grading its own work.

---

`‹click Scenario 2›`

Let's run a real multi-hop question: "We want to use Spark AR Filter Design — which talent has this skill, and what campaign did they use it on?"

`‹point to scoreboard›` Here's the scoreboard. Look at recall. GraphRAG hits one hundred percent — it found the designer, the skill, and the campaign. Vector RAG only manages thirty-three percent.

`‹expand Gold targets breakdown›` This breakdown shows exactly why. Vector RAG retrieved the skill, but missed Elena Rostova and the Neon Pulse campaign — those facts were in chunks that ranked just below the cutoff. GraphRAG didn't depend on similarity ranking; it walked the graph edges straight to them.

`‹scroll to PyVis graph›` And this is the actual reasoning path — the live two-hop subgraph the answer was built from. You can see the skill connecting to the person, connecting to the campaign.

**[OPTIONAL — retrieval experiment; skip for the 4-min cut]**
`‹still on Scenario 2; toggle Rerank ON in sidebar›` Could we just fix the baseline instead? A cross-encoder reranker — no change; the embedding order was already optimal. `‹toggle Hybrid ON›` But hybrid retrieval — BM25 plus dense — recovers it. Lexical matching surfaces the chunk that similarity buried, and Scenario 2 jumps to a hundred percent. `‹click "Run all scenarios"›` Across the whole suite that lifts the baseline from about 83 to 94 percent — stronger, but GraphRAG still leads at a hundred, because it never depended on retrieval ranking in the first place. `‹toggle Hybrid and Rerank back OFF›`
**[END OPTIONAL]**

`‹click Scenario 1 or 3›` On simpler questions, where the answer sits in one document, both pipelines tie — which is the honest result. GraphRAG's edge shows up on the hard, multi-hop ones.

`‹click Scenario 4›` And just as important: what happens when the answer isn't in the data? Scenario four asks about a quantum cryptography lab that doesn't exist here. Both pipelines refuse cleanly — no hallucination. GraphRAG does it deterministically: zero matching nodes, so it never even calls the model. We treat that refusal path as a first-class requirement, not an afterthought.

---

`‹show aggregate results table›`

Across the suite, GraphRAG averages one hundred percent recall versus Vector RAG's seventy-eight, with both staying faithful and relevant per the independent judge.

The trade-off is cost: GraphRAG uses roughly four times the tokens, because it feeds structured facts and supporting prose to the model.

So the takeaway isn't "graphs always win." It's that when answers are scattered across relationships — exactly the creative-agency case — graph traversal is robust where similarity search silently drops facts.

---

`‹show in-memory vs production table›`

And this isn't just a notebook demo. The exact same two-pipeline design runs on enterprise services with a one-file swap: Pinecone for the vector store, Neo4j for the knowledge graph, and Gemini embeddings — generation stays on Nebius. The graph traversal becomes a native two-hop Cypher query instead of in-memory Python. The same benchmark runs against the live services — GraphRAG still hits one hundred percent recall, the baseline trails, and both honor the refusal path. The evaluation holds from prototype to production.

---

`‹title card›`

Project Synapse turns scattered agency knowledge into answers you can trust — locally or in the cloud — and shows the receipts. Thanks for watching.
