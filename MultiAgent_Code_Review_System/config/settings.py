"""Model clients.

  * `nebius_sub_client`  — heavy-path specialist sub-agents (accuser, security,
                           tests). Llama 3.3 70B via OpenAI-compatible endpoint.
  * `compiler_client`    — heavier reasoning tier for orchestration, defense, and
                           auto-patching (consolidation + adversarial defense +
                           code generation).
  * `nebius_mini_client` — fast single-pass light-path review.

All are LangChain `BaseChatModel` instances, invoked uniformly with `.invoke()`.
"""

from __future__ import annotations

import os

from dotenv import load_dotenv
from langchain_anthropic import ChatAnthropic
from langchain_openai import ChatOpenAI

# Load variables from a project-root `.env` (no-op if the file is absent).
load_dotenv()

_NEBIUS_BASE_URL = os.getenv("NEBIUS_BASE_URL", "https://api.studio.nebius.com/v1/")
_NEBIUS_API_KEY = os.environ["NEBIUS_API_KEY"]

# --- Heavy-path sub-agents (accuser / security / tests) ---------------------
NEBIUS_MODEL = os.getenv("NEBIUS_MODEL", "meta-llama/Llama-3.3-70B-Instruct")

nebius_sub_client: ChatOpenAI = ChatOpenAI(
    model=NEBIUS_MODEL,
    base_url=_NEBIUS_BASE_URL,
    api_key=_NEBIUS_API_KEY,
    temperature=0.1,
    max_retries=3,
    timeout=120,
)

# --- Heavier reasoning tier (orchestration / defense / auto-patch) ----------
# A stronger reasoning model for consolidation, adversarial defense, and code
# generation. Override with COMPILER_MODEL (e.g. a different Nebius model, or
# point it at Anthropic by editing this file).
COMPILER_MODEL = os.getenv("COMPILER_MODEL", "deepseek-ai/DeepSeek-V3.2")

compiler_client: ChatOpenAI = ChatOpenAI(
    model=COMPILER_MODEL,
    base_url=_NEBIUS_BASE_URL,
    api_key=_NEBIUS_API_KEY,
    temperature=0.1,
    max_retries=3,
    timeout=180,
    max_tokens=8000,
)

# --- Light-path mini model --------------------------------------------------
NEBIUS_MINI_MODEL = os.getenv("NEBIUS_MINI_MODEL", "Qwen/Qwen3-30B-A3B-Instruct-2507")

nebius_mini_client: ChatOpenAI = ChatOpenAI(
    model=NEBIUS_MINI_MODEL,
    base_url=_NEBIUS_BASE_URL,
    api_key=_NEBIUS_API_KEY,
    temperature=0.1,
    max_retries=3,
    timeout=90,
    max_tokens=2000,  # bounded output keeps the light path cheap
)

# Backward-compatible alias.
nebius_client = nebius_sub_client

# --- Checkpointer selection -------------------------------------------------
# Swap the LangGraph checkpointer without touching graph.py:
#   CHECKPOINTER_BACKEND=sqlite  -> SqliteSaver (default; durable, file-local,
#                                   low RAM, survives restarts)
#   CHECKPOINTER_BACKEND=memory  -> MemorySaver (in-process RAM; ephemeral)
# Default is durable on-disk so the HITL interrupt/resume survives a restart and
# concurrent sessions don't accumulate in one process's heap.
CHECKPOINTER_BACKEND = os.getenv("CHECKPOINTER_BACKEND", "sqlite").strip().lower()
CHECKPOINT_DB_PATH = os.getenv("CHECKPOINT_DB_PATH", "checkpoints.sqlite")

# --- Optional Anthropic client (unused by default; kept for easy swap-in) ---
CLAUDE_MODEL = os.getenv("CLAUDE_MODEL", "claude-opus-4-8")
_anthropic_key = os.getenv("ANTHROPIC_API_KEY")
if _anthropic_key in (None, "", "your-anthropic-key-here"):
    _anthropic_key = None

claude_client = (
    ChatAnthropic(model=CLAUDE_MODEL, api_key=_anthropic_key, max_tokens=8000, timeout=120)
    if _anthropic_key
    else None
)
