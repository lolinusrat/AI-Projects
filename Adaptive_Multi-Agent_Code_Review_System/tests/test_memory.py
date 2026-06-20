"""Unit tests for the Mem0 agentic-memory wrapper (no network — fake clients)."""

import utils.memory as mem


def _rej(title, file="a.py", note=""):
    return {"title": title, "file_path": file, "description": "d", "approver_note": note}


class _FakeClient:
    def __init__(self, items=None):
        self._items = items or []
        self.added = []

    def add(self, messages, user_id=None, metadata=None, infer=None):
        self.added.append((messages, user_id, metadata, infer))

    def get_all(self, user_id=None, version=None, filters=None):
        return {"results": self._items}


def _item(title, file="a.py"):
    return {"metadata": {"kind": "rejection", "title": mem._normalize_title(title),
                         "title_display": title, "file_path": file}}


def test_recall_surfaces_only_at_or_above_threshold(monkeypatch):
    items = [_item("Unused import warning") for _ in range(3)] + [_item("Line too long")]
    monkeypatch.setattr(mem, "_get_client", lambda: _FakeClient(items))
    monkeypatch.setattr(mem, "AUTO_REJECT_THRESHOLD", 3)
    prefs = mem.recall_auto_reject_preferences("repo")
    assert len(prefs) == 1                       # only the 3x one qualifies
    assert "Unused import warning" in prefs[0]
    assert "3×" in prefs[0]


def test_recall_below_threshold_returns_empty(monkeypatch):
    monkeypatch.setattr(mem, "_get_client", lambda: _FakeClient([_item("x"), _item("x")]))
    monkeypatch.setattr(mem, "AUTO_REJECT_THRESHOLD", 3)
    assert mem.recall_auto_reject_preferences("repo") == []


def test_recall_disabled_and_no_repo_are_noops(monkeypatch):
    monkeypatch.setattr(mem, "_get_client", lambda: None)
    assert mem.recall_auto_reject_preferences("repo") == []
    assert mem.recall_auto_reject_preferences(None) == []


def test_record_stores_each_rejection_with_normalized_title(monkeypatch):
    client = _FakeClient()
    monkeypatch.setattr(mem, "_get_client", lambda: client)
    mem.record_rejections("repo", [_rej("Unused Import"), _rej("Line Too Long")])
    assert len(client.added) == 2
    assert client.added[0][2]["title"] == "unused import"   # normalized for counting
    assert client.added[0][3] is False                      # infer=False (raw event log)


def test_record_disabled_or_empty_is_noop(monkeypatch):
    monkeypatch.setattr(mem, "_get_client", lambda: None)
    mem.record_rejections("repo", [_rej("A")])              # disabled -> no error
    client = _FakeClient()
    monkeypatch.setattr(mem, "_get_client", lambda: client)
    mem.record_rejections("repo", [])                       # nothing to store
    mem.record_rejections(None, [_rej("A")])                # no repo
    assert client.added == []


def test_get_memories_returns_scoped_normalized_items(monkeypatch):
    captured = {}

    class C:
        def get_all(self, user_id=None, **kw):
            captured["uid"] = user_id
            return {"results": [{"id": "m1", "memory": "x"}]}

    monkeypatch.setattr(mem, "_get_client", lambda: C())
    items = mem.get_memories("https://github.com/o/r")
    assert items == [{"id": "m1", "memory": "x"}]
    assert captured["uid"] == mem._user_id("https://github.com/o/r")  # per-repo scope


def test_get_memories_disabled_or_no_repo_is_empty(monkeypatch):
    monkeypatch.setattr(mem, "_get_client", lambda: None)
    assert mem.get_memories("repo") == []
    assert mem.get_memories(None) == []


def test_get_memories_swallows_errors(monkeypatch):
    class C:
        def get_all(self, **kw):
            raise RuntimeError("db down")

    monkeypatch.setattr(mem, "_get_client", lambda: C())
    assert mem.get_memories("repo") == []   # never propagates to the UI


def test_delete_memory_success_and_positional_fallback(monkeypatch):
    class C:
        def __init__(self):
            self.deleted = []

        def delete(self, mid):                # rejects memory_id= kwarg -> TypeError
            self.deleted.append(mid)

    c = C()
    monkeypatch.setattr(mem, "_get_client", lambda: c)
    assert mem.delete_memory("m1") is True
    assert c.deleted == ["m1"]


def test_delete_memory_disabled_or_failure_returns_false(monkeypatch):
    monkeypatch.setattr(mem, "_get_client", lambda: None)
    assert mem.delete_memory("m1") is False
    assert mem.delete_memory(None) is False

    class Boom:
        def delete(self, **kw):
            raise RuntimeError("nope")

    monkeypatch.setattr(mem, "_get_client", lambda: Boom())
    assert mem.delete_memory("m1") is False


def test_get_all_falls_back_to_v2_filters():
    class C:
        def __init__(self):
            self.calls = []

        def get_all(self, **kw):
            if "user_id" in kw:
                raise ValueError("user_id not supported in get_all()")
            self.calls.append(kw)
            return {"results": []}

    c = C()
    mem._get_all(c, "uid")
    assert c.calls[0]["filters"] == {"user_id": "uid"}
    assert c.calls[0]["version"] == "v2"
