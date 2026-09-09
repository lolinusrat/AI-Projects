# Evaluation Protocol v1 — Reasoning Viewpoint

**FROZEN 12 August 2026.** Changes after this point require a dated amendment in §12 with a
reason. Amendments to the rubric after scoring has begun invalidate the affected scores.

Nothing in this protocol goes into the manuscript. The paper's "What remains is empirical
evaluation" stands until results exist.

Stage A is the cross-case architecture evaluation, below. Stage B (§11) is a later, optional
practitioner study.

---

## 1. Research questions

**RQ1 — Applicability.** Can the Reasoning Viewpoint's six elements, nine relations, and five
constraints represent distributed reasoning across AI-native enterprise systems with different
domains, participants, and decision structures, without modification to the metamodel?

**RQ2 — Representational coverage.** To what extent does a reasoning view make reasoning
concerns explicit that remain absent or implicit in a conventional architectural representation
of the same system?

**RQ3 — Reliability.** Can independent raters apply the R1–R5 rubric to architecture
descriptions with acceptable agreement?

RQ3 is not decoration. If two experienced architects cannot agree on whether an architecture
represents authority, then "authority is implicit in current practice" is unmeasurable as
stated, and the construct needs rework before any comparison means anything.

Deliberately **not** asked at this stage: whether the viewpoint makes architects more effective.
That requires the human study in §11.

---

## 2. What this study can and cannot show

**Read this before designing anything else, because it determines what the headline result is.**

R1–R5 are definitionally the concerns the Reasoning Viewpoint represents. A reasoning view
constructed to satisfy them will score 10/10. **"Reasoning view scores higher than conventional
architecture" is therefore not an empirical finding — it is an analytic consequence of the
definitions**, and a reviewer will say so.

What is genuinely empirical:

| Claim | Status | Source |
|---|---|---|
| The metamodel applies to three contrasting domains without modification | **Empirical, and the primary result** | RQ1: modification log |
| Conventional architecture descriptions score low on R1–R5 | **Empirical** — about current practice, not about our artifact | RQ2: RCS of Representation A |
| They fail on *particular* criteria in a consistent pattern | **Empirical**, and the most citable result | RQ2: per-criterion profile |
| The pattern holds outside regulated decision-making | **Empirical**; tests a claim the paper's opening already makes | RQ2: the network case |
| The rubric can be applied reliably | **Empirical** | RQ3: agreement |
| The reasoning view scores 10/10 | **Analytic — not a finding** | Conformance check only |

**Therefore the headline is RQ1 plus the conventional-architecture profile, not the A-versus-B
delta.** The delta is reported and explicitly labelled as partly analytic. Scoring
Representation B is a *conformance check*: a score below 10 means the case contained something
the metamodel could not express, which is a finding for RQ1 — and the only route by which this
design can surprise us.

**Construct-validity note, to be carried into the paper.** The rubric measures the explicitness
of a *representation*, not the quality of a *system*. An insurer may govern settlement authority
impeccably while its architecture description says nothing about it. Every reported result must
be worded that way.

---

## 3. Cases

**The lending case is the development case and is excluded from generality claims.** The
viewpoint was developed against it; scoring it demonstrates nothing about applicability
elsewhere. It is reported separately, as a baseline, and clearly labelled.

| | Case | Role | Reasoning structure |
|---|---|---|---|
| **C1** | Personal lending | **Development case** — not evidence of generality | Models + evidence + binding policy + human referral |
| **C2** | Insurance claims | Evaluation case | Document AI + fraud estimate + coverage rules + claims officer |
| **C3** | Clinical decision support | Evaluation case | Patient evidence + predictive model + clinical guidance + clinician retaining authority |
| **C4** | Network incident remediation | Evaluation case | Telemetry + anomaly detection + agentic diagnosis + policy + automation and engineer |

The claim this licenses, **if it survives contact with the evidence**: *the viewpoint was
developed using the lending scenario and subsequently applied without modification to three
contrasting cases.* If C3 or C4 requires a new element or relation, that is recorded and
reported as a finding, and the claim is weakened accordingly.

Selection is by theoretical sampling on dimensions that could plausibly change the answer:

| Dimension | C1 Lending | C2 Claims | C3 Clinical | C4 Network |
|---|---|---|---|---|
| Regulatory intensity | High | Medium | High | **Low** |
| Human role | Accountable decider on referral | Adjudicator with delegated authority | **Retains authority; AI advisory only** | **Supervisor; may be absent** |
| Decision reversibility | Low | Medium | Low | **High — remediation can be rolled back** |
| Autonomy | Partial automation | Partial automation | **None — advisory** | **Agentic; acts on infrastructure** |

C4 carries the most weight. The manuscript's opening asserts that the same architectural shape
appears in "network fault triage"; C4 **tests that assertion instead of repeating it**, and is
the case where a negative result is most plausible. If the viewpoint only works for regulated,
human-accountable decisions, the paper's scope claim is wrong and the opening list of domains
must be corrected.

**Case status — integrity requirement.** These are **constructed illustrative cases**, informed
by published reference architectures and practitioner literature. They are **not** observations
of any real organisation's architecture, and must never be presented as such. Any published
source that informs a case is cited. If real organisational architectures are obtained later,
that is a different and stronger study, and must be reported as such.

---

## 4. Artifacts and construction order

Three artifacts per case, produced **strictly in this order**, with each frozen before the next
begins.

### 4.1 Neutral case specification

Prose ground truth: business purpose, the decision, actors and systems, data sources, automation
present, thresholds and escalation, regulatory context, and what happens when things go wrong.

**Vocabulary ban.** The specification must not use the viewpoint's technical terms —
*participant, contribution, epistemic status, evidence* (as a technical term), *authority,
containment boundary, accountability* (as a technical term), *outcome* (as a technical term).
Domain language only. Without this, Representation A is contaminated by viewpoint vocabulary
before it is drawn, and the comparison is worthless.

The specification is frozen before either representation is produced, so that the scenario
cannot be shaped around the metamodel.

### 4.2 Representation A — conventional architecture

**The study's weakest point, and the one needing most protection.** If the viewpoint's author
also authors the architecture that loses to it, the result is worth little.

Rules, in descending preference:

1. **Source it.** Where a published third-party architecture description of a system of this
   type exists, use it and cite it. No authoring, no straw man possible.
2. **Construct to a named external method.** Otherwise construct it following arc42 or the 4+1
   view model, producing component, deployment, data, and runtime views at a stated level of
   detail — the architecture a competent practitioner would actually produce, including the
   audit, logging, and control elements such systems normally have. Construct it **before** the
   reasoning view and do not revisit it afterwards.
3. **Independent competence review, either way.** A practising architect not involved in this
   research answers one question: *"Is this a competent architecture description of this system,
   of the kind you would expect to see in practice?"* Sign-off recorded. If deficient, revised
   before scoring.

Record which route was used per case.

### 4.3 Representation B — reasoning view

Constructed from the same frozen specification, conforming to the metamodel: six elements, nine
relations, R1–R5. Produced **after** Representation A.

Maintain a **modification log** per case recording: elements used; relations used; any element
or relation the case appeared to need that the metamodel lacks; any R1–R5 constraint
inapplicable or ambiguous; and any point where two readings of the metamodel were both
defensible. This log is the primary data for RQ1. Ambiguities found here are findings, not
embarrassments.

---

## 5. Measures

### 5.1 Rubric — frozen

Scored per criterion, per representation, on the representation as a whole. **Score 2 only if
every listed condition holds.**

| | **0 — Absent** | **1 — Partial or implicit** | **2 — Explicit** |
|---|---|---|---|
| **R1** Attribution & accountability | Neither producers of contributions nor an accountable party are identifiable | Producers identifiable for most contributions, **or** an accountable party named for some decision branches but not all | (a) every influencing contribution traces to a named producing participant, **and** (b) an accountable party is named for **every** decision branch, including fully automated ones |
| **R2** Evidence identification | No dependency between conclusions and evidence is represented | Evidence sources visible at system level but not linked to specific conclusions, **or** linked but lacking provenance or as-at time | (a) evidence-dependent conclusions identify the specific evidence, **and** (b) provenance is recorded, **and** (c) temporal validity is recorded |
| **R3** Influence within authority | No representation of what any participant is permitted to influence | Some permissions inferable from component roles or rule names, but holder, scope, or limit not stated | (a) authority holder identified for each influencing participant, **and** (b) scope and limit stated, **and** (c) any determinative influence explicitly licensed |
| **R4** Containment | No control between non-deterministic output and consequential state is identifiable | Such controls exist but appear as ordinary components or steps, with no containment role stated | (a) controls between non-deterministic contributions and consequential state are identified, **and** (b) their containment role is explicitly stated as such |
| **R5** Reconstructable justification | Neither the evidential nor the authority path can be reconstructed | One path reconstructable, or both only partially | both the evidential path **and** the authority path reconstructable as they stood at decision time |

**Reasoning Coverage Score.** `RCS = R1 + R2 + R3 + R4 + R5`, range 0–10. Deliberately plain
arithmetic with no weighting: weights would need separate justification and would be the first
thing attacked. RCS is a descriptive summary, not a validated instrument, and must be described
that way.

### 5.2 Secondary measures

- Elements and relations required, per case (RQ1).
- Metamodel modifications required (RQ1).
- Concerns the metamodel could not express (RQ1).
- Ambiguities where two readings were defensible (RQ1, input to v2).
- Qualitative representational findings — specific information present in B and absent from A.
- Inter-rater agreement (RQ3).

---

## 6. Raters, calibration, and agreement

**Raters.** Two independent practising software architects, each with ≥ 8 years' experience
including AI-enabled or data-intensive enterprise systems, neither involved in developing the
viewpoint nor a co-author.

**Materials given.** The §5.1 rubric, the case specifications, and the representations in
randomised order. **Not given:** the manuscript, the viewpoint's motivation, the research
questions, any indication that scores are expected to differ, or any author scoring.

> **Operational rule.** Author scores and modification logs live in separate files from the
> rater stimulus and are never sent to raters. Anchoring them would destroy RQ3.

**Blinding — limitation stated honestly.** Raters cannot be blinded to condition; a reasoning
view is recognisably a reasoning view. They are blinded to the hypothesis, to authorship, and to
each other's scores; presentation order is randomised. This residual threat belongs in the
paper's validity section rather than being glossed.

**Calibration.** Both raters independently score a calibration case not in the study set, then
discuss discrepancies against the rubric until its meaning is agreed. Calibration scores are
discarded. If calibration reveals genuinely ambiguous rubric wording, the rubric may be
clarified **once**, before main scoring, recorded as an amendment in §12.

**Disagreement.** Scores are recorded independently and **not** reconciled — disagreement is
data for RQ3. Report the mean of the two raters with the range. Do not silently resolve to
consensus.

**Agreement statistic.** Linearly weighted Cohen's κ across all rating pairs, with a 95%
confidence interval, interpreted against Landis and Koch's bands while noting those bands are
conventional rather than principled. Report simple percentage agreement alongside, since κ is
unstable on small samples with skewed marginals — exactly what is expected if conventional
representations cluster at 0–1.

**Fallback if raters cannot be recruited.** Author scoring, with the frozen rubric applied
criterion by criterion and a written justification recorded for every score citing the specific
element of the representation relied on. Materially weaker; a last resort. If used, RQ3 goes
unanswered and must be reported as unanswered.

---

## 7. Procedure

1. Freeze this protocol (§12). ✔ 12 Aug 2026
2. For each evaluation case C2, C3, C4, in order: neutral specification → freeze → conventional
   architecture → freeze → reasoning view → modification log.
3. Produce the same three artifacts for C1 lending, labelled as the development case.
4. Independent competence review of all Representation A artifacts.
5. Recruit and calibrate raters.
6. Independent scoring of all representations in randomised order.
7. Compute RCS, per-criterion profile, agreement.
8. Cross-case analysis (§9).
9. Write results. Only then amend the manuscript.

Steps 2–4 complete for **all** cases before step 6 begins, so scoring cannot inform
construction.

---

## 8. Pre-specified outcomes

Declared before any case is constructed, so no result can be reinterpreted as supportive after
the fact. Judged on the **three evaluation cases**; lending is excluded.

**Supports the paper's claim.** The metamodel applies to all three evaluation cases without new
elements or relations, **and** conventional representations average RCS ≤ 4 with R3 and R5
scoring ≤ 1 in the majority.

**Partially supports.** The metamodel applies but conventional representations average RCS 5–6;
or the pattern holds in C2 and C3 but not C4 — in which case the paper's scope narrows to
regulated or human-accountable decision-making and the opening list of domains is corrected.

**Disconfirms RQ2.** Conventional representations average **RCS ≥ 7**. If competent conventional
descriptions already make these concerns explicit, the central claim is unsupported and must be
reported as the finding rather than buried. The viewpoint would then be a consolidation of
existing practice — a smaller but honest contribution.

**Disconfirms RQ1.** Two or more evaluation cases require new elements or relations. The
metamodel is then not general, and v1 is reported as domain-specific pending revision.

---

## 9. Analysis plan

Descriptive only. **No inferential statistics**: with three evaluation cases, significance
testing is inappropriate, and p-values on this n would be a worse error than none. State this in
the paper before a reviewer does.

Report:

1. Full score matrix, both raters, all representations.
2. Per-criterion profile across evaluation cases — which of R1–R5 conventional descriptions
   cover and which they do not. **Headline for RQ2.**
3. RCS per representation, delta labelled partly analytic (§2).
4. Regulated versus non-regulated comparison — the specific test of the paper's scope claim.
5. Modification log summary. **Headline for RQ1.**
6. Agreement statistics for RQ3.
7. Qualitative representational findings.

Results table, populated only from actual scoring:

| Case | Role | Representation | R1 | R2 | R3 | R4 | R5 | RCS |
|---|---|---|--:|--:|--:|--:|--:|--:|
| C1 Lending | Development | Conventional | — | — | — | — | — | — |
| C1 Lending | Development | Reasoning | — | — | — | — | — | — |
| C2 Claims | Evaluation | Conventional | — | — | — | — | — | — |
| C2 Claims | Evaluation | Reasoning | — | — | — | — | — | — |
| C3 Clinical | Evaluation | Conventional | — | — | — | — | — | — |
| C3 Clinical | Evaluation | Reasoning | — | — | — | — | — | — |
| C4 Network | Evaluation | Conventional | — | — | — | — | — | — |
| C4 Network | Evaluation | Reasoning | — | — | — | — | — | — |

---

## 10. Threats to validity

To be reported in the paper, not merely held here.

**Construct.** RCS measures representational explicitness, not system or decision quality (§2).
The criteria are the viewpoint's own concerns, so the instrument is sympathetic to the artifact
by construction — mitigated by making RQ1 and the conventional-architecture profile the
headline rather than the delta.

**Internal.** The author designed the viewpoint, the rubric, and the cases. Mitigations:
development case separated from evaluation cases; published sources for Representation A where
available and an external method where not; independent competence review; construction order
fixed and frozen at each step; protocol frozen before construction; independent scoring.
Residual: the author still selects the cases and constructs the specifications.

**External.** Constructed illustrative cases, not real organisational architectures; three
evaluation cases, all enterprise decision systems. Findings do not generalise to embedded,
safety-critical, or consumer-scale AI systems. C4 probes the boundary of the regulated-decision
framing but does not establish generality beyond enterprise contexts.

**Conclusion.** Small n, descriptive statistics only; κ unstable with skewed marginals, so
reported with a confidence interval and alongside percentage agreement.

**Reactivity.** Raters may infer the expected direction despite hypothesis blinding, since one
representation visibly foregrounds the scored concerns. Not fully mitigable by this design;
Stage B's task-based measures are the right answer.

---

## 11. Stage B — small practitioner study (later, optional)

Sketch only; a separate protocol before it runs.

6–10 experienced architects. Within-subjects, counterbalanced: each participant answers five
questions on one case using a conventional architecture and on an equivalent second case using a
reasoning view, with case-condition pairing counterbalanced to separate the effect of
representation from the effect of case.

Questions: who contributed and who is accountable; what evidence the conclusion depended on; who
had authority to determine or override; what prevents an invalid inference reaching consequential
state; whether the evidential and authority paths can be reconstructed.

Measures: answer correctness against a case key, time to answer, reasoning concerns
spontaneously identified, self-reported confidence. Exploratory; this n supports description and
effect direction, not inference.

Stage B is the stronger answer to the editor, and the one that can fail for recruitment reasons.
Stage A is designed to stand alone if Stage B never happens.

---

## 12. Freeze record and amendments

| Date | Event | Note |
|---|---|---|
| 12 Aug 2026 | **Protocol v1 frozen** | Frozen before any evaluation case was constructed. Commit `af1f00b`. |
| 12 Aug 2026 | **Deviation recorded — provisional scoring performed out of sequence** | See below. No change to the protocol; the deviation is logged against the results. |

### Deviation D-1 — provisional scoring performed before all cases were constructed

**What §7 requires.** Steps 2–4 complete for all cases before step 6 (scoring) begins, "so that
scoring cannot inform construction."

**What happened.** Provisional author scoring was performed for C2 immediately after C2 was
built, and for C3 immediately after C3 was built. C3 was therefore constructed by an author who
had already seen C2's scores, and `C3-findings.md` §3 explicitly reasons from C2's profile and
states a prediction about C4.

**Why it matters.** The risk is not that the scores are wrong but that the *cases* are
contaminated: knowing C2 scored 1 on every criterion could have shaped how Representation A was
written for C3. This is the specific failure mode §7's ordering exists to prevent.

**What is not a remedy.** Quarantining the score files does not undo it. The author cannot
un-see the results, so C4's construction carries the same risk.

**Actual remedy, and why it is sufficient.** Author scoring was always the §6 *fallback*, valid
only until independent raters are available. Independent raters score the stimulus files, which
contain no scores and no modification logs, and **their scores are the result of record**. The
author scores are superseded, not merely supplemented, and are retained only as an audit trail.
The residual, unfixable risk is to case *construction*, and it is reported in the paper's
internal-validity section in these terms rather than glossed.

**Applied from now.** No further author scoring. C4 is constructed without scoring. Any scoring
of C4, and any rescoring of C2 and C3, happens in a single pass after all three cases are frozen,
or is left to the independent raters entirely.

### Amendment A-1 — rubric restated in neutral vocabulary for the rater pack

**Date:** 12 Aug 2026, before any independent scoring.

**What changed.** The rater-facing rubric (`evaluation/rater-pack/01-rubric.md`) restates §5.1
in vocabulary that does not use the viewpoint's terms:

| §5.1 term | Rater-facing term |
|---|---|
| influence within *authority* | influence within *permission* |
| authority holder / scope / limit | holder of the permission / extent / limit |
| *contribution* | piece of information; input |
| *participant* | party; producer |
| *provenance* | origin |
| *temporal validity* / as-at | the point in time it describes |
| *containment boundary* | control standing between an uncertain conclusion and a real-world effect |

**Why.** Handing raters the viewpoint's vocabulary primes them toward the artifact that uses it.
A rater told to look for "authority holders" will find them more readily in a description that
uses the word. Neutral wording tests whether the *information* is present rather than whether
the *terminology* matches.

**What did not change.** The conditions are identical, clause for clause, including the rule
that a 2 requires every listed condition to hold. This is a restatement, not a rubric change,
and therefore does not fall under the invalidation rule below. §5.1 remains the definitive
version and governs if the two are ever read as conflicting.

### Calibration case — built 12 Aug 2026

`evaluation/rater-pack/calibration/` holds CAL-01 and CAL-02: two descriptions of the same
system, a retail refund process, outside the study set. CAL-02 is **deliberately incomplete** —
organised around the five concerns while still failing several rubric conditions — so that a
rater who scores the format rather than the content reveals it during calibration rather than
during the study. Facilitation notes, including the intended flashpoint on R4, are in
`COORDINATOR-ONLY-calibration-notes.md`.

The pack is now complete. Remaining prerequisites are people, not materials: two independent
raters, and an architect to competence-review the three conventional architectures under §4.2
rule 3.

Amendments are recorded here with date and reason. Amendments to the rubric after scoring has
begun invalidate the affected scores.

---

## 13. Methodological references

Verified against Crossref. For the eventual methodology section; note the reference budget in
`novelty-matrix.md` §5 is already at 15 for the current venue.

- P. Runeson and M. Höst, "Guidelines for Conducting and Reporting Case Study Research in Software Engineering," *Empirical Software Engineering*, vol. 14, no. 2, 2009, pp. 131–164, doi: 10.1007/s10664-008-9102-8.
- J. Cohen, "Weighted Kappa: Nominal Scale Agreement with Provision for Scaled Disagreement or Partial Credit," *Psychological Bulletin*, vol. 70, no. 4, 1968, pp. 213–220, doi: 10.1037/h0026256.
- J. R. Landis and G. G. Koch, "The Measurement of Observer Agreement for Categorical Data," *Biometrics*, vol. 33, no. 1, 1977, pp. 159–174, doi: 10.2307/2529310.
