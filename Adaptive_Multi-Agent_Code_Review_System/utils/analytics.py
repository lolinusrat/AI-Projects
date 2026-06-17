"""Read-side of the cross-run analytics ledger (`review_history`).

`db_logger_node` (graph.py) is the *write* side — one row per completed review.
This module is the *read* side that powers the Streamlit trends dashboard:
`load_review_history()` returns the ledger as a tidy `DataFrame`, and the small
aggregation helpers shape it for the charts. All reads are best-effort: a missing
DB/table yields an empty frame rather than raising, so the dashboard degrades to
an "no runs yet" state instead of breaking the app.
"""

from __future__ import annotations

import os

import pandas as pd
from sqlalchemy import create_engine, inspect, text

# Same default the writer uses; overridable via env so both sides stay in sync.
DEFAULT_ANALYTICS_DB_URL = "sqlite:///code_review_history.db"

# Columns are surfaced in a stable order regardless of the physical schema.
_COLUMNS = [
    "id", "repo_url", "target_language", "route",
    "created_at", "critical_count", "warning_count",
]


def _db_url() -> str:
    return os.getenv("ANALYTICS_DB_URL", DEFAULT_ANALYTICS_DB_URL)


def load_review_history(db_url: str | None = None) -> pd.DataFrame:
    """Load `review_history` as a DataFrame, newest rows last.

    Returns an empty (typed) frame when the DB or table doesn't exist yet, so
    callers can render a friendly empty state without try/except. `created_at`
    is parsed to timezone-aware datetimes; the two count columns are coerced to
    integers.
    """
    empty = pd.DataFrame(columns=_COLUMNS)
    url = db_url or _db_url()
    try:
        engine = create_engine(url, connect_args={"check_same_thread": False})
        if not inspect(engine).has_table("review_history"):
            return empty
        with engine.connect() as conn:
            df = pd.read_sql(
                text(
                    "SELECT id, repo_url, target_language, route, created_at, "
                    "critical_count, warning_count FROM review_history ORDER BY id"
                ),
                conn,
            )
    except Exception:  # noqa: BLE001 — analytics read must never break the UI
        return empty

    if df.empty:
        return empty
    df["created_at"] = pd.to_datetime(df["created_at"], utc=True, errors="coerce")
    for col in ("critical_count", "warning_count"):
        df[col] = pd.to_numeric(df[col], errors="coerce").fillna(0).astype(int)
    return df


def summary_metrics(df: pd.DataFrame) -> dict:
    """Headline tiles: total runs, total criticals/warnings, repos reviewed."""
    return {
        "total_runs": int(len(df)),
        "total_critical": int(df["critical_count"].sum()) if not df.empty else 0,
        "total_warning": int(df["warning_count"].sum()) if not df.empty else 0,
        "repos_reviewed": int(df["repo_url"].nunique()) if not df.empty else 0,
    }


def findings_over_time(df: pd.DataFrame) -> pd.DataFrame:
    """Per-run findings indexed by time — Critical/Warning columns for a line chart."""
    if df.empty:
        return pd.DataFrame(columns=["Critical", "Warning"])
    out = (
        df.dropna(subset=["created_at"])
        .set_index("created_at")[["critical_count", "warning_count"]]
        .rename(columns={"critical_count": "Critical", "warning_count": "Warning"})
        .sort_index()
    )
    return out


def runs_by_language(df: pd.DataFrame) -> pd.DataFrame:
    """Run count per target language — for a bar chart."""
    if df.empty:
        return pd.DataFrame(columns=["Runs"])
    return (
        df.groupby("target_language").size().rename("Runs").sort_values(ascending=False).to_frame()
    )


def runs_by_route(df: pd.DataFrame) -> pd.DataFrame:
    """Heavy-vs-light run count — for a bar chart."""
    if df.empty:
        return pd.DataFrame(columns=["Runs"])
    return df.groupby("route").size().rename("Runs").to_frame()
