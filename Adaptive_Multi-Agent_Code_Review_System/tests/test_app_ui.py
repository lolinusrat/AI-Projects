"""Streamlit UI-flow tests via AppTest.

Exercises app.py end to end — initial render, the run→draft→curate→approve path,
and the empty-repo error branch — with the LangGraph singleton's invoke/get_state/
update_state patched so no LLM calls or clones happen. Analytics and file writes
are redirected into a tmp dir.
"""

import os
import sqlite3
import time
from pathlib import Path

import pytest

import graph as graph_module
from schema.state import new_finding

APP_PATH = str(Path(__file__).resolve().parents[1] / "app.py")

pytest.importorskip("streamlit.testing.v1")
from streamlit.testing.v1 import AppTest  # noqa: E402


class _Snap:
    """Stand-in for graph.get_state(...) — a values dict + a `next` tuple."""

    def __init__(self, values, nxt=("finalize_node",)):
        self.values = values
        self.next = nxt


def _draft_values(manifest=("svc.py",)):
    """The checkpointed state as it looks at the HITL interrupt (draft ready)."""
    finding = new_finding(
        id="f_demo01", severity="🔴 Critical", title="SQL Injection",
        file_path="svc.py:2", description="String-built query.",
        remediation="Use parameterized queries.",
    )
    return {
        "final_report": "## Summary\nDraft report.\n\n## 🔴 Critical\n### SQL Injection",
        "complexity_profile": {"total_loc": 5, "risk_hits": 1, "api_imports": 0,
                               "score": 13, "triggers": ["risk_keywords=1"],
                               "matched_risk_keywords": ["sql"]},
        "route": "heavy",
        "structured_findings": [finding],
        "target_language": "Python",
        "file_manifest": list(manifest),
    }


@pytest.fixture
def patched_app(monkeypatch, tmp_path):
    """Patch the graph singleton + redirect writes/analytics into tmp_path."""
    # Redirect report/patch artifact writes and the clone root into tmp.
    monkeypatch.chdir(tmp_path)
    # Empty analytics DB by default (overridden per-test) so the dashboard renders
    # its empty state rather than reading the repo's real history.
    monkeypatch.setenv("ANALYTICS_DB_URL", f"sqlite:///{tmp_path / 'analytics.db'}")

    # Default fakes — overridden inside individual tests as needed.
    monkeypatch.setattr(graph_module.graph, "invoke", lambda *a, **k: {}, raising=False)
    monkeypatch.setattr(graph_module.graph, "update_state", lambda *a, **k: None, raising=False)
    monkeypatch.setattr(
        graph_module.graph, "get_state",
        lambda *a, **k: _Snap(_draft_values()), raising=False,
    )
    return monkeypatch


# --- initial render ---------------------------------------------------------


def test_initial_render(patched_app):
    at = AppTest.from_file(APP_PATH).run()
    assert not at.exception
    assert any("Adaptive Multi-Agent Code Review System" in t.value for t in at.title)
    # Analytics dashboard expander is present even with no history.
    assert any("Cross-Run Analytics" in e.label for e in at.expander)


def test_analytics_dashboard_reads_history(patched_app, tmp_path):
    db = tmp_path / "analytics.db"
    con = sqlite3.connect(db)
    con.execute(
        "CREATE TABLE review_history (id INTEGER PRIMARY KEY AUTOINCREMENT, "
        "repo_url TEXT, target_language TEXT, route TEXT, created_at TEXT, "
        "critical_count INTEGER, warning_count INTEGER)"
    )
    con.execute(
        "INSERT INTO review_history (repo_url, target_language, route, created_at, "
        "critical_count, warning_count) VALUES "
        "('r1','Python','heavy','2026-06-15T09:00:00+00:00',3,5)"
    )
    con.commit()
    con.close()

    at = AppTest.from_file(APP_PATH).run()
    assert not at.exception
    # Metric tiles render from the seeded ledger.
    labels = {m.label for m in at.metric}
    assert {"Total runs", "Critical findings", "Warnings", "Repos reviewed"} <= labels
    total = next(m for m in at.metric if m.label == "Total runs")
    assert total.value == "1"


# --- run -> draft -> curate -> approve --------------------------------------


def test_run_shows_draft_and_curation(patched_app):
    at = AppTest.from_file(APP_PATH).run()
    at.text_input[0].set_value("https://github.com/o/r").run()
    # Click the "Run Multi-Agent Analysis" button.
    next(b for b in at.button if "Run" in b.label).click().run()

    assert not at.exception
    assert at.session_state.phase == "awaiting_approval"
    # Draft report + curation panel rendered.
    assert any("Draft Report" in m.value for m in at.markdown)
    assert any("Curate Findings" in s.value for s in at.subheader)
    # The single finding produced a Keep checkbox.
    assert len(at.checkbox) == 1
    assert at.checkbox[0].value is True


def test_approve_finalizes(patched_app, monkeypatch):
    monkeypatch.setattr(
        graph_module.graph, "invoke",
        lambda arg, *a, **k: {"final_report": "FINAL", "files_to_correct": {}}
        if arg is None else {},
        raising=False,
    )
    at = AppTest.from_file(APP_PATH).run()
    at.text_input[0].set_value("https://github.com/o/r").run()
    next(b for b in at.button if "Run" in b.label).click().run()
    # Approve from the curation panel.
    next(b for b in at.button if "Finalize" in b.label).click().run()

    assert not at.exception
    assert at.session_state.phase == "done"
    assert any("approved and saved" in s.value for s in at.success)


def test_curation_capture_propagates_notes_and_rejects(patched_app, monkeypatch):
    """Typing a note on a KEPT finding and deselecting+noting another must reach
    update_state intact (guards the setdefault/key-only widget capture)."""
    findings = [
        new_finding(id="k1", severity="🔴 Critical", title="Keep", file_path="a:1",
                    description="d", remediation="r"),
        new_finding(id="r2", severity="🟡 Warning", title="Reject", file_path="b:2",
                    description="d", remediation="r"),
    ]
    vals = _draft_values()
    vals["structured_findings"] = findings
    monkeypatch.setattr(graph_module.graph, "get_state",
                        lambda *a, **k: _Snap(vals), raising=False)
    captured = {}
    monkeypatch.setattr(graph_module.graph, "update_state",
                        lambda config, patch: captured.update(patch), raising=False)

    at = AppTest.from_file(APP_PATH).run()
    at.text_input[0].set_value("https://github.com/o/r").run()
    next(b for b in at.button if "Run" in b.label).click().run()

    # Note on the kept finding; deselect + note the second.
    at.text_area[0].set_value("keep this — confirmed").run()
    at.checkbox[1].uncheck().run()
    at.text_area[1].set_value("false positive").run()
    next(b for b in at.button if "Finalize" in b.label).click().run()

    by_id = {f["id"]: f for f in captured["structured_findings"]}
    assert by_id["k1"]["approved"] is True
    assert by_id["k1"]["approver_note"] == "keep this — confirmed"
    assert by_id["r2"]["approved"] is False
    assert by_id["r2"]["approver_note"] == "false positive"


# --- error branch -----------------------------------------------------------


def test_empty_repo_shows_error(patched_app, monkeypatch):
    # get_state returns an empty manifest -> "no reviewable files" branch.
    monkeypatch.setattr(
        graph_module.graph, "get_state",
        lambda *a, **k: _Snap(_draft_values(manifest=())), raising=False,
    )
    at = AppTest.from_file(APP_PATH).run()
    at.text_input[0].set_value("https://github.com/o/r").run()
    next(b for b in at.button if "Run" in b.label).click().run()

    assert not at.exception
    assert any("No reviewable source files" in e.value for e in at.error)
    assert at.session_state.phase == "idle"


# --- sandbox housekeeping ---------------------------------------------------


def test_startup_prunes_stale_sandboxes(patched_app, monkeypatch, tmp_path):
    # Anything older than the (here 1h) threshold is removed on startup; recent
    # sandboxes survive. patched_app has chdir'd into tmp_path, so .tmp_repos is here.
    monkeypatch.setenv("SANDBOX_MAX_AGE_HOURS", "1")
    root = tmp_path / ".tmp_repos"
    stale = root / "review-stale000000"
    recent = root / "review-recent00000"
    stale.mkdir(parents=True)
    recent.mkdir(parents=True)
    old = time.time() - 2 * 3600
    os.utime(stale, (old, old))

    at = AppTest.from_file(APP_PATH).run()

    assert not at.exception
    assert not stale.exists()      # pruned
    assert recent.exists()         # kept
