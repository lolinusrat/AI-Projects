# Execution defect ED-1 — coding order was not randomised across strata (§13.5, §18 step 8)

**Recorded 11 September 2026, at the coding freeze, before the reconstruction sub-study begins.**
**Detected from the protocol, not from the result.** No score is changed by this record.

## What the protocol requires

§18 step 8: "Code per §10–§12, **in randomised order**, evidence trail per §13.1."

§13.5: "Coding order is **randomised across strata** under the §6 seed, so that coder drift over
the corpus is not confounded with stratum. Order is recorded."

## What actually happened

Coding was executed in four contiguous stratum blocks:

| Block | Stratum | n | Commits |
|---|---|--:|---|
| 1 | C | 12 | `4409778b`, `63f3c454` |
| 2 | B | 8 | `aac553ba` |
| 3 | D | 1 | `d377372e` |
| 4 | A | 12 | `d377372e`, `b16a858e`, `211578c8` |

No randomised coding order was generated or saved before coding began, and §13.5 was not consulted
at execution time. The order as executed is recovered from git history and recorded in full in
`records/CODING_FROZEN.json` (`execution_defects[0].order_as_executed`).

Within each block the order is neither alphabetical nor by screening position, which is consistent
with a randomised within-stratum order — but no seed record exists to demonstrate that, so **no
within-stratum randomisation is claimed**.

## Why it matters

**Stratum is perfectly confounded with coding position.** The study's headline result is a
stratum-level difference in how well published architectures represent reasoning accountability —
B 8.00, A 6.00, C 4.33, D 4.00 — and the strata were coded in the order C, B, D, A. Any monotone
drift in how the coder applied the rubric across the corpus is therefore **indistinguishable from
the stratum effect** in the between-stratum comparison. §13.5 exists precisely to prevent this,
and it was not executed.

This is a threat to the study's principal claim. It is reported in §16 in its own right, not
folded into the general single-coder limitation, because it is a different failure: the
single-coder limitation is a design constraint stated in advance, whereas this is a departure from
a control the design specified and the execution missed.

## What is not claimed

The confound is **not assumed to run in the author's favour**, and no defence is offered from the
observed pattern. It is worth recording, as an observation only, that the score order does not
follow the coding order: the stratum coded first (C) scores lowest, the stratum coded second (B)
scores highest, and the stratum coded last (A) scores in between. Simple monotone drift would not
produce that shape. **This is an observation, not evidence, and it does not discharge the defect.**

## Why it is not repaired

A recode now would be contaminated by memory of the first coding. That is exactly the ground on
which **Amendment A-7** removed the §13.2 washout check, and A-7 forbids reinstating it by
shortening the interval. There is no way to re-run the coding in a randomised order that would
produce independent judgments. **The defect is permanent. It is reported, not repaired.**

Nor is it repaired by reopening the corpus or the rubric: neither is implicated. The scores stand
as coded.

## Diagnostic available at §14 — analysis, not repair

Within a stratum, coding position is not confounded with stratum. The relationship between
**within-stratum coding position** and per-criterion score therefore bears on drift directly, and
fitting it is analysis of already-frozen scores rather than a recode, so it is permitted after the
freeze.

Recorded constraints on how that diagnostic may be used:

- It is **not a repair** and must not be reported as one.
- Power is poor — at most 12 artifacts per stratum — so **a null result is weak evidence** and must
  be reported as weak, not as reassurance.
- It must be specified before it is run, and its result reported whichever way it comes out.

## Status

- Scores: **frozen unchanged**, `records/CODING_FROZEN.json`.
- Corpus: **unaffected**, `records/CORPUS_FROZEN.json` stands.
- Rubric: **unaffected**, §10 stands.
- Reconstruction sub-study: **unaffected** — it draws on the §11a.1 sample drawn 11 Sep 2026 before
  coding began, and §11a.2 forbids it revising any score regardless.
- §16 must report this defect. §15 must not present the between-stratum comparison without it.
