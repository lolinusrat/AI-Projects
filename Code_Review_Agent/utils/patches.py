"""Build applyable artifacts from the self-correction loop's patched files."""

from __future__ import annotations

import difflib
from typing import Dict


def build_patch_diff(originals: Dict[str, str], patched: Dict[str, str]) -> str:
    """Return a unified (git-style) diff of original -> patched contents.

    Only files whose content actually changed are included. The result can be
    saved as a `.diff` and applied with `git apply`.
    """
    chunks = []
    for path, new_code in patched.items():
        old_code = originals.get(path, "")
        if old_code == new_code:
            continue
        diff = difflib.unified_diff(
            old_code.splitlines(keepends=True),
            new_code.splitlines(keepends=True),
            fromfile=f"a/{path}",
            tofile=f"b/{path}",
        )
        chunk = "".join(diff)
        if chunk:
            # Ensure each file's hunk ends with a newline before concatenating.
            chunks.append(chunk if chunk.endswith("\n") else chunk + "\n")
    return "".join(chunks)
