# Evaluation section — skeleton for the manuscript

**Not in the manuscript.** This fixes the shape before numbers exist, so that the section is not
designed around whatever the results turn out to be. Results slots are empty by design.

Placement: a new section after "What Architects Can Do Now" and before the closing section,
which is retitled and rewritten to report what the evidence showed.

---

## Draft structure

### Heading: `Evaluating the Viewpoint`

**¶1 — What was done and why this design.** Three contrasting systems, described twice each:
once as a competent conventional architecture, once as a reasoning view, both from the same
neutral specification. Two independent architects scored all six descriptions against R1–R5
without being told what the study was testing. State immediately that lending was the
*development* case and is excluded from the generality claim — a reviewer will look for this,
and volunteering it is worth more than being asked.

**¶2 — What is and is not being claimed.** The short version of protocol §2, and it must be in
the paper rather than only in the protocol: a reasoning view scores well on criteria derived
from the reasoning viewpoint, and that is arithmetic, not evidence. The empirical questions are
whether the metamodel survives domains it was not built on, and how much of R1–R5 conventional
architecture descriptions already make explicit. One honest paragraph here buys more credibility
than any result in the section.

**Table 4 — Applicability across cases.** Elements used, relations used, new elements required,
new relations required, expressiveness gaps recorded. *(RQ1. This is the primary result.)*

**¶3 — Applicability.** `[RESULT]` — whether six elements and nine relations sufficed across
claims, clinical, and network. Name the three expressiveness gaps plainly, including the one
that is definitional rather than incidental. A framework that survives evaluation entirely
unchanged invites the suspicion that the evaluation could not have failed; the gaps are an asset
here, not a concession.

**Table 5 — Coverage scores.** Six rows, R1–R5 plus total, both raters' scores with the range.
*(RQ2.)*

**¶4 — Coverage.** `[RESULT]` — the per-criterion profile first and the totals second, because
the profile is the finding. If the pattern in the provisional scoring holds, this is where the
paper says which criteria conventional descriptions already cover and which they do not, and
that the ones they do not are the same in every domain.

**¶5 — Agreement.** `[RESULT]` — weighted κ with a confidence interval, and percentage agreement
alongside, since κ is unstable with skewed marginals. If agreement is poor, say so and say what
it means: that the construct needs sharpening before the comparison means much. That is a
publishable finding, not a failed study.

**¶6 — Threats to validity.** Four sentences, not four paragraphs. Constructed illustrative
cases rather than real organisational architectures; criteria derived from the viewpoint being
tested; two raters and three cases, so descriptive statistics only; and the author constructed
both representations, mitigated by an external method, independent competence review, frozen
construction order, and a protocol frozen before any case was built. **Include the deviation
(D-1)** — provisional scoring ran ahead of construction — because disclosing it costs a sentence
and finding it undisclosed would cost the paper.

**¶7 — What the evidence supports.** `[RESULT]` — stated narrowly. Then the revision the
evaluation produced (v2), labelled as not itself evaluated.

### Closing section, rewritten

Retitle from "What Is Proposed, and What Remains Open". Replace "What remains is empirical
evaluation" with what the evaluation showed, what it did not, and the practitioner study as the
next step rather than as a promise already kept.

---

## Length — the part that needs deciding first

This section costs roughly **500–700 words plus two tables at 250 each ≈ 1,000–1,200**, against
a manuscript already **1,246 over** the IEEE Software limit at 7 pages.

Combined overage would be **~2,400 words against a 4,200 limit**. That is not a trimming problem;
it is a different article.

Three options, and the choice should be made before the section is written:

1. **Keep IEEE Software.** Requires cutting roughly 2,400 words — over half the current body.
   Realistically means dropping the six recommendations or the metamodel tables, either of which
   guts what was added to answer the rejection. **Not recommended.**
2. **Move to a full research venue.** ICSA, ECSA, JSS, IEEE Software's longer formats, or TOSEM
   for a substantially extended version. The content is now novelty analysis, a metamodel with
   conformance constraints, and a cross-case evaluation — which is a research paper, not a
   Perspective. **Recommended.**
3. **Split.** A short Perspective making the argument, and a full paper carrying the metamodel
   and evaluation. Two submissions, more work, and the Perspective would face the original
   novelty objection again with less to answer it.

This is the deferred decision recorded in `reasoning-viewpoint-spec.md` §9a, and it is now the
binding one: **the venue determines the section's length budget, so it must be settled before
the section is drafted, not after.**
