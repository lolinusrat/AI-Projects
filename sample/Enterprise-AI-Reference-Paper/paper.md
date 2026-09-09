# A Capability-Based Reference Architecture for Governed Enterprise AI Platforms

**Nusrat Loli**

*Working draft — v0.1, August 2026*

---

## Abstract

Enterprise adoption of generative AI, retrieval-augmented generation and agentic AI is moving beyond isolated experiments towards shared platforms supporting multiple applications, teams and business domains. However, many enterprise AI architectures remain defined by rapidly changing technologies, model providers and orchestration frameworks rather than by stable architectural capabilities. This commonly results in duplicated implementation, inconsistent governance, tight provider coupling and fragmented operational control.

This paper proposes a capability-based reference architecture for enterprise AI platforms. The architecture organises reusable platform capabilities into ten domains — developer experience, AI runtime, model services, knowledge services, agent services, governance, security, evaluation, operations and platform management — and maps them to a layered architecture and a federated operating model in which a central platform team provides reusable services and controls while domain teams retain ownership of business applications, knowledge and outcomes.

The proposal is developed following a design science research method and is demonstrated through a set of independently constructed reference implementations covering a model gateway, an AI runtime service, a consumption SDK, a governance control plane, a guardrail service, retrieval-augmented and graph-based knowledge systems, a multi-agent workflow, and self-hosted inference evaluation. We outline an evaluation approach based on capability coverage, representative architecture scenarios, implementation mapping and structured expert review, and report the results of the first two of these.

The contribution is a technology-neutral architecture intended to provide a stable frame for designing, comparing and evolving enterprise AI platforms as the underlying technologies continue to change. We explicitly do not claim empirical validation of productivity or cost outcomes; establishing those is identified as the principal item of future work.

**Keywords:** enterprise AI; software architecture; reference architecture; platform engineering; capability model; generative AI; agentic AI; retrieval-augmented generation; AI governance; design science research.

---

## 1. Introduction

### 1.1 Context

Enterprise artificial intelligence is evolving from isolated experimentation into an organisational capability supporting multiple applications, engineering teams and business domains. Early initiatives typically begin as individual assistants, retrieval pipelines or agent prototypes. Each such solution independently implements model integration, prompt handling, retrieval, security filtering, evaluation and monitoring. This supports rapid experimentation, and it is the correct approach at small scale.

It does not survive contact with the tenth application. At that point an organisation is operating ten model integrations, ten prompt-handling conventions, ten interpretations of what "the user is allowed to see this document" means, and — most consequentially — ten different answers to the question of whether the system is working.

### 1.2 Problem

The difficulty intensifies as organisations adopt multiple foundation models, orchestration frameworks, vector databases, agent runtimes and cloud services. These technologies change on a release cadence measured in months. Enterprise systems are expected to remain in service for years. An architecture defined primarily by its current products therefore has a shorter useful life than the systems built on it.

A platform-engineering approach offers an alternative. Rather than repeatedly implementing common AI concerns inside individual applications, an enterprise AI platform can provide reusable capabilities for model access, knowledge retrieval, agent execution, evaluation, governance, security and observability, leaving product teams to focus on domain workflows, knowledge and user outcomes.

However, the term *enterprise AI platform* remains inconsistently defined. Some platforms address model training and deployment; others generative model access, retrieval, agents, governance or operational monitoring. The absence of a stable capability-based view makes it difficult for organisations to compare platforms, identify gaps, sequence investment or plan evolution — and difficult for researchers to compare proposals against one another.

### 1.3 Research question

> **RQ.** How can an enterprise AI platform be architected around stable, reusable capabilities rather than rapidly changing technologies and application-specific implementations?

This decomposes into four supporting questions:

- **RQ1.** Which capabilities does an enterprise AI platform require?
- **RQ2.** How should those capabilities be organised and related to one another?
- **RQ3.** How should responsibility for them be divided between a central platform function and domain product teams?
- **RQ4.** How can the resulting architecture be evaluated?

### 1.4 Contributions

1. A technology-neutral **capability model** for enterprise AI platforms, comprising ten capability domains and a five-level maturity progression (addresses RQ1).
2. A **layered reference architecture** mapping those capabilities to components, responsibilities and request-path control points (RQ2).
3. A **federated operating model** separating platform responsibilities from domain-product responsibilities (RQ3).
4. An **evaluation approach** based on capability coverage, architecture scenarios, implementation mapping and expert review, with results reported for the first two (RQ4).

### 1.5 Scope

The proposed architecture does not prescribe a cloud provider, foundation model, orchestration framework or data platform. Its purpose is to provide a stable architectural frame within which such technologies are selected, operated and eventually replaced. It addresses the platform that serves AI applications, not the training of foundation models.

### 1.6 Structure

Section 2 reviews related work and states the gap addressed. Section 3 describes the research method. Section 4 derives platform requirements. Sections 5 to 7 present the capability model, the reference architecture and the operating and governance model. Section 8 demonstrates the architecture through reference implementations. Section 9 sets out the evaluation approach and reports initial results. Sections 10 to 12 discuss implications, limitations and threats to validity. Section 13 concludes.

---

## 2. Background and Related Work

> **[AUTHOR — ACTION REQUIRED]** This section is drafted from established literature but a systematic search has not been performed. Before submission: (a) run a structured search over ACM DL, IEEE Xplore, arXiv and Google Scholar for the period 2023–2026 using the term sets listed in Appendix B; (b) verify every citation against the primary source; and (c) re-examine the gap statement in §2.7, which is the claim a reviewer will attack hardest. Do not assert absence of prior work without having searched for it.

### 2.1 Reference architectures in software engineering

Reference architectures generalise from concrete systems into a form intended for reuse across an application domain. Bass, Clements and Kazman position them between architectural patterns and concrete architectures, and supply the quality-attribute scenario technique used in §9.2 of this paper. Galster and Avgeriou's work on empirically grounded reference architectures is the closest methodological precedent for what is attempted here, and their criteria — that a reference architecture should be derived from practice, evaluated, and stated with explicit scope — inform the method in §3.

### 2.2 MLOps platforms

MLOps addresses the lifecycle of trained models: data preparation, training, versioning, deployment, monitoring and retraining. Sculley et al.'s account of hidden technical debt in machine learning systems remains the clearest statement of why this lifecycle needs platform support, and much subsequent industrial tooling follows from it.

MLOps assumes the organisation trains or fine-tunes the model. Most enterprise generative AI does not. The dominant concerns shift from training reproducibility to prompt management, context assembly, retrieval quality, tool permissions and inference cost. MLOps capabilities remain necessary where models are trained, but they are not sufficient, and a platform designed solely around them omits most of what a generative AI application needs.

### 2.3 Compound AI systems

Zaharia et al. argue that state-of-the-art results increasingly come from systems composed of multiple components — models, retrievers, tools, verifiers — rather than from a single model. This is the closest existing position to the one taken here, and this paper can be read as asking what an enterprise must provide as shared infrastructure if that argument is correct.

The compound-systems literature is largely concerned with system composition and quality. It does not generally address multi-tenancy, entitlement propagation, audit, cost attribution or the organisational division of responsibility — the concerns that dominate enterprise adoption.

### 2.4 Retrieval and agent architectures

Lewis et al. introduced retrieval-augmented generation; Karpukhin et al. established dense passage retrieval; Robertson and Zaragoza's BM25 remains a component of hybrid retrieval rather than a superseded technique; and Edge et al. formalised graph-based retrieval for query-focused summarisation. On the agent side, Yao et al.'s ReAct established the reason–act–observe loop, Shinn et al.'s Reflexion the self-evaluation step, and Schick et al.'s Toolformer tool invocation.

This body of work establishes *what* to build. It is largely silent on the enterprise properties of building it once and offering it to many teams: whose entitlements apply when an agent retrieves, what happens when the index and the source system disagree about permissions, and who is accountable for the result.

### 2.5 AI governance and risk frameworks

The NIST AI Risk Management Framework and its Generative AI Profile, ISO/IEC 42001 and ISO/IEC 23894, and Regulation (EU) 2024/1689 establish what organisations must govern. The OWASP Top 10 for LLM Applications and MITRE ATLAS enumerate the threats. Greshake et al. established indirect prompt injection as a distinct architectural threat rather than an input-validation problem.

These are, by design, normative rather than architectural. They state required outcomes and leave the mechanism unspecified. The architectural question they raise but do not answer — *where in the request path does each control sit, and which component owns it* — is a central concern of this paper.

### 2.6 Internal developer platforms

Internal developer platform literature, particularly Team Topologies and the CNCF platform-as-a-product framing, supplies the organisational model this paper adopts: a platform team providing paved paths that reduce the cognitive load on stream-aligned teams, with the platform treated as a product having users and a lifecycle.

This literature is deliberately domain-neutral. Applying it to AI raises questions it does not address, principally that AI platform capabilities carry irreducible governance obligations. A team may reasonably opt out of a paved deployment path; it cannot reasonably opt out of audit.

### 2.7 Cloud provider reference architectures

The major cloud providers publish AI platform reference architectures. These are valuable and detailed, and they are also — necessarily — instantiations. Their component boundaries follow the provider's service boundaries, which makes them difficult to use for comparison across providers, for planning a multi-provider estate, or for reasoning about what remains constant when a provider is replaced.

### 2.8 Gap addressed

Each strand above contributes something necessary and none provides a complete frame:

| Strand | Contributes | Does not address |
|--------|-------------|------------------|
| MLOps | Model lifecycle discipline | Prompt, context, retrieval, tool concerns |
| Compound AI systems | System composition and quality | Tenancy, entitlement, audit, cost, ownership |
| RAG and agent research | Component techniques | Shared-service and enterprise properties |
| Governance frameworks | Required outcomes | Architectural placement of controls |
| Developer platforms | Organisational model | AI-specific governance obligations |
| Cloud reference architectures | Concrete detail | Provider-neutral comparison |

> **Gap statement.** Existing work describes many individual capabilities of enterprise AI systems in depth. What is less established is whether these capabilities have been integrated into a coherent, technology-neutral, capability-based reference architecture that also specifies where governance controls sit and how responsibility is divided organisationally. This paper offers such an integration and subjects it to structured evaluation.

Note the deliberately guarded phrasing. The contribution claimed is *integration and evaluation*, not novelty of the constituent parts. This is both more defensible and more honest: almost every individual element below has a precedent.

---

## 3. Research Method

### 3.1 Design science research

The work follows design science research (DSR), which is appropriate where the contribution is a designed artefact evaluated against a class of real problems rather than a hypothesis tested against data. We follow the Peffers et al. process model, with Hevner et al.'s guidelines as the quality frame — in particular the requirement that the artefact be rigorously evaluated and that the contribution be clearly stated.

The artefact is the reference architecture, comprising the capability model, the layered architecture and the operating model.

### 3.2 Process

| Step | Activity | Output | Section |
|------|----------|--------|---------|
| 1 | Problem identification | Recurring failure modes in enterprise AI adoption | §1, §4.1 |
| 2 | Objectives of a solution | Requirements derived from practice, literature and regulation | §4 |
| 3 | Design and development, part 1 | Capability model | §5 |
| 4 | Design and development, part 2 | Reference architecture and operating model | §6, §7 |
| 5 | Demonstration | Instantiation across reference implementations | §8 |
| 6 | Evaluation | Coverage analysis, scenarios, mapping, expert review | §9 |
| 7 | Communication | This paper and the associated public reference documentation | — |

### 3.3 Sources of requirements

Requirements in §4 are derived from three sources, and each requirement is tagged with its provenance so a reader can see which are grounded in regulation, which in literature and which in practitioner experience:

- **[REG]** regulatory and standards instruments (NIST AI RMF, ISO/IEC 42001, EU AI Act, OWASP LLM Top 10);
- **[LIT]** peer-reviewed and preprint literature (§2);
- **[PRAC]** observed practice, including the author's own implementation work (§8).

Requirements grounded solely in **[PRAC]** are the weakest and are marked as such. This is a limitation, addressed in §12.

### 3.4 Evaluation strategy

Four complementary methods, chosen because no single one is sufficient for an architecture artefact:

1. **Capability coverage analysis** — does the model account for the capabilities present in independently built systems, and does any system require a capability the model omits? (§9.1)
2. **Architecture scenario walkthrough** — using quality-attribute scenarios, does the architecture produce a defensible response to representative demands? (§9.2)
3. **Implementation mapping** — can the architecture be instantiated, and where does instantiation reveal strain? (§9.3)
4. **Structured expert review** — do experienced practitioners judge the model complete, clear and useful? (§9.4)

Methods 1 to 3 are reported in this paper. Method 4 is designed but not yet executed; §9.4 specifies the protocol so that it is pre-registered rather than retrofitted.

### 3.5 What this method cannot establish

DSR demonstrates utility and feasibility. It does not establish causal claims about outcomes. Nothing in this method supports a statement that adopting this architecture reduces cost or increases delivery speed by any amount. Such claims would require longitudinal comparison across organisations and are out of scope; see §12.

---

## 4. Enterprise AI Platform Requirements

### 4.1 Observed failure modes

The requirements below respond to seven failure modes recurring in enterprise AI adoption:

| # | Failure mode | Consequence |
|---|--------------|-------------|
| F1 | Every team builds its own AI stack | Duplicated effort; divergent controls |
| F2 | Applications integrate models directly | No central governance; migration cost per application |
| F3 | Retrieval without entitlement enforcement | Unauthorised disclosure via context window |
| F4 | Prompts embedded in application code | Untracked behavioural change; no rollback |
| F5 | No systematic evaluation | Quality regressions detected by users |
| F6 | AI execution invisible to operations | Incidents undiagnosable; cost unattributable |
| F7 | Framework lock-in | Architecture lifespan bounded by a dependency's |

### 4.2 Requirements

| ID | Requirement | Source | Responds to |
|----|-------------|--------|-------------|
| R1 | Common AI concerns shall be provided as reusable services consumed by applications | [PRAC][LIT] | F1 |
| R2 | All model invocation shall pass through a platform-controlled access layer | [PRAC][REG] | F2, F7 |
| R3 | The platform shall abstract provider-specific interfaces behind stable contracts | [PRAC] | F2, F7 |
| R4 | Retrieval shall resolve and enforce the requesting principal's entitlements before content enters the context window | [REG][PRAC] | F3 |
| R5 | Every retrieved item shall carry resolvable provenance | [REG][LIT] | F3, F5 |
| R6 | Prompts shall be versioned, owned, reviewable and independently deployable artefacts | [PRAC] | F4 |
| R7 | Policy decisions shall be centralised and enforcement distributed | [REG] | F2, F3 |
| R8 | Every AI interaction shall produce an immutable audit record sufficient to reconstruct it | [REG] | F6 |
| R9 | Agent tool invocation shall be bounded by the entitlements of the principal on whose behalf the agent acts | [REG][LIT] | F3 |
| R10 | Agent execution shall be bounded by explicit step, cost and error limits | [PRAC] | F6 |
| R11 | Defined classes of action shall require human approval before execution | [REG] | F3 |
| R12 | Evaluation shall be a platform capability producing comparable results across applications | [LIT][PRAC] | F5 |
| R13 | Changes to models, prompts or retrieval configuration shall trigger evaluation before production exposure | [PRAC] | F5 |
| R14 | Every AI interaction shall emit traces, metrics and cost attribution | [PRAC] | F6 |
| R15 | The platform shall support multi-tenancy with isolation of data, configuration, quota and audit | [PRAC] | F1 |
| R16 | Platform capabilities shall be independently replaceable without application change | [PRAC] | F7 |
| R17 | Consumption shall be simpler than direct provider integration | [PRAC] | F1, F2 |

R17 deserves emphasis. It is the requirement most often omitted and the one that determines whether the others are achieved in practice: a governed path that is harder than the ungoverned alternative will be bypassed, and a bypassed control is worse than an absent one because it creates a false record of coverage.

---

## 5. Capability Model

### 5.1 Capabilities and technologies

The model rests on a distinction between capabilities and the technologies that implement them. *Vector retrieval* is a capability; a particular vector database is an implementation. *Model inference* is a capability; a particular provider and model are implementations. Capabilities change on the timescale of business need; implementations change on the timescale of vendor releases.

This distinction is the paper's organising commitment. It is what allows the architecture to remain stable while the estate beneath it turns over.

### 5.2 Ten capability domains

| Domain | Purpose |
|--------|---------|
| Developer Experience | Enables teams to consume platform services through APIs, SDKs, templates and tooling |
| AI Runtime | Coordinates prompts, context, workflows, memory, tools and approvals |
| Model Services | Abstracts model access, routing, lifecycle, quota and cost |
| Knowledge Services | Provides ingestion, embeddings, vector search, graph retrieval, metadata and provenance |
| Agent Services | Supports planning, tool use, collaboration, memory and agent lifecycle |
| Governance | Applies policy, approvals, risk classification and audit |
| Security | Provides identity, authorisation, data protection and tool permissions |
| Evaluation | Measures quality, groundedness, safety, performance and business outcomes |
| Operations | Provides logging, metrics, traces, incident management and capacity control |
| Platform Management | Manages tenants, environments, configuration, versions and service lifecycle |

The domains group into four concerns, which is how they should be read: **consumption** (developer experience), **execution** (runtime, model, knowledge, agent), **assurance** (governance, security, evaluation), and **sustainment** (operations, platform management).

### 5.3 Capability relationships

```mermaid
flowchart TB
    DX[Developer Experience] --> RT[AI Runtime]
    RT --> MS[Model Services]
    RT --> KS[Knowledge Services]
    RT --> AS[Agent Services]
    MS --> EV[Evaluation]
    KS --> EV
    AS --> EV
    EV --> OB[Observability]
    OB --> GS[Governance and Security]
    GS --> PO[Platform Operations]
    GS -.->|policy decisions| RT
    EV -.->|quality signals| DX
    PO -.->|capacity and cost| MS
```

The feedback edges are load-bearing. Governance that does not return decisions into the runtime is advisory; evaluation that does not return signals to developers produces dashboards rather than improvements.

### 5.4 Maturity

Five levels, used in §9.1 to position implementations: **L1 Experimentation** (individual prompts and pilots), **L2 Standardisation** (shared conventions, first production use), **L3 Platform** (reusable services with governance on the request path), **L4 Enterprise Scale** (multi-tenant, federated, cost-attributed), **L5 AI Operating Platform** (AI as a default enterprise capability with federated ownership).

Levels are not skippable in practice. An organisation deploying agents (an L4 concern) without governed retrieval (L3) typically rediscovers the missing level as an incident.

---

## 6. Proposed Reference Architecture

### 6.1 Layered view

**Figure 1 — Enterprise AI platform layers.**

```mermaid
flowchart TB
    L1["<b>AI Applications and Domain Products</b>"]
    L2["<b>Developer Experience</b><br/>APIs, SDKs, templates, golden paths"]
    L3["<b>AI Runtime</b><br/>orchestration, prompts, context, agents, tools"]
    L4["<b>Model Services</b><br/>routing, quota, fallback, cost attribution"]
    L5["<b>Knowledge Services</b><br/>ingestion, indexing, vector and graph retrieval"]
    L6["<b>Agent Services</b><br/>planning, tool grants, collaboration, approval"]
    L7["<b>Evaluation, Governance and Security</b><br/>policy decision, enforcement, audit, measurement"]
    L8["<b>Operations and Platform Management</b><br/>telemetry, tenancy, configuration, lifecycle"]
    L9["<b>Data, Models, Cloud and Infrastructure</b>"]

    L1 --> L2 --> L3
    L3 --> L4
    L3 --> L5
    L3 --> L6
    L4 --> L7
    L5 --> L7
    L6 --> L7
    L7 --> L8 --> L9

    classDef app fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef plat fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef gov fill:#fef3c7,stroke:#b45309,color:#3a2a05
    class L1,L2 app
    class L3,L4,L5,L6 plat
    class L7,L8 gov
    class L9 app
```

Edges denote dependency, not a strict call sequence. Assurance is drawn as a layer because it is consumed by every execution capability above it.

### 6.2 Request-path control points

The layered view states structure. It does not state *where control is exercised*, which is the question governance frameworks raise and leave open (§2.5). Figure 2 supplies it.

**Figure 2 — Governance on the request path.**

```mermaid
flowchart LR
    U([Principal]) --> AUT[Authenticate]
    AUT --> AUZ[Authorise]
    AUZ --> POL[Policy decision]
    POL --> RET[Retrieve with<br/>entitlement filtering]
    RET --> MOD[Invoke approved model]
    MOD --> TOOL[Tool invocation<br/>within principal's grant]
    TOOL --> GRD[Output guardrails]
    GRD --> R([Response])
    AUT -.-> AUD[(Audit)]
    POL -.-> AUD
    RET -.-> AUD
    MOD -.-> AUD
    TOOL -.-> AUD
    GRD -.-> AUD

    classDef ctrl fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef flow fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    class AUT,AUZ,POL,GRD ctrl
    class RET,MOD,TOOL flow
```

Three design commitments follow:

1. **Controls sit on the request path, not beside it.** Governance evaluated asynchronously is reporting, not enforcement.
2. **One decision point, many enforcement points.** Policy logic duplicated into each enforcement site produces policies that disagree.
3. **Entitlement is resolved once, from the human principal.** An agent holding standing permissions independent of a caller is an unscoped actor, and bounds nothing.

### 6.3 Architectural decisions

Ten decisions are recorded in ADR form in the accompanying documentation. The four with the greatest consequence:

| ADR | Decision | Principal trade-off accepted |
|-----|----------|------------------------------|
| 002 | Architect around capabilities, not technologies | An abstraction layer that will sometimes lag provider features |
| 003 | All model access through a gateway | An additional hop, and a component that must not become a single point of failure |
| 007 | Governance embedded throughout the platform | Platform complexity and latency on every request |
| 010 | Capability-based architecture | Higher initial investment before the first application ships |

Recording the accepted cost matters as much as recording the decision. Each of these is a genuine trade-off, not a free improvement, and an organisation at maturity level 1 or 2 may rationally decline all four.

---

## 7. Operating and Governance Model

### 7.1 Federated division of responsibility

| Concern | Platform team | Domain product team |
|---------|---------------|---------------------|
| Model access and routing | Owns | Consumes |
| Prompt infrastructure | Owns registry and lifecycle | Owns prompt content |
| Retrieval infrastructure | Owns service and indexing | Owns knowledge sources and quality |
| Agent runtime | Owns runtime and tool registry | Owns agent design and tool contracts |
| Policy | Owns decision service | Proposes domain policy |
| Evaluation | Owns harness and metric definitions | Owns golden datasets and thresholds |
| Observability | Owns telemetry pipeline | Owns application-level SLOs |
| Cost | Owns attribution mechanism | Owns the cost incurred |

The consistent pattern: **the platform owns the mechanism; the domain owns the content and the outcome.** A platform team that also owns golden datasets has taken on a judgement it is not qualified to make; a domain team that owns its own policy engine has reintroduced F1.

### 7.2 Governance functions

Governance, risk and compliance functions own risk classification, the policy set, approval thresholds and audit requirements. They do not own implementation. The architecture's contribution here is to give them a single place to express policy and a single record to inspect — which is what makes their involvement tractable at all.

---

## 8. Demonstration Through Reference Implementations

### 8.1 Approach

The architecture is demonstrated through a set of systems built by the author. Their relationship to the architecture requires a precise statement, because it bears directly on validity (§12.3): the systems were **built independently and in parallel with the architecture's development**, not derived from a finished specification. The architecture was abstracted from and refined against them.

This makes the demonstration genuine evidence of feasibility and of the model's descriptive adequacy. It does **not** make it an independent test, since designer and implementer are the same person. This is the principal threat to validity in the work and motivates the expert review in §9.4.

### 8.2 Implementations

| System | Capability domain | Status | Notes |
|--------|-------------------|--------|-------|
| Enterprise AI SDK | Developer Experience | Implemented | Spring Boot starter; single client interface replacing direct provider calls |
| Enterprise AI Runtime Service | AI Runtime | Implemented | Java 21 / Spring WebFlux; resolves prompt intent into governed, metered, audited model calls |
| Model Gateway | Model Services | Implemented | Sole holder of provider credentials; logical model profiles; tenant and application attribution |
| Enterprise AI Control Plane | Governance, Platform Management | Implemented | Modules for registry, approval, audit, security, publication, runtime configuration, observability |
| Enterprise AI Guardrail Service | Security, Evaluation | Implemented | Modules for input, output, policy, business rules, evidence, events, security, orchestration |
| Project Synapse | Knowledge Services, Evaluation | Implemented | Vector RAG, stateful GraphRAG and metadata-filtered retrieval, compared under one evaluation harness with LLM-judge calibration and adversarial cases |
| Adaptive Multi-Agent Code Review | Agent Services | Implemented | LangGraph multi-agent workflow with complexity routing, adversarial review debate, MCP-isolated repository access and human approval gate |
| Self-hosted LLM Benchmark | Model Services, Operations | Implemented | Four-phase evaluation of local inference across models, serving engines, quantisation and hardware |
| Prompt Management Service | AI Runtime | **Planned, not implemented** | Prompt registry and lifecycle currently absorbed by the Control Plane and Runtime Service |
| Tethera Eval | Evaluation | **Present, not assessed** | Excluded from coverage analysis pending documentation |

> **[AUTHOR — VERIFY]** The two entries in bold are stated conservatively from directory inspection. Confirm the actual status of the Prompt Management Service and Tethera Eval before submission, and either promote them with evidence or retain the exclusion.

### 8.3 Observations from instantiation

Four observations, including the ones that went against the architecture:

**The gateway boundary held.** Confining vendor credentials and wire formats to a single component meant provider substitution was a gateway configuration change. This is the clearest confirmation of the capability/technology distinction (§5.1).

**Prompt management did not stay separate.** The capability model treats prompt lifecycle as an AI Runtime concern, but in implementation it distributed itself across the Control Plane (registry, approval, publication) and the Runtime Service (resolution, execution). Either the model should name prompt management as a distinct capability, or the Control Plane and Runtime boundary should be redrawn. This is an unresolved finding, reported rather than smoothed over.

**Guardrails decomposed further than the model anticipated.** The Guardrail Service separated input, output, policy and business-rule evaluation into distinct modules, with separate evidence and event concerns. The capability model's single "Security" domain under-describes this.

**Retrieval evaluation and platform evaluation are different capabilities.** Project Synapse's evaluation harness measures retrieval and answer quality; the benchmark work measures inference performance across hardware. Both were placed in "Evaluation", but they share almost no mechanism. The domain may need subdivision.

The last three observations are all evidence that the ten-domain model is *coarser than implementation requires*. That is an acceptable property for a reference architecture — it is meant to be a frame, not a decomposition — but it should be stated rather than discovered by a reader.

---

## 9. Evaluation Approach and Initial Results

### 9.1 Capability coverage analysis

**Method.** For each implementation, enumerate its actual capabilities and map them to the model. Two failure signals: a capability present in an implementation with no home in the model (model incomplete), and a model capability absent from every implementation (model speculative).

**Results.**

| Domain | Instantiated in | Coverage |
|--------|-----------------|----------|
| Developer Experience | SDK | Yes |
| AI Runtime | Runtime Service | Partial — prompt lifecycle distributed (§8.3) |
| Model Services | Model Gateway, Benchmark | Yes |
| Knowledge Services | Project Synapse | Yes |
| Agent Services | Multi-Agent Code Review | Yes |
| Governance | Control Plane | Yes |
| Security | Guardrail Service, Control Plane | Yes — model coarser than implementation |
| Evaluation | Synapse harness, Guardrail evidence, Benchmark | Yes — heterogeneous mechanism (§8.3) |
| Operations | Runtime, Control Plane observability | Partial — incident management not instantiated |
| Platform Management | Control Plane | Partial — multi-tenancy present, environment promotion not evidenced |

**Findings.** No capability was found in an implementation that the model could not accommodate, supporting the model's completeness at the stated level of abstraction. Three domains are only partially instantiated, and one — prompt lifecycle — sits inconsistently. No domain was found to be entirely speculative.

### 9.2 Architecture scenario walkthrough

**Method.** Quality-attribute scenarios in the Bass, Clements and Kazman form (source, stimulus, artefact, environment, response, response measure). For each, trace the architecture's response and record where it is underspecified.

**Scenario S1 — Provider substitution.** *A foundation model provider announces deprecation of a model in use by 14 applications, with 90 days' notice.*
Response: the logical model profile is repointed in the gateway; applications are unchanged; the evaluation harness runs the affected applications' golden datasets against the replacement, and release thresholds (§ evaluation configuration) gate promotion. Measure: application code changes required = 0; evaluation cycles = 1 per application.
*Underspecified:* the architecture does not state how applications whose quality regresses below threshold on every available alternative are handled.

**Scenario S2 — Entitlement change.** *A user moves business unit; documents they could previously read become restricted.*
Response: entitlements resolve at request time (R4); the retrieval pre-filter narrows the candidate set and the per-result post-check re-verifies, covering index/source drift.
*Underspecified:* cached context from prior sessions. The architecture requires non-cacheable policy decisions but does not address retained conversation memory containing previously permitted content. **This is a genuine gap.**

**Scenario S3 — Indirect prompt injection.** *A customer uploads a document containing instructions to issue a refund; an agent later retrieves it.*
Response: retrieved content is labelled untrusted at context assembly; the refund tool's authorisation resolves against the human principal, not the agent; the action exceeds the goodwill threshold and requires supervisor approval; every step is audited.
Measure: unauthorised action executes only if the human principal is themselves entitled *and* a supervisor approves — a bounded blast radius rather than a prevented attack.
*Note:* the architecture does not claim to prevent injection. It claims to bound its consequence. This distinction should be preserved in any summary of the work.

**Scenario S4 — Quality regression.** *A prompt change improves aggregate accuracy but degrades refusal behaviour on out-of-scope questions.*
Response: the golden dataset's composition mandates refusal cases; the release gate's zero-tolerance rule on adversarial and incident-origin cases blocks promotion despite the aggregate improvement.
*Underspecified:* nothing in the architecture forces a dataset to contain refusal cases. The mechanism exists; the obligation does not.

**Scenario S5 — Cost attribution.** *Monthly inference spend doubles; finance requires attribution within one working day.*
Response: gateway-level attribution by tenant and application; runtime-level per-request cost telemetry.
*Underspecified:* attribution of shared costs — index maintenance, embedding regeneration, evaluation runs — which are platform costs not attributable to a single request.

**Summary.** Five scenarios; two clean, three revealing underspecification, one of which (S2, retained memory) is a genuine architectural gap now recorded as future work.

### 9.3 Implementation mapping

Reported in §8.3. Summary: the architecture is instantiable; three of ten domains proved coarser than implementation required; one capability (prompt lifecycle) is misplaced in the model.

### 9.4 Structured expert review — protocol, not yet executed

> **[AUTHOR — TO EXECUTE]** Specifying this in advance protects against retrofitting the instrument to a favourable result.

**Participants.** 8–12 practitioners: enterprise or software architects, AI platform engineers, and AI governance or risk professionals, each with ≥5 years' relevant experience and ≥1 year on production generative AI systems. Recruit outside the author's immediate organisation.

**Materials.** The capability model (§5), reference architecture (§6) and operating model (§7), supplied without the evaluation results.

**Instrument.** Seven-point Likert items on completeness, clarity, internal consistency, technology neutrality, perceived utility for planning, and perceived utility for comparison; plus three open questions: what is missing, what is misplaced, and what would prevent you adopting this.

**Analysis.** Report per-item medians and interquartile ranges; thematically code open responses; report all disconfirming responses explicitly.

**Pre-registered success criterion.** Median ≥5 on completeness and utility, with no item having a median ≤3. State this before collecting data.

### 9.5 What has and has not been shown

| Claim | Status |
|-------|--------|
| The capability model accommodates capabilities found in real systems | Supported (§9.1) |
| The architecture is instantiable | Supported (§8, §9.3) |
| The architecture responds defensibly to representative scenarios | Partially supported — 2 of 5 clean, 3 underspecified (§9.2) |
| The model is complete | Not established — one gap found (S2) |
| Practitioners find it useful | Not yet tested (§9.4) |
| Adoption improves cost, speed or quality outcomes | **Not claimed, not tested** |

---

## 10. Discussion

### 10.1 The stability argument

The paper's central claim is that capabilities outlive technologies and therefore make a better organising axis for architecture. The gateway observation in §8.3 is the strongest support: provider substitution became configuration. The claim is weaker where the capability abstraction is thinner — an agent runtime abstraction over a rapidly evolving framework is a more fragile boundary than a gateway over a chat completion API, because the underlying interface is itself unsettled.

An honest formulation: **capability-based architecture buys stability in proportion to the maturity of the interface it abstracts.** Model invocation is a settled interface; agent orchestration is not.

### 10.2 Governance as architecture rather than process

Placing controls on the request path (§6.2) reframes governance from a review activity into an architectural property. This has an underappreciated organisational consequence: it moves governance cost from per-application review to one-time platform construction, which changes who pays and when. Organisations that fund platforms from project budgets will find this difficult, and that difficulty is a more common cause of failure than any technical obstacle.

### 10.3 Where the architecture is most likely wrong

Three candidates, in order of concern:

1. **The Evaluation domain is probably not one capability.** §8.3 and §9.1 both indicate it holds unrelated mechanisms.
2. **Agent Services may be premature.** The underlying techniques are unsettled enough that a stable capability boundary may not yet exist to be drawn.
3. **The ten-domain count is not derived from anything.** It emerged from practice and survived coverage analysis, but no argument establishes that ten is right rather than eight or thirteen. A reviewer is entitled to press on this and the honest answer is that the number is descriptive, not principled.

---

## 11. Limitations

1. **Technology neutrality has a cost.** The architecture is deliberately unspecific about implementation, which limits its immediate actionability. It supports planning and comparison better than it supports building.
2. **Single-organisation origin.** The requirements and implementations derive from one practitioner's context. Generalisability across sectors, regulatory regimes and organisation sizes is asserted, not demonstrated.
3. **No quantitative outcome evidence.** No claim is made about productivity, cost or quality improvement, and none should be inferred.
4. **Not all capabilities are necessary for all organisations.** At maturity levels 1–2 much of this architecture is overhead. The paper does not offer a decision procedure for when adoption becomes warranted.
5. **Expert review not yet conducted.** The strongest available independent check is designed but outstanding.
6. **Known architectural gap.** Retained conversation memory containing previously permitted content is not addressed (§9.2, S2).
7. **Related work not systematically searched.** §2 reflects established literature but not a structured review; the gap statement is correspondingly guarded.

---

## 12. Threats to Validity

**12.1 Construct validity.** "Capability" is defined by exemplification rather than by a formal criterion, so the boundary between a capability and a component is not sharp. Mitigation: capabilities are stated with purpose and relationships, and coverage analysis tests them against independent implementations.

**12.2 Internal validity.** Coverage analysis was conducted by the architecture's author, who is disposed to find coverage. Mitigation: partial and failing results are reported (§8.3, §9.1); the expert review protocol is pre-registered.

**12.3 External validity.** The demonstration systems share one designer, one technology preference (Java/Spring for platform services, Python for AI workloads) and one domain context. They are not an independent sample. This is the most serious threat in the work, is stated in §8.1, and cannot be resolved without third-party instantiation.

**12.4 Conclusion validity.** Scenario walkthroughs are analytical, not empirical: they establish that the architecture *has a defensible response*, not that a real system would behave that way. Mitigation: scenarios that revealed underspecification are reported as such rather than resolved by adjusting the scenario.

---

## 13. Conclusion

This paper has proposed a capability-based reference architecture for governed enterprise AI platforms, comprising ten capability domains, a layered architecture with explicit request-path control points, and a federated operating model dividing platform mechanism from domain content and outcome.

The architecture was developed following design science research and evaluated through capability coverage analysis, architecture scenario walkthrough and instantiation across nine independently constructed systems. Coverage analysis found no capability in those systems that the model could not accommodate. Instantiation confirmed feasibility and identified one misplaced capability and three domains coarser than implementation requires. Scenario walkthrough produced defensible responses to five representative demands and identified one genuine architectural gap concerning retained conversation memory.

The contribution is integrative rather than novel in its parts: it combines established work on reference architectures, retrieval, agents, governance frameworks and platform engineering into a technology-neutral frame that states where controls sit and who owns what. Its intended use is to let organisations design, compare and evolve AI platforms as the technologies beneath them turn over.

Three items of future work follow directly: execute the pre-registered expert review; resolve the retained-memory gap; and — the item that would most strengthen the work — obtain instantiation by a party other than the author.

---

## Appendix A — Mapping to the Public Reference Documentation

| Paper section | Public document |
|---------------|-----------------|
| §4 Requirements, §6 Architecture | 01 – Enterprise AI Architecture Principles |
| §5 Capability model | 02 – AI Platform Capability Model |
| §6 Knowledge layer | 03 – Enterprise RAG & GraphRAG Patterns |
| §6 Agent layer | 04 – Enterprise Agentic AI Design Patterns |
| §9 Evaluation | 05 – Enterprise AI Evaluation Framework |
| §6.2, §7 Governance | 06 – Enterprise AI Governance & Security |
| §6.3 Decisions | 07 – Architecture Decision Records |
| §5.4 Maturity | 08 – Enterprise AI Platform Maturity Model |
| Terminology throughout | 09 – Enterprise AI Glossary |
| §2 Related work | 10 – References & Further Reading |

---

## Appendix B — Literature Search Terms for §2

> **[AUTHOR]** Use with ACM DL, IEEE Xplore, arXiv, Google Scholar; 2023–2026; snowball forward and backward from included works.

- "reference architecture" AND ("large language model" OR "generative AI" OR "foundation model")
- "enterprise AI platform" AND (architecture OR capability OR governance)
- "LLMOps" OR "FMOps" OR "GenAIOps"
- "compound AI system" AND architecture
- "capability model" AND ("artificial intelligence" OR "machine learning") AND enterprise
- "internal developer platform" AND ("AI" OR "machine learning")
- "AI governance" AND ("architecture" OR "enforcement" OR "policy decision point")
- "retrieval-augmented generation" AND (enterprise OR "access control" OR multi-tenant)
- "agent" AND ("tool permission" OR "authorisation" OR "human in the loop") AND enterprise

---

## References

> **[AUTHOR]** Verify every entry against the primary source and convert to the target venue's citation style before submission. The list below is the literature the draft actually relies on.

**Standards and regulation**

1. National Institute of Standards and Technology. *Artificial Intelligence Risk Management Framework (AI RMF 1.0)*. NIST AI 100-1, 2023.
2. National Institute of Standards and Technology. *Generative Artificial Intelligence Profile*. NIST AI 600-1, 2024.
3. National Institute of Standards and Technology. *Zero Trust Architecture*. NIST SP 800-207, 2020.
4. ISO/IEC 42001:2023. *Information technology — Artificial intelligence — Management system*.
5. ISO/IEC 23894:2023. *Artificial intelligence — Guidance on risk management*.
6. ISO/IEC 22989:2022. *Artificial intelligence — Concepts and terminology*.
7. Regulation (EU) 2024/1689 of the European Parliament and of the Council (Artificial Intelligence Act).
8. OWASP Foundation. *OWASP Top 10 for Large Language Model Applications*.
9. MITRE. *ATLAS: Adversarial Threat Landscape for Artificial-Intelligence Systems*.

**Retrieval**

10. Lewis, P. et al. Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks. *NeurIPS*, 2020. arXiv:2005.11401.
11. Karpukhin, V. et al. Dense Passage Retrieval for Open-Domain Question Answering. *EMNLP*, 2020. arXiv:2004.04906.
12. Robertson, S. and Zaragoza, H. The Probabilistic Relevance Framework: BM25 and Beyond. *Foundations and Trends in Information Retrieval*, 2009.
13. Edge, D. et al. From Local to Global: A Graph RAG Approach to Query-Focused Summarization. 2024. arXiv:2404.16130.
14. Gao, Y. et al. Retrieval-Augmented Generation for Large Language Models: A Survey. 2023. arXiv:2312.10997.
15. Manning, C., Raghavan, P. and Schütze, H. *Introduction to Information Retrieval*. Cambridge University Press, 2008.

**Agents and reasoning**

16. Yao, S. et al. ReAct: Synergizing Reasoning and Acting in Language Models. *ICLR*, 2023. arXiv:2210.03629.
17. Wei, J. et al. Chain-of-Thought Prompting Elicits Reasoning in Large Language Models. *NeurIPS*, 2022. arXiv:2201.11903.
18. Shinn, N. et al. Reflexion: Language Agents with Verbal Reinforcement Learning. *NeurIPS*, 2023. arXiv:2303.11366.
19. Schick, T. et al. Toolformer: Language Models Can Teach Themselves to Use Tools. 2023. arXiv:2302.04761.
20. Wang, L. et al. A Survey on Large Language Model based Autonomous Agents. 2023. arXiv:2308.11432.
21. Zaharia, M. et al. The Shift from Models to Compound AI Systems. BAIR Blog, 2024.

**Evaluation and safety**

22. Liang, P. et al. Holistic Evaluation of Language Models. 2022. arXiv:2211.09110.
23. Es, S. et al. RAGAS: Automated Evaluation of Retrieval Augmented Generation. 2023. arXiv:2309.15217.
24. Zheng, L. et al. Judging LLM-as-a-Judge with MT-Bench and Chatbot Arena. *NeurIPS*, 2023. arXiv:2306.05685.
25. Ribeiro, M. et al. Beyond Accuracy: Behavioral Testing of NLP Models with CheckList. *ACL*, 2020.
26. Greshake, K. et al. Not What You've Signed Up For: Compromising Real-World LLM-Integrated Applications with Indirect Prompt Injection. 2023. arXiv:2302.12173.
27. Mitchell, M. et al. Model Cards for Model Reporting. *FAT\**, 2019. arXiv:1810.03993.
28. Sculley, D. et al. Hidden Technical Debt in Machine Learning Systems. *NeurIPS*, 2015.

**Architecture and platform engineering**

29. Bass, L., Clements, P. and Kazman, R. *Software Architecture in Practice*, 4th ed. Addison-Wesley, 2021.
30. Richards, M. and Ford, N. *Fundamentals of Software Architecture*. O'Reilly, 2020.
31. Evans, E. *Domain-Driven Design*. Addison-Wesley, 2003.
32. Nygard, M. *Release It!*, 2nd ed. Pragmatic Bookshelf, 2018.
33. Nygard, M. Documenting Architecture Decisions. 2011.
34. Skelton, M. and Pais, M. *Team Topologies*. IT Revolution, 2019.
35. Forsgren, N., Humble, J. and Kim, G. *Accelerate*. IT Revolution, 2018.
36. Beyer, B. et al. (eds.) *Site Reliability Engineering*. O'Reilly, 2016.
37. Cloud Native Computing Foundation. *Platforms White Paper*.

**Method**

38. Hevner, A. et al. Design Science in Information Systems Research. *MIS Quarterly*, 28(1), 2004.
39. Peffers, K. et al. A Design Science Research Methodology for Information Systems Research. *Journal of Management Information Systems*, 24(3), 2007.
40. Galster, M. and Avgeriou, P. Empirically-grounded Reference Architectures: A Proposal. *QoSA-ISARCS*, 2011.
