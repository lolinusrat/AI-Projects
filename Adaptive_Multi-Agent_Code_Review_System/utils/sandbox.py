"""Optional E2B isolated sandbox for the self-correction loop's patch validation.

Running untrusted, model-generated patches — even a syntax / AST check — on the
local host is a security risk. When E2B is configured (``E2B_API_KEY``), the
`test_runner_node` validates patched files inside a disposable micro-VM that boots
in well under a second and is destroyed the moment the check completes, so the
untrusted code never executes on bare metal.

Opt-in and graceful, like the other optional layers: `validate_files()` returns
``None`` to signal the caller to fall back to the in-process syntax check —
whenever E2B is disabled, the SDK is missing, the language isn't supported, or any
sandbox/transport error occurs. Validation must never break a review.
"""

from __future__ import annotations

import os
from typing import Dict, Optional

from utils.tracing import trace_tool

# Max wall-clock a validation sandbox may live before auto-killing itself.
_TIMEOUT = int(os.getenv("E2B_SANDBOX_TIMEOUT", "60"))
_PLACEHOLDER = "your-e2b-key-here"


def is_enabled() -> bool:
    """True when a real E2B key is configured (ignores the .env placeholder)."""
    return os.getenv("E2B_API_KEY", "").strip() not in ("", _PLACEHOLDER)


def validate_files(files: Dict[str, str], language: str) -> Optional[Dict[str, bool]]:
    """Syntax-validate each file inside a disposable E2B micro-VM.

    Returns ``{path: ok}`` on success, or ``None`` to tell the caller to fall back
    to the local check (E2B disabled, SDK missing, non-Python language, or any
    sandbox error). One sandbox is spun up per call and torn down on exit.
    """
    # Precise validation here mirrors the local checker: Python only (py_compile);
    # other languages fall back to the caller's balanced-delimiter heuristic.
    if not files or not is_enabled() or "python" not in (language or "").lower():
        return None

    try:
        from e2b_code_interpreter import Sandbox
    except Exception:  # noqa: BLE001 — SDK not installed -> local fallback
        return None

    # Trace the off-host validation as a tool span (paths + language only — never
    # the file bodies) so the E2B step shows in LangSmith with its latency/result.
    sbx = None
    with trace_tool("e2b.validate_files", {"files": sorted(files), "language": language}) as set_output:
        try:
            sbx = Sandbox.create(timeout=_TIMEOUT, api_key=os.getenv("E2B_API_KEY"))
            results: Dict[str, bool] = {}
            for path, code in files.items():
                # Parse the source INSIDE the VM: ast.parse raises SyntaxError on bad
                # code, which surfaces as Execution.error. `code!r` ships it as a safe
                # string literal — the patch is never executed, only parsed off-host.
                execution = sbx.run_code(f"import ast\nast.parse({code!r})")
                results[path] = execution.error is None
            set_output(results)
            return results
        except Exception as exc:  # noqa: BLE001 — infra/transport error -> local fallback
            print(f"[sandbox] E2B unavailable, falling back to local checks: {exc}")
            return None
        finally:
            if sbx is not None:
                try:
                    sbx.kill()  # disposable: destroy the micro-VM immediately
                except Exception:  # noqa: BLE001
                    pass
