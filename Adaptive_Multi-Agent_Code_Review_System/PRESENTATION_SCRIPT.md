# Adaptive Multi-Agent Code Review System — 4-Minute Demo Script

**Length:** ~4 minutes (2 min talk + 2 min live demo)
**Have open:** the Streamlit app (`uv run streamlit run app.py`), the architecture
diagram (Figure 1), a public repo URL with a real bug.

Legend: **[SAY]** narration · **[SHOW]** on screen · **[DEMO]** live action.

---

## 0. Hook (0:00–0:25)

**[SHOW]** Architecture diagram (Figure 1).

**[SAY]**
> "AI code review is usually expensive and noisy — every file gets the full
> treatment, and you drown in false positives. I built a multi-agent reviewer
> that routes by complexity to cut cost, runs an adversarial debate to cut noise,
> auto-fixes the critical bugs, and lets a human curate the result."

---

## 1. The four ideas (0:25–2:00)

**[SHOW]** Walk the diagram left to right.

**[SAY]**
> "Underneath it all, ingestion is decoupled into a dedicated **Git/Filesystem
> MCP server** — the graph never swallows the whole codebase as one giant string.
> It clones into an isolated sandbox and the agents *lazily* pull only the files
> they need, so the full corpus never bloats the checkpointed state.
>
> On top of that, it's a LangGraph state machine with four moving parts:
>
> **One — a Complexity Router.** A *zero-LLM* triage scores the repo on size,
> imports, and risk keywords. Simple files take a cheap one-call path; risky ones
> take the heavy path. Routing itself costs nothing.
>
> **Two — an Adversarial Debate.** On the heavy path an *Accuser* over-reports
> every possible bug, then a *Defender* — playing the original developer —
> cross-examines and throws out the false positives. Recall, then precision.
>
> **Three — a Self-Correction Loop.** For each critical bug it auto-patches the
> file and syntax-checks it — off-host in a disposable sandbox when enabled, so
> untrusted patches never run on the host — retrying up to three times.
>
> **Four — Human-in-the-Loop curation.** It pauses and hands me a report where I
> keep or reject each finding and add notes — then it re-compiles from only what I
> accept. Every run is logged to SQLite for trends."

---

## 2. Live demo (2:00–3:40)

**[DEMO]** Paste a repo URL → **Run Multi-Agent Analysis**.

**[SAY]** (while it runs)
> "The MCP server clones the repo into a sandbox and hands back a file manifest;
> triage scores it and routes — and from here every agent reads files lazily over
> MCP, not from one giant blob in memory."

**[SAY]** (as the heavy path fans out — call out Nebius natively)
> "As the pipeline triggers on our Streamlit dashboard, notice that our parallel
> specialist sub-agents are spinning up concurrently via Nebius Token Factory,
> keeping our processing footprint fast and cost-efficient."

**[SHOW]** The route caption.
**[SAY]** "It tells me which path it took and *why* — the exact triggers."

**[SHOW]** Scroll the severity-ranked report.
**[SAY]** "Critical / Warning / Optimization, de-duplicated, with file-and-line refs."

**[SHOW]** The `🔧 Self-Correction` section + diff.
**[SAY]** "It didn't just *report* the bug — it *made the fix*: rewrites the file,
syntax-checks it **in an isolated sandbox** (a disposable E2B micro-VM when
enabled, else in-process), shows a diff. And it **never touches your repo** — no
commit, push, or PR."

**[DEMO]** In the curation panel, uncheck one finding, add a note, click
**Confirm, Append Notes & Finalize**.
**[SAY]** "I curate finding by finding — drop a false positive, annotate another —
and it re-compiles from only what I kept, then **exports** the report plus a
git-applyable `.diff`. The AI proposes; humans approve and merge."

**[SHOW]** Open the LangSmith trace for this run — call out LangSmith natively.
**[SAY]**
> "Now, let's open up LangSmith to inspect the internal distributed trace. You can
> visually see the exact graph layout construct here: the clean split at our triage
> gateway, the parallel execution tree, and the recursive cycles of our
> self-correction loop when fixing critical syntax bugs."

**[SAY]** (then make it concrete)
> "Every call is a node here — and I can filter by repo, language, score, or path,
> and see each step's tokens and latency."

---

## 3. Close (3:40–4:00)

**[SHOW]** Diagram again.

**[SAY]**
> "Complexity routing for cost, adversarial debate for precision, self-correction
> that drafts and sandbox-tests the fix — without ever touching your repo — and a
> human gate for trust. The AI does the heavy lifting and proposes a validated
> patch; the developer team reviews and implements it. Cheap on the easy stuff,
> rigorous on the risky stuff, 147 tests behind it. Thanks — happy to go deeper on
> any layer."

**[SAY]** (land the task-completion point)
> "By combining deterministic triage with a Human-in-the-Loop breakpoint, we ensure
> complete developer task completion. The agent handles the bulk of the deep triage
> and self-repair loops, but leaves ultimate decision-making control right at the
> user's fingertips."

---

## Q&A cheat sheet

| Question | Answer |
|---|---|
| "Is it tied to one language?" | No — it's language-agnostic. Triage, debate, patching, and reporting work on source text and structural signals (Python, JS/TS, Go, Java, shell). Validated end-to-end on both a Python repo and a Java Spring Boot service, no code changes between runs. |
| "Why not one big model call?" | Cost + precision: triage skips the heavy matrix for trivial files; the debate cuts false positives. |
| "How is routing free?" | Deterministic Python scorer — zero LLM calls. |
| "Does it change my repo?" | No — patches export as files + a `.diff`; you apply them. |
| "Can I reject some findings?" | Yes — per-finding keep/reject + notes; the report re-compiles from what you keep. |
| "Why MCP for ingestion?" | Decouples repo/file access behind an open protocol (stdio JSON-RPC): clone + reads live in a sandbox-scoped server, the graph holds only `workspace_path` + a `file_manifest`, and files load lazily — so the corpus stays out of the checkpoint and the live session never gets serialized. |
| "Provider lock-in?" | None — LangChain clients, config-swappable; runs entirely on Nebius today, and an optional one-line `LITELLM_PROXY_URL` switch routes every tier through a LiteLLM proxy for cross-provider fallback (reasoning tier fails over to Claude) and load-balancing, with no code change. |
| "Is it safe to run AI-written patches?" | Yes — validation is opt-in **off-host**: set `E2B_API_KEY` and the syntax/AST check runs in a disposable E2B micro-VM that self-destructs after each check, so untrusted, model-generated code never executes on the host (graceful in-process fallback when unset). |
| "Does it learn from my feedback?" | Optionally — with Mem0 enabled, when a maintainer rejects the same finding type `MEM0_AUTO_REJECT_THRESHOLD` times on a repo, the defender auto-dismisses it on later runs (per-repo, opt-in, safe no-op when unset). |
| "Which models?" | Reasoning tier `deepseek-ai/DeepSeek-V4-Pro` (defender/compiler/auto-patch); sub-agents `Llama-3.3-70B`; light path `Qwen3-30B`. |
| "How do you debug/observe it?" | LangSmith tracing — each run is a trace tree, filterable by repo, language, complexity score, and path, with per-call token/latency. |

## Pre-demo checklist

- [ ] `NEBIUS_API_KEY` set; `uv run streamlit run app.py` is up.
- [ ] A small public repo URL with a real bug (shows self-correction).
- [ ] Figure 1 open. Network up (clone + model calls are live).
- [ ] *(Optional)* `LANGSMITH_TRACING=true` + key set; LangSmith project open in a tab.
