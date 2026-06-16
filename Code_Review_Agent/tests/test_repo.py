"""Unit tests for utils.repo."""

import os
import subprocess
from collections import Counter

import pytest

from utils.repo import (
    _dominant_language,
    _parse_repo_url,
    clone_and_parse_repo,
)


# --- _parse_repo_url --------------------------------------------------------


def test_parse_tree_url_with_subpath():
    assert _parse_repo_url("https://github.com/o/r/tree/main/sub/dir") == (
        "https://github.com/o/r.git",
        "main",
        "sub/dir",
    )


def test_parse_blob_url():
    assert _parse_repo_url("https://github.com/o/r/blob/dev/a.py") == (
        "https://github.com/o/r.git",
        "dev",
        "a.py",
    )


def test_parse_tree_url_no_subpath():
    assert _parse_repo_url("https://github.com/o/r/tree/main") == (
        "https://github.com/o/r.git",
        "main",
        None,
    )


def test_parse_plain_url_adds_git():
    assert _parse_repo_url("https://github.com/o/r") == (
        "https://github.com/o/r.git",
        None,
        None,
    )


def test_parse_plain_url_keeps_git():
    assert _parse_repo_url("https://github.com/o/r.git") == (
        "https://github.com/o/r.git",
        None,
        None,
    )


def test_parse_trailing_slash():
    assert _parse_repo_url("https://github.com/o/r/") == (
        "https://github.com/o/r.git",
        None,
        None,
    )


# --- _dominant_language -----------------------------------------------------


def test_dominant_language_empty():
    assert _dominant_language(Counter()) == "Unknown"


def test_dominant_language_majority_wins():
    assert _dominant_language(Counter({".py": 3, ".js": 1})) == "Python"


def test_dominant_language_unknown_ext():
    assert _dominant_language(Counter({".xyz": 5})) == "Unknown"


# --- clone_and_parse_repo (mocked git clone) --------------------------------


def _fake_clone(files: dict):
    """Return a subprocess.run replacement that writes `files` into dest dir."""

    def _run(cmd, **_kwargs):
        dest = cmd[-1]  # last arg of the git clone command
        for rel, content in files.items():
            path = os.path.join(dest, rel)
            os.makedirs(os.path.dirname(path) or dest, exist_ok=True)
            mode = "wb" if isinstance(content, bytes) else "w"
            with open(path, mode) as fh:
                fh.write(content)
        return subprocess.CompletedProcess(cmd, 0, "", "")

    return _run


def test_parse_basic_filters_and_language(tmp_path, monkeypatch):
    files = {
        "app.py": "print('x')\n",
        "pkg/util.py": "y = 1\n",
        "README.md": "# docs",            # not a code ext -> skipped
        "node_modules/lib.js": "x",       # skip dir -> skipped
    }
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, lang = clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "dest"))

    assert "app.py" in src
    assert "pkg/util.py" in src
    assert "README.md" not in src
    assert "node_modules/lib.js" not in src
    assert lang == "Python"


def test_subpath_scoping(tmp_path, monkeypatch):
    files = {"appA/main.py": "a = 1", "appB/main.py": "b = 2"}
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, lang = clone_and_parse_repo(
        "https://github.com/o/r/tree/main/appB", str(tmp_path / "d")
    )

    # Only appB, with paths relative to the subfolder.
    assert list(src) == ["main.py"]
    assert src["main.py"] == "b = 2"
    assert lang == "Python"


def test_missing_subpath_raises(tmp_path, monkeypatch):
    monkeypatch.setattr(subprocess, "run", _fake_clone({"x.py": "1"}))
    with pytest.raises(RuntimeError, match="not found"):
        clone_and_parse_repo(
            "https://github.com/o/r/tree/main/missing", str(tmp_path / "d")
        )


def test_oversized_file_skipped(tmp_path, monkeypatch):
    files = {"big.py": "x" * 80_001, "small.py": "ok"}  # MAX_FILE_BYTES = 80_000
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, _ = clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))

    assert "small.py" in src
    assert "big.py" not in src


def test_total_byte_bound_strict(tmp_path, monkeypatch):
    import utils.repo as repo

    # Shrink caps so two 60-byte files (120) exceed the 100-byte total budget.
    monkeypatch.setattr(repo, "MAX_FILE_BYTES", 1000)
    monkeypatch.setattr(repo, "MAX_TOTAL_BYTES", 100)
    monkeypatch.setattr(repo, "MAX_TOTAL_TOKENS", 10**9)
    files = {"a.py": "x" * 60, "b.py": "y" * 60}
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, _ = clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))

    total = sum(len(c.encode("utf-8")) for c in src.values())
    assert total <= 100
    assert len(src) == 1  # only one fits within the byte budget


def test_total_token_bound_strict(tmp_path, monkeypatch):
    import utils.repo as repo

    monkeypatch.setattr(repo, "MAX_TOTAL_TOKENS", 20)  # ~80 chars total budget
    monkeypatch.setattr(repo, "MAX_TOTAL_BYTES", 10**9)
    files = {"a.py": "x" * 60, "b.py": "y" * 60}  # ~15 tokens each
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, _ = clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))

    total_tokens = sum(repo._estimate_tokens(c) for c in src.values())
    assert total_tokens <= 20
    assert len(src) == 1


def test_overflow_skips_but_keeps_scanning(tmp_path, monkeypatch):
    """A too-big file is skipped, but a smaller later file still gets included."""
    import utils.repo as repo

    monkeypatch.setattr(repo, "MAX_FILE_BYTES", 1000)
    monkeypatch.setattr(repo, "MAX_TOTAL_BYTES", 100)
    monkeypatch.setattr(repo, "MAX_TOTAL_TOKENS", 10**9)
    # Sorted order: big.py before small.py. big overflows; small still fits.
    files = {"big.py": "x" * 95, "small.py": "y" * 5, "z_big.py": "z" * 95}
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, _ = clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))

    assert "big.py" in src          # 95 bytes fits first
    assert "small.py" in src        # +5 = 100, still within budget
    assert "z_big.py" not in src    # would push to 195 — skipped
    assert sum(len(c.encode("utf-8")) for c in src.values()) <= 100


def test_binary_file_skipped(tmp_path, monkeypatch):
    files = {"good.py": "ok", "bad.py": b"\xff\xfe\x00bin"}
    monkeypatch.setattr(subprocess, "run", _fake_clone(files))

    src, _ = clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))

    assert "good.py" in src
    assert "bad.py" not in src


def test_git_not_installed_raises(tmp_path, monkeypatch):
    def boom(*_a, **_k):
        raise FileNotFoundError()

    monkeypatch.setattr(subprocess, "run", boom)
    with pytest.raises(RuntimeError, match="git"):
        clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))


def test_clone_failure_raises(tmp_path, monkeypatch):
    def boom(cmd, **_k):
        raise subprocess.CalledProcessError(128, cmd, output="", stderr="boom")

    monkeypatch.setattr(subprocess, "run", boom)
    with pytest.raises(RuntimeError, match="git clone failed"):
        clone_and_parse_repo("https://github.com/o/r", str(tmp_path / "d"))


def test_branch_flag_passed_for_tree_url(tmp_path, monkeypatch):
    captured = {}

    def _run(cmd, **_k):
        captured["cmd"] = cmd
        dest = cmd[-1]
        os.makedirs(os.path.join(dest, "sub"), exist_ok=True)
        with open(os.path.join(dest, "sub", "a.py"), "w") as fh:
            fh.write("a = 1")
        return subprocess.CompletedProcess(cmd, 0, "", "")

    monkeypatch.setattr(subprocess, "run", _run)
    clone_and_parse_repo("https://github.com/o/r/tree/dev/sub", str(tmp_path / "d"))

    assert "--branch" in captured["cmd"]
    assert "dev" in captured["cmd"]
