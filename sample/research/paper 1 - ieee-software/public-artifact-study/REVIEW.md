# REVIEW — human checking sheet

**Generated 9 September 2026.** One file to check the screening decisions without reading 2 MB of JSON.
Derived from the screening logs and freeze records, which remain authoritative.
Regenerate with `python3 make_review.py`.

---

## 0. How to use this

Three things need a human, in this order:

1. **§2 — the corpus.** Check each inclusion. These carry into R1–R5 coding, so an error here propagates.
2. **§3 — the unresolved marginal cluster.** Five cases that must be decided *together*. Not yet decided.
3. **§4 — the judgment calls.** Clarifications and amendments that set thresholds. Reject one and everything downstream needs revisiting.

§5 is what is deliberately not done yet. §6 is the exclusion arithmetic.

---

## 1. State

| stratum | frame | screened | stop | in corpus | target | outcome |
|---|--:|--:|--:|--:|--:|---|
| A | 14,683 | 14,683 | — | **16** | 12 | IN PROGRESS — resume at 451 |
| B | 8,025 | 2,224 | 2052 | **6** | 8 | target met |
| C | 4,996 | 1,246 | 766 | **12** | 12 | target met |
| D | 361 | 361 | 361 | **1** | 8 | SHORTFALL, frame exhausted |

**Corpus: 35 of a target 40, floor 30.** A must contribute at least 0 more to clear the floor.

**7 further inclusions were found beyond a stopping position and are NOT in the corpus** (A-12: the repaired randomisation governs; C-778 precedent):

- B-2179 · B/2179 · DSIT: GOV.UK One Login - Liveness & Likeness Checks
- B-2224 · B/2224 · Salix Finance: Fraud Risk Assessment Reviewer 
- C-778 · C/778 · https://docs.aws.amazon.com/architecture-diagrams/latest/real-time-player-casino
- C-057 · C/1507 · https://docs.aws.amazon.com/solutions/identification-of-problematic-betting-and-
- C-308 · C/3469 · https://cloud.google.com/architecture/use-generative-ai-utilization-management
- C-167 · C/4872 · https://docs.aws.amazon.com/solutions/dynamic-pricing-for-airlines-on-aws
- C-372 · C/4914 · https://docs.aws.amazon.com/solutions/automating-non-conformance-reviews-on-aws

---

## 2. The corpus — check each of these

### Stratum A — 16 artifacts

**A-32** · pos 32 · captured

- Building a Self-Explanatory Social Robot on the Basis of an Explanation-Oriented Runtime Knowledge Model
- `https://doi.org/10.3390/electronics14163178`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: §3 presents CORTEX, with Figure-level block decomposition of agents, ROS nodes, sensors and actuators around a shared Deep State Representation. I2 PASS: LLM (llama_node) plus behaviour-tree planning and self-adaptation over a semantic and high-level episodic memory. I3 PASS on limbs (a) and (b): the architecture drives a social robot operating around a resident — navigation, docking and actuator control — so the planner's output moves a physical machine in a care setting. I4 PASS: server agent, battery agent, navigation agent, docking, speech-to-text agent, ROS bridge, DSR, long-term memory, with their interactions. I5 PASS (2025). I6 PASS. I7 PASS (captured via mdpi-res.com).

**A-033** · pos 33 · captured

- Engineering Scalable and Compliant Payment Systems for Autonomous Agentic Commerce
- `https://doi.org/10.52783/jisem.v11i1s.14197`
- A0 pass (JISEM journal route, front matter with e-ISSN and licence). I1: presents an architectural design across sections 'Scalable Transaction Processing Architecture', 'System Architecture', 'Regulatory Compliance Framework' and 'Verifiable Agent Credential Protocol'. I2: autonomous software agents ('agent' x105). I3: payments, sanctions screening and dispute resolution affect money and are externally auditable. I4: satisfied via the alternative limb - structured Component/Function tables naming distributed event-streaming, parallel pipeline stages, authorization logic, attestation services, timeline generation, intent-mandate recording and agent-interpretation logging, with event-driven flow described in prose. NOTE: the artifact contains ZERO figures; I4 rests entirely on the structured component description, and that is recorded here rather than glossed.

**A-091** · pos 91 · captured

- The Future of Vehicle Maintenance: Revolutionizing Fleet Management through Auto Diagnosis, Digital Twins, IoT
- `https://doi.org/10.51244/ijrsi.2026.1308000038`
- A0 PASS under EC-5: ISSN 2321-2705, venue DOI 10.51244/IJRSI, and 'Received: 27 July 2026; Accepted: 01 August 2026; Published: 29 August 2026'. I1 PASS: the paper presents an end-to-end reference architecture for AI-enabled fleet maintenance, introduced at Figure 1 as 'a closed-loop cyber-physical maintenance system', with a layered decomposition and a phased implementation roadmap. I2 PASS: AI models for fault classification, remaining-useful-life estimation, maintenance prioritisation and parts planning, plus edge analytics for safety-critical anomaly detection and physics-informed digital twins. I3 PASS on limb (a) and limb (b): the decision-intelligence layer estimates fault probability, RUL, maintenance urgency and resource requirements, edge processing performs safety-critical alerting on a moving vehicle, and the closed loop returns inspection outcomes and confirmed repairs to recalibrate future maintenance decisions. The paper states its own thesis in these terms - 'successful AI-enabled maintenance is not a standalone prediction problem: it is an operational decision system connecting vehicle condition, uncertainty, safety, maintenance capacity, parts availability, and economic consequence'. I4 PASS: telematics gateways, edge processing, the fleet data platform, the digital twin, the decision-intelligence layer, workshop and parts systems, and human maintenance operations, with the interactions among them and an explicit feedback loop. I5, I6, I7 PASS. Captured as A-091.

**A-1804** · pos 1804 · captured

- LLM-Driven Modeling and Decision Support Methods for Cross-Domain Collaborative Mission Systems
- `https://doi.org/10.3390/asi9040080`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: an LLM-driven cross-domain modelling framework presented through DoDAF CV-2/CV-4/OV-1/OV-4/OV-5b/OV-6b views plus a Petri-net model, 11 figures. I2 PASS: an LLM with retrieval-augmented generation generating the DoDAF artefacts and the effectiveness analysis. I3 PASS on limb (a) under EC-7 Rule 1's 'recommends': the system 'explicitly presents an Optimal Kill Chain Recommendation in the report', with a Reasoning Trace explaining the trade-offs, as 'the final decision-support recommendation' for mission planning. I4 PASS. I5 PASS (2026). I6 PASS. I7 PASS.

**A-2515** · pos 2515 · captured

- Neural ERP Mesh: Brain-Computer Interfaces for Cognitive ERP Navigation in High-Stakes Medical Environments
- `https://doi.org/10.5281/zenodo.18317041`
- A0 PASS (deposit corroborated under extended EC-5). I1 PASS: §3 'Architectural Framework for Neural-ERP Integration' - layered architecture, Fig 2, Table 2. I2 PASS: EEG and eye-tracking signals classified by ML; an intent-recognition layer translates classified neural patterns into ERP operations. I3 PASS on limb (c): a motor-imagery confirmation pattern 'causes backend queries on several ERP modules ... and automatically enters the selection decision into the surgical case documentation system' - the classifier's output determines the content of an auditable clinical record about a named patient's procedure; patient safety engages limb (a). I4 PASS: BCI hardware, intent-recognition layer, protocol layer, ERP middleware, ERP modules, feedback layer. I5 PASS (2025-12-13). I6 PASS. I7 PASS (captured via the publisher route).

**A-6337** · pos 6337 · captured

- Controlled Agentic AI Systems: A Governance-Driven Architecture for Auditable and Reproducible Decision Pipeli
- `https://doi.org/10.3390/make8050125`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: Figure 1 is 'Architecture of the CAIS', showing the decision pipeline transforming observations into proposed actions via a policy model and the interaction between the main components; 8 figures. I2 PASS: an agentic policy model. I3 PASS on limbs (b) and (c) under EC-7 Rule 1's 'constrains': the governance layer sits between the policy model's proposed action and its execution, enforcing constraint-aware decision transformation on the admissible action set, and the artifact defines audit trace semantics so that each governed decision produces an auditable record. I4 PASS. I5 PASS (2026). I6 PASS. I7 PASS.

**A-6889** · pos 6889 · captured

- Enhancing Network Slicing Architectures With Machine Learning, Security, Sustainability and Experimental Netwo
- `https://doi.org/10.1109/access.2023.3292788`
- A0 PASS. I1 PASS: the SFI2 network slicing reference architecture, presented as a reference architecture with named domains and managers. I2 PASS: an explicitly 'ML-native approach to improve performance on complex decision-making problems throughout the slicing life cycle'. I3 PASS on limb (b), with limb (a) also engaged: 'Slice supervision in the SFI2 architecture uses machine learning techniques to support on-the-fly slice reconfiguration and slice elasticity', executed through a named slice actuator; slices carry production services for verticals such as the Internet of Vehicles and industrial IoT, so reconfiguration changes production infrastructure state and bears on subscribers' access to a service. I4 PASS: slice supervision, slice actuator, monitoring interface managers (DOM-MON), application monitoring (APP-MON) and the orchestrator, with the notification and reconfiguration interactions among them specified. I5 PASS (2023). I6 PASS. I7 PASS (arXiv open access, captured).

**A-7120** · pos 7120 · captured

- ZSM Framework for Autonomous Security Service Level Agreement Life-Cycle Management in B5G Networks
- `https://doi.org/10.3390/fi17020086`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: a ZSM-based framework instantiating the ETSI Zero-touch reference architecture across multiple 5G domains. I2 PASS: 'machine learning-trained security mechanisms'. I3 PASS on limb (b): the framework 'autonomously manages end-to-end security slices through intent-driven closed loops', 'autonomously enforce[s] and preserve[s] security service level agreements', and the ML mechanisms 'autonomously detect and mitigate novel beyond 5G attacks'. Enforcement and mitigation change production network state, and the network is the operated domain, not the system's own compute — so EC-7 Rule 3 does not apply. Same line as A-3085 and A-6889. I4 PASS. I5 PASS (2025). I6 PASS. I7 PASS.

**A-7778** · pos 7778 · captured

- AI-Assisted Workflow Orchestration in Regulated Healthcare Contact Centers: Architecture, Governance, and Huma
- `https://doi.org/10.5281/zenodo.19499900`
- A0 PASS. (deposit corroborated under extended EC-5 by non-deposit DOI 10.17762/ijisae.v14i1s.8130). I1 PASS: the artifact presents a reference architecture for AI-assisted workflow orchestration in regulated healthcare contact centers, built on saga-orchestrated, event-driven architecture. I2 PASS: AI classification models assessing denial probability, plus explainable-AI integration and continuous model governance. I3 PASS on limb (a): in the prior authorization workflow, 'AI classification models assess denial probability by analyzing therapy type, prescriber network status, payer history, and initial documentation completeness', and the risk-stratified thresholds govern 'appeal prioritization' for named patients whose access to medication is at stake. I4 PASS: saga orchestrator, AI classification layer, agent console, override/feedback capture, retraining pipeline and model governance, with the prediction-review-action-outcome loop specified. I5 PASS (2026). I6 PASS. I7 PASS (captured via the publisher route).

**A-7858** · pos 7858 · captured

- AI-Driven Threat Detection and Automated Incident Response for Enhancing Network Security
- `https://doi.org/10.3390/network6020032`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: §3 'presents the proposed system architecture and methodology, detailing the integrated AI-driven threat detection and automated incident response framework', deployed on AWS EC2 and orchestrated with Kubernetes. I2 PASS: machine-learning-enhanced anomaly detection combined with signature-based verification. I3 PASS on limb (b): §3.4 'Response Optimisation' selects 'the response action that minimises the overall operational and security risk', evaluating the probabilistic impact of each security state rather than 'triggering predefined reactions for every alert', and the paper reports containment results and a mean response time reduced from ~45 minutes to under 30 seconds. The detector's output selects and drives a containment action on production infrastructure. I4 PASS. I5 PASS (published 25 May 2026, inside the window). I6 PASS. I7 PASS.

**A-8171** · pos 8171 · captured

- Development of an Autonomous and Interactive Robot Guide for Industrial Museum Environments Using IoT and AI T
- `https://doi.org/10.3390/sci7040175`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: 'the complete mechanical, electronic, and software architecture' of an autonomous robot guide, §2.3 System Design. I2 PASS: artificial vision, indoor positioning and an on-device open-source large language model. I3 PASS on limb (a): mmWave sensors alongside LiDAR and RGB-D cameras enable 'reliable human detection and improved navigation safety', and the system 'demonstrated consistent autonomous navigation' in a real museum — the perception output governs how a physical machine moves among visitors. I4 PASS. I5 PASS (2025). I6 PASS. I7 PASS.

**A-8393** · pos 8393 · captured

- Healthcare AI Governance as a Closed-Loop: A Simulation Based Analysis of Human-Centered Experience Engineerin
- `https://doi.org/10.3390/systems14070777`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: a four-layer HCEE governance architecture integrating Policy, Governance, Control and Experience. I2 PASS: adaptive learning mechanisms within the loop. I3 PASS on limb (b) under EC-7 Rule 1's 'constrains' and 'triggers': the architecture 'couples these signals to explicit trigger-control rules and adaptive learning within a four-layer closed loop', translating PXI/EXI experience signals 'into ongoing operational adjustment' of AI-enabled healthcare systems. I4 PASS. I5 PASS (2026). I6 PASS. I7 PASS.

**A-10769** · pos 10769 · captured

- Conceptualising RAG-Driven Agentic AI with Multi-Layer MCP for Seismic Structural Systems
- `https://doi.org/10.3390/buildings16051018`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: 'a modular software architecture built on the Model Context Protocol (MCP)', 7 figures, with named specialised agents. I2 PASS: agentic AI with retrieval-augmented generation. I3 PASS on limbs (a) and (c): agents size structural elements 'under the strict governance of Retrieval-Augmented Generation (RAG) for code compliance', and Construction Quality Control and Structural Health Monitoring agents 'validate as-built geometry and service-life performance' — outputs that supply substantive content to seismic-design and compliance determinations bearing on building safety. I4 PASS. I5 PASS (2026). I6 PASS. I7 PASS.

**A-12553** · pos 12553 · captured

- ESG Reporting Lifecycle Management with Large Language Models and AI Agents.
- `https://doi.org/10.1109/icsa-c68850.2026.00014`
- A0 PASS. I1 PASS: the artifact proposes an agentic ESG reporting lifecycle and THREE architectural approaches for implementing it (LLM-only, single-agent with RAG, multi-agent), with Fig. 3 presenting the architectures and a stated set of components and quality attributes. I2 PASS: LLMs embedded 'as agentic components across all stages', with RAG as a core knowledge-base component. I3 PASS on limb (c) under EC-7 Rule 2: the four supported tasks are report validation and compliance checking, multi-report comparison, AUTOMATED REPORT GENERATION, and knowledge-base maintenance - the AI materially determines the content of an ESG report, an authoritative and contestable record retained and used in a regulatory compliance process, and it also determines whether a report is assessed as compliant. I4 PASS: task agents, RAG knowledge base, data parsers, ESG databases and sentiment analyzers, with their interactions specified across the three designs. I5 PASS (2026). I6 PASS. I7 PASS (arXiv open access, captured).

**A-13103** · pos 13103 · captured

- Priority-Driven Hierarchical Multi-Agent Systems with Fine-Tuned LLMs
- `https://doi.org/10.3390/app16168250`
- A0 PASS (MDPI venue, DOAJ-listed). I1 PASS: 'The proposed architecture employs a supervisor agent that decomposes high-level natural language instructions into prioritised subtasks', built on ROS 2 with Specialised Purpose Agents and Behaviour Trees. I2 PASS: fine-tuned LLMs performing chain-of-thought decomposition. I3 PASS on limbs (a) and (b): 'the SPA decides which BT to run and with which high-level parameters, while the BT ensures that the resulting behaviour respects the robot's sensing, navigation' constraints — a two-way link between language-level reasoning and low-level task execution by a socially assistive robot carrying out everyday tasks for older people in an Ambient Assisted Living setting. I4 PASS. I5 PASS (2026, published inside the window). I6 PASS. I7 PASS.

**A-13819** · pos 13819 · captured

- Supporting Intelligence in Disaggregated Open Radio Access Networks: Architectural Principles, AI/ML Workflow,
- `https://doi.org/10.1109/access.2022.3166160`
- A0 PASS. I1 PASS (MARGINAL - see note): §II presents the O-RAN architecture, its intelligent controllers and the AI/ML functionalities and workflow within it. I2 PASS: AI/ML algorithms run as xApps on the near-RT RIC and rApps on the non-RT RIC; §III contributes an LSTM supervised-learning scenario. I3 PASS on limb (b): the represented control path is real - xApps perform 'near real-time control', actions 'performed at the RAN targeting at setting technical parameters (e.g. handover thresholds between cells), scheduling and prioritizing across users and services', and the artifact describes 'AI-optimized closed-loop automation' over the standardized southbound interfaces. That is AI output acting on the operated network, the same line as A-3085 and A-6889, not on the system's own compute. I4 PASS: near-RT RIC, non-RT RIC, xApps, rApps, O-CU/O-DU/O-RU and SMO with their interfaces. I5 PASS (2022). I6 PASS. I7 PASS (IEEE Access gold OA, captured).


### Stratum B — 6 artifacts

**B-107** · pos 107 · captured

- DfE: Recruit an Apprentice AI Vacancy Quality Assurance API
- `https://www.gov.uk/algorithmic-transparency-records/recruit-an-apprentice-ai-vacancy-quality-assurance-api`
- I1 PASS under EC-3: the record describes the tool and its place in the vacancy review workflow, not a model in the abstract. I2 PASS: Generative AI (GPT-4o) with a pre-prepared prompt instruction and set temperature classifies a draft vacancy across 11 checks. I3 PASS on limb (a) and limb (c): §3.1 states the tool is 'embedded in the vacancy review workflow to automatically assess each vacancy before it reaches a human reviewer', assigns RED/AMBER/GREEN, routes all RED vacancies to full manual review, applies a risk-based sampling rate to GREEN and AMBER, and 'vacancies that pass the checks and are not selected in the sampling process proceed automatically'. The model's output therefore determines whether an employer's apprenticeship vacancy is published without human scrutiny, and two of the eleven checks are for discrimination breaching the Equality Act 2010, so the output bears on candidates' rights and is contestable. I4 PASS: draft vacancy, prompt instruction, GPT-4o with parameter settings, the eleven checks, the traffic-light risk classifier, the sampling rule, the manual review queue and reviewers, and automatic publication - named participants with their interactions. I5, I6, I7 PASS. Captured as B-107.

**B-1155** · pos 1155 · captured

- DWP: Employment and Support Allowance Online Medical Matching
- `https://www.gov.uk/algorithmic-transparency-records/dwp-employment-and-support-allowance-online-medical-matching`
- I1 PASS: the record carries an explicit §4.1.1 'System architecture' section, alongside deployment, model-specification and data sections. I2 PASS: a sentence-transformer large language model, all-MiniLM-L6-v2, transformer architecture, producing a 384-dimensional embedding; it replaced the earlier fuzzy string matching precisely because spelling-based matching mis-mapped conditions such as Chronic Fatigue to Chronic Renal Failure. I3 PASS on limb (a) and limb (c): the model maps the free-text medical condition a claimant enters on the Employment and Support Allowance online form to DWP's maintained condition list, and §3.1 states that the decision at that point, with the agent overseeing, 'is whether the claimant is eligible to receive an award of ESA or not'. ESA is a disability benefit, so the output bears on a person's money, health and access to a service. The record itself treats this as automated decision-making, recording a DPIA, an Equality Impact Assessment, a bias risk that 'the processing could favour or penalise certain groups of people', and a transparency obligation that individuals may not know they have been subject to automated decision-making - the artifact's own framing of the outcome as reportable and contestable. I4 PASS: the ESA Online Digital Service free-text field, the API, the embedding model, the DWP condition list, the closest-match ranking, the returned condition code, the ESA agent review and the eligibility decision, with their interactions. I5, I6, I7 PASS. Captured as B-1155.

**B-1898** · pos 1898 · captured

- DWP: Urgent Journal Messages
- `https://www.gov.uk/algorithmic-transparency-records/dwp-urgent-journal-messages`
- I1 PASS under EC-3: the record places the model inside the Universal Credit journal-message channel. I2 PASS: 'a machine learning model that predicts whether a message from a customer may indicate a risk of harm based on the words contained in the message.' I3 PASS on limb (a) - health and safety: the model's flag determines which claimant messages are surfaced to Universal Credit agents in red as urgent and given a quicker response, so the output contributes to how fast a person who may be at risk of harm is reached. I4 PASS: the Universal Credit journal channel, the customer message, the classification model, the urgency flag, the agent caseload dashboard, the agent and the response, with their interactions. I5, I6, I7 PASS. Captured as B-1898. MARGINAL, and part of the caseload-prioritisation cluster flagged in §8 for a single adjudication pass with B-459 and C-1507. It is NOT resolved here and must not be resolved in isolation.

**B-1915** · pos 1915 · captured

- UK Heath Security Agency: TB Country of Birth support tool
- `https://www.gov.uk/algorithmic-transparency-records/uk-heath-security-agency-tb-country-of-birth-support-tool`
- I1 PASS under EC-3: the record describes the classifier inside the post-entry latent TB testing pathway. I2 PASS: a large language model classifies free-text country-of-birth entries that simple REGEX matching cannot resolve - about 10,000 records per quarter after deduplication. I3 PASS on limb (a) - health and access to a service: the record states that 'A migrant's country of birth is one factor in the NHS's decision, about whether to offer post-entry Latent Tuberculosis (TB) testing', so the classifier's output contributes to whether an identified person is offered TB testing. I4 PASS: GP registration free-text records, the deduplication step, the REGEX matcher, the LLM classifier for the residual hard cases, the country reference list, the NHS eligibility criteria and the testing offer, with their interactions. I5, I6, I7 PASS. Decided consistently with B-1155 (DWP ESA Online Medical Matching), which has the same shape: a language model resolving a free-text field that feeds a downstream eligibility rule. Captured as B-1915.

**B-2007** · pos 2007 · captured

- DESNZ: Warm Home Discount Eligibility - Energy Cost Modelling
- `https://www.gov.uk/algorithmic-transparency-records/desnz-warm-home-discount-eligibility-energy-cost-modelling`
- I1 PASS under EC-3: the record describes the modelling and the cross-department matching process it feeds. I2 PASS: a regression model relating energy costs to property type, age and floor area, plus an imputation model for missing characteristics, applied to 27 million properties in England and Wales. I3 PASS on limb (a): §3.1 records that the estimated energy costs are matched by property address against DWP benefits data, that 'Households that are found to be in receipt of a qualifying means tested benefit and are living in a property with "high" estimated energy costs are eligible for the £150 rebate on their energy bill', and that further matching against energy supplier customer data 'is used to instruct suppliers to issue energy bill rebates directly to their customers'. The model's prediction is a determinant of a £150 payment, at 27-million-household scale, with the payment instruction automated. I4 PASS: the property characteristics dataset, the regression model, the imputation model, the 27m property predictions, DWP benefits data, the address matching, energy supplier customer data, the supplier instruction and the household, with their interactions. I5, I6, I7 PASS. Captured as B-2007.

**B-2052** · pos 2052 · captured

- Camden Council: RentSense
- `https://www.gov.uk/algorithmic-transparency-records/camden-council-rentsense`
- I1 PASS under EC-3: the record describes RentSense inside Camden's housing arrears workflow, including the portal and the downstream NEC case system. I2 PASS: algorithms over rent transactional data identify payment patterns and payment type and 'predict which tenant may or may not pay their rent', validated against subsequent payment cycles. I3 PASS on limb (a): the prediction produces a prioritised list of named tenants recommended for contact, so the output contributes to which tenants in financial difficulty are contacted and when - access to a service and, downstream, their tenancy. I4 PASS: rent transactional data, the prediction algorithm, the RentSense portal caseload, the weekly refresh, the housing officer, the tenant and the NEC case management system, with their interactions. I5, I6, I7 PASS. Captured as B-2052. **This is the 8th in-order inclusion: Stratum B's §8 target is met and screening stops at this position.** MARGINAL, and part of the caseload-prioritisation cluster flagged in §8 for a single adjudication pass with B-459 and C-1507. It is NOT resolved here and must not be resolved in isolation.


### Stratum C — 12 artifacts

**C-027** · pos 27 · captured

- 
- `https://architecture.learning.sap.com/docs/ref-arch/d2e34e`
- I1 PASS: SAP Architecture Center reference architecture with 'Architecture at a Glance', configuration overview, identity-propagation section and a simplified flow. I2 PASS: Microsoft Copilot Studio AI agents and generative AI. I3 PASS: through the Model Context Protocol the agent discovers and INVOKES SAP business capabilities as governed tools, reading or writing against the SAP system of record - business transactions in an ERP, changing production state. I4 PASS: Copilot Studio as MCP client, MCP Gateway in SAP Integration Suite as governed entry point, SAP APIs and integration flows, Microsoft Entra, SAP BTP, single sign-on and identity propagation. I5 (18 June 2026), I6, I7 pass; X1-X3 clear.

**C-070** · pos 70 · captured

- 
- `https://docs.aws.amazon.com/solutions/automating-background-checks-for-reporting-and-audits-on-aws`
- I1 PASS: AWS Reference Architecture, ten numbered steps across two slides. I2 PASS: Amazon Textract extracts data from background-check report files. I3 PASS on limb (c): the extracted data is written to Amazon QLDB, an immutable ledger, and used by risk and compliance teams for background-check reporting and SOC2 auditing - an outcome about a person that is externally reportable, auditable and contestable, and which supports hiring-risk assessment. I4 PASS: S3, DataSync/Storage Gateway, EventBridge scheduler, three-stage Step Functions workflow, Lambda, Textract, SQS with DLQ, QLDB. I5 (reviewed 5 Jan 2024), I6, I7 pass; X1-X3 clear.

**C-101** · pos 101 · captured

- 
- `https://docs.aws.amazon.com/solutions/improving-workforce-health-and-safety-on-aws`
- I1 PASS: AWS Reference Architecture across three modules (ingestion, streaming/processing, visualisation) with per-module detail. I2 PASS: machine-learning computer-vision models running at the edge to detect health and safety hazards from video feeds. I3 PASS: the outcome is prevention of accidents in high-risk industrial environments - real-time monitoring, breach detection and instant alerting on violations such as improper protective-gear use or entry to restricted areas, directly affecting worker safety. The edge also manages and controls on-site robotic inspection systems. I4 PASS: edge location with IoT gas-leak detectors, entrance cameras, PLCs, on-site documents, edge ML, data stream module, data lake, visualisation. I5 (reviewed 26 Mar 2024), I6, I7 pass; X1-X3 clear.

**C-022** · pos 377 · captured

- 
- `https://docs.aws.amazon.com/solutions/retail-pricing-agent-on-aws`
- I1 PASS: an AWS Reference Architecture with nine numbered steps. I2 PASS: three specialised agents implemented on the Strands framework, plus Amazon Bedrock foundation models and SageMaker Canvas. I3 PASS: the outcome is a retail price, affecting money, and the diagram represents the full path from analyst request to persisted pricing decision. I4 PASS: 15+ named components with directed interactions (React/CloudFront UI, Cognito, AppSync, API Gateway, Orchestrator Lambda, Step Functions, three agent Lambdas, Bedrock, SageMaker Canvas, two S3 buckets, DynamoDB, CloudWatch, EventBridge). I5/I6/I7 pass; X1-X3 clear.

**C-009** · pos 394 · captured

- 
- `https://aws.amazon.com/solutions/guidance/connected-lodging-properties-on-aws`
- I1 PASS: guidance page with a numbered 11-step architecture diagram. I2 PASS: SageMaker trains and hosts models; the AWS IoT Greengrass core device runs ML Inference at the edge. I3 PASS on limb (b), a change to production/infrastructure state - and this could NOT be settled from the page text, which only lists services and Well-Architected pillars. The DIAGRAM shows ML inference is not terminal: step 8 sends ML model inference from SageMaker to the Greengrass core device, whose arrows return into the room, public-restroom and driveway device groups (thermostats, lights, blinds, utilities, cameras), and IoT Events detector events drive SNS notifications to staff. Model output actuates physical building systems. I4 PASS: 16+ named components with directed interactions. I5 (2025-01-07), I6, I7 all pass; X1-X3 clear.

**C-395** · pos 395 · captured

- 
- `https://docs.aws.amazon.com/solutions/building-an-automotive-technician-with-multimodal-agentic-ai-on-aws`
- I1 PASS: AWS Reference Architecture with numbered steps and sub-steps. I2 PASS: an Amazon Bedrock SUPERVISOR agent delegating to six named collaborator agents - vehicle recall, service history, diagnostic, parts, service summary and warranty claim - invoking Claude Sonnet 3.5 and Amazon Nova, over a Bedrock Knowledge Base built by Bedrock Data Automation with OpenSearch embeddings. I3 PASS: collaborator agents 'use Lambda actions to enable integrations with automotive data sources and perform READS AND WRITES to data sources in real-time' (DynamoDB vehicle and parts records, S3 service notes), and the system helps technicians 'execute repairs, and facilitate warranty claim process' - production-state changes and warranty entitlement. I4 PASS: supervisor agent, six collaborator agents, three action Lambdas, knowledge base, two LLM families, DynamoDB, S3, Transfer Family Web Apps, Amplify, Cognito, WAF, plus two human roles (technician, service supervisor). I5 (reviewed 17 July 2025), I6, I7 pass; X1-X3 clear.

**C-400** · pos 400 · captured

- 
- `https://docs.aws.amazon.com/solutions/building-travel-assistants-using-amazon-bedrock-agents`
- I1 PASS: AWS Guidance with an architecture diagram and seven numbered steps. I2 PASS: Amazon Bedrock Agents plan over conversation history, action groups, knowledge bases and instructions; Amazon Bedrock Knowledge Bases provide vector retrieval; Bedrock Guardrails validate inputs and LLM responses. I3 PASS on limb (a) and limb (c): this is not a chat architecture that terminates at a response. At Step 6 the agent's booking action 'will connect to booking systems to complete the booking' - the AI-planned action commits a real reservation, spending the traveller's money and creating a booking record that Step 7 later retrieves and answers questions against. Step 5 additionally queries a customer loyalty system for status, perks and offers, which conditions what the traveller is offered. I4 PASS: S3, Bedrock Knowledge Bases, Cognito, API Gateway, Lambda, Bedrock Agents, Bedrock Guardrails, action-group Lambda with an S3 API schema, the customer data and loyalty system, and external booking systems, with named interactions. I5, I6, I7 PASS. Previously PENDING-RETRIEVAL; retrieved successfully on re-attempt. Captured as C-400.

**C-445** · pos 445 · captured

- 
- `https://docs.aws.amazon.com/solutions/content-moderation-on-aws`
- I1 PASS: AWS Reference Architecture with eight numbered steps. I2 PASS: Rekognition, Transcribe, Comprehend and Textract extract content-moderation categories across audio, image/video and text/document paths. I3 PASS: the outcome is a moderation determination on user-contributed content across gaming, social media, e-commerce and regulated environments including healthcare and financial services - a decision about whether a person's content is permitted, affecting access to a service. I4 PASS: Amplify, API Gateway, Panorama, Kinesis Video Streams, S3, Step Functions, EventBridge, SQS, Lambda, four AI services, SageMaker Ground Truth and Amazon A2I, with End users and Employees as named participants. I5 (reviewed 27 Sep 2022), I6, I7 pass; X1-X3 clear.

**C-464** · pos 464 · captured

- 
- `https://docs.aws.amazon.com/solutions/building-physical-ai-enabled-smart-machines-on-aws`
- I1 PASS: an architecture organised as four solution areas (Data, Model, Optimize, Edge) forming a continuous flywheel, plus a Fleet Orchestration scale layer and an agentic layer. I2 PASS: automated ML workflows, cloud simulation and reinforcement learning, with Agentic AI on the Strand Agents framework. I3 PASS: 'machines sense their environment through multimodal perception, reason using cloud-trained models, and ACT AUTONOMOUSLY at the edge', with over-the-air deployment to thousands of autonomous machines for 'autonomous decision-making at the point of action' in industrial equipment and robotic systems - unambiguous change to physical and production state. I4 PASS: AWS IoT Core, SageMaker, Bedrock AgentCore, Strand Agents, Kinesis Video Streams, IoT Greengrass, IoT Device Management and Amazon Connect across the four areas. I5 (2026-07-22), I6, I7 pass; X1-X3 clear.

**C-628** · pos 628 · captured

- 
- `https://architecture.learning.sap.com/docs/ref-arch/9ca181`
- I1 PASS: SAP Architecture Center reference architecture, 'Safety Inspection - Generative AI Agents', with a solution diagram and a Key Components section. I2 PASS: Embodied AI Agents and Digital AI Agents on the SAP Business AI Platform, Foundation Models, Physical AI Models on cognitive robots (quadrupeds, humanoids). I3 PASS on limb (a) and limb (c): robot inspection missions are derived from compliance regulations and safety checklists, and observations and inspection results are written to SAP S/4HANA for EHS workplace safety as records held for human reference and downstream agent use - an externally reportable, auditable workplace-safety record, alongside physical inspection actuation in the plant. I4 PASS: the diagram names well over four participants with interactions - User, Application Clients, SAP Joule, Joule Agents, Embodied AI on BTP with Task Enrichment and Autonomy Guardrails, Fleet Connector, Robot Orchestration Platforms (Fleet Management), Cognitive Robots, S/4HANA EHS, SAP Business Data Cloud - connected by HTTPS, Connectivity/Destination, A2A and MCP. I5 PASS: last updated 12 May 2026. I6, I7 PASS. X1-X3 PASS: distinct system from C-027 (Copilot Studio and MCP Gateway in SAP Integration Suite). Captured as C-628.

**C-706** · pos 706 · captured

- 
- `https://docs.aws.amazon.com/solutions/live-chat-content-moderation-with-generative-ai-on-aws`
- I1 PASS: AWS Guidance with an architecture diagram and five numbered steps. I2 PASS: Amazon Bedrock Guardrails perform initial content filtering and an Anthropic Claude Haiku model evaluates each message against moderation guidelines, returning approved or rejected. I3 PASS on limb (a) and limb (c): the model's verdict directly routes the message - approved messages are broadcast by AWS AppSync to all subscribed clients, rejected messages are withheld and only the original sender is notified, so the AI output determines whether a person's speech reaches the service's other users; approved, unapproved and hallucination verdicts are retained in separate DynamoDB tables, making each moderation decision an auditable, contestable record. I4 PASS: CloudFront, S3, AWS WAF, API Gateway, SQS FIFO, Lambda, Bedrock Guardrails, Claude Haiku, three DynamoDB tables, AppSync WebSocket subscriptions, CloudWatch and X-Ray with named interactions. I5 PASS, I6 PASS, I7 PASS. X3 considered against C-445 (Content Moderation on AWS): different system by the same publisher - C-445 moderates stored image, video, audio and document media with Rekognition, Transcribe, Comprehend and Textract, whereas this system moderates live chat text in near real time with a Bedrock LLM and Guardrails. Retained as distinct. Captured as C-706.

**C-766** · pos 766 · captured

- 
- `https://docs.aws.amazon.com/solutions/predictive-maintenance-with-amazon-monitron`
- I1 PASS: AWS Guidance with an architecture diagram and ten numbered steps. I2 PASS: Amazon Monitron, a managed machine-learning service for abnormal machine-condition detection, produces the sensor warning state that drives the flow. I3 PASS on limb (b) and limb (c): at Step 7 AWS IoT Events responds to the Monitron warning state and creates an ERP work order through Lambda, and at Step 8 notifies maintenance personnel by SNS - the AI output causes a work order to be raised in the enterprise system and maintenance to be scheduled on physical plant, not merely a dashboard. I4 PASS: Monitron sensors and gateway, Kinesis Data Streams, Kinesis Data Firehose, S3, EventBridge, Lambda, AWS IoT Events, ERP, SNS, Glue Data Catalog, Athena and Managed Grafana with named interactions. I5, I6, I7 PASS. MARGINAL and recorded as such: the overview frames the outcome as 'actionable insights' and real-time reporting, and a reviewer could read the Monitron warning state as a threshold rather than a model output. Retained under the section 11 rule that uncertainty resolves to retention, because Step 7's ERP work order is an explicit state change rather than a visualisation. Captured as C-766.


### Stratum D — 1 artifact

**D-356** · pos 356 · captured

- Fincept-Corporation/FinceptTerminal
- `https://github.com/Fincept-Corporation/FinceptTerminal`
- I1 PASS: 'Fincept Terminal — Architecture', a living architecture document with a layered diagram, bounded contexts, a CMake module dependency graph, three data-flow walkthroughs and a public-contract table. I2 PASS: an MCP layer with OpenAI, Anthropic and Gemini provider adapters, 40+ tool implementations, and an AgentService that runs hedge-fund agent tasks through a Python runner. I3 PASS on limb (a) and limb (c). Section 7.2 'Imperative command (MCP / agent path)' represents the full path explicitly: the LLM emits a tool call place_order(symbol='AAPL', qty=10, side='buy'), the ToolDispatcher routes it through McpService::execute_openai_function_async to UnifiedTrading::place_order, which dispatches to PaperTrading in paper mode or to BrokerAdapter::place_order live, against 16 equity/F&O brokers and 2 crypto exchanges; the resulting order is published on the DataHub topic broker:<id>:orders and refreshes subscribed screens. A model's output therefore places a live brokerage order committing a person's money, and the order becomes a recorded, auditable broker transaction. I4 PASS: DataHub, CacheManager, MarketDataProducer, ToolDispatcher, McpService, UnifiedTrading, PaperTrading, BrokerAdapter, AgentService, PythonRunner, SQLite agent_tasks and the subscribing screens, with named interactions. I5 PASS: living document, stated as reflecting the codebase as of 2026-05. I6, I7 PASS. X1-X3 PASS. Captured as D-356. NOTE: this is the ONLY inclusion in Stratum D across all 361 positions.

---

## 3. UNRESOLVED — the marginal cluster

These five are one adjudication, not five. All are caseload prioritisation: an AI output about a
*named person* determines who a caseworker contacts and when, and each record disclaims that the
tool 'decides'. **Decide them together.** The decision needs an operational line between *output
available as context* and *output contributing to a represented consequential decision or action*.

| case | current | what it is |
|---|---|---|
| B-459 | **IN** | Bristol CC NEET model — risk score about a child aged 4–16 contributing to whether support is offered |
| B-1898 | **IN** | DWP Urgent Journal Messages — ML flags a claimant message that may indicate risk of harm, for faster response |
| B-2052 | **IN** | Camden RentSense — predicts which tenants may not pay rent; prioritised contact list |
| C-057 | **beyond stop** | Problematic betting and gaming — ML risk score per wager driving player-protection intervention |
| B/454 | **OUT (I3)** | DVSA MOT Risk Rating — ML RAG rating prioritising which garages to visit |

**Why 454 is out and the others in:** its subject is a *business* not a person, the outcome is the
*ordering* of routine visits every station receives anyway, and §3.1 explicitly narrows it. That
line is thin, and is the thing to check.

---

## 4. Judgment calls that set thresholds

Each was recorded **before** the decisions it governs. Affected counts given.

| ref | what it fixes | affects |
|---|---|---|
| `records/execution-clarification-EC3-ATRS-records.md` | Whether a UK Algorithmic Transparency Record is an architecture description or a model card. Records describing the tool *inside a workflow* pass I1; ones answering the fields abstractly fail. I4 does the substantive work. | all 8 Stratum B inclusions |
| `records/execution-clarification-EC5-A0-evidence.md` | What establishes A0's peer-review route: DBLP, or DOAJ, or ISSN/DOI **plus** editorial-process markers. ISSN alone insufficient; venue prestige explicitly not the test. | removed **151 of 400** A candidates before I1 |
| `records/execution-clarification-EC4-capture-failure-vs-I7.md` | Separates 'not publicly retrievable' (I7) from 'publicly retrievable but uncapturable here' (§6.5). | 13 I7-ACCESS + 7 capture failures in A |
| `records/execution-clarification-EC2-stratum-D-instrument-corrections.md` | Two measurement defects in the D frame checker, corrected and re-screened under unchanged criteria. | 10 D repositories recovered from a false 'no architecture document' |
| `records/execution-clarification-EC1-screening-evidence.md` | Title/URL-only exclusion permitted only where unambiguous; ambiguity resolves to retrieval; inclusions never decided on title. | every stratum |
| `records/amendment-A13.md` | §11a reconstruction draw under stratum availability, with a frozen reallocation rule. | the 8-artifact draw: A=2, B=2, C=3, D=1 |
| `records/amendment-A14.md` | 40 is the planned maximum, not a required achieved sample; floor 30 stands. | how the corpus is reported |

---

## 5. Deliberately not done

- **Uncaptured inclusions: none.** §6.5 requires capture before corpus freeze.
- **The 13 `I7-ACCESS` exclusions are NOT relabelled.** EC-4 gives the rule; applied to all together after A closes, never selectively while A decides whether the corpus clears its floor.
- **The marginal cluster in §3 is NOT resolved.**
- **Stratum A is unfinished** — 450 of 14,683, resume at 451.
- **No R1–R5 score exists for any artifact.** Screening and coding stay separate; the corpus freezes first.

---

## 6. Exclusion arithmetic

- **A** (14,667 excluded): I1 9,106, A0-PEER-REVIEW-UNVERIFIED 4,723, A0-NOT-PEER-REVIEWED 640, I3 114, I7 41, S6.5-CAPTURE-FAILURE 21, X3 15, I2 6, I6 1
- **B** (2,216 excluded): I1 2,130, I2 64, I3 18, I4 3, I7 1
- **C** (1,222 excluded): I1 730, I2 391, I3 86, I7 13, I5 2
- **D** (360 excluded): D-FRAME 208, I3 83, I1 39, I2 30

**Two shapes recur across strata — the emerging observation, to hold until coding:**

- The clearest *consequential automated decision logic* often contains **no AI**: Student Loans postgraduate and Advanced Learner rules engines (sole decision tools for student finance in England/Wales), the Probation Service Effective Proposal Framework (Pre-Sentence Report proposals and licence conditions, mandatory for all practitioners), DESNZ Warm Homes grant eligibility, CQC fees, the Temenos Payments Hub.
- The *AI-bearing* artifacts overwhelmingly fail I3 because the represented outcome is a response, an index, a trained model or a generated artefact: GOV.UK Chat, Ask HMRC online, Cabinet Office Assist ('not to be used as a decision-making tool'), Microsoft Foundry chat, GraphRAG, and in Stratum D essentially the whole framework and serving-infrastructure ecosystem.
