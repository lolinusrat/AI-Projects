# Video Demo Script — Personal Stock Analyst Agent

**Target length:** 3–4 minutes
**Format:** Screen recording with voiceover (you narrate while clicking through the app)
**Goal:** Show what you built, how you used AI coding tools, and a live demo of the result.

---

## Before you hit record (2-minute prep checklist)

- [ ] App is running: in Terminal → `cd "/Users/nusrat/Desktop/AI Projects/Stock_Market_Analysis_App"` → `uv run streamlit run app.py` → open **http://localhost:8501**
- [ ] `.env` has your Groq key so the AI features work (Tabs 2 & 4)
- [ ] Have `transactions.csv` handy on the Desktop for the upload moment
- [ ] Browser zoom ~110–125% so text is readable on video
- [ ] Close noisy tabs / silence notifications (Do Not Disturb on)
- [ ] Have the architecture diagram (`architecture.png`) and your code editor open in a second space to cut to
- [ ] Do a 10-second mic test

---

## Recording tools (pick one)

| Tool | Cost | Best for |
|------|------|----------|
| **QuickTime Player** (built into macOS) | Free | Simple screen + mic recording. File → New Screen Recording. |
| **Loom** | Free tier | Easiest sharing (instant link), webcam bubble, auto-captions. |
| **OBS Studio** | Free | Most control: scenes, webcam overlay, higher quality. |

For a quick portfolio/demo piece, **Loom** or **QuickTime** is plenty.

---

## The Script

> Narration is in plain text. **[ON SCREEN: ...]** marks what to show/click. Keep it conversational — these are talking points, not a word-for-word read.

### 0:00 – 0:25 · Hook & intro
**[ON SCREEN: the app's title screen at localhost:8501]**

> "Hi — this is the Personal Stock Analyst Agent, an app I built to track and analyze my US stock portfolio. You upload your transaction history as a CSV, and it gives you a live, valued view of your holdings, lifetime performance, and — the fun part — an AI analyst you can actually chat with about your portfolio. It's built with Streamlit, pulls live market data from yfinance, and uses a Groq-hosted LLM for the AI features."

### 0:25 – 0:45 · How it was built (the AI-coding angle)
**[ON SCREEN: cut to your code editor showing the folder tree: app.py, components/, utils/]**

> "I built this using AI coding tools — I described what I wanted in plain English and iterated with the assistant to generate and refine the code. I gave it a detailed spec up front: the four tabs, the file structure, and the financial logic like FIFO cost basis and XIRR. It scaffolded the whole project with uv for packaging, then we debugged and polished it together. The architecture keeps a clean split: all the business logic lives in `utils/` as pure Python, and all the UI lives in `components/`."

**[ON SCREEN: briefly show architecture.png]**

> "Here's the architecture — a UI layer over a pure logic layer over the external services: yfinance for prices and Groq for the LLM."

### 0:45 – 1:15 · Tab 1: Data Upload
**[ON SCREEN: Tab 1 — drag in transactions.csv]**

> "Let's walk through it live. Tab 1 is data upload — no manual entry, just a CSV of my transactions with ticker, date, buy or sell, quantity, and price. The app validates the file and shows me the parsed data. If a column's missing or a value's bad, it tells me instead of crashing."

**[ON SCREEN: point at the row count / tickers / date-range metrics and the table]**

### 1:15 – 2:00 · Tab 2: Consolidated Portfolio View
**[ON SCREEN: click Tab 2]**

> "Tab 2 is my consolidated portfolio. Up top is the total current value, and this pie chart shows my allocation by current market value. The table below is the key piece — for each holding it computes my average cost basis using the FIFO method, so when I've sold some shares it correctly accounts for which lots were sold first. Then it pulls the live price and shows my unrealized gain or loss in both dollars and percent."

**[ON SCREEN: scroll to the AI Portfolio Health box]**

> "And here's the first AI feature — a Groq-powered summary of my portfolio's health and concentration risk, generated from my actual holdings. Notice it calls out my biggest position as a concentration risk — that's the model reasoning over the real numbers, not generic advice."

### 2:00 – 2:35 · Tab 3: Historical Performance
**[ON SCREEN: click Tab 3]**

> "Tab 3 is lifetime performance. Total invested, total proceeds from sells, current value, total return, and my portfolio XIRR — the annualized return across the whole timeline, treating every buy as a cash outflow and every sell plus today's value as inflows. This expander shows the exact cashflow series it used to compute it."

**[ON SCREEN: open the cashflow expander briefly]**

### 2:35 – 3:20 · Tab 4: AI Analyst (the highlight)
**[ON SCREEN: click Tab 4, then click a suggested question like "Summarize my historical trading performance"]**

> "And this is my favorite part — the AI Analyst. It's a chat powered by Groq, but the key thing is it has my full portfolio as context: my holdings, my metrics, my XIRR, and my transaction history. So I can ask real questions."

**[ON SCREEN: let the answer stream in, then type a second question like "Why is my portfolio down today?"]**

> "Watch — when I ask why my portfolio is down today, it actually looks at each holding's day-change and explains it against my positions. It's grounded in my data, and I deliberately prompted it to never make up numbers it wasn't given."

### 3:20 – 3:50 · Wrap-up
**[ON SCREEN: back to the full app / or your face on webcam]**

> "So that's the Stock Analyst Agent — CSV in, and out comes a live valued portfolio, lifetime performance with XIRR, and an AI analyst grounded in my real data. The whole thing was built by describing what I wanted to an AI coding assistant and iterating: scaffolding, fixing the FIFO edge cases, verifying the math, and polishing the UI. Thanks for watching."

---

## Tips for a clean take

- **Pre-load Tab 2/4 once before recording** so live prices are cached — they'll render instantly on camera instead of showing a spinner.
- If the AI response is slow, that's fine — narrate over it ("...and it's streaming the answer now...").
- Record in 2–3 segments (intro, tabs, wrap) and stitch them — easier than one perfect take.
- Keep the mouse calm; hover over the thing you're describing.
- Export at 1080p. Keep it under 4 minutes.

---

## One-line summary for the video description / caption

> An AI-powered Streamlit app that turns a CSV of stock transactions into a live portfolio dashboard — FIFO cost basis, unrealized P/L, lifetime XIRR, and a Groq-powered chat analyst grounded in your real holdings. Built with AI coding tools using yfinance, Groq, and uv.
