"""Model clients.

  * `nebius_sub_client`  — heavy-path specialist sub-agents (accuser, security,
                           tests). Llama 3.3 70B via OpenAI-compatible endpoint.
  * `compiler_client`    — heavier reasoning tier for orchestration, defense, and
                           auto-patching (consolidation + adversarial defense +
                           code generation).
  * `nebius_mini_client` — fast single-pass light-path review.

All are LangChain `BaseChatModel` instances, invoked uniformly with `.invoke()`.

By default each client talks directly to Nebius (OpenAI-compatible). Set
`LITELLM_PROXY_URL` to instead route every tier through a LiteLLM proxy
(`litellm_config.yaml`) that owns provider credentials, fallbacks, and
load-balancing — no change to `graph.py` is needed.
"""

from __future__ import annotations

import os

from dotenv import load_dotenv
from langchain_anthropic import ChatAnthropic
from langchain_openai import ChatOpenAI

# Load variables from a project-root `.env` (no-op if the file is absent).
load_dotenv()

_NEBIUS_BASE_URL = os.getenv("NEBIUS_BASE_URL", "https://api.studio.nebius.com/v1/")

# --- LiteLLM proxy (optional; opt-in routing / fallback / load-balancing) ----
# When LITELLM_PROXY_URL is set, every model tier is routed through a LiteLLM
# proxy (itself OpenAI-compatible) instead of hitting Nebius directly. The proxy
# owns provider credentials, fallbacks, and load-balancing in litellm_config.yaml;
# here we just point each client at it using stable model *aliases*. Either way a
# client is a ChatOpenAI talking to an OpenAI-compatible endpoint, so graph.py and
# the tests (which monkeypatch the client objects) are unaffected.
LITELLM_PROXY_URL = os.getenv("LITELLM_PROXY_URL", "").strip()
LITELLM_MASTER_KEY = os.getenv("LITELLM_MASTER_KEY", "").strip()
_USE_LITELLM = bool(LITELLM_PROXY_URL)

# Public aliases must match litellm_config.yaml `model_list[].model_name`.
_LITELLM_SUB_ALIAS = os.getenv("LITELLM_SUB_MODEL", "review-sub")
_LITELLM_COMPILER_ALIAS = os.getenv("LITELLM_COMPILER_MODEL", "review-compiler")
_LITELLM_MINI_ALIAS = os.getenv("LITELLM_MINI_MODEL", "review-mini")

# Nebius key is required only for the DIRECT path; in proxy mode the proxy holds
# provider credentials, so a placeholder keeps the ChatOpenAI constructor happy.
_NEBIUS_API_KEY = os.getenv("NEBIUS_API_KEY") or ("proxy" if _USE_LITELLM else None)
if _NEBIUS_API_KEY is None:
    raise RuntimeError(
        "NEBIUS_API_KEY is required for direct Nebius access. Set it, or set "
        "LITELLM_PROXY_URL to route every tier through a LiteLLM proxy instead."
    )


def _endpoint(direct_model: str, proxy_alias: str) -> tuple[str, str, str]:
    """Resolve ``(model, base_url, api_key)`` for one tier.

    Proxy mode (``LITELLM_PROXY_URL`` set): the LiteLLM alias + proxy URL + master
    key. Direct mode (default): the Nebius model id + Nebius URL/key — identical to
    the original behavior.
    """
    if _USE_LITELLM:
        return proxy_alias, LITELLM_PROXY_URL, (LITELLM_MASTER_KEY or "sk-noop")
    return direct_model, _NEBIUS_BASE_URL, _NEBIUS_API_KEY


# --- Heavy-path sub-agents (accuser / security / tests) ---------------------
NEBIUS_MODEL = os.getenv("NEBIUS_MODEL", "meta-llama/Llama-3.3-70B-Instruct")
_sub_model, _sub_base, _sub_key = _endpoint(NEBIUS_MODEL, _LITELLM_SUB_ALIAS)

nebius_sub_client: ChatOpenAI = ChatOpenAI(
    model=_sub_model,
    base_url=_sub_base,
    api_key=_sub_key,
    temperature=0.1,
    max_retries=3,
    timeout=120,
)

# --- Heavier reasoning tier (orchestration / defense / auto-patch) ----------
# A stronger reasoning model for consolidation, adversarial defense, and code
# generation. Override with COMPILER_MODEL (e.g. a different Nebius model, or
# point it at Anthropic by editing this file).
# NOTE: the prior default `deepseek-ai/DeepSeek-V3.2` was DEPRECATED off Nebius
# (returns HTTP 404), which broke the entire heavy review path. Default upgraded
# to the active `deepseek-ai/DeepSeek-V4-Pro` tier.
COMPILER_MODEL = os.getenv("COMPILER_MODEL", "deepseek-ai/DeepSeek-V4-Pro")
_comp_model, _comp_base, _comp_key = _endpoint(COMPILER_MODEL, _LITELLM_COMPILER_ALIAS)

compiler_client: ChatOpenAI = ChatOpenAI(
    model=_comp_model,
    base_url=_comp_base,
    api_key=_comp_key,
    temperature=0.1,
    max_retries=3,
    timeout=180,
    max_tokens=8000,
)

# --- Light-path mini model --------------------------------------------------
NEBIUS_MINI_MODEL = os.getenv("NEBIUS_MINI_MODEL", "Qwen/Qwen3-30B-A3B-Instruct-2507")
_mini_model, _mini_base, _mini_key = _endpoint(NEBIUS_MINI_MODEL, _LITELLM_MINI_ALIAS)

nebius_mini_client: ChatOpenAI = ChatOpenAI(
    model=_mini_model,
    base_url=_mini_base,
    api_key=_mini_key,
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
