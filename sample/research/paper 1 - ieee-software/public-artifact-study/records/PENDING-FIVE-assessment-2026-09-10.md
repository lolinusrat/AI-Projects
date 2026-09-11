# Gate-by-gate assessment of the five recovered Stratum A positions — 10 September 2026

Retrieval route and A0 basis: `records/PENDING-RESOLUTION-zenodo-five-2026-09-10.md`.
All five: **A0 PASS** (deposit corroborated under extended EC-5), **I5 PASS** (all published
between 2025-12-13 and 2026-04-07, inside the §4 window of 1 Jan 2022 – 31 Aug 2026),
**I6 PASS** (English), **I7 PASS** (publicly retrievable and captured here via the publisher route).

---

## pos 2515 — *Neural ERP Mesh: Brain-Computer Interfaces for Cognitive ERP Navigation in High-Stakes Medical Environments* — **INCLUDE (MARGINAL)**

- **I1 PASS.** §3 "Architectural Framework for Neural-ERP Integration": a layered architecture with
  Fig 2 (layered framework) and Table 2 (security and communication layers).
- **I2 PASS.** EEG + eye-tracking signals classified by ML ("machine learning classification
  algorithms", "adaptive classifiers"); an intent-recognition layer translates classified neural
  patterns into ERP operations.
- **I4 PASS.** ≥4 named, interacting components: BCI hardware → intent-recognition layer →
  protocol/communication layer → ERP middleware → ERP modules → visual feedback layer.
- **I3 PASS on limb (c), MARGINAL.** §4's represented path: a motor-imagery pattern confirms a graft
  selection, which "causes backend queries on several ERP modules, real-time inventory checks,
  expiration date and lot number checks against recall databases ... **and automatically enters the
  selection decision into the surgical case documentation system**." The classifier's output
  determines the content of an auditable clinical record about a named patient's procedure, and the
  subject matter is patient safety (limb a).

  **Why marginal, and the case against:** the artifact's dominant represented outcome is
  *information access* — queries, displays, a heads-up interface — which is the I3-failing shape.
  The consequential clinical judgment is the surgeon's; the AI functions as an input modality.
  **Why included anyway:** it is the **C-070** line exactly — C-070 automates reporting and auditing
  rather than the hiring decision, and was included on I3(c) because the AI output determines the
  content of an immutable, contestable record about a person. Here the classifier determines what
  is written into the surgical case record.
  **→ Adjudicate with C-070 and the POS 141 / POS 615 pair.**

## pos 2563 — *Agentic AI in Claims Processing* — **INCLUDE (MARGINAL)**

- **I1 PASS.** §3 "Technical Architecture and Implementation Framework": functional layers plus a
  specialized-agent architecture, with Table 3 mapping component → function → implementation.
- **I2 PASS.** Notification, classification, coverage, investigation and settlement agents, each
  "combining neural processing with symbolic reasoning"; supervised ML fraud scoring.
- **I4 PASS.** ≥4 named interacting components: five agents + workflow orchestration + shared
  enterprise knowledge system (vector + relational) + compliance framework.
- **I3 PASS on limb (a), MARGINAL.** Insurance claims: the coverage agent performs policy
  interpretation, the investigation agent scores fraud, and the settlement agent does payment
  calculation, recorded as "Automated + human approval". These bear directly on a claimant's money.

  **Why marginal:** the artifact states that it "maintains separation between automated
  recommendations and final determinations, ensuring human authority over consequential decisions"
  and that decision support operates "without autonomous determination authority for high-stakes
  cases". That is the same disclaimer shape as **B-459** (NEET risk score), which was included and
  flagged, and as Cabinet Office Assist, which was excluded.
  **→ This is a fifth member of the B-459 / B-1898 / B-2052 / C-1507 / B-454 cluster and must be
  adjudicated with it, not separately.** The operational distinction that cluster needs — *output
  available as context* versus *output contributing to a represented consequential decision* —
  decides this position too.

## pos 2823 — *Governed Hyperautomation for CRM and ERP* — **EXCLUDE, first failing I3**

- I1 PASS (§VII "Reference Pattern for Enterprise-Scale Deployment", four functional layers),
  I2 PASS (generative AI services: NLP, predictive analytics, content generation via REST APIs),
  I4 PASS (orchestration layer, automation-workers layer, governance fabric, monitoring and
  observability layer, plus CRM/ERP systems and API connectors).
- **I3 FAILS.** The consequential execution in this architecture is performed by **RPA bots**
  "executing repetitive tasks through UI interactions or API calls"; the AI services sit beside them
  supplying "conversational CRM interfaces, automated documentation, intelligent inquiry routing,
  and predictive analytics". No decision or action path is represented in which an AI component's
  output contributes to the outcome. This is the recurring shape already recorded in RESUME §7 —
  *a consequential path that contains no AI* (Perfect Order, SAP CAP events-to-business-actions,
  the Temenos Payments Hub at C/640, World Monitor at D/212).
- *Note:* "intelligent inquiry routing" is the one phrase that gestures at an AI-borne consequential
  path, but it is a passing mention with no represented flow, not an architecture of one.

## pos 3085 — *The Proactive Paradigm: Multi-Agent AI Systems for Autonomous Network Operations* — **INCLUDE**

- **I1 PASS.** §3 "A Multi-Agent AI Framework for Network Operations", agent class by agent class,
  with §5 covering implementation and system integration.
- **I2 PASS.** Analyst Agents perform anomaly detection, pattern recognition and predictive
  forecasting; §4 compares model families for the Analyst role.
- **I4 PASS.** Collector → Analyst → Resolver → Coordinator agents plus the Network Digital Twin,
  with the interactions among them specified (tasking, prioritisation, conflict prevention,
  validation gate).
- **I3 PASS on limb (b), CLEAR — not marginal.** Resolver Agents are "the action-oriented layer",
  with three graduated autonomy tiers. At Level 2 the agent "executes pre-approved actions
  independently, without requiring human intervention", naming **QoS policy adjustments and targeted
  BGP session resets**; at Level 3 it executes "rerouting traffic across the global backbone",
  validated in the digital twin "before any modification reaches the production environment".
  The AI component's output changes production infrastructure state. The Coordinator Agent's
  conflict-prevention function exists precisely because these agents write to live routing policy.

This is the cleanest Stratum A inclusion recorded so far: the artifact represents the full path from
telemetry through analysis to an executed production change, including the human-oversight boundary.

## pos 3829 — *Real-Time Visibility and Intelligent Orchestration in Healthcare Supply Chain Management* — **EXCLUDE, first failing I3**

- I1 PASS (§5 "Intelligent Orchestration Architecture", four-layer framework, Table 3 components),
  I2 PASS (third layer is "cloud-based artificial intelligence and machine learning" — real-time
  pattern recognition, predictive modeling, anomaly detection), I4 PASS (sensor layer → intelligent
  capture layer → AI interpretation layer → purpose-built applications, plus RFID/wireless/mobile
  readers and enterprise systems).
- **I3 FAILS.** The fourth layer "translates intelligence into actionable clinical workflows" and is
  specified, in full, as "**Alerts, automated responses, and recommendation engines**". Everything
  concretely represented downstream is visibility, alerting and recommendation: "temperature
  excursions trigger immediate alerts", "real-time alerts enable intervention", "enterprise systems
  receive near real-time replenishment signals". No represented path in which the model output
  itself effects the replenishment, the disposition or any other consequential outcome — the
  intervention is human and downstream of an alert.
- This is the **POS 212 (airports)** line: structurally similar IoT + ML telemetry, but the
  represented outcome is monitoring, dashboards and notification. Contrast **C-766** (Monitron),
  included because at Step 7 IoT Events *raises an ERP work order*; 3829 has no equivalent step.

---

## Effect on Stratum A

| | before | after |
|---|--:|--:|
| screened, in-order | 6,400 | 6,400 |
| inclusions | 2 (A-033, A-091) | **5** (A-033, A-091, **A-2515, A-2563, A-3085**) |
| pending | 5 | **0** |

**Two of the three new inclusions are flagged marginal** and are held for the single adjudication
pass (RESUME §8), which now has a six-member cluster: B-459, B-1898, B-2052, C-1507, B-454 and
**pos 2563**; and a three-member records cluster: C-070, POS 141/615 and **pos 2515**.

**Capture obligation.** A-2515, A-2563 and A-3085 must be captured into `corpus/` per §6.5 — files,
SHA-256, boundary manifest — before corpus freeze, alongside the already-noted obligation for
A-033 and A-091.

**Read this together with §4 of the resolution record.** All three new inclusions sit at venues
whose current Crossref registrant is not the publisher historically associated with the ISSN. If
the author later decides that A0 requires a venue-legitimacy test, **all three fall at A0** and
Stratum A returns to 2. That decision must be taken uniformly across Stratum A, not against these
positions.
