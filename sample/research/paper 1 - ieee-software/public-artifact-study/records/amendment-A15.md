# Amendment A-15 — human screening reliability / validation check

**IN FORCE. Adopted 9 September 2026.** Applied to Protocol v3.7; all earlier versions preserved
unmodified.

## Timing

Adopted **before any validation sample is drawn** and before Stratum A is closed. No sample exists
at adoption. No R1–R5 score exists for any artifact. This amendment adds a check that the protocol
did not previously contain; it changes no inclusion criterion and no screening decision.

## Why it is needed

The study now rests on **4,109 screening decisions** applied by one screener across four strata.
§13.1 already requires a public per-judgment evidence trail, and that trail exists. But a trail
records what was decided; it does not establish that the frozen criteria are **reproducible by
someone else**. The obvious reviewer question — *how do we know these thousands of judgments are
not simply one interpreter's reading of I1–I7?* — currently has no answer in the design.

§13.2 (intra-rater stability) was removed by A-7. This amendment does not reinstate it. It adds a
different and stronger thing: an **independent human application of the frozen rules to a blinded
stratified sample**, reported separately from the corpus result.

## Purpose, stated precisely

The check estimates **reproducibility of the screening classification**, not prevalence. Prevalence
comes from the complete screening frame and is unaffected by this amendment. The two are reported
as separate analyses and must not be merged.

## Sampling frame

All screening decisions recorded in `screening/screening-log-stratum-{A,B,C,D}.json` **at the time
the corpus is frozen** — that is, after Stratum A reaches its target or exhausts its frame. Drawing
earlier is prohibited, because decisions made after the draw would have zero probability of
selection.

## Sample size and allocation — frozen

**n = 80**, allocated to test the classification where it is load-bearing rather than where it is
most common:

| cell | n | why |
|---|--:|---|
| All corpus inclusions | all (currently 24, capped at 30) | an error here propagates into coding |
| Inclusions beyond a stopping position | all (currently 5) | recorded as inclusions, excluded by the stopping rule |
| Flagged marginal cases (§8 cluster) | all | the known-thin line |
| `A0-*` exclusions (Stratum A) | 10 | EC-5's threshold removed 38% of A before I1 |
| `I1` exclusions | 12 | the largest category, 2,700+ decisions |
| `I2` exclusions | 8 | the "consequential path contains no AI" shape |
| `I3` exclusions | 8 | the "AI present, no represented outcome" shape |
| `D-FRAME` exclusions (Stratum D) | 5 | frame-condition judgments, twice corrected |
| `I7-ACCESS` / `S6.5-CAPTURE-FAILURE` | 5 | the labelling question EC-4 leaves open |
| Remainder to n=80 | balance | drawn at random from all remaining decisions, proportional to stratum size |

Within every cell the draw is **seeded random under seed 20260906**, never selection by
interestingness. Where a cell contains fewer records than its quota, all are taken and the
shortfall passes to the proportional remainder.

## Blinding — the essential condition

The human judges from the artifact and the criteria **only**. The instrument shows, per item: an
anonymous ID (`HV-001`…), the stratum, the artifact title, the link or the captured artifact, the
A0 evidence (Stratum A only), and the criterion questions in their frozen order.

It **must not show, before the human records a judgment**: the original decision, the original
first-failing criterion, the original reason text, or the artifact ID. Those live in a separate
key file and are joined only afterwards. Without this the exercise degenerates into confirming an
answer already given.

The human records: `INCLUDE`/`EXCLUDE`, the first failing criterion, confidence
(High/Medium/Low), and a short free-text reason with the evidence relied on.

## Agreement analysis

Reported for the sample as a whole and per stratum: raw agreement on the binary include/exclude
classification; **Cohen's kappa** on the same; and agreement on the **first failing criterion**
among items both parties excluded, which is the stricter and more informative figure. Disagreements
are listed in full in the published package with both readings, not merely counted. Confidence is
reported as a distribution and used to interpret disagreements, never to weight them.

## The rule that keeps this honest

> **A human-validation result does NOT retroactively change any screening decision.** It is a
> measurement of reproducibility, reported as such. Where the check reveals a systematic
> divergence that the author judges to be a defect rather than a difference of reading, correcting
> it requires a **separately documented adjudication procedure**, recorded as its own amendment,
> specifying what is re-screened and on what basis — before any decision is altered.

Without this rule the check becomes a licence to revise decisions that happen to disagree with a
second reading, which would be worse than not checking at all.

## What is NOT changed

- I1–I7, X1–X3, A0, their order and their meaning.
- §8 quotas, floors, caps, the stopping rule, the shortfall rule.
- Any recorded screening decision.
- §11a and the reconstruction draw (A-13), which is a different sample for a different purpose.
- Seed 20260906.

## Sequencing, frozen

1. Close Stratum A (target met or frame exhausted).
2. Freeze the corpus and the screening state.
3. **Then** draw the n=80 sample by the procedure above.
4. Complete the blinded judgments.
5. Join the key, compute agreement, publish the disagreements.
6. R1–R5 coding proceeds on the frozen corpus regardless of the check's outcome, unless a separate
   adjudication amendment says otherwise.
