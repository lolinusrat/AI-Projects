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
***Abstract*—** Enterprise organizations are moving from isolated artificial intelligence experiments to platforms that must support many AI-enabled applications across multiple business domains. Many architectures currently guiding that transition are technology-centric: they are expressed in terms of specific model providers, orchestration frameworks, vector stores and vendor platform services, all of which change on a timescale far shorter than the enterprise systems that depend on them. The result is architectural churn, duplicated engineering effort and governance that is retrofitted rather than designed. This paper proposes a technology-neutral reference architecture for enterprise AI platforms organized around reusable architectural capabilities rather than implementation technologies. Following a design science method, twelve platform requirements are derived from practice and the literature, a capability model of ten domains grouped into consumption, execution, assurance and sustainment concerns is developed, and each domain is specified by purpose, responsibilities, interfaces and dependencies. From the capability model follow a layered reference architecture, a capability interaction model that makes the request path and its feedback loops explicit, and a federated operating model assigning ownership. The architecture is demonstrated through three representative enterprise scenarios — a knowledge assistant, an agentic workflow with human approval, and AI-assisted software engineering — and evaluated against eight criteria including requirements coverage, technology independence, extensibility and governance support, with a comparative assessment against four commercial enterprise AI platforms. That capabilities outlast the technologies realizing them is also argued by capability-oriented practitioner frameworks; the contribution here is the derivation and evaluation of the decomposition itself — explicit boundary criteria, traceability from requirements to domains, assurance placed on the execution path, and a reproducible comparison against commercial platforms.
:::

::: {custom-style="Abstract"}
***Index Terms*—** Enterprise AI platform, Reference architecture, Capability model, Software architecture, Platform engineering, AI governance, Design science.
:::

# 1 Introduction

Enterprise artificial intelligence follows a recognizable progression: individual teams experiment with foundation models, departments build assistants, and the organization then discovers it is operating dozens of AI-enabled applications, each with its own model integrations, prompt libraries, retrieval pipelines, evaluation scripts and security controls. Rapid experimentation becomes duplicated engineering effort and an increasingly complex operational estate. [@amershi-se4ml;@sculley;@nahar]

The response is usually to build a platform, following the trajectory platform engineering established in conventional software delivery. [@skelton-pais;@cncf-platforms] The difficulty is not the decision to build a platform but the architecture chosen for it.

Many published and vendor-supplied enterprise AI architectures are technology-centric. They are drawn as arrangements of named products: a specific model provider, a particular orchestration framework, a chosen vector database, a managed agent service. Such architectures are useful and often necessary as implementation documents, but they are unstable as architectural descriptions. Foundation models are superseded quickly, and the agent and orchestration patterns built on them continue to proliferate. [@liu-agent-patterns] Retrieval technology alone has already passed through vector search, graph-based retrieval and hybrid approaches in a short period. [@lewis-rag;@edge-graphrag] An architecture whose structure is defined by these choices must be redrawn whenever they change, and the accumulated architectural knowledge is discarded with it.

This paper takes a different starting point. The stable element of an enterprise AI platform is not the technology that implements it but the *capability* it provides: model inference is a capability that a commercial API and a self-hosted server both realize, as vector retrieval is one that several database products realize. Organizing the architecture around capabilities allows technologies to be substituted without redrawing the architecture, and allows architectural review, capability assessment and roadmapping to proceed on a stable basis.

This leads to the research question addressed here.

**Research Question.** How should enterprise AI platforms be architected around reusable capabilities rather than rapidly changing implementation technologies?

**Scope.** This paper addresses the architecture of enterprise AI platforms: the shared services on which many AI-enabled applications depend. It does not propose new models, retrieval algorithms, orchestration frameworks or agent architectures, and it does not evaluate commercial products beyond assessing their capability coverage.

## 1.1 Contributions

This paper makes three contributions.

**C1 — Capability derivation and boundaries.** A practice-informed and literature-grounded derivation of what an enterprise AI platform must provide, with explicit boundary criteria: twelve platform requirements consolidated from recurring architectural concerns identified in enterprise practice and the software engineering literature, and ten capability domains grouped into consumption, execution, assurance and sustainment concerns, each specified by purpose, responsibilities, interfaces and dependencies. Domain boundaries follow stated criteria — independent substitutability, ownership and assessment — and the derivation is traceable from requirements to capability domains (Sections 3 to 5).

**C2 — Architectural relationships.** A technology-neutral reference architecture that specifies domain interfaces and dependencies, the architectural decisions that shape them, the placement of assurance on the request path, the runtime feedback relationships among domains, and a federated operating model assigning capability ownership. The architecture is designed to remain stable as the technologies realizing each capability change (Sections 6 to 8).

**C3 — Evaluation.** Evidence for requirements coverage, technology independence, extensibility and cross-context applicability, obtained through requirements-to-capability traceability, three representative enterprise scenarios exercising the architecture without depending on any proprietary implementation, and a reproducible capability-coverage comparison of four commercial enterprise AI platforms scored against a predefined rubric, structured as an evaluation against eight criteria (Sections 9 and 10).

# 2 Related Work

Five bodies of work bear on the architecture of enterprise AI platforms. Each contributes something necessary; none resolves the architectural questions this paper addresses.

## 2.1 Reference Architectures

Reference-architecture research provides methods for analyzing, documenting and empirically grounding reusable architectural knowledge. [@angelov;@cloutier;@galster] This work adopts those principles while using capability domains rather than implementation components as the unit of description, and demonstrating through representative scenarios rather than a single proprietary instantiation.

## 2.2 Enterprise AI Platforms

The major cloud providers offer enterprise AI platform products — Microsoft Azure AI Foundry, Google Vertex AI, Amazon Bedrock and IBM watsonx among them — each bundling model access, retrieval, agent orchestration, evaluation and governance to varying degrees. [@azure-ai;@vertex-ai;@bedrock;@watsonx] These products encode substantial architectural knowledge, and any enterprise platform is likely to be built on one or more of them. Two properties limit their value as reference architectures. Their capability boundaries are drawn to suit the provider's commercial surface rather than the enterprise's architectural concerns, so capabilities that the enterprise must govern as one thing are split across services, and capabilities the enterprise treats as distinct are merged. And they are, by construction, only partly technology-neutral: individual capabilities may span providers — governance over third-party models, or policy screening across clouds — but no single vendor architecture supplies a complete provider-independent frame.

A further body of practitioner work moves beyond individual vendor services toward capability-oriented enterprise AI models. IBM's Generative AI Capability Model organizes enterprise generative AI capabilities into hierarchical capability groups and maps them to platform realizations, [@ibm-genai-capability] while the Enterprise AI Operating Framework defines technology-independent reference models, an enterprise AI reference architecture, reusable platform capabilities, and governance, operating-model and lifecycle concerns. [@eaiof] These efforts establish that technology independence, capability-based organization, explicit responsibilities and cross-cutting governance are not themselves novel. What remains less established is an explicit criterion for deriving shared-platform capability boundaries, the positioning of assurance and feedback relationships on the execution path, and evaluation of the resulting decomposition against independent commercial implementations.

## 2.3 MLOps and Model Lifecycle

MLOps provides architectures and practices for data preparation, training, validation, deployment, monitoring and versioning of machine learning models, [@kreuzberger] building on the recognition that machine learning systems accrue distinctive forms of technical debt. [@sculley] Lifecycle tooling in this space is widely adopted. [@kubeflow;@mlflow] Its unit of analysis is principally the model and its lifecycle; model cards similarly document individual models rather than the shared platform surrounding them. [@mitchell-cards] Enterprise AI platforms additionally require governed retrieval, agent execution, request-path policy enforcement, developer-facing capabilities and an independently managed platform lifecycle.

## 2.4 AI Engineering and Software Engineering for AI

Software engineering research has established distinctive engineering, collaboration and architectural concerns in AI-enabled systems. [@amershi-se4ml;@bosch;@martinez-fernandez;@nahar;@ozkaya;@serban] Architectural treatments are emerging: Gorton et al. survey software architectures for AI systems and identify open challenges, [@gorton] and Lu et al. offer a taxonomy of foundation-model-based systems through an architectural lens. [@lu-taxonomy] Lu et al. also propose pattern-oriented reference architectures for foundation-model-based systems and agents, addressing evolving architectural boundaries and responsible-AI concerns and evaluating the agent architecture against two real-world systems. [@lu-fm-systems-ra;@lu-agent-ra] Their unit of analysis is the individual foundation-model-enabled system or agent rather than the shared enterprise platform considered here. This work establishes that AI-enabled systems raise distinct architectural concerns. It does not yet consolidate those concerns into a reference architecture for the shared platform on which many such systems depend.

## 2.5 Platform Engineering and Internal Developer Platforms

Platform engineering supplies the organizational and architectural model this paper builds upon: a platform team providing reusable, self-service capabilities to stream-aligned product teams. [@skelton-pais] The CNCF platforms working group articulates platform-as-a-product framing and capability maturity, [@cncf-platforms] and evidence links platform capability to delivery performance. [@forsgren] Domain-driven design contributes the treatment of capability boundaries and ownership, [@evans-ddd] and established architecture practice contributes views, quality attributes and evaluation methods. [@bass;@iso42010;@clements-views;@kruchten;@kazman-atam] What this literature does not provide is the AI-specific capability set: retrieval over governed enterprise knowledge, agent execution with tool permissions, model routing across providers, evaluation as a continuous platform service, and policy enforcement on every inference request.

## 2.6 Gap

Taken together, the literature supplies the method for building reference architectures, the organizational model for platforms, the lifecycle for models, and mounting evidence that AI-enabled systems are architecturally distinctive. The gap is therefore not the absence of enterprise AI capability models or technology-independent reference architectures. What remains insufficiently established is how shared-platform capability boundaries should be drawn using explicit architectural criteria, how execution-path assurance and feedback relationships should be represented across those boundaries, and whether the resulting decomposition remains useful across heterogeneous workloads and independently developed vendor platforms. This paper addresses that narrower gap.

# 3 Research Method

The work follows a design science research method, which is appropriate because the objective is to construct and evaluate an artifact — here a reference architecture — rather than to test a hypothesis about an existing phenomenon. [@hevner;@peffers] The method proceeds through six activities, shown in Fig. 1.

::: {custom-style="Figure"}
![](media/figure0_method.png){width=4.25in height=1.37in}
:::

::: {custom-style="Caption"}
**Fig. 1.** Design science research process followed in this work. Each activity consumes the output of the previous one; evaluation feeds back into the capability model and reference architecture.
:::

**Problem identification.** The problem was characterized from two complementary sources: the software engineering literature on AI-enabled systems (Section 2) and recurring architectural concerns observed through enterprise architecture practice. The practice-informed concerns included capability modeling, model and retrieval integration, agentic execution, evaluation, governance and security, architecture decisions, and platform evolution.

**Requirements definition.** Recurring concerns from the literature and enterprise practice were normalized into implementation-independent requirement statements. Overlapping concerns imposing the same architectural responsibility were consolidated, while product-specific mechanisms were generalized to the capability they required. The derivation was analytical rather than a systematic literature review; the resulting requirements are therefore a practice-informed synthesis rather than an exhaustive empirical taxonomy.

**Capability model construction.** Capabilities were identified by grouping requirements according to the architectural concern they address, then consolidated into domains at a granularity that is coarse enough to remain stable and fine enough to assign ownership. Domain boundaries follow the principle that a capability domain should be independently substitutable, independently ownable and independently assessable.

**Reference architecture derivation.** The reference architecture arranges the capability domains into layers according to their dependency relationships, and records the architectural decisions that shape the arrangement.

**Demonstration.** The architecture is exercised against three representative enterprise scenarios chosen to span the principal enterprise AI workload types (Section 9). Representative scenarios are used rather than a single proprietary implementation so that the demonstration can be reproduced and inspected independently, following the guidance that reference architectures should be demonstrated across the class of systems they target rather than a single instance. [@angelov;@galster]

**Evaluation.** The architecture is evaluated against eight criteria (Section 10) using scenario-based analysis in the tradition of architecture evaluation methods, [@kazman-atam] supplemented by a comparative capability-coverage assessment of four commercial platforms. Commercial-platform coverage is assessed against predefined domain criteria using publicly available vendor documentation, with individual ratings and evidence retained in the accompanying research artifact. Threats to validity are discussed in Section 11.

# 4 Enterprise AI Platform Requirements

Twelve requirements consolidate what enterprise AI platforms must provide. Each is stated in technology-neutral terms and is traceable to recurring practice and literature concerns.

**R1 — Multi-model support.** The platform must provide access to multiple foundation models from multiple providers, including self-hosted models, and permit substitution without changes to consuming applications. Direct integration with individual providers creates coupling that impedes substitution and uniform control. [@lu-taxonomy]

**R2 — Enterprise knowledge access.** The platform must provide retrieval over enterprise knowledge, spanning unstructured documents, structured records and relationships, with metadata filtering and citation of sources. [@lewis-rag;@edge-graphrag;@hogan]

**R3 — Agent execution.** The platform must support autonomous and semi-autonomous execution: planning, tool invocation, memory, reflection and multi-agent collaboration, within enforced limits. [@liu-agent-patterns;@yao-react;@wooldridge]

**R4 — Human accountability.** The platform must support configurable human approval for high-risk actions, and must represent the approving human as a participant in the workflow rather than as an interface concern. [@eu-ai-act;@nist-airmf]

**R5 — Policy enforcement on the request path.** Assurance controls — including authentication, authorization, model approval, usage policy and output controls — must be applied during execution rather than assessed only periodically. This operationalizes the continuous governance and risk-management controls expected for deployed AI systems. [@nist-airmf;@nist-genai-profile] Governance beside the request path is advisory; governance on it is enforcement.

**R6 — Security across AI-specific attack surfaces.** The platform must address prompt injection, data leakage, model abuse, tool misuse and indirect prompt attacks, in addition to conventional application security. [@nist-genai-profile;@nist-adversarial-ml]

**R7 — Continuous evaluation.** The platform must provide evaluation as a reusable service spanning offline and online assessment of correctness, groundedness, safety, cost and business outcomes, rather than application-specific scripts. [@amershi-se4ml;@nist-genai-profile]

**R8 — AI-specific observability.** The platform must capture AI-specific execution context — including model selection, token usage, tool execution, policy decisions, evaluation signals and, where appropriate and permitted, prompts and retrieved evidence — in addition to conventional telemetry. [@nist-genai-profile;@otel-genai]

**R9 — Developer experience.** The platform must provide a consistent programming model — SDKs, APIs, templates, local development and testing utilities — such that product teams consume capabilities rather than reimplement them. [@skelton-pais;@forsgren]

**R10 — Cost transparency and control.** Cost-aware model selection is an established mechanism for managing the cost–performance trade-off. [@dekoninck-routing] Extending it to enterprise operation, the platform must account for consumption at the level of requests, tenants and applications, and support routing and quota decisions informed by cost.

**R11 — Platform lifecycle.** The platform must be independently versionable, releasable and evolvable, so that new capabilities can be adopted without coordinated changes across consuming applications. [@sculley;@cncf-platforms]

**R12 — Auditability and traceability.** For any AI-assisted outcome, the platform must be able to reconstruct which participants contributed, on what evidence, under which policy, and with what human involvement. [@eu-ai-act;@nist-airmf;@nist-genai-profile]

Requirements R1 to R3 concern execution, R4 to R7 concern assurance, R8 and R10 to R12 concern sustainment, and R9 concerns consumption. This grouping is the origin of the four concerns used in the capability model.

# 5 Enterprise AI Platform Capability Model

The capability model is the central contribution of this paper. It comprises ten capability domains grouped into four concerns, shown in Fig. 2.

::: {custom-style="Figure"}
![](media/figure1_capability_model.png){width=4.25in height=2.43in}
:::

::: {custom-style="Caption"}
**Fig. 2.** Enterprise AI platform capability model. Ten capability domains grouped by the concern they address: how teams consume the platform, how requests are executed, how the organization gains confidence in results, and how the platform is sustained.
:::

A capability domain is a coherent set of platform responsibilities that can be substituted, owned and assessed independently. These criteria also define the domain boundaries: responsibilities remain together where they share substitution, ownership and assessment concerns, and separate where those concerns diverge. The domains are deliberately named for what they provide rather than how they are built: *Model Services* rather than a named model gateway product, *Knowledge Services* rather than a vector database.

For example, Model Services represents model inference and hosting independently of whether they are realized through commercial APIs or self-hosted servers, and Knowledge Services abstracts vector, graph and hybrid retrieval technologies alike.

Each domain is specified by purpose, responsibilities, interfaces, dependencies and requirements in Table 1. The architectural distinctions that shape the decomposition are as follows.

**Developer Experience** makes every other domain consumable through a stable programming model. Where the SDK is harder to use than the underlying provider API, teams bypass the platform and its governance with it.

**AI Runtime** coordinates execution across model, knowledge and agent services and provides the common execution point through which policy is enforced and observability and evaluation hooks are applied uniformly. It remains independent of any individual model provider or orchestration framework.

**Model Services** abstracts governed model access. Model substitution is a configuration decision within this domain, never a change in consuming applications, which is where R1 is discharged.

**Knowledge Services** provides governed retrieval as a shared capability. Permissions are applied at query time rather than filtering results afterwards, and citations must be sufficient to reconstruct the evidence for an answer.

**Agent Services** bounds autonomy by declared tool permissions and execution limits.

**Governance** operates independently of application logic and sits on the request path, discharging R5 and, with Operations, R12.

**Security** places controls in platform services rather than application code, with access decisions made per request rather than inherited from a network perimeter. [@nist-800-207]

**Evaluation** is continuous rather than a release gate and spans the lifecycle rather than the model alone, discharging R7 and supplying the evidence Governance requires.

**Operations** captures AI-specific telemetry that conventional infrastructure monitoring cannot. Model Services owns request-level consumption accounting and cost-aware routing, while Operations aggregates platform-level cost, utilization and capacity telemetry, discharges R8, and supplies the signals on which Evaluation and Governance depend.

**Platform Management** sustains the platform as a product with its own lifecycle, discharging R11 and enabling platform evolution without coordinated application change.

::: {custom-style="Caption"}
**Table 1.** Capability domains: purpose, principal responsibilities, key dependencies and the requirements each principally discharges.
:::

| Capability domain | Purpose | Principal responsibilities | Depends on | Req. |
|:-----------|:---------------------|:-------------------------------|:-------------|:----|
| Developer Experience | Consumption with minimal friction | SDKs, APIs, templates, local development, testing | All execution; Eval | R9 |
| AI Runtime | Coordinate workload execution | Prompt execution, orchestration, context, execution state, approval | Model, Knowledge, Agent; Gov; Sec | R3, R4 |
| Model Services | Governed model access | Registry, provider abstraction, routing, fallback, accounting | Sec; Gov; Ops | R1, R10 |
| Knowledge Services | Governed enterprise retrieval | Ingestion, indexing, vector and graph retrieval, citation | Sec; Gov; Eval | R2 |
| Agent Services | Bounded autonomous execution | Planning, tools, agent memory, reflection, collaboration | Sec; Gov; Eval | R3 |
| Governance | Keep AI use within policy | Policy, approval, risk classification, audit, compliance | Sec; Ops | R5, R12 |
| Security | Protect conventional and AI surfaces | Identity, authorization, secrets, data protection, tool permissions | Identity infra; Gov | R6 |
| Evaluation | Make AI quality measurable | Offline and online evaluation, groundedness, safety, outcomes | Ops; Knowledge | R7 |
| Operations | Observable, operable platform | Tracing, logging, metrics, alerting, cost and capacity | Infra; all execution | R8, R10 |
| Platform Management | Sustain the platform as a product | Tenancy, configuration, release, catalog, platform lifecycle | Ops; Gov | R11 |

# 6 Capability-Based Reference Architecture

The reference architecture arranges capability domains according to their dependency relationships (Fig. 3). Consumption, execution and sustainment form the principal structural layers, while assurance spans execution as a cross-cutting concern. The arrangement expresses dependency rather than a strict call sequence.

::: {custom-style="Figure"}
![](media/figure2_reference_architecture.png){width=4.25in height=2.55in}
:::

::: {custom-style="Caption"}
**Fig. 3.** Capability-based reference architecture. Applications consume capabilities through the developer platform; the runtime coordinates execution across model, knowledge and agent services; assurance spans execution as a cross-cutting concern; sustainment capabilities support the platform itself.
:::

Four architectural decisions shape the arrangement, stated here in the form of decision, rationale and consequence.

**D1 — Applications consume capabilities; they do not implement them.** *Rationale:* capabilities implemented independently within applications tend to be repeated across applications, with divergent quality and governance. *Consequence:* the developer experience domain becomes critical, because a platform that is harder to use than the raw provider API will be bypassed.

**D2 — The runtime is the single point of policy application.** *Rationale:* if governance is applied in several places it will be applied inconsistently; concentrating it at the runtime makes enforcement uniform and auditable. *Consequence:* the runtime must remain technology-neutral, since coupling it to a framework couples enterprise policy enforcement to that framework's lifecycle.

**D3 — Assurance capabilities span rather than sit beneath execution.** *Rationale:* governance, security and evaluation are cross-cutting concerns whose placement as a layer beneath execution would suggest they are invoked after it. *Consequence:* the architecture must specify where in the request path each control is applied, which Section 7 addresses.

**D4 — The platform is versioned independently of its consumers.** *Rationale:* an enterprise platform serving many applications cannot require coordinated change. *Consequence:* capability interfaces become contracts with compatibility obligations, and platform management becomes a first-class domain rather than an operational afterthought.

The layering places infrastructure at the base as an implementation concern. This is deliberate: which compute, storage, index and identity technologies realize the platform is precisely the class of decision the architecture is designed to leave open.

# 7 Capability Interactions

A layered diagram shows dependency but not behavior. Fig. 4 shows how capabilities collaborate to fulfill a request, including the feedback paths that a request-response view omits.

::: {custom-style="Figure"}
![](media/figure3_interactions.png){width=4.25in height=2.30in}
:::

::: {custom-style="Caption"}
**Fig. 4.** Capability interaction model. Solid edges show the request path; dashed edges show feedback. The feedback edges are as architecturally significant as the request path: governance decisions constrain the runtime, evaluation signals reach developers, and operational cost and capacity constrain model routing.
:::

On the request path, a request enters through the developer platform and is coordinated by the runtime, which invokes Security to establish identity and authorization and Governance to evaluate applicable policy, including risk classification and model approval, before consequential execution proceeds. The runtime assembles context, invoking Knowledge Services with the caller's permissions applied at query time, and Model Services to obtain inference from an approved model. Where the workload is agentic, Agent Services plan and invoke tools within declared permissions, and the runtime interposes human approval where policy requires it. Output passes through governance filtering before returning to the caller. Every step emits telemetry to Operations.

Three feedback paths complete the model, and they are the reason a purely layered view is insufficient.

**Governance to runtime.** Policy decisions are not only gates; they configure execution. A risk classification may restrict which models are permitted, require human approval, or narrow retrieval scope for a given request class.

**Evaluation to developer experience.** Evaluation results are of little use if they reach only a platform dashboard. Returned to developers as quality signals against their own applications, they close the loop between platform measurement and application improvement.

**Operations to model services.** Cost and capacity are architectural inputs, not merely reporting outputs. Routing decisions informed by observed cost and latency are the mechanism through which R10 is discharged at runtime rather than in a monthly review.

# 8 Enterprise Operating Model

An architecture of shared capabilities implies an organizational model, since capabilities that nobody owns are not maintained. Fig. 5 shows a federated model in which a platform team provides capabilities consumed by product teams. [@skelton-pais]

::: {custom-style="Figure"}
![](media/figure4_operating_model.png){width=3.35in height=1.64in}
:::

::: {custom-style="Caption"}
**Fig. 5.** Federated enterprise operating model. The platform team owns capabilities as products; product teams own business outcomes; governance accountability remains independent of the delivery decision being assured.
:::

The platform team owns the capability domains as products with published interfaces and compatibility obligations; product teams own business applications, domain prompts and outcome measures; each capability domain has a named owner accountable for its interface, roadmap and operational health; and governance accountability remains independent of the delivery decision being assured, so that the function assuring compliance is not the function delivering against a deadline.

# 9 Reference Scenarios

The architecture is demonstrated against three scenarios chosen to span the principal enterprise AI workload types: retrieval-centered, agentic with human accountability, and developer-facing. Representative scenarios are used in preference to a proprietary implementation so that the demonstration can be inspected and reproduced. Table 2 summarizes capability coverage.

## 9.1 Scenario 1 — Enterprise Knowledge Assistant

An employee asks a question spanning policy documents, prior decisions and structured records, answerable only from sources they are entitled to see, with citations.

The runtime assembles context and calls Knowledge Services, which executes hybrid vector and graph retrieval with the employee's permissions applied at query time and citations returned with results; [@lewis-rag;@edge-graphrag] Model Services routes to an approved model; Governance records the sources consulted; Evaluation assesses groundedness continuously in production.

The architecturally interesting property is that permission-aware retrieval is a platform capability rather than an application concern. Were each assistant to implement its own filtering, the enterprise would inherit inconsistent control implementations and make the auditability required by R12 substantially harder to enforce uniformly.

## 9.2 Scenario 2 — Enterprise Agentic Workflow with Human Approval

A supplier invoice exception requires investigation across several systems, a proposed resolution, and human approval before any financial commitment.

Agent Services plans the investigation and invokes tools from a registry with declared permissions; the runtime enforces execution limits and interposes an approval step, since the action is classified as high-risk. [@eu-ai-act] The approver is represented as a participant with authority, receiving the proposal together with its evidence and confidence rather than a recommendation to accept. Evaluation assesses trajectory quality and the rate at which approvers override proposals — a signal that distinguishes an agent that is useful from one that is merely active.

Human approval belongs in the runtime rather than in application code: an approval step implemented per application cannot be governed uniformly or evidenced consistently.

## 9.3 Scenario 3 — AI-Assisted Software Engineering

An engineering organization adopts AI assistance for code review, where suggestions must respect internal standards, must not leak proprietary code to unapproved providers, and must be measurable in their effect on delivery.

Model Services routes to models approved for source code, which may be self-hosted for confidentiality; Security enforces data classification so that restricted repositories reach only approved endpoints; Evaluation measures engineering outcomes such as defect escape rates, [@forsgren] complemented by AI-assistance measures such as suggestion acceptance, rather than model-level metrics alone.

The scenario stresses the domains that retrieval-centered workloads exercise least — routing under data-classification constraints, and evaluation against business rather than model metrics — and shows the architecture applies to internal engineering workloads, not only customer-facing assistants.

::: {custom-style="Caption"}
**Table 2.** Capability coverage across the three reference scenarios. ● principal, ○ supporting, – not exercised.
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

The architecture is evaluated against eight criteria derived from the requirements and from established architecture evaluation practice. [@kazman-atam;@bass] Evaluation is analytical and scenario-based; empirical evaluation through instantiation in an operating enterprise is future work, and Section 11 states this limitation plainly.

**E1 — Requirements coverage and internal consistency.** Every requirement in Section 4 maps to at least one capability domain, and every domain discharges at least one requirement (Table 1). This establishes traceability and internal consistency between the requirements and the resulting decomposition; it does not independently establish that the requirement set itself is complete. The three scenarios additionally exercise all ten domains.

**E2 — Technology independence.** No capability domain is defined by reference to a product, provider or framework. The architecture can be instantiated with commercial model APIs or self-hosted models, with vector or graph retrieval or both, and with any orchestration framework, without change to the capability structure. The test applied is substitution: for each domain, materially different realizations should be substitutable without requiring changes to the interfaces of other capability domains.

**E3 — Extensibility.** New capabilities can be added within a domain without restructuring the architecture — for example, adding a retrieval strategy within Knowledge Services, or an evaluation dimension within Evaluation. Adding an entirely new domain remains possible but should be rare; the four-concern grouping provides the criterion for where a new domain would belong.

**E4 — Reusability.** Capabilities are consumed by many applications, and the scenarios demonstrate three applications drawing on overlapping domains with no duplication of capability implementation. Reuse is architecturally enforced by D1 rather than left to team discretion.

**E5 — Governance support.** Governance is on the request path (D2, Section 7), with accountability independent of the delivery decision being assured (Section 8), and supported by an audit record assembled from Operations telemetry. The architecture supports the record-keeping, transparency and human oversight obligations that regulated settings impose. [@eu-ai-act;@nist-airmf]

**E6 — Security support.** Security spans identity, authorization, secrets, data classification and AI-specific surfaces including prompt injection and tool misuse, applied uniformly through platform services rather than per application. [@nist-genai-profile;@nist-adversarial-ml]

**E7 — Operational support.** Operations captures AI-specific telemetry sufficient to answer post-incident questions that infrastructure metrics cannot, and supplies the evidence on which both Evaluation and Governance depend.

**E8 — Developer experience.** The architecture makes consumption the path of least resistance, and D1 makes this a stated architectural obligation rather than an aspiration. The associated risk — that a poorly executed developer experience causes teams to bypass the platform — is recorded in Section 11.

## 10.1 Comparative Capability Coverage

Table 3 compares four commercial enterprise AI platforms against the ten capability domains using publicly available vendor documentation, with a documentation snapshot date of 15 August 2026. [@azure-ai;@vertex-ai;@bedrock;@watsonx] Coverage is rated substantial (●) where documented first-party capabilities address most responsibilities of the domain; partial (◐) where coverage exists but is narrower, fragmented or omits major responsibilities; and limited (○) where little first-party coverage of the domain is documented. Each rating is traced to its supporting documentation and rationale in the accompanying research artifact. For each platform and domain, official vendor documentation was assessed against the responsibilities in Table 1. Each platform-domain cell was rated separately against the predefined criteria before cross-platform comparison, and the artifact records the evidence source, access date and rationale for each of the 40 ratings. The assessment was performed by the author; potential single-rater bias is addressed as a threat to validity in Section 11. No domain was rated limited for any platform, so the third rating level is unused in the result reported here. The comparison assesses architectural capability coverage rather than product quality.

::: {custom-style="Caption"}
**Table 3.** Capability coverage of four commercial enterprise AI platforms, assessed from published vendor documentation against the rubric in Section 10.1. ● substantial, ◐ partial, ○ limited. Products assessed: Amazon Bedrock with AgentCore; Microsoft Foundry with Foundry Control Plane; Google Vertex AI / Gemini Enterprise Agent Platform; IBM watsonx.ai, watsonx.governance and watsonx Orchestrate. The assessment is a snapshot and concerns architectural coverage, not product quality.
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

Three observations follow. First, capability absence is not the distinguishing feature of these platforms. Thirty-one of the forty ratings are substantial and the remaining nine are partial; no domain is rated limited for any platform. Each examined platform documents at least partial coverage of all ten capability domains. The remaining partial ratings concentrate in governance and platform management, where the domain definitions enumerate the most responsibilities, and in knowledge services, where graph retrieval and citation-returning retrieval are documented by some vendors and not others.

Second, the platforms differ less in what they cover than in how they bound it. The same capability is packaged differently in each: agent reasoning is delegated to substitutable third-party frameworks by one vendor and supplied first-party by another; cost is treated as a routing input in one architecture and an observability concern in another; platform management appears as a fleet control plane in two and as a set of registry and quota APIs in the others. These are architectural choices, not feature gaps, and they are invisible to a coverage comparison that asks only whether a capability exists.

Third, capability boundaries follow each vendor's commercial surface. Individual capabilities do cross providers — governance over third-party models, policy screening across clouds, agent control regardless of where agents run — but no examined platform supplies a complete provider-independent frame. This is the practical argument for a technology-neutral capability model: it provides the common frame in which multi-provider portfolios can be described, assessed and governed, and in which differently packaged implementations can be compared at all. The comparison therefore provides evidence of descriptive applicability rather than optimality: the proposed domains provide a common frame into which independently developed platform architectures can be mapped, but the comparison does not establish that these boundaries are preferable to every alternative decomposition.

# 11 Discussion

## 11.1 Strengths

The commercial comparison provides external corroboration of the capability set: independently developed platforms map across all ten domains while differing materially in their service boundaries.

## 11.2 Limitations and Threats to Validity

Four limitations should be stated plainly.

**Analytical rather than empirical evaluation.** The architecture is evaluated analytically and through representative scenarios, not through instantiation in an operating enterprise with measured outcomes. This is the most significant limitation, and it bounds the claims made: the evaluation establishes internal consistency and coverage, not effectiveness in practice.

**Practice-informed, single-author derivation.** The requirements and capability boundaries combine published literature with architectural concerns identified through the author's enterprise practice. This provides practitioner grounding but introduces interpretive bias: different practitioners might draw domain boundaries differently. The division of cost between model services and operations, or the line between governance and security on the request path, are genuine judgment calls rather than derived necessities. Independent expert review is needed to assess whether the boundaries generalize across organizations.

**Snapshot comparison.** The comparative assessment in Table 3 reflects published documentation at one point in time for products that change quarterly. It should be read as motivating the need for a neutral frame, not as a durable evaluation of any product. The assessment was conducted by a single rater, introducing interpretive judgment in mapping vendor capabilities to the domain criteria; the retained per-cell evidence and rationale support independent inspection and replication. The domain definitions also differ in breadth, so the substantial/partial threshold is stricter for domains that enumerate more responsibilities; comparisons across domains should therefore be interpreted qualitatively rather than as equivalent numerical scores.

**Granularity risk.** Reference architectures fail when they are too abstract to guide design or too concrete to survive change. [@angelov] Ten domains at this granularity is a judgment about that trade-off. A finer decomposition would guide design more directly but would couple the architecture more tightly to current practice.

## 11.3 Comparison with Existing Approaches

Relative to vendor architectures, MLOps reference architectures [@kreuzberger] and general platform engineering, [@cncf-platforms;@skelton-pais] the contribution is respectively provider independence, broader shared-platform scope, and an AI-specific capability decomposition with explicit boundary criteria and execution-path relationships.

## 11.4 Future Work

Future work should evaluate the capability boundaries with independent practitioners, instantiate the architecture in enterprise settings with measured outcomes, and develop a capability maturity model for incremental adoption.

# 12 Conclusion

This paper presented a technology-neutral reference architecture for shared enterprise AI platforms, deriving ten capability domains from twelve requirements and explicit boundary criteria. The resulting architecture makes request-path assurance, feedback relationships and capability ownership explicit, and was demonstrated across three heterogeneous scenarios and evaluated against eight criteria and four commercial platforms.

The commercial comparison suggests that current platforms cover most of the proposed capabilities but package and bound them differently. The value of the capability model is therefore not a claim that vendors lack functionality, but a provider-independent frame for describing and governing heterogeneous implementations. Technologies remain implementation choices; capability responsibilities, interfaces and ownership provide the more durable architectural commitments.

**Disclosure of Interests.** The author has no competing interests to declare that are relevant to the content of this article.

# References

<!--REFERENCES-->
