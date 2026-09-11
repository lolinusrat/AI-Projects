# A-15 human-validation draw — executed 10 September 2026

**The draw was blocked in code until the corpus froze, and that block is what released it.** The
9 Sep pre-freeze test exited 1 with `REFUSING TO DRAW: corpus is not frozen.` because
`records/CORPUS_FROZEN.json` did not exist. It now does, and the same script ran to completion.

| | |
|---|---|
| script | `human-validation/draw_validation_sample.py` |
| SHA-256 **before and after** the run | `b9e1365a030998e7bfabac49600aba6efd419c8d5761d5d2f43aca2ed1b056fd` |
| matches the hash recorded 9 Sep | **yes** — the frozen design was executed unmodified |
| seed | 20260906 |
| drawn_at | 2026-09-11T04:46:24Z |
| decisions in frame | 18,342 |
| **sample size** | **82** |
| outputs | `human-validation/HUMAN_SCREENING_CHECK.xlsx`, `validation_key.json` (**do not open before judging**), `validation_draw_record.json` |

`openpyxl` was installed into a scratch virtualenv to run it. **The frozen script was not edited** —
the unchanged post-run hash is the evidence.

## Allocation

| cell | pool | quota | taken |
|---|--:|--:|--:|
| inclusion_corpus | 25 | all | 25 |
| inclusion_beyond_stop | 4 | all | 4 |
| marginal | 5 | all | 5 |
| A0 | 5,364 | 10 | 10 |
| I1 | 11,837 | 12 | 12 |
| I2 | 489 | 8 | 8 |
| I3 | 294 | 8 | 8 |
| D-FRAME | 208 | 5 | 5 |
| access | 37 | 5 | 5 |

## Coverage check

**All 28 frozen-corpus artifacts appear in the sample** — 25 via `inclusion_corpus` (taken in full,
no quota) and 3 via `marginal` (B-459, B-1898, B-2052). Verified against the freeze rather than
assumed.

**One property of the frozen design worth stating.** Its `MARGINAL` cell is the five-case cluster
known when A-15 was designed (B-459, B-1898, B-2052, C-1507, B-454). The marginals identified later
— A-2515, A-7778, A-13819 — are **not** in that cell, because the design was frozen before they
existed. They are nonetheless all in the sample, through `inclusion_corpus`. The design was not
amended to add them: amending a frozen instrument to track later findings is exactly what freezing
it prevents.
