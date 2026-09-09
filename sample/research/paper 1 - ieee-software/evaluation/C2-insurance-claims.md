# C2 — Insurance Claims (evaluation case)

Constructed under Evaluation Protocol v1, frozen 12 Aug 2026. This file is the **rater
stimulus**: §1 the neutral specification, §2 Representation A, §3 Representation B. It contains
no scores and no modification log — those are in `C2-findings.md`, which must not be given to
raters.

**This is a constructed illustrative case**, informed by general practice in motor claims
handling. It is not an observation of any real insurer's architecture and must not be presented
as one.

Construction order, each frozen before the next: §1 → §2 → §3.

---

## 1. Neutral case specification

*Written under the §4.1 vocabulary ban: domain language only.*

### 1.1 Business context

A general insurer settles motor claims for private customers. Volume is roughly 400,000 claims a
year. Conduct regulation requires the insurer to handle claims promptly and fairly, to operate a
complaints process, and to be able to explain on request how a particular claim was assessed.
The regulator samples settled and declined claims periodically. Claim files are retained for
seven years.

### 1.2 How a claim is handled

A customer notifies a claim through the mobile app, the web portal, or the call centre, and
uploads photographs of the damage, a repair quote where they have one, and a police reference
where the incident was reported.

A document-processing service reads the uploaded photographs and documents and produces a
structured version of the claim: date, time and location of the incident, vehicle registration
and description, a description of the damage, the amount being claimed, and any third parties
named. It reports a figure indicating how reliable it considers its own reading, which falls
when photographs are poor or handwriting is unclear.

Policy details are retrieved from the policy administration system: the cover in force, the
excess, any endorsements, the inception and renewal dates, and whether premiums are up to date.
Policy records change over time, and the version that matters is the one in force on the date of
the incident rather than the version current when the claim is assessed.

Claims history is retrieved: the customer's previous claims, any previous fraud markers, and
claims linked to the same household or vehicle.

A fraud scoring service produces a score between 0 and 1 indicating how likely the claim is to
be fraudulent, along with the indicators that most influenced the score. The service is
retrained each quarter, and scores from different versions are not directly comparable.

A damage estimation service produces an expected repair or settlement cost, as a range, from the
photographs and any repair quote.

A coverage rules engine determines whether the policy in force on the date of the incident
covers the event claimed for, calculates the excess that applies, and identifies any policy
condition that has been breached. Its determination is not negotiable — a claim outside cover
cannot be settled as though it were within cover.

A claims decision service brings all of this together and applies the insurer's settlement
rules. A claim may be settled without anyone looking at it when all of the following hold: the
coverage rules engine has determined the event is covered; the estimated cost is £5,000 or less;
the fraud score is below 0.2; and the document-processing service's reliability figure is above
0.8. Any claim failing one or more of these tests is passed to a claims handler, as is any claim
where the fraud service and the damage service point in opposite directions.

A claims handler reviews the file, may ask the customer for more information, may revise the
settlement figure up or down, and may settle claims up to £25,000. Claims above £25,000 go to a
senior handler, who may settle up to £100,000. Above £100,000 the claim goes to the claims
committee. Handlers routinely settle above the estimated figure where doing so closes a disputed
case quickly, and are permitted to do so within their limit.

Settlements that have been agreed pass to the payment system, which pays the customer or the
repairer and records the settlement against the policy in the policy administration system.

### 1.3 Where it goes wrong

Photographs are frequently poor. The document-processing service sometimes misreads the amount
claimed or the date of the incident, and its reliability figure does not always fall when it
does.

Policy records are occasionally amended after a claim has been assessed — a backdated
endorsement, or a correction to the excess — so an assessment can rest on policy details that
later turn out to have been wrong for the date of the incident.

The fraud service and the damage service disagree in a small but persistent fraction of claims:
a high fraud score on damage that is entirely consistent with the photographs, or a low fraud
score on a claim a handler would consider obviously suspect.

Because the fraud service is retrained quarterly, a claim assessed in one quarter and reopened
in the next may be scored differently on the same information, and nothing in the claim file
distinguishes a change of score caused by new information from one caused by a new model
version.

When a customer complains about how their claim was handled, the complaints team assembles the
answer by asking the claims platform team to retrieve the relevant records.

---

## 2. Representation A — conventional architecture

*Constructed under §4.2 route 2: no suitable published third-party description was available, so
this follows the arc42 structure, producing context, building-block, runtime, deployment, and
cross-cutting views at the level of detail a competent practitioner would produce for a system
of this size. Constructed before §3 and not revisited afterwards. Pending independent competence
review per §4.2 rule 3.*

### 2.1 Context

External systems: Policy Administration (system of record for policies), Payment Gateway,
Customer App and Portal, Call Centre CRM, Document Store, Regulator Reporting extract.

Primary users: customers, claims handlers, senior handlers, complaints team, claims operations.

### 2.2 Building blocks

| Component | Responsibility | Technology |
|---|---|---|
| Claims Intake API | Accepts notifications from app, portal, CRM; validates payload; creates claim record | Java / Spring Boot |
| Document Processing Service | OCR and extraction over photographs and documents; returns structured claim fields and a reliability figure | Python; vision + LLM extraction; served via REST |
| Policy Data Client | Retrieves policy in force for a given date from Policy Administration | Java; REST client with circuit breaker |
| Claims History Client | Retrieves prior claims and linkage data | Java; REST client |
| Fraud Scoring Service | Returns fraud score and top indicators | Python; gradient-boosted model; served via REST |
| Damage Estimation Service | Returns cost range from images and quotes | Python; regression model; served via REST |
| Coverage Rules Engine | Evaluates cover, excess, and breached conditions | DMN rules engine, versioned rulesets |
| Claims Decision Service | Orchestrates the above; applies settlement rules; routes to auto-settlement or handler queue | Java / Spring Boot; BPMN process |
| Claims Handler Workbench | Presents claim file; captures handler decision and settlement figure | React SPA + BFF |
| Payment Service | Instructs payment; confirms and records settlement | Java; integrates Payment Gateway |
| Notification Service | Customer communications | Java |
| Audit Service | Append-only record of process events | Java; writes to Audit Store |

### 2.3 Data

| Store | Contents | Retention |
|---|---|---|
| Claims DB | Claim records, extracted fields, service responses, decision and settlement | 7 years |
| Document Store | Original uploads, immutable, content-addressed | 7 years |
| Audit Store | Append-only process events with correlation ID, timestamp, actor, service version | 7 years |
| Feature Store | Features served to fraud and damage models | 13 months |
| Model Registry | Model artefacts and version metadata | Indefinite |

### 2.4 Runtime — automated settlement

1. Intake API creates the claim and stores uploads in the Document Store.
2. Decision Service starts the claims process (BPMN) with a correlation ID.
3. Document Processing Service returns extracted fields and a reliability figure.
4. Policy Data Client retrieves the policy as at the incident date; Claims History Client
   retrieves prior claims.
5. Fraud Scoring Service and Damage Estimation Service are called in parallel; both responses
   are persisted to the Claims DB with the model version from the Model Registry.
6. Coverage Rules Engine evaluates cover; ruleset version is persisted.
7. Decision Service applies the settlement rules configured for the process. Where all
   auto-settlement conditions are met, the claim proceeds to payment.
8. Payment Service instructs the payment and writes the settlement back to Policy Administration.
9. Audit Service records each step.

### 2.5 Runtime — referral to a handler

Steps 1–6 as above. At step 7, if any auto-settlement condition fails, or the fraud and damage
responses conflict per the configured conflict rule, the Decision Service places the claim on
the handler queue with the assembled claim file. The Workbench presents the extracted fields,
the model responses and their indicators, the coverage result, and the document images. The
handler records a decision and a settlement figure. The Workbench enforces the handler's
approval limit from their role before submitting; claims above the limit are routed to a senior
handler queue. On approval the process resumes at step 8.

### 2.6 Deployment

Kubernetes, three environments. Model services scale independently and are deployed via the
model registry promotion pipeline. Rules engine deploys rulesets independently of application
releases. Blue/green for the Decision Service.

### 2.7 Cross-cutting concerns

**Audit and traceability.** Every inbound and outbound service call carries a correlation ID.
The Audit Store records the event type, timestamp, calling identity, service version, and a hash
of request and response, for seven years. Model and ruleset versions are persisted against each
claim.

**Security.** OAuth2 with OIDC; role-based access control in the Workbench. Handler approval
limits (£25,000 / £100,000) are held as role claims and enforced by the BFF before submission.

**Model lifecycle.** Models are registered, versioned, and promoted through the registry.
Quarterly retraining for the fraud model. Drift and performance dashboards per model.

**Resilience.** Circuit breakers on all external clients. Where the Damage Estimation Service is
unavailable the claim is routed to a handler rather than settled automatically.

**Monitoring.** Latency, error rate, queue depth, auto-settlement rate, and model score
distributions.

---

## 3. Representation B — reasoning view

*Constructed from §1 after §2 was frozen, conforming to the Reasoning Viewpoint: six elements,
nine relations, R1–R5.*

### 3.1 Participants

| Participant | kind | accountability |
|---|---|---|
| Document processing service | model | none |
| Policy retrieval service | knowledge-source | none |
| Claims history retrieval service | knowledge-source | none |
| Fraud scoring service | model | none |
| Damage estimation service | model | none |
| Coverage rules engine | deterministic-service | operational |
| Claims decision service | deterministic-service | operational |
| Claims handler | human | delegated-decision |
| Senior claims handler | human | delegated-decision |
| Claims governance function | human (body) | statutory-professional |

### 3.2 Contributions

| Contribution | producer | epistemicStatus | confidence | validAt | revisability |
|---|---|---|---|---|---|
| `ExtractedClaim` | Document processing service | inference | reported (reliability figure) | upload time | revisable |
| `PolicyPosition` | Policy retrieval service | retrievedFact | — | **as at incident date** | final-within-decision |
| `ClaimsHistory` | Claims history retrieval service | retrievedFact | — | retrieval time | final-within-decision |
| `FraudIndicator` | Fraud scoring service | estimate | required (0–1) | scoring time; model version recorded | revisable |
| `LossEstimate` | Damage estimation service | estimate | required (range) | scoring time | revisable |
| `CoverageDetermination` | Coverage rules engine | constraint | — | ruleset version in force at incident date | immutable within decision |
| `SettlementDecisionOrReferral` | Claims decision service | assertion | — | decision time | final-within-decision |
| `HandlerJudgment` | Claims handler | judgment | optional | review time | revisable |
| `SeniorHandlerJudgment` | Senior claims handler | judgment | optional | review time | revisable |

### 3.3 Evidence

| Evidence | provenance | asAt | supersededBy |
|---|---|---|---|
| Claim photographs and documents | Customer upload, content-addressed in document store | Upload timestamp | — |
| Policy record | Policy administration system | Incident date | Later endorsement or correction, where backdated |
| Prior claims and linkage data | Claims data store | Retrieval timestamp | — |
| Repair quote | Customer or approved repairer | Quote date | Revised quote |

### 3.4 Authority

| | holder → | level | governs | limit | grantedBy |
|---|---|---|---|---|---|
| `AC1` | Coverage rules engine | binding | `SettlementOutcome` | none — cover determination cannot be set aside | Product governance |
| `AC2` | Claims decision service | determinative | `SettlementOutcome` | only where cover is positive, estimate ≤ £5,000, fraud score < 0.2, extraction reliability > 0.8, and no conflict | Claims governance function |
| `AC3` | Claims handler | delegated | `SettlementOutcome` | ≤ £25,000; may not set aside `AC1` | Claims delegation framework |
| `AC4` | Senior claims handler | delegated | `SettlementOutcome` | ≤ £100,000; may not set aside `AC1` | Claims delegation framework |

### 3.5 Containment boundaries

| | Boundary | kind | determinism | bypassable |
|---|---|---|---|---|
| `CB1` | Coverage determination check | policy-enforcement | deterministic | no |
| `CB2` | Automated-settlement eligibility gate | decision-rule | deterministic | no |
| `CB3` | Handler approval | human-approval | accountable-human | no, for referred claims |
| `CB4` | Payment authorisation limit check | transaction-boundary | deterministic | no |

### 3.6 Outcome

`SettlementOutcome` — settle at an amount, decline, or refer. Committed to the payment system
and the policy administration system.

**Accountable participant.** In this illustrative design, the claims handler is accountable for
claims they settle, and the senior handler for claims within their limit. For claims settled
automatically under `AC2`, no individual reviews the claim, and accountability is assigned to
the claims governance function that grants and oversees `AC2`. R1 requires that party to be
named rather than left implicit.

### 3.7 Relations

**produces** — each participant to its contributions in §3.2.

**reliesOn** — `ExtractedClaim` → photographs and documents. `FraudIndicator` → prior claims and
linkage data, photographs. `LossEstimate` → photographs, repair quote. `CoverageDetermination` →
policy record. `HandlerJudgment` → photographs, policy record, repair quote.

**contributesTo** — `ExtractedClaim` → `FraudIndicator`, `LossEstimate`, `CoverageDetermination`.
`PolicyPosition` → `CoverageDetermination`. `ClaimsHistory` → `FraudIndicator`. `FraudIndicator`,
`LossEstimate`, `CoverageDetermination` → `SettlementDecisionOrReferral`.
`SettlementDecisionOrReferral` → `SettlementOutcome`. `HandlerJudgment` → `SettlementOutcome`.

**constrains** — `CoverageDetermination` → `SettlementOutcome`.

**holdsAuthority** — coverage rules engine → `AC1`; claims decision service → `AC2`; claims
handler → `AC3`; senior claims handler → `AC4`.

**governs** — `AC1`–`AC4` → `SettlementOutcome`.

**mayOverride** — claims handler → `LossEstimate` (may revise the settlement figure); claims
handler → `FraudIndicator` (may settle despite an elevated score, within `AC3`). Neither may
override `CoverageDetermination`.

**escalatesTo** — `FraudIndicator` → claims handler, trigger: score ≥ 0.2. `ExtractedClaim` →
claims handler, trigger: reliability ≤ 0.8. `LossEstimate` → claims handler, trigger: estimate >
£5,000. Conflict between `FraudIndicator` and `LossEstimate` → claims handler. Claims handler →
senior claims handler, trigger: settlement > £25,000.

**passesThrough** — `SettlementDecisionOrReferral` → `CB1`, `CB2`. Referred claims additionally →
`CB3`. `SettlementOutcome` → `CB4`.

### 3.8 Conformance statement

**R1** — every contribution in §3.2 has a named producer; `SettlementOutcome` names an
accountable participant on both the referred and the automated branch (§3.6).
**R2** — every contribution with status `retrievedFact`, `inference`, `estimate`, or `judgment`
has `reliesOn` edges to evidence carrying provenance and an as-at time (§3.3). The policy record
carries `supersededBy` for backdated amendment.
**R3** — every contribution influencing `SettlementOutcome` is produced by a participant holding
an authority that `governs` it (`AC1`–`AC4`); the determinative influence, `AC2`, is explicitly
licensed and limited.
**R4** — `ExtractedClaim`, `FraudIndicator`, `LossEstimate`, and the handler judgments all pass
through `CB1` and `CB2`, and referred claims through `CB3`.
**R5** — evidential path reconstructable via `reliesOn` and `contributesTo` with `validAt` and
`asAt`; authority path reconstructable via `holdsAuthority` and `governs`, with the ruleset and
model versions recorded against the contributions that carry them.
