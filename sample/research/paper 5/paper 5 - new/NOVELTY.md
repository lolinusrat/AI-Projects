# Paper 5 (new topic) — hard novelty check, 8 Sep 2026

Topic assessed: *Predicting Resource Consumption of AI Coding Agents: A
Pre-Execution Empirical Study* — external pre-execution prediction of agent
token spend from execution-independent task/repo characteristics, with
calibrated intervals, evaluated for budget-overrun control.

## Verdict

**~3/10 as framed. ~5-6/10 for the narrow residual.** The problem statement,
the motivation, the RQ1 finding, the RQ2 comparison and the RQ3 interval
machinery are all published. One of the four collisions is three weeks old.

## Collisions

| Work | What it takes |
|---|---|
| Bai et al., arXiv 2604.22750 (Apr 2026, Michigan/Stanford/All Hands/DeepMind/MSFT/MIT) | The problem statement verbatim: "Can we predict token consumption before a task is executed?" Same motivation (budget caps, pricing tiers, early alerts, approval before expensive runs). Self-prediction baseline r=0.04-0.39, systematic underestimation. Also: expert-rated difficulty aligns only weakly with token cost. |
| **Smékal, arXiv 2608.25399 (26 Aug 2026, Stanford) — BLOCKING** | Spec characteristics -> token spend (RQ1). External (non-self) hierarchical Bayesian predictor (RQ2). 90% credible intervals + "budget multiplier for 90% coverage" = 1.7-1.9x (RQ3). Head-to-head against Bai's self-prediction on Bai's metric. **And a negative result for exactly this design: prediction from task info alone = 161% median error, r=0.08, "no better than a model's own estimate". One $0.11 probe run -> 36% error, r=0.72.** |
| Ge et al., arXiv 2604.00594, COLM 2026 (Agent Psychometrics) | The *method*: external pre-execution predictor from issue statement + repo state + tests + solution features (IRT + linear), generalising to held-out tasks, benchmarks, unseen LLM-scaffold pairs. Label is success, not cost. |
| BAGEN, arXiv 2606.00198 | "Calibrated intervals on agent budget, then act": progressive interval estimation (upper/lower bounds on remaining budget), 5 agents x 4 envs incl. SWE-bench, over-optimism/underestimation analysis, early stop saves 28-64% tokens. In-flight and self-estimated. |

## Method novelty is zero in the adjacent field

LLM-serving output-length prediction has done "cheap external proxy predicts
token count from the prompt, with uncertainty, to drive a decision" for years:
S3 (DistilBERT length buckets), SSJF, PO/self-perception; 2026: entropy-guided
length prediction (ICLR 2026, 2602.11812), heavy-tailed prompt-conditioned
length distributions (2604.07931), uncertainty-aware length predictions for
scheduling (2604.00499), tail-aware scheduling (2606.18431). Also
prediction-assisted pricing/admission with stochastic token consumption
(2609.00710) and conformal constrained policy optimization for cost-effective
agents. Only the unit of analysis (repo-level agentic task) differs.

## What survives

Smékal is n=5 tasks, one model (Kimi K3), synthetic SWE-bench spec variants,
and his no-probe predictor uses **no task features at all** — shared shape plus
zero level information. He flags it: "our method ... omits any effect of
task-specific prompt sensitivity. We leave this to future work."

So the open question is narrow and falsifiable:

> Can a feature-based external predictor recover the task *level* that
> Smékal's probe run buys — i.e. approach r~0.72 without paying for an
> execution — and does that support a better budget-overrun decision than
> historical baselines?

Second residual: nobody evaluates the pre-execution **decision** for coding
agents (overrun classification at a budget threshold, routing regret) against
trivial baselines. BAGEN did the decision but in-flight; Smékal did coverage
but not a decision/utility evaluation.

## Threats that sink it at review

1. The only published test of the core hypothesis reports r=0.08. A replication
   at r~0.2 is a negative result, not the proposed paper.
2. Bai: human-perceived difficulty tracks token cost only weakly. RQ1 features
   are largely proxies for human-perceived difficulty.
3. Irreducible noise ceiling: 30x run-to-run variance on the same task (Bai);
   x1.34 spread on an identical spec, spread scaling with the mean (Smékal).
   Point prediction is structurally limited; log space + quantiles mandatory.
4. Cost is not a property of the task but of task x model x scaffold x context
   policy x cache state. Smékal: at 96.3% cache hit rate, output tokens are
   2.7% of tokens and 51.1% of spend. Cross-configuration transfer is the hard
   part and "model/configuration as a feature" hides it.
5. Cost of running it: an SWE-bench Verified agent evaluation run is $350-500
   (Ge et al.). This needs frontier-model trajectories at scale, unlike the
   previous topic.

## Reframings worth considering

- **A. The head-to-head the field lacks** — feature-based vs probe-calibrated
  vs self-prediction, same tasks, same metric, plus overrun-decision
  evaluation. Honest, incremental, may lose to the probe.
- **B. Move the unit off the benchmark** — Smékal's own stated future work:
  "real workflows, where task difficulty varies more widely and specifications
  can be collected from engineers rather than constructed". Real backlog items
  in real repos is a different and defensible dataset, and the setting where
  the FinOps claim actually bites.
- **C. Make the decision the contribution, not the accuracy** — given that cost
  is measurably hard to predict and variance is largely irreducible, what
  control policy (approve / route / cap / pay for a probe) minimises regret?
  Inverts "can we predict" (answered: barely) into "what do you do when you
  can't". Least occupied. Note it repeats the pattern from the old topic: the
  phenomenon gets claimed fast, the decision consequence does not.

## Verified references
- arXiv 2604.22750 — Bai et al., How Do AI Agents Spend Your Money?
- arXiv 2608.25399 — Smékal, Can your AI agent be cheaper? (**closest work**)
- arXiv 2604.00594 — Ge et al., Agent Psychometrics (COLM 2026)
- arXiv 2606.00198 — BAGEN: Are LLM Agents Budget-Aware?
- arXiv 2602.11812 (ICLR 2026), 2604.07931, 2604.00499, 2606.18431 — output-length prediction / scheduling
- arXiv 2609.00710 — prediction-assisted pricing and admission
- arXiv 2609.04681 — agentic SDLC cost economics (position/synthesis, no model)

---

# Second check (8 Sep 2026) — the admission/control-policy topic

Question put: has anyone compared execute / block / route / probe / budget-cap
policies using utility or regret on coding-agent workloads, and does public
trajectory data support offline policy evaluation?

## Test 1 — novelty: WEAK PASS, ~5/10 (below the 6-7 hoped)

**Correction to the first check.** I wrote that nobody evaluates the
pre-execution coding-agent decision/utility problem against simple baselines.
That was too generous. Two papers sit very close.

| Work | Owns | Leaves |
|---|---|---|
| **MetaRoute-Bench, arXiv 2608.00107 (Aug 2026)** | Pre-execution meta-decision policy comparison, offline, 8 policies incl. always-X / random / static rules / adaptive, explicit utility U=S-0.025K-0.0015L, 43,200 traces, open artifacts | Executor is a **hand-specified synthetic** execution model; 180 **synthetic** profiles; domains are data analysis / research / doc processing, **not coding**; no budget-overrun or admission framing |
| **MCPP, arXiv 2605.06110 (May 2026, BIT + Xiaohongshu)** | Objective = maximise **constrained completion probability under explicit budget + deadline**; offline evaluation built from **empirical execution profiles via large-scale rollouts**; model choice + rollout width as levers; Uniform (static pre-execution budget split) and Retry baselines; CodeFlow = code-generation workflows | **Online** closed-loop replanning inside a subtask DAG, not a pre-execution admission decision; CodeFlow subtasks, not repo-level agent runs; no probe / approval / reject action |
| Cascades, arXiv 2605.06350 (May 2026) | Decision-theoretic cost-quality frontier, shadow prices. Key result: **a pre-generation router beats the best cascade on 4/5 benchmarks because cascades pay the cheap model before deciding** — a direct prior against "probe first" | Single-turn benchmarks (MATH/MMLU/TriviaQA/SimpleQA/LiveCodeBench). No agentic coding. Actions are escalate / don't — **no abstain or probe** |
| SeqRoute 2605.25424 | Global budget-aware sequential routing, offline RL | Single-turn queries |
| BAGEN 2606.00198 | Interval estimation + early stop, 28-64% savings | In-flight, self-estimated |
| Applied Compute (industry blog) | Trained agentic router on held-out SWE-bench Verified; ~76% pass at ~25% less cost | Routing only; no admission/probe/approval; not peer reviewed |
| 2606.04056 | Catalog of 63 agent budget-overrun incidents | Mitigation is a Rust type system, not a policy comparison |

**What is left:** nobody runs the pre-execution policy comparison on **real
logged repo-level coding-agent trajectories**. MetaRoute-Bench uses a synthetic
executor; MCPP uses subtask profiles. That gap supports a sharper claim than
"we propose policies":

> Policy comparisons built on synthetic execution models overstate achievable
> savings; evaluated on real logged coding-agent runs, the policy ranking
> changes.

That is replication-and-refutation, which is cheap, defensible, and hard for a
reviewer to call incremental. ~6/10. The plain "we compare admission policies"
framing is ~4-5/10 because MetaRoute-Bench did the frame.

## Test 2 — data: PASS, with one real methodological limit

**`loong0814/openhands_trajectories` (HuggingFace) — verified.**
15 tar.gz, 41.9 GB, named `<model>_4runs.tar.gz` plus `_mini` variants at
65-98 MB. Models: claude-sonnet-3.7 / 4 / 4.5 (+ a v2), gpt-5, gpt-5.2,
gemini-3-pro-preview, kimi-k2, qwen3-coder-480b.

So: **~8-9 models x ~500 SWE-bench Verified tasks x 4 runs ~= 16-18k real agent
runs** with token counts, cost and resolution outcome, one scaffold (OpenHands).
That is exactly `task -> model -> actual consumption -> success` with repeats,
and it makes offline policy evaluation near-free.

Caveats, all real:
- GitHub `LongjuBai/agent_token_consumption_analysis` **intentionally does not
  track processed CSVs** — scripts only (`dataset/`, `analysis/`,
  `self_prediction_analysis/`). You rebuild per-instance data yourself.
- HF dataset viewer is broken (SplitsNotFoundError); no README; **license not
  stated on the dataset** (site is CC-BY-SA 4.0). Check before building on it.
- **4 runs per cell cannot support a per-task P90.** Any calibrated-interval
  policy must pool across tasks or model the distribution parametrically. This
  is the sharpest methodological threat and it must be designed around, not
  discovered later.
- Single scaffold, SWE-bench Verified only. No enterprise workload, so the
  FinOps motivation stays motivation, not finding.
- Start with the `_mini` files (65-98 MB) to check fields before pulling 41.9 GB.

## Applying the stopping rule

Data test: passes clearly. Novelty test: passes only at ~5/10 plain, ~6/10 in
the refutation framing — below the 6-7/10 bar set for preferring this over
requirements-defect decomposition, and the two nearest papers are 4 and 1 month
old in an area with several groups working.

Recommendation recorded: **the novelty test does not clearly pass at the bar
set, so under the stated rule requirements-defect decomposition becomes Paper
5.** The one thing that would justify overriding that is the real-trajectory
refutation angle plus the fact that the data cost is near zero.

---

# Third check (8 Sep 2026) — specification sufficiency frontier

Question put: what intent must be explicit vs recoverable from repo context;
minimum sufficient specification; sufficiency frontier across models.

## Verdict: FAILS. ~3/10. The exact experiment is published.

## The blocking paper is one we already have: Smékal, arXiv 2608.25399

The same paper that closed the cost topic **is a specification ablation study**.

- Specs built from the **GitHub Spec Kit template**, eight sections: header,
  user story, acceptance scenarios (Given/When/Then), edge cases, functional
  requirements, key entities, success criteria, assumptions.
- Ten variants: full, **seven removing one section each**, two partials
  (`minimal` = header + user story; `contract` = header + requirements +
  success criteria), plus two anchors (raw failing-test output; oracle
  containing the solution).
- 5 SWE-bench Verified tasks x 11 specs x 3 thinking efforts, 2,700 runs.
- **Table D1 is the proposed per-element ablation table**: Δcost, Δturns and
  **Δsolve rate** per removed section, each with 90% credible intervals.

Result, and it is a null:

| removing | Δ solve rate (pts) |
|---|---|
| everything except the user story | −1.9 [−7.4, +3.6] |
| everything except requirements + success criteria | −1.5 [−7.0, +4.0] |
| acceptance scenarios | −0.2 [−5.6, +5.1] |
| functional requirements | −0.1 [−5.5, +5.2] |
| edge cases | +0.5 [−4.8, +5.8] |
| success criteria | −0.6 [−6.0, +4.8] |

"Specification had no credible effect on solve rate: the 90% credible interval
for every section removed [lies] within 7.5 points of zero."

So RQ1 and RQ2 have been run with the exact instrument proposed, and the
hypothesised frontier (43 -> 67 -> 82 -> 88 -> 87 -> 81) is **contradicted by
the only existing data**. Smékal also finds spec sensitivity is a property of
the task (13% to 115% across five tasks) — the S*(M,C,T) intuition, partly
observed.

## The non-monotonic result is also published: arXiv 2604.24712

*When Prompt Under-Specification Improves Code Correctness.* Deletes explicit
constraints (bounds, ordering rules, preconditions) plus lexical-vagueness and
formatting mutations; HumanEval + LiveCodeBench; 12 models (6-34B, GPT-5-mini,
Claude Sonnet 4). Finds:

- under-specification **can improve** correctness; 47 problems improve
  consistently across models;
- **specification richness acts as a buffer** — ~12% drops on sparse HumanEval
  nearly cancel on rich LiveCodeBench (ratio 0.89-0.99) through redundancy;
- mechanism: deletions disrupt retrieval cues anchoring models to memorised
  wrong solutions.

That is the insufficient/excessive boundary, with a mechanism, across 12
models. Caveat: single-function generation, not repository-level agents.

## Citation corrections

Both cited URLs were chatbot-sourced (`utm_source=chatgpt.com`), one on
`arcxiv.org`, a scraper. Verified independently:

- **SWE-RPG, arXiv 2608.09072** — real. Zhou, Chong, Kim, Peng, ... **David Lo**
  (SMU), 10 Aug 2026. 163 tasks (113 bug fixes, 50 features), 3 agents x 6
  backends, 31.5% avg resolved, implicit-requirement recovery 24.5-46.0% of
  runs. **No ablation.** The characterisation was accurate.
- **AGENTS.md, arXiv 2602.11988** — real. AGENTbench, 138 instances, 12 niche
  Python repos, 4 agents. **The characterisation was half wrong:**
  LLM-generated context files −3%, but **developer-written files +4%**. Both
  raise cost >20%. So "more repository instruction reduces success" does not
  hold as stated, which weakens the second leg of the proposed tension.

## Crowded neighbourhood

Asuka-Bench 2606.05920 (underspecified intent + multi-round refinement),
ClarifyCodeBench 2607.00711 (ambiguous requirements, annotated clarification
questions, ambiguity types), AssumptionMiner 2607.22898 (180 tasks, implicit
assumptions), 2607.01953 (semantic collapse under underspecification),
Spec Kit Agents 2604.05278 (128 tasks; Discovery-only / Validation-only
ablations of the Spec Kit workflow), BeSpec 2607.02949.

## What survives, and why it is not enough

Genuinely open: **cross-model specification ablation at repository level.**
Smékal is one model (Kimi K3); 2604.24712 has 12 models but single-function.
Also open: ablating **semantic classes of intent** (business rules,
compatibility, safety constraints) rather than **template sections**. ~5/10.

But the feasibility is worse than the cost topic:

- To overturn a published null you need power. Smékal's intervals are ±5-7
  points at 5 tasks x 1 model x 2,700 runs. Detecting a 5-point effect across
  ~8 spec conditions x 3 model families needs thousands of frontier-agent runs.
- **The free-data escape does not transfer.** Bai's 16-18k logged runs use the
  original SWE-bench problem statement only — one prompt per task. Specification
  ablation requires generating new runs. Full cost, no offline shortcut.

## Note on the fallback

Requirements-defect decomposition was the designated fallback, but it draws on
the same literature that just closed this one — SWE-RPG, ClarifyCodeBench,
AssumptionMiner and 2604.24712 all bear on it. It must be re-checked before
being treated as safe.

---

# Fourth check (8 Sep 2026) — risk-adaptive evaluation ("how much evaluation is enough?")

## Verdict: FAILS. ~3/10 against a 7/10 bar. Both halves are occupied.

## Half 1 — the statistical half is one paper, and it is the proposed paper

**Arviv, Greenewald, Perlitz, Mulian, Shmueli-Scheuer, Choshen (IBM Research),
arXiv 2607.08522, 9 Jul 2026 — *Stop Guessing When to Stop Testing: Efficient
Model Evaluation with Just Enough Data*.**

- Adaptive evaluation by **group sequential testing** (Pocock spending
  function), six stopping rules: efficacy, equivalence, precision, threshold
  crossing, futility, diminishing returns.
- Explicitly supports the **deployment decision** — "confirming meaningful
  performance improvements before production updates".
- **Baselines are the proposed three arms**: full evaluation (14,400 examples)
  vs fixed-size practitioner heuristic (~200/dataset, 1.2K) vs adaptive.
- **Measures the proposed tradeoff**: 80% cost reduction at a ±2.5-point CI;
  fixed-size succeeds on 55% of pairwise comparisons vs 76% adaptive; adaptive
  uses 30% of the sample budget.
- Only omission: no risk tiers.

Supporting cluster, all 2026: arXiv 2608.14425 *Knowing When to Stop: Bayesian
Optimal Stopping for LLM Evaluations*; OptStop (precision-based adaptive
stopping, Bayesian credible-interval width); CITE arXiv 2605.05873
(anytime-valid inference); IRT/Fisher-information adaptive item selection
cutting items up to 90%; CASPER arXiv 2608.00378 (change-aware slice
prioritisation for **regression testing of LLM systems under execution
budgets**); RiskBlend arXiv 2608.27704 (**risk**-signal test input
prioritisation under budget).

CASPER and RiskBlend matter most: they already join *risk/change signals* to
*budget-constrained regression detection*, which is the proposed contribution
minus the governance vocabulary.

## Half 2 — the governance half is standards work plus the killed topic

Risk tier -> required assurance depth is the explicit content of ISO 42001 risk
tiering ("what each tier demands in assessment depth, human oversight,
monitoring, gate approvals and review cadence") and the EU AI Act's four tiers.
A journal framework (MDPI *Information* 17(3):263, Risk-Based AI Assurance)
reportedly computes an **assurance index compared against tiered thresholds
that increase with governance risk** to make deployment decisions — i.e. the
proposed Risk + Evidence -> Required Depth mapping. *Direct verification
blocked: mdpi.com returned HTTP 403. Confirm before citing.*

## The decisive problem: this is the original Paper 5's graveyard

`Risk + EvaluationEvidence -> RequiredEvaluationDepth` is the abandoned
Evidence-Calibrated Autonomy construct with "autonomy" replaced by "evaluation
depth". The first novelty file already recorded:

- **GAIE, arXiv 2606.22484** — tiers by risk, "each tier defines required
  **evidence artifacts**", confidence threshold with fail-safe, evidence gating
  at the approval gate. Recorded there as closing the closed-loop candidate.
- **TD Commons defensive publication** on risk-adaptive autonomy — already
  burned the *name* "risk-adaptive".

So the surviving sliver is: make an existing stopping rule's threshold a
function of an existing risk taxonomy. That is a parameterisation, not a
contribution. ~3/10.

## Preliminary read on the stated fallback (guardrail assurance)

Not a full check, but the early signal is poor. Multi-axis guardrail evaluation
is already articulated and partly executed, including in industry benchmarks:
Artificial Analysis publishes a guardrail benchmark on **safety, refusal and
latency**; ML6 publishes enterprise guardrail FPRs (6.9% AWS to 15.5% Google);
arXiv 2502.15427 systematically benchmarks guardrails against prompt-input
attacks; XSTest and OR-Bench own over-refusal; and the design principle
"measure false negatives, false positives, latency and cost together" is stated
outright in practitioner benchmarks. Expect ~3-4/10 on the framing as written.
Check it properly before committing.

---

# Fifth check (8 Sep 2026) — specification-oracle gap

Claim tested: align real change requests with executable behavioural
requirements from tests; quantify explicit vs implicit/unstated; implications
for coding-agent evaluation.

## Verdict: ~4-5/10 as framed. ~6/10 under one specific reframing.
## Best candidate so far, but the headline measurement already has a number.

## The blocking paper is SWE-RPG — and it goes deeper than the abstract shows

Extracted the full text (2608.09072, SMU/Monash/DGIST/CUHK/NCSU/CityU/HKUST/HKU,
David Lo, 10 Aug 2026). Beyond the explicit/implicit distinction already known:

- Per task it constructs **requirement-level clarification ground truth** that
  "makes implicit requirements explicit", mining "implementation-critical
  implicit requirements".
- Reports **"# of Implicit Clarification Points: 4.53 / 8"** — i.e. ~57% of
  requirement points per task are implicit. That is RQ1's headline number,
  already published.
- **Two authors independently review every clarification reference** — the
  human validation the proposed study would need.
- Built by screening 2000+ issue-PR instances down to 163.
- Already reports the RQ4-style link: implicit-requirement recovery is the
  bottleneck in 24.5-46.0% of agent runs.

So RQ1 is largely occupied and RQ4 is partly occupied.

## Supporting occupation

- **SWE-bench Verified (OpenAI, 2024)** — 93 developers annotated 1,699 samples
  for exactly two things: whether the **issue description is underspecified**,
  and whether **F2P tests are unfair / test behaviour not in the issue**. The
  phenomenon is the reason the benchmark exists.
- **SWT-Bench / TDD-Bench / Otter / Issue2Test** — generate reproduction tests
  from the issue and check F2P. This is an alternative operationalisation of
  "is the tested behaviour recoverable from the request?", though framed as a
  model-capability claim, and confounded by model capability.
- **MSR 2026, *The Value of Effective Pull Request Description*** (10.1145/3793302.3793368)
  — 80,000 PRs; only **13.66%** of PRs containing tests mention them in the
  description. Establishes both the adjacent finding and that this study genre
  lands at MSR.
- **Benchmark-validity cluster**: UTBoost (stronger tests shift rankings in
  25-41% of cases), SWE-ABS, Saving SWE-Bench (2510.08996), reports of ~19.78%
  of "solved" cases semantically wrong and success falling 12.5% -> 4% after
  correcting leakage/weak tests. The *implication* the paper would draw is
  already well claimed.
- **Ambig-SWE 2502.13069**, ClarifyCodeBench, AssumptionMiner — underspecificity
  plus clarification.

**Not a collision:** *Building to the Test* (2606.28430, Microsoft) measures
where passing behaviour lives (library vs inlined demo) on a custom 18-run
Angular corpus. It does not quantify spec-to-test alignment.

## What genuinely survives

| Piece | Score |
|---|---|
| Real change requests are underspecified relative to their tests | 1/10 |
| Requirement-level explicit/implicit proportion | 2-3/10 — SWE-RPG: 4.53/8 |
| Gap predicts agent failure | 3/10 — SWE-RPG: 24.5-46% of runs |
| Taxonomy of **which behaviour classes** go unstated | 5/10 — appears open |
| Change characteristics predicting gap size (RQ3) | 5-6/10 — appears open |
| **Oracle-grounded** (FAIL(scaffold) AND PASS(reference)) rather than patch-grounded derivation | 5/10 — a genuinely different instrument |
| **Base rate on unfiltered real changes** | **6/10 — the strongest piece** |

## The reframing that makes this worth doing

SWE-bench Verified **removed** underspecified tasks. SWE-RPG **screened** 2000+
instances down to 163. Every number in the literature is therefore conditioned
on a curated sample that selected against the phenomenon. Nobody reports the
**population base rate on unfiltered, post-cutoff real changes**.

> Coding-agent benchmarks are filtered to remove exactly the tasks where the
> specification-oracle gap is largest. Agent capability is therefore measured
> on an unrepresentative slice of real engineering work. Here is the unfiltered
> base rate, and here is what it implies for delegation readiness.

That is a claim the miner can support and that a benchmark-download cannot.
Position against SWE-RPG as the closest work and cite its 4.53/8 as the
curated-sample comparator — the contrast *is* the contribution.

## Feasibility risks, stated plainly

1. **Annotation is the credibility crux.** The explicit / implied / unstated
   judgement is exactly what SWE-RPG had two authors review. A single
   part-time researcher needs a defensible inter-rater protocol; note the
   existing rater-quarantine problem on paper 1.
2. **LLM-as-annotator is circular here.** Using an LLM to judge what an agent
   could infer from the request makes the measurement depend on the capability
   being studied. If used, it needs a human-validated subsample and the
   circularity addressed head-on.
3. **"Implied" is not observable from artifacts alone.** The three-way scheme
   needs an operational definition that does not collapse into annotator
   intuition.

---

# Sixth check (8 Sep 2026) — selection bias in coding-agent benchmarks

Two parts: novelty of the population-vs-curated comparison, and whether the
existing miner can actually reconstruct the funnel.

## Part 1 — novelty: ~6/10 stands, with one correction

No paper found performing the population -> curated distribution comparison
with characteristics of the excluded work. The reframing survives.

**Correction to the assessment: attrition RATES are already published.**
SWE-Bench++ (arXiv 2512.17419) reports its own funnel — **137,048 candidate PRs
-> 28,513 (20.8%)** surviving environment synthesis and state-differential
oracle extraction, broken down by language: **Python 41%, Java 27%, C++ 9.5%**.
SWE-bench Verified reports 1,699 annotated -> 500 retained; SWE-RPG 2000+ ->
163; the Turing set 2000+ -> 500.

So "how much is lost" is reported, sometimes with a language breakdown. The
novelty must rest entirely on **what kind of engineering work is lost** —
the distribution shift and the selection mechanism, never the attrition rate.
Any framing that leads with a headline eligibility percentage will be met with
SWE-Bench++'s 20.8%.

Methodological framing already exists too: Baltes & Ralph, *Sampling in
Software Engineering Research* (arXiv 2002.07764), and the mining-GitHub
sampling-bias literature. Cite, don't rediscover.

## Part 2 — feasibility audit of the existing miner: PARTIAL. Rebuild needed.

Inspected `pilot/runs/mining_funnel.json`, `validation_funnel.json` and
`corpus_feasibility.md` directly.

**What exists and is reusable**

- Stage-level funnel per repo with reason codes: `TOO_BROAD`,
  `source_and_test`, `adds_test_fn`, `SPEC_INSUFFICIENT` (`SPEC_TOO_SHORT`),
  `spec_ok`, `rescued` (`PR_MOSTLY_CODE`, `PR_SPEC_TOO_SHORT`, `OK`),
  `cue_levels`, `ORACLE_UNSOUND`, `NO_FAILING_TEST`, `usable`.
- `validation_funnel.json` **is per-task**: retains `reject_reason`,
  `n_requirements`, requirement-level pytest node IDs and `unsound_tests`.
- A real measured funnel: **2,132 commits -> 60 usable = 2.8%**, per repo
  fastapi 25/1210 (2.1%), pydantic 33/395 (8.4%), sqlmodel 2/411 (0.5%),
  **Textualize/rich 0/116 (0%)**.
- Rich yielding zero is the single best concrete instance of the selection
  mechanism: it has **no PR references** (different merge style), so no spec
  rescue is possible and the repository is structurally excluded regardless of
  the quality of its work. A repository's merge convention decides whether its
  engineering can enter a benchmark at all. That finding is already in hand.

**What is missing, and it is the crux**

- `mining_funnel.json` stores **counts only**. No identity and no
  characteristics for rejected commits; `requirements_per_task` is empty.
  **The accepted-vs-rejected distribution comparison cannot be run on the
  current artifacts.** The miner must be re-run retaining a per-candidate
  record (sha, repo, files touched, insertions/deletions, test-file count,
  bug/feature signal, PR presence, spec length, stage reached, reject reason).
  This is a re-run, not a redesign — the stages already exist.

**Three data-quality problems that must be fixed first**

1. **Harness attrition is confounded with real attrition.**
   `HARNESS_NO_TEST_OUTPUT` accounts for **9 of 27** validation attempts (33%).
   Their own notes record bug 2 producing "a plausible, wrong corpus verdict".
   Harness-induced exclusion must be separated from change-induced exclusion or
   the headline distribution is an artifact of the Docker setup.
2. **The two funnel artifacts disagree.** `corpus_feasibility.md` reports
   fastapi 1210 -> 58 src+test -> 44 adds-test-fn -> 1 spec-ok; the JSON reports
   1210 -> 42 -> 35 -> 25. Criteria changed between runs. For this paper the
   **eligibility criteria are the independent variable**, so they must be frozen
   and versioned. Sensitivity of the selection rate to criteria choice is then
   itself a reportable result rather than an inconsistency.
3. **The sample cannot support a population claim.** Four repositories, all
   Python, three of them in the same ecosystem family (fastapi / pydantic /
   sqlmodel). A paper about selection bias whose own sample is this narrow
   invites exactly the criticism it makes. Needs substantially more
   repositories with deliberate variation in language, domain and merge
   convention — and merge convention is now known to be load-bearing.

## Bottom line

Feasible, and the infrastructure is closer than expected — the validation stage
already keeps per-item records and the funnel already exists. But the mining
stage must be re-run with per-candidate retention, harness attrition must be
separated out, criteria must be frozen, and the repository sample must grow
before any population claim is defensible.

---

# Seventh check (8 Sep 2026) — the two designated alternatives

Stopping rule: if either clears >=7/10, prefer it; if both fail, proceed with
benchmark selection bias.

## B — Guardrail composition: DEAD, ~2/10

**Alotaibi, Jabbar, Al-Azani, Ahmed, arXiv 2608.28327, 28 Aug 2026 — *Layered
LLM Defenses as an Ensemble: Access Tiers, Inference Cost, and the Measured
Failure Correlation Between Defense Layers*.**

It is the proposed study, executed:

- seven-layer defense stacks, composition rules derived analytically then
  tested experimentally;
- **failure correlation phi measured across all fifteen defense pairs**, range
  0.30-0.75, every pair positive;
- **joint residual exceeds the multiplicative/independence prediction by up to
  17.2 percentage points**;
- **the stack "refuses four in five benign prompts"** while only matching its
  strongest single layer on breach rate — the best single semantic classifier
  achieves similar residual at **one third the refusal cost**;
- five-class inference-cost overhead model;
- JailbreakBench 100 harmful + 100 benign, StrongREJECT grading, adaptive
  adversary access tiers A0-A4, targets Vicuna-7B-v1.5 and Llama-2-7b-chat.

The hypothesised finding — "each guardrail independently >90% recall, but
composition delivers only X while false refusal rises Y-fold" — is its
findings 3 and 4.

Ordering is covered too, theoretically: a Springer chapter on multi-stage LLM
output filtering pipelines (10.1007/978-3-032-32578-5_5) proves diminishing
returns from added filters, analyses when strongest-first ordering is optimal
with counterexamples where ordering inverts, shows independence-based estimates
systematically underestimate risk, and shows adaptive adversaries can exploit
additional stages.

## A — Evaluation debt: SURVIVES at ~6/10, not 7

**Correction:** the first automated read of arXiv 2604.27789 reported it as an
empirical measurement of coverage decay over version histories. That was wrong.
Reading the PDF directly: *Test Before You Deploy: Governing Updates in the LLM
Supply Chain* (Chishti, Oyinloye, Li — NTNU, 30 Apr 2026) is a **short
position/framework paper** — production contracts, risk-category-based
regression suites, compatibility gates, with only "exploratory validation".

It matters in two directions:

- It **takes the governance framing** the topic wanted: risk-category-based
  regression suites plus deployer-side adoption gates.
- It **leaves the measurement open**, explicitly listing as open challenges
  "how to systematically build effective test suites, how to set reliable
  performance thresholds in non-deterministic systems, and how to detect and
  explain model drift".

Established already, so not claimable:

- behavioural drift from silent provider updates — Chen et al. (GPT-4 direct
  execution 52% -> 10% in three months, no version change), Ma et al.;
- **negative flips** — Echterhoff et al.: instance-level regressions despite
  aggregate improvement;
- behavioural fingerprints / semantic versioning for models — Liu et al.;
- **Prompting in the Wild, arXiv 2412.17298** — 1,262 prompt changes across 243
  GitHub repositories; only 21.9% of prompt changes documented in commit
  messages; misalignment between prompt changes and responses. **This is the
  mining template**, and a reviewer will frame the topic as extending it;
- **arXiv 2603.23443** — LLM-generated test suites degrade under software
  evolution: 8 LLMs, 22,374 variants, pass rate to 79%, branch coverage to 69%
  under semantic-preserving changes.

Genuinely open: nobody has mined LLM-application repositories to measure how
**evaluation suites co-evolve with model / prompt / retrieval / guardrail
changes**, nor quantified undetected regressions attributable to suite
staleness. Cheap and feasible — descriptive part needs no frontier calls.

Naming risk: "test debt" and "configuration debt" already exist in the ML
technical-debt literature (Sculley et al.). Do not claim the term unchecked.

## Outcome under the stopping rule

Neither clears 7/10. **B fails hard (~2/10); A ties the incumbent (~6/10) but
does not beat it.** Rule fires: stop searching, proceed with **benchmark
selection bias**, which additionally has two thirds of its infrastructure built
and one striking result already in hand (Textualize/rich, 0/116 eligible on
merge convention alone).

Evaluation debt is the natural Paper 6: same mining skills, different corpus,
and 2604.27789's open-challenges list is a ready-made motivation section.
