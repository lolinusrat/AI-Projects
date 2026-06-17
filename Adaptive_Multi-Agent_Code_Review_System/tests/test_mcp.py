"""Tests for the MCP ingestion layer: server path-guard, sync client lifecycle,
the graph's lazy loader, and the triage MCP-path invariants.

These exercise the *real* stdio MCP server over a local ``file://`` git clone
(no network, no LLM calls). `git` is required; tests skip if it's absent.
"""

import os
import subprocess
import sys
import tempfile
import types
from pathlib import Path

import pytest

# mcp_server resolves its sandbox root from sys.argv[1] at import time (and
# mkdir's it). Point that at a throwaway dir BEFORE importing, so importing under
# pytest doesn't create a junk dir named after a pytest arg.
sys.argv = ["mcp_server.py", os.path.join(tempfile.mkdtemp(prefix="mcp_import_"), "sbx")]

import graph as graph_module  # noqa: E402
import mcp_server  # noqa: E402
import utils.mcp_client as mcp_client_mod  # noqa: E402
from graph import build_run_config, triage_node  # noqa: E402
from utils.mcp_client import connect_mcp_server  # noqa: E402
from utils.repo import MAX_FILE_BYTES, dominant_language_from_paths  # noqa: E402

pytestmark = pytest.mark.skipif(
    __import__("shutil").which("git") is None, reason="git binary not available"
)

_GIT_ENV = {
    **os.environ,
    "GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@t",
    "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@t",
}


def _make_repo(files: dict[str, str]) -> str:
    """Create a throwaway git repo with `files` and return a file:// clone URL."""
    src = tempfile.mkdtemp(prefix="mcp_src_")
    for rel, content in files.items():
        path = os.path.join(src, rel)
        os.makedirs(os.path.dirname(path) or src, exist_ok=True)
        with open(path, "w", encoding="utf-8") as fh:
            fh.write(content)
    for cmd in (["git", "init", "-q"], ["git", "add", "-A"], ["git", "commit", "-qm", "i"]):
        subprocess.run(cmd, cwd=src, check=True, env=_GIT_ENV, capture_output=True)
    return f"file://{src}"


@pytest.fixture
def sandbox(tmp_path):
    """An empty sandbox path (git clone creates the dir itself)."""
    return str(tmp_path / "sbx")


# --- mcp_server._safe_path (security-critical containment) ------------------


@pytest.mark.parametrize("rel", ["a.py", "pkg/util.py", "deep/a/b/c.py"])
def test_safe_path_allows_inside(monkeypatch, tmp_path, rel):
    monkeypatch.setattr(mcp_server, "_SANDBOX_ROOT", tmp_path.resolve())
    resolved = mcp_server._safe_path(rel)
    assert resolved.is_relative_to(tmp_path.resolve())


@pytest.mark.parametrize("rel", ["../escape", "../../etc/passwd", "/etc/passwd", "a/../../b"])
def test_safe_path_blocks_escape(monkeypatch, tmp_path, rel):
    monkeypatch.setattr(mcp_server, "_SANDBOX_ROOT", tmp_path.resolve())
    with pytest.raises(ValueError):
        mcp_server._safe_path(rel)


def test_safe_path_root_itself_allowed(monkeypatch, tmp_path):
    monkeypatch.setattr(mcp_server, "_SANDBOX_ROOT", tmp_path.resolve())
    assert mcp_server._safe_path(".") == tmp_path.resolve()


# --- end-to-end client <-> server over a real clone -------------------------


def test_clone_returns_manifest_and_reads(sandbox):
    url = _make_repo({"app.py": "print('a')\n", "pkg/util.py": "X = 1\n", "README.md": "ignore"})
    with connect_mcp_server(sandbox) as mcp:
        info = mcp.clone(url)
        assert info["file_count"] == 2  # README.md is not a code file
        assert sorted(info["file_manifest"]) == ["app.py", "pkg/util.py"]
        assert mcp.read("app.py") == "print('a')\n"
        names = {e["name"] for e in mcp.list_dir(".")}
        assert {"app.py", "pkg"} <= names


def test_git_clone_scopes_github_tree_subfolder(monkeypatch, tmp_path):
    """A GitHub /tree/<branch>/<subdir> web URL is parsed + scoped to the
    subfolder; manifest paths stay sandbox-relative (regression: such URLs used
    to be passed verbatim to `git clone`, which fails)."""
    root = (tmp_path / "sbx").resolve()
    root.mkdir(parents=True)
    monkeypatch.setattr(mcp_server, "_SANDBOX_ROOT", root)
    # Simulate the post-clone tree: a reviewed subfolder + a file outside it.
    (root / "outside.py").write_text("x = 1\n")
    sub = root / "test_code_review" / "app"
    sub.mkdir(parents=True)
    (sub / "Main.java").write_text("class Main {}\n")
    (sub / "Util.java").write_text("class Util {}\n")
    # Fake the actual clone (the tree is already on disk).
    monkeypatch.setattr(
        mcp_server.subprocess, "run",
        lambda *a, **k: types.SimpleNamespace(returncode=0, stdout="", stderr=""),
    )

    info = mcp_server.git_clone("https://github.com/o/r/tree/main/test_code_review/app")
    assert info["file_count"] == 2
    assert sorted(info["file_manifest"]) == [
        "test_code_review/app/Main.java",
        "test_code_review/app/Util.java",
    ]
    assert "outside.py" not in info["file_manifest"]  # scoped to the subfolder


def test_git_clone_missing_subfolder_raises(monkeypatch, tmp_path):
    root = (tmp_path / "sbx").resolve()
    root.mkdir(parents=True)
    monkeypatch.setattr(mcp_server, "_SANDBOX_ROOT", root)
    monkeypatch.setattr(
        mcp_server.subprocess, "run",
        lambda *a, **k: types.SimpleNamespace(returncode=0, stdout="", stderr=""),
    )
    with pytest.raises(ValueError, match="not found"):
        mcp_server.git_clone("https://github.com/o/r/tree/main/does/not/exist")


def test_read_escape_raises(sandbox):
    url = _make_repo({"app.py": "x=1\n"})
    with connect_mcp_server(sandbox) as mcp:
        mcp.clone(url)
        with pytest.raises(Exception):
            mcp.read("../../../etc/passwd")


def test_read_oversized_file_raises(sandbox):
    url = _make_repo({"big.py": "a" * (MAX_FILE_BYTES + 1)})
    with connect_mcp_server(sandbox) as mcp:
        mcp.clone(url)
        with pytest.raises(Exception, match="cap"):
            mcp.read("big.py")


def test_read_binary_file_raises(sandbox):
    """A non-UTF-8 file is rejected rather than returning mojibake."""
    src = tempfile.mkdtemp(prefix="mcp_bin_")
    (Path(src) / "blob.py").write_bytes(b"\x89PNG\r\n\x1a\n\xff\xfe\x00bad")
    for cmd in (["git", "init", "-q"], ["git", "add", "-A"], ["git", "commit", "-qm", "i"]):
        subprocess.run(cmd, cwd=src, check=True, env=_GIT_ENV, capture_output=True)
    with connect_mcp_server(sandbox) as mcp:
        mcp.clone(f"file://{src}")
        with pytest.raises(Exception):
            mcp.read("blob.py")


def test_list_directory_escape_and_non_dir(sandbox):
    url = _make_repo({"app.py": "x = 1\n"})
    with connect_mcp_server(sandbox) as mcp:
        mcp.clone(url)
        with pytest.raises(Exception):
            mcp.list_dir("../..")          # escape
        with pytest.raises(Exception):
            mcp.list_dir("app.py")         # not a directory


def test_startup_failure_raises(monkeypatch, sandbox):
    """A server that can't launch surfaces as a clean RuntimeError, not a hang."""
    monkeypatch.setattr(mcp_client_mod, "_SERVER_SCRIPT", Path("/nonexistent/nope.py"))
    with pytest.raises(RuntimeError):
        with connect_mcp_server(sandbox):
            pass


def test_triage_empty_repo_routes_light(sandbox):
    """A repo with no reviewable code files yields an empty manifest + light route."""
    url = _make_repo({"README.md": "# docs only\n", "data.json": "{}\n"})
    out = triage_node({"repo_url": url, "workspace_path": sandbox})
    assert out["file_manifest"] == []
    assert out["route"] == "light"
    assert "source_files" not in out


def test_session_reusable_then_torn_down(sandbox):
    """Multiple calls share one session; the block exits without error."""
    url = _make_repo({"a.py": "1\n", "b.py": "2\n"})
    with connect_mcp_server(sandbox) as mcp:
        mcp.clone(url)
        assert mcp.read("a.py") == "1\n"
        assert mcp.read("b.py") == "2\n"
    # A second, independent session against the same sandbox still works.
    with connect_mcp_server(sandbox) as mcp:
        assert mcp.read("a.py") == "1\n"


# --- graph._load_review_files (the chokepoint) ------------------------------


def test_loader_bridge_mode():
    state = {"source_files": {"a.py": "A", "b.py": "B"}}
    assert graph_module._load_review_files(state) == {"a.py": "A", "b.py": "B"}
    assert graph_module._load_review_files(state, paths=["b.py"]) == {"b.py": "B"}


def test_loader_lazy_modes(sandbox):
    url = _make_repo({"a.py": "AA\n", "b.py": "BB\n"})
    with connect_mcp_server(sandbox) as mcp:
        manifest = mcp.clone(url)["file_manifest"]
    # Simulate the checkpointed state: handles only, no source_files.
    state = {"file_manifest": manifest, "workspace_path": sandbox}
    assert graph_module._load_review_files(state) == {"a.py": "AA\n", "b.py": "BB\n"}
    assert graph_module._load_review_files(state, paths=["a.py"]) == {"a.py": "AA\n"}
    # Missing paths are skipped, not fatal.
    assert graph_module._load_review_files(state, paths=["nope.py"]) == {}


def test_loader_empty_when_no_handles():
    assert graph_module._load_review_files({}) == {}


# --- triage_node MCP path invariants ----------------------------------------


def test_triage_mcp_path_keeps_corpus_out_of_state(sandbox):
    url = _make_repo({"svc.py": "import sqlite3\nq='SELECT * FROM t WHERE id='+x\n"})
    out = triage_node({"repo_url": url, "workspace_path": sandbox})
    # The invariant: MCP path must NOT persist source_files into state.
    assert "source_files" not in out
    assert out["file_manifest"] == ["svc.py"]
    assert out["route"] == "heavy"            # risk keyword present
    assert out["target_language"] == "Python"
    assert out["complexity_profile"]["risk_hits"] >= 1


def test_triage_legacy_path_persists_source_files():
    out = triage_node({"source_files": {"a.py": "x=1\n"}, "target_language": "Python"})
    assert out["source_files"] == {"a.py": "x=1\n"}
    assert out["file_manifest"] == ["a.py"]


# --- small helpers ----------------------------------------------------------


def test_dominant_language_from_paths():
    assert dominant_language_from_paths(["a.py", "b.py", "c.ts"]) == "Python"
    assert dominant_language_from_paths(["x.ts", "y.tsx", "z.py"]) == "TypeScript"
    assert dominant_language_from_paths(["README.md", "data.json"]) == "Unknown"
    assert dominant_language_from_paths([]) == "Unknown"


def test_build_run_config_without_source_files_is_pending():
    cfg = build_run_config("t1", "https://github.com/o/r")
    assert cfg["configurable"]["thread_id"] == "t1"
    assert cfg["run_name"] == "code-review[pending]"
    assert "triage_score" not in cfg["metadata"]
    assert "pending" in cfg["tags"]


def test_build_run_config_with_source_files_computes_score():
    cfg = build_run_config("t2", "https://github.com/o/r", {"a.py": "eval(x)\n"}, "Python")
    assert cfg["metadata"]["execution_path"] == "heavy"
    assert isinstance(cfg["metadata"]["triage_score"], float)
