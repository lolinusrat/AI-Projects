# Loom Walkthrough Script — Triage Router Agent & MCP Ingestion Server

*Companion to [FINAL_SUBMISSION.md](FINAL_SUBMISSION.md) (the Final Evaluation Report).*
*Target runtime: 3–5 minutes. Tone: authoritative, enterprise platform-engineering. Bracketed cues indicate exactly what to show on screen.*

---

**[0:00–0:45] — Introduction & Architectural Context**
**[SHOW: the README architecture diagram / the `graph.py` pipeline ASCII at the top, then a quick pan over the repo file tree — `graph.py`, `utils/complexity.py`, `mcp_server.py`, `evals/`.]**

"Hi — in this walkthrough I'll cover the four-day evaluation of the two deterministic control-plane components in our Adaptive Multi-Agent Code Review System: the Triage Router Agent and the MCP Ingestion Server.

The design principle here is *spend compute only where it's warranted*. Before any expensive model reasoning runs, a **zero-LLM static complexity formula** decides whether a review takes the cheap LIGHT path or the full adversarial HEAVY matrix. Ingestion is isolated behind a Filesystem and Git **MCP server** that enforces path containment and file-size guardrails. When the HEAVY path does fire, it runs DeepSeek-V4-Pro on Nebius.

Because both components are deterministic, we evaluate them with **code-based exact-match assertions — not an LLM judge** — against eighty golden cases: fifty for the router, thirty for the MCP server."

---

**[0:45–2:00] — Day 3: Baseline Testing & The 70–80× Cost Failure Discovery**
**[SHOW: the LangSmith experiment comparison grid for `triage-formula-baseline` — the 50-row dataset matrix with the two red/0-score rows visible.]**

"On Day 3 we ran the baseline. The MCP server scored a clean one hundred percent — every path-traversal, symlink-escape, and byte-cap case passed. The triage router scored ninety-six percent: two failures, both the same shape — a *false-HEAVY*, where a cheap case was over-escalated to the expensive path.

**[SHOW: click into the `TR-HP-10` failed trace — highlight inputs `loc 780, files 14, api 2, risk 0` and predicted HEAVY.]**

Failure Mode A is a composite-score over-trigger. `TR-HP-10` had no risk signal at all, but the accumulation of moderate size and breadth summed to a score of nine, crossing our cutoff of eight and forcing HEAVY.

**[SHOW: the `TR-EC-04` failed trace — single risk keyword, predicted HEAVY vs. expected LIGHT.]**

Failure Mode B, on `TR-EC-04`, is a single-risk-keyword override — which, as you'll see, turned out to be a *data* problem, not a formula problem.

**[SHOW: the `measure_review_costs.py` terminal output table — LIGHT vs HEAVY tokens, cost, latency — then a LangSmith HEAVY run showing token count and USD cost.]**

Then we quantified what a misroute actually *costs*, from live runs. A LIGHT review is one model call — about three hundred seventy tokens, forty-six **micro-dollars** — and it's stable across runs. A HEAVY review is six sequential calls — roughly fifty-five hundred to six thousand tokens, around a **third of a cent**. That's a **seventy-to-eighty-times cost multiplier**, and **tens of seconds of added latency** — on the order of thirty to sixty seconds — for every single misroute.

**[SHOW: the terminal traceback of the `deepseek-ai/DeepSeek-V3.2` 404 error.]**

And critically — measuring this is what *surfaced a production outage*. The configured compiler model, DeepSeek-V3.2, had been deprecated off Nebius and was returning a 404, silently breaking the entire HEAVY path. We upgraded to V4-Pro and registered proxy pricing so cost telemetry stayed continuous."

---

**[2:00–3:30] — Day 4: Optimization, the TR-EC-04 Contradiction & The Solution**
**[SHOW: the `evals/prototype_levers.py` output table — baseline vs. L1 vs. L2 across both golden sets.]**

"On Day 4 we prototyped fixes against *both* golden sets before changing any production code.

**[SHOW: the `interrupt_before=HEAVY_PATH_GATE` line in `graph.py`, then the attestation panel in the app UI showing the triage metrics.]**

Lever 1 targeted Mode A — raise the score cutoff from eight to ten — and on the golden set that hits a hundred percent. But we *didn't* adopt it. Detuning the threshold trades away recall, and for a review tool the dangerous failure is *under*-reviewing — a missed bug — not over-reviewing. So instead of a threshold, we changed the architecture: a human attestation gate. The graph now interrupts *before* the expensive matrix, surfaces the exact escalation metrics, and runs the heavy review only on sign-off. The threshold stays at the eager eight for recall; the gate is the cost control. `TR-HP-10` escalating is now acceptable by design — which is why we sit at a deliberate ninety-eight percent, not a tuned hundred.

**[SHOW: the prototype table row for `L2_risk_floor(>=2)` — triage 44/50, security 42/50, regressions listed.]**

Lever 2 was the tempting fix for Mode B — relax the single-keyword override with a risk floor of two. We prototyped it and the data said *no*: it regressed five triage cases and eight security cases, routing real single-keyword vulnerabilities like `eval(` and hard-coded API keys to the cheap path. That breaches our security guardrail, so **we rejected Lever 2.**

**[SHOW: the side-by-side `TR-EC-04` vs `TR-EC-05` comparison table from the Day-4 report.]**

That rejection forced the real question. Why was the formula 'wrong' on `TR-EC-04`? Because the label was wrong. `TR-EC-04` and `TR-EC-05` are near-identical — single file, single risk keyword, ten lines of code apart — but carried *opposite* labels. Under our security policy, any risk keyword forces HEAVY, so `TR-EC-04` was ill-posed.

**[SHOW: the CSV / LangSmith example edit changing `TR-EC-04` expected_route to HEAVY.]**

The correct engineering decision was to fix the *data*, not weaken the *guardrail*. We relabeled `TR-EC-04` to HEAVY — aligning it with `TR-EC-05`, with the other single-risk cases, and with our security policy."

---

**[3:30–End] — Delta Scoreboard & Production Sign-off**
**[SHOW: the LangSmith Run Comparison view — `triage-formula-baseline` next to `triage-formula-optimized-v1`, the routing_match score moving 96% → 98%.]**

"Here's the final delta. Triage routing went from ninety-six to **ninety-eight percent** — the gain from the `TR-EC-04` data correction — meeting our ninety-eight-percent bar by design. MCP sandbox held at one hundred percent. The zero-LLM routing decision stayed well under our fifty-millisecond bar at zero token cost.

**[SHOW: the Delta Scoreboard table from `DAY4_OPTIMIZATION_REPORT.md`.]**

And most importantly, the seventy-to-eighty-times Heavy path is now **human-gated** — it never runs without an attestation, so over-escalation costs a click, not a budget.

**[SHOW: green check / the PR #6 page on GitHub.]**

Both deterministic control-plane components meet every pass bar, the HEAVY path is restored and instrumented, and the security guardrail is provably intact. This is signed off for production promotion, with two tracked follow-ups: swap the proxy price for the official V4-Pro rate when published, and add a startup model-availability check so the next provider deprecation fails fast instead of mid-review. Thanks for watching."

---
