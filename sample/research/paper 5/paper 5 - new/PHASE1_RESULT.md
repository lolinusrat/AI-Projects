# Paper 5 — Phase 1 feasibility result (9 Sep 2026)

Protocol frozen `62ec91d`; sample frozen `5c8f59b`; dataset locked
`b37d96daf1c615ccf4a392b86fc86020464ac8ae212f80f93049dca213938051`.

## Data construction

| | |
|---|---|
| repositories | 10 |
| PRs mined | **14,425** of 14,443 manifest population (**99.88%**) |
| paging-boundary loss | 18 PRs (0.12%) |
| file-list truncation | 186 (1.3%) — §6 coverage requirement (>=90%) met |
| bot-authored, excluded | 2,854 |
| **population** (non-bot, >=1 component under Rule K) | **9,557** |
| **selected by A-attr** (all five criteria) | **545 (5.7%)** |

Rule K1 source roots resolved once per repository from the default-branch tree
at window end: `manim` and `maigret` via step 4 (declared name), `juicefs` and
`minikube` via step 3 (`pkg/`), the remaining six via step 5 (repository root).

## Primary characteristics

| | population | selected | SMD | 90% CI (repo-cluster) | half-width | gate 0.20 |
|---|---|---|---|---|---|---|
| **P1** components spanned | 1.25 | 1.24 | −0.01 | [−0.124, +0.372] | **0.248** | **FAIL** |
| **P2** net_loc log1p abs | 3.56 | 4.57 | +0.47 | [+0.336, +0.661] | **0.163** | **PASS** |
| **P3** bugfix risk ratio | — | — | — | — | — | **pending Rule R annotation** |

P1's point estimate is near zero but its interval spans −0.12 to +0.37, so
neither a meaningful shift nor equivalence can be declared. That is
insufficient precision, which is what the gate exists to detect.

## Verdict: CONDITIONAL

Empirical bootstrap of the P1 half-width against cluster count:

| repos | 10 | 12 | 14 | **16** | 18 | 20 | 24 | 30 |
|---|---|---|---|---|---|---|---|---|
| half-width | 0.244 | 0.224 | 0.212 | **0.195** | 0.181 | 0.175 | 0.147 | 0.125 |

The 1/sqrt(k) projection agrees (~15). **Proceed to Phase 2 at 18
repositories** — 16 clears the gate at 0.195 but sits on the boundary, so 18
buys margin at 0.181 and stays well inside the 30-repo ceiling. NO-GO is not
triggered: the requirement is neither >40 repositories nor a coverage failure.

The formal GO decision remains open until P3 is computed, per §9.

## Mechanism finding for E3: criteria can exclude a repository entirely

`hibernate/hibernate-orm` selected **0 of 2,004** PRs. Verified as a genuine
property of the criterion, not a mining defect:

- the repository has **GitHub Issues disabled** (`hasIssuesEnabled=false`);
- it tracks work in JIRA, with keys in PR titles (`HHH-20855 Fix SQL Server
  temporal rounding...`);
- so `closingIssuesReferences` is empty for **2,003 of 2,004** PRs;
- **A2** (linked issue) therefore fails universally, and **A4** (problem
  statement, derived from linked issues) fails by construction with it.

Selector A structurally excludes every repository that tracks issues outside
GitHub, irrespective of how well specified its work is — hibernate's
specifications exist, in JIRA. This is exactly the incidental exclusion §1.2
asks about, and unlike the discarded Rich example it is a property of the
benchmark criterion rather than of our instrument.

Consequences for Phase 2:

1. **Do not exclude such repositories.** Removing them would reproduce the
   curation the study exists to measure.
2. Record `has_issues_enabled` and external-tracker usage as covariates.
3. The analysis must handle **zero-selection clusters** explicitly: a per-repo
   selected-vs-population contrast is undefined for them, and they inflate
   between-cluster variance, which is part of why P1 missed its gate.

## Per-repository selected counts

| repo | population | selected |
|---|---|---|
| apache/superset | — | 326 |
| nrwl/nx | — | 52 |
| TanStack/query | — | 51 |
| juicedata/juicefs | — | 42 |
| kubernetes/minikube | — | 31 |
| soxoj/maigret | — | 13 |
| ManimCommunity/manim | — | 12 |
| BabylonJS/Babylon.js | — | 10 |
| gocd/gocd | — | 8 |
| hibernate/hibernate-orm | — | **0** |

Six repositories yield fewer than 20 selected PRs. Phase 2's added
repositories should be drawn with this in mind, though the draw stays random
under the frozen frame.
