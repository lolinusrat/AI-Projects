"""Register Nebius model pricing in the LangSmith model price map.

LangSmith captures token *counts* for every LLM call but shows USD cost only for
models it has pricing for. Our models are custom Nebius ids, so the cost column is
empty by default. This registers a price-map entry per tier so LangSmith computes
cost from the token usage already on each run.

Pricing matches on the run's model id (``ls_model_name`` / invocation ``model``)
via ``match_pattern``; costs are per **single** token (USD/1M ÷ 1e6). The script
is idempotent: it skips any entry whose name already exists.

Prices (Nebius Base, USD per 1M tokens, looked up 2026-06-24):
  * meta-llama/Llama-3.3-70B-Instruct      $0.13 in / $0.40 out
  * deepseek-ai/DeepSeek-V3.2              $0.50 in / $1.50 out  (deprecated tier)
  * deepseek-ai/DeepSeek-V4-Pro            $0.50 in / $1.50 out  (PROXY — see below)
  * Qwen/Qwen3-30B-A3B-Instruct-2507       $0.10 in / $0.30 out

    python scripts/register_model_prices.py
"""

from __future__ import annotations

import json
import os
import urllib.error
import urllib.request
from pathlib import Path

from dotenv import load_dotenv

load_dotenv(dotenv_path=str(Path(__file__).resolve().parent.parent / ".env"))

_PER_1M = 1e-6  # USD/1M tokens -> USD/token

# (name, model-id regex, input $/1M, output $/1M)
# DeepSeek-V4-Pro PROXY pricing: the active compiler tier replacing the deprecated
# V3.2 has no official published Nebius rate yet, so we carry forward the previous
# DeepSeek tier's structure ($0.50 in / $1.50 out per 1M) as a documented proxy
# until provider rates are published — keeping cost telemetry continuous.
_ENTRIES = [
    ("nebius/Llama-3.3-70B-Instruct", r"^(?:[^/]+/)*Llama-3\.3-70B-Instruct$", 0.13, 0.40),
    ("nebius/DeepSeek-V3.2", r"^(?:[^/]+/)*DeepSeek-V3\.2$", 0.50, 1.50),
    ("nebius/DeepSeek-V4-Pro", r"^(?:[^/]+/)*DeepSeek-V4-Pro$", 0.50, 1.50),  # PROXY
    ("nebius/Qwen3-30B-A3B-Instruct-2507", r"^(?:[^/]+/)*Qwen3-30B-A3B-Instruct-2507$", 0.10, 0.30),
]

# Same fields the existing built-in entries match on (invocation model id, etc.).
_MATCH_PATH = ["model", "model_name", "model_id", "model_path", "endpoint_name"]


def _api():
    key = os.getenv("LANGSMITH_API_KEY") or os.getenv("LANGCHAIN_API_KEY")
    base = (os.getenv("LANGSMITH_ENDPOINT") or os.getenv("LANGCHAIN_ENDPOINT")
            or "https://api.smith.langchain.com").rstrip("/")
    if not key:
        raise SystemExit("LANGSMITH_API_KEY is required to register model prices.")
    return base, {"x-api-key": key, "Content-Type": "application/json"}


def _request(method: str, url: str, headers: dict, body: dict | None = None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=30) as r:
        raw = r.read().decode()
        return r.status, (json.loads(raw) if raw else None)


def register_model_prices(verbose: bool = True) -> dict:
    """Ensure the Nebius price-map entries exist; create any that are missing.

    Idempotent and safe to call on every startup: it GETs the current map and
    only POSTs entries whose name is absent. Returns a summary dict
    ``{"created": [...], "skipped": [...], "error": str | None}``; never raises.
    """
    summary: dict = {"created": [], "skipped": [], "error": None}

    def _say(msg: str) -> None:
        if verbose:
            print(msg)

    try:
        base, headers = _api()
        endpoint = f"{base}/api/v1/model-price-map"
        _, existing = _request("GET", f"{endpoint}?limit=200", headers)
        existing_names = {e.get("name") for e in (existing or [])}

        for name, pattern, in_per_m, out_per_m in _ENTRIES:
            if name in existing_names:
                summary["skipped"].append(name)
                _say(f"= skip (exists): {name}")
                continue
            payload = {
                "name": name,
                "match_path": _MATCH_PATH,
                "match_pattern": pattern,
                "prompt_cost": in_per_m * _PER_1M,
                "completion_cost": out_per_m * _PER_1M,
                "provider": None,  # match any provider (our runs report ls_provider=openai)
            }
            status, created = _request("POST", endpoint, headers, payload)
            summary["created"].append(name)
            cid = (created or {}).get("id", "?")
            _say(f"+ created: {name}  (HTTP {status}, id {cid})  "
                 f"${in_per_m}/M in · ${out_per_m}/M out")
    except Exception as exc:  # noqa: BLE001 — pricing setup must never break a caller
        summary["error"] = f"{type(exc).__name__}: {exc}"
        _say(f"! model-price registration failed: {summary['error']}")
    return summary


def main() -> int:
    summary = register_model_prices(verbose=True)
    if summary["error"]:
        return 1
    print("\nDone. New traces for these models will show USD cost in LangSmith.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
