# C2 — Findings (metamodel applicability and provisional scoring)

> **DO NOT GIVE THIS FILE TO RATERS.** Protocol §6 operational rule: author scores and
> modification logs are held separately from the rater stimulus. The stimulus is
> `C2-insurance-claims.md`.

Scores below are **provisional author scoring under the §6 fallback**, recorded with a written
justification per score. They stand only until independent raters score the stimulus, at which
point the raters' scores are the result and these are discarded.

---

## 1. Metamodel applicability — RQ1

**Elements used:** all six. Participant, Contribution, Evidence, Authority, Containment
Boundary, Outcome.

**Relations used:** all nine. `produces`, `reliesOn`, `contributesTo`, `constrains`,
`holdsAuthority`, `governs`, `mayOverride`, `escalatesTo`, `passesThrough`.

**New element required:** none.
**New relation required:** none.
**R1–R5 inapplicable in any respect:** none.

### 1.1 Candidate metamodel gap — contribution provenance to producer version

**The one finding that may warrant a v2 change.** The fraud service is retrained quarterly and
scores are not comparable across versions; a claim reopened in a later quarter can be scored
differently on identical information. The reasoning view needs to record *which version of the
producing participant* generated a contribution, and the metamodel has nowhere to put it.

`Contribution.validAt` records *when* the contribution was valid, not *under what* it was
produced. `Participant.identity` is defined as "a stable identifier surviving substitution of the
underlying implementation" — that is deliberately the opposite property, identity *across*
versions, and so cannot carry it either. In §3.2 of the stimulus the model version had to be
appended informally to the `validAt` cell, which is a workaround rather than a representation.

This did not surface in C1 because lending discussed model substitution in prose rather than
modelling it.

**Candidate v2 change:** add `Contribution.producerVersion` — the version of the producing
participant as at production. It would also make R5 stronger: reconstructing a decision "as it
stood" requires knowing which model produced the estimate, not merely when.

**Not applied.** v1 is frozen (protocol §12), and a change made after seeing one case is exactly
what freezing prevents. Recorded here, carried to C3 and C4, and decided on the full evidence.
If C3 or C4 independently surface it, the case for v2 is strong.

### 1.2 Ambiguities recorded, no change proposed

**Combination semantics.** `contributesTo` records that a contribution helped form another, but
not *how* several combine. C2's automated-settlement rule is a conjunction of four conditions,
and from the relations alone a necessary condition cannot be distinguished from a merely
contributing one. This matters for R3b, whose `determines(c, o)` predicate presupposes that
distinction. In C1 the same issue was concealed inside "decision service — deterministic
orchestration of contributions and referral rules". Arguably out of scope — combination logic is
execution, and the viewpoint deliberately does not describe execution — but a reviewer may
press, and the answer should be ready.

**`escalatesTo` doing double duty.** A fraud score at or above 0.2 both blocks automated
settlement and transfers the claim to a handler. Modelled as `escalatesTo` with a trigger, which
works, but the relation is expressing a veto over automation as well as a transfer of
responsibility. Defensible; worth watching in C4, where agentic escalation is more complex.

**Confidence propagation.** The extraction reliability figure feeds contributions that depend on
it. The metamodel records the dependency but says nothing about how uncertainty propagates
along it. Judged out of scope — the viewpoint represents structure, not inference — but recorded.

---

## 2. Provisional scoring

### 2.1 Representation A — conventional architecture

Construction route: §4.2 route 2 (arc42, no suitable published third-party description
available). **Independent competence review not yet obtained** — required before any score is
treated as final.

| Criterion | Score | Justification |
|---|:-:|---|
| **R1** | **1** | Producers *are* identifiable: components are named, the runtime view shows which component produces which output, and the Claims DB persists each service response with its model version. But no accountable party is named for the automated-settlement branch anywhere in the architecture. Handler approval limits identify who approves *referred* claims; nothing identifies who is answerable for the ~claims settled without review. Condition (b) fails. |
| **R2** | **1** | Stronger than expected. The Document Store is content-addressed and immutable, giving genuine provenance for uploads; the Policy Data Client retrieves the policy *as at the incident date*, giving real temporal validity for the most important evidence. But conclusions are not linked to the specific evidence they used — the audit trail records that a service was called, not what it depended on — and the supersession of policy records by backdated endorsements is not represented. Conditions (a) and (c) fail in general even though both hold for one class of evidence. |
| **R3** | **1** | Also stronger than expected: handler approval limits (£25,000 / £100,000) are explicitly represented as role claims and enforced by the BFF, which is holder, scope, and limit for the two human roles. But nothing represents the fraud and damage scores as advisory, nothing represents the coverage determination as binding and non-overridable, and the decision service's authority to settle automatically appears only as "settlement rules configured for the process" — configuration, not represented authority. Condition (a) fails for the non-human participants; (c) fails outright. |
| **R4** | **1** | The controls exist and are well chosen — the coverage rules engine, the automated-settlement conditions, handler approval, and the resilience rule routing to a handler when the damage service is unavailable, which is containment reasoning in practice. None is identified *as* a containment boundary; they appear as business rules and availability measures. Condition (b) fails. |
| **R5** | **1** | The evidential path is largely reconstructable: correlation IDs, seven-year append-only audit, per-claim model and ruleset versions, persisted service responses. The authority path is not — nothing records under what authority a given settlement was made, and for automated settlements there is no authority recorded at all. One path only. |

**RCS(A) = 5.**

### 2.2 Representation B — reasoning view

Conformance check, not a result (protocol §2).

| Criterion | Score | Basis |
|---|:-:|---|
| R1 | 2 | Every contribution has a producer; accountable party named on both branches, §3.6 |
| R2 | 2 | All evidence-dependent contributions carry `reliesOn` to evidence with provenance and as-at; policy record carries `supersededBy` |
| R3 | 2 | `AC1`–`AC4` give holder, level, scope, limit, grantor; the determinative authority `AC2` is explicitly licensed and bounded |
| R4 | 2 | `CB1`–`CB4` identified as containment boundaries with kind and determinism |
| R5 | 2 | Both paths reconstructable |

**RCS(B) = 10.** Conformance confirmed: the case contained nothing the metamodel could not
express, subject to §1.1.

---

## 3. What this one case does and does not show

**Against the pre-specified outcomes (protocol §8), and stated before any temptation to
reinterpret:** the "supports" band required conventional representations to average RCS ≤ 4.
C2 scores **5**. On this case the threshold is **not met**; C2 falls in the "partially supports"
band.

There is a real tension here that must be handled honestly rather than resolved conveniently.
The profile is **1 on every criterion — partial or implicit on all five, explicit on none** —
and "partial or implicit" is precisely what the paper claims, in a section titled *Why Existing
Approaches Leave It Implicit*. The paper does not claim these concerns are absent. So the
observed profile matches the paper's stated claim while failing my pre-specified numeric
threshold, which suggests the threshold was mis-specified relative to the claim: an all-1
profile scores 5 by construction.

**The threshold is not being changed.** Moving it after seeing a result is exactly what freezing
the protocol prevents, and doing so would forfeit the credibility the freeze was for. C2 is
recorded as not meeting the supports threshold. If C3 and C4 produce the same all-1 profile,
the right response is to report the profile as the finding, report the threshold as not met, and
say plainly in the paper that the pre-specified threshold was set against a stronger claim than
the paper actually makes.

Also note, and carry to the paper's validity section: the all-1 result depends on
Representation A being genuinely competent. It scores 1 rather than 0 on R2, R3, and R5
precisely because it contains as-at policy retrieval, RBAC approval limits, and a seven-year
audit trail — the things a real system has. A weaker Representation A would have scored lower
and would have been worthless as evidence. Independent competence review (§4.2 rule 3) matters
more than the scoring.

**One case establishes nothing about generality.** C3 and C4 next, same order, no changes to the
metamodel or the rubric in between.
