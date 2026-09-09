# C3 — Findings (metamodel applicability and provisional scoring)

> **DO NOT GIVE THIS FILE TO RATERS.** Stimulus is `C3-clinical-decision-support.md`.

Provisional author scoring under the §6 fallback, superseded by independent raters when
available.

---

## 1. Metamodel applicability — RQ1

**Elements used:** all six. **Relations used:** all nine.
**New element required:** none. **New relation required:** none.

### 1.1 New gap — no epistemic status for a preference

A competent patient's refusal of a proposed treatment ends the matter, regardless of what the
risk score, the guidance, or the prescriber's own view indicates. It has to appear in the view,
because it determines the outcome.

But it is not a claim about the world. The six values of `epistemicStatus` — `assertion`,
`retrievedFact`, `inference`, `estimate`, `judgment`, `constraint` — are all claims *that*
something is the case. A refusal is an expression of will. `judgment` was used in §3.2 as the
closest available fit, and it is a poor one: the metamodel defines judgment as the contribution
of an accountable participant exercising delegated decision-making, and the patient is
accountable for nothing.

The mismatch is visible in the view itself. `PatientRefusal` is the only contribution whose
producer has `accountability: none` while holding **binding** authority (`AH5`) — a shape that
never arose in lending or claims.

**Candidate v2 change:** add `preference` to `epistemicStatus`, for contributions that express
what a participant wants rather than what they hold to be true. Likely needed wherever consent,
customer choice, or an operator's risk appetite shapes an outcome — which is a large class of
enterprise systems, not a clinical peculiarity.

**Not applied.** v1 is frozen.

### 1.2 Recurring gap — producer version. **The case for v2 is now strong.**

C2 recorded that a contribution cannot record the version of the participant that produced it.
C3 surfaces it independently and more sharply: the deterioration risk service is revised and
scores are not comparable across revisions, and a case reviewed a year after the event is read
against guidance that was not in force at the time.

Guidance is handled — `GuidanceRecommendation` is a `constraint` whose `validAt` is the ruleset
version in force. The risk service is not: `DeteriorationRisk.validAt` is computation time, and
the service revision again had to be appended informally.

C2's criterion was "if C3 or C4 independently surface it, the case for v2 is strong." It has.
**`Contribution.producerVersion` is now the leading v2 candidate**, on two independent cases,
and it strengthens R5: reconstructing a decision as it stood requires knowing which version of
the model produced the estimate, not only when.

Still not applied. C4 first, then a single considered revision.

### 1.3 Confirmations — two distinctions earned their place

**`constraint` + `advisory` is a real combination.** National sepsis guidance is normative in
form — it says what should be done — but a prescriber may depart from it with a recorded reason.
It is therefore a `constraint` with `advisory` authority (`AH6`), while the allergy hard stop is
a `constraint` with `binding` authority (`AH1`). Identical epistemic status, opposite authority.
Lending produced no such pair; the policy engine was binding and everything else advisory. This
is the paper's central distinction — *epistemic status says what kind of claim, authority says
how far it may influence* — doing work it could not do in the development case.

**Authority without accountability is real, and inverted.** The usual worry is a participant
accountable for outcomes it has little authority over. The patient is the reverse: binding
authority (`AH5`), accountability none. A model conflating the two could not express this at all.

**`grantedBy` reaches outside the system.** `AH3` is granted by professional registration and
`AH5` by law — neither is a body the architecture contains. The property absorbs this without
strain, which matters for regulated domains generally.

### 1.4 Methodological note — the rubric cannot see expressiveness gaps

`RCS(B) = 10` below, and the view nonetheless misrepresents the patient's refusal (§1.1). The
five constraints are all satisfied: the contribution has a producer, evidence, governing
authority, containment, and a reconstructable path. Nothing in R1–R5 asks whether the
*epistemic status assigned to it is right*.

**Conformance is not fidelity.** The modification log, not the rubric, is what detects this —
which is a direct argument for keeping RQ1 as the primary result rather than the scores. Worth
stating in the paper's threats-to-validity section.

---

## 2. Provisional scoring

### 2.1 Representation A — conventional architecture

Route: §4.2 route 2 (arc42). **Independent competence review outstanding.**

| Criterion | Score | Justification |
|---|:-:|---|
| **R1** | **2** | Both conditions hold, and this is the first **2** for any conventional representation. (a) Producers are identifiable throughout: observations carry the recording nurse, laboratory results the verifying user, the risk score and guidance recommendation are attributed to their services with versions in the CDS invocation log, and orders carry the prescriber. (b) There is **no automated branch** — every order carries a named prescriber and their role at time of submission, and pharmacy verification carries the pharmacist. Mandatory human sign-off gives conventional clinical architecture attribution essentially for free. |
| **R2** | **1** | Genuinely strong on the machine path and fails on the human one. Laboratory results carry specimen collection time, analysis time, verifying user, and supersession — real provenance and real temporal validity. CDS request context and response are persisted, so the risk score's inputs are recoverable. But the **prescriber's judgment is the decisive evidence-dependent conclusion, and what they relied on is not captured**: they read a screen, and the architecture records that the screen was rendered, not which values informed the decision. The override reason is a coded value plus free text, which does not identify the evidence relied on instead. Condition (a) fails where it matters most. |
| **R3** | **1** | Better than C2 for humans, no better for machines. Prescribing rights are configured per user against scope of practice, restricted-medicine rights are held separately, and the hard-stop/advisory distinction in the allergy checker is explicitly represented — that is a real statement of binding versus non-binding influence. But nothing represents the risk score as advisory, nothing states the guidance is departable-from as a matter of authority rather than of UI, and no scope or limit is stated for any machine participant. Condition (a) fails for the non-human participants. |
| **R4** | **1** | The controls are present, well designed, and safety-reviewed — hard stops, stewardship gating, microbiology approval, pharmacy verification, and a DCB0129 hazard log. "Hard stop" even names a blocking role. But it names a *medication safety* control, not a containment boundary between machine reasoning and consequential action. The decisive fact — that the prescriber is the sole route by which any machine output reaches the patient — is nowhere stated as an architectural property. Condition (b) fails. |
| **R5** | **1** | Evidential path strong: append-only lifetime audit, CDS invocation log with service version, versioned rulesets with effective dates. Authority path partial: the order records prescriber identity and role at submission, and restricted-agent approvals are recorded, but reconstructing *what authority that role carried on that date* depends on role-assignment history the architecture does not commit to retaining, and no authority at all is recorded for the advisory contributions. One path, not both. |

**RCS(A) = 6.** Profile **2, 1, 1, 1, 1**.

### 2.2 Representation B — reasoning view

Conformance check, not a result.

| R1 | R2 | R3 | R4 | R5 | RCS |
|:-:|:-:|:-:|:-:|:-:|:-:|
| 2 | 2 | 2 | 2 | 2 | **10** |

Conformance confirmed, subject to §1.1 and §1.4 — the view satisfies all five constraints while
assigning `PatientRefusal` a status that does not fit it.

---

## 3. Running picture after two evaluation cases

| Case | R1 | R2 | R3 | R4 | R5 | RCS(A) |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| C2 Claims | 1 | 1 | 1 | 1 | 1 | 5 |
| C3 Clinical | 2 | 1 | 1 | 1 | 1 | 6 |

**Mean 5.5 — the "partially supports" band (§8).** The "supports" threshold of ≤ 4 is not met on
either case; the disconfirming threshold of ≥ 7 is not met either.

**The emerging finding is the profile, not the total.** R3 and R4 score 1 on both cases, in two
domains with entirely different regulatory shapes, and for the same reason each time:
conventional descriptions represent authority and control **for humans and for safety**, and not
at all for the influence of machine contributions on conclusions. R2 fails on both for the same
reason too — the human's evidential basis is not captured.

Where the cases differ is R1, and the difference is explainable: C3 scores 2 because mandatory
human sign-off means there is no unattributed branch, while C2's automated-settlement path has
no named accountable party. That predicts something checkable in C4, which has the most
autonomy of the four: **if the pattern holds, C4 should score lowest on R1.** Recording that
prediction now, before C4 is built.

No changes to the metamodel or the rubric before C4.
