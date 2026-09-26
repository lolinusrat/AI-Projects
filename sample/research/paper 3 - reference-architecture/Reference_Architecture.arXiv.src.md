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
***Abstract*—** Enterprise organizations are moving from isolated artificial intelligence experiments to platforms that must support many AI-enabled applications across multiple business domains. Many architectures guiding that transition are technology-centric, expressed in terms of specific model providers, orchestration frameworks, vector stores and vendor services, all of which change far faster than the enterprise systems depending on them. The result is architectural churn, duplicated engineering effort and governance that is retrofitted rather than designed. This paper proposes a technology-neutral reference architecture for enterprise AI platforms organized around reusable architectural capabilities rather than implementation technologies. Following a design science research method, twelve platform requirements are derived from practice and the literature, and a capability model of ten domains grouped into consumption, execution, assurance and sustainment concerns is developed, with each domain specified by purpose, responsibilities and dependencies. From the capability model follow a layered reference architecture, a capability interaction model that makes the request path and its feedback loops explicit, and a federated operating model assigning ownership. The architecture is demonstrated through three representative enterprise scenarios — a knowledge assistant, an agentic workflow with human approval, and AI-assisted software engineering — and evaluated against eight criteria including requirements coverage, technology independence, extensibility and governance support. The evaluation combines a comparative assessment against four commercial enterprise AI platforms, documentary triangulation against six external governance, capability-model and reference-architecture sources, and a technology-substitution experiment against a reference instantiation. In that experiment, replacing the model-serving realization changed no interface outside its own capability domain. Because capability-oriented practitioner frameworks already argue that capabilities outlast the technologies realizing them, the contribution here is not capability-based organization itself but the derivation and evaluation of the decomposition: boundaries drawn by explicit criteria, traceability from requirements to domains, explicit placement of assurance controls along the execution path, a reproducible comparison against commercial platforms, and the operationalization of boundary containment as a falsifiable architectural property.
:::

::: {custom-style="Abstract"}
***Index Terms*—** Enterprise AI platform, Reference architecture, Capability model, Software architecture, Platform engineering, AI governance, Design science.
:::

# 1 Introduction

Enterprise artificial intelligence follows a recognizable progression: individual teams experiment with foundation models, departments build assistants, and the organization then discovers it is operating dozens of AI-enabled applications, each with its own model integrations, prompt libraries, retrieval pipelines, evaluation scripts and security controls. Rapid experimentation becomes duplicated engineering effort and an increasingly complex operational estate. [@amershi-se4ml;@sculley;@nahar]

The response is usually to build a platform, following the trajectory platform engineering established in conventional software delivery. [@skelton-pais;@cncf-platforms] The difficulty is not the decision to build a platform but the architecture chosen for it.

Many practitioner and vendor-supplied enterprise AI architectures are technology-centric, drawn as arrangements of named products: a specific model provider, a particular orchestration framework, a chosen vector database, a managed agent service. Such architectures are useful as implementation documents but unstable as architectural descriptions: foundation models are superseded quickly, agent and orchestration patterns proliferate, [@liu-agent-patterns] and retrieval alone has already passed through vector, graph-based and hybrid approaches. [@lewis-rag;@edge-graphrag] An architecture defined by these choices must be redrawn whenever they change, discarding the accumulated architectural knowledge with it.

The stable element is not the technology that implements a platform but the *capability* it provides: model inference is a capability that a commercial API and a self-hosted server both realize. Organizing the architecture around capabilities aims to isolate technology substitution from the architectural description, while allowing architectural review, capability assessment and roadmapping to proceed on a stable basis. The practical objective is not merely to identify reusable capabilities, but to draw their boundaries so that enterprises can replace rapidly evolving AI technologies without propagating avoidable change across the platform.

**Research Question.** How should enterprise AI platforms be decomposed into reusable capabilities, with their boundaries and relationships specified and evaluated, so that architectural responsibilities remain stable across changing implementation technologies?

**Scope.** This paper addresses the architecture of enterprise AI platforms: the shared services on which many AI-enabled applications depend. It does not propose new models, retrieval algorithms, orchestration frameworks or agent architectures, and it does not evaluate commercial products beyond assessing their capability coverage. Out of scope are model training and its data lifecycle, which remain with MLOps (Section 2.3) rather than forming a capability domain here, and the derivation of enforcement points for individual governance obligations.

## 1.1 Contributions

This paper makes three contributions. The first two construct and specify the architectural artifact; the third carries the principal methodological contribution by operationalizing one boundary property as an empirical falsification test.

**C1 — Capability derivation and boundaries.** A practice-informed and literature-grounded derivation of what an enterprise AI platform must provide, with explicit boundary criteria: twelve platform requirements consolidated from recurring architectural concerns identified across the author's prior enterprise practice and the software engineering literature, and ten capability domains grouped into consumption, execution, assurance and sustainment concerns, each specified by purpose, principal responsibilities and dependencies. Domain boundaries follow stated criteria — independent substitutability, ownership and assessment (Sections 3 to 5); Section 10.2 records that the contribution is the derivation rather than the criteria themselves.

**C2 — Architectural relationships.** A technology-neutral reference architecture that specifies dependencies and interactions among domains, the architectural decisions that shape them, the placement of assurance on the execution path, the runtime feedback relationships among domains, and a federated operating model assigning capability ownership. The architecture is designed to remain stable as the technologies realizing each capability change (Sections 6 to 8).

**C3 — Evaluation.** An evaluation against eight criteria, combining requirements-to-capability traceability, three representative scenarios, a reproducible capability-coverage comparison of four commercial platforms against a predefined rubric, a documentary triangulation of the architectural propositions against six external sources, and a technology-substitution experiment executed against a reference instantiation under a failure criterion fixed before the substitution, operationalizing boundary containment as a falsifiable architectural property (Sections 9 and 10).

# 2 Related Work

Five bodies of work bear on the architecture of enterprise AI platforms. Each contributes something necessary; none resolves the architectural questions this paper addresses.

## 2.1 Reference Architectures

Reference-architecture research provides methods for analyzing, documenting and empirically grounding reusable architectural knowledge. [@angelov;@cloutier;@galster] This work adopts those principles while using capability domains rather than implementation components as the unit of description. Evaluating a reference architecture by instantiating it is established rather than novel: a mapping of 139 primary studies finds experimental methods the most common evaluation approach, with architecture instances and prototypes among the most frequently evaluated artifacts, [@moreira-ra-eval] and a controlled experiment has compared change scenarios implemented under an experimental and a control architecture. [@cobaleda] Architecture-conformance approaches check whether implementations satisfy declared architectural constraints, including compliance with a reference architecture. [@bucaioni] Recent contract-centered work similarly frames an architectural property as a falsifiable hypothesis with predefined measurement obligations, but leaves its central hypothesis empirically untested. [@liu-contract] What Section 10.3 adds is not the use of an instantiation, or falsifiability itself, but the property tested and its executed measurement: interface change crossing a capability boundary under a materially heterogeneous substitution.

## 2.2 Enterprise AI Platforms

The major cloud providers offer enterprise AI platform products — Microsoft Foundry, Google Vertex AI, Amazon Bedrock and IBM watsonx among them — each bundling model access, retrieval, agent orchestration, evaluation and governance to varying degrees. [@azure-ai;@vertex-ai;@bedrock;@watsonx] Two properties limit their value as reference architectures. Their capability boundaries reflect each provider's product and service surface rather than a provider-independent enterprise decomposition; related responsibilities may therefore be split across services or combined within a product surface. And they are only partly technology-neutral by construction: individual capabilities may span providers, but these vendor architectures do not by themselves provide the provider-independent frame sought here.

A further body of practitioner work moves beyond individual vendor services toward capability-oriented enterprise AI models. IBM's Generative AI Capability Model organizes enterprise generative AI capabilities into hierarchical groups, [@ibm-genai-capability] and the Enterprise AI Operating Framework defines technology-independent reference models, a reference architecture, reusable platform capabilities and governance, operating-model and lifecycle concerns; Section 11.3 compares it directly. [@eaiof] These efforts establish that technology independence, capability-based organization, explicit responsibilities and cross-cutting governance are not themselves novel.

## 2.3 MLOps and Model Lifecycle

MLOps provides architectures and practices for data preparation, training, validation, deployment, monitoring and versioning of machine learning models, [@kreuzberger] building on the recognition that machine learning systems accrue distinctive forms of technical debt. [@sculley] Lifecycle tooling in this space is well established. [@kubeflow;@mlflow] Its unit of analysis is the model and its lifecycle; model cards likewise document individual models rather than the platform around them. [@mitchell-cards] An enterprise AI platform additionally requires governed retrieval, agent execution, request-path policy enforcement and an independently managed platform lifecycle.

## 2.4 AI Engineering and Software Engineering for AI

Software engineering research has established distinctive engineering, collaboration and architectural concerns in AI-enabled systems. [@amershi-se4ml;@bosch;@martinez-fernandez;@nahar;@ozkaya;@serban] Architectural treatments are emerging: Gorton et al. survey software architectures for AI systems, [@gorton] and Lu et al. offer a taxonomy of foundation-model-based systems through an architectural lens. [@lu-taxonomy] Lu et al. also propose pattern-oriented reference architectures for foundation-model-based systems and agents, addressing evolving architectural boundaries and responsible-AI concerns and evaluating the agent architecture against two real-world systems. [@lu-fm-systems-ra;@lu-agent-ra] Their unit of analysis, like that of a functional reference architecture for LLM-integrated systems, [@bucaioni-llm] is the individual foundation-model-enabled system or agent, not the shared enterprise platform considered here.

## 2.5 Platform Engineering and Internal Developer Platforms

Platform engineering supplies the organizational and architectural model this paper builds upon: a platform team providing reusable, self-service capabilities to stream-aligned product teams. [@skelton-pais] The Cloud Native Computing Foundation (CNCF) platforms working group articulates platform-as-a-product framing and platform capabilities, [@cncf-platforms] and evidence links engineering capabilities to delivery performance. [@forsgren] Domain-driven design contributes capability boundaries and ownership, [@evans-ddd] and established architecture practice contributes views, quality attributes and evaluation methods. [@bass;@iso42010;@clements-views;@kruchten;@kazman-atam] What none provides is the AI-specific capability set: governed retrieval, agent execution with tool permissions, model routing, continuous evaluation, and policy enforcement on the execution path.

## 2.6 Gap

The literature therefore supplies the method for building reference architectures, the organizational model for platforms, and the lifecycle for models. The gap is not the absence of enterprise AI capability models or technology-independent reference architectures, but how shared-platform capability boundaries should be drawn using explicit criteria, how execution-path assurance and feedback relationships should be represented across them, and whether the resulting decomposition is consistent with heterogeneous workloads and independently developed vendor platforms, while remaining stable under a change of realization technology. Consequently, the examined approaches provide complementary parts of the problem rather than a single implementable account of the shared enterprise platform: its capability boundaries, dependencies, execution-path assurance, ownership and evolution under technology change.

# 3 Research Method

The work follows a design science research method, which is appropriate because the primary objective is to construct and evaluate an artifact — here a reference architecture — rather than to explain or predict an existing phenomenon. [@hevner;@peffers] The method proceeds through six activities, shown in Fig. 1.

::: {custom-style="Figure"}
![](media/figure0_method.png){width=3.20in height=1.03in}
:::

::: {custom-style="Caption"}
**Fig. 1.** Design science research process followed in this work. Each activity consumes the output of the previous one; evaluation feeds back into refinement of the capability model and reference architecture.
:::

**Problem identification.** The problem was characterized from two complementary sources: the software engineering literature on AI-enabled systems (Section 2) and the author's prior professional experience designing and implementing enterprise AI platform capabilities in a production industrial setting, spanning capability modeling, model and retrieval integration, agentic execution, evaluation, governance, security and platform evolution. Organization-specific details and operational data are omitted for confidentiality; Section 11.2 bounds what this grounding establishes.

**Requirements definition.** Recurring concerns from the literature and enterprise practice were normalized into implementation-independent requirement statements. Overlapping concerns imposing the same architectural responsibility were consolidated, while product-specific mechanisms were generalized to the capability they required. The derivation was analytical rather than a systematic literature review; the resulting requirements are therefore a practice-informed synthesis rather than an exhaustive empirical taxonomy. The resulting normalization, consolidation and separation decisions are recorded in the artifact with the test applied to them: concerns become one requirement where they impose the same architectural responsibility on the same boundary, and stay separate where one statement would conflate responsibilities that are substituted, owned or assessed separately. That record is a reconstruction written after the requirements were fixed rather than a contemporaneous log; it makes the derivation auditable rather than establishing its chronology.

**Capability model construction.** Capabilities were identified by grouping requirements according to the architectural concern they address, then consolidated into domains at a granularity coarse enough to remain stable and fine enough to assign ownership, using the boundary criteria stated in Section 5.

**Reference architecture derivation.** The domains are arranged into layers by dependency, and the architectural decisions shaping that arrangement are recorded (Section 6).

**Demonstration.** The architecture is exercised against three representative enterprise scenarios (Section 9) rather than a single proprietary implementation, so that the demonstration can be inspected independently, following the guidance that reference architectures should be demonstrated across the class of systems they target. [@angelov;@galster]

**Evaluation.** The architecture is evaluated against eight criteria (Section 10) using scenario-based analysis in the tradition of architecture evaluation methods, [@kazman-atam] supplemented by a capability-coverage comparison, a documentary triangulation whose evidence overlap is disclosed in Section 10.2, and a technology-substitution experiment (Section 10.3). Per-cell evidence is retained in an accompanying research artifact, organized as a replication package that maps each claim to the file holding its evidence and to the steps that reproduce it; it is archived at <https://doi.org/10.5281/zenodo.22975770>. Threats to validity are discussed in Section 11.2.

# 4 Enterprise AI Platform Requirements

Twelve requirements consolidate what enterprise AI platforms must provide, each stated in technology-neutral terms. The consolidation test is the one stated in Section 3. Planning, tool invocation and agent memory meet it and become R3; observability and auditability do not, because R8 concerns operational telemetry while R12 requires provenance sufficient to reconstruct AI-assisted execution, so they remain separate.

**R1 — Multi-model support.** The platform must provide access to multiple AI models from multiple providers and support selection and substitution among compatible model and provider realizations through a stable provider-neutral interface. Provider realizations may be managed, self-hosted, or a combination of both. Direct integration with individual providers creates coupling that impedes substitution and uniform control. [@lu-taxonomy]

**R2 — Enterprise knowledge access.** The platform must provide access to and retrieval over enterprise knowledge, spanning unstructured documents, structured records and relationships, with support for ingestion, indexing, refresh, metadata filtering and source attribution or citation where applicable. [@lewis-rag;@edge-graphrag;@hogan]

**R3 — Agent execution.** The platform must support agentic execution within enforced limits, with execution modes that may be autonomous, semi-autonomous, or a combination of both. Agent capabilities may include planning, tool invocation, memory, reflection and multi-agent collaboration. [@liu-agent-patterns;@yao-react;@wooldridge]

**R4 — Human accountability.** The platform must support configurable human approval where required by risk or policy. Where approval is required, the approving human must be a participant in the workflow rather than solely an interface concern. [@eu-ai-act;@nist-airmf]

**R5 — Policy enforcement on the execution path.** Assurance controls — including authentication, workload and user identity, authorization, tenant isolation, model and tool approval, usage policy, and input and output controls — must be enforceable during execution where applicable, rather than assessed only periodically. This operationalizes the continuous governance and risk-management controls expected for deployed AI systems. [@nist-airmf;@nist-genai-profile]

**R6 — Security across AI-specific attack surfaces.** The platform must address direct and indirect prompt injection, sensitive-data exposure and leakage, model abuse, and tool misuse, in addition to conventional application security. [@nist-genai-profile;@nist-adversarial-ml]

**R7 — Continuous evaluation.** The platform must provide evaluation as a reusable service spanning offline and online assessment, with measures such as correctness, groundedness, safety and business outcomes, rather than relying solely on application-specific scripts. [@amershi-se4ml;@nist-genai-profile]

**R8 — AI-specific observability.** The platform must capture AI-specific execution context — including model selection, model usage and consumption metrics such as token usage where applicable, tool execution, policy decisions, evaluation signals and, where appropriate and permitted, prompts and retrieved evidence — in addition to conventional telemetry. [@nist-genai-profile;@otel-genai]

**R9 — Developer experience and platform consumption.** The platform must provide consistent interfaces and programming models through which consuming applications and product teams access shared AI capabilities, using mechanisms such as APIs, SDKs, templates and local development and testing utilities, rather than requiring those capabilities to be reimplemented within individual applications. [@skelton-pais;@forsgren]

**R10 — Cost transparency and control.** Cost-aware model selection is an established mechanism for managing the cost–performance trade-off. [@dekoninck-routing] For enterprise operation, the platform must account for consumption at appropriate scopes, such as requests, tenants and applications, and support routing and quota decisions informed by cost.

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

A capability domain is a coherent set of platform responsibilities that can be substituted, owned and assessed independently. These three properties are also the boundary criteria: responsibilities stay together where they share these properties and separate where they diverge. Independent substitutability is information hiding [@parnas] applied at platform scale. To place a new responsibility, ask whether it would be replaced together with an existing domain's realization, owned by the same team and assessed on the same evidence: where all three answers agree it joins that domain, and where they diverge it is a candidate boundary, to be recorded as in Table 2. The boundary criteria constrain rather than uniquely determine the decomposition; alternative decompositions may satisfy them, and the ten-domain model represents the decomposition produced by applying them to the requirements derived here, with one recorded exception. Four alternatives were constructed from the same requirements and tested against the criteria (Table 2). None is adopted, and Table 2 records the decisive reason in each case. Splitting Platform Management is favored by two criteria and still not adopted, because a product-management domain would not be a technical capability — a judgment overriding the criteria rather than applying them, recorded as such in Section 11.2. Per-criterion verdicts and the evidence behind them are recorded in the artifact.

Each domain is specified in Table 1 by purpose, responsibilities, dependencies and the requirements it discharges; *interface* here means the consumption boundary a domain exposes and its compatibility obligation, not an implementation API. The architectural distinctions that shape the decomposition are as follows.

**Developer Experience** makes shared AI platform capabilities consumable through stable programming models. Where the platform's SDK is harder to use than the underlying provider API, teams tend to bypass the platform, and its governance with it.

**AI Runtime** coordinates execution across Model, Knowledge and Agent Services and is the common coordination point for request-path policy enforcement, while remaining independent of any individual model provider or orchestration framework.

**Model Services** abstracts governed model access. Model substitution is intended to occur behind a stable provider-neutral interface, with realization-specific change confined within this domain, which is where R1 is discharged.

**Knowledge Services** provides governed retrieval as a shared capability. It applies Security's access decisions at query time rather than filtering results afterward, and source attribution or citation, where applicable, must be sufficient to reconstruct the evidence supporting an answer.

**Agent Services** operates within declared tool permissions and execution limits.

**Governance** operates independently of application logic and places its controls on the execution path, principally discharging R5 and R12, with Operations supplying the telemetry and provenance on which auditability depends.

**Security** places controls in platform services rather than application code, with access decisions made per request rather than inherited from a network perimeter. [@nist-800-207]

**Evaluation** is continuous rather than only a release gate and spans the lifecycle rather than the model alone, discharging R7 and supplying the evidence Governance requires.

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
| Knowledge Services | Governed enterprise retrieval | Ingestion, indexing, refresh, structured retrieval, vector retrieval, graph retrieval, metadata filtering, attribution and citation | Sec; Gov | R2 |
| Agent Services | Bounded autonomous and semi-autonomous execution | Planning, tool invocation, agent memory, reflection, multi-agent collaboration | Sec; Gov | R3 |
| Governance | Keep AI use within policy | Policy, approval rules, risk classification, audit, compliance | Sec; Ops | R5, R12 |
| Security | Protect conventional and AI-specific attack surfaces | Identity, authorization, tenant isolation, secrets, data protection, AI-specific threat controls, tool permissions | Enterprise identity; Gov | R6 |
| Evaluation | Make AI quality and outcomes measurable | Offline evaluation, online evaluation, correctness, groundedness, safety, outcomes | Ops; Knowledge | R7 |
| Operations | Observable, operable platform | Tracing, logging, AI-specific execution telemetry, policy and evaluation signals, provenance, cost and capacity | Infra; all execution | R8, R10 |
| Platform Management | Sustain the platform as a product | Tenancy, configuration, deployment, versioning, release, catalog, lifecycle evolution | Ops; Gov | R11 |
::: {custom-style="Caption"}
**Table 2.** Alternative decompositions tested against the boundary criteria of Section 5; verdicts and evidence are recorded in the artifact.
:::

| Alternative decomposition | Substitutability | Ownership | Assessment | Outcome | Decisive reason |
|:------------|:-------|:---------|:-------|:------|:-----------------|
| Merge Governance, Security and Evaluation | Fails | Fails | Fails | Rejected | Separately sourced, owned and assessed |
| Merge AI Runtime with Agent Services | Favors separation | Does not discriminate | Favors separation | Rejected | Realizations substitute independently |
| Split Platform Management | Favors the split | Does not discriminate | Favors the split | Not adopted | A product-management domain is not a technical capability |
| Absorb Platform Management into Operations | Favors separation | Weakly favors separation | Does not discriminate | Rejected | Realizations substitute independently |




# 6 Capability-Based Reference Architecture

The reference architecture arranges capability domains according to their dependency relationships (Fig. 3). Platform consumption, execution and sustainment form the principal structural layers, while assurance spans execution as a cross-cutting concern. The arrangement expresses dependency rather than a strict call sequence.

Four architectural decisions shape the arrangement, stated here in the form of decision, rationale and consequence.

**D1 — Applications consume capabilities; they do not implement them.** *Rationale:* capabilities implemented independently within applications tend to be repeated across applications, with divergent quality and governance. *Consequence:* Developer Experience becomes critical.

**D2 — The runtime is the common coordination point for request-path policy enforcement.**
*Rationale:* central coordination enables consistent policy decisions across AI execution, while individual controls may be enforced by the capability or infrastructure location with the required context and authority.
*Consequence:* the runtime must remain technology-neutral so that policy coordination is not coupled to a particular framework's lifecycle.

**D3 — Assurance capabilities span rather than sit beneath execution.** *Rationale:* governance, security and evaluation are cross-cutting concerns whose placement as a separate layer beneath execution could obscure that they participate in execution itself. *Consequence:* the architecture must specify where in the request path each control is applied, which Section 7 addresses.

**D4 — The platform is versioned independently of its consumers.** *Rationale:* an enterprise platform serving many applications should not require coordinated consumer change for routine platform evolution. *Consequence:* capability interfaces become contracts with compatibility obligations, and Platform Management becomes a first-class domain rather than an operational afterthought.


::: {custom-style="Figure"}
![](media/figure2_reference_architecture.png){width=3.4in height=2.04in}
:::

::: {custom-style="Caption"}
**Fig. 3.** Capability-based reference architecture. Developer Experience supports build-time platform consumption; enterprise applications execute through the AI Runtime and the execution capabilities it coordinates.
:::


The layering places infrastructure at the base as an implementation concern. This is deliberate: which compute, storage, indexing and identity technologies realize the platform is precisely the class of decision the architecture is designed to leave open. Control-plane responsibilities are distributed across Governance, Security, Platform Management and Operations rather than modeled as a separate capability, while the AI Runtime remains the coordination point for request-path enforcement. Quality attributes such as scalability, availability and resilience are treated as properties of capability realizations and their interactions rather than as separate capability domains; their concrete mechanisms and targets are realization-specific, with Operations providing the telemetry and capacity signals needed to manage them.

# 7 Capability Interactions

A layered diagram shows dependency but not behavior. Fig. 4 shows how capabilities collaborate to fulfill a request.

::: {custom-style="Figure"}
![](media/figure3_interactions.png){width=3.4in height=1.84in}
:::

::: {custom-style="Caption"}
**Fig. 4.** Capability interaction model. Solid edges show runtime invocation; the dotted edge shows build-time integration: product teams build applications with Developer Experience rather than routing requests through it. Dashed edges carry what a request-response view omits: Security and Governance supply control decisions to the runtime, Operations supplies telemetry to Evaluation and cost signals to Model Services, and Evaluation feeds developers. Three of these relationships — policy decisions configuring execution, quality signals reaching developers, and cost and capacity informing routing — are the feedback relationships discussed below.
:::

On the request path, a request enters from a consuming application and is coordinated by the runtime, which receives identity and authorization decisions from Security and applicable policy decisions from Governance, including risk classification, model approval, and sensitive-data handling, before and during consequential execution as applicable. The runtime assembles context, invoking Knowledge Services with the caller's permissions applied at query time, and Model Services to obtain inference from an approved model. Where the workload is agentic, Agent Services plans and invokes tools within declared permissions, and the runtime interposes human approval where policy requires it. Output is subject to applicable governance controls before returning to the caller; for agentic workloads, execution may continue after that response, and the controls acting on it continue with it. Execution capabilities emit relevant telemetry to Operations.

Three feedback paths complete the model, and they are the reason a purely layered view is insufficient.

**Governance to runtime.** Policy decisions are not only gates; they configure execution. A risk classification may restrict which models are permitted, require human approval, or narrow retrieval scope for a given request class.

**Evaluation to Developer Experience.** Evaluation results are of little use if they reach only a platform dashboard. Returned to developers as quality signals against their own applications, they close the loop between platform measurement and application improvement.

**Operations to Model Services.** Cost and capacity are architectural inputs, not merely reporting outputs. Routing decisions informed by observed cost and capacity are the mechanism through which R10 is discharged at runtime rather than in a monthly review.

# 8 Enterprise Operating Model

An architecture of shared capabilities implies an organizational model, since capabilities nobody owns tend not to be maintained. Fig. 5 shows a federated model in which an AI platform team provides capabilities consumed by product teams. [@skelton-pais]

::: {custom-style="Figure"}
![](media/figure4_operating_model.png){width=3.00in height=1.47in}
:::

::: {custom-style="Caption"}
**Fig. 5.** Federated enterprise operating model. Governance accountability is held independently of delivery decisions.
:::

The AI platform team stewards the shared capability domains as platform products with published interfaces and compatibility obligations, and product teams own business applications, domain prompts and outcome measures. Each domain has a named owner accountable for its interface, roadmap and operational health. Governance accountability remains independent of the delivery decision being assured, so that the function providing assurance is not the function delivering against a deadline.

# 9 Reference Scenarios

The architecture is demonstrated against three scenarios chosen to span heterogeneous enterprise AI workloads: retrieval-centered, agentic with human accountability, and developer-facing. Table 3 summarizes capability coverage. In each, the application is built against Developer Experience interfaces, and Operations supplies the telemetry and provenance on which evaluation and auditability depend.

## 9.1 Scenario 1 — Enterprise Knowledge Assistant

An employee asks a question spanning policy documents, prior decisions and structured records, to be answered only from sources they are entitled to see, with citations.

::: {custom-style="Caption"}
**Table 3.** Capability coverage across the three reference scenarios. ● principal: part of the scenario's defining behavior; ◐ supporting: enables or assures that behavior, not always narrated; – not exercised.
:::

| Capability domain | S1 Assistant | S2 Agentic | S3 Engineering |
|:--------------------|:----:|:----:|:----:|
| Developer Experience | ◐ | ◐ | ● |
| AI Runtime | ● | ● | ● |
| Model Services | ◐ | ◐ | ● |
| Knowledge Services | ● | ◐ | – |
| Agent Services | – | ● | ◐ |
| Governance | ● | ● | ◐ |
| Security | ● | ● | ● |
| Evaluation | ● | ● | ● |
| Operations | ◐ | ◐ | ◐ |
| Platform Management | – | – | ◐ |

AI Runtime coordinates the request path; Knowledge Services executes hybrid structured, vector and graph retrieval, [@lewis-rag;@edge-graphrag] applying Security's access decisions for the caller at query time, and returns citations; Model Services routes to an approved model; Governance supplies the applicable usage and evidence requirements; Operations captures the execution provenance, including sources consulted; Evaluation assesses groundedness continuously in production.

The architecturally interesting property is that permission-aware retrieval is a platform capability rather than an application concern: were each assistant to filter for itself, the enterprise would inherit inconsistent controls and the auditability required by R12 would be far harder to demonstrate.

## 9.2 Scenario 2 — Enterprise Agentic Workflow with Human Approval

A supplier invoice exception requires investigation across several systems and knowledge sources, a proposed resolution, and human approval before any financial commitment.

Agent Services plans the investigation and invokes tools within declared permissions that Security enforces; the runtime coordinates Model Services for inference and Knowledge Services where enterprise knowledge must be retrieved, enforces execution limits, and interposes an approval step where governance policy or risk classification requires human authorization. The approver is a participant with authority, receiving the proposal with its evidence and confidence rather than a recommendation to accept. Evaluation assesses trajectory quality and the rate at which approvers override proposals, which distinguishes a useful agent from a merely active one.

Where policy requires human approval, its workflow coordination belongs in the runtime: an approval step implemented independently by each application cannot be governed uniformly or evidenced consistently.

## 9.3 Scenario 3 — AI-Assisted Software Engineering

An engineering organization adopts AI-assisted code review, where suggestions must meet applicable engineering standards and be measurable in their effect on delivery, and proprietary code must not reach unapproved providers.

Developer Experience provides the APIs and SDKs through which code review is integrated into the engineering workflow; AI Runtime coordinates the code-review interaction; where review involves multi-step analysis, Agent Services plans the analysis and invokes approved engineering tools within declared permissions; Model Services routes to models approved for source code, which may be self-hosted for confidentiality. Security enforces data classification so that code from restricted repositories reaches only approved endpoints; Platform Management versions and releases the capability so the workflow adopts changes without breaking; Evaluation measures engineering outcomes, such as change failure rate, [@forsgren] and AI-assistance measures, such as suggestion acceptance, rather than model-level metrics alone.


# 10 Evaluation

The architecture is evaluated against eight criteria derived from the requirements and from established architecture evaluation practice. [@kazman-atam;@bass] All eight are assessed analytically, with scenario evidence where applicable; technology independence (E2) is additionally tested experimentally, by substituting a technology inside a reference instantiation (Section 10.3). The criteria assess the decomposition, not realization-specific qualities such as scalability.

**E1 — Requirements coverage and internal consistency.** Every requirement in Section 4 maps to at least one capability domain, and every domain discharges at least one requirement (Table 1). This establishes traceability and internal consistency, not that the requirement set itself is complete. Across the three scenarios, all ten domains are represented as principal or supporting capabilities.

**E2 — Technology independence.** No capability domain is defined by reference to a product, provider or framework: the architecture can be instantiated with commercial or self-hosted models, with vector or graph retrieval, and without being defined in terms of a particular orchestration framework. The test applied is boundary containment under substitution: materially different realizations of a domain should be substitutable without changing the interfaces of the domains that consume it. Section 10.3 reports that test executed rather than argued.

**E3 — Extensibility.** The vendor capabilities identified in Section 10.1 can be accommodated within the existing domains without redefining the decomposition. Adding a domain remains possible, but no evidence here bears on that case; the four-concern grouping indicates where one would belong.

**E4 — Reusability.** The three scenario applications reuse overlapping domains without application-specific duplication; reuse is prescribed by D1 rather than left to team discretion.

**E5 — Governance support.** Governance controls are enforceable on the execution path (D2, Section 7), and accountability is independent of the delivery decision being assured (Section 8), supporting the record-keeping and human-oversight obligations of regulated settings. [@eu-ai-act;@nist-airmf]

**E6 — Security support.** Security spans identity, authorization, secrets, data classification and AI-specific surfaces, applied uniformly through platform services rather than per application. [@nist-genai-profile;@nist-adversarial-ml]

**E7 — Operational support.** Operations captures the AI-specific telemetry that post-incident investigation needs and that conventional infrastructure metrics alone do not provide.

**E8 — Developer experience.** Through Developer Experience and D1, the architecture treats low-friction platform consumption as a first-class obligation rather than an aspiration. The risk that a poorly executed developer experience causes teams to bypass the platform is recorded in Section 5.

**Falsification conditions.** The criteria above assess properties the architecture should have; the conditions below instead identify observations that would challenge its central claims. Mapping evidence is weak on its own, since a sufficiently abstract decomposition accommodates anything, so three such conditions are stated explicitly. *Completeness failure* (F1) would occur if independently developed platforms repeatedly required a responsibility that no domain could hold without being redefined. *Boundary failure* (F2) would occur if published architectural descriptions repeatedly placed responsibilities inconsistently with the proposed decomposition, without the differences being attributable, from the available evidence, to product-specific packaging. *Technology-independence failure* (F3) would occur if substituting a materially different realization of one capability required changes outside its own domain. F1 is assessed in Section 10.1, and F2 in Sections 10.1 and 10.2 against external documentary evidence, with evidence overlap disclosed in Section 10.2. F3 is assessed in Section 10.3 against a reference instantiation, under a failure criterion and an interface inventory both fixed before the substitution was performed; F1 and F2 were formulated after the evaluation (Section 11.2).

## 10.1 Comparative Capability Coverage

The comparison asks whether capabilities documented by independently developed platforms fit the ten domains without redefining a domain or repeatedly contradicting its boundaries. Table 4 compares four commercial enterprise AI platforms against the ten capability domains using publicly available vendor documentation, with a documentation snapshot date of 15 August 2026. [@azure-ai;@vertex-ai;@bedrock;@watsonx] Coverage is rated against the responsibilities of each domain in Table 1; ● requires firmly documented first-party coverage of more than half of those responsibilities, excluding separately licensed or billed adjacent products; ratings reflect documented coverage, not product quality or maturity. The rubric was fixed before assessment and applied per cell before cross-platform comparison; the artifact records source, access date and rationale for all 40.

::: {custom-style="Caption"}
**Table 4.** Capability coverage of four commercial enterprise AI platforms — Amazon Bedrock, Microsoft Foundry, Google Vertex AI and IBM watsonx — assessed from published vendor technical documentation. ● substantial, ◐ partial.
:::

| Capability domain | Bedrock | Foundry | Vertex AI | watsonx |
|:--------------------|:----:|:----:|:----:|:----:|
| Developer Experience | ● | ● | ● | ● |
| AI Runtime | ● | ● | ● | ● |
| Model Services | ● | ● | ◐ | ● |
| Knowledge Services | ● | ● | ● | ◐ |
| Agent Services | ● | ● | ● | ● |
| Governance | ◐ | ● | ◐ | ● |
| Security | ● | ● | ● | ● |
| Evaluation | ● | ● | ● | ● |
| Operations | ● | ● | ● | ● |
| Platform Management | ● | ● | ● | ● |

First, capability absence is not what distinguishes these platforms. Thirty-six of the forty ratings are substantial and four partial: Governance on two platforms, which document policy and approval but not risk classification or in-platform compliance, and audit only in part; Model Services on Vertex AI, where provider abstraction, routing and fallback are only partial; and Knowledge Services on watsonx, which documents no graph or structured retrieval and documents refresh and metadata filtering only in part.

Second, where the platforms differ, the observed difference is one of boundary placement rather than coverage: a qualitative reading, not a rated cell, shows cost treated as a routing input in one architecture and an observability concern in another.

Third, no examined platform supplies a complete provider-independent frame, and the comparison evidences descriptive applicability rather than optimality: independently developed architectures map onto the proposed domains, but that does not establish these boundaries are preferable to every alternative. Against the falsification conditions, no completeness failure occurred — the first-party capabilities identified in the reviewed documentation were placed without redefining a domain. Nor did the comparison reveal a repeated boundary contradiction, though the margin is narrower than the ratings suggest: cost placement is one disagreement with the choice adopted here, isolated rather than repeated, and already dual-owned.

## 10.2 Documentary Triangulation

Unlike Sections 9 and 10.1, which exercise the domains, the documentary check asks whether the architectural propositions underlying the decomposition are corroborated by sources outside this work, and how strongly. Six propositions are assessed: capability-based organization (P1), technology independence (P2), explicit boundaries and interfaces (P3), execution-path assurance (P4), feedback relationships (P5), and ownership and lifecycle (P6).

Six sources were purposively selected in two families. The governance family — the NIST AI Risk Management Framework (AI RMF) with its Generative AI (GenAI) Profile, the EU AI Act, and ISO/IEC 42001 [@nist-airmf;@nist-genai-profile;@eu-ai-act;@iso42001] — specifies what AI systems and organizations must govern, monitor and control. The structural family — IBM's Generative AI Capability Model, the Enterprise AI Operating Framework, and Lu et al.'s taxonomy and reference architectures [@ibm-genai-capability;@eaiof;@lu-taxonomy;@lu-fm-systems-ra;@lu-agent-ra] — describes how AI capabilities or systems are structured, and so bears more directly on the architecture of a platform.

Table 5 uses a three-level rubric: ● where a source states or operationalizes a proposition; ◐ where it supports part of it, implies it, or applies it to a narrower unit than the shared platform; ○ where it does not engage it. The unit of support matters: a source that requires human oversight, monitoring or lifecycle management of an AI system or an organization receives ◐, not ●, because it does not state the proposition as a property of shared-platform capabilities; structural sources receive ● only where they state or operationalize the proposition itself. The rubric was fixed before assessment and applied to each source independently before cross-source comparison; it and the 36 ratings, each with supporting text, locator and rationale, are in the artifact.

The sources were purposively selected rather than sampled, so the ratings claim no literature coverage, and all six were consulted in the versions available on 31 August 2026. The propositions were extracted after the architecture was built, so the check can corroborate them but cannot establish that an alternative decomposition would fail. This is triangulation rather than independent validation: R4–R8 and R12 cite the NIST and EU AI Act sources, so where these corroborate a proposition they partly restate an input to it. The structural family is largely independent — IBM's model and the Enterprise AI Operating Framework are cited by no requirement, the Lu et al. taxonomy by R1 — and carries most of the check's independent weight; Section 10.1 remains the more independent external evidence.

::: {custom-style="Caption"}
**Table 5.** Documentary triangulation of six architectural propositions against six sources outside this work. ● states or operationalizes the proposition; ◐ supports part of it, implies it, or applies it to a narrower unit than the shared platform; ○ does not engage it. P1 capability-based organization; P2 technology independence; P3 explicit boundaries and interfaces; P4 execution-path assurance; P5 feedback relationships; P6 ownership and lifecycle.
:::

| Source | P1 | P2 | P3 | P4 | P5 | P6 |
|:--------------------|:----:|:----:|:----:|:----:|:----:|:----:|
| NIST AI RMF and GenAI Profile | ○ | ◐ | ◐ | ◐ | ◐ | ◐ |
| EU AI Act | ○ | ◐ | ◐ | ◐ | ◐ | ◐ |
| ISO/IEC 42001 | ○ | ◐ | ◐ | ◐ | ◐ | ◐ |
| IBM GenAI Capability Model | ● | ◐ | ◐ | ● | ◐ | ◐ |
| Enterprise AI Operating Framework | ● | ● | ● | ● | ◐ | ● |
| Lu et al. reference architectures | ◐ | ◐ | ◐ | ● | ◐ | ○ |

Three results stand out. First, the distinction between the families is visible in the ratings: only the structural sources fully corroborate any proposition, because the governance family states obligations for AI systems and organizations rather than properties of platform capabilities, and the Enterprise AI Operating Framework alone fully corroborates technology independence (P2) and capability ownership and lifecycle (P6). Second, execution-path assurance (P4) is the best corroborated, but without an agreed placement: the structural sources place controls at a model gateway, at input and output boundaries, and at agent action points — all on the execution path, but at no single location. This supports D3's requirement that an architecture state where each control is applied. Third, feedback relationships (P5) receive only partial support: the governance sources require feedback as process, and the structural sources each document at most a single loop. The three runtime feedback relationships of Section 7 are therefore neither contradicted nor supplied by any source.

Two findings qualify the contribution. The capability characteristics stated by the Enterprise AI Operating Framework — reusability, governance as a unit, versioned evolution behind a stable interface — parallel the boundary criteria used here, so those criteria are corroborated rather than introduced by this work, although, among the sources examined, none provides the same derivation from requirements to capability boundaries. Only two sources, neither peer-reviewed, organize a platform by capability, so that proposition is corroborated thinly. Against the falsification conditions, the check produced no repeated boundary contradiction: the one substantive divergence, IBM grouping assurance by the asset protected, not by concern, is a genuine alternative but a single instance.

## 10.3 Technology Substitution Against a Reference Instantiation

The architecture has been instantiated through a set of reference implementations spanning six of the ten capability domains — Developer Experience, AI Runtime, Model Services, Governance, Security and Evaluation — realizing the responsibilities described in Sections 5 and 6. A single guardrail component realizes both Governance and Security, so these six domains present five distinct interface surfaces, and the surface is the unit the experiment holds fixed. Model Services is realized as a gateway reaching seven commercial and self-hosted model providers through one provider-neutral service-provider interface. The experiment tests one prediction of the proposed Model Services boundary: replacing its underlying technology should require no interface change outside that domain. Any change crossing the boundary is failure.

**Design.** A hosted commercial realization of Model Services was replaced with a self-hosted one. The substitution was deliberately heterogeneous — different wire protocol, deployment topology and authentication — while the four neighboring interface surfaces were held fixed. Both realizations already existed behind the gateway's service-provider interface, so the test measures whether switching realizations stays contained, not the cost of writing a new one. The failure criterion, the permitted within-domain changes and a SHA-256 inventory of the neighboring surfaces and Model Services' outward contract, across 111 files, were fixed before the substitution was executed; the artifact retains them with their digests.

**Result: the change stayed inside Model Services; the failure condition was not met.** All five interface surfaces were byte-identical after the substitution, no file behind the four neighboring surfaces was modified, and the two neighboring test suites that exist passed unchanged (94 and 596 tests). The complete change footprint was one configuration file inside Model Services. A separate capability-discrimination check confirmed that an embeddings request to a provider declaring none is rejected through the existing capability declaration and error type, without requiring a consuming-domain special case. The substitution also surfaced one within-domain consequence, caught by that domain's own invariant: a self-hosted realization has no per-token vendor price, and the cost catalog distinguishes an unpriced model from a free one — resolved inside Model Services by explicit zero-cost catalog entries, so that a self-hosted route reports zero vendor spend by declaration rather than by omission.

**Measurement check.** To verify that the zero-change result did not reflect an insensitive measurement, a separately frozen negative control planted one realization-specific dependency across the Model Services–AI Runtime boundary. The unchanged inventory procedure detected it as one changed AI Runtime interface file, while the other four surfaces remained byte-identical. Before the manipulation, every inventory digest reproduced the F3 post-substitution state recorded 17 days earlier.

**What this establishes.** The result supports, but does not establish generally, the claim that the capability boundaries proposed here contain technology-specific change. The negative control establishes only that the interface-change measurement discriminates a known boundary violation from the zero-change F3 result; it does not provide additional evidence that the decomposition itself is correct. It is one substitution in one domain of a property E2 asserts of all ten, and the reference implementations were developed by the author using the proposed boundaries, so a favorable outcome is in part a statement about how that instantiation was written. Three further candidates were screened and none met the protocol's conditions, so the single substitution reflects the reach of this instantiation rather than the limit of effort; the screening is recorded in the artifact. The test is therefore an implementation-based falsification test of an architectural prediction rather than independent validation; unlike the commercial and documentary assessments, it is evaluated against an author-developed implementation rather than third-party evidence. Two protocol deviations — the commercial realization exercised through contract tests rather than a live call, and the end-to-end path verified at the Model Services contract rather than through Developer Experience — are recorded in the artifact rather than absorbed. A controlled comparison against an alternative architecture, as in the modifiability experiment of Cobaleda et al., [@cobaleda] would be stronger evidence and is the natural next experiment.

**Relation to existing methods.** Unlike conformance checking, [@bucaioni] the test here perturbs a realization and measures whether the resulting change crosses the declared capability boundary. Unlike propagation-cost and decoupling-level metrics, which estimate potential change propagation from static dependency structure, [@maccormack;@mo-decoupling] and scenario-based modifiability analysis, which predicts it, [@alma] this test measures the observed interface-change footprint of one specific heterogeneous realization change. Where the closest contemporary work substitutes the execution substrate beneath a fixed workflow and reports output equivalence, [@gopinath-substrate] the unit here is a capability boundary and the measured outcome is cross-boundary interface change rather than output consistency. The procedure is also reusable on an existing platform: fix a failure criterion and a digest inventory of the neighboring interface surfaces, substitute one realization, and count the files changed outside the domain; a non-zero count locates the dependency that crosses the boundary, as the negative control illustrates.

# 11 Discussion

## 11.1 Evidence Synthesis

The three assessments answer different questions. The commercial comparison tests fit: independently developed platforms map onto all ten domains without a domain being redefined or a boundary repeatedly contradicted. The documentary triangulation tests corroboration, separating established ideas from those more specific to this work. The substitution tests behavior under change: one Model Services substitution stayed within its boundary, and a negative control showed the measurement detects a planted violation. Together these support the coherence, descriptive applicability and empirical testability of the architecture, while stopping short of claiming optimality or enterprise effectiveness.

## 11.2 Limitations and Threats to Validity

The work has five principal limitations. **First, industrial grounding is not independent validation.** The architecture is informed by industrial implementation work undertaken by the author, but confidentiality prevents organization-specific evidence from being reported; that grounding is therefore treated as design provenance rather than independent empirical validation.

**Second, a single researcher conducted the derivation and evaluation, introducing interpretive bias.** The division of cost between Model Services and Operations, and the retention of Platform Management against two criteria favoring a split, are judgment calls. The stated criteria, the derivation record and the retained evidence make them inspectable, but do not remove the threat of researcher bias.

**Third, the commercial comparison is a time-bounded documentary assessment, not an evaluation of deployed platforms.** Its ratings reflect capabilities documented by the 15 August 2026 snapshot, not product quality, maturity or operational effectiveness; they were assigned by the author, and the platforms evolve rapidly. A re-check against Table 1, using only evidence available by the snapshot date, raised six ratings that had been scored against an earlier domain definition or on weaker sources, and lowered one. Domain definitions differ in breadth, so cross-domain comparisons should be read qualitatively; access dates and per-cell evidence are retained for reassessment.

**Fourth, the documentary check is triangulation rather than independent validation.** The reasons are given in Section 10.2, and all 36 ratings were the author's own. Four of the six sources were read in full, the EU AI Act verbatim only for Articles 9 and 14, and ISO/IEC 42001 from its clause and Annex A structure, with lower confidence. Consistency re-checks changed fourteen ratings where the rubric had been applied unevenly. The first two falsification conditions were formulated after the evaluation rather than in advance, so F1 and F2 organize observed evidence rather than constitute prospective tests; F3's failure criterion and interface inventory, by contrast, were fixed before the substitution.

**Fifth, the ten-domain granularity is an architectural judgment rather than a uniquely determined decomposition.** The boundary criteria constrain the design space but permit alternatives. [@angelov]

The evaluation therefore establishes internal consistency, documented capability coverage across the examined platforms, external corroboration of selected architectural propositions and one bounded containment result; it establishes neither optimality nor effectiveness in practice. The negative control establishes sensitivity of the containment measurement to a planted boundary violation, but does not remove the limitation that the instantiation was developed by the author of the boundaries (Section 10.3), which the future work in Section 12 is intended to address.

## 11.3 Comparison with Existing Approaches

The closest examined comparator, the Enterprise AI Operating Framework, also organizes a platform into technology-independent capabilities with stated responsibilities, boundaries, ownership and guardrails. [@eaiof] This work therefore does not claim capability-based organization or technology independence as novel. The distinction is that the proposed decomposition is derived and evaluated as a set of architectural boundaries: twelve requirements are mapped to ten domains using explicit criteria of independent substitutability, ownership and assessment; alternative decompositions are examined against those criteria; and the relationships among the resulting domains are specified. Among the sources examined, none provides that derivation (Section 10.2).

This distinction has practical consequences. The architecture provides a basis for deciding where a new responsibility belongs and whether it warrants a separate capability boundary, and for testing whether changing the technology that realizes one capability propagates change into others. The first two questions are addressed through requirements traceability and the boundary criteria; the third is made empirically testable through boundary containment under substitution. In practice, Table 1 serves as a coverage checklist for assessing a platform or vendor offering, as Section 10.1 does for four; the three boundary questions of Section 5 decide where a new responsibility belongs; and the containment procedure of Section 10.3 can be run before adopting a new model provider, showing whether the change stays inside Model Services or locating the dependency that does not.

The most distinctive methodological contribution is this treatment of boundary containment as an architectural property that can fail. Contract-centered work already frames an architectural property as a falsifiable hypothesis but leaves it untested, [@liu-contract] and architecture-conformance checking is established. [@bucaioni] Here, a materially heterogeneous realization is substituted under a failure criterion and interface inventory fixed before execution, and cross-boundary interface change is measured as the outcome. The Model Services experiment is one bounded demonstration of that method, not evidence that all ten boundaries will behave similarly.

The resulting value is therefore not another catalog of enterprise AI technologies, but a traceable and testable basis for designing capability boundaries intended to remain stable as their implementation technologies change.

# 12 Conclusion

This paper derived ten capability domains for shared enterprise AI platforms from twelve requirements and explicit boundary criteria, making execution-path assurance, feedback relationships and ownership explicit. Technologies are implementation choices; this work proposes capability responsibilities, interfaces and ownership as a more stable basis for architectural commitments. Evaluation combined commercial-platform comparison, documentary triangulation and a heterogeneous substitution test, which observed no cross-boundary interface change for the Model Services substitution. Future work should evaluate the boundaries with independent practitioners, extend substitution testing to further capability domains and independently developed instantiations, and extend evaluation to additional enterprise deployments where operational evidence can be reported.

**Data availability.** The replication package, including the evidence registers behind Tables 4 and 5 and the frozen protocol, interface inventories, results and negative control of the substitution experiment, is openly available under CC BY 4.0 at <https://doi.org/10.5281/zenodo.22975770>.

**Acknowledgment.** The author thanks Matteo Esposito for reviewing the manuscript and providing helpful feedback. OpenAI ChatGPT and Anthropic Claude were used for drafting and language revision; the author reviewed all AI-generated content and retains full responsibility for the research and conclusions.

# References

<!--REFERENCES-->
