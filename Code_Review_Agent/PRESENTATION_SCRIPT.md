# Multi-Agent Code Review System — Presentation / Demo Script

**Target length:** ~7 minutes (5 min talk + 2 min live demo)
**Artifacts to have open:** the Streamlit app (`uv run streamlit run app.py`),
`DESIGN_DOCUMENT.docx` (Figure 1 diagram), a public repo URL to review.

Legend: **[SAY]** = spoken narration · **[SHOW]** = what's on screen · **[DEMO]** = live action.

---

## 0. Hook (0:00–0:30)

**[SHOW]** Title slide / the architecture diagram (Figure 1).

**[SAY]**
> "AI code review tools have two problems: they're expensive — every file gets the
> full heavyweight treatment — and they're noisy, flagging false positives a real
> reviewer would dismiss. I built a multi-agent system that fixes both: it *routes
> by complexity* to control cost, runs an *adversarial debate* to cut false
> positives, and even *auto-patches* the bugs it finds — all with a human approval
> gate before anything ships."

---

## 1. The problem (0:30–1:10)

**[SAY]**
> "Three pain points with naive LLM review:
> 1. **Cost** — running five model calls on a trivial 10-line file is wasteful.
> 2. **Precision** — a single over-eager model over-reports; you drown in nits.
> 3. **Trust** — you can't let an AI silently rewrite your code; a human has to
>    approve.
>
> Each of those maps to a design decision you'll see in a second."

---

## 2. What it does — one breath (1:10–1:40)

**[SAY]**
> "You paste a public Git URL — or even a single subfolder of a monorepo. The
> system clones it, decides how hard to look, reviews it, tries to fix the
> critical bugs, logs the run for trend analysis, and hands you a severity-ranked
> report where you curate findings one by one — keep, reject, annotate. Confirming
> exports the report *and* the patched files as a diff you can `git apply`."

---

## 3. Architecture at a glance (1:40–3:00)

**[SHOW]** Figure 1 (the lane diagram).

**[SAY]** — walk the diagram left to right:
> "It's a LangGraph state machine. Four things make it interesting:
>
> **One — the Complexity Router.** A *zero-LLM* triage node scores the repo on
> lines of code, file count, external API imports, and security-risk keywords. A
> simple file takes the cheap **light path** — one fast call to a small model. A
> risky or complex one takes the **heavy path**. Routing itself costs nothing.
>
> **Two — the Adversarial Debate.** On the heavy path, an *Accuser* agent
> over-reports every possible bug — we optimize for recall. Then a *Defender*
> agent, playing the original developer, cross-examines each flag against the real
> code and throws out the false positives. Recall, then precision.
>
> **Three — the Self-Correction Loop.** When the report flags a critical,
> file-specific bug, an auto-patch agent rewrites the file, and a test-runner
> validates the syntax. If it's broken, it loops back and tries again — up to
> three times.
>
> **Four — Human-in-the-Loop curation.** The graph *interrupts* and waits — and
> it's not a blunt yes/no. The report is parsed into individual findings, and you
> *keep or reject each one* and attach your own notes. The report is then
> re-compiled from only the findings you accepted. Every run is also logged to a
> SQLite analytics DB for cross-review trends."

**[SAY]** (model tiers, briefly):
> "Three model tiers do the work — a 70B Llama for the specialists, a stronger
> DeepSeek reasoning model for the debate and patching, and a fast 30B model for
> the light path. All on one provider, no Anthropic key required."

---

## 4. Live demo (3:00–5:00)

**[DEMO]** Switch to the running Streamlit app.

**Step 1 — kick off a review.**
**[SAY]** "I'll paste a public repo URL and hit Run."
**[DEMO]** Paste URL → **Run Multi-Agent Analysis**.

**Step 2 — show the routing decision.**
**[SHOW]** The route caption under the report.
**[SAY]**
> "Notice the triage banner — it tells you *which* path it took and *why*: the
> exact triggers, the risk keywords it matched, the score. That transparency is
> the whole point of keeping triage deterministic."

**Step 3 — the report.**
**[SHOW]** Scroll the severity-ranked report (Critical / Warning / Optimization).
**[SAY]**
> "Severity-ranked, de-duplicated, with file-and-line references — this came out
> of the accuser/defender debate plus the security and test specialists."

**Step 4 — the self-correction block.** *(This is the wow moment.)*
**[SHOW]** Scroll to `## 🔧 Self-Correction`.
**[SAY]**
> "Here's the part I like — the system didn't just *report* the bug, it *fixed*
> it. This block shows the files it patched, that the patch passes a syntax check,
> how many attempts it took, and a unified diff of the change."

**Step 5 — the human gate (curation panel).**
**[SHOW]** The per-finding curation panel — each finding with a **Keep Finding**
checkbox and an **Approver Note** box.
**[SAY]**
> "And it stops here for *me*. This is the part that makes it usable on a real
> team: I don't accept the whole report or nothing. I go finding by finding —
> uncheck this false positive, add a note on that one — *'known issue, tracked in
> JIRA-123.'*"
**[DEMO]** Uncheck one finding, type a note on another, click **Confirm, Append
Notes & Finalize**.
**[SHOW]** The download buttons (report `.md`, patches `.diff`).
**[SAY]**
> "On confirm, it re-compiles the report using *only* what I kept, with my notes
> inlined as blockquotes, and writes out the patched files plus a git-applyable
> diff. I apply on my own terms — no surprise commits."

---

## 5. Under the hood — engineering quality (5:00–6:00)

**[SAY]**
> "A few things I'm proud of beneath the demo:
>
> - **Correct concurrency.** The compiler is a *barrier* node — LangGraph would
>   otherwise fire it early because the debate path is longer than the specialist
>   paths. One flag, `defer=True`, fixed a real race.
> - **Strict budgets.** Repo ingestion enforces hard file, byte, *and* token caps,
>   so a huge repo can never blow the context window.
> - **Pluggable everything.** Swap the checkpointer from in-memory to SQLite with
>   one env var. Per-session thread IDs isolate concurrent users.
> - **73 passing tests**, including a live end-to-end run, plus a fully
>   reproducible design doc and architecture diagram generated from scripts."

---

## 6. Limitations & roadmap (6:00–6:40)

**[SAY]** — be honest; it lands better:
> "It's not magic. Two honest limits:
> - The triage is a keyword-and-size heuristic, so it *over-routes to heavy* on
>   false positives — safe, but it costs more. My **Priority 1** next step is an
>   ultra-lightweight embedding classifier to make routing smarter without adding
>   latency.
> - Export is non-destructive by design — it produces a diff, not a pull request.
>   A one-click PR workflow is the natural next feature.
> - Syntax validation is exact for Python; other languages use a delimiter
>   heuristic."

---

## 7. Close (6:40–7:00)

**[SHOW]** Architecture diagram again.

**[SAY]**
> "So: complexity routing for cost, adversarial debate for precision,
> self-correction to actually fix bugs, and a human gate for trust — a code
> reviewer that's cheap on the easy stuff, rigorous on the risky stuff, and never
> ships behind your back. Thanks — happy to dig into any layer."

---

## Appendix — Q&A cheat sheet

| Likely question | Crisp answer |
|---|---|
| "Why not just one big model call?" | Cost + precision. Triage skips the heavy matrix for trivial files; the debate cuts false positives a single pass can't. |
| "How is routing free?" | Triage is a deterministic Python scorer (LOC, files, imports, risk keywords) — zero LLM calls. |
| "What stops infinite patch loops?" | `correction_attempts` capped at 3; the loop exits on syntax-valid or exhaustion. |
| "Does it change my repo?" | No. Patches are exported as files + a `.diff`; you apply them. |
| "Can I reject just some findings?" | Yes — per-finding keep/reject + notes at the HITL gate; the report re-compiles from only what you keep. |
| "Multi-user safe?" | Per-session `thread_id`, clone dir, and export filename; checkpointer keyed by thread. |
| "Provider lock-in?" | Clients are LangChain `BaseChatModel`; tiers are config-swappable. Runs entirely on Nebius today. |
| "How do you know it works?" | 73 unit/integration tests + a live end-to-end smoke run across both paths. |

---

## Pre-demo checklist

- [ ] `uv sync` done; `NEBIUS_API_KEY` set in `.env`.
- [ ] `uv run streamlit run app.py` is up.
- [ ] A small, *interesting* public repo URL ready (has a real bug → shows self-correction).
- [ ] A second clean/tiny repo ready (to show the light path + "no patch needed").
- [ ] `DESIGN_DOCUMENT.docx` open to Figure 1.
- [ ] Network up (clone + model calls are live).
