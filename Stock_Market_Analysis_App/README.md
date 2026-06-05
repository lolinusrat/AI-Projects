# 📈 Personal Stock Analyst Agent

An AI-powered Streamlit app that tracks and analyzes your US stock portfolio.
Upload your transaction history and get FIFO cost basis, live valuation,
lifetime performance (including XIRR), and an interactive AI analyst.

Built with **Streamlit**, **yfinance** (market data), **Groq** (LLM), and
**uv** for package + environment management.

## Features

| Tab | What it does |
|-----|--------------|
| **1 · Data Upload** | Upload a transactions CSV, validate it, and preview the data. |
| **2 · Portfolio View** | Allocation pie chart, total value metric, FIFO holdings table with unrealized P/L, and a 2–3 sentence AI health & concentration-risk summary. |
| **3 · Historical Performance** | Lifetime metric cards: total investment, total sells, current value, total return, realized P/L, and portfolio **XIRR**. |
| **4 · AI Analyst** | Chat with a Groq-powered analyst that has your holdings, metrics, and history as context. |

## Setup

This project uses [**uv**](https://docs.astral.sh/uv/) exclusively.

```bash
# 1. Install dependencies into a managed virtual environment
uv sync

# 2. Configure your Groq API key
cp .env.example .env
# then edit .env and set GROQ_API_KEY=...    (get one at https://console.groq.com/keys)

# 3. Run the app
uv run streamlit run app.py
```

The app opens at http://localhost:8501. Upload `transactions.csv` (a sample is
included) in Tab 1 to explore.

## CSV format

Headers (case-insensitive): `ticker, date, transaction_type, quantity, price`

```csv
ticker,date,transaction_type,quantity,price
AAPL,2023-01-12,Buy,20,135.00
AAPL,2023-11-02,Sell,15,173.50
```

- `transaction_type` must be `Buy` or `Sell`.
- `quantity` and `price` must be positive numbers.

## How the math works

- **FIFO cost basis** — sells consume the oldest open buy lots first. The buy
  lots that remain after all sells define the current quantity, and their
  weighted-average price is the average cost basis. Realized P/L is accumulated
  as each sell is matched against its buy lots.
- **Total return** — `(lifetime sell proceeds + current portfolio value) −
  total invested`.
- **XIRR** — annualized internal rate of return over irregularly dated
  cashflows: each Buy is a negative outflow on its date, each Sell a positive
  inflow, and today's portfolio value a final positive inflow. Solved with
  SciPy's `brentq` (with a Newton fallback); returns `N/A` if it can't converge.

## Project structure

```
app.py                  # Entry point: page config + tab routing
components/              # Streamlit UI per tab
  state.py              # Shared: compute full portfolio state from transactions
  tab_upload.py         # Tab 1
  tab_portfolio.py      # Tab 2
  tab_performance.py    # Tab 3
  tab_chat.py           # Tab 4
utils/                   # Pure business logic (no Streamlit rendering)
  data_processing.py    # CSV parse/validate + cached yfinance fetches
  portfolio_math.py     # FIFO, P/L, lifetime metrics, XIRR
  llm_agent.py          # Groq client, context building, summary + chat
```

## Notes

- Live prices are cached for 10 minutes to avoid rate-limiting yfinance.
- Unresolved/delisted tickers are skipped with a warning rather than crashing.
- The LLM is instructed to answer only from the provided portfolio context and
  not to fabricate positions or numbers.
