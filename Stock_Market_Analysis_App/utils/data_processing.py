"""CSV ingestion/validation and yfinance price fetching.

UI-agnostic except for `@st.cache_data` decorators on the network calls,
which are safe to import outside of a running Streamlit script.
"""

from __future__ import annotations

import pandas as pd
import streamlit as st
import yfinance as yf

REQUIRED_COLUMNS = ["ticker", "date", "transaction_type", "quantity", "price"]


class CSVValidationError(Exception):
    """Raised when the uploaded transactions CSV is malformed."""


def parse_transactions(file) -> pd.DataFrame:
    """Read and validate the uploaded transactions CSV.

    Returns a cleaned, date-sorted DataFrame with normalized columns:
        ticker (upper str), date (datetime), transaction_type ('Buy'/'Sell'),
        quantity (float), price (float).

    Raises CSVValidationError with a human-friendly message on any problem.
    """
    try:
        df = pd.read_csv(file)
    except Exception as exc:  # noqa: BLE001 - surface any parse error nicely
        raise CSVValidationError(f"Could not read the CSV file: {exc}") from exc

    # Normalize header casing/whitespace.
    df.columns = [str(c).strip().lower() for c in df.columns]

    missing = [c for c in REQUIRED_COLUMNS if c not in df.columns]
    if missing:
        raise CSVValidationError(
            f"Missing required column(s): {', '.join(missing)}. "
            f"Expected headers: {', '.join(REQUIRED_COLUMNS)}."
        )

    df = df[REQUIRED_COLUMNS].copy()

    # Ticker.
    df["ticker"] = df["ticker"].astype(str).str.strip().str.upper()

    # Date.
    df["date"] = pd.to_datetime(df["date"], errors="coerce")

    # Transaction type -> Title case, validate membership.
    df["transaction_type"] = (
        df["transaction_type"].astype(str).str.strip().str.capitalize()
    )

    # Numeric coercion.
    df["quantity"] = pd.to_numeric(df["quantity"], errors="coerce")
    df["price"] = pd.to_numeric(df["price"], errors="coerce")

    # Row-level validation.
    problems = []
    if df["date"].isna().any():
        problems.append("one or more rows have an unparseable `date`")
    bad_type = ~df["transaction_type"].isin(["Buy", "Sell"])
    if bad_type.any():
        problems.append("`transaction_type` must be 'Buy' or 'Sell'")
    if (df["quantity"].isna() | (df["quantity"] <= 0)).any():
        problems.append("`quantity` must be a positive number")
    if (df["price"].isna() | (df["price"] <= 0)).any():
        problems.append("`price` must be a positive number")
    if (df["ticker"].str.len() == 0).any():
        problems.append("`ticker` cannot be empty")

    if problems:
        raise CSVValidationError("Invalid data: " + "; ".join(problems) + ".")

    return df.sort_values("date").reset_index(drop=True)


@st.cache_data(ttl=600, show_spinner=False)
def fetch_current_prices(tickers: tuple[str, ...]) -> dict[str, float]:
    """Fetch the latest price for each ticker. Cached for 10 minutes.

    Tickers that fail to resolve are simply omitted from the result so the
    caller can warn and continue with partial data.
    """
    prices: dict[str, float] = {}
    if not tickers:
        return prices

    for ticker in tickers:
        try:
            hist = yf.Ticker(ticker).history(period="2d")
            if not hist.empty:
                prices[ticker] = float(hist["Close"].iloc[-1])
        except Exception:  # noqa: BLE001 - skip unresolved/delisted tickers
            continue
    return prices


@st.cache_data(ttl=600, show_spinner=False)
def fetch_day_changes(tickers: tuple[str, ...]) -> dict[str, float]:
    """Return each ticker's percent change for the latest session.

    Used by the chat agent to reason about "why is my portfolio down today".
    Missing tickers are omitted.
    """
    changes: dict[str, float] = {}
    if not tickers:
        return changes

    for ticker in tickers:
        try:
            hist = yf.Ticker(ticker).history(period="2d")
            if len(hist) >= 2:
                prev, last = hist["Close"].iloc[-2], hist["Close"].iloc[-1]
                if prev:
                    changes[ticker] = float((last - prev) / prev * 100)
        except Exception:  # noqa: BLE001
            continue
    return changes
