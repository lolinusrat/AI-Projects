# Second-Rater Protocol — fixed before the ratings are compared

Companion to `second-rater-pack.md`. This file fixes the sampling, the
comparison and the reporting **before** the second rater's answers are seen, so
that the analysis cannot be shaped by the result. It also holds the original
ratings, which must not be shown to the rater beforehand.

Scope discipline: **one rater, sixteen cells, one sitting.** If a suitable rater
is not available, the exercise is dropped and the paper is submitted with its
existing single-rater disclosure. This is a methodological reliability check on
documentary coding, not an evaluation of the proposed architecture.

## 1 What is being measured, and what is not

**Measured:** whether a second person, applying the same predefined rubrics to
the same public documents, assigns the same codes.

**Not measured:** whether the architecture is any good; whether the requirement
set is complete; whether the domains are the right ones. The rater is never
asked and never reports an opinion on those.

**A limitation to state in the write-up.** The rater is given the same source
pages the original coding used. Agreement therefore measures reliability of
*rubric application*, not of *evidence search*: a source both raters missed stays
missed. Retrieval is not replicated, and the write-up must say so.

## 2 Sampling frame

Sixteen of seventy-six cells (21%): eight of forty vendor ratings, eight of
thirty-six documentary ratings. Purposively stratified, not random, to load the
sample with the cells most likely to disagree.

**Part A, vendor cells** — selected to include:

| Reason for inclusion | Cells |
|:---|:---|
| The two ratings whose calibration the artifact flagged as non-comparable | A1, A2 |
| A `●` the artifact itself records as marginal | A3 |
| Both sides of the cost-placement observation (routing input vs observability) | A4, A5 |
| The domain with the largest revision from the unverified baseline | A6 |
| The two cells resting on title-level provenance, where the page may not render | A7, A8 |
| Rating mix | five `●`, three `◐` |

**Part B, documentary cells** — selected to include:

| Reason for inclusion | Cells |
|:---|:---|
| All three rubric levels | `●` B2, B4, B6 · `◐` B1, B8 · `○` B3, B5 |
| EAIOF, whose corroboration weakens the paper's novelty claim | B6, B7 |
| IBM's alternative assurance decomposition, the strongest counter-evidence | B4, B5 |
| P5, the proposition with the weakest architectural support | B2, B7 |
| P4, where sources agree on the obligation but not the placement | B1, B3 |

No cell was chosen because it looked easy. The purposive sample deliberately
over-represents contested and lower-confidence cells and is therefore **not
intended to estimate agreement across all seventy-six assessments**; the
write-up must say that rather than implying a random sample. It is reasonable to
expect agreement here to run below whatever a random sample would show, but that
expectation is not established by the design and must not be reported as though
it were.

## 3 Sealed originals

**Do not show this section to the rater.**

| # | Original | | # | Original |
|:--|:--|:--|:--|:--|
| A1 | ◐ | | B1 | ◐ |
| A2 | ◐ | | B2 | ● |
| A3 | ● | | B3 | ○ |
| A4 | ● | | B4 | ● |
| A5 | ● | | B5 | ○ |
| A6 | ● | | B6 | ● |
| A7 | ● | | B7 | ◐ |
| A8 | ◐ | | B8 | ◐ |

## 4 Comparison

1. Transcribe the rater's sixteen codes before looking at §3.
2. Compute **raw percentage agreement**, overall and for Part A and Part B
   separately. This is the headline number.
3. Compute Cohen's κ **only as a secondary figure**, and report it with the
   caveat that n = 16 with skewed marginals makes it unstable — at this size a
   single cell moves κ substantially. If the marginals are degenerate (one code
   dominating a part), report percentage agreement alone and say why.
4. Report **exact counts**, never percentages alone: "13 of 16" beats "81%".
5. Report disagreements individually, by cell, with both codes.

## 5 Handling disagreement

In this order, and recorded as it happens:

1. **Record** the disagreement before discussing it.
2. Both raters **re-read the cited evidence** for that cell.
3. If the original rating is wrong under the rubric as written, **change it** —
   and propagate: the register, the manuscript table, the summary counts and any
   sentence that quotes those counts. `verify_artifact_consistency.py` must pass
   afterwards.
4. If the rubric is genuinely ambiguous for that cell, **keep both readings**,
   record the ambiguity as a finding, and leave the original rating in place with
   a note. An ambiguous rubric is a result worth reporting.
5. If the rater simply read the evidence differently and neither reading is
   wrong, **keep the original and report the disagreement**.

**Prohibited:** changing any rating for the purpose of raising agreement.
Changing three cells to reach 16/16 would destroy the value of the exercise. A
result of 12 of 16 with four honestly reported disagreements is stronger evidence
of a disciplined process than a suspicious 16 of 16.

## 6 Reporting

If the exercise is completed, the manuscript replaces its bare single-rater
disclosure with something like:

> An independent second rater re-coded a stratified sample of 16 of the 76
> assessments — 8 of the 40 vendor ratings and 8 of the 36 documentary ratings —
> using the predefined rubrics and the same source documents, without access to
> the original ratings. Agreement was N of 16. The purposive sample deliberately
> over-represented contested and lower-confidence cells and was not intended to
> estimate agreement across all 76 assessments. The M disagreements are reported
> per cell in the artifact, together with what was changed and what was not.

The artifact gains a `second-rater-results.md` with all sixteen paired codes, the
rater's locators and reasons, the disagreement log and the resolutions. The
README indexes it and the audit script gains a check that the paired codes match
whatever the manuscript reports.

If the exercise is **not** completed, nothing changes: no partial result is
reported, no reference to an abandoned attempt appears, and the existing
single-rater disclosure stands as written.

## 7 The rater's position

- They re-code public documents. They are not asked to evaluate the architecture
  and no opinion of theirs about it is collected or reported.
- The evidence in the paper remains the public documents; their contribution is
  methodological replication of the coding.
- Their role, its scope and its limits are described in the paper and the
  artifact, in the terms used in §6.
- Acknowledgment or co-authorship is settled with them **before** submission,
  under the venue's norms and the author guidelines.
- Whether this needs a review or determination is a question for the relevant
  institution, not one to be assumed away. It is asked and answered before the
  rater starts, not after — a determination obtained after coding cannot cover
  coding already done.
