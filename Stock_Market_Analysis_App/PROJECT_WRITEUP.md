# Personal Stock Analyst Agent — Project Write-up

*An AI-powered Streamlit app for tracking and analyzing a US stock portfolio, built via "vibe coding" with Claude.*

**Author:** Nusrat
**Date:** June 4, 2026
**Stack:** Streamlit · yfinance · Groq (LLM) · uv (env/packaging) · pandas/numpy/scipy · Plotly

---

## 1. Project Overview

The Personal Stock Analyst Agent is a local web application that turns a raw CSV of stock
transactions into a live, analyzed view of a US equity portfolio — and layers an AI analyst
on top of it. The goal was a personal tool that answers three questions at a glance:

1. **What do I own right now, and what's it worth?**
2. **How has my portfolio performed over its entire lifetime?**
3. **Can I just *ask* an analyst about my portfolio in plain English?**

The app is organized into four tabs:

| Tab | Purpose |
|-----|---------|
| **1 · Data Upload** | Upload a transactions CSV, validate it, and preview the parsed data. No manual entry. |
| **2 · Portfolio View** | Allocation pie chart, total-value metric, a FIFO holdings table with unrealized P/L, and a 2–3 sentence AI summary of portfolio health & concentration risk. |
| **3 · Historical Performance** | Lifetime metric cards: total investment, total sell proceeds, current value, total return, realized P/L, and portfolio **XIRR**. |
| **4 · AI Analyst (Chat)** | An interactive chat powered by Groq, given the full portfolio context, so questions like *"Summarize my trading performance"* or *"Why is my portfolio down today?"* can be answered. |

**Architecture.** Clean separation between logic and UI:

```
app.py                  # Entry point: page config + tab routing
components/              # Streamlit UI per tab (rendering only)
  state.py              # Shared: compute full portfolio state from transactions
  tab_upload.py         # Tab 1
  tab_portfolio.py      # Tab 2
  tab_performance.py    # Tab 3
  tab_chat.py           # Tab 4
utils/                   # Pure business logic (no Streamlit calls)
  data_processing.py    # CSV parse/validate + cached yfinance fetches
  portfolio_math.py     # FIFO cost basis, P/L, lifetime metrics, XIRR
  llm_agent.py          # Groq client, context building, summary + chat
```

The `utils/` layer is pure and unit-testable (it returns DataFrames/dicts and contains no
Streamlit rendering); the `components/` layer only renders. This made the math verifiable
independently of the UI.

**Key technical decisions:**

- **FIFO cost basis** — sells consume the oldest open buy lots first; remaining lots define
  the current quantity and weighted-average cost. Realized P/L is accumulated as each sell is
  matched against its buy lots (including positions that are later fully closed).
- **XIRR** — annualized internal rate of return over irregularly dated cashflows: each Buy is a
  negative outflow on its date, each Sell a positive inflow, and today's portfolio value a final
  positive inflow. Solved with SciPy's `brentq`, with a Newton's-method fallback, returning
  "N/A" gracefully if it can't converge.
- **Total Return** = (lifetime sell proceeds + current portfolio value) − total invested.
- **Caching & resilience** — live prices are cached for 10 minutes (`@st.cache_data`) to avoid
  rate-limiting yfinance; unresolved/delisted tickers are skipped with a warning rather than
  crashing the app.
- **uv exclusively** — project init, dependency management, and running all go through `uv`
  (`uv init`, `uv add`, `uv run streamlit run app.py`), producing a committed `uv.lock`.

---

## 2. Architecture

The application follows a strict **three-layer architecture** — UI, logic, and external
services — with state flowing in one direction. Streamlit calls live only in the UI layer;
the logic layer is pure Python; the data and LLM providers sit behind thin adapters.

### Layered data flow

![Architecture: layered data flow — UI (app.py + components/) over a pure logic layer (utils/) over external services (yfinance, Groq, .env)](architecture.png)

### Request flow, step by step

1. **Upload (Tab 1).** `parse_transactions()` validates headers, types, and value ranges, then
   stores a cleaned, date-sorted DataFrame in `st.session_state["transactions"]`.
2. **Compute (Tabs 2–4).** Each tab calls the shared `compute_portfolio_state()` in
   `state.py`, which runs FIFO holdings → fetches live prices (cached) → builds the priced
   holdings table → computes realized P/L, lifetime metrics, and XIRR. One function, one
   consistent result, reused everywhere.
3. **Render.** Tabs turn that state into a pie chart, metric cards, and a styled table.
4. **AI (Tabs 2 & 4).** `build_portfolio_context()` serializes the live state into a compact
   text block; `llm_agent` sends it to Groq behind a system prompt that forbids fabricating
   numbers. Tab 2 requests a one-shot health summary; Tab 4 streams a multi-turn chat.

### Why this shape

- **One-directional flow** (CSV → session state → computed state → views) keeps every tab
  consistent and makes recomputation cheap thanks to caching.
- **Provider isolation** — yfinance and Groq are each touched in exactly one module, so
  swapping a data source or LLM is a localized change.
- **Pure logic layer** — because `utils/` has no Streamlit dependency, the FIFO/XIRR math was
  validated headlessly against the sample data before the UI was ever opened.

---

## 3. Datasets Used

The app is **data-source agnostic by design** — it ingests the user's own transaction history
and enriches it with live market data. Two data sources are involved:

**A. User transaction history (uploaded CSV).**
Required headers (case-insensitive): `ticker, date, transaction_type, quantity, price`.
A sample dataset (`transactions.csv`) was created for testing — 8 transactions across 4 tickers
(AAPL, MSFT, NVDA, GOOGL) with mixed Buy/Sell activity from 2023–2024, deliberately including
partial sells so the FIFO logic and realized-P/L paths were exercised:

```
ticker,date,transaction_type,quantity,price
AAPL,2023-01-12,Buy,20,135.00
MSFT,2023-02-03,Buy,10,250.40
AAPL,2023-06-15,Buy,10,182.10
NVDA,2023-07-20,Buy,15,445.00
AAPL,2023-11-02,Sell,15,173.50
MSFT,2024-01-10,Buy,5,388.50
NVDA,2024-03-08,Sell,5,875.20
GOOGL,2024-05-21,Buy,12,176.30
```

**B. Live & historical market data (yfinance).**
Pulled at runtime via the `yfinance` library:
- **Latest close price** per held ticker (2-day history, last close) — drives current value and
  unrealized P/L.
- **Day-over-day percent change** per ticker — passed to the chat agent so it can reason about
  "why is my portfolio down today?".

No external dataset is bundled beyond the small sample CSV; all market figures are fetched live.

---

## 4. Prompts Used During Vibe Coding

The project began with a single detailed specification prompt, then proceeded through short
natural-language follow-ups. The notable prompts:

**Initial spec prompt (abridged).**
> "Build an AI-powered Streamlit app that acts as my personal Stock Analyst Agent to track and
> analyze my US stock portfolio. Use yfinance for live/historical stock data, Groq for LLM
> capabilities, and uv strictly for package management and virtual environment setup. Create 4
> tabs: (1) Data Upload — CSV upload only, headers ticker/date/transaction_type/quantity/price,
> display the dataframe; (2) Consolidated Portfolio View — allocation pie chart by current value,
> total-value metric card, stock-wise table with FIFO avg cost basis and unrealized P/L, plus an
> AI summary of portfolio health and concentration risk; (3) Historical Performance — metric
> cards for total investment, total sells, current value, total return, and portfolio XIRR;
> (4) AI Analyst — a Groq chat with portfolio history, metrics, and holdings passed as context.
> Structure: app.py entry point, utils/ for logic (data_processing.py, portfolio_math.py,
> llm_agent.py), components/ for each tab's UI."

**Follow-up prompts (in order):**
- *"Proceed with the build."* — triggered full scaffolding and implementation.
- *"`uv run streamlit run app.py`"* — run the app.
- *"Restart it."* / *"Yes please."* — relaunch to pick up environment changes.
- *"I am still receiving 'Set GROQ_API_KEY...' in AI Analyst."* — debugging the API key wiring.
- *"How do I enable `python.terminal.useEnvFile`?"* — clarifying an unrelated VS Code prompt.
- *"New key added to the .env. Please rerun."* — restart after rotating the key.
- *"Create a document explaining what I built — overview, datasets, prompts, iterations, learnings."*

**Prompt-engineering choices baked into the app itself.**
The app uses two internal LLM prompts against Groq (`llama-3.3-70b-versatile`):
- A **system prompt** establishing the model as a personal stock analyst that answers *only*
  from the provided portfolio context plus general market knowledge, and explicitly instructs it
  to **never invent positions, prices, or numbers** not present in the context.
- A **context block** rendered from the live portfolio state (current holdings with qty/avg
  cost/price/P-L, lifetime metrics, XIRR, and the 50 most recent transactions), injected as a
  system message on every chat turn so the model always reasons over current figures.

---

## 5. Iterations Tried

The build was largely first-pass-correct on the architecture, but several concrete iterations
happened along the way:

1. **Environment bootstrap.** `uv` was not installed on the machine. First iteration: detect the
   missing binary; install `uv` via the official script to `~/.local/bin`; re-run with the PATH
   adjusted. (A recurring footnote: each `uv` command had to export `~/.local/bin` onto PATH.)

2. **Realized-P/L correctness fix.** The first cut of `state.py` summed realized P/L only over
   *currently open* holdings — but `compute_fifo_holdings()` deliberately drops fully-closed
   positions, which meant realized gains from tickers later sold to zero would have been lost.
   This was caught during implementation and fixed by adding a dedicated
   `total_realized_pl()` function that re-walks **all** tickers with FIFO, independent of the
   open-positions filter.

3. **Verifying the math before trusting the UI.** Rather than eyeball the app, the FIFO/XIRR
   logic was smoke-tested headlessly against the sample CSV with synthetic prices. The output was
   hand-checked: AAPL realized P/L = 15 × ($173.50 − $135.00) = **$577.50**; NVDA realized P/L =
   5 × ($875.20 − $445.00) = **$2,151.00**; total realized = **$2,728.50** — matching the code.
   XIRR resolved cleanly at ~23.4% on the sample.

4. **Boot verification.** The Streamlit app was launched headless and probed with `curl` for an
   HTTP 200 before declaring it working, then all nine modules were import-tested to catch any
   wiring errors.

5. **API-key debugging loop (the longest iteration).** After launch, the AI Analyst kept showing
   "Set GROQ_API_KEY". Investigation showed the `.env` file existed but was **0 bytes** — the key
   had never actually been saved (a likely `.env` vs `.env.example` mix-up). Resolution: confirm
   the file was empty, guide the key into the real `.env`, verify Groq actually authenticated with
   a tiny test completion, then restart so `python-dotenv` reloaded it at process start.

6. **Key rotation.** The API key was pasted into the chat in plaintext, so it was flagged as a
   security risk; the user rotated it. The new key was re-verified against Groq and the app
   restarted to pick it up.

---

## 6. Learnings & Observations from the Workflow

**On the vibe-coding workflow:**

- **A detailed first prompt pays off enormously.** Because the initial spec pinned down the tabs,
  the file structure, the FIFO requirement, and the tech stack, the agent could scaffold the
  entire project in essentially one pass. The ambiguous decisions (which Groq model, how to define
  "total return", how to solve XIRR) were resolved with sensible defaults and surfaced explicitly
  rather than silently guessed.

- **Separating pure logic from UI made verification possible.** Keeping `utils/` free of Streamlit
  meant the financial math could be unit-tested from a plain Python REPL and hand-checked against
  known answers — catching the realized-P/L bug *before* it ever reached the screen. This
  logic/UI split was the single highest-leverage architectural choice.

- **"Verify, don't assume" caught real issues.** Boot-testing for HTTP 200, import-testing all
  modules, and authenticating Groq with a throwaway completion each caught a class of failure that
  visual inspection would have missed.

**On the domain (portfolio analytics):**

- **FIFO has a subtle trap with closed positions.** The intuitive "compute holdings, then sum
  realized P/L" approach silently drops gains from tickers you've fully exited. Realized P/L has to
  be computed over the *entire* transaction history, not just current holdings.

- **XIRR needs guardrails.** It only converges when there's at least one inflow and one outflow,
  and the solver can fail to bracket a root — so a graceful "N/A" path and a Newton fallback are
  necessary, not optional.

**On environment & operations:**

- **Most of the friction was environment/secrets, not code.** Installing `uv`, getting `.env`
  populated (not `.env.example`), and reloading the key on restart consumed more back-and-forth
  than the actual application logic. Worth front-loading: confirm the toolchain is installed and
  the secret file is non-empty before debugging the app itself.

- **`.env` is read once at process start.** Because the key is loaded via `python-dotenv` at
  import time, every key change requires a full app restart — a small but easy-to-forget operational
  detail.

- **Secrets in chat are a real risk.** Pasting the API key into the conversation meant it had to be
  treated as compromised and rotated. The safer path is to edit `.env` locally (it's git-ignored)
  and never echo the secret.

**Things that worked well and would be reused:**

- Caching yfinance calls with a TTL to stay under rate limits.
- A single `compute_portfolio_state()` helper so every tab shares one consistent computation.
- A strict system prompt that forbids the LLM from fabricating numbers — important when an AI is
  narrating real financial data.

---

## 7. Possible Next Steps

- Portfolio **value-over-time** line chart (reconstruct historical valuation from transactions +
  historical prices).
- A dedicated **realized-gains / tax-lot** tab.
- Benchmark comparison (portfolio XIRR vs. S&P 500 over the same period).
- Persisting uploaded transactions between sessions.
- Automated tests around the FIFO and XIRR functions.

---

*Built with Claude Code. Logic in `utils/`, UI in `components/`, run with `uv run streamlit run app.py`.*
