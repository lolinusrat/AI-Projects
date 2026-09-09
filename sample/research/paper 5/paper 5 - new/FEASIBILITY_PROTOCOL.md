# Paper 5 — Feasibility protocol (frozen before any mining run)

**Status:** DRAFT, revised after the instrument dry run (see DRY_RUN.md). Freeze by hashing this file and
committing it before the miner is modified. All later deviations go in
§11 Amendment log, never by editing the frozen sections.

**Paper 5.** *From Real Software Changes to Benchmark Tasks: An Empirical
Study of Selection Bias in Coding-Agent Evaluation.*

---

## 1. Research question and estimands (FROZEN)

**RQ.** How does coding-agent benchmark construction change the distribution of
software-engineering work represented in the resulting benchmark?

Attrition *rates* are already published (SWE-Bench++ reports 137,048 candidate
PRs -> 28,513, 20.8%, with Python 41% / Java 27% / C++ 9.5%). This study must
never lead with a yield percentage. The contribution is **which work is
excluded, and by which criterion**.

### 1.1 The three estimands

For each benchmark selector `S` and each characteristic `X`:

- **E1 — Distribution shift.** The difference between `F(X | population)` and
  `F(X | selected by S)`. Reported as a standardised mean difference (continuous
  `X`) or risk ratio (binary `X`), with cluster-bootstrap CIs.
- **E2 — Selection mechanism.** `P(selected by S | X)`, estimated by mixed-effects
  logistic regression with a repository random intercept.
- **E3 — Per-criterion exclusion.** For each individual criterion `c` within `S`:
  the share of the population excluded by `c`, and the characteristics of the
  work `c` excludes.

### 1.2 The circularity rule (important)

Some characteristics are **definitional** for some selectors. SWE-bench requires
a linked issue, so `P(selected | no linked issue) = 0` by construction, and
"selected changes have better specifications" is a tautology, not a finding.

Therefore:

- Characteristics that a selector requires by definition are **mechanism
  variables (E3)**, never primary outcomes (E1) for that selector.
- The sharp question for each criterion is whether its exclusion is
  **incidental** — i.e. whether the work it removes differs systematically on
  characteristics the criterion does not mention.

> Requiring a linked issue removes N% of real merged work; that removed work is
> disproportionately large / cross-cutting / feature-work.

That is a finding. "Selected tasks have issues" is not.

---

## 2. Population (FROZEN)

**Unit of analysis:** one merged pull request.

**Mining is PR-first via the GitHub API. Commit-first mining is prohibited.**
The dry run showed commit-first mining wrongly excluded Textualize/rich entirely
(its PR reference sits on the merge commit, not the source commit) and pollutes
the denominator with automation commits. See DRY_RUN.md Result 2.

**Population:** all merged, source-changing pull requests in the observation
window for each sampled repository.

**Observation window:** 12 months, identical calendar window across all
repositories, ending at least 30 days before mining starts (to allow late
reverts to surface).

**Inclusion:** merged (not just closed); modifies >= 1 file under the
repository's source path(s).

**Exclusion, applied before any selector and counted separately:**
bot-authored (account type Bot, or matching a declared bot list); pure reverts;
merge-commit-only PRs with no own diff; changes touching only docs, CI config,
lockfiles, vendored or generated paths.

**No contamination control is required.** This study does not execute an agent,
so training-data cutoffs are irrelevant to it. Repository and window selection
are therefore free of the post-cutoff constraint that shaped the earlier corpus.
If a follow-up links the gap to agent outcomes, that sub-study reintroduces the
constraint on its own subset.

**Denominator discipline.** Every reported ratio must name its denominator.
The three that will appear are: all merged PRs; source-changing merged PRs
(the population); and selector-eligible PRs.

---

## 3. Sampling frame (FROZEN)

Phase 1 uses **10 repositories** (target; 8 minimum, 12 maximum).

**Strata, crossed:**

| Dimension | Levels |
|---|---|
| Language | Python, Java, TypeScript/JavaScript, Go |
| Kind | library/framework, application/service, developer tooling |

**Frame:** public GitHub repositories meeting activity thresholds fixed in
advance (>= 500 stars; >= 200 merged PRs in the window; permissive licence;
not a fork, mirror or monorepo-of-projects). Enumerate the frame, then sample
at random within strata. Record every draw, including substitutions, with the
reason for each substitution.

**Merge convention is measured, not sampled.** It cannot be reliably observed
before mining, so it is not a stratum. The sample must nonetheless span at least
three observed conventions — squash-merge with PR references in commits;
merge-commit with PR references; rebase or otherwise without recoverable PR
references. If after drawing 10 repositories fewer than three conventions are
present, draw additional repositories **only** to fill the missing convention,
and record this as a deliberate deviation from random sampling.

Rationale: merge convention determines whether a PR reference is recoverable
and from where. It must be represented rather than left to chance. Note the
pilot's claim that Textualize/rich "has 0 PR refs" was **false** — an artifact
of commit-first mining (DRY_RUN.md Result 2). Under PR-first mining rich selects
at the highest rate of the four repositories tested, so convention may prove
less load-bearing than assumed. Treat it as an open question, not a premise.

**PRs are sampled at random within the window.** The dry run used
most-recently-updated ordering, which is not acceptable for the study.

---

## 4. Selectors (FROZEN)

Faithful replication of published criteria. **Do not reuse the earlier miner's
bespoke notion of eligibility** — it was designed for a different study and its
`SPEC_TOO_SHORT` threshold is not a published benchmark criterion.

### 4.1 Fidelity register (resolved before freeze)

| Selector | Component | Fidelity | Cost |
|---|---|---|---|
| **A-attr** | `is_valid_pull`, `is_valid_instance`, `has_test_patch`, `extract_patches`, `extract_problem_statement_and_hints` | **EXECUTED from original code** — `SWE-bench/SWE-bench`, MIT, `swebench/collect/`, pinned commit SHA | API only |
| **A-exec** | environment install + >= 1 fail-to-pass test | **REIMPLEMENTED** (per-repo harness; original is repo-specific) | containers |
| **B** | SWE-bench Verified quality filters | **PARTIAL** — mechanical subset only; human-judgement criteria **OMITTED** | annotation |
| **C** | SWE-Bench++ four stages (sourcing, environment synthesis, oracle extraction, QA) | **REIMPLEMENTED from documentation — no public code located** | containers |

Selector A's attribute criteria, read from source and frozen here:

- **A1** `merged_at is not None`
- **A2** `len(resolved_issues) >= 1`
- **A3** source patch non-empty
- **A4** problem statement non-empty
- **A5** test patch non-empty

where the source/test split is SWE-bench's own rule: a diff hunk is a *test*
hunk if its path contains any of `test`, `tests`, `e2e`, `testing` as a
**substring**.

**Fidelity means reproducing quirks, not fixing them.** That substring rule
also matches `latest/`, `contest`, `greatest`. It is reproduced exactly. The
estimand is *what benchmark construction selects*, not what an ideal pipeline
would select. Every place where we would have "improved" a criterion is
recorded instead. Note also that the original contains repository-specific
parsing branches (e.g. a Django-specific problem-statement extractor), so
fidelity is itself repository-dependent; record which branch each repository
takes.

### 4.2 Confirmatory selector (resolved before freeze)

**A-attr is the sole confirmatory selector for Phase 1. A-exec, B and C are
secondary.**

This deviates from the earlier intention to preregister A and C as
confirmatory. Reason: **C has no public code**, so it is the *least* faithful
of the three, and making it confirmatory would put the paper's primary claim on
the weakest reimplementation. A-attr is the opposite — exactly executable from
the original MIT source, and API-only, so it runs at Phase 1 scale without
containers.

Consequences:

- Phase 1 GO/NO-GO (§9) is judged on **A-attr only**.
- A-exec and C are reported in Phase 2 as secondary selectors; disagreement
  between A-attr and A-exec is a result (it isolates how much selection is
  attribute-driven versus execution-driven).
- **B is explicitly not load-bearing.** With human-judgement criteria omitted it
  is reported as a partial selector or dropped; it may not support any primary
  claim.

### 4.3 Record the full criterion vector, not the first failure

The existing miner records a **sequential funnel** and stops at the first
failing stage. That is why the current artifacts cannot attribute exclusions:
a candidate rejected early is never tested against later criteria, so each
criterion's exclusion share is confounded with its position in the pipeline.

**Requirement:** evaluate **every** criterion for **every** candidate,
independently, and store the complete boolean vector. Derive funnels afterwards
if a funnel presentation is wanted. Any criterion that genuinely cannot be
evaluated without an earlier one passing (e.g. oracle extraction needs a built
environment) is recorded as `NOT_EVALUABLE` with the blocking criterion named —
never as a failure.

---

## 5. Per-candidate record (FROZEN schema)

One row per merged PR, retained for **selected and rejected candidates alike**.

**Identity:** `repo`, `pr_number`, `merge_sha`, `merged_at`, `language`,
`stratum`, `merge_convention`.

**Change characteristics:** `files_changed`, `source_files_changed`,
`test_files_changed`, `insertions`, `deletions`, `net_loc`, `directories_spanned`,
`top_level_components_spanned`, `touches_dependency_manifest`,
`touches_ci_config`, `tests_added`, `tests_modified`, `test_to_source_ratio`.

**Provenance / specification:** `has_linked_issue`, `issue_body_len`,
`pr_body_len`, `pr_body_code_fraction`, `commit_msg_len`, `n_commits`,
`n_review_comments`, `author_is_bot`, `author_association`.

**Change type:** `change_type`, by **Rule R** (Appendix B). Title-prefix
heuristics as a classifier are prohibited: in the dry run they left 0%
unclassified for conventional-commit repositories and 67-73% unclassified for
others, so accuracy is confounded with project convention, which plausibly
correlates with eligibility. Title conventions enter only as the covariate
`convention_discipline` (share of a repository's PR titles matching a
conventional-commit prefix), never as classifier input.

**Components:** `top_level_components_spanned`, by **Rule K** (Appendix A). Record `change_type_source` and `change_type_confidence`;
hand-label a >= 100-PR subsample to estimate classifier accuracy, and report it.

**Selection outcome (per selector):** `criterion_vector` (all criteria, all
candidates), `selected`, `first_failing_criterion` (derived, for presentation
only), `fidelity_flags`.

**Measurement failure (separate namespace, never a selection outcome):**
`MEASUREMENT_FAILURE_{CLONE,BUILD,ENV,TIMEOUT,HARNESS_NO_TEST_OUTPUT,API,PARSE}`.

---

## 6. Measurement failure handling (FROZEN)

In the pilot, **9 of 27** validation attempts failed as `HARNESS_NO_TEST_OUTPUT`
— a tooling defect, not a property of any change. One such bug previously
produced "a plausible, wrong corpus verdict". Accordingly:

1. Measurement failures are **never** counted as selector rejections.
2. Report a **measurement coverage rate** per selector and per repository.
3. If coverage < 90% for any selector, run a **bounding sensitivity analysis**:
   recompute E1 with all measurement failures imputed as selected, then as
   rejected. If the qualitative conclusion flips between bounds, the result is
   not reportable and the harness must be fixed before Phase 2.

---

## 7. Primary outcomes and the smallest effect of interest (FROZEN)

Three primary characteristics. Everything else is exploratory and labelled as
such in the manuscript.

| # | Characteristic | Type | Effect measure | SESOI |
|---|---|---|---|---|
| P1 | Change breadth — `top_level_components_spanned` (Rule K, Appendix A) | count | SMD | 0.20 SD |
| P2 | Change magnitude — `net_loc` (log1p) | continuous | SMD | 0.20 SD |
| P3 | Change type — bugfix vs non-bugfix (Rule R, Appendix B) | binary | risk ratio | 1.25 |

Specification availability is **not** a primary outcome, per §1.2: it is
definitional for Selectors A and B. It is analysed under E3 as a mechanism.

**Equivalence bounds are preregistered so that a null is publishable.** If the
90% CI for an effect lies entirely inside +/- SESOI, that characteristic is
declared **not meaningfully shifted** by that selector. "Curation does not
distort the distribution on P1-P3" is a reportable and useful result.

---

## 8. Analysis (FROZEN)

1. Descriptive distributions of P1-P3 for population and for each selector's
   selected set, per repository and pooled.
2. E1 by cluster bootstrap **resampling repositories**, not PRs. Report the
   number of clusters resampled; below ~10 the interval is unreliable, so use
   BCa or a repository-level jackknife and state which. PRs are nested
   in repositories and are not independent; PR-level bootstrap would produce
   CIs that are far too narrow and is prohibited.
3. E2 by mixed-effects logistic regression, repository random intercept,
   `P1-P3` plus mechanism covariates as fixed effects.
4. E3 per criterion: exclusion share, and P1-P3 of the work each criterion
   excludes.
5. Between-selector comparison of E1 — how much of the measured shift depends
   on which benchmark's criteria are applied.

---

## 9. Feasibility criterion — GO / NO-GO (FROZEN)

**The gate is precision, not the presence of an effect.** Gating on "did we find
selection bias" would license searching across characteristics until something
appeared.

**GO** if, at Phase 1 scale, for all three primary characteristics under the
confirmatory selector **A-attr** (§4.2):

> the 90% cluster-bootstrap CI half-width on the effect is <= the SESOI in §7,

i.e. the design can distinguish a negligible effect from a meaningful one.
Additional GO conditions: measurement coverage >= 90% per selector (§6), and
>= 3 merge conventions represented (§3).

**CONDITIONAL** — precision missed but the variance components imply the target
is reachable within 30 repositories: proceed to Phase 2 at the computed size.

**NO-GO** — required size exceeds 40 repositories or the harness cannot reach
90% coverage: stop Paper 5 and record why. Pre-committing to this is the point;
the earlier §1b calibration cost two hours and prevented an unrunnable study.

---

## 10. Threats to validity to state in the manuscript

- **Selector fidelity.** Reimplemented criteria may diverge from what benchmark
  authors actually ran. Mitigated by §4 fidelity flags and by preferring
  published code. This is the study's principal construct-validity threat: if
  the selectors are not faithful, the paper measures its own pipeline rather
  than benchmark construction.
- **Open-source generalisation.** Findings describe OSS repositories on GitHub,
  not proprietary engineering. State it; do not generalise past it.
- **Change-type classification error**, quantified on the hand-labelled
  subsample (§5).
- **Selector B partiality** where human-judgement criteria are not replicated.
- **Sampling.** A paper about representativeness must not overclaim from its own
  sample. Report the frame, the draws and every substitution.

---

## 11. Amendment log

Frozen at commit `<hash>` on `<date>`. All deviations recorded below with date
and rationale. Sections 1-9 are not edited after freezing.

| Date | Section | Deviation | Rationale |
|---|---|---|---|
| 2026-09-09 | §3 | **Kind-assignment rule added.** §3 names the language x kind strata but never defined how *kind* is assigned. Fixed deterministic rule, applied before drawing: match repository topics and description tokens against frozen keyword sets, precedence **developer tooling > application/service > library/framework** (library is the default). Keyword sets recorded in `draw.py` / `sample_manifest.json`. | Gap in the frozen protocol. A stratum cannot be sampled without an assignment rule, and defining it after seeing candidates would allow discretion. |
| 2026-09-09 | §3 | **Amendment A1 — full-window coverage.** Frame requires `created_at <= window start`. | Enforces §2, which requires an *identical* calendar window across repositories. The first draw returned three repositories created inside the window (agentmemory 2026-02-25, agentic-awesome-skills 2026-01-14, page-agent 2025-09-23), which cannot supply it. |
| 2026-09-09 | §3 | **Amendment A2 — source-project floor.** Frame requires the Rule K1 source root to contain >= 50 files with the primary language's extension. | §2's population is *source-changing* PRs. The first draw returned a catalog repository (`agentic-awesome-skills`: `CATALOG.md`, `LICENSE-CONTENT`, `data/`) whose PR traffic is content, not engineering. A2 also excluded `putyy/res-downloader` (24 Go files). |
| 2026-09-09 | §3 | **Census instead of random PR sample.** §3 says "PRs are sampled at random within the window"; instead **all** merged PRs in the window are enumerated. | A census strictly dominates a random sample: it removes PR-level sampling error entirely and is the population §2 actually defines. The §3 clause existed only to prevent the dry run's recency bias, which a census also prevents. |
| 2026-09-09 | §2 | **Paging boundary.** PRs *created* before 2024-08-01 are not paged. A PR created before that date but merged inside the window is missed. | GraphQL cannot order or filter by `mergedAt`. The boundary gives a >=12-month margin for stale PRs; the residual risk is a small number of very long-lived PRs, and it is recorded rather than hidden. |
| 2026-09-09 | §7 | **P3 deferred at mining time.** Rule R1 requires two raters to map each repository's label set blind to outcomes. Mining records raw PR and linked-issue labels plus a label inventory; `change_type` is not computed. | Computing P3 with an unblinded automatic mapping would defeat Rule R. The Phase 1 GO decision on P3 therefore waits on the annotation step; P1 and P2 are unaffected. |
| 2026-09-09 | Appendix A | **Implementation-conformance correction (not a protocol change).** The first miner derived the Rule K source root from *the changed-file list of a PR* rather than from the default-branch tree at window end, and because a `None` result was indistinguishable from an uncached key, the root could vary **between PRs inside one repository**. It also implemented only K1 steps 1-3, omitting step 4 (declared distribution/module name). Corrected to resolve the root **once per repository from the default-branch tree at the window-end commit**, implementing all five K1 steps, with the tree SHA and the step that fired recorded per repository in `source_roots.json`. Detected before any P1 value was inspected; all mined data discarded and re-mined. | The implementation did not match frozen Rule K. P1 is a confirmatory outcome, so a non-conformant component basis would have invalidated it. Concretely: `ManimCommunity/manim` resolves to root `manim` under K1 step 4 but would have fallen to repository root under the defective code. |
| 2026-09-09 | §5 | **Raw `file_paths` now retained per PR.** | The first miner stored only derived component counts, so a Rule K defect could not be repaired without re-mining. Retaining raw paths makes Rule K recomputable from stored data. |
| 2026-09-09 | §7, Appendix B | **Rule R superseded by Rule R' (Appendix D).** Label-derived `change_type` is confounded with criterion A2 (3.2% unlabelled with a linked issue vs 43.6% without; 5 of 10 repositories breach the R3 threshold), which would bias P3 toward the study's null. Replaced with stratified direct hand-labelling. | Discovered while preparing the annotation package, **before any rater effort and before any P3 value was computed**. Documented in `P3_BLOCKER.md`. Rule R retained in Appendix B, marked superseded. |
| 2026-09-09 | §9 | **Phase 2 sized at 18 repositories** and drawn: two cells unused in Phase 1 plus six from a fresh shuffle of all twelve under seed+1; within a cell, continue the Phase 1 seeded language frame, skipping repositories already drawn. | §9's CONDITIONAL branch requires proceeding at the computed size but did not specify cell allocation beyond the first ten. The empirical bootstrap puts P1 inside the 0.20 gate at 16 repositories (half-width 0.195); 18 gives margin at 0.181. |
| 2026-09-09 | §5 | `has_issues_enabled` added as a repository covariate. | The hibernate finding: repositories tracking issues outside GitHub fail A2 universally, so this must be observable in the analysis. |
| 2026-09-10 | Appendix D | **Calibration pilot added before R′ annotation.** 25 PRs drawn (seed 20260910) from PRs **not present in `rprime_worksheet.csv`** — verified zero overlap — split 12 selected / 13 not-selected. Both raters rate the pilot first. It is used **only** to check that the instructions are intelligible, to estimate time per item, and to see whether disagreement is far from expectation. Pilot ratings are **never pooled into P3**, and the frozen category set and estimator are not changed by it. If the instructions are revised after the pilot, the revision is recorded here and the whole worksheet is then rated under the revised instructions. | The instrument had never been used by a human. Drawing the pilot from disjoint PRs prevents practice effects on the measured items and keeps the worksheet single-pass under one set of instructions. |
| 2026-09-10 | Appendix D §R'3 | **Human raters replaced by two frozen models (Rule R'', Appendix E).** The construct was always "what the supplied evidence supports" — raters were forbidden from repository investigation — so the classifier's species is not part of the construct. Adds mandatory de-identification (no repo, no PR number) because model contamination is a real risk where human recall is not. | Removes a 10-12 hour human dependency that was the sole remaining blocker, without changing what is measured. Human effort drops to a 25-item validation anchor. |
| 2026-09-10 | §7 | **P1 and P2 frozen at the 18-repository values**, dataset lock `792304e0`. No further changes to source-root rule, transformation, SESOI, confidence level, repository set, or selection criteria. | Both cleared their precision gate. Re-running after seeing results would destroy the preregistration guarantee. |
| 2026-09-09 | §3 | Draw repeated on the **same seed (20260908)** after A1/A2, **before any mining**. Both draws logged in full. | Reproducibility; and no outcome data existed at the time, so the re-draw cannot be outcome-dependent. |

---

## Appendix A — Rule K: `top_level_components_spanned` (FROZEN)

P1 is a primary outcome with a 0.20-SD SESOI, so no post-hoc, per-repository
discretion is permitted. Rule K is deterministic and fixed before mining.

**K1 — Source root, determined once per repository, before mining**, from the
default-branch tree at the window end, by the first matching rule:
`src/` -> `src`; else `lib/` -> `lib`; else `pkg/` -> `pkg`; else a top-level
directory equal to the distribution/module name declared in `pyproject.toml`,
`package.json`, `go.mod` or `pom.xml` -> that directory; else repository root.
The chosen root and the rule that fired are recorded per repository and frozen.

**K2 — Excluded paths**, before counting: test paths (using **Selector A's own
substring rule**, for internal consistency); docs (`.md`, `.rst`, `.txt`,
`.adoc`, `docs/`, `doc/`, `website/`); CI config; dependency manifests and lock
files; and generated or vendored paths — the frozen list `vendor/`,
`node_modules/`, `dist/`, `build/`, `target/`, `generated/`, `*.pb.go`,
`*_pb2.py`, `*.min.js`, `*.lock`.

**K3 — Renames** are counted once, at the post-rename path. Pure renames with
no content change are excluded.

**K4 — Component assignment.** Strip the source-root prefix from the path. The
component is the first remaining path segment when a directory remains; when the
file sits directly in the source root, the component is the literal `__root__`.

**K5 — Count.** `top_level_components_spanned` = number of distinct components.
A PR with zero components after K2 is **not source-changing** and leaves the
population (§2).

**K6 — Monorepos** are excluded from the frame (§3). If one is discovered after
drawing, record it, and treat the first segment beneath the workspace root as
the component.

---

## Appendix B — Rule R: `change_type` and adjudication (FROZEN)

**R1 — Label mapping is built before outcomes are seen.** For each repository,
enumerate its label set from the API. Two raters independently map every label
to {BUGFIX, NON-BUGFIX, IGNORE}, **blind to any selection outcome**. Report
Cohen's kappa. Disagreements are adjudicated by a third pass against the
repository's own label descriptions; unresolved labels map to IGNORE.

**R2 — Classification, in strict precedence order**, over the union of labels on
the PR and on its linked issues:
1. any BUGFIX label -> `bugfix`;
2. else any NON-BUGFIX label -> `non-bugfix`;
3. else -> `unclassified`.

**R3 — Unclassified handling.** P3 is computed over classified PRs only. The
unclassified share is reported per repository. **If any repository exceeds 30%
unclassified, P3 is declared not estimable for that repository**, and the pooled
P3 is accompanied by a bounding sensitivity analysis with unclassified imputed
first as all-bugfix, then as all-non-bugfix. If the qualitative conclusion flips
between bounds, P3 is not reportable.

**R4 — Accuracy.** Hand-label a random 100-PR subsample stratified by
repository, blind to selection outcome, and report Rule R's accuracy against it
alongside kappa. This is the classification-error estimate promised in §10.

---

## Appendix D — Rule R' : direct change-type labelling (supersedes Rule R)

**Adopted 2026-09-09.** Rule R (Appendix B) derives `change_type` from labels.
Phase 1 showed label coverage is confounded with criterion A2 — 3.2%
unlabelled among PRs with a linked issue versus 43.6% without — so
label-derived P3 is biased toward the null and 5 of 10 repositories breach
R3's 30% threshold. See `P3_BLOCKER.md`. **No P3 value was computed under Rule
R.** Rule R' replaces it; Rule R is retained in Appendix B as superseded.

**R'1 — Sampling frame.** The locked dataset population (§2): non-bot,
>= 1 component under Rule K.

**R'2 — Strata.** Repository x selection status under the confirmatory
selector A-attr, giving two cells per repository. Within each cell draw
`min(cell size, 25)` PRs by seeded random sample. Cell sizes are known exactly
from the census, so the estimator is design-based.

**R'3 — Instrument.** Two raters independently assign `change_type` in
{bugfix, feature, refactor, perf, test-only, chore, mixed} from the PR title,
body and changed-file summary. Raters see **no selection information**: the
worksheet is shuffled across repositories and carries no stratum, criterion or
component column.

**R'4 — Agreement.** Report Cohen's kappa. Disagreements go to a documented
adjudication pass; items unresolved after adjudication are recorded as
`ambiguous` and carried through the estimator as a bounded interval.

**R'5 — Estimator.** P3 is the bugfix risk ratio, selected versus population,
computed as a stratum-weighted estimate using the known cell sizes, with the
repository-cluster bootstrap of §8. Because every stratum is sampled, coverage
does not depend on project labelling practice and the A2 confound is removed.

**R'6 — Rule R4 is subsumed.** The former 100-PR validation subsample is no
longer a separate check: R' is direct labelling throughout, so the accuracy
question it existed to answer does not arise.

---

## Appendix E — Rule R'' : evidence-bounded automated classification
## (supersedes Rule R' §R'3 only; strata, estimator and blinding unchanged)

**Adopted 2026-09-10.** R'3 specified two human raters. The construct R' measures
is *what can be inferred from the supplied evidence* — raters were already
forbidden to open the PR, so repository investigation was never part of the
construct. A frozen model classifying the same evidence measures the same thing.
R'1, R'2 (strata), R'4 (agreement) and R'5 (estimator) are unchanged.

**R''1 — De-identification (new, and stricter than the human instrument).**
The classifier receives **only** the `title_and_body_first_400` text and the
`changed_file_sample`. It never receives `repo`, `pr_number`, selection status,
stratum, criterion vector, or any URL.

Rationale: this study's own feasibility notes record that frontier models
reproduce SWE-bench gold patches from the task identifier alone, and that
32.67% of successful patches involved solution leakage. A human cannot recall
`apache/superset#12345`; a model may — together with its labels and linked
issue, which is exactly what R' blinds against. Identifier removal is therefore
**required** for the automated instrument, and makes it cleaner on this axis
than the human one.

**R''2 — Frozen classifier.** Model, prompt, taxonomy, temperature (0) and
decision rules are fixed before the worksheet is run, and recorded verbatim in
`annotation/classifier/`. One pass over all items. **No post-hoc override of any
classification**, and the model's rationale is not used to revise labels.

**R''3 — Prompt calibration uses the disjoint pilot only.** The 25-item pilot
(seed 20260910, zero overlap with the worksheet) is the only data on which the
prompt may be adjusted. Once the worksheet is run, the prompt is closed.

**R''4 — Two independent classifiers.** Two models from **different families**
classify all items independently. Inter-classifier agreement (Cohen's kappa) is
reported in place of inter-rater agreement. Disagreements are resolved to
`ambiguous` and carried through R'5 as a bounded interval — never adjudicated by
a third model, and never by inspecting the item.

**R''5 — Human validation.** A human rates the 25-item pilot under
`RATER_INSTRUCTIONS.md`, giving a human anchor for classifier agreement. This is
a validation sample, never pooled into P3. If human-classifier agreement is
poor, **P3 is reported as unreliable rather than adjusted.**

**R''6 — Reporting.** The paper must state plainly that **P1 and P2 are
programmatically measured while P3 is an evidence-bounded automated
classification**, and must carry classifier identity, prompt, agreement
statistics and the validation result as a limitation.

---

## Appendix C — Freeze record

Sections 1-9 and Appendices A-B are frozen at the commit recorded in FROZEN.md.
Later changes go only through the §11 amendment log.
