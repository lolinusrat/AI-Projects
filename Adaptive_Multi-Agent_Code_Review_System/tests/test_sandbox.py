"""Unit tests for the optional E2B sandbox wrapper (no real micro-VMs)."""

import sys
import types

import utils.sandbox as sb


def test_is_enabled_ignores_blank_and_placeholder(monkeypatch):
    monkeypatch.delenv("E2B_API_KEY", raising=False)
    assert sb.is_enabled() is False
    monkeypatch.setenv("E2B_API_KEY", "your-e2b-key-here")
    assert sb.is_enabled() is False
    monkeypatch.setenv("E2B_API_KEY", "e2b_realkey")
    assert sb.is_enabled() is True


def test_validate_files_noop_paths(monkeypatch):
    monkeypatch.setenv("E2B_API_KEY", "e2b_realkey")
    assert sb.validate_files({}, "Python") is None              # nothing to check
    assert sb.validate_files({"a.js": "x"}, "JavaScript") is None  # non-Python
    monkeypatch.setenv("E2B_API_KEY", "")
    assert sb.validate_files({"a.py": "x=1"}, "Python") is None    # disabled


class _FakeExec:
    def __init__(self, error):
        self.error = error


class _FakeSbx:
    def __init__(self):
        self.killed = False

    def run_code(self, code):
        # The wrapper ships `ast.parse(<source!r>)`; flag the broken source.
        return _FakeExec(error="SyntaxError" if "broken" in code else None)

    def kill(self):
        self.killed = True


class _FakeSandbox:
    last = None

    @classmethod
    def create(cls, **kw):
        cls.last = _FakeSbx()
        return cls.last


def test_validate_files_maps_results_and_kills_vm(monkeypatch):
    monkeypatch.setenv("E2B_API_KEY", "e2b_realkey")
    fake_mod = types.ModuleType("e2b_code_interpreter")
    fake_mod.Sandbox = _FakeSandbox
    monkeypatch.setitem(sys.modules, "e2b_code_interpreter", fake_mod)

    res = sb.validate_files({"good.py": "ok = 1", "bad.py": "def broken("}, "Python")
    assert res == {"good.py": True, "bad.py": False}
    assert _FakeSandbox.last.killed is True       # disposable VM torn down


def test_validate_files_infra_error_falls_back_to_none(monkeypatch):
    monkeypatch.setenv("E2B_API_KEY", "e2b_realkey")
    fake_mod = types.ModuleType("e2b_code_interpreter")

    class _Boom:
        @classmethod
        def create(cls, **kw):
            raise RuntimeError("transport down")

    fake_mod.Sandbox = _Boom
    monkeypatch.setitem(sys.modules, "e2b_code_interpreter", fake_mod)
    assert sb.validate_files({"a.py": "x = 1"}, "Python") is None
