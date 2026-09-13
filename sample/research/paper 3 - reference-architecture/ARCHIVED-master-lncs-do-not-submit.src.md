::: {custom-style="PaperTitle"}
A Capability-Based Reference Architecture for Enterprise AI Platforms
:::

::: {custom-style="PaperAuthor"}
Nusrat Loli
:::

::: {custom-style="PaperAffiliation"}
Independent Researcher, Sydney, Australia
:::

::: {custom-style="PaperEmail"}
lolinusrat@gmail.com
:::

::: {custom-style="Abstract"}
**Abstract.** Enterprise organisations are moving from isolated artificial intelligence experiments to platforms that must support many AI-enabled applications across multiple business domains. The architectures currently guiding that transition are predominantly technology-centric: they are expressed in terms of specific model providers, orchestration frameworks, vector stores and vendor platform services, all of which change on a timescale far shorter than the enterprise systems that depend on them. The result is architectural churn, duplicated engineering effort and governance that is retrofitted rather than designed. This paper proposes a technology-neutral reference architecture for enterprise AI platforms organised around reusable architectural capabilities rather than implementation technologies. Following a design science method, we derive twelve platform requirements from practice and the literature, develop a capability model comprising ten capability domains grouped into consumption, execution, assurance and sustainment concerns, and specify each domain by purpose, responsibilities, interfaces and dependencies. From the capability model we derive a layered reference architecture, a capability interaction model that makes the request path and its feedback loops explicit, and a federated operating model assigning ownership. The architecture is demonstrated through three representative enterprise scenarios — a knowledge assistant, an agentic workflow with human approval, and AI-assisted software engineering — and evaluated against eight criteria including capability completeness, technology independence, extensibility and governance support, with a comparative assessment against four commercial enterprise AI platforms, documentary corroboration against six external governance frameworks, capability models and reference architectures, and a technology-substitution experiment against a reference instantiation, in which replacing the model-serving realization changed no interface outside its own capability domain. The principal finding is that capability domains remain stable while the technologies realising them change, which makes the capability model, rather than any technology stack, the durable unit of enterprise AI architecture.
:::

::: {custom-style="Abstract"}
**Keywords:** Enterprise AI platform, Reference architecture, Capability model, Software architecture, Platform engineering, AI governance, Design science.
:::

# 1 Introduction

Enterprise artificial intelligence has moved through a recognisable progression. Individual teams experiment with foundation models; departments build assistants; and the organisation then discovers that it is operating dozens of AI-enabled applications, each with its own model integrations, prompt libraries, retrieval pipelines, evaluation scripts and security controls. What began as rapid experimentation becomes duplicated engineering effort, inconsistent governance and an operational estate that nobody can describe as a whole. [@amershi-se4ml;@sculley;@nahar]

The response, in most organisations, is to build a platform. That instinct is correct, and it follows an established trajectory: platform engineering has already demonstrated in conventional software delivery that reusable capabilities are preferable to repeatedly solving the same engineering problems in every product team. [@skelton-pais;@cncf-platforms] The difficulty is not the decision to build a platform but the architecture chosen for it.

Most published and vendor-supplied enterprise AI architectures are technology-centric. They are drawn as arrangements of named products: a specific model provider, a particular orchestration framework, a chosen vector database, a managed agent service. Such architectures are useful and often necessary as implementation documents, but they are unstable as architectural descriptions. Foundation models are superseded within months; orchestration frameworks rise and fall within a single planning cycle; retrieval technology has already passed through vector search, graph-based retrieval and hybrid approaches in a short period. [@lewis-rag;@edge-graphrag;@liu-agent-patterns] An architecture whose structure is defined by these choices must be redrawn whenever they change, and the accumulated architectural knowledge is discarded with it.

This paper takes a different starting point. The stable element of an enterprise AI platform is not the technology that implements it but the *capability* it provides. Model inference is a capability; OpenAI and a self-hosted model server are two ways of realising it. Vector retrieval is a capability; several database products realise it. Agent orchestration is a capability, realised by frameworks that will continue to change. Organising the architecture around capabilities allows technologies to be substituted without redrawing the architecture, and allows architectural review, capability assessment and platform roadmapping to proceed on a stable basis.

This leads to the research question addressed here.

**Research Question.** How should enterprise AI platforms be architected around reusable capabilities rather than rapidly changing implementation technologies?

**Scope.** This paper addresses the architecture of enterprise AI platforms: the shared services on which many AI-enabled applications depend. It does not propose new models, retrieval algorithms, orchestration frameworks or agent architectures, and it does not evaluate commercial products beyond assessing their capability coverage.

## 1.1 Contributions

This paper makes five contributions.

**C1 — Requirements.** A consolidated set of twelve requirements for enterprise AI platforms, derived from practitioner reference material and the software engineering literature, stated independently of any technology (Section 4).

**C2 — Capability model.** A technology-neutral capability model comprising ten capability domains grouped into four concerns — consumption, execution, assurance and sustainment — with each domain specified by purpose, responsibilities, interfaces and dependencies (Section 5).

**C3 — Reference architecture.** A layered reference architecture derived from the capability model, together with the architectural decisions that shape it (Section 6), an interaction model that makes the request path and its feedback loops explicit (Section 7), and a federated operating model assigning capability ownership (Section 8).

**C4 — Demonstration.** Three representative enterprise scenarios that exercise the architecture and demonstrate capability coverage without depending on any proprietary implementation (Section 9).

**C5 — Evaluation.** An evaluation of the architecture against eight criteria, including a comparative capability-coverage assessment of four commercial enterprise AI platforms, a documentary check of the architectural propositions against six external governance frameworks, capability models and reference architectures, and a technology-substitution experiment executed against a reference instantiation under a pre-registered failure criterion (Section 10).

The remainder of the paper is organised as follows. Section 2 reviews related work and states the gap. Section 3 describes the research method. Sections 4 to 8 present the requirements, capability model, reference architecture, interaction model and operating model. Section 9 demonstrates the architecture, Section 10 evaluates it, and Sections 11 and 12 discuss the results and conclude.

# 2 Related Work

Five bodies of work bear on the architecture of enterprise AI platforms. Each contributes something necessary; none provides a stable capability-based reference architecture for the enterprise setting.

## 2.1 Reference Architectures

Reference architectures are an established software architecture instrument. Angelov et al. provide a framework for their analysis and design, distinguishing architectures by their context, goal and design, and observing that many published reference architectures fail because they are neither sufficiently concrete to guide design nor sufficiently abstract to survive change. [@angelov] Cloutier et al. characterise reference architectures as capturing accumulated knowledge in a form that can be instantiated across systems, [@cloutier] and Galster and Avgeriou argue for empirically grounding them in practice rather than deriving them purely analytically. [@galster] This literature supplies the methodological standard against which the present architecture should be judged, and it motivates two choices made here: capability domains rather than components as the unit of description, and demonstration through representative scenarios and a reference instantiation rather than a single proprietary deployment. Evaluating a reference architecture by instantiating it is established rather than novel: a mapping of 139 primary studies finds experimental methods the most common evaluation approach, ahead of case studies and scenario-based analysis, with architecture instances and prototypes among the most frequently evaluated artifacts, [@moreira-ra-eval] and a controlled experiment has compared change scenarios implemented under an experimental and a control architecture. [@cobaleda] What Section 10.3 adds is not the use of an instantiation but the property measured: interface change crossing a capability boundary under a materially heterogeneous substitution.

## 2.2 Enterprise AI Platforms

The major cloud providers offer enterprise AI platform products — Microsoft Azure AI Foundry, Google Vertex AI, Amazon Bedrock and IBM watsonx among them — each bundling model access, retrieval, agent orchestration, evaluation and governance to varying degrees. [@azure-ai;@vertex-ai;@bedrock;@watsonx] These products encode substantial architectural knowledge, and any enterprise platform is likely to be built on one or more of them. Two properties limit their value as reference architectures. Their capability boundaries are drawn to suit the provider's commercial surface rather than the enterprise's architectural concerns, so capabilities that the enterprise must govern as one thing are split across services, and capabilities the enterprise treats as distinct are merged. And they are, by construction, not technology-neutral: an architecture expressed in one provider's services cannot be used to reason about a portfolio spanning several, which is the common enterprise condition.

## 2.3 MLOps and Model Lifecycle

MLOps addresses the lifecycle of machine learning models: data preparation, training, validation, deployment, monitoring, drift detection and versioning. Kreuzberger et al. provide a consolidated definition and architecture, [@kreuzberger] building on the recognition that machine learning systems accrue distinctive forms of technical debt. [@sculley] Tooling in this space, such as experiment tracking and pipeline orchestration systems, is mature and widely adopted. [@mlflow;@kubeflow] The limitation for present purposes is one of scope rather than quality: the unit of analysis is the model and its lifecycle. An enterprise AI platform must additionally provide retrieval over enterprise knowledge, agent execution, policy enforcement on the request path, a developer-facing programming model and a platform lifecycle of its own — none of which the model lifecycle addresses.

## 2.4 AI Engineering and Software Engineering for AI

A growing body of software engineering research examines how AI-enabled systems differ from conventional ones. Amershi et al. document the engineering practices required, [@amershi-se4ml] Nahar et al. examine collaboration and process challenges, [@nahar] Martínez-Fernández et al. survey the field, [@martinez-fernandez] and Ozkaya asks what is genuinely different about engineering AI-enabled systems. [@ozkaya] Bosch et al. set out a research agenda for engineering AI systems. [@bosch] Architectural treatments are emerging: Gorton et al. survey software architectures for AI systems and identify open challenges, [@gorton] Serban and Visser study architecture for machine learning empirically, [@serban] and Lu et al. offer a taxonomy of foundation-model-based systems through an architectural lens. [@lu-taxonomy] This work establishes that AI-enabled systems raise distinct architectural concerns. It does not yet consolidate those concerns into a reference architecture for the shared platform on which many such systems depend.

## 2.5 Platform Engineering and Internal Developer Platforms

Platform engineering supplies the organisational and architectural model this paper builds upon: a platform team providing reusable, self-service capabilities to stream-aligned product teams. [@skelton-pais] The CNCF platforms working group articulates platform-as-a-product framing and capability maturity, [@cncf-platforms] and evidence links platform capability to delivery performance. [@forsgren] Domain-driven design contributes the treatment of capability boundaries and ownership, [@evans-ddd] and established architecture practice contributes views, quality attributes and evaluation methods. [@bass;@iso42010;@clements-views;@kruchten;@kazman-atam] What this literature does not provide is the AI-specific capability set: retrieval over governed enterprise knowledge, agent execution with tool permissions, model routing across providers, evaluation as a continuous platform service, and policy enforcement on every inference request.

## 2.6 Gap

Taken together, the literature supplies the method for building reference architectures, the organisational model for platforms, the lifecycle for models, and mounting evidence that AI-enabled systems are architecturally distinctive. What is missing is a consolidation: a technology-neutral reference architecture for enterprise AI platforms, organised around capabilities that remain stable as implementation technologies change, specified in enough detail to guide design and assessment. Existing work is either technology-specific (vendor platforms), lifecycle-specific (MLOps), or general-purpose (platform engineering). This paper addresses that gap.

# 3 Research Method

The work follows a design science research method, which is appropriate because the objective is to construct and evaluate an artefact — here a reference architecture — rather than to test a hypothesis about an existing phenomenon. [@hevner;@peffers] The method proceeds through six activities, shown in Fig. 1.

::: {custom-style="Figure"}
![](media/figure0_method.png){width=4.8in height=1.55in}
:::

::: {custom-style="Caption"}
**Fig. 1.** Design science research process followed in this work. Each activity consumes the output of the previous one; evaluation feeds back into the capability model and reference architecture.
:::

**Problem identification.** The problem was characterised from two sources: the software engineering literature on AI-enabled systems (Section 2), and a practitioner reference corpus developed by the author over an extended period of enterprise architecture practice, covering architecture principles, capability modelling, retrieval patterns, agentic design patterns, evaluation, governance and security, architecture decision records and platform maturity.

**Requirements definition.** Requirements were derived by consolidating recurring concerns across those sources and stating each independently of technology. The derivation is traceable: each requirement in Section 4 records the concerns from which it is drawn.

**Capability model construction.** Capabilities were identified by grouping requirements according to the architectural concern they address, then consolidated into domains at a granularity that is coarse enough to remain stable and fine enough to assign ownership. Domain boundaries follow the principle that a capability domain should be independently substitutable, independently ownable and independently assessable.

**Reference architecture derivation.** The reference architecture arranges the capability domains into layers according to their dependency relationships, and records the architectural decisions that shape the arrangement.

**Demonstration.** The architecture is exercised against three representative enterprise scenarios chosen to span the principal enterprise AI workload types (Section 9). Representative scenarios are used rather than a single proprietary implementation so that the demonstration can be reproduced and inspected independently, following the guidance that reference architectures should be demonstrated across the class of systems they target rather than a single instance. [@angelov;@galster]

**Evaluation.** The architecture is evaluated against eight criteria (Section 10) using scenario-based analysis in the tradition of architecture evaluation methods, [@kazman-atam] supplemented by a comparative capability-coverage assessment of four commercial platforms, a documentary check of the architectural propositions against six external governance frameworks, capability models and reference architectures, and a technology-substitution experiment executed against a reference instantiation of five capability domains. Threats to validity are discussed in Section 11.

# 4 Enterprise AI Platform Requirements

Twelve requirements consolidate what enterprise AI platforms must provide. Each is stated in technology-neutral terms and is traceable to recurring practitioner and literature concerns.

**R1 — Multi-model support.** The platform must provide access to multiple foundation models from multiple providers, including self-hosted models, and permit substitution without changes to consuming applications. Direct integration between applications and providers is the most consequential enterprise AI anti-pattern, producing vendor lock-in and inconsistent controls. [@lu-taxonomy]

**R2 — Enterprise knowledge access.** The platform must provide retrieval over enterprise knowledge, spanning unstructured documents, structured records and relationships, with metadata filtering and citation of sources. [@lewis-rag;@edge-graphrag;@hogan]

**R3 — Agent execution.** The platform must support autonomous and semi-autonomous execution: planning, tool invocation, memory, reflection and multi-agent collaboration, within enforced limits. [@liu-agent-patterns;@yao-react;@wooldridge]

**R4 — Human accountability.** The platform must support configurable human approval for high-risk actions, and must represent the approving human as a participant in the workflow rather than as an interface concern. [@eu-ai-act;@nist-airmf]

**R5 — Policy enforcement on the request path.** Governance controls — authentication, authorisation, model approval, usage policy, output filtering — must be enforced on every request rather than assessed periodically. Governance that does not influence execution is advisory; governance enforced on the relevant execution path can constrain system behaviour.

**R6 — Security across AI-specific attack surfaces.** The platform must address prompt injection, data leakage, model abuse, tool misuse and indirect prompt attacks, in addition to conventional application security. [@nist-800-207]

**R7 — Continuous evaluation.** The platform must provide evaluation as a reusable service spanning offline and online assessment of correctness, groundedness, safety, cost and business outcomes, rather than application-specific scripts. [@amershi-se4ml]

**R8 — AI-specific observability.** The platform must capture prompts, retrieved evidence, model selection, token usage, tool execution, policy decisions and evaluation scores, in addition to conventional telemetry. Infrastructure metrics alone cannot answer which prompt failed or which documents were retrieved.

**R9 — Developer experience.** The platform must provide a consistent programming model — SDKs, APIs, templates, local development and testing utilities — such that product teams consume capabilities rather than reimplement them. [@skelton-pais;@forsgren]

**R10 — Cost transparency and control.** The platform must account for consumption at the level of requests, tenants and applications, and must support routing and quota decisions informed by cost.

**R11 — Platform lifecycle.** The platform must be independently versionable, releasable and evolvable, so that new capabilities can be adopted without coordinated changes across consuming applications. [@sculley]

**R12 — Auditability and traceability.** For any AI-assisted outcome, the platform must be able to reconstruct which participants contributed, on what evidence, under which policy, and with what human involvement. [@eu-ai-act;@mitchell-cards]

Requirements R1 to R3 concern execution, R4 to R7 concern assurance, R8 and R10 to R12 concern sustainment, and R9 concerns consumption. This grouping is the origin of the four concerns used in the capability model.

# 5 Enterprise AI Platform Capability Model

The capability model is the central contribution of this paper. It comprises ten capability domains grouped into four concerns, shown in Fig. 2.

::: {custom-style="Figure"}
![](media/figure1_capability_model.png){width=4.8in height=2.75in}
:::

::: {custom-style="Caption"}
**Fig. 2.** Enterprise AI platform capability model. Ten capability domains grouped by the concern they address: how teams consume the platform, how requests are executed, how the organisation gains confidence in results, and how the platform is sustained. End-user experience remains the responsibility of consuming applications; Platform Consumption describes how product and engineering teams consume shared platform capabilities.
:::

A capability domain is a coherent set of platform responsibilities that can be substituted, owned and assessed independently. The domains are deliberately named for what they provide rather than how they are built: *Model Services* rather than a named model gateway product, *Knowledge Services* rather than a vector database. Table 1 illustrates the distinction that motivates the model.

::: {custom-style="Caption"}
**Table 1.** Technologies are implementation choices; capabilities are architectural commitments. The right-hand column has remained stable while the left-hand column has changed repeatedly.
:::

| Technology (illustrative) | Capability |
|:--------------------------|:-------------------------|
| Commercial model APIs | Model inference |
| Self-hosted model servers | Model hosting |
| Graph databases | Graph knowledge retrieval |
| Vector indexes | Vector retrieval |
| Agent frameworks | Agent orchestration |
| Policy engines | Policy enforcement |
| Tracing systems | AI observability |

Each domain is specified below by purpose, responsibilities, interfaces and dependencies. Table 2 summarises the specification.

## 5.1 Developer Experience

**Purpose.** To make platform capabilities consumable by product teams with minimal friction, so that reuse is the low-friction option.

**Responsibilities.** SDKs and client libraries; APIs; project templates and scaffolding; documentation and examples; command-line tooling; testing utilities; local development against platform capabilities.

**Interfaces.** Exposes a stable programming model to applications; consumes every other capability domain on their behalf.

**Dependencies.** All execution domains; evaluation for quality feedback surfaced to developers.

**Design principle.** Developers should rarely interact with model providers directly. Where the SDK is harder to use than the underlying provider API, teams will bypass the platform and its governance with it.

## 5.2 AI Runtime

**Purpose.** To coordinate the execution of AI workloads, acting as the operational engine through which requests are fulfilled.

**Responsibilities.** Prompt execution; context assembly; workflow orchestration; agent execution; memory management; tool invocation; retry and fallback logic; human approval steps.

**Interfaces.** Consumes model, knowledge and agent services; exposes execution to the developer experience layer; submits every request to policy evaluation.

**Dependencies.** Model Services, Knowledge Services, Agent Services, Governance, Security.

**Design principle.** The runtime must remain independent of any individual model provider or orchestration framework. It is the common coordination point for request-path policy enforcement, while individual controls may be enforced by the capability or infrastructure location with the required context and authority.

## 5.3 Model Services

**Purpose.** To abstract access to foundation models so that applications consume inference as a governed platform service.

**Responsibilities.** Model registry; provider abstraction; routing; version management; fallback; rate limiting; token accounting; cost optimisation; usage monitoring.

**Interfaces.** Exposes provider-neutral inference to the runtime; consumes provider APIs and self-hosted endpoints; emits consumption events to Operations.

**Dependencies.** Security for credential handling; Governance for model approval; Operations for cost and capacity signals.

**Design principle.** Model substitution should remain a configuration decision within this domain rather than a change in consuming applications. This domain is where R1 is discharged.

## 5.4 Knowledge Services

**Purpose.** To provide governed access to enterprise knowledge as a reusable capability rather than a per-application pipeline.

**Responsibilities.** Document management; chunking; embedding; metadata management; vector retrieval; graph retrieval; hybrid retrieval; citation; knowledge freshness; knowledge versioning.

**Interfaces.** Exposes retrieval to the runtime with permission filtering applied; consumes enterprise content sources and index infrastructure.

**Dependencies.** Security for permission-aware retrieval; Governance for data classification; Evaluation for retrieval quality.

**Design principle.** Retrieval must respect enterprise permissions at query time rather than filtering results afterwards, and must return citations sufficient to reconstruct the evidence for an answer. Retrieval without governance is the mechanism by which platforms leak sensitive information.

## 5.5 Agent Services

**Purpose.** To support autonomous and semi-autonomous execution within enforced enterprise limits.

**Responsibilities.** Planning and task decomposition; tool registry and tool permissions; agent registry; agent memory; reflection; multi-agent collaboration; human approval integration; agent monitoring.

**Interfaces.** Exposes agent execution to the runtime; consumes model and knowledge services; registers tools with declared permissions.

**Dependencies.** Security for tool permissions; Governance for approval of autonomous actions; Evaluation for trajectory assessment.

**Design principle.** Agent autonomy is bounded by declared tool permissions and execution limits. An agent with unlimited tool access is not an architecture but an unbounded liability.

## 5.6 Governance

**Purpose.** To ensure that AI use remains within enterprise policy, and that this is demonstrable after the fact.

**Responsibilities.** AI policy definition and evaluation; model, prompt and agent approval; risk classification; usage policy; audit; compliance reporting.

**Interfaces.** Exposes policy decisions to the runtime on the request path; consumes risk classification and enterprise policy; writes to an immutable audit record.

**Dependencies.** Security for identity; Operations for the telemetry that audit relies on.

**Design principle.** Governance must operate independently of application logic and must sit on the request path. This domain discharges R5 and, with Operations, R12.

## 5.7 Security

**Purpose.** To protect AI workloads across both conventional and AI-specific attack surfaces.

**Responsibilities.** Authentication and identity federation; authorisation; secret management; data classification; prompt injection protection; data loss prevention; encryption; tool permissions.

**Interfaces.** Exposes identity and authorisation decisions to all domains; consumes enterprise identity providers.

**Dependencies.** Enterprise identity infrastructure; Governance for policy.

**Design principle.** Security controls belong in platform services, not in application code. Where each product team implements its own controls, the enterprise inherits the weakest implementation.

## 5.8 Evaluation

**Purpose.** To make AI quality measurable and continuously monitored as a platform service.

**Responsibilities.** Offline evaluation; online evaluation; groundedness and faithfulness assessment; hallucination detection; relevance; safety; cost and latency assessment; business outcome measurement; regression testing.

**Interfaces.** Consumes execution traces from Operations; exposes quality signals to Developer Experience and Governance.

**Dependencies.** Operations for telemetry; Knowledge Services for retrieval assessment.

**Design principle.** Evaluation is continuous rather than a release gate, and spans the lifecycle rather than the model alone. This domain discharges R7 and supplies the evidence Governance requires.

## 5.9 Operations

**Purpose.** To make platform behaviour observable and operable at enterprise scale.

**Responsibilities.** Distributed tracing; centralised logging; metrics; health monitoring; alerting; performance analytics; cost monitoring; capacity planning; usage analytics; incident management.

**Interfaces.** Consumes telemetry from all domains; exposes traces and metrics to Evaluation, Governance and platform teams.

**Dependencies.** Infrastructure; all execution domains as telemetry sources.

**Design principle.** AI observability must capture prompts, retrieved evidence, model selection, tool execution, policy decisions and evaluation scores. Conventional infrastructure telemetry cannot answer the questions AI incidents raise. This domain discharges R8.

## 5.10 Platform Management

**Purpose.** To sustain the platform itself as a product with its own lifecycle.

**Responsibilities.** Tenant management; environment management; configuration; feature flags; version and release management; service catalogue; platform documentation; platform metrics; roadmap.

**Interfaces.** Exposes catalogue and configuration to consuming teams; consumes platform telemetry.

**Dependencies.** Operations; Governance for change approval.

**Design principle.** The platform must evolve independently of the applications built on it. This domain discharges R11 and is the one most often omitted, with the result that platforms cannot be upgraded without coordinated application change.

::: {custom-style="Caption"}
**Table 2.** Capability domains, the concern each addresses, and the requirements each principally discharges.
:::

| Concern | Capability domain | Principal responsibilities | Requirements |
|:----------|:------------------|:----------------------------------------|:--------|
| Platform Consumption | Developer Experience | SDKs, APIs, templates, local development, testing | R9 |
| Execution | AI Runtime | Prompt execution, orchestration, context, memory, approval steps | R3, R4 |
| Execution | Model Services | Registry, provider abstraction, routing, fallback, accounting | R1, R10 |
| Execution | Knowledge Services | Ingestion, indexing, vector and graph retrieval, citation | R2 |
| Execution | Agent Services | Planning, tools, agent memory, reflection, collaboration | R3 |
| Assurance | Governance | Policy, approval, risk classification, audit, compliance | R5, R12 |
| Assurance | Security | Identity, authorisation, secrets, data protection, tool permissions | R6 |
| Assurance | Evaluation | Offline and online evaluation, groundedness, safety, outcomes | R7 |
| Sustainment | Operations | Tracing, logging, metrics, alerting, cost and capacity | R8, R10 |
| Sustainment | Platform Management | Tenancy, configuration, release, catalogue, platform lifecycle | R11 |

# 6 Capability-Based Reference Architecture

The reference architecture arranges the capability domains into layers according to their dependency relationships (Fig. 3). The arrangement expresses dependency, not a strict call sequence: assurance capabilities are consumed by every layer above them rather than invoked once in order.

::: {custom-style="Figure"}
![](media/figure2_reference_architecture.png){width=4.8in height=3.35in}
:::

::: {custom-style="Caption"}
**Fig. 3.** Capability-based reference architecture. Developer Experience supports build-time platform consumption; enterprise applications execute through the AI Runtime and the execution capabilities it coordinates; Assurance spans execution; Sustainment operates and evolves the shared platform. The arrangement expresses dependency, not a call sequence.
:::

Four architectural decisions shape the arrangement, stated here in the form of decision, rationale and consequence.

**D1 — Applications consume capabilities; they do not implement them.** *Rationale:* every capability implemented in an application is implemented once per application, with divergent quality and governance. *Consequence:* the developer experience domain becomes critical, because a platform that is harder to use than the raw provider API will be bypassed.

**D2 — The runtime is the common coordination point for request-path policy enforcement.**
*Rationale:* central coordination enables consistent policy decisions across AI execution, while individual controls may be enforced by the capability or infrastructure location with the required context and authority.
*Consequence:* the runtime must remain technology-neutral so that policy coordination is not coupled to a particular framework's lifecycle.

**D3 — Assurance capabilities span rather than sit beneath execution.** *Rationale:* governance, security and evaluation are cross-cutting concerns whose placement as a layer beneath execution would suggest they are invoked after it. *Consequence:* the architecture must specify where in the request path each control is applied, which Section 7 addresses.

**D4 — The platform is versioned independently of its consumers.** *Rationale:* an enterprise platform serving many applications cannot require coordinated change. *Consequence:* capability interfaces become contracts with compatibility obligations, and platform management becomes a first-class domain rather than an operational afterthought.

The layering places infrastructure at the base as an implementation concern. This is deliberate: which compute, storage, index and identity technologies realise the platform is precisely the class of decision the architecture is designed to leave open.

# 7 Capability Interactions

A layered diagram shows dependency but not behaviour. Fig. 4 shows how capabilities collaborate to fulfil a request, including the feedback paths that a request-response view omits.

::: {custom-style="Figure"}
![](media/figure3_interactions.png){width=4.8in height=2.6in}
:::

::: {custom-style="Caption"}
**Fig. 4.** Capability interaction model. Solid edges show runtime invocation; the dotted edge shows build-time integration, by which product teams build applications rather than route requests through the developer experience domain; dashed edges show control decisions and feedback.
:::

On the request path, a request enters from a consuming application and is admitted by Security, which establishes identity and authorisation. Governance evaluates applicable policy, including risk classification and model approval, before execution proceeds. The runtime assembles context, invoking Knowledge Services with the caller's permissions applied at query time, and Model Services to obtain inference from an approved model. Where the workload is agentic, Agent Services plan and invoke tools within declared permissions, and the runtime interposes human approval where policy requires it. Output passes through governance filtering before returning to the caller. Every step emits telemetry to Operations.

Three feedback paths complete the model, and they are the reason a purely layered view is insufficient.

**Governance to runtime.** Policy decisions are not only gates; they configure execution. A risk classification may restrict which models are permitted, require human approval, or narrow retrieval scope for a given request class.

**Evaluation to developer experience.** Evaluation results are of little use if they reach only a platform dashboard. Returned to developers as quality signals against their own applications, they close the loop between platform measurement and application improvement.

**Operations to model services.** Cost and capacity are architectural inputs, not merely reporting outputs. Routing decisions informed by observed cost and latency are the mechanism through which R10 is discharged at runtime rather than in a monthly review.

# 8 Enterprise Operating Model

An architecture of shared capabilities implies an organisational model, since capabilities that nobody owns are not maintained. Fig. 5 shows a federated model in which a platform team provides capabilities consumed by product teams. [@skelton-pais;@evans-ddd]

::: {custom-style="Figure"}
![](media/figure4_operating_model.png){width=4.8in height=2.35in}
:::

::: {custom-style="Caption"}
**Fig. 5.** Federated enterprise operating model. The platform team owns capabilities as products; product teams own business outcomes; governance ownership is separate from both, so that the function assuring compliance is not the function delivering against a deadline.
:::

**Platform ownership.** The platform team owns the capability domains, operates them as products with published interfaces and compatibility obligations, defines engineering standards, and maintains the service catalogue. Its measure of success is adoption and the delivery performance of consuming teams, not the volume of features shipped.

**Product ownership.** Product teams own business applications, domain prompts, business workflows and outcome measures. They consume capabilities rather than reimplement them, and their escalation path when a capability is inadequate is a platform request rather than a local workaround.

**Capability ownership.** Each capability domain has a named owner accountable for its interface, roadmap and operational health. This is the organisational counterpart of the architectural decision that domains be independently substitutable: a domain without an owner cannot be substituted safely.

**Governance ownership.** Governance capabilities are owned separately from delivery, so that policy definition and approval do not report to the function accountable for shipping. This separation is what makes the audit record credible.

# 9 Reference Scenarios

The architecture is demonstrated against three scenarios chosen to span the principal enterprise AI workload types: retrieval-centred, agentic with human accountability, and developer-facing. Representative scenarios are used in preference to a proprietary implementation so that the demonstration can be inspected and reproduced. Table 3 summarises capability coverage.

## 9.1 Scenario 1 — Enterprise Knowledge Assistant

An employee asks a question spanning policy documents, prior decisions and structured records. The assistant must answer using only sources the employee is entitled to see, cite them, and decline where evidence is insufficient.

Developer Experience supplies the application scaffold and the retrieval client. The runtime assembles context and calls Knowledge Services, which executes hybrid retrieval — vector search for semantic similarity and graph retrieval for relationships between entities — with the employee's permissions applied at query time and citations returned with results. [@lewis-rag;@edge-graphrag] Model Services routes to an approved model. Governance classifies the request and records the sources consulted; Evaluation assesses groundedness and retrieval precision continuously in production. The scenario exercises seven of the ten domains and stresses Knowledge Services and Evaluation in particular.

The architecturally interesting property is that permission-aware retrieval is a platform capability rather than an application concern. Were each assistant to implement its own filtering, the enterprise would inherit the weakest implementation, and the auditability required by R12 would be unachievable.

## 9.2 Scenario 2 — Enterprise Agentic Workflow with Human Approval

A supplier invoice exception requires investigation: gathering evidence from several systems, proposing a resolution, and obtaining human approval before any financial commitment.

Agent Services plans the investigation and invokes tools drawn from a registry with declared permissions; the runtime enforces execution limits and interposes an approval step, since the action is classified as high-risk. [@eu-ai-act] The approver is represented in the workflow as a participant with authority, receiving the agent's proposal together with the evidence and confidence supporting it, rather than being presented with a recommendation to accept. Governance records the classification, the approval and the identity of the approver. Evaluation assesses trajectory quality and the rate at which approvers override proposals — a signal that distinguishes an agent that is useful from one that is merely active.

This scenario exercises all ten domains and stresses Agent Services, Governance and Security. It also illustrates why human approval belongs in the runtime rather than in application code: an approval step implemented per application cannot be governed uniformly or evidenced consistently.

## 9.3 Scenario 3 — AI-Assisted Software Engineering

An engineering organisation adopts AI assistance for code review, where suggestions must respect internal standards, must not leak proprietary code to unapproved providers, and must be measurable in their effect on delivery.

Developer Experience provides the integration; Model Services routes to models approved for source code, which may be self-hosted for confidentiality; Knowledge Services retrieves internal standards and prior review decisions; Security enforces data classification so that restricted repositories reach only approved endpoints. Evaluation measures suggestion acceptance and defect escape rates rather than model-level metrics alone, connecting platform measurement to delivery outcomes. [@forsgren]

The scenario is included because it stresses the domains that retrieval-centred scenarios exercise least — Model Services routing under data classification constraints, and Evaluation against business rather than model metrics — and because it demonstrates that the architecture applies to internal engineering workloads and not only to customer-facing assistants.

::: {custom-style="Caption"}
**Table 3.** Capability coverage across the three reference scenarios. ● principal, ○ supporting, – not exercised.
:::

| Capability domain | S1 Knowledge assistant | S2 Agentic workflow | S3 AI-assisted engineering |
|:--------------------|:----:|:----:|:----:|
| Developer Experience | ○ | ○ | ● |
| AI Runtime | ● | ● | ● |
| Model Services | ○ | ○ | ● |
| Knowledge Services | ● | ○ | ● |
| Agent Services | – | ● | ○ |
| Governance | ● | ● | ○ |
| Security | ● | ● | ● |
| Evaluation | ● | ● | ● |
| Operations | ○ | ○ | ○ |
| Platform Management | ○ | ○ | ○ |

# 10 Evaluation

The architecture is evaluated against eight criteria derived from the requirements and from established architecture evaluation practice. [@kazman-atam;@bass] Seven criteria are assessed analytically and through the scenarios; E2 is additionally tested experimentally, by substituting a technology inside a reference instantiation of the architecture (Section 10.3). Empirical evaluation through instantiation in an operating enterprise remains future work, and Section 11 states this limitation plainly.

**E1 — Capability completeness.** Every requirement in Section 4 maps to at least one capability domain, and every domain discharges at least one requirement (Table 2). No requirement is left without an architectural home, and no domain exists without a requirement justifying it. The three scenarios collectively exercise all ten domains.

**E2 — Technology independence.** No capability domain is defined by reference to a product, provider or framework. The architecture can be instantiated with commercial model APIs or self-hosted models, with vector or graph retrieval or both, and without being defined in terms of a particular orchestration framework, leaving the capability structure unchanged. The test applied is substitution: at least two materially different realisations exist for each domain, and substituting one for another should change no other domain's interface. Section 10.3 reports that test executed against a reference instantiation rather than argued analytically.

**E3 — Extensibility.** New capabilities can be added within a domain without restructuring the architecture — for example, adding a retrieval strategy within Knowledge Services, or an evaluation dimension within Evaluation. Adding an entirely new domain remains possible but should be rare; the four-concern grouping provides the criterion for where a new domain would belong.

**E4 — Reusability.** Capabilities are consumed by many applications, and the scenarios show how three applications can draw on overlapping domains without application-specific duplication of those platform responsibilities. Reuse is architecturally enforced by D1 rather than left to team discretion.

**E5 — Governance support.** Governance is on the request path (D2, Section 7), owned separately from delivery (Section 8), and supported by an audit record assembled from Operations telemetry. The architecture supports the record-keeping, transparency and human oversight obligations that regulated settings impose. [@eu-ai-act;@nist-airmf]

**E6 — Security support.** Security spans identity, authorisation, secrets, data classification and AI-specific surfaces including prompt injection and tool misuse, applied uniformly through platform services rather than per application. [@nist-800-207]

**E7 — Operational support.** Operations captures AI-specific telemetry sufficient to answer post-incident questions that infrastructure metrics cannot, and supplies the evidence on which both Evaluation and Governance depend.

**E8 — Developer experience.** The architecture treats low-friction platform consumption as a first-class obligation through Developer Experience and D1, rather than an aspiration. The associated risk — that a poorly executed developer experience causes teams to bypass the platform — is recorded in Section 11.

**Falsification conditions.** Evidence that independently developed systems can be mapped onto a proposed decomposition is weak on its own, since a sufficiently abstract decomposition accommodates anything. Three conditions under which this architecture would have been shown wrong are therefore stated before the results are reported. *Completeness failure* would occur if independently developed platforms repeatedly required a responsibility that could not be placed in any of the ten domains without redefining that domain. *Boundary failure* would occur if independent architectures repeatedly divided responsibilities in ways that contradict the proposed boundaries for architectural reasons rather than commercial packaging. *Technology-independence failure* would occur if substituting a materially different realisation of one capability required changes outside its own domain. The first two conditions are tested in Sections 10.1 and 10.2 against third-party evidence, and the third in Section 10.3 against a reference instantiation of the architecture, under a failure criterion and an interface inventory both fixed before the substitution was performed; each result states whether the condition it tests was met.

## 10.1 Comparative Capability Coverage

Table 4 assesses four commercial enterprise AI platforms against the ten capability domains. The assessment is of architectural coverage from published documentation, not of product quality, and is necessarily a snapshot of rapidly moving offerings. [@azure-ai;@vertex-ai;@bedrock;@watsonx]

::: {custom-style="Caption"}
**Table 4.** Indicative capability coverage of four commercial enterprise AI platforms, assessed from published documentation. ● substantial, ◐ partial, ○ limited. The assessment is a snapshot and concerns architectural coverage, not product quality.
:::

| Capability domain | Platform A | Platform B | Platform C | Platform D |
|:--------------------|:----:|:----:|:----:|:----:|
| Developer Experience | ● | ● | ● | ◐ |
| AI Runtime | ● | ● | ◐ | ◐ |
| Model Services | ● | ● | ● | ◐ |
| Knowledge Services | ● | ● | ◐ | ● |
| Agent Services | ◐ | ◐ | ◐ | ◐ |
| Governance | ◐ | ◐ | ◐ | ● |
| Security | ● | ● | ● | ● |
| Evaluation | ◐ | ◐ | ○ | ◐ |
| Operations | ● | ● | ● | ◐ |
| Platform Management | ○ | ○ | ○ | ○ |

Two observations follow. First, coverage is strongest in the execution and security domains and weakest in evaluation and platform management — the domains that concern whether the platform is producing acceptable results and whether it can evolve. Second, and more consequentially for architecture, coverage is provider-specific: each platform's capability boundaries follow its commercial surface, so an enterprise operating across more than one provider cannot use any single vendor architecture to reason about its estate. This is the practical argument for a technology-neutral capability model: it provides the common frame in which multi-provider portfolios can be described, assessed and governed. Against the falsification conditions, no completeness failure occurred: every documented first-party capability was placed in a domain without redefining it. No boundary failure occurred either, since the boundary differences observed follow each provider's commercial surface rather than an architectural disagreement with the proposed domains.

## 10.2 Documentary Triangulation

The traceability and the platform comparison test the architecture against material the author selected: the requirements of Section 4 and four commercial products. A third check triangulates the propositions on which the architecture rests against sources outside this work. This is triangulation rather than independent validation: the governance family also informed the requirements of Section 4 — R4, R5, R6, R7, R8 and R12 cite these sources — so where those sources corroborate a proposition they partly restate an input to it. The structural family, which no requirement cites, therefore carries the weight of the check, and the commercial comparison of Section 10.1 remains the external evidence. Six propositions were extracted from the architecture — capability-based organisation (P1), technology independence (P2), explicit responsibility boundaries and consumable interfaces (P3), assurance applied on the execution path (P4), feedback relationships as architectural elements (P5), and capability ownership and lifecycle independent of consumers (P6) — and assessed against six sources drawn from two families. The first family constrains what a platform must do: the NIST AI Risk Management Framework with its Generative AI Profile, the EU AI Act, and ISO/IEC 42001. [@nist-airmf;@nist-genai-profile;@eu-ai-act;@iso42001] The second proposes how it should be structured: IBM's Generative AI Capability Model, the Enterprise AI Operating Framework, and the reference architectures of Lu et al. [@ibm-genai-capability;@eaiof;@lu-taxonomy;@lu-fm-systems-ra;@lu-agent-ra] A proposition is rated corroborated (●) where a source states or operationalises it, partial (◐) where a source supports part of it or states it for a narrower unit of analysis than the shared platform, and not addressed (○) where the source is organised on a basis that does not engage it. The rubric was fixed before assessment, and the 36 ratings, each with its supporting text and locator, are recorded in the accompanying research artifact.

::: {custom-style="Caption"}
**Table 5.** Documentary triangulation of six architectural propositions against six sources outside this work. The governance family also informed the requirements of Section 4; the structural family did not (Section 10.2). ● corroborated, ◐ partial, ○ not addressed. P1 capability-based organisation; P2 technology independence; P3 explicit boundaries and interfaces; P4 execution-path assurance; P5 feedback relationships; P6 ownership and lifecycle.
:::

| Source | P1 | P2 | P3 | P4 | P5 | P6 |
|:--------------------|:----:|:----:|:----:|:----:|:----:|:----:|
| NIST AI RMF and GenAI Profile | ○ | ● | ◐ | ◐ | ● | ● |
| EU AI Act | ○ | ● | ◐ | ● | ● | ● |
| ISO/IEC 42001 | ◐ | ● | ◐ | ○ | ● | ● |
| IBM GenAI Capability Model | ● | ◐ | ○ | ● | ◐ | ◐ |
| Enterprise AI Operating Framework | ● | ● | ● | ● | ◐ | ● |
| Lu et al. reference architectures | ◐ | ◐ | ● | ● | ◐ | ○ |

The result is not uniformly favourable, and three findings follow. First, the propositions this paper does not claim as novel are the best corroborated: technology independence and capability ownership and lifecycle are each supported by both families. Second, execution-path assurance is widely corroborated as an obligation but not as an architectural placement. The EU AI Act requires that a high-risk system be capable of being overseen and interrupted during the period in which it is in use; the capability sources apply controls at a model gateway, at input and output boundaries, and at agent action points respectively. Each places controls on the execution path, and each places them somewhere different. This corroborates the consequence stated in D3 — that an architecture must specify where in the request path each control is applied — and it is the reason D2 is stated as coordination rather than as a single point of application. Third, feedback is required as process by all three governance sources and represented as architecture by none of the three capability sources, each of which documents at most a single loop. The three runtime feedback relationships in Section 7 are therefore neither contradicted nor supplied by any independent source.

Two findings qualify the contribution rather than support it. The capability characteristics stated by the Enterprise AI Operating Framework — reusability, governance as a unit, and versioned evolution behind a stable interface — closely parallel the boundary criteria of independent substitutability, ownership and assessment used here, so those criteria are corroborated rather than introduced by this work; what remains distinctive is the traceable derivation from requirements to boundaries, which no source publishes. And only the two sources outside peer review organise an enterprise AI platform by capability at all, so capability-based organisation at this altitude is corroborated thinly. The check is purposive rather than systematic and was performed by a single rater; Section 11 records both. Against the falsification conditions, the documentary check produced no repeated boundary contradiction: where the capability sources address the proposed domains they align with them, and the one substantive divergence is of organising basis rather than of boundary placement — IBM groups assurance by the asset being protected, into application, model and data security, where this architecture groups it by concern, into governance, security and evaluation. That is a genuine alternative decomposition, and a single instance rather than a repeated one.

## 10.3 Technology Substitution Against a Reference Instantiation

The architecture has been instantiated through a set of reference implementations spanning five capability domains — Developer Experience, AI Runtime, Model Services, Security and Governance, and Evaluation — each realizing the responsibilities and interfaces specified for it in Sections 5 and 6. Model Services is realized as a gateway reaching seven commercial and self-hosted model providers through one provider-neutral service-provider interface. The instantiation makes the technology-independence condition testable rather than merely arguable: if a capability boundary does not contain technology-specific change, replacing the realization behind it should force an interface change in a domain that consumes it.

**Design.** The Model Services realization — hosted commercial models, reached over a vendor chat-completions protocol under API-key authentication — was replaced with a self-hosted realization using a different wire protocol, a different deployment topology and no credential, while the four neighboring domains were held fixed. What would count as a failure, and what would be permitted as within-domain change, was fixed beforehand, together with a SHA-256 inventory of the interface surface of each neighboring domain and of Model Services' own outward contract, across 111 files. The artifact records both, and their digests establish that the criterion preceded the result.

**Result: the failure condition was not met.** All five interface surfaces were byte-identical after the substitution, no file behind the four neighboring surfaces was modified, and the two neighboring test suites that exist passed unchanged (94 and 596 tests). The complete change footprint was one configuration file inside Model Services. One capability difference was exposed — a request for embeddings from a realization that declares none — and was refused at admission through the existing capability declaration and an existing error type, so no new error type crossed a boundary and no consuming domain required a special case. The substitution also surfaced one within-domain consequence, caught by that domain's own invariant: a self-hosted realization has no per-token vendor price, and the cost catalogue distinguishes an unpriced model from a free one, which was resolved by declaring zero-cost routes inside Model Services.

**What this establishes.** The result supports, but does not establish generally, the claim that the capability boundaries proposed here contain technology-specific change. It is one substitution in one domain of a property E2 asserts of all ten, it does not speak to substitutions other than this pair, and the reference implementations were developed by the author using the proposed boundaries, so a favorable outcome is in part a statement about how that instantiation was written. It is therefore an implementation-based falsification test of an architectural prediction rather than independent validation, and weaker evidence than the commercial and documentary assessments, which rest on third-party evidence. Two distinctions bound what is being claimed. Unlike propagation-cost metrics, which estimate potential change propagation from static dependency structure, [@maccormack] this test measures the observed interface-change footprint of one specific heterogeneous realization change. And where the closest contemporary work substitutes the execution substrate beneath a fixed workflow definition and reports output equivalence across substrates, [@gopinath-substrate] the unit here is a capability boundary rather than an execution substrate, and the measured outcome is interface change propagating into neighbouring domains rather than consistency of output. Two deviations from the protocol are recorded in the artifact rather than absorbed: the commercial realization was exercised through its contract tests rather than a live call, and the end-to-end path was verified at the Model Services contract rather than through the Developer Experience surface, because clearing a provisioning gap in the runtime's standalone configuration would have placed a file in the very footprint the experiment measures.

# 11 Discussion

## 11.1 Strengths

The principal strength of the capability-based approach is stability. Over the period in which the source material for this work was developed, the technologies in Table 1 changed repeatedly — models, frameworks and retrieval approaches were adopted and superseded — while the capability domains did not. An architecture expressed in capabilities therefore accumulates knowledge rather than discarding it at each technology transition. A second strength is assessability: because domains are independently ownable and substitutable, they can be assessed individually, which supports capability assessment, vendor evaluation and roadmap planning on a consistent basis. A third is corroboration from outside the work: the commercial comparison and the documentary check in Section 10 test the capability set and the propositions behind it against material the author did not select for that purpose.

## 11.2 Limitations and Threats to Validity

Five limitations should be stated plainly.

**Self-instantiation rather than independent empirical evaluation.** The architecture has been instantiated and Section 10.3 reports an experiment against that instantiation, but the reference implementations were developed by the author using the proposed capability boundaries and therefore do not constitute independent validation of them. No evaluation reported here is instantiation in an operating enterprise with measured adoption, reuse or delivery outcomes, and that remains the most significant limitation, which bounds the claims made: the evaluation establishes internal consistency, capability coverage and one bounded containment result, not effectiveness in practice.

**Single-author derivation.** The requirements and capability boundaries derive from one practitioner corpus and the literature. Different practitioners might draw domain boundaries differently — the placement of memory between the runtime and agent services, or of cost between model services and operations, are genuine judgement calls rather than derived necessities. Whether the boundaries generalise across organisations is therefore not established here; that would require independent expert review across multiple organisations, which is not part of this evaluation and remains future research.

**Snapshot comparison.** The comparative assessment in Table 4 reflects published documentation at one point in time for products that change quarterly. It should be read as motivating the need for a neutral frame, not as a durable evaluation of any product.

**Purposive documentary check.** The six sources in Table 5 were selected against stated criteria rather than sampled, so the counts carry no claim of coverage. The propositions were extracted from the architecture after it was built, which means the check can corroborate them but cannot show that a different decomposition would fail the same test; technology independence and lifecycle ownership in particular would be corroborated for most well-formed platform architectures. All 36 cells were rated by the author, who also derived the propositions, and two of the six sources are outside peer review. The per-cell evidence is retained so that the ratings can be inspected and disputed.

**Granularity risk.** Reference architectures fail when they are too abstract to guide design or too concrete to survive change. [@angelov] Ten domains at this granularity is a judgement about that trade-off. A finer decomposition would guide design more directly but would couple the architecture more tightly to current practice.

## 11.3 Comparison with Existing Approaches

Existing approaches either identify capabilities or prescribe controls. What this work adds is a traceable method: shared-platform boundaries derived from stated requirements against stated criteria, and then used as a provider-independent frame for architecture, ownership and comparison. Relative to vendor platform architectures, the contribution is neutrality: the capability model can describe a portfolio spanning several providers, which no single vendor architecture can. Relative to MLOps reference architectures, [@kreuzberger] the contribution is scope: model lifecycle is one concern within Model Services and Evaluation, whereas retrieval, agent execution, request-path governance and platform lifecycle lie outside MLOps entirely. Relative to platform engineering, [@skelton-pais;@cncf-platforms] the contribution is specificity: this work supplies the AI-specific capability set that general platform models do not enumerate.

## 11.4 Future Work

Three directions follow. The first is empirical: instantiating the architecture in one or more enterprises and measuring adoption, reuse and delivery outcomes against the criteria in Section 10. The second is a maturity model that describes how capability domains typically develop, allowing organisations to place themselves and plan increments rather than attempting the full architecture at once. The third connects this work to the wider research programme of which it forms part: the capability domains identified here are the platform substrate on which reasoning distributed across models, knowledge systems, policy engines and human participants is executed, and the architectural representation of that distributed reasoning remains an open question. [@gorton;@lu-taxonomy]

# 12 Conclusion

Enterprise AI platforms are currently architected around technologies that change faster than the enterprises depending on them. This paper has argued that they should instead be architected around capabilities, and has provided the artefacts required to do so: twelve technology-neutral requirements, a capability model of ten domains grouped into consumption, execution, assurance and sustainment concerns, a layered reference architecture with its shaping decisions, an interaction model that makes the request path and its feedback loops explicit, and a federated operating model assigning ownership. The architecture has been demonstrated across three representative enterprise scenarios and evaluated against eight criteria, including a comparative assessment showing that commercial platforms cover execution and security well, evaluation and platform management poorly, and none neutrally, together with documentary corroboration against six external governance frameworks, capability models and reference architectures, and a technology substitution executed against a reference instantiation in which replacing the model-serving realisation changed no interface outside its own capability domain.

The finding that matters is the one that motivated the work. Technologies are implementation choices and will continue to change; capabilities are architectural commitments and have remained stable. An enterprise that organises its AI platform around the former must redraw its architecture with each transition. An enterprise that organises around the latter can adopt new models, retrieval approaches and orchestration frameworks as configuration decisions within capability domains whose boundaries, owners and interfaces remain intact. That is the durable value of a capability-based reference architecture, and it is available to any organisation prepared to describe its platform in terms of what it provides rather than what it is built from.

**Disclosure of Interests.** The author has no competing interests to declare that are relevant to the content of this article.

**Acknowledgment.** OpenAI ChatGPT and Anthropic Claude were used during preparation of this manuscript to assist with drafting and revising portions of the text and with consistency review of the manuscript and supporting artifact. AI-assisted outputs were reviewed, revised, and verified by the researcher. The research design, architectural decisions, evidence assessment, analysis, citations, and final claims remain the responsibility of the researcher.

# References

<!--REFERENCES-->
