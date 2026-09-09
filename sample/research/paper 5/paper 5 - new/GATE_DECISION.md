# Paper 5 — frozen §9 gate decision (10 Sep 2026)

Protocol `62ec91d` · dataset lock `792304e0a514a3bf0d1f09ddd30201f9cfa81b500be6efb763c396c54d3483df`
18 repositories · 24,024 PRs · population 15,561 · selected by A-attr 1,436 (9.2%)

## Verdict: **GO**

All three preregistered primary characteristics clear the precision gate under
the confirmatory selector A-attr, with measurement coverage above the §6
threshold.

| | effect | 90% CI (repo-cluster) | half-width | SESOI | gate |
|---|---|---|---|---|---|
| **P1** components spanned | SMD +0.05 | [−0.058, +0.215] | 0.136 | 0.20 | **PASS** |
| **P2** net_loc log1p abs | SMD +0.54 | [+0.405, +0.655] | 0.125 | 0.20 | **PASS** |
| **P3** bugfix risk ratio | RR 1.41–1.52 | [1.307, 1.776] bounded | 0.235 | 0.25 | **PASS** |

## What each result licenses

**P1 — precise, near-null, equivalence not established.** Component breadth
shows little estimated difference between the population and benchmark-selected
PRs. The estimate met the prespecified precision criterion but **not** the
stricter equivalence criterion, because the interval's upper bound (0.215)
marginally exceeds ±0.20. It must not be reported as "no shift".

**P2 — meaningful shift.** The interval lies entirely above zero and above the
SESOI: PRs selected by SWE-bench's attribute criteria are **substantially
larger** than the population they are drawn from.

**P3 — meaningful shift.** The bounded interval [1.307, 1.776] lies entirely
above 1.25 under **both** imputations of the 137 ambiguous items, so selected
PRs are roughly **1.4–1.5× more likely to be bugfixes**. The conclusion does not
depend on how ambiguity is resolved, which is the strongest form this estimate
could take.

## P3 measurement quality (Rule R″)

| | |
|---|---|
| items | 763 across 34 non-empty cells |
| classifiers | qwen2.5-coder:14b-instruct and llama3.1:8b, temperature 0, one pass |
| input | de-identified: 400-char text + file paths only — no repo, no PR number |
| prompt | frozen and hashed before the run, calibrated only on the disjoint 25-item pilot |
| inter-model agreement | 8-way raw 0.805, **kappa 0.721**; binary bugfix 0.894 |
| pilot kappa | 0.73 — full-run agreement is stable against calibration |
| measurement failures | 12 (1.6%) — coverage 98.4%, §6 threshold met |
| ambiguous (models disagree) | 137 (18.0%), carried as a bounded interval, never adjudicated |

**Stated limitation.** Both classifiers returned **zero `unclear`** labels across
763 items, where the category exists precisely for insufficient evidence. Models
under-report uncertainty relative to humans, so P3's uncertainty is plausibly
understated. The prompt was **not** tuned to induce `unclear`, since adjusting it
after observing behaviour would forfeit the pre-commitment. Reported as-is.

**Outstanding validation.** R″5 requires a human anchor: one person rating the
25-item pilot under `RATER_INSTRUCTIONS.md` (~15 minutes). Two local models
agreeing with each other is weaker evidence than two models agreeing with a
person. Until that is done, P3 rests on inter-model agreement alone.

## The claim the study can now support

> A defined population of 15,561 merged, source-changing pull requests across 18
> repositories, passed through SWE-bench's attribute criteria, yields 1,436
> selected tasks (9.2%) that differ systematically from their source population:
> substantially larger, and materially more likely to be bug fixes, with
> component breadth close to unchanged.

Plus the mechanism: `hibernate/hibernate-orm` contributes **0 of 2,004** PRs
because its issues live in JIRA, so criterion A2 fails universally.
