# Prospective note — corpus-floor reporting rule

**Recorded 9 September 2026.** **Not an amendment.** It changes no eligibility criterion, no
stopping rule and no stratum quota. It fixes, in advance of the result, how an achieved corpus
below the planned floor will be reported.

## Why it is recorded now

Stratum A is the only stratum still screening, and it is the one that determines whether the corpus
reaches its planned floor of 30. Deciding how a short corpus will be reported **before knowing
whether it happens** removes any incentive to find a methodological reason, late in screening, to
manufacture the floor.

## The rule

> **Corpus-floor reporting rule.** If the final corpus contains fewer than 30 eligible artifacts
> after all stratum-specific stopping rules have been executed, the study will report the achieved
> corpus size and stratum-specific shortfalls transparently. The corpus will not be supplemented,
> eligibility criteria will not be relaxed, and excluded artifacts will not be reconsidered solely
> to reach the planned floor. The reduced corpus size will be treated as a limitation of the
> empirical coverage and, where relevant, as a descriptive finding about the availability of
> artifacts satisfying the pre-specified criteria. Claims will be calibrated to the achieved corpus
> and will not rely on the planned minimum as evidence of representativeness.

## Relationship to A-14

A-14 already establishes the design facts this rule reports against: 40 is a planned maximum, 30 is
the planned floor, and strata stop at quota or frame exhaustion without topping up. A-14 also
carries the standing instruction that the corpus arithmetic must not influence any screening
decision. This note adds only the reporting posture, and inherits that instruction.

## State at recording

| | |
|---|--:|
| C (frozen) | 12 |
| B (target met) | 8 |
| D (frame exhausted, shortfall) | 1 |
| A (screening, position 451 of 14,683) | 2 |
| **Achieved so far** | **23** |
| Planned floor | 30 |
| A's remaining frame | 14,233 positions |

Stratum A has been screened to **3.1%** of its frame. Its yield to date is 2 in 450. The operative
question is not whether A reaches its target quickly, but whether the frozen procedure produces the
artifacts before quota or frame exhaustion. No projection from 450 positions is treated as
predictive, and none is used to justify any change of procedure.

## A-15 enforcement provenance, recorded here

The human-validation draw is blocked in code, not merely in policy:

- `human-validation/draw_validation_sample.py`
- SHA-256 `b9e1365a030998e7bfabac49600aba6efd419c8d5761d5d2f43aca2ed1b056fd`
- Pre-freeze test executed 9 Sep 2026: the script **exited 1** with
  `REFUSING TO DRAW: corpus is not frozen.`, because `records/CORPUS_FROZEN.json` does not exist.

That failed run is the evidence that the safeguard is an execution constraint rather than an
intention. The draw becomes possible only after Stratum A closes and the corpus is frozen.

## Frozen execution sequence from here

1. Resume Stratum A at position **451**; screen sequentially.
2. Stop at **A = 12** or **position 14,683**, whichever comes first.
3. Perform the post-close access/capture labelling review (EC-4) across all `I7-ACCESS` cases together.
4. Resolve the flagged marginal cluster in one adjudication pass (RESUME §8).
5. Freeze the corpus; create `records/CORPUS_FROZEN.json`.
6. Execute the seeded A-15 validation draw.
7. Execute the A-13 reconstruction draw.
8. R1–R5 coding and analysis.
