# Paper 5 — authoritative results (frozen 10 Sep 2026)

**Numbers change from here only on discovery of an actual error.**

| provenance | |
|---|---|
| protocol | `62ec91d` (§1-9 + Appendices A-B frozen), 15 amendments in §11 |
| Phase 1 sample | `5c8f59b` · Phase 2 sample `0398fde` |
| dataset lock | `792304e0a514a3bf0d1f09ddd30201f9cfa81b500be6efb763c396c54d3483df` |
| gate decision | `9229490` |
| classifier prompt | `annotation/classifier/prompt.FROZEN.txt` (hashed pre-run) |

## Headline

| | value |
|---|---|
| repositories | 18 (4 languages x 3 project kinds) |
| observation window | 2025-08-01 .. 2026-07-31 |
| PRs mined | 24,024 of 24,049 (99.90%) |
| conformance audit | PASS — 0 duplicates, 0 out-of-window, 0 unresolved roots, 1.27% truncation |
| bot-authored, excluded | 4,870 |
| **population** (non-bot, source-changing) | **15,561** |
| **selected by SWE-bench attribute criteria** | **1,436 (9.2%)** |

## Primary characteristics

| | population | selected | effect | 90% CI (repo-cluster) | half-width | SESOI | gate |
|---|---|---|---|---|---|---|---|
| **P1** components spanned | 1.30 | 1.34 | SMD **+0.05** | [−0.058, +0.215] | 0.136 | 0.20 | PASS |
| **P2** net_loc log1p abs | 3.67 | 4.79 | SMD **+0.54** | [+0.405, +0.655] | 0.125 | 0.20 | PASS |
| **P3** bugfix risk ratio | — | — | RR **1.41–1.52** | [1.307, 1.776] bounded | 0.235 | 0.25 | PASS |

P1 met the precision criterion but **not** the equivalence criterion (upper
bound 0.215 marginally exceeds ±0.20) and must not be reported as "no shift".
P2 and P3 intervals lie entirely beyond zero/1.0 **and** beyond their SESOIs.
P3's conclusion holds under both imputations of the 137 ambiguous items.

## P3 classification quality

| | |
|---|---|
| items | 763, 34 non-empty strata |
| classifiers | qwen2.5-coder:14b-instruct, llama3.1:8b — temperature 0, one pass |
| input | de-identified: 400-char text + file paths only |
| inter-model agreement | 8-way raw 0.805, kappa **0.721**; binary bugfix 0.894 |
| pilot kappa (disjoint, 25 items) | 0.73 |
| measurement failures | 12 (1.6%), coverage 98.4% |
| ambiguous | 137 (18.0%), bounded not adjudicated |
| **`unclear` returned** | **0 of 763 — stated limitation** |
| human anchor (R''5) | **OUTSTANDING** |

## Selection mechanism (E3)

Criterion **A2** (PR must close a GitHub issue) and **A4** (problem statement,
derived from the linked issue) are the binding constraints. Three repositories
show it starkly:

| repo | population | selected | A2 fails | issues enabled? |
|---|---|---|---|---|
| hibernate/hibernate-orm | 1,747 | **0** | 1,746 (100%) | **no** — tracked in JIRA (`HHH-…` keys in PR titles) |
| HumanSignal/label-studio | 669 | **0** | 667 (100%) | yes |
| BabylonJS/Babylon.js | 1,430 | 10 | 1,416 (99%) | yes |

The mechanism is **not** simply "projects using an external tracker are
excluded". A2 detects one specific convention — GitHub closing-keyword
references — so projects that record specifications elsewhere, or link them in
prose, are excluded **whether or not they use GitHub Issues at all**. The
criterion measures a linking convention, not the existence of a specification.

## Per-repository

| repo | language | kind | mined | population | selected | rate |
|---|---|---|---|---|---|---|
| BabylonJS/Babylon.js | TypeScript | library/framework | 1,582 | 1,430 | 10 | 0.7% |
| HumanSignal/label-studio | TypeScript | library/framework | 1,125 | 669 | 0 | 0.0% |
| ManimCommunity/manim | Python | library/framework | 200 | 133 | 12 | 9.0% |
| TanStack/query | TypeScript | application/service | 890 | 243 | 51 | 21.0% |
| apache/superset | Python | application/service | 4,524 | 2,504 | 326 | 13.0% |
| backstage/backstage | TypeScript | application/service | 2,653 | 1,452 | 88 | 6.1% |
| bytedance/deer-flow | Python | library/framework | 1,522 | 1,324 | 455 | 34.4% |
| crowdsecurity/crowdsec | Go | library/framework | 497 | 320 | 7 | 2.2% |
| enso-org/enso | Java | developer tooling | 805 | 743 | 139 | 18.7% |
| gocd/gocd | Java | developer tooling | 603 | 66 | 8 | 12.1% |
| graphql-java/graphql-java | Java | library/framework | 222 | 99 | 13 | 13.1% |
| hibernate/hibernate-orm | Java | application/service | 2,004 | 1,747 | 0 | 0.0% |
| jesseduffield/lazygit | Go | developer tooling | 347 | 253 | 44 | 17.4% |
| juicedata/juicefs | Go | library/framework | 591 | 438 | 42 | 9.6% |
| kubernetes/minikube | Go | application/service | 953 | 634 | 31 | 4.9% |
| nrwl/nx | TypeScript | developer tooling | 2,646 | 2,211 | 52 | 2.4% |
| soxoj/maigret | Python | developer tooling | 432 | 151 | 13 | 8.6% |
| trinodb/trino | Java | application/service | 2,428 | 1,144 | 145 | 12.7% |
| **TOTAL** | | | **24,024** | **15,561** | **1,436** | **9.2%** |

Selection rate ranges from **0.0%** (hibernate, label-studio) to **34.4%**
(deer-flow) — a spread that is itself part of the finding.
