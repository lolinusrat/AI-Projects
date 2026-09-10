# From Real Software Changes to Benchmark Tasks: Measuring Selection-Induced Distribution Shift in Coding-Agent Evaluation

## Abstract

Coding-agent benchmarks are built by filtering real pull requests through
inclusion criteria, and the resulting scores are read as evidence about agent
capability on software engineering work. Whether that filtering leaves the
represented work unchanged has not been measured. We reconstruct a defined
source population — 15,561 merged, source-changing pull requests from 18
repositories across four languages and three project kinds, over a fixed
12-month window — and apply SWE-bench's published attribute criteria, executed
from its own collection code, to obtain 1,436 selected tasks (9.2%). We compare
three preregistered characteristics before and after selection, with
repository-clustered inference and effect thresholds fixed in advance. Selected
tasks are substantially larger than their source population (standardised mean
difference 0.54, 90% CI [0.405, 0.655]) and materially more likely to be bug
fixes (risk ratio 1.41–1.52, bounded 90% CI [1.307, 1.776]); component breadth
is close to unchanged, though the interval does not establish equivalence
(SMD 0.05, 90% CI [-0.058, 0.215]). Selection is extremely uneven across
repositories, from 0.0% to 34.4%. The binding constraint is the requirement
that a pull request close a GitHub issue, which operationalises one particular
linkage convention: three repositories contribute almost nothing, including one
that tracks work in an external issue tracker and two that use GitHub Issues
but do not link them with closing keywords. Benchmark construction is therefore
not a neutral sampling step; it changes the distribution of engineering work
the benchmark represents.

## 1 Introduction

Benchmarks such as SWE-bench are assembled from real repository history: pull
requests are collected, filtered by inclusion criteria, and validated by
execution. Reported scores are then treated as evidence about how agents perform
on software engineering tasks. That inference has an unexamined step. The
criteria are not a random sample of engineering work — they are a filter, and a
filter can change what the surviving population looks like.

Attrition itself is not news. Benchmark builders report it: SWE-Bench++ records
28,513 instances surviving from 137,048 candidate pull requests, and SWE-bench
Verified retained 500 of 1,699 annotated samples. What has not been measured is
**which** work the criteria remove, and whether the tasks that survive resemble
the tasks that do not.

We take the step before benchmark construction. Rather than starting from
benchmark candidates and reporting how many survive, we reconstruct the source
population — every merged, source-changing pull request in a fixed window across
a stratified repository sample — and then apply published benchmark criteria to
it. This makes the selection step itself the object of measurement, and allows
the question:

> How does coding-agent benchmark construction change the distribution of
> software-engineering work represented in the resulting benchmark?

Our contribution is narrow and empirical. To our knowledge this is the first
study to quantify selection-induced distribution shift relative to a defined
source population of real merged changes, with characteristics and effect
thresholds fixed before the data were examined.

## 2 Related Work

**Benchmark construction.** SWE-bench filters pull requests by three stages:
repository selection, attribute-based filtering (merged, linked to an issue,
modifies test files), and execution-based filtering (at least one fail-to-pass
test). Later benchmarks apply further criteria — SWE-bench Lite bounds changed
files and edit hunks; SWE-Bench++ adds environment synthesis and oracle
extraction across eleven languages.

**Benchmark quality.** A substantial literature examines whether benchmark tasks
are *correct*: SWE-bench Verified used 93 developers to screen underspecified
problem statements and unfair tests; UTBoost shows stronger tests shift
leaderboard rankings in 25–41% of cases; other work reports solution leakage and
semantically wrong "solved" instances. This literature asks whether the tasks in
the benchmark are sound. We ask a different question: whether the tasks in the
benchmark resemble the work outside it.

**Closest prior work.** RealClawBench observes that applying SWE-bench
methodology to 7,305 pull requests leaves 42 viable instances, and describes the
result as unrepresentative. That is an attrition count paired with an asserted
bias claim; it does not characterise the excluded work or estimate a
distribution shift. Methodological guidance in the same work — that sampling
should be anchored before quality filtering so that filtering cannot silently
redefine the target distribution — states as a principle what we measure as an
effect.

**Sampling in empirical software engineering.** Selection bias from
non-representative artifact samples is long recognised. We apply that framing to
benchmark construction itself.

## 3 Method

The protocol was frozen and hashed before any repository was drawn
(commit `62ec91d`); all subsequent deviations are recorded in a dated amendment
log, and every amendment was made before the corresponding outcome was
inspected.

### 3.1 Population

The unit of analysis is one merged pull request. The population is all merged,
source-changing pull requests in a fixed 12-month window (2025-08-01 to
2026-07-31), identical across repositories. Excluded before any criterion is
applied, and counted separately: bot-authored pull requests, pure reverts,
merge-only commits, and changes touching only documentation, CI configuration,
lock files, or vendored paths.

Mining is pull-request-first via the GitHub API. An earlier commit-first design
was discarded after it was shown to exclude an entire repository through an
artefact of merge convention, and to pollute the denominator with automation
commits.

### 3.2 Sampling frame

Eighteen repositories were drawn at random within strata crossing language
(Python, Java, TypeScript, Go) with project kind (library/framework,
application/service, developer tooling), from public GitHub repositories meeting
thresholds fixed in advance (≥500 stars, ≥200 merged pull requests in the
window, permissive licence, not a fork or mirror). Repositories must have
existed for the whole window, and must contain at least 50 source files in the
primary language — both criteria added after an initial draw returned
repositories created mid-window and one catalogue repository. The draw was
repeated on the same seed before any mining.

### 3.3 Selector

The confirmatory selector is SWE-bench's attribute stage, **executed from the
project's own collection code**: (A1) merged; (A2) closes at least one GitHub
issue; (A3) non-empty source patch; (A4) non-empty problem statement derived
from the linked issue; (A5) non-empty test patch. The source/test split uses
SWE-bench's own rule — a diff hunk is a test hunk if its path contains `test`,
`tests`, `e2e` or `testing` as a substring. We reproduce this rule exactly,
including its behaviour on paths such as `latest/`: the estimand is what
benchmark construction *does* select, not what an idealised pipeline would.

Every criterion is evaluated independently for every candidate and the complete
boolean vector retained, so that per-criterion exclusion can be attributed. A
sequential funnel that stops at first failure cannot support that attribution.

### 3.4 Measures

Three characteristics were fixed in advance, with smallest effects of interest:

- **P1, change breadth** — distinct top-level components touched, under a
  deterministic rule that fixes each repository's source root once, from the
  default-branch tree at window end. SESOI 0.20 SD.
- **P2, change magnitude** — net lines changed, log1p of absolute value.
  SESOI 0.20 SD.
- **P3, change type** — bug fix versus other. SESOI risk ratio 1.25.

Specification availability is deliberately *not* a primary outcome: A2 requires
a linked issue, so any comparison on that axis is definitional rather than
informative. It is analysed instead as a mechanism.

### 3.5 P3 classification

P3 was originally specified as two human raters mapping repository label
vocabularies. That design was abandoned before any rating: label coverage is
confounded with criterion A2 itself (3.2% of pull requests with a linked issue
are unlabelled, against 43.6% without), so a label-derived estimate would
discard the population exactly where it differs from the selected set, biasing
the result toward the null.

The replacement is stratified direct classification. Items are drawn
`min(cell, 25)` from each repository × selection-status cell, giving 763 items
across 34 non-empty cells. Two models from different families
(`qwen2.5-coder:14b-instruct`, `llama3.1:8b`) classify each item at temperature
zero in a single pass, from a prompt frozen and hashed before the run and
calibrated only on a disjoint 25-item pilot.

Classifier input is **de-identified**: the 400-character title and body excerpt
and a sample of changed file paths, with no repository name, pull request
number, selection status or URL. This is stricter than the human instrument was,
and deliberately so — a human cannot recall a specific pull request, whereas a
model may recall it together with the labels and linked issue that the design
blinds against.

Disagreements between the two classifiers are resolved to `ambiguous` and
carried through the estimator as a bounded interval; they are never adjudicated.

### 3.6 Estimation

P1 and P2 are standardised mean differences, P3 a stratum-weighted risk ratio
using exact cell sizes from the census. All intervals are 90% cluster
bootstraps **resampling repositories**, since pull requests are nested within
repositories and are not independent.

A precision criterion was fixed in advance: the study proceeds only if the
interval half-width is within the SESOI for every characteristic — that is, if
the design can distinguish a negligible effect from a meaningful one. The gate
is precision, not the presence of an effect, so that a tightly estimated null
would have been a reportable result.

## 4 Results

### 4.1 Data

24,024 of 24,049 pull requests in the window were mined (99.90%). The
conformance audit passed with zero duplicates, zero out-of-window rows, zero
unresolved source roots, and 1.27% file-list truncation. After excluding 4,870
bot-authored pull requests and those with no components, the population is
**15,561**. The selector admits **1,436 (9.2%)**.

### 4.2 Distribution shift

| | population | selected | effect | 90% CI | half-width | SESOI |
|---|---|---|---|---|---|---|
| P1 components | 1.30 | 1.34 | SMD +0.05 | [-0.058, +0.215] | 0.136 | 0.20 |
| P2 net_loc log1p | 3.67 | 4.79 | SMD +0.54 | [+0.405, +0.655] | 0.125 | 0.20 |
| P3 bugfix | — | — | RR 1.41–1.52 | [1.307, 1.776] | 0.235 | 0.25 |

All three met the precision criterion.

**P2 and P3 show meaningful shifts.** Both intervals lie entirely beyond the
null and beyond their smallest effect of interest. Selected tasks are
substantially larger than the work they are drawn from, and roughly 1.4–1.5
times more likely to be bug fixes. P3's conclusion holds under both imputations
of the 137 ambiguous items, so it does not depend on how ambiguity is resolved.

**P1 is precisely estimated and close to null, but equivalence is not
established**: the upper bound (0.215) marginally exceeds the ±0.20 band. We
therefore report little estimated difference in component breadth, and
explicitly do not claim there is none.

### 4.3 Selection is extremely uneven

Selection rate ranges from **0.0%** to **34.4%** across the 18 repositories.
Two repositories contribute nothing at all.

### 4.4 Mechanism

A2 (and A4, which derives from it) is the binding constraint.

| repo | population | selected | A2 fails | GitHub Issues enabled |
|---|---|---|---|---|
| hibernate/hibernate-orm | 1,747 | 0 | 100% | no — external tracker |
| HumanSignal/label-studio | 669 | 0 | 100% | yes |
| BabylonJS/Babylon.js | 1,430 | 10 | 99% | yes |

The mechanism is not simply that projects using an external issue tracker are
excluded. Two of these three repositories have GitHub Issues enabled and are
still excluded almost entirely. A2 detects one particular convention — the
GitHub closing-keyword reference — so projects that do not use that convention
are excluded whether or not they use GitHub Issues.

We are careful about what this does and does not show. Our evidence is that A2
operationalises a linkage convention rather than the presence of a
specification; it does not establish that the excluded pull requests had
adequate specifications recorded elsewhere. We did not measure that.

## 5 Discussion

Benchmark construction is a filter with measurable consequences for what the
benchmark represents. On our sample, the tasks that survive SWE-bench's
attribute criteria are larger and more bug-fix-weighted than the work they were
drawn from, and repository-level selection varies by more than an order of
magnitude.

This does not make benchmark scores wrong. It bounds what they generalise to.
A benchmark assembled this way measures agent performance on a slice of
engineering work with identifiable properties, and reporting the properties of
that slice alongside the score is cheap.

For benchmark builders, the actionable implication concerns criteria that
proxy for project convention rather than for the property intended. A2 is
intended to secure a problem statement. What it selects is projects that link
issues in one specific way.

## 6 Threats to Validity

**Selector fidelity.** A1–A5 were executed from SWE-bench's own collection code,
so attribute-stage fidelity is high. We do not run its execution stage, so our
selected set is a superset of a full SWE-bench build; the execution stage would
remove further tasks and could move the estimates.

**P3 is an automated classification.** P1 and P2 are programmatically measured;
P3 is an evidence-bounded classification by two frozen models. Inter-model
agreement was kappa 0.721 (binary 0.894), stable against the pilot's 0.73.
Notably, both models returned **zero** `unclear` labels across 763 items, for a
category that exists precisely for insufficient evidence — models under-report
uncertainty relative to humans, so P3's uncertainty is plausibly understated.
The prompt was not adjusted to induce `unclear`, since tuning after observing
behaviour would forfeit pre-commitment. A human validation anchor on the
disjoint pilot [is reported in §4 / remains outstanding at submission].

**Generalisation.** Findings describe permissively licensed, popular open-source
repositories on GitHub, not proprietary engineering. The 18-repository sample is
stratified but small relative to the population of open-source projects.

**Window and boundary.** Pull requests created before 2024-08-01 were not paged;
0.10% of the manifest population is unaccounted for at that boundary.

**Instrumentation.** Five instrument defects were found by conformance audit
before results were inspected, including a source-root rule that varied within a
repository and a root-resolution failure indistinguishable from a valid result.
Each is recorded in the amendment log. We report them because a study of
selection bias should be explicit about the ways its own instrument could
manufacture one.

## 7 Conclusion

Applying published benchmark criteria to a defined population of real merged
changes shifts the distribution of engineering work represented: selected tasks
are substantially larger and materially more bug-fix-weighted, with selection
rates spanning 0.0% to 34.4% across repositories, driven principally by a
criterion that operationalises an issue-linking convention. Benchmark
construction is not a neutral sampling process.

## Data Availability

Protocol, amendment log, repository manifests, raw mined data, dataset lock
(SHA-256 `792304e0…`), classifier prompt and outputs, analysis scripts and
figures are released together. Every result is reproducible from the locked
dataset.
