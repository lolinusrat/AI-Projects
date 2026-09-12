# Execution defect ED-2 — §11 (locus matrix and coherence classification) was not executed at coding

**Recorded 11 September 2026**, at the start of §18 step 11, on discovering that the step-11
analysis plan requires inputs that step 8 never produced. **Detected from the protocol, not from a
result.** No frozen score is changed by this record.

## What the protocol requires

§18 step 8: "**Code per §10–§12**, in randomised order, evidence trail per §13.1." §11 is inside
that range and has two parts:

- **§11.1 Locus matrix.** "For every criterion scoring **1 or 2**, record **every locus** in which
  its supporting evidence was found" — L1 architecture view, L2 data/interface spec, L3
  security/policy, L4 governance/risk, L5 business/process, L6 audit/operations — "Record locus
  **and** the specific document/section, so the matrix is auditable."
- **§11.2 Coherence classification.** One classification per artifact — Absent/insufficient,
  Integrated, Linked, Fragmented — applied by ordered rules.

§13.1 likewise specifies one published row per artifact per criterion carrying `locus/loci`.

§14 then requires, as numbered reporting items:

- **item 4**, coherence classification distribution — "**Headline for RQ3**";
- **item 5**, the locus matrix — "**This is the quantitative form of the paper's central claim that
  these concerns live in different places.**"

§11.2 adds: "**This classification is the direct test of the paper's thesis.**"

## What actually happened

`coding/CODING_SHEET.json` carries `artifact_id`, `stratum`, `coded`, `boundary`,
`focal_decision_path`, `scores` (with `score`, `evidence`, `must_be_inferred`, `negative_search`,
`note`), `notes` and `RCS`. **There is no locus field and no coherence classification, for any
artifact.** Nothing elsewhere in the study directory records them either.

So §11 was skipped in its entirety during step 8, and the omission survived the coding freeze
(§18 step 9) undetected, because the freeze checked the scores it was freezing rather than the whole
of what step 8 was supposed to produce.

## Why it matters

Two of §14's ten reporting items cannot be produced at all, and they are the two the protocol
singles out as the direct test of the thesis and the headline for RQ3. **§18 step 11 is blocked
until §11 is executed.**

## Remedy, and its honest cost

§11 is executed now, under these constraints, recorded before doing it:

1. **No score changes.** The coding freeze stands. Assigning a locus is not rescoring, and any
   temptation to adjust a score to match a locus is refused; if a conflict appears it is recorded
   as a discrepancy, exactly as §11a.2 requires for reconstruction.
2. **Loci are derived from the FROZEN evidence text**, which already names the document and section
   for every judgment. The assignment is therefore auditable against material that was fixed before
   the assignment was made, and a reader can check every one.
3. **§11.2 rules 3 and 4 require re-reading sources** for explicit cross-references, because the
   frozen evidence was not collected with that question in mind. This is new evidence gathering
   after the freeze. It is permitted — it changes no score — and it is **flagged here as the part of
   this remedy that is genuinely weaker than doing it at coding time.**

**The residual cost, stated plainly.** §11 executed after the scores are known is not equivalent to
§11 executed during coding. The coder now knows every score, knows the stratum pattern, and knows
what the reconstruction sub-study found. Locus assignment is largely constrained by frozen evidence
text, but coherence classification under rules 2–4 involves judgment exercised with the result in
view. **§16 must report ED-2 alongside ED-1**, and must state that the coherence distribution — the
direct test of the thesis — was produced under this condition.

## Relationship to ED-1

ED-1 (coding order not randomised across strata) and ED-2 are independent defects with a common
cause worth stating: **step 8 was executed as "apply §10" rather than as "execute §10–§12 under
§13"**, so the parts of step 8 that were not the rubric itself were not carried out. Both are
reported in §16. Neither is repairable by redoing the coding.

## Status

- Scores: **frozen unchanged**, `records/CODING_FROZEN.json`.
- Corpus: unaffected. Rubric: unaffected. Reconstruction sub-study: unaffected — completed before
  this defect was found and independent of §11.
- §11 output: `records/LOCUS_AND_COHERENCE.json`, with this defect recorded in it.
