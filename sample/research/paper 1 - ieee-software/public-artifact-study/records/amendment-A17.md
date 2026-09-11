# Amendment A-17 — post-freeze corrective adjudication after the screening audit

**Recorded 10 September 2026, on the author's direction, BEFORE any of the scoped cases was
screened or its outcome inspected.** Scope is fixed here and may not be widened afterwards.

## Trigger — an independently detected execution defect, not a floor problem

The A-15/A-16 consistency audit established that **`S6.5-CAPTURE-FAILURE` was not outcome-neutral**:
of the four sampled positions carrying that label, **four of four satisfied the inclusion criteria
once the artifact was actually retrieved** (positions 32, 887, 1804, 13103). Independently, a
retrieval route the study had recorded as impossible — MDPI's asset CDN `mdpi-res.com` — was
demonstrated to work with no headers at all, and it recovered **15 of 15** MDPI capture failures.

Freeze v1 is therefore now **known** to omit eligible members of its own pre-specified frame for
reasons belonging to the execution environment. Leaving those artifacts unscreened would be harder
to defend than reopening.

> **The floor of 30 played no part in this decision.** The corpus stood at 28 both before and after
> the audit, and it is not the reason for reopening. The justification is the independently detected
> retrieval bias, demonstrated by blinded auditors who had no access to the corpus count, the
> screening logs or the key. Freezing protects against discretionary, outcome-driven alteration; it
> does not require knowingly retaining a corpus whose membership an execution defect has shown to be
> wrong. **The freeze is reopened exactly once, for a scope fixed in advance.**

## Scope — closed, and not to be widened

Exactly three items. Nothing else may be reopened under this amendment.

1. **The 15 already-staged MDPI artifacts** — positions 32, 92, 209, 887, 1804, 3761, 6337, 7120,
   7858, 8171, 8393, 10118, 10769, 12305, 13103. **All fifteen**, not the four known positives, and
   **no newly discovered records**. Screened under the exact frozen criteria (A0 → I1 → I2 → I3 →
   I4 → I5 → I6 → I7 → X1 → X2 → X3), in predetermined position order, **without the running corpus
   count being displayed or consulted**.
2. **The position 7778 / 10200 identity inconsistency.** Resolve identity and publication-route
   evidence first, at the **canonical-work level**; do not choose between the two prior outcomes.
   If they are the same underlying work they cannot hold different A0 states. Establish A0 once for
   the work, then apply X3 so that only the canonical retained representation can enter the corpus.
   This may change an exclusion reason without changing N.
3. **B-459 and B-1586 — focused I4 evidence adjudication.** They are **not** removed merely because
   the ATRS "System architecture" field is blank or withheld. The frozen I4 is **artifact-wide**: a
   diagram **OR** a structured component/flow description naming **≥ 4 distinct components or
   participants AND the interactions among them**. Adjudicate each against that literal rule over
   the whole record. If the rest of the record supplies the required structured flow, I4 passes and
   the inclusion stands. If it does not, the artifact is removed.

## What this amendment does NOT do

- It does **not** rerun or regenerate the 82-item audit, and does **not** draw a second validation
  sample. Re-checking until the number improves is precisely the failure mode to avoid. A-15/A-16 is
  reported **once**, exactly as run, and the disposition of each case affected by A-17 is reported
  **separately**.
- It does **not** revisit the other 22 capture failures, the EC-6 removals, the EC-7 adjudications,
  or any decision outside the three scoped items.
- It does **not** treat the audit as superseded. The audit is valuable **because** it detected these
  defects in Freeze v1, and it is retained as run.

## Freeze handling

- **Freeze v1 is preserved unmodified** as `records/CORPUS_FROZEN_v1_pre-audit.json`. It is never
  overwritten and never deleted.
- On completion, `records/CORPUS_FROZEN.json` becomes **Freeze v2 — final corrected corpus**.
- **No further reopening** absent another similarly demonstrable validity defect, established
  independently and recorded with the same advance scoping.

## Chronology to report in the manuscript

> pre-audit corpus freeze → independent blinded consistency audit → audit-detected defects →
> prospectively bounded corrective amendment → final corpus freeze → R1–R5 analysis.

This is stronger than presenting the first freeze as having been correct, and it is the sequence the
record actually shows.

## Standing constraint carried forward

A-15 and A-16 bar the audit from retroactively changing screening decisions. **A-17 is that separate
documented adjudication**, and it is bounded to the three items above. Every other disagreement the
audit recorded remains a documented disagreement and is not acted on.
