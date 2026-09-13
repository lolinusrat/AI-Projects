::: {custom-style="PaperTitle"}
A Capability-Based Reference Architecture for Enterprise AI Platforms
:::

::: {custom-style="PaperAuthor"}
Nusrat Loli
:::

::: {custom-style="PaperAffiliation"}
Independent Researcher, Dallas, USA
:::

::: {custom-style="PaperEmail"}
ORCID: 0009-0007-2942-8261
:::

::: {custom-style="Abstract"}
***Abstract*—** Enterprise organizations are moving from isolated artificial intelligence experiments to platforms that must support many AI-enabled applications across multiple business domains. Many architectures guiding that transition are technology-centric, expressed in terms of specific model providers, orchestration frameworks, vector stores and vendor services, all of which change far faster than the enterprise systems depending on them. The result is architectural churn, duplicated engineering effort and governance that is retrofitted rather than designed. This paper proposes a technology-neutral reference architecture for enterprise AI platforms organized around reusable architectural capabilities rather than implementation technologies. Following a design science method, twelve platform requirements are derived from practice and the literature, and a capability model of ten domains grouped into consumption, execution, assurance and sustainment concerns is developed, with each domain specified by purpose, responsibilities, interfaces and dependencies. From the capability model follow a layered reference architecture, a capability interaction model that makes the request path and its feedback loops explicit, and a federated operating model assigning ownership. The architecture is demonstrated through three representative enterprise scenarios — a knowledge assistant, an agentic workflow with human approval, and AI-assisted software engineering — and evaluated against eight criteria including requirements coverage, technology independence, extensibility and governance support. The evaluation combines a comparative assessment against four commercial enterprise AI platforms, documentary triangulation against six external governance frameworks, capability models and reference architectures, and a technology-substitution experiment against a reference instantiation. In that experiment, replacing the model-serving realization changed no interface outside its own capability domain. Capability-oriented practitioner frameworks also argue that capabilities outlast the technologies realizing them; the contribution here is not capability-based organization itself but the derivation and evaluation of the decomposition: explicit boundary criteria, traceability from requirements to domains, assurance placed on the execution path, a reproducible comparison against commercial platforms, and the operationalization of a capability boundary as a falsifiable architectural property.
:::

::: {custom-style="Abstract"}
***Index Terms*—** Enterprise AI platform, Reference architecture, Capability model, Software architecture, Platform engineering, AI governance, Design science.
:::

# 1 Introduction

Enterprise artificial intelligence follows a recognizable progression: individual teams experiment with foundation models, departments build assistants, and the organization then discovers it is operating dozens of AI-enabled applications, each with its own model integrations, prompt libraries, retrieval pipelines, evaluation scripts and security controls. Rapid experimentation becomes duplicated engineering effort and an increasingly complex operational estate. [@amershi-se4ml;@sculley;@nahar]

The response is usually to build a platform, following the trajectory platform engineering established in conventional software delivery. [@skelton-pais;@cncf-platforms] The difficulty is not the decision to build a platform but the architecture chosen for it.

Many practitioner and vendor-supplied enterprise AI architectures are technology-centric, drawn as arrangements of named products: a specific model provider, a particular orchestration framework, a chosen vector database, a managed agent service. Such architectures are useful as implementation documents but unstable as architectural descriptions: foundation models are superseded quickly, agent and orchestration patterns proliferate, [@liu-agent-patterns] and retrieval alone has already passed through vector, graph-based and hybrid approaches. [@lewis-rag;@edge-graphrag] An architecture defined by these choices must be redrawn whenever they change, discarding the accumulated architectural knowledge with it.

The stable element is not the technology that implements a platform but the *capability* it provides: model inference is a capability that a commercial API and a self-hosted server both realize. Organizing the architecture around capabilities aims to isolate technology substitution from the architectural description, while allowing architectural review, capability assessment and roadmapping to proceed on a stable basis.

**Research Question.** How should enterprise AI platforms be decomposed into reusable capabilities, with their boundaries and relationships specified and evaluated, so that architectural responsibilities remain stable across changing implementation technologies?

**Scope.** This paper addresses the architecture of enterprise AI platforms: the shared services on which many AI-enabled applications depend. It does not propose new models, retrieval algorithms, orchestration frameworks or agent architectures, and it does not evaluate commercial products beyond assessing their capability coverage. Out of scope are the derivation of enforcement points for individual governance obligations, and model training and its data lifecycle, which remain with MLOps (Section 2.3) rather than forming a capability domain here.

## 1.1 Contributions

This paper makes three contributions. The first two construct and specify the architectural artifact; the third carries the principal methodological contribution by operationalizing one boundary property as an empirical falsification test.

**C1 — Capability derivation and boundaries.** A practice-informed and literature-grounded derivation of what an enterprise AI platform must provide, with explicit boundary criteria: twelve platform requirements consolidated from recurring architectural concerns identified across the researcher's prior enterprise practice and the software engineering literature, and ten capability domains grouped into consumption, execution, assurance and sustainment concerns, each specified by purpose, principal responsibilities and dependencies. Domain boundaries follow stated criteria — independent substitutability, ownership and assessment — and Section 10.2 records that the contribution is the derivation rather than the criteria themselves (Sections 3 to 5).

**C2 — Architectural relationships.** A technology-neutral reference architecture that identifies domain interfaces and dependencies, the architectural decisions that shape them, the placement of assurance on the request path, the runtime feedback relationships among domains, and a federated operating model assigning capability ownership. The architecture is designed to remain stable as the technologies realizing each capability change (Sections 6 to 8).

**C3 — Evaluation.** An evaluation against eight criteria, combining requirements-to-capability traceability, three representative scenarios, a reproducible capability-coverage comparison of four commercial platforms against a predefined rubric, a documentary triangulation of the architectural propositions against six external sources, and a technology-substitution experiment executed against a reference instantiation under a failure criterion fixed before the substitution, operationalizing boundary containment as a falsifiable architectural property (Sections 9 and 10).

# 2 Related Work

Five bodies of work bear on the architecture of enterprise AI platforms. Each contributes something necessary; none resolves the architectural questions this paper addresses.

## 2.1 Reference Architectures

Reference-architecture research provides methods for analyzing, documenting and empirically grounding reusable architectural knowledge. [@angelov;@cloutier;@galster] This work adopts those principles while using capability domains rather than implementation components as the unit of description, and demonstrating through representative scenarios and a reference instantiation rather than a single proprietary deployment. Evaluating a reference architecture by instantiating it is established rather than novel: a mapping of 139 primary studies finds experimental methods the most common evaluation approach, ahead of case studies and scenario-based analysis, with architecture instances and prototypes among the most frequently evaluated artifacts, [@moreira-ra-eval] and a controlled experiment has compared change scenarios implemented under an experimental and a control architecture. [@cobaleda] What Section 10.3 adds is not the use of an instantiation but the property measured: interface change crossing a capability boundary under a materially heterogeneous substitution.

## 2.2 Enterprise AI Platforms

The major cloud providers offer enterprise AI platform products — Microsoft Azure AI Foundry, Google Vertex AI, Amazon Bedrock and IBM watsonx among them — each bundling model access, retrieval, agent orchestration, evaluation and governance to varying degrees. [@azure-ai;@vertex-ai;@bedrock;@watsonx] These products encode substantial architectural knowledge and are likely to underpin many enterprise AI platforms. Two properties limit their value as reference architectures. Their capability boundaries suit the provider's commercial surface rather than the enterprise's architectural concerns, so capabilities the enterprise must govern as one thing are split across services and capabilities it treats as distinct are merged. And they are only partly technology-neutral by construction: individual capabilities may span providers, but no single vendor architecture supplies a complete provider-independent frame.

A further body of practitioner work moves beyond individual vendor services toward capability-oriented enterprise AI models. IBM's Generative AI Capability Model organizes enterprise generative AI capabilities into hierarchical groups, [@ibm-genai-capability] and the Enterprise AI Operating Framework defines technology-independent reference models, a reference architecture, reusable platform capabilities and governance, operating-model and lifecycle concerns, which Section 11.3 compares directly. [@eaiof] These efforts establish that technology independence, capability-based organization, explicit responsibilities and cross-cutting governance are not themselves novel.

## 2.3 MLOps and Model Lifecycle

MLOps provides architectures and practices for data preparation, training, validation, deployment, monitoring and versioning of machine learning models, [@kreuzberger] building on the recognition that machine learning systems accrue distinctive forms of technical debt. [@sculley] Lifecycle tooling in this space is widely adopted. [@kubeflow;@mlflow] Its unit of analysis is the model and its lifecycle; model cards likewise document individual models rather than the platform around them. [@mitchell-cards] An enterprise AI platform additionally requires governed retrieval, agent execution, request-path policy enforcement and an independently managed platform lifecycle.

## 2.4 AI Engineering and Software Engineering for AI

Software engineering research has established distinctive engineering, collaboration and architectural concerns in AI-enabled systems. [@amershi-se4ml;@bosch;@martinez-fernandez;@nahar;@ozkaya;@serban] Architectural treatments are emerging: Gorton et al. survey software architectures for AI systems, [@gorton] and Lu et al. offer a taxonomy of foundation-model-based systems through an architectural lens. [@lu-taxonomy] Lu et al. also propose pattern-oriented reference architectures for foundation-model-based systems and agents, addressing evolving architectural boundaries and responsible-AI concerns and evaluating the agent architecture against two real-world systems. [@lu-fm-systems-ra;@lu-agent-ra] Their unit of analysis is the individual foundation-model-enabled system or agent, not the shared enterprise platform considered here.

## 2.5 Platform Engineering and Internal Developer Platforms

Platform engineering supplies the organizational and architectural model this paper builds upon: a platform team providing reusable, self-service capabilities to stream-aligned product teams. [@skelton-pais] The CNCF platforms working group articulates platform-as-a-product framing and capability maturity, [@cncf-platforms] and evidence links platform capability to delivery performance. [@forsgren] Domain-driven design contributes capability boundaries and ownership, [@evans-ddd] and established architecture practice contributes views, quality attributes and evaluation methods. [@bass;@iso42010;@clements-views;@kruchten;@kazman-atam] What it does not provide is the AI-specific capability set: governed retrieval, agent execution with tool permissions, model routing, continuous evaluation, and policy enforcement on the execution path.

## 2.6 Gap

The literature therefore supplies the method for building reference architectures, the organizational model for platforms, and the lifecycle for models. The gap is not the absence of enterprise AI capability models or technology-independent reference architectures, but how shared-platform capability boundaries should be drawn using explicit criteria, how execution-path assurance and feedback relationships should be represented across them, and whether the resulting decomposition holds across heterogeneous workloads, independently developed vendor platforms and a change of realization technology.

# 3 Research Method

The work follows a design science research method, which is appropriate because the objective is to construct and evaluate an artifact — here a reference architecture — rather than to test a hypothesis about an existing phenomenon. [@hevner;@peffers] The method proceeds through six activities, shown in Fig. 1.

::: {custom-style="Figure"}
![](media/figure0_method.png){width=3.20in height=1.03in}
:::

::: {custom-style="Caption"}
**Fig. 1.** Design science research process followed in this work. Each activity consumes the output of the previous one; evaluation feeds back into the capability model and reference architecture.
:::

**Problem identification.** The problem was characterized from two complementary sources: the software engineering literature on AI-enabled systems (Section 2) and the author's prior professional experience designing and implementing enterprise AI platform architecture, spanning capability modeling, model and retrieval integration, agentic execution, evaluation, governance, security and platform evolution.

**Requirements definition.** Recurring concerns from the literature and enterprise practice were normalized into implementation-independent requirement statements. Overlapping concerns imposing the same architectural responsibility were consolidated, while product-specific mechanisms were generalized to the capability they required. The derivation was analytical rather than a systematic literature review; the resulting requirements are therefore a practice-informed synthesis rather than an exhaustive empirical taxonomy. The resulting normalization, consolidation and separation decisions are recorded in the artifact with the test applied to them: concerns become one requirement where they impose the same architectural responsibility on the same boundary, and stay separate where one statement would conflate responsibilities that are substituted, owned or assessed separately. That record is a reconstruction written after the requirements were fixed rather than a contemporaneous log; it makes the derivation auditable rather than establishing its chronology.

**Capability model construction.** Capabilities were identified by grouping requirements according to the architectural concern they address, then consolidated into domains at a granularity coarse enough to remain stable and fine enough to assign ownership, using the boundary criteria stated in Section 5.

**Reference architecture derivation.** The reference architecture arranges the capability domains into layers according to their dependency relationships, and records the architectural decisions that shape the arrangement.

**Demonstration.** The architecture is exercised against three representative enterprise scenarios spanning the principal enterprise AI workload types (Section 9) rather than a single proprietary implementation, so that the demonstration can be reproduced independently, following the guidance that reference architectures should be demonstrated across the class of systems they target. [@angelov;@galster]

**Evaluation.** The architecture is evaluated against eight criteria (Section 10) using scenario-based analysis in the tradition of architecture evaluation methods, [@kazman-atam] supplemented by a capability-coverage comparison of four commercial platforms assessed from published vendor documentation, by a documentary triangulation against six external sources, three of which also informed the requirement derivation (Section 10.2), and by a technology-substitution experiment executed against a reference instantiation under a failure criterion fixed before the substitution (Section 10.3). Per-cell evidence is retained in an accompanying replication package that maps each claim to the file holding its evidence and to the steps that reproduce it. Threats to validity are discussed in Section 11.

# 4 Enterprise AI Platform Requirements

Twelve requirements consolidate what enterprise AI platforms must provide, each stated in technology-neutral terms. The consolidation test is the one stated in Section 3. Provider coupling and heterogeneous model access meet it and become R1; observability and auditability do not, because R12 constrains what may be retained where R8 does not, so they remain separate. The artifact records each normalization, consolidation and separation decision.

**R1 — Multi-model support.** The platform must provide access to multiple AI models from multiple providers and support model and provider selection and substitution through a stable provider-neutral interface. Provider realizations may be managed, self-hosted, or a combination of both. Direct integration with individual providers creates coupling that impedes substitution and uniform control. [@lu-taxonomy]

**R2 — Enterprise knowledge access.** The platform must provide access to and retrieval over enterprise knowledge, spanning unstructured documents, structured records and relationships, with support for ingestion, indexing, refresh, metadata filtering and source attribution or citation where applicable. [@lewis-rag;@edge-graphrag;@hogan]

**R3 — Agent execution.** The platform must support agentic execution within enforced limits, with execution modes that may be autonomous, semi-autonomous, or a combination of both. Agent capabilities may include planning, tool invocation, memory, reflection and multi-agent collaboration. [@liu-agent-patterns;@yao-react;@wooldridge]

**R4 — Human accountability.** The platform must support configurable human approval where required by risk or policy. Where approval is required, the approving human must be a participant in the workflow rather than solely an interface concern. [@eu-ai-act;@nist-airmf]

**R5 — Policy enforcement on the execution path.** Assurance controls — including authentication, workload and user identity, authorization, tenant isolation, model and tool approval, usage policy, and input and output controls — must be enforceable during execution where applicable, rather than assessed only periodically. This operationalizes the continuous governance and risk-management controls expected for deployed AI systems. [@nist-airmf;@nist-genai-profile] For runtime governance to constrain system behavior, relevant controls must be enforceable on the execution path.

**R6 — Security across AI-specific attack surfaces.** The platform must address direct and indirect prompt injection, sensitive-data exposure and leakage, model abuse, and tool misuse, in addition to conventional application security. [@nist-genai-profile;@nist-adversarial-ml]

**R7 — Continuous evaluation.** The platform must provide evaluation as a reusable service spanning offline and online assessment, with measures such as correctness, groundedness, safety, cost and business outcomes, rather than relying solely on application-specific scripts. [@amershi-se4ml;@nist-genai-profile]

**R8 — AI-specific observability.** The platform must capture AI-specific execution context — including model selection, model usage and consumption metrics such as token usage where applicable, tool execution, policy decisions, evaluation signals and, where appropriate and permitted, prompts and retrieved evidence — in addition to conventional telemetry. [@nist-genai-profile;@otel-genai]

**R9 — Developer experience and platform consumption.** The platform must provide consistent interfaces and programming models through which consuming applications and product teams access shared AI capabilities, using mechanisms such as APIs, SDKs, templates and local development and testing utilities, rather than requiring those capabilities to be reimplemented within individual applications. [@skelton-pais;@forsgren]

**R10 — Cost transparency and control.** Cost-aware model selection is an established mechanism for managing the cost–performance trade-off. [@dekoninck-routing] Extending it to enterprise operation, the platform must account for consumption at appropriate scopes, such as requests, tenants and applications, and support routing and quota decisions informed by cost.

**R11 — Platform lifecycle.** The platform must support repeatable deployment, configuration, versioning and evolution of platform capabilities, minimizing the need for coordinated changes across consuming applications as those capabilities evolve. [@sculley;@cncf-platforms]

**R12 — Auditability and traceability.** The platform must capture sufficient provenance to support reconstruction of AI-assisted execution, including which participants contributed, relevant evidence or context, applicable policy decisions, and human involvement where present, subject to applicable security, privacy and retention constraints. [@eu-ai-act;@nist-airmf;@nist-genai-profile]

Requirements R1–R3 primarily concern execution; R4–R7 and R12 concern assurance; R8 and R10–R11 primarily concern sustainment; and R9 concerns platform consumption. These groupings indicate principal concerns rather than exclusive ownership — several requirements are discharged across multiple domains — and motivate the four concerns used to structure the capability model.

# 5 Enterprise AI Platform Capability Model

The capability model is the central architectural artifact of this paper. It comprises ten capability domains grouped into four concerns, shown in Fig. 2.

::: {custom-style="Figure"}
![](media/figure1_capability_model.png){width=3.4in height=1.95in}
:::

::: {custom-style="Caption"}
**Fig. 2.** Enterprise AI platform capability model. Ten capability domains grouped by the concern they address: how teams consume the platform, how requests are executed, how the organization gains confidence in results, and how the platform is sustained. End-user experience remains the responsibility of consuming applications; Platform Consumption describes how product and engineering teams consume shared platform capabilities.
:::

A capability domain is a coherent set of platform responsibilities that can be substituted, owned and assessed independently. The same criteria define the boundaries: responsibilities stay together where they share these concerns and separate where they diverge. The boundary criteria constrain rather than uniquely determine the decomposition; alternative decompositions may satisfy them, and the ten-domain model represents the decomposition produced by applying them to the requirements derived here. Four alternatives were constructed from the same requirements and tested against the criteria (Table 2). None is adopted: merging Governance, Security and Evaluation into one assurance domain fails all three criteria; Platform Management and Operations dissociate in both directions in the vendor evidence; and splitting Platform Management, though favoured by two criteria, is not adopted because a product-management domain would not be a technical capability — a judgment that overrides the criteria rather than applying them, and recorded as such in Section 11.2. Per-criterion verdicts and the evidence behind them are recorded in the artifact. The domains are deliberately named for what they provide rather than how they are built.

Each domain is specified in Table 1 by purpose, responsibilities, dependencies and the requirements it discharges; *interface* here means the consumption boundary a domain exposes and its compatibility obligation, not an implementation API. The architectural distinctions that shape the decomposition are as follows.

**Developer Experience** makes every other domain consumable through a stable programming model. Where the SDK is harder to use than the underlying provider API, teams bypass the platform and its governance with it.

**AI Runtime** coordinates execution across model, knowledge and agent services and is the common coordination point for request-path policy enforcement, while remaining independent of any individual model provider or orchestration framework.

**Model Services** abstracts governed model access. Model substitution is intended to occur behind a stable provider-neutral interface, with realization-specific change confined within this domain, which is where R1 is discharged.

**Knowledge Services** provides governed retrieval as a shared capability. Permissions are applied at query time rather than filtering results afterwards, and citations must be sufficient to reconstruct the evidence for an answer.

**Agent Services** bounds autonomy by declared tool permissions and execution limits.

**Governance** operates independently of application logic and sits on the execution path, principally discharging R5 and R12, with Operations supplying the telemetry and provenance on which auditability depends.

**Security** places controls in platform services rather than application code, with access decisions made per request rather than inherited from a network perimeter. [@nist-800-207]

**Evaluation** is continuous rather than a release gate and spans the lifecycle rather than the model alone, discharging R7 and supplying the evidence Governance requires.

**Operations** captures AI-specific telemetry that conventional infrastructure monitoring cannot. Model Services owns request-level accounting and cost-aware routing; Operations aggregates platform-level cost, utilization and capacity telemetry, discharges R8, and supplies the signals Evaluation and Governance depend on.

**Platform Management** sustains the platform as a product with its own lifecycle, discharging R11 and minimizing coordinated application change as the platform evolves.

::: {custom-style="Caption"}
**Table 1.** Capability domains: purpose, principal responsibilities, key dependencies and the requirements each principally discharges. Model, Knowledge, Agent, Gov, Sec, Eval and Ops abbreviate the corresponding domains; Infra denotes enterprise infrastructure; all execution denotes AI Runtime, Model, Knowledge and Agent Services. Dependencies are principal architectural dependencies, not every runtime interaction.
:::

| Capability domain | Purpose | Principal responsibilities | Depends on | Req. |
|:-----------|:---------------------|:-------------------------------|:-------------|:----|
| Developer Experience | Platform consumption with minimal friction | APIs, SDKs, templates, programming models, local development and testing | All execution; Eval | R9 |
| AI Runtime | Coordinate governed workload execution | Prompt execution, orchestration, context, execution state, approval, runtime control enforcement | Model; Knowledge; Agent; Gov; Sec | R3, R4 |
| Model Services | Governed model access | Registry, provider abstraction, routing, quota, fallback, consumption accounting | Sec; Gov; Ops | R1, R10 |
| Knowledge Services | Governed enterprise retrieval | Ingestion, indexing, refresh, structured, vector and graph retrieval, metadata filtering, attribution and citation | Sec; Gov | R2 |
| Agent Services | Bounded autonomous and semi-autonomous execution | Planning, tool invocation, agent memory, reflection, multi-agent collaboration | Sec; Gov | R3 |
| Governance | Keep AI use within policy | Policy, approval rules, risk classification, audit, compliance | Sec; Ops | R5, R12 |
| Security | Protect conventional and AI-specific attack surfaces | Identity, authorization, tenant isolation, secrets, data protection, AI-specific threat controls, tool permissions | Enterprise identity; Gov | R6 |
| Evaluation | Make AI quality and outcomes measurable | Offline and online evaluation, correctness, groundedness, safety, outcomes | Ops; Knowledge | R7 |
| Operations | Observable, operable platform | Tracing, logging, AI-specific execution telemetry, policy and evaluation signals, provenance, cost and capacity | Infra; all execution | R8, R10 |
| Platform Management | Sustain the platform as a product | Tenancy, configuration, deployment, versioning, release, catalog, lifecycle evolution | Ops; Gov | R11 |

::: {custom-style="Caption"}
**Table 2.** Alternative decompositions constructed from the same requirements and tested against the boundary criteria of Section 5. Verdicts and the evidence behind them are recorded in the artifact.
:::

| Alternative decomposition | Substitutability | Ownership | Assessment | Outcome | Decisive reason |
|:--------|:--------|:--------|:--------|:-----|:---------|
| Merge Governance, Security and Evaluation | Fails | Fails | Fails | Rejected | Sourced, owned and rated independently |
| Merge AI Runtime with Agent Services | Favours separation | Does not discriminate | Favours separation | Rejected | Realizations substitute independently |
| Split Platform Management | Favours the split | Does not discriminate | Favours the split | Not adopted | A product-management domain is not a technical capability |
| Absorb Platform Management into Operations | Favours separation | Weakly favours separation | Favours separation | Rejected | The two dissociate in both directions in the vendor evidence |


# 6 Capability-Based Reference Architecture

The reference architecture arranges capability domains according to their dependency relationships (Fig. 3). Platform consumption, execution and sustainment form the principal structural layers, while assurance spans execution as a cross-cutting concern. The arrangement expresses dependency rather than a strict call sequence.

Four architectural decisions shape the arrangement, stated here in the form of decision, rationale and consequence.

**D1 — Applications consume capabilities; they do not implement them.** *Rationale:* capabilities implemented independently within applications tend to be repeated across applications, with divergent quality and governance. *Consequence:* the developer experience domain becomes critical.

**D2 — The runtime is the common coordination point for request-path policy enforcement.**
*Rationale:* central coordination enables consistent policy decisions across AI execution, while individual controls may be enforced by the capability or infrastructure location with the required context and authority.
*Consequence:* the runtime must remain technology-neutral so that policy coordination is not coupled to a particular framework's lifecycle.

**D3 — Assurance capabilities span rather than sit beneath execution.** *Rationale:* governance, security and evaluation are cross-cutting concerns whose placement as a layer beneath execution would suggest they are invoked after it. *Consequence:* the architecture must specify where in the request path each control is applied, which Section 7 addresses.

**D4 — The platform is versioned independently of its consumers.** *Rationale:* an enterprise platform serving many applications should not require coordinated consumer change for routine platform evolution. *Consequence:* capability interfaces become contracts with compatibility obligations, and platform management becomes a first-class domain rather than an operational afterthought.

::: {custom-style="Figure"}
![](media/figure2_reference_architecture.png){width=3.4in height=2.04in}
:::

::: {custom-style="Caption"}
**Fig. 3.** Capability-based reference architecture. Developer Experience supports build-time platform consumption; enterprise applications execute through the AI Runtime and the execution capabilities it coordinates.
:::

The layering places infrastructure at the base as an implementation concern. This is deliberate: which compute, storage, index and identity technologies realize the platform is precisely the class of decision the architecture is designed to leave open.

# 7 Capability Interactions

A layered diagram shows dependency but not behavior. Fig. 4 shows how capabilities collaborate to fulfill a request, including the feedback paths that a request-response view omits.

::: {custom-style="Figure"}
![](media/figure3_interactions.png){width=3.4in height=1.84in}
:::

::: {custom-style="Caption"}
**Fig. 4.** Capability interaction model. Solid edges show runtime invocation; the dotted edge shows build-time integration, by which product teams build applications rather than route requests through the developer experience domain. Dashed edges carry what a request-response view omits: Security and Governance supply control decisions to the runtime, and Operations supplies telemetry to Evaluation. Three of these relationships — policy decisions configuring execution, quality signals reaching developers, and cost and capacity informing routing — are the feedback relationships discussed below.
:::

On the request path, a request enters from a consuming application and is coordinated by the runtime, which receives identity and authorization decisions from Security and applicable policy decisions from Governance, including risk classification and model approval, before consequential execution proceeds. The runtime assembles context, invoking Knowledge Services with the caller's permissions applied at query time, and Model Services to obtain inference from an approved model. Where the workload is agentic, Agent Services plan and invoke tools within declared permissions, and the runtime interposes human approval where policy requires it. Output is subject to applicable governance controls before returning to the caller, and for agentic workloads the execution path on which such controls act continues beyond that response. Every step emits telemetry to Operations.

Three feedback paths complete the model, and they are the reason a purely layered view is insufficient.

**Governance to runtime.** Policy decisions are not only gates; they configure execution. A risk classification may restrict which models are permitted, require human approval, or narrow retrieval scope for a given request class.

**Evaluation to developer experience.** Evaluation results are of little use if they reach only a platform dashboard. Returned to developers as quality signals against their own applications, they close the loop between platform measurement and application improvement.

**Operations to model services.** Cost and capacity are architectural inputs, not merely reporting outputs. Routing decisions informed by observed cost and latency are the mechanism through which R10 is discharged at runtime rather than in a monthly review.

# 8 Enterprise Operating Model

An architecture of shared capabilities implies an organizational model, since capabilities nobody owns tend not to be maintained. Fig. 5 shows a federated model in which an AI platform team provides capabilities consumed by product teams. [@skelton-pais]

::: {custom-style="Figure"}
![](media/figure4_operating_model.png){width=3.00in height=1.47in}
:::

::: {custom-style="Caption"}
**Fig. 5.** Federated enterprise operating model. The AI platform team owns capabilities as products; product teams own business outcomes; governance accountability remains independent of the delivery decision being assured.
:::

The AI platform team owns the capability domains as products with published interfaces and compatibility obligations; product teams own business applications, domain prompts and outcome measures; each domain has a named owner accountable for its interface, roadmap and operational health; and governance accountability remains independent of the delivery decision being assured, so that the function assuring compliance is not the function delivering against a deadline.

# 9 Reference Scenarios

The architecture is demonstrated against three scenarios chosen to span the principal enterprise AI workload types: retrieval-centered, agentic with human accountability, and developer-facing. Representative scenarios are used so that the demonstration can be inspected and reproduced. Table 3 summarizes capability coverage.

## 9.1 Scenario 1 — Enterprise Knowledge Assistant

An employee asks a question spanning policy documents, prior decisions and structured records, answerable only from sources they are entitled to see, with citations.

The runtime assembles context and calls Knowledge Services, which executes hybrid vector and graph retrieval with the employee's permissions applied at query time and citations returned with results; [@lewis-rag;@edge-graphrag] Model Services routes to an approved model; Governance records the sources consulted; Evaluation assesses groundedness continuously in production.

The architecturally interesting property is that permission-aware retrieval is a platform capability rather than an application concern: were each assistant to filter for itself, the enterprise would inherit inconsistent controls and the auditability required by R12 would be far harder to enforce.

## 9.2 Scenario 2 — Enterprise Agentic Workflow with Human Approval

A supplier invoice exception requires investigation across several systems, a proposed resolution, and human approval before any financial commitment.

Agent Services plans the investigation and invokes tools from a registry with declared permissions; the runtime enforces execution limits and interposes an approval step, since the action is classified as high-risk. [@eu-ai-act] The approver is a participant with authority, receiving the proposal with its evidence and confidence rather than a recommendation to accept. Evaluation assesses trajectory quality and the rate at which approvers override proposals, which distinguishes an agent that is useful from one that is merely active.

Human approval belongs in the runtime: an approval step implemented per application cannot be governed uniformly or evidenced consistently.

## 9.3 Scenario 3 — AI-Assisted Software Engineering

An engineering organization adopts AI assistance for code review, where suggestions must respect internal standards, must not leak proprietary code to unapproved providers, and must be measurable in their effect on delivery.

Model Services routes to models approved for source code, which may be self-hosted for confidentiality; Security enforces data classification so that restricted repositories reach only approved endpoints; Evaluation measures engineering outcomes such as defect escape rates [@forsgren] and AI-assistance measures such as suggestion acceptance, rather than model-level metrics alone.

The scenario stresses the domains retrieval-centered workloads exercise least — routing under data-classification constraints, and evaluation against business rather than model metrics.

::: {custom-style="Caption"}
**Table 3.** Capability coverage across the three reference scenarios. ● principal, ○ supporting, – not exercised.
:::

| Capability domain | S1 Knowledge assistant | S2 Agentic workflow | S3 AI-assisted engineering |
|:--------------------|:----:|:----:|:----:|
| Developer Experience | ○ | ○ | ● |
| AI Runtime | ● | ● | ● |
| Model Services | ○ | ○ | ● |
| Knowledge Services | ● | ○ | – |
| Agent Services | – | ● | – |
| Governance | ● | ● | ○ |
| Security | ● | ● | ● |
| Evaluation | ● | ● | ● |
| Operations | ○ | ○ | ○ |
| Platform Management | ○ | ○ | ○ |

# 10 Evaluation

The architecture is evaluated against eight criteria derived from the requirements and from established architecture evaluation practice. [@kazman-atam;@bass] Seven criteria are assessed analytically and through the scenarios; E2 is additionally tested experimentally, by substituting a technology inside a reference instantiation (Section 10.3). Independent evaluation in operating enterprise environments with systematically collected outcome measures remains future work (Section 11.2).

**E1 — Requirements coverage and internal consistency.** Every requirement in Section 4 maps to at least one capability domain, and every domain discharges at least one requirement (Table 1). This establishes traceability and internal consistency, not that the requirement set itself is complete. Across the three scenarios, all ten domains are represented as principal or supporting capabilities.

**E2 — Technology independence.** No capability domain is defined by reference to a product, provider or framework: the architecture can be instantiated with commercial or self-hosted models, with vector or graph retrieval, and without being defined in terms of a particular orchestration framework. The test applied is substitution: materially different realizations of a domain should be substitutable without changing the interfaces of the domains that consume it. Section 10.3 reports that test executed rather than argued.

**E3 — Extensibility.** New capabilities can be added within a domain without restructuring the architecture. Adding a domain remains possible but should be rare; the four-concern grouping indicates where a new domain would belong.

**E4 — Reusability.** The scenarios show how three applications can draw on overlapping domains without application-specific duplication of those platform responsibilities; reuse is prescribed by D1 rather than left solely to team discretion.

**E5 — Governance support.** Governance is enforced on the execution path (D2, Section 7), accountability is independent of the delivery decision being assured (Section 8), and the audit record is assembled from Operations telemetry, supporting the record-keeping, transparency and human oversight obligations regulated settings impose. [@eu-ai-act;@nist-airmf]

**E6 — Security support.** Security spans identity, authorization, secrets, data classification and AI-specific surfaces including prompt injection and tool misuse, applied uniformly through platform services rather than per application. [@nist-genai-profile;@nist-adversarial-ml]

**E7 — Operational support.** Operations captures AI-specific telemetry sufficient to answer post-incident questions that infrastructure metrics cannot, and supplies the evidence on which both Evaluation and Governance depend.

**E8 — Developer experience.** The architecture treats low-friction platform consumption as a first-class obligation through Developer Experience and D1, rather than an aspiration. The risk that a poorly executed developer experience causes teams to bypass the platform is recorded in Section 11.

**Falsification conditions.** Mapping evidence is weak on its own, since a sufficiently abstract decomposition accommodates anything. Three conditions under which this architecture would have been shown wrong are therefore stated explicitly. *Completeness failure* would occur if independently developed platforms repeatedly required a responsibility that no domain could hold without being redefined. *Boundary failure* would occur if independent architectures repeatedly divided responsibilities against the proposed boundaries for architectural rather than commercial reasons. *Technology-independence failure* would occur if substituting a materially different realization of one capability required changes outside its own domain. The first two are assessed in Sections 10.1 and 10.2 against external documentary evidence, with evidence overlap disclosed in Section 10.2, and the third in Section 10.3 against a reference instantiation of the architecture, under a failure criterion and an interface inventory both fixed before the substitution was performed. Each result states whether the condition it tests was met, and the artifact records the assessments.

## 10.1 Comparative Capability Coverage

Table 4 compares four commercial enterprise AI platforms against the ten capability domains using publicly available vendor documentation, with a documentation snapshot date of 15 August 2026. [@azure-ai;@vertex-ai;@bedrock;@watsonx] Coverage is rated substantial (●), partial (◐) or limited (○) against the responsibilities of each domain in Table 1, under a rubric fixed before assessment and applied per cell before cross-platform comparison; the artifact records source, access date and rationale for all 40.

::: {custom-style="Caption"}
**Table 4.** Capability coverage of four commercial enterprise AI platforms, assessed from published vendor documentation against the rubric in Section 10.1. ● substantial, ◐ partial, ○ limited. The exact products and services assessed for each platform are listed in the research artifact. The assessment is a snapshot and concerns architectural coverage, not product quality.
:::

| Capability domain | Amazon Bedrock | Microsoft Foundry | Google Vertex AI | IBM watsonx |
|:--------------------|:----:|:----:|:----:|:----:|
| Developer Experience | ● | ● | ● | ● |
| AI Runtime | ● | ● | ● | ● |
| Model Services | ● | ● | ● | ● |
| Knowledge Services | ● | ● | ◐ | ◐ |
| Agent Services | ● | ● | ● | ● |
| Governance | ◐ | ◐ | ◐ | ● |
| Security | ● | ● | ● | ● |
| Evaluation | ● | ● | ● | ◐ |
| Operations | ● | ● | ● | ◐ |
| Platform Management | ◐ | ● | ◐ | ● |

Three observations follow. First, capability absence is not what distinguishes these platforms. Thirty-one of the forty ratings are substantial and nine partial, and every platform documents at least partial coverage of all ten domains. The partial ratings concentrate in governance, platform management and knowledge services.

Second, the platforms differ less in what they cover than in how they bound it. The same capability is packaged differently in each: agent reasoning is delegated to third-party frameworks by one vendor and supplied first-party by another; cost is treated as a routing input in one architecture and an observability concern in another. These are packaging choices, not feature gaps, and they are invisible to a comparison that asks only whether a capability exists.

Third, no examined platform supplies a complete provider-independent frame, so the comparison evidences descriptive applicability rather than optimality: independent architectures map onto the proposed domains, but that does not establish these boundaries are preferable to every alternative. Against the falsification conditions, no completeness failure occurred — every documented first-party capability was placed without redefining a domain. No boundary failure occurred either, though the margin is narrower than the coverage suggests: the packaging differences follow each vendor's commercial surface rather than a disagreement with the boundaries, with one exception. The cost placement is an architectural disagreement with the choice adopted here, one the architecture already flags as dual-owned; it is isolated, not repeated.

## 10.2 Documentary Triangulation

The first two checks use material this work selected. A third triangulates the propositions on which the architecture rests against sources outside it: six propositions, P1–P6 in Table 5, assessed against six sources in two families. The first constrains what a platform must do: the NIST AI Risk Management Framework with its Generative AI Profile, the EU AI Act, and ISO/IEC 42001. [@nist-airmf;@nist-genai-profile;@eu-ai-act;@iso42001] The second, how it should be structured: IBM's Generative AI Capability Model, the Enterprise AI Operating Framework, and the reference architectures of Lu et al. [@ibm-genai-capability;@eaiof;@lu-taxonomy;@lu-fm-systems-ra;@lu-agent-ra] This is triangulation rather than independent validation: the governance family also informed the requirements of Section 4 — R4–R8 and R12 cite these sources — so where they corroborate a proposition they partly restate an input to it. The structural family, cited by no requirement, therefore carries the weight of the check, and Section 10.1 remains the external evidence. The three-level rubric — corroborated, partial, not addressed — was fixed before assessment; it and the 36 ratings, with supporting text and locators, are in the artifact.

::: {custom-style="Caption"}
**Table 5.** Documentary triangulation of six architectural propositions against six sources outside this work. The governance family also informed the requirements of Section 4; the structural family did not (Section 10.2). ● corroborated, ◐ partial, ○ not addressed. P1 capability-based organization; P2 technology independence; P3 explicit boundaries and interfaces; P4 execution-path assurance; P5 feedback relationships; P6 ownership and lifecycle.
:::

| Source | P1 | P2 | P3 | P4 | P5 | P6 |
|:--------------------|:----:|:----:|:----:|:----:|:----:|:----:|
| NIST AI RMF and GenAI Profile | ○ | ● | ◐ | ◐ | ● | ● |
| EU AI Act | ○ | ● | ◐ | ● | ● | ● |
| ISO/IEC 42001 | ◐ | ● | ◐ | ○ | ● | ● |
| IBM GenAI Capability Model | ● | ◐ | ○ | ● | ◐ | ◐ |
| Enterprise AI Operating Framework | ● | ● | ● | ● | ◐ | ● |
| Lu et al. reference architectures | ◐ | ◐ | ● | ● | ◐ | ○ |

The result is not uniformly favorable, and three findings follow. First, the propositions this paper does not claim as novel are the best corroborated: technology independence, and capability ownership and lifecycle, are supported by both families. Second, execution-path assurance is widely corroborated as an obligation but not as an architectural placement: the capability sources place controls at a model gateway, at input and output boundaries, and at agent action points — each on the execution path, each somewhere different. This is why D3 requires an architecture to state where each control is applied. Third, feedback is required as process by all three governance sources and represented as architecture by none of the capability sources, each documenting at most a single loop. The three runtime feedback relationships of Section 7 are therefore neither contradicted nor supplied by any source.

Two findings qualify the contribution. The capability characteristics stated by the Enterprise AI Operating Framework — reusability, governance as a unit, versioned evolution behind a stable interface — parallel the boundary criteria used here, so those criteria are corroborated rather than introduced by this work; what remains distinctive among the sources examined is the explicit derivation from requirements to boundaries. Only the two sources outside peer review organize a platform by capability, so that proposition is corroborated thinly. Against the falsification conditions, the check produced no repeated boundary contradiction: where the capability sources address the proposed domains they align with them, and the one substantive divergence is of organizing basis — IBM groups assurance by the asset protected rather than, as here, by concern — a genuine alternative decomposition, but a single instance.

## 10.3 Technology Substitution Against a Reference Instantiation

The architecture has been instantiated through a set of reference implementations spanning six of the ten capability domains — Developer Experience, AI Runtime, Model Services, Governance, Security and Evaluation — realizing the responsibilities and interfaces specified in Sections 5 and 6. A single guardrail component realizes both Governance and Security, so these six domains present five distinct interface surfaces, and the surface is the unit the experiment holds fixed. Model Services is realized as a gateway reaching seven commercial and self-hosted model providers through one provider-neutral service-provider interface. The instantiation makes the technology-independence condition testable rather than merely arguable: if a capability boundary fails to confine technology-specific change, replacing the realization behind that boundary should force an interface change in at least one consuming domain.

**Design.** The Model Services realization — hosted commercial models, reached over a vendor chat-completions protocol under API-key authentication — was replaced with a self-hosted realization using a different wire protocol, a different deployment topology and no credential, while the four neighboring interface surfaces were held fixed. The failure criterion, and what would be permitted as within-domain change, were fixed before the substitution was executed, together with a SHA-256 inventory of each neighboring surface and of Model Services' own outward contract, across 111 files. Both are retained in the artifact with their digests, so the exact materials the experiment used can be verified.

**Result: the failure condition was not met.** All five interface surfaces were byte-identical after the substitution, no file behind the four neighboring surfaces was modified, and the two neighboring test suites that exist passed unchanged (94 and 596 tests). The complete change footprint was one configuration file inside Model Services. One capability difference was exposed — a request for embeddings from a realization that declares none — and was refused at admission through the existing capability declaration and an existing error type, so no new error type crossed a boundary and no consuming domain required a special case. The substitution also surfaced one within-domain consequence, caught by that domain's own invariant: a self-hosted realization has no per-token vendor price, and the cost catalogue distinguishes an unpriced model from a free one, which was resolved by declaring zero-cost routes inside Model Services.

**What this establishes.** The result supports, but does not establish generally, the claim that the capability boundaries proposed here contain technology-specific change. It is one substitution in one domain of a property E2 asserts of all ten, and the reference implementations were developed by the author using the proposed boundaries, so a favorable outcome is in part a statement about how that instantiation was written. Three further candidates were screened afterwards against the conditions the protocol requires — a contract predating the experiment and two realizations delivering the same capability through it — and none qualified, so the single substitution reflects the reach of this instantiation rather than the limit of effort; the screening is recorded in the artifact. It is therefore an implementation-based falsification test of an architectural prediction rather than independent validation, and weaker evidence than the commercial and documentary assessments, which rest on third-party evidence. Two further distinctions bound the claim. Unlike propagation-cost metrics, which estimate potential change propagation from static dependency structure, [@maccormack] this test measures the observed interface-change footprint of one specific heterogeneous realization change. And where the closest contemporary work substitutes the execution substrate beneath a fixed workflow definition and reports output equivalence, [@gopinath-substrate] the unit here is a capability boundary, and the measured outcome is interface change propagating into neighboring domains rather than consistency of output. Two protocol deviations — the commercial realization exercised through contract tests rather than a live call, and the end-to-end path verified at the Model Services contract rather than through Developer Experience — are recorded in the artifact rather than absorbed.

# 11 Discussion

## 11.1 Strengths

The three assessments corroborate the capability set from different directions: independently developed platforms map across all ten domains while differing in service boundaries, the documentary sources separate what is established from what this work contributes, and the substitution shows one boundary containing a heterogeneous technology change.

## 11.2 Limitations and Threats to Validity

Five limitations should be stated plainly.

**Practice grounding, not independent evaluation.** The architecture is grounded in the author's prior professional experience designing and implementing enterprise AI platform architecture, but that work is not independent empirical evaluation, and the Section 10.3 implementations were likewise built by the author from the proposed boundaries. This study reports no controlled industrial evaluation with independently collected outcome measures: the evaluation establishes internal consistency, capability coverage and one bounded containment result, not effectiveness in practice.

**Practice-informed, single-author derivation.** That grounding introduces interpretive bias. The division of cost between model services and operations, and the retention of Platform Management despite product responsibilities that do not substitute cleanly, are judgment calls rather than derived necessities. Whether the boundaries generalize across organizations would require independent expert review, which is not part of this evaluation.

**Snapshot comparison.** Table 4 reflects documentation at one point in time for products that change quarterly, motivating a neutral frame rather than durably evaluating products. The 40 commercial-platform ratings were also assigned by the author; the per-cell evidence is retained so the ratings can be independently re-assessed. Domain definitions differ in breadth, so cross-domain comparisons should be read qualitatively.

**Purposive documentary check.** The six sources in Table 5 were selected against stated criteria rather than sampled, so the counts claim no coverage; three also informed the requirements they corroborate (Section 10.2). The propositions were extracted after the architecture was built, so the check can corroborate them but cannot show a different decomposition would fail. All 36 were rated by the person who derived them, two sources are outside peer review, and the falsification conditions, except F3's, were formulated after the evaluation rather than in advance.

**Granularity risk.** Ten domains is a judgment about the trade-off between being too abstract to guide design and too concrete to survive change [@angelov].

## 11.3 Comparison with Existing Approaches

The closest comparator, the Enterprise AI Operating Framework, also organizes a platform into technology-independent capabilities with stated responsibilities, boundaries, ownership and guardrails. [@eaiof] The difference is not the capability model but what surrounds it: domains derived from twelve requirements against three stated criteria, specified relationships among them, and exposure to falsification conditions, two evidence-backed assessments and a substitution experiment. A capability model without an explicit derivation and evaluation trail is harder to scrutinize independently; stated criteria and published evidence let the decomposition be checked, contested and re-derived against an organization's own requirements. Concurrent work formulates an architectural property of an enterprise agentic runtime as a falsifiable hypothesis and specifies the measurement obligations that would discharge it, but reports no implementation, experiment or measured result. [@liu-contract] The distinction this work draws is therefore not the framing but its discharge: a boundary's containment of realization-specific change is tested by an executed heterogeneous substitution. Stated at its narrowest, the contribution is neither technology-neutral decomposition nor provider abstraction, both established, but the operationalization of a capability boundary as a falsifiable architectural property, in which a materially heterogeneous realization is substituted under a failure criterion and interface inventory fixed before execution, and cross-boundary interface change is measured as the outcome.

# 12 Conclusion

This paper presented a technology-neutral reference architecture for shared enterprise AI platforms, deriving ten capability domains from twelve requirements and explicit boundary criteria, and making request-path assurance, feedback relationships and ownership explicit. It was evaluated against eight criteria, four commercial platforms, six external sources and one technology substitution against a reference instantiation. Commercial platforms cover most of these capabilities but bound them to their own commercial surface. Technologies are implementation choices; capability responsibilities, interfaces and ownership provide the more stable basis for architectural commitments. Future work should evaluate the boundaries with independent practitioners, extend substitution testing across further capability domains and independently developed instantiations, and compare architectural outcomes across multiple enterprise deployments.

**Acknowledgment.** OpenAI ChatGPT and Anthropic Claude assisted with drafting, revising and consistency review. All output was reviewed and verified by the researcher, who is responsible for the research design, evidence and claims.

# References

<!--REFERENCES-->
