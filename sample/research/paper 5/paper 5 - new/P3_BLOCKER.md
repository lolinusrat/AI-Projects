# Paper 5 — P3 is not estimable as specified (9 Sep 2026)

Found while preparing the Rule R annotation package, before any rater effort
was spent and before any P3 value was computed.

## The problem

Rule R derives `change_type` from PR and linked-issue **labels**. Label
coverage is not missing at random — it is confounded with criterion **A2**,
which is part of the selector under study.

| | n | unlabelled |
|---|---|---|
| PRs **with** a linked issue | 1,078 | **3.2%** |
| PRs **without** a linked issue | 8,479 | **43.6%** |
| population overall | 9,557 | 39.1% |
| **selected set (A-attr)** | 545 | **2.4%** |

Selected PRs have linked issues by construction (A2), and linked issues carry
labels. So the selected set is ~98% classifiable while the population is ~61%
classifiable, and the 39% dropped are systematically the PRs that A2 excludes.

Rule R2/R3 computes P3 "over classified PRs only". That would discard the
population exactly where it differs most from the selected set, **biasing P3
toward the null** — an artefact pointing in the direction of "no selection
bias", which is the study's null hypothesis.

Rule R3's bounding sensitivity (impute unclassified all-bugfix, then
all-non-bugfix) is the intended safeguard, but at 39% unclassified those bounds
will be too wide to support any conclusion.

## Per-repository R3 status (Phase 1)

| repo | population | unlabelled | R3 |
|---|---|---|---|
| soxoj/maigret | 151 | 93.4% | NOT ESTIMABLE |
| juicedata/juicefs | 438 | 74.7% | NOT ESTIMABLE |
| nrwl/nx | 2,211 | 71.0% | NOT ESTIMABLE |
| hibernate/hibernate-orm | 1,747 | 61.4% | NOT ESTIMABLE |
| BabylonJS/Babylon.js | 1,430 | 37.3% | NOT ESTIMABLE |
| TanStack/query | 243 | 26.7% | ok |
| ManimCommunity/manim | 133 | 19.5% | ok |
| gocd/gocd | 66 | 1.5% | ok |
| apache/superset | 2,504 | 0.0% | ok |
| kubernetes/minikube | 634 | 0.0% | ok |

**5 of 10 repositories fail R3.** More repositories will not fix this: the
missingness is a property of project labelling practice, not of sample size.

## Options

1. **Declare P3 not estimable.** Report P1/P2, and treat the asymmetry itself
   as an E3 mechanism result — A2 preferentially selects PRs that carry
   labels. Cheapest, and the asymmetry is a genuine finding. But the frozen
   §9 gate requires three characteristics, so this is an amendment.
2. **Amend Rule R to direct hand-labelling** (recommended). Draw a stratified
   random sample of PRs — population and selected — and have two raters assign
   `change_type` from title, body and diff summary, blind to selection. This
   removes the label dependency entirely and so removes the confound. Rater
   effort is comparable to mapping 545 labels.
3. **Replace P3** with a characteristic that is observable for every PR.

## Recommendation

Option 2. It keeps a three-characteristic gate, is unbiased with respect to
A2, and reuses the 100-PR validation sample already required by Rule R4 —
that machinery simply scales up and becomes the primary instrument rather
than a validation check.

**This alters a frozen confirmatory outcome and therefore needs explicit
sign-off before implementation.** No P3 value has been computed, and the
label worksheet is built but unused, so no path is foreclosed.
