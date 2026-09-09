# Reasoning Viewpoint v2 — change set and decision

Three expressiveness gaps were recorded during Stage A construction. This is the decision on
what to do with them and, more importantly, **when**.

---

## 1. The recommendation

**Do not change v1 in the manuscript's Tables 2 and 3. Present v2 as a revision the evaluation
produced, clearly labelled as not itself evaluated.**

The reason is simple and would otherwise be a reviewer's first objection: **the raters score
views built to v1.** If the paper presents v2 as the artifact, the evidence no longer describes
the thing on the page, and the frozen-artifact claim collapses. Evidence must match the artifact
it is evidence about.

This is the ordinary design-science shape — build, evaluate, refine — and it makes a better
paper than the alternative. "We applied the viewpoint to three contrasting domains, it needed no
new elements or relations, and it exposed three specific expressiveness gaps, which v2 addresses"
is a stronger and more credible story than "we applied it and it was fine." A framework that
survives evaluation completely unchanged invites the suspicion that the evaluation could not
have failed.

**Sequence:** score against v1 → report v1's results → present v2 as the implied revision →
state plainly that v2 is unevaluated and that evaluating it is further work.

---

## 2. The change set

| # | Change | Evidence | Status |
|---|---|---|---|
| **V2-1** | `Contribution.producerVersion` — the version of the producing participant as at production | C2, C3, C4, each independently | **Accept** |
| **V2-2** | `ContainmentBoundary.timing` ∈ {`pre-commit`, `post-commit-reversal`}, with the element definition relaxed to "a control governing whether specified contributions may affect consequential state, **or may continue to**" | C4 | **Accept** |
| **V2-3** | `epistemicStatus` gains `preference` | C3 | **Accept, with the caveat below** |

### V2-1 — producer version

Three independent occurrences: the quarterly-retrained fraud model in C2, the revised
deterioration risk service in C3, the weekly-relearned anomaly baseline and the versioned
diagnostic assistant in C4. In every case the version had to be appended informally to
`validAt`, which records *when* a contribution was valid, not *under what* it was produced.
`Participant.identity` cannot carry it either — it is defined as identity *across* substitution,
deliberately the opposite property.

It also strengthens R5: reconstructing a decision as it stood requires knowing which model
produced the estimate, not only when. And it makes the paper's own "treat model substitution as
an architectural change" recommendation checkable in a view rather than only assertable in prose.

No structural consequence — a property on an existing element.

### V2-2 — containment timing

C4's post-apply health verification with automatic reversal is unambiguously the control that
stops a bad inference causing lasting harm, and it does not fit a definition built around
passing a control *before* consequential state changes. The pre-emptive model was learned from
lending, where the state change is a payment and reversal is not a design option.

This is the most interesting of the three because it is **definitional rather than incidental**:
v1 did not merely lack a field, it asserted something about containment that is false in
reversible domains. Single case, but the sampling frame chose decision reversibility precisely
because it might change the answer, and it did.

Preferred over adding a `revertedBy` relation: a property leaves the graph shape and the nine
relations alone.

### V2-3 — `preference`

C3's patient refusal determines the outcome but is not a claim about the world, and all six v1
values assert *that something is the case*. `judgment` was used and fits badly, since the
metamodel ties judgment to an accountable participant and the patient is accountable for
nothing.

**Caveat, and it should be stated in the paper.** This rests on one case, and there is a real
argument that `preference` belongs to a *requirements* or *stakeholder* viewpoint rather than a
reasoning one — that what a participant wants is an input to reasoning rather than a step in it.
The counter-argument is that a refusal here does not merely inform the outcome, it settles it,
and anything that settles an outcome must be representable. Accept on that basis, and flag the
disagreement rather than paper over it. If a reviewer pushes back, this is the change to concede.

---

## 3. What is deliberately not changed

**Retention limits on R5** (`C4-findings.md` §1.4). In C4 the diagnostic trace is held 90 days
and the change record seven years, so the authority path outlives the evidential path, and a
view satisfying R5 today may fail it next quarter with no architectural change. Real, and not
addressed: retention is a deployment concern, and representing it would pull the viewpoint toward
describing operations, which the anti-scope explicitly rules out. Reported as a limitation of R5
as written.

**Combination semantics** (`C2-findings.md` §1.2). `contributesTo` cannot distinguish a
necessary condition from a contributing factor, which matters because R3b presupposes knowing
what *determines* an outcome. Not changed: combination logic is execution, and the viewpoint
deliberately does not describe execution. Have the answer ready; a reviewer may press.

**Nothing structural.** No new element, no new relation, across three contrasting domains. That
is the RQ1 result and it should not be diluted by opportunistic additions.

---

## 4. Timing

**v2 is not opened until scoring is complete.** Opening it now would mean the raters scored
views built to a superseded specification, which is the same error as changing the rubric
mid-study. v1 stays frozen through scoring; v2 is applied afterwards, in one deliberate revision,
and the manuscript presents it as the evaluation's output rather than its subject.
