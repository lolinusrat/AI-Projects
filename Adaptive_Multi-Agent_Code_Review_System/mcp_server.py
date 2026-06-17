"""Git/Filesystem MCP server (stdio JSON-RPC) for the code review system.

Exposes three sandbox-scoped tools the graph nodes call on demand instead of
eagerly stuffing the whole repo into LLM context:

  * ``git_clone``      — shallow-clone a repo into the sandbox; returns the
                         discovered target-code manifest.
  * ``list_directory`` — list immediate entries under a sandbox-relative path.
  * ``read_file``      — return one file's contents (lazy load), size-capped.

ISOLATION CONTRACT
------------------
Every path argument resolves *inside* the sandbox root (passed as ``argv[1]``).
Absolute paths, ``..`` traversal, and symlinks that escape the root are rejected
by ``_safe_path``. The server only ever *reads* the cloned tree and *writes*
patches the host hands back — it never pushes, commits, or touches a remote.

Launched as a subprocess over stdio by ``utils.mcp_client.connect_mcp_server``:

    python mcp_server.py <workspace_path>

Run from the repo root so the ``utils`` package (reused config below) imports.

NB: this file is deliberately NOT named ``mcp.py`` / placed in an ``mcp/``
package — that would shadow the installed ``mcp`` SDK on ``sys.path``.
"""

from __future__ import annotations

import os
import subprocess
import sys
from pathlib import Path
from typing import List

from mcp.server.fastmcp import FastMCP

# Reuse the single source of truth for language detection and bounds so the
# server's notion of "a reviewable file" can never drift from the ingester.
from utils.repo import LANG_BY_EXT, MAX_FILE_BYTES, SKIP_DIRS

# Sandbox root: the isolated workspace dir. Resolved once, at startup, to a real
# absolute path so every later containment check compares against the same base.
_SANDBOX_ROOT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else Path.cwd().resolve()
_SANDBOX_ROOT.mkdir(parents=True, exist_ok=True)

mcp = FastMCP("code-review-workspace")


# ---------------------------------------------------------------------------
# Path containment — the core isolation guard
# ---------------------------------------------------------------------------


def _safe_path(rel_path: str) -> Path:
    """Resolve a sandbox-relative path and assert it stays inside the sandbox.

    Rejects absolute paths and any ``..`` / symlink trick that would resolve
    outside ``_SANDBOX_ROOT``. Raises ``ValueError`` (surfaced to the caller as
    an MCP tool error) on any escape attempt.
    """
    candidate = (_SANDBOX_ROOT / rel_path).resolve()
    # ``is_relative_to`` (3.9+) is the precise containment test post-resolution.
    if candidate != _SANDBOX_ROOT and not candidate.is_relative_to(_SANDBOX_ROOT):
        raise ValueError(f"Path '{rel_path}' escapes the sandbox.")
    return candidate


def _discover_manifest(root: Path) -> List[str]:
    """Walk `root` and return sandbox-relative paths of reviewable code files.

    Mirrors the ingester's filters (skip dirs, known code extensions) so the
    manifest matches what the eager path would have selected — minus the eager
    read. Deterministic ordering keeps checkpointed state stable across runs.
    """
    manifest: List[str] = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in SKIP_DIRS)
        for name in sorted(filenames):
            if os.path.splitext(name)[1].lower() in LANG_BY_EXT:
                abs_path = Path(dirpath) / name
                manifest.append(str(abs_path.relative_to(root)))
    return manifest


# ---------------------------------------------------------------------------
# Tools
# ---------------------------------------------------------------------------


@mcp.tool()
def git_clone(repo_url: str, branch: str | None = None) -> dict:
    """Shallow-clone `repo_url` into the sandbox and return its code manifest.

    Args:
        repo_url: Cloneable Git/HTTPS URL.
        branch:   Optional branch to check out (``--branch``).

    Returns a dict with ``workspace_path`` (sandbox root), ``file_count``, and
    ``file_manifest`` (sandbox-relative paths of reviewable code files). Raises
    on clone failure so the node can surface a clear error.
    """
    cmd = ["git", "clone", "--depth", "1"]
    if branch:
        cmd += ["--branch", branch]
    cmd += [repo_url, str(_SANDBOX_ROOT)]
    try:
        subprocess.run(cmd, check=True, capture_output=True, text=True)
    except FileNotFoundError as exc:  # git not on PATH
        raise ValueError("`git` is not installed or not on PATH.") from exc
    except subprocess.CalledProcessError as exc:
        raise ValueError(f"git clone failed: {exc.stderr.strip()}") from exc

    manifest = _discover_manifest(_SANDBOX_ROOT)
    return {
        "workspace_path": str(_SANDBOX_ROOT),
        "file_count": len(manifest),
        "file_manifest": manifest,
    }


@mcp.tool()
def list_directory(rel_path: str = ".") -> List[dict]:
    """List immediate entries under a sandbox-relative directory.

    Returns one ``{"name", "path", "type"}`` entry per child (``type`` is
    ``"dir"`` or ``"file"``), skipping the never-reviewed directories. Raises if
    `rel_path` escapes the sandbox or is not a directory.
    """
    target = _safe_path(rel_path)
    if not target.is_dir():
        raise ValueError(f"'{rel_path}' is not a directory.")
    entries: List[dict] = []
    for child in sorted(target.iterdir(), key=lambda p: p.name):
        if child.is_dir() and child.name in SKIP_DIRS:
            continue
        entries.append(
            {
                "name": child.name,
                "path": str(child.relative_to(_SANDBOX_ROOT)),
                "type": "dir" if child.is_dir() else "file",
            }
        )
    return entries


@mcp.tool()
def read_file(rel_path: str) -> str:
    """Return the UTF-8 contents of one sandbox-relative file (lazy load).

    Enforces the same per-file size cap as the eager ingester so a single huge
    file can't blow the context budget. Raises on escape, missing file, oversize,
    or binary/undecodable content.
    """
    target = _safe_path(rel_path)
    if not target.is_file():
        raise ValueError(f"'{rel_path}' is not a file.")
    if target.stat().st_size > MAX_FILE_BYTES:
        raise ValueError(f"'{rel_path}' exceeds the {MAX_FILE_BYTES}-byte cap.")
    try:
        return target.read_text(encoding="utf-8")
    except UnicodeDecodeError as exc:
        raise ValueError(f"'{rel_path}' is not UTF-8 text (binary?).") from exc


if __name__ == "__main__":
    # stdio transport: the client spawns us and speaks JSON-RPC over stdin/stdout.
    mcp.run(transport="stdio")
