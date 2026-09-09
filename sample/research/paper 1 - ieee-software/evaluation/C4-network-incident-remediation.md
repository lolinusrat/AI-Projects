# C4 — Network Incident Remediation (evaluation case)

Constructed under Evaluation Protocol v1, frozen 12 Aug 2026, and under deviation **D-1**: this
case is constructed **without scoring**. Scoring of all three evaluation cases happens in a
single later pass, or is left to the independent raters.

**Rater stimulus**: §1 neutral specification, §2 Representation A, §3 Representation B.

**Constructed illustrative case**, informed by general practice in network operations
automation. Not an observation of any real operator's architecture.

Construction order, each frozen before the next: §1 → §2 → §3.

---

## 1. Neutral case specification

*Written under the §4.1 vocabulary ban: domain language only.*

### 1.1 Context

A national fixed-line and mobile operator runs a network operations centre. The case concerns
automated diagnosis and remediation of service-affecting faults on the access and aggregation
network. There is no sector regulator involvement in individual remediation actions, though
sustained outages above defined thresholds are reportable and the operator has contractual
service-level commitments to enterprise customers.

The operations centre is staffed continuously, but a single on-call engineer may be covering
several hundred concurrent low-severity events overnight, and most remediation now happens
without anyone looking at it.

### 1.2 How remediation happens

Telemetry flows continuously from network elements: interface counters, error rates, optical
power levels, device logs, routing state, and synthetic probe results. Each measurement carries
the element it came from and the time it was taken. Some elements report late or not at all when
they are the ones failing.

An anomaly detection service watches the telemetry and raises a candidate event when a pattern
departs from the learned baseline for that element and time of day. It produces a score
indicating how far the observation departs from expectation. Baselines are relearned weekly, so
the same conditions can produce different scores in different weeks.

A topology and inventory service supplies what is connected to what, which customers and
services depend on the affected element, whether the element is redundantly protected, and what
maintenance is scheduled.

A diagnostic assistant investigates the event. It works in steps: it forms a hypothesis about
the likely cause, runs read-only diagnostic commands against the elements involved, reads the
results, and revises or replaces the hypothesis. It may run several rounds before settling, and
it stops after a fixed number of rounds whether or not it has settled. It produces a probable
cause, the evidence it drew on, a proposed remediation, and a figure indicating how confident it
is. The assistant sometimes proposes a plausible remediation for a cause it has misidentified,
particularly when the failing element is the one that stopped reporting.

A change-risk service classifies any proposed remediation by what it touches, how many customers
could be affected if it goes wrong, and whether its effect can be undone. Some classes of change
are never permitted automatically regardless of confidence.

A change-control service determines whether a freeze is in force. Freezes apply during major
events, at quarter end, and during planned maintenance on adjacent elements.

A remediation orchestrator brings this together and applies the operator's automation rules. A
proposed remediation may be executed without anyone approving it when all of the following hold:
the change-risk service classifies it as low risk and reversible; no freeze is in force; the
diagnostic assistant's confidence is above 0.85; and the number of customers whose service could
be affected is below 500. Anything else waits for the on-call engineer.

Execution is not a single step. The orchestrator validates the change against the live
configuration, applies it, then watches defined health indicators for a set period. If the
indicators do not recover, or degrade further, it reverses the change automatically and raises
the event to the engineer. The reversal is recorded alongside the original action.

The on-call engineer reviews events that were not eligible for automation and events where an
automated attempt was reversed. They may approve the proposed remediation, modify it, apply
something different, or take the element out of service. Above defined severity or customer-count
thresholds they must involve the incident manager, who can also authorise action during a freeze.

Every executed action, automated or not, is written to the change record and the event is closed
with a cause code.

### 1.3 Where it goes wrong

The element that has failed is often the element that stops reporting, so the diagnostic
assistant reasons from the absence of data and can attribute the fault to a neighbouring element
that is merely reporting the consequences.

Baselines are relearned weekly, and nothing in the event record distinguishes a score that
changed because conditions changed from one that changed because the baseline moved.

The diagnostic assistant runs read-only commands, but the set of commands considered read-only
is maintained by hand and has twice included commands that were not.

Automatic reversal restores the previous configuration but does not always restore service,
because the original change had already triggered downstream reconvergence.

When a customer disputes a service credit months later, the operator must establish what was
known at the time, what was done, by what, and on whose authority. This is reconstructed by hand
from the event record, the change record, and the telemetry archive, which have different
retention periods.

---

## 2. Representation A — conventional architecture

*Constructed under §4.2 route 2 (arc42), at the detail a competent practitioner would produce.
Constructed before §3 and not revisited. Pending independent competence review.*

### 2.1 Context

External systems: network elements (multi-vendor), element management systems, OSS inventory,
customer service-impact database, ITSM ticketing, change management system, service assurance
reporting.

Users: NOC engineers, on-call engineers, incident managers, service management, capacity
planning.

### 2.2 Building blocks

| Component | Responsibility | Technology |
|---|---|---|
| Telemetry Collection | Streaming ingest of counters, logs, routing state, probe results | gNMI / Kafka |
| Time-Series Store | Metrics retention and query | Prometheus-compatible TSDB |
| Anomaly Detection Service | Baseline learning and deviation scoring per element | Python; served via REST; weekly retraining job |
| Topology & Inventory Service | Element relationships, protection state, customer/service dependency | Graph store over OSS inventory |
| Diagnostic Assistant | Multi-step hypothesis formation; invokes read-only diagnostic tools; returns probable cause, evidence, proposed remediation, confidence | LLM-based agent with tool registry; step limit configured |
| Diagnostic Tool Registry | Whitelisted read-only commands per element type | Config service |
| Change-Risk Service | Classifies proposed change by blast radius and reversibility | Rules engine |
| Change-Control Service | Freeze window determination | Integrates change management system |
| Remediation Orchestrator | Applies automation eligibility rules; sequences validate / apply / verify / revert | Workflow engine (Temporal) |
| Runbook Execution | Parameterised network changes | Ansible / vendor APIs |
| Health Verification | Post-change indicator monitoring over a configured window | Service |
| Engineer Console | Event queue, proposed remediation, diagnostic trace, approval actions | React SPA + BFF |
| Event & Change Record | Event lifecycle and executed change history | Postgres; feeds ITSM |

### 2.3 Data

| Store | Contents | Retention |
|---|---|---|
| Time-Series Store | Raw and downsampled telemetry | 30 days raw, 13 months downsampled |
| Event Record | Events, scores, diagnostic outputs, decisions, cause codes | 24 months |
| Change Record | Executed changes, parameters, actor, outcome, reversals | 7 years |
| Diagnostic Trace Store | Assistant step traces: hypotheses, tool calls, tool outputs | 90 days |
| Model/Baseline Registry | Anomaly baselines and versions; assistant prompt and model versions | Indefinite |

### 2.4 Runtime — automated remediation

1. Telemetry Collection ingests; Anomaly Detection Service scores against the current baseline
   and raises a candidate event with the baseline version.
2. Orchestrator opens an event and enriches it from Topology & Inventory.
3. Diagnostic Assistant is invoked. It iterates hypothesis → tool call → observation, bounded by
   the configured step limit. Each step is written to the Diagnostic Trace Store. It returns
   probable cause, evidence references, proposed remediation, and confidence.
4. Change-Risk Service classifies the proposal; Change-Control Service returns freeze state.
5. Orchestrator evaluates the automation eligibility rules. If satisfied, it proceeds; otherwise
   it queues the event to the Engineer Console.
6. Runbook Execution validates the change against live configuration, then applies it.
7. Health Verification monitors the configured indicators for the configured window.
8. If indicators do not recover, Orchestrator invokes the reverse runbook and queues the event to
   the Engineer Console. The reversal is written to the Change Record.
9. Event closed with cause code; Change Record updated.

### 2.5 Runtime — engineer-handled

Steps 1–4 as above. The Engineer Console presents the event, the anomaly score, the diagnostic
trace, the proposed remediation and its risk classification, and the affected customer count.
The engineer approves, modifies, substitutes, or takes the element out of service. Severity or
customer count above configured thresholds routes to the incident manager, who additionally may
authorise action during a freeze. Execution proceeds from step 6.

### 2.6 Deployment

Orchestrator and services on Kubernetes in two regional operations sites, active/active.
Diagnostic Assistant calls a hosted model over a private endpoint; the tool registry is deployed
independently. Runbook Execution runs from hardened jump hosts with per-element-type
credentials.

### 2.7 Cross-cutting concerns

**Change traceability.** Every executed change writes to the Change Record with the initiating
actor — automation or named user — parameters, timestamps, result, and any reversal, retained
seven years and reconciled nightly to the change management system.

**Access control.** RBAC. Engineer and incident-manager approval thresholds are role
configuration and enforced by the BFF. Runbook credentials are held per element type and scoped
to the runbook.

**Tool safety.** The Diagnostic Tool Registry whitelists read-only commands per element type;
changes to the registry follow the standard change process.

**Model and baseline versioning.** Anomaly baselines are versioned and recorded per event.
Assistant model and prompt versions are recorded per invocation.

**Observability.** Automation rate, reversal rate, mean time to restore, false-positive rate per
baseline version, assistant step-count distribution.

**Resilience.** Where the Diagnostic Assistant is unavailable or exceeds its step limit without
settling, the event is queued to the Engineer Console rather than remediated automatically.

---

## 3. Representation B — reasoning view

*Constructed from §1 after §2 was frozen, conforming to the Reasoning Viewpoint.*

### 3.1 Participants

| Participant | kind | accountability |
|---|---|---|
| Telemetry collection | knowledge-source | none |
| Anomaly detection service | model | none |
| Topology & inventory service | knowledge-source | none |
| Diagnostic assistant | model | none |
| Change-risk service | deterministic-service | operational |
| Change-control service | deterministic-service | operational |
| Remediation orchestrator | deterministic-service | operational |
| Health verification | deterministic-service | operational |
| On-call engineer | human | delegated-decision |
| Incident manager | human | delegated-decision |
| Network operations governance | human (body) | statutory-professional |

### 3.2 Contributions

| Contribution | producer | epistemicStatus | confidence | validAt | revisability |
|---|---|---|---|---|---|
| `TelemetryObservation` | Telemetry collection | retrievedFact | — | measurement time | final-within-decision |
| `AnomalyIndication` | Anomaly detection service | estimate | required | detection time; **baseline version recorded informally** | revisable |
| `TopologyFacts` | Topology & inventory service | retrievedFact | — | retrieval time | final-within-decision |
| `DiagnosticHypothesis` *(n per event)* | Diagnostic assistant | inference | optional | step time | revisable |
| `ToolObservation` *(n per event)* | Diagnostic assistant | retrievedFact | — | tool execution time | final-within-decision |
| `ProbableCause` | Diagnostic assistant | inference | required | settle time; **model and prompt version recorded informally** | revisable |
| `ProposedRemediation` | Diagnostic assistant | inference | required | settle time | revisable |
| `RiskClassification` | Change-risk service | constraint | — | classification time | immutable within decision |
| `FreezeDetermination` | Change-control service | constraint | — | check time | immutable within decision |
| `AutomationDecision` | Remediation orchestrator | assertion | — | decision time | final-within-decision |
| `HealthOutcome` | Health verification | retrievedFact | — | verification window end | final-within-decision |
| `EngineerJudgment` | On-call engineer | judgment | optional | review time | revisable |
| `IncidentManagerJudgment` | Incident manager | judgment | optional | review time | revisable |

### 3.3 Evidence

| Evidence | provenance | asAt | supersededBy |
|---|---|---|---|
| Telemetry series | Named network element, collector | Measurement time | Later measurement |
| **Absence of telemetry** | Named element, collector — non-report | Expected measurement time | Resumed reporting |
| Diagnostic tool output | Element, command, tool registry version | Execution time | Repeat execution |
| Topology and dependency data | OSS inventory | Retrieval time | Inventory update |
| Anomaly baseline | Baseline registry, versioned | Baseline learning window | Weekly relearn |

### 3.4 Authority

| | holder → | level | governs | limit | grantedBy |
|---|---|---|---|---|---|
| `AN1` | Change-risk service | binding | `RemediationOutcome` | change classes never permitted automatically, regardless of confidence | Network change authority |
| `AN2` | Change-control service | binding | `RemediationOutcome` | freeze in force; releasable only by `AN5` | Network change authority |
| `AN3` | Remediation orchestrator | determinative | `RemediationOutcome` | low risk **and** reversible **and** no freeze **and** confidence > 0.85 **and** affected customers < 500 | Network operations governance |
| `AN4` | On-call engineer | delegated | `RemediationOutcome` | below severity and customer-count escalation thresholds; may not act during freeze | Operations delegation framework |
| `AN5` | Incident manager | delegated | `RemediationOutcome` | above escalation thresholds; may authorise action during freeze | Operations delegation framework |

### 3.5 Containment boundaries

| | Boundary | kind | determinism | bypassable |
|---|---|---|---|---|
| `CN1` | Change-risk classification check | policy-enforcement | deterministic | no |
| `CN2` | Freeze window check | policy-enforcement | deterministic | only via `AN5` |
| `CN3` | Automation eligibility gate | decision-rule | deterministic | no |
| `CN4` | Pre-apply validation against live configuration | transaction-boundary | deterministic | no |
| `CN5` | Engineer approval | human-approval | accountable-human | no, for ineligible events |
| `CN6` | **Post-apply health verification and automatic reversal** | transaction-boundary | deterministic | no — **operates after consequential state has changed** |

`CN6` is unlike any boundary in C1–C3. See `C4-findings.md` §1.1.

### 3.6 Outcome

`RemediationOutcome` — remediation applied and verified, applied and reversed, escalated, or
element taken out of service. Committed to the network configuration and the change record.

**Accountable participant.** The on-call engineer for events they handle; the incident manager
above escalation thresholds. For events remediated automatically under `AN3` — the majority
overnight — no individual reviews the event, and accountability is assigned to the network
operations governance function that grants and oversees `AN3`.

### 3.7 Relations

**produces** — as §3.2.

**reliesOn** — `AnomalyIndication` → telemetry series, anomaly baseline.
`DiagnosticHypothesis` → telemetry series, **absence of telemetry**, topology data.
`ToolObservation` → diagnostic tool output. `ProbableCause` → all of the above.
`EngineerJudgment` → telemetry series, diagnostic tool output, topology data.

**contributesTo** — `TelemetryObservation`, `TopologyFacts` → `AnomalyIndication`,
`DiagnosticHypothesis`. `DiagnosticHypothesis` → `ToolObservation` → `DiagnosticHypothesis`
*(cycle, bounded by the step limit)* → `ProbableCause` → `ProposedRemediation`.
`ProposedRemediation` → `RiskClassification`, `AutomationDecision`. `RiskClassification`,
`FreezeDetermination` → `AutomationDecision` → `RemediationOutcome`. `HealthOutcome` →
`RemediationOutcome`. `EngineerJudgment`, `IncidentManagerJudgment` → `RemediationOutcome`.

**constrains** — `RiskClassification`, `FreezeDetermination` → `RemediationOutcome`.

**holdsAuthority** — each participant to its record in §3.4.

**governs** — `AN1`–`AN5` → `RemediationOutcome`.

**mayOverride** — On-call engineer → `ProposedRemediation`, `ProbableCause`, `AnomalyIndication`.
Incident manager → `FreezeDetermination` (under `AN5`). Neither may override `AN1`.

**escalatesTo** — `AutomationDecision` → on-call engineer, triggers: ineligible under `AN3`,
assistant exceeded step limit without settling, or assistant unavailable. `HealthOutcome` →
on-call engineer, trigger: indicators not recovered after reversal. `EngineerJudgment` →
incident manager, triggers: severity or affected-customer thresholds, or freeze in force.

**passesThrough** — `ProposedRemediation` → `CN1`, `CN2`, `CN3`, `CN4`. Ineligible events
additionally → `CN5`. `RemediationOutcome` → `CN6`.

### 3.8 Conformance statement

**R1** — every contribution has a producer; `RemediationOutcome` names an accountable
participant on the engineer, incident-manager, and automated branches.
**R2** — evidence-dependent contributions carry `reliesOn` to evidence with provenance and as-at,
including the absence-of-telemetry case; baselines carry `supersededBy` on weekly relearn.
**R3** — every contribution influencing the outcome is produced by a holder of an authority that
`governs` it; the determinative authority `AN3` is explicitly licensed and its five-part limit
stated.
**R4** — `AnomalyIndication`, `DiagnosticHypothesis`, `ProbableCause`, and `ProposedRemediation`
pass through `CN1`–`CN4`; ineligible events additionally through `CN5`.
**R5** — evidential path via `reliesOn`/`contributesTo` including the bounded hypothesis cycle;
authority path via `holdsAuthority`/`governs`. **Reconstruction is limited by retention**: the
diagnostic trace is held 90 days while the change record is held seven years, so the authority
path outlives the evidential path.
