# Paper 5 — 18-repository result (10 Sep 2026)

Protocol `62ec91d` · samples `5c8f59b` / `0398fde` ·
dataset lock **`792304e0a514a3bf0d1f09ddd30201f9cfa81b500be6efb763c396c54d3483df`**
(18 files, 24,024 rows, hashed inside the git repository — not a scratchpad).

## Conformance audit: PASS

| | |
|---|---|
| repositories | 18 |
| PRs mined | **24,024** of 24,049 (**99.90%**) |
| file truncation | 305 (1.27%) — §6 threshold met |
| duplicate PR numbers | **0** |
| out-of-window rows | **0** |
| unresolved source roots | **0** |
| statuses | 17 STOP_BOUNDARY, 1 COMPLETE — no API failures |
| bot-authored, excluded | 4,870 |
| **population** | **15,561** |
| **selected by A-attr** | **1,436 (9.2%)** |

## Primary characteristics

| | population | selected | SMD | 90% CI (repo-cluster) | half-width | gate 0.20 |
|---|---|---|---|---|---|---|
| **P1** components spanned | 1.30 | 1.34 | +0.05 | [−0.058, +0.215] | **0.136** | **PASS** |
| **P2** net_loc log1p abs | 3.67 | 4.79 | +0.54 | [+0.405, +0.655] | **0.125** | **PASS** |
| **P3** bugfix risk ratio | — | — | — | — | — | pending Rule R′ |

The Phase 1 projection held: P1's half-width fell from 0.248 at 10
repositories to **0.136** at 18, better than the 0.181 predicted, so the
precision gate is cleared with margin.

**One nuance on P1.** Precision passes, but the equivalence test in §7 does
not: the interval [−0.058, +0.215] is not *entirely* inside ±0.20 because the
upper bound marginally exceeds it. So P1 must be reported as **precisely
estimated and close to null, but not formally declarable as equivalent**.
Stating it as "no shift" would overclaim.

**P2 shows a meaningful shift.** The interval excludes zero and lies above the
SESOI: PRs selected by SWE-bench's attribute criteria are **substantially
larger** than the population they are drawn from. The direction contradicts the
common intuition that benchmark curation favours small, narrow tasks.

## Status against the frozen §9 gate

Two of three primary characteristics clear their precision gate. **The formal
GO decision remains open** because §9 requires all three, and P3 cannot be
computed until two raters complete the Rule R′ annotation.

Note the gate governs *whether to expand the study*, not *whether to publish*.
Expansion to 18 has already happened, so a pending P3 constrains what the
paper may claim rather than blocking a submission.
