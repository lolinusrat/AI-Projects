"""Central configuration for Project Synapse.

All tunable parameters live here so that app.py / compare.py / ui.py stay clean.
Values can be overridden via environment variables (handy for swapping models).
"""

import os

# --- Model selection -------------------------------------------------------
# Generation: Nebius AI Studio (hosted Llama-3.3-70B). Requires NEBIUS_API_KEY.
#   Measured ~1.5s/call -- Nebius is used here because that is the high-frequency
#   path where it performs well. (Its only embedding model is an 8B monster at
#   ~15s/call, so embeddings are kept local instead.)
# Embeddings: local FastEmbed (ONNX) -> FAISS. Fast, no network, no billing.
# Judge: Nebius Qwen3-32B -- a DIFFERENT model family from the Llama generator,
#   so the judge never grades answers written by its own model (no self-bias).
MODEL_LLM = os.getenv("MODEL_LLM", "meta-llama/Llama-3.3-70B-Instruct")
MODEL_EMBED = os.getenv("MODEL_EMBED", "BAAI/bge-small-en-v1.5")
MODEL_JUDGE = os.getenv("MODEL_JUDGE", "Qwen/Qwen3-32B")

# Production embeddings (Pinecone). Hosted Google Gemini by default; needs
# GEMINI_API_KEY. The in-memory app.py keeps using local MODEL_EMBED above.
MODEL_EMBED_PROD = os.getenv("MODEL_EMBED_PROD", "models/gemini-embedding-001")

# Generation temperature. Kept low for factual, deterministic answers.
TEMPERATURE = float(os.getenv("SYNAPSE_TEMPERATURE", "0.0"))

# --- Vector RAG baseline parameters ---------------------------------------
CHUNK_SIZE = 300
CHUNK_OVERLAP = 50
RETRIEVER_K = int(os.getenv("RETRIEVER_K", "2"))  # chunks finally handed to the LLM

# --- Optional reranking stage (experiment) --------------------------------
# When enabled, the Vector baseline retrieves RERANK_FETCH_K candidates by
# similarity, reranks them with a local cross-encoder, and keeps the top
# RETRIEVER_K. Same LLM context budget, better-chosen chunks.
RERANK_ENABLED = os.getenv("RERANK_ENABLED", "false").lower() in ("1", "true", "yes")
RERANK_FETCH_K = int(os.getenv("RERANK_FETCH_K", "10"))
RERANK_MODEL = os.getenv("RERANK_MODEL", "Xenova/ms-marco-MiniLM-L-6-v2")

# --- Optional hybrid retrieval (experiment) -------------------------------
# When enabled, the Vector baseline fuses dense (FAISS) + sparse (BM25 lexical)
# candidates via Reciprocal Rank Fusion, then keeps the top RETRIEVER_K (after
# reranking, if that's also on). Adds lexical matching to pure similarity.
HYBRID_ENABLED = os.getenv("HYBRID_ENABLED", "false").lower() in ("1", "true", "yes")
RRF_K = int(os.getenv("RRF_K", "60"))  # RRF damping constant

# --- GraphRAG parameters ---------------------------------------------------
GRAPH_HOPS = 2  # breadth-first traversal depth outward from matched seeds
FUZZY_CUTOFF = 0.72  # difflib character-similarity threshold for node matching

# When enabled, the knowledge graph is DISCOVERED from raw briefs by an LLM
# (graph_builder.py) instead of read from the curated RELATIONSHIPS table. This
# is the realistic ingestion path; it costs one extraction pass (cached) and the
# recovered edges may differ slightly from the hand-authored ground truth.
DYNAMIC_GRAPH = os.getenv("DYNAMIC_GRAPH", "false").lower() in ("1", "true", "yes")

# --- Global GraphRAG (community summaries) ---------------------------------
# Resolution for greedy-modularity community detection over the undirected
# projection of the graph (higher -> more, smaller communities).
COMMUNITY_RESOLUTION = float(os.getenv("COMMUNITY_RESOLUTION", "1.0"))
