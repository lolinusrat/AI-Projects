# Day 4 — Stabilization, Triage Tuning & the Attestation Gate

Day 4 unblocked the production Heavy path, stabilized cost telemetry, corrected a
contradictory golden label, and made the central architectural decision of the
cycle: **control Heavy-path cost with a human attestation gate, not by detuning the
triage threshold.**

## Delta Scoreboard

| Layer | Metric | Day 3 Baseline | Day 4 Optimized | Δ |
|---|---|---|---|---|
| Triage router | routing exact-match | 96.0% (48/50) | **98.0% (49/50)** | **+2.0 pp** |
| MCP sandbox | action exact-match | 100.0% (30/30) | **100.0% (30/30)** | flat |

LangSmith experiments: `triage-formula-optimized-v1-b8f80c54` (98%), `mcp-sandbox-optimized-v1-016beb2b` (100%).

The +2pp triage gain comes from the `TR-EC-04` relabel (Mode B). Mode A (`TR-HP-10`)
is **intentionally** left as an eager escalation — the attestation gate, not the
threshold, is now responsible for the cost of that decision (see below).

## Engineering changes

1. **Infra blocker (Lever 3) — Heavy path restored.** The configured compiler model `deepseek-ai/DeepSeek-V3.2` was deprecated off Nebius (HTTP 404), silently breaking every Heavy review. Default upgraded to `deepseek-ai/DeepSeek-V4-Pro` in `config/settings.py` (and the identical Mem0 default in `utils/memory.py`). V4-Pro proxy pricing ($0.50/$1.50 per 1M — carried forward from the prior DeepSeek tier until official rates publish) registered in the LangSmith price map so cost telemetry stays continuous.

2. **Architectural decision — Heavy-path attestation gate (supersedes Lever 1).** We trialled **Lever 1** (raise `HEAVY_SCORE` 8→10) to suppress Mode A's score-only over-routing; on the golden set it reaches 100% with zero regressions. We **did not adopt it.** Instead we added a human-attestation interrupt **before** the Heavy fan-out (`interrupt_before=HEAVY_PATH_GATE` in `graph.py`): the graph pauses right after triage, surfaces the exact escalation metrics in the UI, and runs the expensive matrix only on sign-off. This separates concerns cleanly:
   - **Threshold = recall.** `HEAVY_SCORE` stays at the eager **8** — for a security/review tool, the dangerous failure is *under*-review (a missed bug), so we deliberately over-offer.
   - **Gate = cost control.** Over-escalation is now cheap to decline (a human glance, not auto-spend), so the threshold no longer has to carry that burden. `TR-HP-10` escalating is acceptable-by-design, which is why triage sits at a deliberate **98%**, not a tuned 100%.

3. **Lever 2 — rejected.** A risk-keyword floor (`risk_hits >= 2`) was prototyped and **discarded**: it regressed 5 triage cases and 8 security cases, routing single-keyword micro repos (`eval(`, `md5`, `API_KEY`) to LIGHT. The "any risk keyword → HEAVY" rule is a deliberate security guardrail and was kept.

## Technical note — the `TR-EC-04` data-quality discovery

While prototyping Lever 2 we found one triage miss was **not a formula bug but a contradictory ground-truth label**. Two near-identical cases carried opposite labels:

| Case | total_loc | file_count | risk_hits | api | Original label |
|---|---|---|---|---|---|
| `TR-EC-04` | 790 | 1 | 1 | 0 | **LIGHT** ← contradiction |
| `TR-EC-05` | 800 | 1 | 1 | 0 | HEAVY |

Both have a single risk keyword in a single file; they differ only by 10 LOC (both under `HEAVY_LOC=800`). Under our security policy — *any* risk keyword forces the Heavy path — `TR-EC-04` should be HEAVY, consistent with `TR-EC-05`, the 10 other single-risk cases, and the `micro_repo_risk_keyword` slice that `test_triage_eval` gates on. No count-based rule can satisfy the original `TR-EC-04=LIGHT` label without misrouting genuinely risky code.

**Resolution (relabel):** rather than weaken the formula to fit a bad label (which would breach the security guardrail), we corrected the data — `TR-EC-04.expected_route` updated `LIGHT → HEAVY` in both the source CSV and the live LangSmith dataset example. The set is now balanced 25 LIGHT / 25 HEAVY. This is the +2pp.

## Artifacts
- `graph.py` — pre-Heavy human-attestation interrupt (`HEAVY_PATH_GATE`, `interrupt_before`); `build_graph(attest_heavy=False)` for batch/measurement.
- `app.py` — attestation gate UI surfacing the exact escalation metrics + an "Attest & Run Heavy Review" control.
- `utils/complexity.py` — `HEAVY_SCORE` kept at **8** (eager recall; cost handled by the gate).
- `config/settings.py`, `utils/memory.py` — compiler/Mem0 model V3.2→V4-Pro (Lever 3).
- `scripts/register_model_prices.py` — V4-Pro proxy pricing entry.
- `evals/prototype_levers.py` — reusable lever prototyper (scores variants vs. both golden sets).
- `evals/Golden_dataset/triage_router_dataset.csv` + LangSmith `triage_router_golden` — `TR-EC-04` relabeled HEAVY.
