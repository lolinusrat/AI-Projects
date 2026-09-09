# C3 — Clinical Decision Support (evaluation case)

Constructed under Evaluation Protocol v1, frozen 12 Aug 2026. **Rater stimulus**: §1 neutral
specification, §2 Representation A, §3 Representation B. No scores here — see `C3-findings.md`,
which must not be given to raters.

**Constructed illustrative case**, informed by general practice in acute-care prescribing
support. Not an observation of any real provider's architecture and must not be presented as
one.

Construction order, each frozen before the next: §1 → §2 → §3.

---

## 1. Neutral case specification

*Written under the §4.1 vocabulary ban: domain language only.*

### 1.1 Context

An acute hospital trust runs an electronic patient record with prescribing support in its
emergency department. The case concerns antimicrobial prescribing for a patient with suspected
sepsis. Clinical governance requires that every medication order is made by a registered
prescriber acting within their scope of practice, that the record shows who ordered what and
when, and that the trust can reconstruct the care given if the case is later reviewed by the
coroner, the regulator, or the trust's own mortality review process. Records are retained for
the patient's lifetime plus eight years.

### 1.2 How the decision is reached

A patient arrives and is triaged. A nurse records observations — temperature, heart rate,
respiratory rate, blood pressure, oxygen saturation, consciousness level — into the record. These
are repeated at intervals, so several sets exist by the time a prescribing decision is made.

Blood samples are taken and sent to the laboratory. Results return over the following hours,
each carrying the time the sample was collected, the time it was analysed, and the identity of
the person who verified it. Some results supersede earlier ones when a sample is repeated.

The patient's existing record is retrieved: known allergies, current medicines, kidney function,
significant past conditions, and any recorded wishes about treatment.

A deterioration risk service produces a score indicating how likely the patient is to
deteriorate within the next several hours, together with the factors most influencing it. It
draws on the observations and the returned laboratory results, and produces a new score whenever
new information arrives. Older scores remain visible in the record. The service is revised from
time to time and scores produced by different revisions are not strictly comparable.

A sepsis care service compares the patient's picture against the national sepsis guidance in
force and produces the recommended care steps and their target times, including which class of
antimicrobial to start. The guidance is updated periodically. A prescriber may depart from it
where there is a clinical reason, provided the reason is recorded.

When the prescriber begins to enter an order, two checks run. An allergy and interaction check
compares the proposed medicine against the recorded allergies and current medicines; where it
finds a severe recorded allergy to the medicine proposed, the order cannot be placed at all. A
separate antimicrobial stewardship check determines whether the proposed medicine is on the
trust's restricted list; restricted medicines cannot be ordered without approval from
microbiology, which is sought and recorded within the system.

The prescriber decides what to order. They may follow the recommended steps, or depart from them
with a recorded reason. They may order despite an elevated risk score, or order more urgently
than the score suggests. Their decision is the only route by which any medicine reaches the
patient.

The patient may decline a proposed treatment. A competent patient's refusal ends the matter for
that treatment regardless of what anything else in the record indicates, and the refusal is
recorded.

A pharmacist verifies the completed order before it is made available for administration. The
order is then administered by a nurse and the administration recorded.

### 1.3 Where it goes wrong

Observations are sometimes entered late or out of order, so a score can be produced from a
picture that is already stale.

Laboratory results that supersede earlier ones do not always trigger a fresh score, and the
earlier score remains on the screen the prescriber is looking at.

The risk service is revised without the record distinguishing a change in score caused by new
information from one caused by a revision to the service itself.

National guidance changes, and a case reviewed a year later is read against guidance that was
not the guidance in force at the time.

Prescribers routinely and legitimately depart from the recommended steps, and the recorded
reason is often a short free-text note that does not explain what the prescriber relied on
instead.

When a case is reviewed after a death, the reviewers must establish what was known at each point
and who made each decision. This is assembled by hand from the record.

---

## 2. Representation A — conventional architecture

*Constructed under §4.2 route 2 (arc42; no suitable published third-party description
available), at the detail a competent practitioner would produce. Constructed before §3 and not
revisited. Pending independent competence review per §4.2 rule 3.*

### 2.1 Context

External systems: Laboratory Information System, Patient Administration System, national
guidance content feed, Pharmacy stock system, national spine/records service.

Users: nurses, prescribers (doctors and non-medical prescribers), pharmacists, microbiology
consultants, clinical audit and mortality review.

### 2.2 Building blocks

| Component | Responsibility | Technology |
|---|---|---|
| Electronic Patient Record (EPR) | Clinical record of truth; encounters, observations, orders, administrations | Vendor platform |
| Observations Capture | Bedside entry of vital signs; writes to EPR | EPR module, mobile |
| Laboratory Interface | Receives results from LIS; posts to EPR | HL7 v2 / FHIR `Observation` |
| Patient Record Service | Serves allergies, current medicines, renal function, comorbidities, recorded wishes | FHIR API over EPR |
| Deterioration Risk Service | Computes risk score and contributing factors on new data | Python; model served via REST; invoked by CDS Hooks |
| Sepsis Care Service | Evaluates patient state against guidance ruleset; returns recommended steps and target times | Rules engine, versioned rulesets from guidance feed |
| Allergy & Interaction Checker | Screens proposed order against allergies and current medicines; classifies as hard stop or advisory | Vendor drug database + rules |
| Stewardship Check | Determines restricted status; raises approval request | Rules engine |
| Order Entry (CPOE) | Prescriber order composition and submission | EPR module |
| Approval Workflow | Microbiology approval for restricted agents | EPR workflow |
| Pharmacy Verification | Pharmacist review queue and verification | EPR module |
| eMAR | Administration recording | EPR module |
| Audit Service | Append-only clinical audit | EPR audit subsystem |

### 2.3 Data

| Store | Contents | Retention |
|---|---|---|
| EPR clinical database | Encounters, observations, results, orders, administrations, notes, consent and recorded wishes | Lifetime + 8 years |
| Audit store | Append-only access and action events: user, role, timestamp, entity, action | Lifetime + 8 years |
| CDS invocation log | CDS Hooks request context and response payloads, with service version | 8 years |
| Guidance ruleset repository | Versioned rulesets with effective dates | Indefinite |
| Model registry | Risk model artefacts and version metadata | Indefinite |

### 2.4 Runtime — prescribing an antimicrobial

1. Nurse records observations via Observations Capture; EPR persists with entry and observation
   times.
2. Laboratory Interface posts results as they return, each with specimen collection time,
   analysis time, and verifying user.
3. On new observations or results, EPR fires a CDS Hook. Deterioration Risk Service returns a
   score and contributing factors; request context and response are written to the CDS
   invocation log with the model version.
4. Sepsis Care Service evaluates against the guidance ruleset in force and returns recommended
   steps; ruleset version is recorded.
5. Prescriber opens Order Entry. On medicine selection, Allergy & Interaction Checker and
   Stewardship Check run synchronously.
6. A hard-stop allergy finding prevents submission. An advisory finding requires the prescriber
   to acknowledge, with an override reason captured as a coded value plus free text.
7. A restricted medicine routes to Approval Workflow; microbiology approval or rejection is
   recorded against the order.
8. Prescriber submits. The order carries the prescriber's identity and their role at the time of
   submission.
9. Pharmacy Verification queues the order; pharmacist verifies or queries.
10. eMAR records administration.
11. Audit Service records every step.

### 2.5 Deployment

Vendor EPR in the trust's data centre; risk service and rules services in the trust's private
cloud, invoked over CDS Hooks. Guidance rulesets promoted through a clinical safety review
before activation. Model promotion is gated by the trust's clinical safety officer per DCB0129.

### 2.6 Cross-cutting concerns

**Clinical audit.** Append-only. Every read and write records user, role, timestamp, and entity.
Order records carry the prescriber identity and role at time of submission. Override reasons are
captured as coded values.

**Versioning.** Guidance rulesets carry effective dates; the version used is recorded per
invocation. Risk model versions are recorded per invocation in the CDS invocation log.

**Access control.** Role-based. Prescribing rights are configured per user against scope of
practice; restricted-medicine rights are held separately and enforced by Order Entry.

**Clinical safety.** DCB0129/DCB0160 hazard log maintained for the risk service and the guidance
rulesets. Hard-stop rules are reviewed by the clinical safety officer.

**Resilience.** Where the risk service is unavailable, Order Entry proceeds without a score and
the absence is recorded.

---

## 3. Representation B — reasoning view

*Constructed from §1 after §2 was frozen, conforming to the Reasoning Viewpoint.*

### 3.1 Participants

| Participant | kind | accountability |
|---|---|---|
| Nurse (observations) | human | operational |
| Laboratory service | knowledge-source | operational |
| Patient record service | knowledge-source | none |
| Deterioration risk service | model | none |
| Sepsis care service | deterministic-service | none |
| Allergy & interaction checker | deterministic-service | operational |
| Stewardship check | deterministic-service | operational |
| Prescriber | human | statutory-professional |
| Microbiology consultant | human | statutory-professional |
| Pharmacist | human | statutory-professional |
| Patient | human | none |

### 3.2 Contributions

| Contribution | producer | epistemicStatus | confidence | validAt | revisability |
|---|---|---|---|---|---|
| `Observations` | Nurse | assertion | — | observation time | final-within-decision |
| `LabResult` | Laboratory service | retrievedFact | — | **specimen collection time** | final-within-decision |
| `PatientHistory` | Patient record service | retrievedFact | — | retrieval time | final-within-decision |
| `DeteriorationRisk` | Deterioration risk service | estimate | required | computation time; service revision recorded | revisable |
| `GuidanceRecommendation` | Sepsis care service | constraint | — | ruleset version in force | immutable within decision |
| `AllergyContraindication` | Allergy & interaction checker | constraint | — | check time | immutable within decision |
| `RestrictionDetermination` | Stewardship check | constraint | — | check time | immutable within decision |
| `PrescriberJudgment` | Prescriber | judgment | optional | order time | revisable |
| `MicrobiologyApproval` | Microbiology consultant | judgment | — | approval time | final-within-decision |
| `PharmacistVerification` | Pharmacist | judgment | — | verification time | final-within-decision |
| `PatientRefusal` | Patient | judgment † | — | expressed time | revisable |

† See `C3-findings.md` §1.1 — `judgment` is the closest available status and is not a good fit.

### 3.3 Evidence

| Evidence | provenance | asAt | supersededBy |
|---|---|---|---|
| Vital sign observations | Bedside capture, nurse identity | Observation time | Later observation set |
| Laboratory result | LIS, analyser, verifying user | Specimen collection time | Repeat sample result |
| Allergy and current medicine list | EPR patient record | Retrieval time | Record amendment |
| Renal function | LIS | Specimen collection time | Repeat result |
| National sepsis guidance | Guidance feed, versioned with effective date | Effective date of version in force | Later guidance version |

### 3.4 Authority

| | holder → | level | governs | limit | grantedBy |
|---|---|---|---|---|---|
| `AH1` | Allergy & interaction checker | binding | `PrescribingOutcome` | severe recorded allergy only; advisory findings are not binding | Trust medicines safety committee |
| `AH2` | Stewardship check | binding | `PrescribingOutcome` | restricted agents only; releasable by `AH4` | Antimicrobial stewardship committee |
| `AH3` | Prescriber | determinative | `PrescribingOutcome` | registered scope of practice; may not release `AH2` alone; may not act against `AH1` or `AH5` | Professional registration and trust clinical governance |
| `AH4` | Microbiology consultant | delegated | `RestrictionDetermination` | restricted-agent release only | Antimicrobial stewardship committee |
| `AH5` | Patient | **binding** | `PrescribingOutcome` | refusal of a proposed treatment by a competent patient | Law and professional ethics — **external to the system** |
| `AH6` | Sepsis care service | **advisory** | `PrescribingOutcome` | recommendation only; departure permitted with recorded reason | National guidance, adopted by trust |

### 3.5 Containment boundaries

| | Boundary | kind | determinism | bypassable |
|---|---|---|---|---|
| `CB1` | Hard-stop allergy check | policy-enforcement | deterministic | no |
| `CB2` | Stewardship restriction check | policy-enforcement | deterministic | only via `CB3` |
| `CB3` | Microbiology approval | human-approval | accountable-human | no |
| `CB4` | Prescriber order decision | human-approval | accountable-human | **no — the sole route from any machine output to the patient** |
| `CB5` | Pharmacy verification | human-approval | accountable-human | no |

### 3.6 Outcome

`PrescribingOutcome` — order placed, order withheld, or treatment declined. Committed to the
EPR and the administration record.

**Accountable participant.** The prescriber, for every order, in every branch. There is no
automated branch: no contribution reaches the patient except through `CB4`. Where a restricted
agent is involved the microbiology consultant is additionally accountable for the release, and
the pharmacist for verification.

### 3.7 Relations

**produces** — as §3.2.

**reliesOn** — `DeteriorationRisk` → observations, laboratory results. `GuidanceRecommendation`
→ observations, laboratory results, national guidance. `AllergyContraindication` → allergy and
current medicine list. `PrescriberJudgment` → observations, laboratory results, allergy list,
renal function.

**contributesTo** — `Observations`, `LabResult` → `DeteriorationRisk`, `GuidanceRecommendation`.
`PatientHistory` → `AllergyContraindication`, `RestrictionDetermination`. `DeteriorationRisk`,
`GuidanceRecommendation` → `PrescriberJudgment`. `PrescriberJudgment`, `MicrobiologyApproval`,
`PharmacistVerification`, `PatientRefusal` → `PrescribingOutcome`.

**constrains** — `AllergyContraindication`, `RestrictionDetermination` → `PrescribingOutcome`.
`GuidanceRecommendation` → `PrescriberJudgment` (advisory under `AH6`).

**holdsAuthority** — each participant to its record in §3.4.

**governs** — `AH1`, `AH2`, `AH3`, `AH5`, `AH6` → `PrescribingOutcome`; `AH4` →
`RestrictionDetermination`.

**mayOverride** — Prescriber → `GuidanceRecommendation` (with recorded reason, under `AH6`);
Prescriber → `DeteriorationRisk`. Prescriber **may not** override `AllergyContraindication`
(`AH1`), `RestrictionDetermination` without `AH4`, or `PatientRefusal` (`AH5`).

**escalatesTo** — `RestrictionDetermination` → microbiology consultant, trigger: restricted
agent proposed. `DeteriorationRisk` → senior clinician, trigger: score above escalation
threshold.

**passesThrough** — `PrescriberJudgment` → `CB1`, `CB2`, `CB4`. Restricted agents additionally →
`CB3`. `PrescribingOutcome` → `CB5`.

### 3.8 Conformance statement

**R1** — every contribution has a producer; the prescriber is the accountable participant for
every branch, with microbiology and pharmacy additionally accountable where involved.
**R2** — every `retrievedFact`, `estimate`, and `judgment` carries `reliesOn` to evidence with
provenance and as-at; laboratory results and guidance carry `supersededBy`.
**R3** — every contribution influencing the outcome is produced by a holder of an authority that
`governs` it; the determinative influence `AH3` is licensed and bounded by scope of practice,
`AH1`, and `AH5`.
**R4** — `DeteriorationRisk`, `GuidanceRecommendation`, and `PrescriberJudgment` all pass
through `CB4`, and machine constraints through `CB1`/`CB2`.
**R5** — evidential path via `reliesOn`/`contributesTo` with `validAt`/`asAt`; authority path via
`holdsAuthority`/`governs`, with ruleset and service revision recorded.
