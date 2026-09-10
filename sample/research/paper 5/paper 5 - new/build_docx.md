# What Benchmark Construction Leaves Out: Measuring Selection-Induced Distribution Shift in the Attribute Stage of Coding-Agent Benchmark Construction

Nusrat Loli

*[Affiliation to be completed]*

lolinusrat@gmail.com

ORCID: [to be completed]

## Abstract

Coding-agent benchmarks are assembled by filtering real pull requests through
inclusion criteria, and the resulting scores are read as evidence about agent
capability on software-engineering work. Whether that filtering leaves the
represented work unchanged has not been measured. We reconstruct a defined
source population — 15,561 merged, source-changing pull requests from 18
repositories spanning four languages and three project kinds over a fixed
12-month window — and apply the **attribute stage** of SWE-bench's published
construction criteria, executed from the project's own collection code, to
obtain 1,436 admitted tasks (9.2%). Three characteristics were fixed in advance
with smallest effects of interest, and analysed with repository-clustered
inference under a precision-based gate.

Admitted tasks are substantially larger in net change size than the population
they are drawn from (standardised mean difference 0.54, 90% CI [0.405, 0.655])
and materially more likely to be bug fixes (risk ratio 1.41–1.52, bounded 90% CI
[1.307, 1.776]). Both conclusions are stable under leave-one-repository-out
resampling. Component breadth shows no detectable difference, but that measure
is heavily concentrated — 81.1% of the population touches exactly one component
— so it provides only weak evidence either way. Admission rates range from 0.0%
to 34.4% across repositories. The binding constraint is the requirement that a
pull request close a GitHub issue, which operationalises one particular linkage
convention: two repositories contribute nothing at all, and a third almost
nothing, including two that have GitHub Issues enabled but do not link them with
closing keywords.

We measure only the attribute stage, not SWE-bench's subsequent execution-based
filtering, which could attenuate or reverse these effects. Within that scope,
benchmark construction is not a neutral sampling step: it changes the
distribution of engineering work the benchmark represents.

**Keywords:** benchmark construction, selection bias, coding agents, empirical
software engineering, mining software repositories, evaluation validity

## 1 Introduction

Benchmarks such as SWE-bench are assembled from real repository history. Pull
requests are collected, filtered by inclusion criteria, and validated by
execution. Reported scores are then treated as evidence about how agents perform
on software-engineering tasks, and increasingly as evidence about whether agents
are ready to be given real work.

That inference contains an unexamined step. The inclusion criteria are not a
random sample of engineering work; they are a filter. A filter can change what
the surviving population looks like, and if it does, benchmark scores describe
performance on a slice of engineering work whose properties are unknown.

Attrition itself is well known and openly reported by benchmark builders.
SWE-Bench++ reports 28,513 of 137,048 candidate pull requests (20.8%) surviving
environment synthesis and oracle extraction, and 11,133 instances after quality
assurance — an end-to-end yield of 8.1% — with per-language success rates of
41.0% for Python and 11.0% for C++. SWE-bench
Verified retained 500 of 1,699 annotated samples after human screening. These
numbers describe *how much* is lost. They do not describe *what* is lost, or
whether the tasks that survive resemble the tasks that do not.

We take the step before benchmark construction. Rather than starting from
benchmark candidates and reporting a yield, we reconstruct the source population
— every merged, source-changing pull request in a fixed window across a
stratified repository sample — and then apply published benchmark criteria to
it. This makes the selection step itself the object of measurement and permits
the question:

> **RQ. How does the attribute stage of coding-agent benchmark construction
> change the distribution of software-engineering work represented in the
> resulting task set?**

Two scoping decisions shape everything that follows, and we state them
immediately rather than in a threats section.

First, we measure **only the attribute stage** of SWE-bench construction — the
criteria that can be evaluated from repository metadata and diffs. We do not run
its execution-based filtering, which requires per-repository environments and
fail-to-pass validation. Our admitted set is therefore a *superset* of a
complete SWE-bench build. Execution filtering may select differently, and could
attenuate or even reverse the effects we report. Every claim in this paper is
scoped to the attribute stage.

Second, our contribution is empirical and narrow. To our knowledge this is the
first study to quantify selection-induced distribution shift relative to a
**defined source population** of real merged changes, with characteristics,
effect thresholds and stopping rules fixed before the data were examined. We do
not claim to be the first to observe that benchmarks are curated, nor the first
to question SWE-bench's representativeness; both are established. We claim to be
the first to measure the shift against a population.

Our contributions are:

1. A method for measuring benchmark selection as a distribution shift, by
   reconstructing the source population and applying published criteria to it.
2. An empirical measurement across 18 repositories and 24,024 pull requests,
   preregistered, with repository-clustered inference and a precision-based
   proceed/stop gate.
3. Identification of the binding constraint: the issue-linkage criterion
   operationalises a particular convention rather than the presence of a
   specification, producing admission rates from 0.0% to 34.4%.
4. A complete reproducibility package — protocol, amendment log, raw data,
   dataset hash, classifier prompt and outputs, analysis scripts — including an
   account of five instrument defects caught by conformance auditing before the
   corresponding outcomes were inspected.

## 2 Background and Related Work

### 2.1 How coding-agent benchmarks are constructed

SWE-bench filters pull requests in three stages. *Repository selection* targets
widely used, well-tested packages. *Attribute-based filtering* retains task
instances whose pull requests are merged, are linked to a public issue, and
modify test files. *Execution-based filtering* replays each candidate patch and
requires at least one test to move from fail to pass while others continue to
pass.

Derived benchmarks add criteria. SWE-bench Lite bounds changed files and edit
hunks. SWE-bench Verified adds human screening for underspecified problem
statements and unfair tests. SWE-Bench++ generalises the pipeline across eleven
languages with environment synthesis and state-differential oracle extraction.
Each additional criterion is a further filter on the same underlying population.

### 2.2 Benchmark quality versus benchmark representativeness

A substantial literature examines whether benchmark tasks are *correct*.
SWE-bench Verified used 93 software developers to screen 1,699 random samples
from the SWE-bench test set, yielding 500 instances. UTBoost shows that adding stronger,
automatically generated tests changes the leaderboard position of **40.9%** of
SWE-bench Lite entries and **24.4%** of SWE-bench Verified entries, producing 18
and 11 ranking changes respectively. Other work documents solution leakage and semantically
incorrect "solved" instances, and reports that benchmark scores can overstate
capability substantially.

This literature asks whether the tasks *inside* the benchmark are sound. We ask
a different question: whether the tasks inside the benchmark resemble the work
*outside* it. The two are independent. A benchmark can consist entirely of
well-specified, correctly validated tasks and still represent an unusual slice
of engineering work.

### 2.3 The gap this paper addresses

Benchmark builders report their pipelines and yields, and a growing literature
questions whether benchmark tasks are representative of practice. What we did
not find, in a systematic search, is a study that reconstructs a **defined source
population** of real merged changes and characterises how published inclusion
criteria change its distribution.

The distinction is between an attrition figure and a distribution comparison.
Published yields describe how much of a candidate pool survives; they are
computed over denominators that already embed repository selection and, in some
pipelines, prior filters. They therefore cannot answer what the pipeline as a
whole leaves out, because the excluded work is never characterised. Our design
inverts this: the population is fixed first, the criteria are applied to it, and
the difference between the two distributions is the estimand.

We state the novelty claim narrowly. We do not claim to be the first to observe
that benchmarks are curated, nor the first to raise representativeness as a
concern — both are established. We claim to be the first to measure the shift
against a defined population, with characteristics and thresholds fixed in
advance.

### 2.4 Why representativeness is a separate question from correctness

It is worth stating why the distinction in §2.2 is not merely terminological.
Work on benchmark correctness improves the *internal* validity of a benchmark:
it ensures that solving a task means what the benchmark says it means. Work on
representativeness concerns *external* validity: it constrains the population to
which a score generalises.

These can move in opposite directions. SWE-bench Verified improved correctness
by removing underspecified problem statements and unfair tests — and in doing so
necessarily narrowed the population further, since the removed instances were
not a random subset. Curation that raises internal validity may lower external
validity, and neither is visible from a leaderboard number. A benchmark can be
simultaneously more trustworthy about the tasks it contains and less
representative of the work practitioners face.

Our study addresses only the second axis, and does not claim that the first is
less important.

### 2.5 Comparison with published construction yields

Benchmark builders report their own yields, which gives a reference point for
our admission rate. SWE-Bench++ reports 28,513 of 137,048 candidate pull requests (20.8%) passing
environment synthesis and oracle extraction, and 11,133 instances (8.1%) after
quality assurance, with per-language success rates from 41.0% (Python) to 11.0%
(C++). SWE-bench Verified comprises 500 instances, produced by having 93 software
developers annotate 1,699 random samples from the SWE-bench test set.

These are not directly comparable to our 9.2%, and we do not treat them as such.
Their denominators are *candidate* pull requests already restricted by
repository selection and, in some pipelines, by prior filters; ours is the full
population of merged, source-changing pull requests in the window. Our figure is
lower precisely because our denominator is larger and less pre-filtered. The
comparison is nonetheless informative in one respect: it shows that published
yields describe a stage of the pipeline that already presupposes selection, and
so cannot answer the question of what the pipeline as a whole leaves out.

### 2.6 Selection bias in empirical software engineering

Selection bias arising from non-representative artifact samples is long
recognised in empirical software engineering, and sampling guidance stresses
enumerating the frame and reporting every draw. The mining-software-repositories
literature has documented the perils of convenience samples drawn from GitHub.
Our contribution applies that framing not to a research sample but to benchmark
construction itself, which functions as a sampling procedure whose properties
are inherited by every study that uses the benchmark.

## 3 Method

### 3.1 Estimands

For the confirmatory selector *S* and each characteristic *X* we estimate the
difference between the distribution of *X* in the population and in the admitted
set (**E1**), the admission probability as a function of characteristics
(**E2**), and the exclusion share and profile attributable to each individual
criterion (**E3**).

One class of characteristic is excluded from E1 by design. Criteria that are
*definitional* for a selector cannot serve as outcomes for it: SWE-bench
requires a linked issue, so "admitted tasks have linked issues" is a tautology,
not a finding. Specification availability is therefore analysed only under E3,
as a mechanism.

### 3.2 Preregistration

The protocol was written, frozen and hashed before any repository was drawn.
Sections defining the population, sampling frame, selectors, measures,
estimators and the proceed/stop rule were not edited thereafter. Fifteen
amendments are recorded in a dated log, each made before the corresponding
outcome was inspected; the log states what changed and why. The frozen protocol,
the amendment log and the analysis code are released with the paper.

The design has a **precision-based gate** rather than a significance-based one:
the study proceeds only if the interval half-width for every characteristic
falls within its smallest effect of interest — that is, only if the design can
distinguish a negligible effect from a meaningful one. Gating on the presence of
an effect would license searching across characteristics until one appeared. A
consequence is that a tightly estimated null would have been a reportable result.

### 3.3 Population

The unit of analysis is one merged pull request. The population is every merged,
source-changing pull request in a fixed 12-month observation window
(2025-08-01 to 2026-07-31), identical across repositories.

Excluded before any criterion is applied, and counted separately: bot-authored
pull requests (GitHub account type `Bot`), pure reverts, merge-commit-only pull
requests with no diff of their own, and changes touching only documentation, CI
configuration, dependency manifests, lock files, or vendored and generated paths.
Bot exclusion removes 4,870 pull requests (20.3% of those mined); the rule is
purely the platform's account-type flag, applied without inspection of content.

Mining is **pull-request-first** through the GitHub API. An earlier
commit-first design was discarded during piloting after it was shown to exclude
an entire repository through an artefact of merge convention — the repository
placed its pull-request reference on the merge commit rather than the source
commit — and to inflate the denominator with automation commits such as release
notes and dependency bumps. Because SWE-bench-style construction itself begins
from the pull-request API, pull-request-first mining is also the faithful choice.

We do not apply any contamination or training-cutoff constraint: this study
executes no agent, so model training data is irrelevant to it. Repository and
window selection are correspondingly unconstrained.

### 3.4 Repository sampling

Eighteen repositories were drawn at random within strata crossing language
(Python, Java, TypeScript, Go) with project kind (library/framework,
application/service, developer tooling). Ten of the twelve cells were drawn for
the first phase and eight further repositories for the second, allocation being
determined by a seeded shuffle recorded in the manifest.

The frame is public GitHub repositories meeting thresholds fixed in advance: at
least 500 stars, at least 200 merged pull requests within the window, a
permissive licence, and not a fork, mirror or monorepo-of-projects. Two further
criteria were added after an initial draw and before any mining: repositories
must have existed for the entire observation window, because §3.3 requires an
identical window across repositories; and the source root must contain at least
50 files in the primary language, because the population is defined over
source-changing work and catalogue repositories contribute none. The initial
draw returned three repositories created inside the window and one catalogue
repository; the draw was repeated on the same seed after adding both criteria.

Project kind is assigned by a deterministic rule over repository topics and
description, with precedence developer tooling → application/service →
library/framework. Every candidate examined, and the reason for every rejection,
is recorded in the manifest.

### 3.5 Selector

The confirmatory selector is the attribute stage of SWE-bench construction,
**executed from the project's own collection code** rather than reimplemented:

- **A1** the pull request is merged;
- **A2** it closes at least one GitHub issue;
- **A3** the source patch is non-empty;
- **A4** the problem statement derived from the linked issue is non-empty;
- **A5** the test patch is non-empty.

The source/test split uses SWE-bench's own rule: a diff hunk is a test hunk if
its path contains `test`, `tests`, `e2e` or `testing` **as a substring**. We
reproduce this exactly, including its behaviour on paths such as `latest/`.
Fidelity here means reproducing the criteria as they operate, not as they were
presumably intended, because the estimand is what benchmark construction *does*
select. Every place where we might have improved a criterion is recorded instead
of acted upon.

Every criterion is evaluated **independently for every candidate**, and the
complete boolean vector retained. A sequential funnel that stops at the first
failure cannot attribute exclusions, because each criterion's apparent share is
confounded with its position in the pipeline.

### 3.6 Measures

Three characteristics were fixed in advance, each with a smallest effect of
interest (SESOI) used both as the equivalence bound and as the precision target.

**P1 — change breadth**: the number of distinct top-level components touched.
SESOI 0.20 SD. Components are assigned by a deterministic rule (Rule K) that
fixes each repository's source root **once**, from the default-branch tree at the
window end, by an ordered test: `src/`, else `lib/`, else `pkg/`, else a
top-level directory matching the distribution or module name declared in
`pyproject.toml`, `package.json`, `go.mod` or `pom.xml`, else the repository
root. Test, documentation, CI, manifest, vendored and generated paths are
excluded before counting; renames are counted once at the post-rename path. Of
the 18 repositories, two resolve by declared name, three by `src/`, `lib/` or
`pkg/`, and the remainder to the repository root.

**P2 — net change size**: `log1p(|insertions − deletions|)`. SESOI 0.20 SD.
We name this measure precisely because it is **not** total churn: a pull request
adding 500 lines and deleting 500 scores near zero. The measure was frozen before
any result was seen and we retain it unchanged. As a post-hoc diagnostic — not a
preregistered outcome — we report that `log(churn)` and `log|net|` correlate at
0.894 across the population, and that only 0.8% of pull requests have churn ≥ 200
with |net| ≤ 10, so the measure behaves as an adequate proxy for size in this
corpus while remaining, strictly, a measure of net change size.

**P3 — change type**: bug fix versus other. SESOI risk ratio 1.25.

### 3.7 Change-type classification

P3 was originally specified as two human raters mapping each repository's label
vocabulary, with change type then derived from pull-request and linked-issue
labels. That design was abandoned before any rating took place, because label
coverage is confounded with criterion A2 itself: 3.2% of pull requests with a
linked issue are unlabelled, against 43.6% of those without. Restricting the
analysis to labelled pull requests would discard the population precisely where
it differs from the admitted set, biasing the estimate toward the null — that is,
toward the study's own null hypothesis. Five of the first ten repositories
breached the preregistered 30% unclassified threshold.

The replacement is stratified direct classification of pull-request evidence.
Items are drawn `min(cell, 25)` from each repository × admission-status cell,
giving **763 items across 34 non-empty cells**. Two models from different
families — `qwen2.5-coder:14b-instruct` and `llama3.1:8b` — classify each item
independently at temperature zero in a single pass, from a prompt frozen and
hashed before the run. The prompt was calibrated only on a **disjoint 25-item
pilot** drawn from pull requests absent from the worksheet; once the worksheet
was run the prompt was closed.

Classifier input is **de-identified**: a 400-character title and body excerpt and
a sample of changed file paths, with no repository name, pull-request number,
admission status, stratum or URL. This is stricter than the human instrument it
replaces, and deliberately so. A human rater cannot recall a specific pull
request; a model may recall it together with the labels and linked issue that the
design blinds against, and models are documented to recover
SWE-bench-specific information from issue text alone: state-of-the-art models
identify buggy file paths with up to 76% accuracy from issue descriptions
without repository access, against 53% on repositories outside SWE-bench, and
reproduce ground-truth functions with up to 35% consecutive 5-gram overlap
against 18% elsewhere.

Disagreements between classifiers are resolved to `ambiguous` and carried through
the estimator as a bounded interval, computed under both extreme imputations.
They are never adjudicated by a third model and never resolved by inspecting the
item.

**Human-anchor validation.** One human rated the disjoint 25-item pilot under
the same instructions and the same evidence, blind to admission status and to
both model outputs. Agreement with the classifiers was substantial and, on the
binary outcome P3 uses, near-complete: human↔qwen κ = 0.787 (binary κ = 0.918)
and human↔llama κ = 0.725 (binary κ = 0.920), against model↔model κ = 0.728
(binary 0.839). Human–model agreement is therefore at least as high as
model–model agreement, which provides no evidence that model–model agreement is
primarily driven by a shared bias diverging from human judgement. Both models matched
the human on 24 of 25 items on the bug-fix/other distinction. The human also
used `unclear` zero times, as both models did.

### 3.8 Estimation

P1 and P2 are standardised mean differences between population and admitted set.
P3 is a stratum-weighted risk ratio using exact cell sizes from the census, so
that coverage does not depend on any repository's labelling practice.

All intervals are 90% percentile cluster bootstraps **resampling repositories**,
because pull requests are nested within repositories and are not independent. A
pull-request-level bootstrap would produce intervals far too narrow and is
prohibited by the protocol.

## 4 Results

### 4.1 Data construction

Of 24,049 merged pull requests identified in the window, **24,024 (99.90%)** were
mined; 25 fall outside a paging boundary that excludes pull requests created more
than twelve months before the window opened. The conformance audit passed with
zero duplicate pull-request numbers, zero out-of-window rows, zero unresolved
source roots, and file-list truncation on 305 items (1.27%), within the
preregistered 90% coverage requirement.

Figure 1 summarises the construction of the study population, and Table 1 gives
the per-repository breakdown.

After excluding 4,870 bot-authored pull requests and those with no components
after Rule K exclusions, the **population is 15,561**. The attribute-stage
selector admits **1,436 (9.2%)**.

![](figures/fig1_flow.png)

**Fig. 1** Construction of the study population and the admitted set. Bar widths are proportional to counts.

**Table 1** The eighteen sampled repositories, with mined pull requests, population size and attribute-stage admission

| Repository | Language | Kind | Mined | Population | Admitted | Rate |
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
| **Total** | | | **24,024** | **15,561** | **1,436** | **9.2%** |

### 4.2 Distribution shift

**Table 2** Distribution shift on the three preregistered characteristics

| | Population | Admitted | Effect | 90% CI | Half-width | SESOI |
|---|---|---|---|---|---|---|
| P1 components | 1.30 | 1.34 | SMD +0.05 | [−0.058, +0.215] | 0.136 | 0.20 |
| P2 net change size | 3.67 | 4.79 | SMD +0.54 | [+0.405, +0.655] | 0.125 | 0.20 |
| P3 bug-fix share | — | — | RR 1.41–1.52 | [1.307, 1.776] | 0.235 | 0.25 |

All three met the preregistered precision criterion, so the design distinguishes
negligible from meaningful effects on each. Figure 2 plots the estimates against
their thresholds.

![](figures/fig2_effects.png)

**Fig. 2** Effect estimates with 90% repository-clustered intervals. Shaded bands mark the preregistered smallest effect of interest.

**P2 and P3 show meaningful shifts.** Both intervals lie entirely beyond the null
and beyond their smallest effect of interest. Admitted tasks are substantially
larger in net change size than the work they are drawn from, and roughly 1.4–1.5
times more likely to be bug fixes. P3's conclusion holds under **both** extreme
imputations of the 137 ambiguous items, so it does not depend on how ambiguity is
resolved.

**P1 shows no detectable difference, but is a weak instrument.** The measure is
heavily concentrated: **81.1%** of the population touches exactly one component,
12.8% two, and only 5.7% three or more, with a mean of 1.30. A standardised mean
difference on a variable that is constant for four fifths of the data is governed
by a thin tail. The interval meets the precision criterion but not the stricter
equivalence criterion, since its upper bound (0.215) marginally exceeds ±0.20.

We therefore report P1 as *no detectable difference in a measure with little room
to vary*, and explicitly decline to present it as evidence that admitted tasks
are representative in breadth. Whether component count is the right
operationalisation of breadth for repository-level work is a question this result
raises rather than settles.

### 4.3 Robustness

Two repositories supply 54.4% of the admitted set (`bytedance/deer-flow` 31.7%,
`apache/superset` 22.7%). The cluster bootstrap resamples repositories and so
accounts for this in principle; we additionally report leave-one-repository-out
sensitivity, labelled as robustness rather than confirmatory analysis.

- **P2**: SMD ranges **+0.477 to +0.609** across the eighteen fits (full sample
  +0.536). Every value remains well above the 0.20 SESOI.
- **P3**: the lowest bounded risk ratio across all fits is **1.375**, still above
  the 1.25 SESOI.

Both conclusions are stable. `bytedance/deer-flow` admits at 34.4%, the highest
rate in the sample; it is retained because the draw was random and removing a
repository after seeing its influence would be precisely the curation this paper
examines.

### 4.4 Admission is extremely uneven

Admission rates span **0.0% to 34.4%**. Two repositories contribute nothing at
all.

### 4.5 Per-criterion exclusion

Because every criterion is evaluated for every candidate, exclusion can be
attributed to individual criteria rather than to pipeline position.

**Table 3** Exclusion attributable to each attribute criterion, evaluated independently for every candidate

| Criterion | Excludes | Share of population | Excluded-work profile: components / log net size |
|---|---|---|---|
| A1 merged | 0 | 0.0% | — |
| A2 closes an issue | 13,255 | **85.2%** | 1.31 / 3.63 |
| A3 non-empty source patch | 0 | 0.0% | — |
| A4 non-empty problem statement | 13,255 | **85.2%** | 1.31 / 3.63 |
| A5 non-empty test patch | 8,162 | **52.5%** | 1.20 / **2.66** |
| *(whole population)* | 15,561 | 100% | 1.30 / 3.67 |

A1 and A3 exclude nothing, by construction: the population is defined over
merged, source-changing pull requests, so those criteria are already satisfied.
The work is done by A2/A4 and A5.

Two structural observations follow.

First, **A2 and A4 are not independent constraints**. A4's problem statement is
derived from the issue that A2 requires, so the two fail together on exactly the
same 13,255 pull requests. Reported as separate criteria they suggest two
filters; in operation they are one.

Second, and more consequential for interpretation, **A5 excludes systematically
smaller work**. Pull requests failing A5 have a mean log net change size of 2.66
against 3.67 for the population — the largest profile gap of any criterion.

A5 therefore provides a clear mechanism consistent with P2: requiring that a
pull request modify test files preferentially removes smaller changes at the
attribute stage, and contributes to the larger net change size of the admitted
set. We state this as a consistent mechanism rather than an identified cause.
Because the criteria overlap — 85.2% of the population fails A2/A4, and the
A5-failing set intersects it heavily — this decomposition does not isolate A5's
independent marginal contribution to the observed shift, and we do not attempt
to estimate one.

Decomposing the joint structure:

- **870 pull requests (5.6%)** fail *only* A5 — they close an issue and change
  source, but add no test, and would be admitted if the test requirement were
  relaxed.
- **5,963 pull requests (38.3%)** modify both source and tests and are merged,
  yet are excluded *solely* because they lack a GitHub closing-keyword issue
  link. This is the single largest recoverable group in the population: work
  that satisfies every substantive criterion and fails only on linkage
  convention.
- Of the population, 1,436 fail no criterion, 870 fail one, 5,963 fail two
  (A2 with A4), and 7,292 fail three or more.

### 4.6 Mechanism

A2 — and A4, which derives its problem statement from the issue A2 requires — is
the binding constraint.

**Table 4** Repositories with near-zero admission, and their issue-tracking configuration

| Repository | Population | Admitted | A2 fails | GitHub Issues enabled |
|---|---|---|---|---|
| hibernate/hibernate-orm | 1,747 | 0 | 100% | no — external tracker |
| HumanSignal/label-studio | 669 | 0 | 100% | yes |
| BabylonJS/Babylon.js | 1,430 | 10 | 99% | yes |

The mechanism is **not** simply that projects using an external issue tracker are
excluded. Two of these three repositories have GitHub Issues enabled and are
still excluded almost entirely. A2 detects one particular convention — the
GitHub closing-keyword reference that populates `closingIssuesReferences` — so
projects that do not use that convention are excluded whether or not they use
GitHub Issues.

We are careful about the limits of this evidence. It shows that A2 operationalises
a **linkage convention** rather than the presence of a specification. It does
**not** establish that the excluded pull requests possessed adequate
specifications recorded elsewhere. We did not measure specification quality
outside the linkage, and that remains open.

## 5 Discussion

### 5.1 What benchmark scores generalise to

Within the attribute stage, benchmark construction is a filter with measurable
consequences. Admitted tasks are larger and more bug-fix-weighted than the work
they were drawn from, and admission varies by more than an order of magnitude
between repositories.

This does not make benchmark scores wrong. It bounds what they generalise to. A
benchmark assembled this way measures agent performance on a slice of engineering
work with identifiable properties, and reporting those properties alongside the
score is inexpensive. Our results suggest that the slice is weighted toward
larger, bug-fix-shaped changes in projects that link issues in a particular way.

The magnitude is worth stating plainly. Of 15,561 merged, source-changing pull
requests, 13,255 (85.2%) are excluded by a single linkage requirement, and a
further 5,963 of those (38.3% of the population) modify both source and tests
and fail on nothing else. Benchmark construction discards most of the work
available to it, and the largest single group is discarded on a convention
rather than on any property of the change.

We stress again that we measure the first of two filtering stages. Execution-based
filtering requires runnable environments and clean fail-to-pass behaviour, and
may plausibly favour smaller, better-isolated changes. It could attenuate the P2
effect, or reverse it. Nothing here licenses a claim about the distribution of a
complete SWE-bench build.

### 5.2 The shift has an identifiable cause

The per-criterion decomposition points to a criterion whose profile is
consistent with the measured shift. A5 — the requirement that a pull request
modify test files — excludes work whose mean log net change size is 2.66 against
a population mean of 3.67. Small changes are less likely to carry tests, so
requiring tests plausibly contributes to the admitted set being larger. Because
the criteria overlap substantially, we do not claim to have identified A5's
independent contribution, and the decomposition should be read as locating a
likely mechanism rather than apportioning the effect.

This matters for how the result should be read. P2 is not evidence that
benchmark builders made an arbitrary or careless choice. Requiring a test patch
is a deliberate and defensible criterion: without it there is no fail-to-pass
oracle and no way to validate a candidate solution. The point is that a
criterion adopted for a sound methodological reason has a distributional
consequence that has not been reported, and that consumers of benchmark scores
have no way to see.

The same logic applies to A2. Requiring a linked issue is intended to secure a
problem statement — again defensible. Its distributional consequence is the
exclusion of 85.2% of the population, and the complete exclusion of repositories
that document work differently.

### 5.3 Criteria that proxy for convention

The actionable finding for benchmark builders concerns criteria that proxy for
project convention rather than for the property intended. A2 is intended to
secure a problem statement. What it selects is projects that link issues in one
specific way. The consequence is not a marginal reduction in yield: it is the
complete exclusion of repositories whose engineering may be entirely ordinary.

Two mitigations follow directly, neither requiring a change of research agenda.
Builders can report per-repository admission rates alongside the benchmark, so
that consumers can see concentration. And criteria intended to secure a property
can be evaluated against that property rather than against a convention that
usually accompanies it.

### 5.4 What a benchmark consumer can do

The results suggest three things a reader of benchmark scores can do without
waiting for benchmark builders to act.

First, treat the admission rate as a property worth knowing. A benchmark that
admits 9% of available work is making a selection whose direction is not
self-evident, and our results show it is not neutral on at least two
characteristics.

Second, attend to concentration. In our sample two repositories supplied 54.4%
of admitted tasks, and two supplied none. A benchmark score aggregated over such
a set is weighted toward the projects that happen to satisfy its criteria most
often, and those projects may share properties — conventions, size, domain —
that are invisible in the aggregate.

Third, where the question is organisational rather than scientific — *should we
delegate this class of work to an agent?* — the relevant distribution is the
organisation's own, not the benchmark's. The method in this paper applies
directly: reconstruct the population of merged changes, apply the criteria, and
measure the gap. That requires only repository metadata and takes hours rather
than weeks.

### 5.5 Implications for agentic software engineering

Evaluation of AI agents on software-engineering tasks rests on benchmarks
constructed this way, and claims about agent readiness inherit the properties of
the underlying task selection. If admitted tasks are systematically larger and
more bug-fix-weighted than ordinary merged work, then agent performance measured
on them speaks most directly to that kind of work.

This matters for the practical question of delegation. An organisation deciding
which changes to hand to an agent is not choosing from the benchmark's
distribution; it is choosing from its own. The gap between those two
distributions is measurable, and this paper offers a method for measuring it that
any organisation can apply to its own repositories.

### 5.6 Limitations of the present measurement

Two limitations bear directly on how far the discussion above can be taken.

The measurement covers the attribute stage only, as stated throughout. The
direction of the execution stage's contribution is genuinely unknown to us:
requiring a runnable environment and clean fail-to-pass behaviour could favour
small, well-isolated changes and offset P2, or could favour mature,
well-tested projects and reinforce it. Extending the method to that stage
requires per-repository environment construction, which is expensive but not
conceptually difficult, and is the obvious next study.

The measurement also covers one benchmark's criteria. SWE-bench Lite, SWE-bench
Verified and SWE-Bench++ apply additional or different filters, and a criteria
set that bounds changed files — as Lite does — would plausibly move P2 in the
opposite direction to the one we observe. Our protocol anticipated this by
recording the full criterion vector for every candidate, so alternative criteria
sets can be evaluated against the same locked population without re-mining. We
report only the confirmatory selector here.

## 6 Threats to Validity

**Construct — the attribute stage only.** We execute A1–A5 from SWE-bench's own
collection code but do not run execution-based filtering. Our admitted set is a
superset of a complete build, and the omitted stage may act in the same direction
or the opposite one. All findings are scoped accordingly, in the title, abstract,
research question and results.

**Construct — P1's operationalisation.** Component count is concentrated at one
for 81.1% of the population. The measure has little room to detect a shift, and
our P1 result should be read as uninformative about breadth rather than as
evidence of similarity.

**Construct — P2's definition.** `|net_loc|` is net change size, not total churn.
The frozen measure is retained; the churn correlation (0.894) and the 0.8%
pathological rate are reported as post-hoc diagnostics rather than preregistered
outcomes.

**Construct — P3's instrument.** P1 and P2 are programmatically measured; P3 is
an evidence-bounded automated classification by two frozen models. Inter-model
agreement was substantial (Cohen's κ = 0.721 across eight categories, 0.894 on
the binary outcome) and stable against the pilot's 0.73. However, both models
returned **zero** `unclear` labels across 763 items, for a category that exists
precisely for insufficient evidence. The prompt was not adjusted to induce `unclear`, because tuning after observing
behaviour would forfeit pre-commitment.

A human validation anchor on the disjoint 25-item pilot addresses both concerns
in part. Human–model agreement (κ = 0.787 and 0.725 across eight categories;
0.918 and 0.920 on the binary outcome) equals or exceeds model–model agreement
(κ = 0.728). This provides no evidence that model–model agreement is primarily
driven by a shared bias diverging from human judgement, though with one rater on
25 items it cannot establish the absence of one. The human independently used `unclear` zero times, suggesting
that the category went unused because the supplied evidence was sufficient
rather than because the models were miscalibrated. The anchor is one rater on 25
items and cannot rule out subtler systematic error at the scale of the full
763-item classification.

**Internal — clustering.** Percentile cluster bootstraps can be anti-conservative
with few clusters, and eighteen is modest. The preregistered gate was
precision-based, so interval width was a design target rather than an
afterthought, but the caution stands.

**External — generalisation.** Findings describe permissively licensed, popular
open-source repositories on GitHub with at least 200 merged pull requests in the
window. They do not describe proprietary engineering, small projects, or
ecosystems outside the four languages sampled.

**Internal — boundary.** Pull requests created before 2024-08-01 were not paged;
0.10% of the manifest population is unaccounted for at that boundary.

## 7 Reproducibility

Every result is reproducible from a released dataset with a recorded SHA-256
(`792304e0…`), together with the frozen protocol, the amendment log, both
repository manifests including every candidate examined and every rejection
reason, the classifier prompt and raw outputs, and the analysis scripts.

### 7.1 Instrument defects found by conformance auditing

Five defects in our own instrumentation were found by conformance auditing
**before the corresponding outcomes were inspected**, and each was corrected and
recorded in the amendment log. We report them because a study of selection bias
should be explicit about the ways its own instrument could manufacture one.

1. **Component basis derived from the wrong artefact.** The source root was
   initially computed from a pull request's changed-file list rather than the
   default-branch tree, and could vary *between pull requests within one
   repository*. All affected data were discarded and re-mined.
2. **Root-resolution failure indistinguishable from a valid result.** A failed
   commit lookup returned the same null as a legitimate resolution to the
   repository root, silently converting a measurement failure into a valid Rule K
   outcome. Resolution failure now blocks mining of the affected repository.
3. **Commit-first mining.** The original design excluded an entire repository
   through an artefact of merge convention and inflated the denominator with
   automation commits. Replaced by pull-request-first mining.
4. **Sequential funnel.** Recording only the first failing criterion made
   per-criterion exclusion unattributable. Replaced by evaluating every criterion
   for every candidate.
5. **Label-derived change type.** Confounded with criterion A2, as described in
   §3.7. Replaced before any rating.

Defects one, two and five would each have produced a plausible-looking but wrong
result. Their discovery is an argument for conformance auditing against a frozen
protocol, and against treating an instrument's output as ground truth because it
looks reasonable.

## 8 Conclusion

Applying the attribute stage of SWE-bench's published construction criteria to a
defined population of 15,561 real merged changes admits 1,436 tasks (9.2%) that
differ systematically from their source: substantially larger in net change size
and materially more bug-fix-weighted, with admission rates spanning 0.0% to 34.4%
across repositories and driven principally by a criterion that operationalises an
issue-linking convention. Component breadth shows no detectable difference, on a
measure with little room to vary.

Within the attribute stage, benchmark construction is not a neutral sampling
process. Whether the same holds once execution-based filtering is applied is the
obvious next measurement, and the method here extends to it directly.


## Declarations

**Data Availability.** The replication package — frozen protocol and amendment
log, repository manifests including every candidate examined and every rejection
reason, the complete mined dataset (18 JSONL files, 24,024 pull requests) with a
recorded SHA-256 of `792304e0a514a3bf0d1f09ddd30201f9cfa81b500be6efb763c396c54d3483df`,
the frozen classifier prompt and raw model outputs, the human validation anchor,
and all analysis scripts — is archived at [DOI to be inserted on deposit]. Every
result in this paper is reproducible from that archive.

**Funding.** No funding was received for conducting this study.

**Competing Interests.** The author declares no competing interests.

**Author Contributions.** The author designed the study, implemented the mining
and analysis pipeline, conducted the analysis, and wrote the manuscript.

**Ethics Approval.** Not applicable. This study analyses publicly available
repository metadata from permissively licensed open-source projects and involves
no human participants or personal data.

## References

Baltes S, Ralph P (2022) Sampling in software engineering research: a critical
review and guidelines. Empir Softw Eng 27(4):94.
https://doi.org/10.1007/s10664-021-10072-8

Jimenez CE, Yang J, Wettig A, Yao S, Pei K, Press O, Narasimhan K (2024)
SWE-bench: can language models resolve real-world GitHub issues? In: Proceedings
of the 12th International Conference on Learning Representations (ICLR 2024)

Liang S, Garg S, Zilouchian Moghaddam R (2026) The SWE-bench illusion: when
state-of-the-art LLMs remember instead of reason. In: Proceedings of the
IEEE/ACM 48th International Conference on Software Engineering: Software
Engineering in Practice (ICSE-SEIP 2026).
https://doi.org/10.1145/3786583.3786882

OpenAI (2024) Introducing SWE-bench Verified.
https://openai.com/index/introducing-swe-bench-verified/. Accessed 10 Sep 2026

SWE-bench project (2024) Collection code, `swebench/collect`. MIT licence.
https://github.com/SWE-bench/SWE-bench. Accessed 10 Sep 2026

Wang L, Ramalho L, Celestino A, Pham PA, Liu Y, Sinha UK, Portillo A, Osunwa O,
Maduekwe G (2025) SWE-Bench++: a framework for the scalable generation of
software engineering benchmarks from open-source repositories. arXiv:2512.17419

Yu B, Zhu Y, He P, Kang D (2025) UTBoost: rigorous evaluation of coding agents on
SWE-Bench. arXiv:2506.09289

