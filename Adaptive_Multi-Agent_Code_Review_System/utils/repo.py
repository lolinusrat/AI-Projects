"""Clone a public Git repo and parse its source files for review.

`clone_and_parse_repo` shallow-clones the repo into a known directory (so the UI
can wipe it later), walks the tree, and returns:

  * `source_files`     — {relative_path: file_contents} for code files
  * `target_language`  — the dominant language, inferred from file extensions

Binary files, vendored/build directories, oversized files, and oversized totals
are skipped so the downstream LLM context stays bounded.
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
from collections import Counter
from typing import Dict, Optional, Tuple

# Extension -> human-readable language label.
LANG_BY_EXT: Dict[str, str] = {
    ".py": "Python",
    ".ts": "TypeScript",
    ".tsx": "TypeScript",
    ".js": "JavaScript",
    ".jsx": "JavaScript",
    ".java": "Java",
    ".go": "Go",
    ".rb": "Ruby",
    ".rs": "Rust",
    ".cpp": "C++",
    ".cc": "C++",
    ".c": "C",
    ".h": "C/C++ Header",
    ".hpp": "C++",
    ".cs": "C#",
    ".php": "PHP",
    ".kt": "Kotlin",
    ".swift": "Swift",
    ".scala": "Scala",
    ".m": "Objective-C",
    ".sh": "Shell",
}

# Directories never worth reviewing.
SKIP_DIRS = {
    ".git", "node_modules", "venv", ".venv", "env", "dist", "build",
    "__pycache__", ".next", ".nuxt", "target", ".idea", ".vscode",
    "vendor", "site-packages", ".mypy_cache", ".pytest_cache",
}

# Bounds to keep the review payload within model context + cost limits.
# These are enforced strictly: a file is included only if it fits within EVERY
# remaining budget; otherwise it is skipped (and smaller later files may still
# fit). The returned payload never exceeds any of these caps.
MAX_FILES = 80
MAX_FILE_BYTES = 80_000          # per-file size cap (on disk)
MAX_TOTAL_BYTES = 400_000        # cumulative UTF-8 bytes across included files
MAX_TOTAL_TOKENS = 120_000       # cumulative estimated tokens across included files

# Characters-per-token approximation. ~4 is the conventional English/code
# heuristic; rounding up keeps the estimate conservative (never under-counts).
_CHARS_PER_TOKEN = 4


def _estimate_tokens(text: str) -> int:
    """Conservative token estimate without a tokenizer dependency."""
    return (len(text) + _CHARS_PER_TOKEN - 1) // _CHARS_PER_TOKEN


def _parse_repo_url(url: str) -> Tuple[str, Optional[str], Optional[str]]:
    """Split a Git/GitHub URL into (clone_url, branch, subpath).

    Handles plain repo URLs *and* GitHub web URLs that point at a subfolder,
    e.g. `https://github.com/owner/repo/tree/main/some/subdir`, which `git
    clone` cannot use directly. For those, returns the cloneable root URL plus
    the branch and the subpath to scope parsing to.

    Note: branch is assumed to be a single path segment (e.g. `main`); branch
    names containing slashes can't be disambiguated from the subpath here.
    """
    url = url.strip().rstrip("/")

    # GitHub /tree/<branch>/<subpath> (also /blob/ if someone pastes a file URL).
    m = re.match(
        r"^(https?://github\.com/[^/]+/[^/]+)/(?:tree|blob)/([^/]+)(?:/(.*))?$",
        url,
    )
    if m:
        root, branch, subpath = m.group(1), m.group(2), m.group(3)
        return f"{root}.git", branch, (subpath or None)

    # Plain repo URL (with or without a trailing .git).
    return (url if url.endswith(".git") else f"{url}.git"), None, None


def clone_and_parse_repo(repo_url: str, dest_dir: str) -> Tuple[Dict[str, str], str]:
    """Shallow-clone `repo_url` into `dest_dir` and parse its code files.

    Accepts a repo root URL or a GitHub `/tree/<branch>/<subdir>` URL; in the
    latter case only that subdirectory is reviewed (useful for monorepos with
    multiple projects). Returns `(source_files, target_language)`. Raises
    `RuntimeError` if the clone fails or the subdirectory is missing.
    """
    clone_url, branch, subpath = _parse_repo_url(repo_url)

    # Always start from a clean directory.
    if os.path.isdir(dest_dir):
        shutil.rmtree(dest_dir, ignore_errors=True)
    os.makedirs(dest_dir, exist_ok=True)

    clone_cmd = ["git", "clone", "--depth", "1"]
    if branch:
        clone_cmd += ["--branch", branch]
    clone_cmd += [clone_url, dest_dir]

    try:
        subprocess.run(clone_cmd, check=True, capture_output=True, text=True)
    except FileNotFoundError as exc:  # git not installed
        raise RuntimeError("`git` is not installed or not on PATH.") from exc
    except subprocess.CalledProcessError as exc:
        raise RuntimeError(f"git clone failed: {exc.stderr.strip()}") from exc

    # Scope the walk to the requested subdirectory, if any.
    walk_root = os.path.join(dest_dir, subpath) if subpath else dest_dir
    if subpath and not os.path.isdir(walk_root):
        raise RuntimeError(
            f"Subdirectory '{subpath}' not found in the repository "
            f"(branch '{branch or 'default'}')."
        )

    source_files: Dict[str, str] = {}
    ext_counter: Counter[str] = Counter()
    total_bytes = 0
    total_tokens = 0

    # Deterministic order so the included subset is stable across runs.
    for root, dirs, files in os.walk(walk_root):
        # Prune skip dirs in-place so os.walk doesn't descend into them.
        dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        dirs.sort()

        for name in sorted(files):
            # Hard stop only on the file-count cap — byte/token overflow just
            # skips the current file so smaller later files can still fit.
            if len(source_files) >= MAX_FILES:
                return source_files, _dominant_language(ext_counter)

            ext = os.path.splitext(name)[1].lower()
            if ext not in LANG_BY_EXT:
                continue

            abs_path = os.path.join(root, name)
            try:
                if os.path.getsize(abs_path) > MAX_FILE_BYTES:
                    continue  # per-file size cap (cheap pre-read check)
                with open(abs_path, "r", encoding="utf-8") as fh:
                    content = fh.read()
            except (OSError, UnicodeDecodeError):
                continue  # missing / binary / unreadable

            # Account by what is actually sent to the model.
            content_bytes = len(content.encode("utf-8"))
            content_tokens = _estimate_tokens(content)

            # Strict: include only if it fits within EVERY remaining budget.
            if total_bytes + content_bytes > MAX_TOTAL_BYTES:
                continue
            if total_tokens + content_tokens > MAX_TOTAL_TOKENS:
                continue

            rel_path = os.path.relpath(abs_path, walk_root)
            source_files[rel_path] = content
            ext_counter[ext] += 1
            total_bytes += content_bytes
            total_tokens += content_tokens

    return source_files, _dominant_language(ext_counter)


def _dominant_language(ext_counter: "Counter[str]") -> str:
    if not ext_counter:
        return "Unknown"
    most_common_ext, _ = ext_counter.most_common(1)[0]
    return LANG_BY_EXT.get(most_common_ext, "Unknown")


def dominant_language_from_paths(paths: "list[str]") -> str:
    """Infer the dominant language from a flat list of file paths (no contents).

    Used by the MCP ingestion path, where triage has a `file_manifest` but has
    not (and need not) read every file. Shares `LANG_BY_EXT` with the eager
    parser so the inferred language can never drift between the two paths.
    """
    counter: Counter[str] = Counter()
    for path in paths:
        ext = os.path.splitext(path)[1].lower()
        if ext in LANG_BY_EXT:
            counter[ext] += 1
    return _dominant_language(counter)
