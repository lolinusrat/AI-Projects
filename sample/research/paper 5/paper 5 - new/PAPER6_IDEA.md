# Paper 6 (reserved) — evaluation-suite staleness in production LLM systems

**Reserved 8 Sep 2026.** Not to be worked on until Paper 5 clears feasibility.

## Question

Do evaluation suites co-evolve with the systems they evaluate? When an
LLM-integrated application changes its model, prompts, retrieval configuration,
tools or guardrails, does its evaluation suite change too — and if not, how
stale does it get?

## Why it is open (as of the 8 Sep 2026 check)

Established, so not claimable:

- behavioural drift from silent provider updates — Chen et al. (GPT-4 direct
  execution 52% -> 10% in three months, no version change), Ma et al.;
- **negative flips** — Echterhoff et al.: instance-level regressions despite
  aggregate improvement;
- behavioural fingerprints / semantic versioning — Liu et al.;
- LLM-generated test suites degrade under software evolution — arXiv 2603.23443
  (8 LLMs, 22,374 variants; pass rate to 79%, branch coverage to 69%).

The governance framing is taken by **arXiv 2604.27789** (Chishti, Oyinloye, Li,
NTNU, 30 Apr 2026) — production contracts, risk-category regression suites,
compatibility gates. But it is a **short position/framework paper with
exploratory validation only**, and it explicitly lists as open: how to build
effective test suites systematically, how to set thresholds under
non-determinism, how to detect and explain drift.

**Open:** nobody has mined real LLM-application repositories to measure whether
evaluation suites evolve alongside model / prompt / retrieval / guardrail
changes, nor quantified undetected regressions attributable to suite staleness.

Score at the check: **~6/10** — tied with Paper 5, lost on readiness only.

## Method sketch

Mine LLM-integrated repositories; identify component-change events (model
identifier, prompt files, retrieval config, tool schemas, guardrail config) and
evaluation-artifact changes; measure whether eval changes accompany component
changes, and the lag when they do. Template: **Prompting in the Wild**
(arXiv 2412.17298) — 1,262 prompt changes across 243 repositories, of which
only 21.9% were documented in commit messages. A reviewer will read Paper 6 as
extending it, so position against it deliberately.

## Risks

- **Naming.** "Test debt" and "configuration debt" already exist in the ML
  technical-debt literature (Sculley et al.). Do not claim "evaluation debt"
  without checking.
- **Competition.** 2604.27789 is a short April framework paper from NTNU; the
  same group is the obvious candidate to publish the empirical follow-up. If
  Paper 6 matters, sketch the mining design early even if execution waits.
- Identifying "the evaluation suite" in a repository is not trivial and needs an
  operational definition before mining.

## Programme fit

Paper 5 — sampling validity of coding-agent benchmarks: does our evaluation
evidence represent the work we care about?
Paper 6 — temporal validity of enterprise AI evaluation: does it still represent
the system we are running?
