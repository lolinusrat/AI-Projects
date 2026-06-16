"""Unit tests for utils.patches.build_patch_diff."""

from utils.patches import build_patch_diff


def test_diff_for_changed_file():
    originals = {"a.py": "x = 1\n"}
    patched = {"a.py": "x = 2\n"}
    diff = build_patch_diff(originals, patched)
    assert "a/a.py" in diff and "b/a.py" in diff
    assert "-x = 1" in diff
    assert "+x = 2" in diff


def test_unchanged_file_excluded():
    files = {"a.py": "x = 1\n"}
    assert build_patch_diff(files, dict(files)) == ""


def test_empty_when_no_patches():
    assert build_patch_diff({"a.py": "x = 1\n"}, {}) == ""


def test_multiple_files_concatenated():
    originals = {"a.py": "a = 1\n", "b.py": "b = 1\n"}
    patched = {"a.py": "a = 2\n", "b.py": "b = 2\n"}
    diff = build_patch_diff(originals, patched)
    assert "a/a.py" in diff and "a/b.py" in diff
    # each file hunk ends cleanly with a newline
    assert diff.endswith("\n")


def test_new_path_treated_as_addition():
    # A patched path missing from originals diffs against empty content.
    diff = build_patch_diff({}, {"new.py": "print('hi')\n"})
    assert "b/new.py" in diff
    assert "+print('hi')" in diff
