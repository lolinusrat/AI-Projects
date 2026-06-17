"""Tests for utils.analytics — the read-back side of the review_history ledger."""

import sqlite3

import pytest

from utils.analytics import (
    findings_over_time,
    load_review_history,
    runs_by_language,
    runs_by_route,
    summary_metrics,
)

_ROWS = [
    # (repo_url, target_language, route, created_at, critical, warning)
    ("https://github.com/o/r1", "Python", "heavy", "2026-06-15T09:00:00+00:00", 3, 5),
    ("https://github.com/o/r1", "Python", "heavy", "2026-06-16T09:00:00+00:00", 1, 2),
    ("https://github.com/o/r2", "Java", "light", "2026-06-17T09:00:00+00:00", 0, 1),
]


@pytest.fixture
def seeded_db(tmp_path):
    """Create a review_history table with `_ROWS` and return its sqlite URL."""
    db_path = tmp_path / "hist.db"
    con = sqlite3.connect(db_path)
    con.execute(
        "CREATE TABLE review_history ("
        "id INTEGER PRIMARY KEY AUTOINCREMENT, repo_url TEXT, target_language TEXT, "
        "route TEXT, created_at TEXT, critical_count INTEGER, warning_count INTEGER)"
    )
    con.executemany(
        "INSERT INTO review_history "
        "(repo_url, target_language, route, created_at, critical_count, warning_count) "
        "VALUES (?, ?, ?, ?, ?, ?)",
        _ROWS,
    )
    con.commit()
    con.close()
    return f"sqlite:///{db_path}"


def test_load_returns_typed_rows(seeded_db):
    df = load_review_history(seeded_db)
    assert len(df) == 3
    assert str(df["critical_count"].dtype).startswith("int")
    assert str(df["created_at"].dtype).startswith("datetime64")


def test_summary_metrics(seeded_db):
    m = summary_metrics(load_review_history(seeded_db))
    assert m == {
        "total_runs": 3,
        "total_critical": 4,
        "total_warning": 8,
        "repos_reviewed": 2,
    }


def test_runs_by_language(seeded_db):
    by_lang = runs_by_language(load_review_history(seeded_db))
    assert by_lang.loc["Python", "Runs"] == 2
    assert by_lang.loc["Java", "Runs"] == 1


def test_runs_by_route(seeded_db):
    by_route = runs_by_route(load_review_history(seeded_db))
    assert by_route.loc["heavy", "Runs"] == 2
    assert by_route.loc["light", "Runs"] == 1


def test_findings_over_time_sorted_and_renamed(seeded_db):
    over = findings_over_time(load_review_history(seeded_db))
    assert list(over.columns) == ["Critical", "Warning"]
    assert over.index.is_monotonic_increasing
    assert over["Critical"].tolist() == [3, 1, 0]


# --- empty / missing-DB degradation -----------------------------------------


def test_missing_db_returns_empty(tmp_path):
    df = load_review_history(f"sqlite:///{tmp_path / 'nope.db'}")
    assert df.empty
    assert summary_metrics(df) == {
        "total_runs": 0, "total_critical": 0, "total_warning": 0, "repos_reviewed": 0,
    }


def test_aggregators_handle_empty(tmp_path):
    df = load_review_history(f"sqlite:///{tmp_path / 'nope.db'}")
    assert findings_over_time(df).empty
    assert runs_by_language(df).empty
    assert runs_by_route(df).empty


def test_db_without_table_returns_empty(tmp_path):
    db_path = tmp_path / "no_table.db"
    sqlite3.connect(db_path).close()  # valid DB file, but no review_history table
    assert load_review_history(f"sqlite:///{db_path}").empty
