"""Embedding-provider factory shared by the production scripts.

Picks the embedding backend from the model name so db_setup.py and
app_production.py always build the *same* embedder (their dimensions must match):

    "models/gemini-embedding-001"  -> Google Gemini (hosted, free tier)
    "BAAI/bge-small-en-v1.5"        -> local FastEmbed (ONNX, no key)
"""

from __future__ import annotations

import os


def make_embeddings(model_name: str):
    """Return a LangChain Embeddings object for the given model name."""
    name = model_name.lower()
    if "gemini" in name or "text-embedding-0" in name or model_name.startswith("models/"):
        from langchain_google_genai import GoogleGenerativeAIEmbeddings

        api_key = os.getenv("GEMINI_API_KEY") or os.getenv("GOOGLE_API_KEY")
        return GoogleGenerativeAIEmbeddings(model=model_name, google_api_key=api_key)

    from langchain_community.embeddings import FastEmbedEmbeddings

    return FastEmbedEmbeddings(model_name=model_name)
