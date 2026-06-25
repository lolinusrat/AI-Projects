"""Dedicated agentic memory layer (Mem0) — learns the reviewer's curation habits.

Goal: when a maintainer keeps rejecting the *same kind* of finding through the
HITL dashboard, remember that preference so the `defender_node` can auto-dismiss
those confirmed false positives on future runs of the same repo — without
bothering the human again.

  * Write side  — `record_rejections(repo_url, rejected)` is called from
                  `finalize_node` after approval; it stores each human-rejected
                  finding as a memory scoped to that repository.
  * Read side   — `recall_auto_reject_preferences(repo_url)` is called from
                  `defender_node`; it returns the finding "types" that have been
                  rejected at least `MEM0_AUTO_REJECT_THRESHOLD` times, which the
                  defender then drops as known false positives.

Design posture (matches the optional Anthropic client / LangSmith / LiteLLM
proxy): the whole layer is OPT-IN and GRACEFULLY DEGRADES. If Mem0 isn't
installed or configured, every entry point is a safe no-op (recall returns [],
record does nothing), so the graph behaves exactly as before.

Backends, in priority order:
  1. MEM0_API_KEY set  -> Mem0 Platform (hosted; no local embedder/vector store).
  2. MEM0_ENABLED=true -> Mem0 OSS, reusing the Nebius OpenAI-compatible endpoint
                          for the LLM + embedder and a local Chroma vector store.
  3. otherwise          -> disabled (no-op).
"""

from __future__ import annotations

import os
from typing import Any, Dict, List

# Number of times a finding "type" must be rejected before the defender starts
# auto-dismissing it. The senior-dev example ("rejected 5 times in a row") maps
# to setting this to 5; the default is deliberately lower so the memory becomes
# useful sooner.
AUTO_REJECT_THRESHOLD = int(os.getenv("MEM0_AUTO_REJECT_THRESHOLD", "3"))

# Cached client: None = not yet initialized; False = initialized-but-disabled.
_client: Any = None


def _normalize_title(title: str) -> str:
    """Collapse a finding title to a stable signature for counting repeat
    rejections (case/space-insensitive)."""
    return " ".join((title or "").strip().lower().split())


def _user_id(repo_url: str) -> str:
    """Mem0 scopes memories by user_id; we scope by repository so preferences
    learned on one repo never leak into another."""
    return f"repo::{repo_url}"


def _init_client() -> Any:
    """Build the Mem0 client per the configured backend, or return False to mark
    the layer disabled. Never raises — any failure degrades to a no-op."""
    api_key = os.getenv("MEM0_API_KEY", "").strip()
    if api_key in ("", "your-mem0-key-here"):  # ignore the .env placeholder
        api_key = ""
    enabled = os.getenv("MEM0_ENABLED", "").strip().lower() in ("1", "true", "yes")
    if not api_key and not enabled:
        return False

    try:
        if api_key:
            from mem0 import MemoryClient  # hosted platform

            return MemoryClient(api_key=api_key)

        # OSS: reuse the Nebius OpenAI-compatible endpoint for LLM + embedder.
        from mem0 import Memory

        nebius_key = os.getenv("NEBIUS_API_KEY")
        base_url = os.getenv("NEBIUS_BASE_URL", "https://api.studio.nebius.com/v1/")
        config = {
            "llm": {
                "provider": "openai",
                "config": {
                    # Same Nebius deprecation as COMPILER_MODEL: V3.2 404s, use V4-Pro.
                    "model": os.getenv("MEM0_LLM_MODEL", "deepseek-ai/DeepSeek-V4-Pro"),
                    "api_key": nebius_key,
                    "openai_base_url": base_url,
                    "temperature": 0.1,
                },
            },
            "embedder": {
                "provider": "openai",
                "config": {
                    "model": os.getenv("MEM0_EMBEDDER_MODEL", "BAAI/bge-en-icl"),
                    "api_key": nebius_key,
                    "openai_base_url": base_url,
                },
            },
            "vector_store": {
                "provider": "chroma",
                "config": {
                    "collection_name": "code_review_rejections",
                    "path": os.getenv("MEM0_VECTOR_PATH", "mem0_store"),
                },
            },
        }
        return Memory.from_config(config)
    except Exception as exc:  # noqa: BLE001 — any import/config failure -> no-op
        print(f"[memory] Mem0 unavailable, running without long-term memory: {exc}")
        return False


def _get_client() -> Any:
    """Lazily initialize and cache the client (or the disabled sentinel)."""
    global _client
    if _client is None:
        _client = _init_client()
    return _client or None


def _add(client: Any, text: str, uid: str, metadata: Dict[str, Any]) -> None:
    """Store one memory, tolerating signature differences across Mem0 backends.

    Prefer `infer=False` (raw event log) so repeat rejections aren't merged and
    the count stays exact; fall back if a backend doesn't accept that kwarg.
    """
    messages = [{"role": "user", "content": text}]
    try:
        client.add(messages, user_id=uid, metadata=metadata, infer=False)
    except TypeError:
        client.add(messages, user_id=uid, metadata=metadata)


def _get_all(client: Any, uid: str) -> Any:
    """Fetch all memories for a user across Mem0 backends.

    OSS `Memory.get_all` takes `user_id=`; hosted `MemoryClient.get_all` (v2)
    rejects that and requires `filters={'user_id': ...}` + `version='v2'`.
    """
    try:
        return client.get_all(user_id=uid)
    except Exception:  # noqa: BLE001 — hosted v2 filter API
        return client.get_all(version="v2", filters={"user_id": uid})


def _as_items(raw: Any) -> List[Dict[str, Any]]:
    """Normalize get_all() return shapes (dict {'results': [...]} vs plain list)."""
    if isinstance(raw, dict):
        return raw.get("results", []) or []
    return raw or []


def get_memories(repo_url: str | None) -> List[Dict[str, Any]]:
    """Return every stored memory for a repo as a normalized list of dicts (each
    with at least an 'id', a text field, and 'metadata'); [] when memory is
    disabled, empty, or unreadable.

    Powers the Streamlit memory-audit panel. Applies the same per-repo scoping the
    writer uses (`_user_id`) so the panel shows exactly what the agents persisted.
    """
    if not repo_url:
        return []
    client = _get_client()
    if not client:
        return []
    try:
        return _as_items(_get_all(client, _user_id(repo_url)))
    except Exception as exc:  # noqa: BLE001 — the UI must never crash on memory I/O
        print(f"[memory] failed to list memories: {exc}")
        return []


def delete_memory(memory_id: str | None) -> bool:
    """Delete a single memory by id across Mem0 backends. Returns True on success;
    False if memory is disabled or the delete failed. Never raises."""
    if not memory_id:
        return False
    client = _get_client()
    if not client:
        return False
    try:
        try:
            client.delete(memory_id=memory_id)
        except TypeError:  # backends that accept a positional id
            client.delete(memory_id)
        return True
    except Exception as exc:  # noqa: BLE001
        print(f"[memory] failed to delete {memory_id}: {exc}")
        return False


def record_rejections(repo_url: str | None, rejected: List[Dict[str, Any]]) -> None:
    """Persist the human's rejected findings for this repo (no-op if disabled)."""
    if not repo_url or not rejected:
        return
    client = _get_client()
    if not client:
        return
    uid = _user_id(repo_url)
    for finding in rejected:
        title = (finding.get("title") or "").strip()
        if not title:
            continue
        file_path = (finding.get("file_path") or "").strip()
        note = (finding.get("approver_note") or "").strip()
        desc = (finding.get("description") or "").strip()
        text = (
            f"The maintainer rejected the finding '{title}'"
            + (f" in {file_path}" if file_path else "")
            + "."
            + (f" Details: {desc}" if desc else "")
            + (f" Reviewer note: {note}" if note else "")
        )
        metadata = {
            "kind": "rejection",
            "title": _normalize_title(title),
            "title_display": title,
            "file_path": file_path,
        }
        try:
            _add(client, text, uid, metadata)
        except Exception as exc:  # noqa: BLE001 — memory must never break a review
            print(f"[memory] failed to record rejection: {exc}")
            return


def recall_auto_reject_preferences(repo_url: str | None) -> List[str]:
    """Return finding-type descriptions rejected >= AUTO_REJECT_THRESHOLD times
    for this repo — the confirmed false positives the defender should drop.

    Safe no-op (returns []) when memory is disabled or nothing qualifies.
    """
    if not repo_url:
        return []
    client = _get_client()
    if not client:
        return []
    uid = _user_id(repo_url)
    try:
        items = _as_items(_get_all(client, uid))
    except Exception as exc:  # noqa: BLE001 — degrade to no learned preferences
        print(f"[memory] failed to recall preferences: {exc}")
        return []

    # Count rejections per normalized title; keep one human-readable exemplar.
    counts: Dict[str, int] = {}
    exemplar: Dict[str, str] = {}
    for item in items:
        meta = item.get("metadata") or {}
        if meta.get("kind") != "rejection":
            continue
        sig = meta.get("title") or _normalize_title(item.get("memory") or item.get("text") or "")
        if not sig:
            continue
        counts[sig] = counts.get(sig, 0) + 1
        if sig not in exemplar:
            display = meta.get("title_display") or sig
            file_path = meta.get("file_path") or ""
            exemplar[sig] = f"{display}" + (f" (e.g. {file_path})" if file_path else "")

    return [
        f"{exemplar[sig]} — dismissed {n}× by the maintainer"
        for sig, n in counts.items()
        if n >= AUTO_REJECT_THRESHOLD
    ]
