# Amendment A-16 — A-15's human-validation implementation withdrawn; the frozen sample is retained for an independent model-based consistency audit

**Recorded 10 September 2026, on the author's direction.** This is a **protocol deviation recorded as
an amendment**, not a clarification: A-15 was prospectively specified as *human* validation, and that
implementation is withdrawn.

## What changes

**A-15's sample, seed, script and key are untouched.** What changes is who performs the re-screen and
what the result may be called.

| | before (A-15) | after (A-16) |
|---|---|---|
| sample | 82 decisions, seed 20260906 | **unchanged — not regenerated** |
| generator | `human-validation/draw_validation_sample.py`, SHA-256 `b9e1365a…` | **unchanged** |
| key | `validation_key.json`, sealed | **unchanged, still sealed** |
| re-screener | a human rater | **independent model instances with no access to the original decisions** |
| claim | human validation | **screening-consistency audit** |

## Why this is defensible here, and where it is weaker

**Defensible because:** the study's object is *public artifacts*, not human judgment. The protocol
already fixes the substantive criteria and their sequential application, and requires the first
failing criterion to be recorded. A re-screen tests whether that procedure reproduces, which is a
property of the procedure rather than of a rater.

**Weaker because:** an AI system auditing AI-assisted screening is a weaker independent check than a
human reviewer, and a reviewer may fairly say so. The reporting language is therefore constrained
below.

**Why the study's author does not perform it.** The author conducted the original screening, so an
author re-screen would be an intra-rater check contaminated by memory of the original decisions. An
instance with no access to those decisions is the cleaner independent check available, even though
it is not human.

## Why this cannot improve the result

- The corpus was **already frozen at N = 28** before this amendment.
- The 82-item sample was **already drawn** under the frozen procedure, and is **not regenerated**.
- **No judgment has been compared with the key**; the key remains sealed until all 82 are recorded.
- Per A-15, the audit **does not retroactively change any screening decision**. Changing one would
  require a separate documented adjudication amendment.
- Therefore the amendment **cannot alter corpus membership**, and the sample was not reselected to
  obtain a better agreement figure.

## Reporting language — binding

**Permitted:**

> To assess screening consistency, a pre-specified stratified sample of 82 screening decisions was
> independently re-screened by separate model instances without access to the original decisions or
> the validation key. Agreement is reported as a consistency audit and is not interpreted as human
> validation or inter-rater reliability.

**Forbidden:** "human validation", "validated screening", "inter-rater reliability", "human–AI
agreement", or any phrasing implying a human rater participated.

## Execution requirements

1. Re-screeners receive **only** item id, stratum, title, link and the A0 evidence string — the
   columns of the frozen instrument — plus the criteria text.
2. They are **forbidden** from reading the screening logs, `corpus/`, `retrieval-staging/`,
   `validation_key.json`, `RESUME.md` or any record under `records/`.
3. They apply A0 (Stratum A only) → I1 → I2 → I3 → I4 → I5 → I6 → I7 → X1 → X2 → X3 in order and
   stop at the first failure.
4. They record `AI_DECISION`, `AI_FIRST_FAILING`, `CONFIDENCE` and the evidence relied on.
5. The key is opened **only** after all 82 are recorded, and then: decision agreement,
   first-failing-criterion agreement, a confusion matrix, stratum-level results, and an analysis of
   **every** disagreement.

## Known limitation, recorded in advance

Many of these artifacts cannot be retrieved from this execution environment (37 Stratum A positions
are recorded `S6.5-CAPTURE-FAILURE`, and publisher bot-blocking is documented throughout). The
auditors will therefore judge a substantial share of items on **title and abstract metadata**, which
is the same evidence base the original screening used for metadata-based decisions but **not** for
artifact-based ones. Agreement must be reported **split by the original decision's `ec1_audit` class**
(metadata-based versus artifact-based), because the two are not comparably evidenced.

## Blinding defect inherited from the frozen instrument, recorded not patched

`HUMAN_SCREENING_CHECK.xlsx`'s instructions sheet says: *"Open the link (or the captured artifact
under `corpus/` if the item is an inclusion)"* — which would tell a re-screener consulting `corpus/`
which items are inclusions. The instrument is frozen and is **not amended**; instead, execution
requirement 2 forbids reading `corpus/` at all, which closes the leak operationally. Reported as a
limitation of the check.
