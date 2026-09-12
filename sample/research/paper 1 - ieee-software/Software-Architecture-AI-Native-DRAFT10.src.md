::: {custom-style="IEEETitle"}
Software Architecture for AI-Native Enterprise Systems: Distributed Reasoning as a First-Class Concern
:::

::: {custom-style="IEEEAuthor"}
Nusrat Loli, Independent Researcher
:::

::: {custom-style="ArticleLabel"}
P E R S P E C T I V E
:::

::: {custom-style="IEEEAbstract"}
**Abstract**—Modern enterprise systems no longer merely execute predefined workflows—they increasingly reason toward outcomes. A language model interprets a request, a knowledge layer supplies evidence, a policy engine constrains the outcome, risk models estimate, and an accountable human decides. Our architectures describe that arrangement as components, interfaces, and a workflow, yet the reasoning on which the outcome depends is typically distributed across architectural, data, governance, and operational artifacts rather than represented as a coherent architectural concern. This article argues that distributed reasoning deserves first-class architectural treatment, examines where existing architectural and engineering approaches leave it implicit, introduces a reasoning viewpoint for representing it, and sets out what architects can do about it now.
:::

::: {custom-style="IEEEKeywords"}
**Index Terms**—Software architecture, AI-native systems, enterprise architecture, distributed reasoning, architecture viewpoints, trustworthy AI.
:::

<!--SECT-1COL-->

# A Decision No Diagram Describes

A customer applies for a personal loan. A language model interprets the application and supporting documents and produces a structured case. A knowledge layer supplies the customer's relationship history, existing exposures, and relevant prior interactions. Fraud, affordability, and credit-risk assessments contribute scores and indicators. A policy engine applies eligibility, regulatory, and lending constraints. A decision service combines these contributions and either determines an outcome within policy or refers the case to a credit officer, who evaluates the evidence and may approve, decline, or override an advisory recommendation within delegated authority. The decision is committed to the core banking system. Eight months later, a regulator asks why it was made.

Every step in that chain is something conventional architectural views can represent: components, interfaces, workflow, transaction boundaries, and audit mechanisms. Such a diagram may be accurate while leaving the reasoning on which the outcome depends distributed across other artifacts rather than represented as one architectural concern.

The component-and-workflow view alone does not necessarily record that the credit model contributed an estimate under uncertainty rather than a fact. Nor does it necessarily show that policy constraints bound the permitted outcome while model recommendations remain advisory, that the officer is accountable for the judgment while the models' outputs are not, that the evidence a conclusion rested on was superseded three weeks later, or what a downstream participant may rely on when the language model reports low confidence in its own interpretation.

These are not merely implementation details. They determine whether the decision can be explained to the regulator, whether the credit model can be replaced without changing who is accountable for what, whether the escalation path is sound, and how the system behaves when two participants disagree. Much of this information may exist in prompt templates, orchestration logic, model documentation, runbooks, and operational knowledge without being represented explicitly in the architecture.

Regulatory and risk-management frameworks increasingly require consequential AI-supported decisions to be governed, traceable, and subject to appropriate human oversight. The EU AI Act provides one explicit example: AI used to assess the creditworthiness of natural persons is classified as high risk [1]. Meeting these concerns depends on the architecture of the overall system, not merely on any single model inside it. That is an uncomfortable position to be in when the architecture does not describe the reasoning.

Lending is a convenient example, not a special case. The same shape appears in claims adjudication, clinical decision support, fraud investigation, network fault triage, and benefits assessment: a chain of heterogeneous participants, a consequential outcome, an accountable human somewhere in the middle, and an obligation to explain later. What these have in common is not the presence of AI. It is that AI has stopped being an analytical tool that informs a decision somewhere upstream and has become an operational participant inside the decision itself. That transition is what makes the architectural question urgent now rather than eventually, and structural decisions can be expensive to revisit once a system is in service.

::: {custom-style="Figure"}
![](media/figure1_reasoning_chain.png){width=3.4in height=6.65in}
:::

::: {custom-style="Caption"}
**FIGURE 1.** The lending chain. Each stage is fully expressible in current architectural practice; the questions beneath the stages expose reasoning concerns that may remain implicit.
:::

::: {custom-style="SidebarHead"}
THE TERMS, BRIEFLY
:::

::: {custom-style="Sidebar"}
**AI-native enterprise system.** An enterprise system in which computational and human participants combine deterministic execution with probabilistic, non-deterministic, and judgment-based reasoning, often under uncertainty, to reach business outcomes.
:::

::: {custom-style="Sidebar"}
**Distributed reasoning.** A collective process in which knowledge, evidence, inference, judgment, or decision authority is spread across those participants, whose contributions jointly shape an outcome. Distinct from the decision itself, which is the selection of one outcome from several.
:::

::: {custom-style="Sidebar"}
**Epistemic status.** What kind of claim a contribution makes, whether descriptive or normative: an assertion, a retrieved fact, an inference, an estimate under uncertainty, an accountable judgment, or a binding constraint. Systems may act on all six without distinguishing them explicitly at the interface.
:::

::: {custom-style="Sidebar"}
**Reasoning viewpoint.** The conventions fixing what an architecture description must represent about distributed reasoning: participants, contributions, evidence, authority, containment boundaries, and outcomes. A *reasoning view* is one system's description conforming to it.
:::


# Execution Is Not Reasoning

Conventional enterprise architecture is very good at execution. It tells us which component is invoked, in what order, under what transactional guarantees, and with what failure semantics. That competence is not in question, and none of it becomes obsolete.

What AI-native systems make harder to ignore is a second architectural concern. Alongside execution, architects increasingly need to represent reasoning: who contributed to a conclusion, on what evidence, with what confidence, under whose authority, and with what obligation to justify it afterwards. These are structural properties. They constrain which participants may contribute to an outcome, what may cross between them, and where authority ends — and structure is the traditional subject matter of software architecture. Although these concerns intersect with governance and risk management, the focus here is architectural: the structures that define participants, evidence flow, authority relationships, and containment boundaries.

It helps to separate reasoning from decision-making. A decision is the selection of an outcome. Reasoning is the process by which heterogeneous participants contribute knowledge, evidence, inference, judgment, and authority that inform it. A system can reason extensively and decide little, or decide constantly on reasoning that is shallow. Architecturally, it is the contribution and the authority — not the moment of selection — that determine whether an outcome can be explained, governed, or safely changed.

Table 1 sets out the shift. Read it as additive rather than substitutive: services, workflows, transactions, and interfaces all remain, and systems of record still depend on them. What changes is that each familiar construct acquires a reasoning counterpart that we currently represent with far less rigor.

::: {custom-style="Caption"}
**TABLE 1.** What changes architecturally. The third column is additive: the deterministic constructs remain.
:::

| Element | Traditional | AI-native (additive) |
|:--------------|:------------|:--------------------------|
| Units | Services, components | **+ reasoning participants**: models, agents, humans |
| Flow | Workflow | **+ reasoning flow**: contribution, deliberation, escalation |
| Correctness | Transactions, audit logs | **+ evidence and justification** |
| Interface | API contracts | **+ epistemic status, context, confidence** |
| Participants | Components, users | **+ humans as accountable participants** |
| Failure | Timeout, rollback | **+ reasoning failure**: superseded evidence, exceeded authority, disagreement |
| Question | Was it executed correctly? | Was it reasoned soundly, on what evidence, under whose authority? |

The right-hand column is not a proposal for new notation. It identifies concerns that arise in AI-native systems but are not consistently represented in conventional architectural descriptions.

It is worth being explicit about what this argument is not. It is not a call for a new platform, framework, or orchestration technology, nor a criticism of AI engineering or multi-agent research, both of which address important concerns within their own scope. The claim is narrower: consequential reasoning properties may be distributed across architectural and supporting artifacts rather than represented together as a coherent architectural concern.

# Why Existing Approaches Leave It Implicit

Existing architectural and engineering approaches already address important parts of this problem. Each answers a different question well, and each leaves a different part of distributed reasoning implicit.

**Service-oriented architecture** makes the service contract a first-class design concern [2]: the credit model is one service and the policy engine another, each representing a distinct business capability. But a contract expresses syntax, protocol, and service level. It can promise a score within 200 milliseconds at a stated availability. A conventional service contract does not inherently express whether the score is an estimate rather than a fact, whether it is advisory and may be overridden, or whether it should not be relied on below a confidence threshold. Consumers often encode those assumptions in implementation code, where they are less visible to architectural review.

**Event-driven architecture** captures the lending chain naturally as a sequence of events [3], while an append-only log provides a useful substrate for provenance. The limitation is semantic. An event records that something happened; the event abstraction does not inherently distinguish an assertion from an inference, or a binding constraint from an advisory opinion. Ordering and causality are well served; justification and authority are not.

**Microservices** make independent deployability and bounded ownership first-class, answering a question that matters enormously in enterprises: who can change what, and when [4]. From that perspective, swapping one credit model for another can appear to be a routine substitution behind a stable interface. The swap may still change the explainability of the outcome, the balance of authority between model and officer, and what the bank can tell a regulator. Service boundaries establish ownership and change boundaries; they do not make authority over conclusions explicit.

**Multi-agent systems** make autonomy, commitment, and interaction protocols first-class [5], bringing them closer to the reasoning concerns considered here. The difficulty is fit rather than adequacy. These abstractions typically model participants as agents interacting through shared protocols and, in many formulations, possessing intentional state. Our chain is more heterogeneous: a policy engine enforces binding constraints without possessing intentional state; a statistical model contributes an estimate without acting as an intentional agent; and a credit officer carries human accountability and delegated decision authority. Those differences are not naturally represented by a uniform agent abstraction.

**AI engineering and MLOps** make the model lifecycle first-class—data, training, validation, deployment, monitoring, retraining, and versioning—and provide practices for managing individual models [6]. But their unit of concern is the model and its supporting system, not the heterogeneous participants whose contributions jointly shape an outcome. They tell us whether the credit model is fit, monitored, and correctly versioned, not whether a conclusion the lending chain produced jointly is sound, explainable, or safely revisable. Model cards document an individual model [7]; they do not document the authority relationships among the participants surrounding it.

**Decision provenance and system-level accountability approaches** come closer to the concern considered here. Decision provenance records how information and decisions flow through socio-technical systems, so that outcomes can be traced and attributed [8]. Reviewability structures the record of an automated decision across its whole lifecycle—before, during, and after the decision itself—drawing on how administrative law reviews the decisions of human officials [9]. Documentation practice has likewise moved beyond the individual model to the service and the intended use case [10], and work on human oversight establishes what an overseer actually requires: the authority to intervene, sufficient access to the situation, and the information to judge it [11]. These approaches establish that provenance, oversight, and accountability are system-level concerns rather than model-level ones. They are organized around producing an account of a decision for later review. The architectural question that remains is different: how to represent, at design time, the epistemic status of heterogeneous contributions together with the authority relationships that determine what each participant is permitted to influence.

**Responsible-AI patterns, reference architectures, and agent frameworks** make the composition of models, retrieval, tools, and actions explicit, and increasingly treat responsible-AI qualities as design concerns rather than afterthoughts, through pattern catalogues and reference architectures for foundation-model-based systems [12]–[14]. This is the closest existing work to the concern considered here, and it supplies much of what a designer needs: guardrails between a model and its environment, patterns for human involvement, and a layered decomposition to build against. What it provides is a prescribed structure to build—which components to include, which patterns to apply. What it does not provide is a way to describe, for a system already decomposed however its designers chose, which participant contributed what kind of claim, on whose authority, and through which boundary. Authority and epistemic status are not themselves first-class relationships in these structures.

**Agent authorization, governance, and runtime control** address these relationships more directly still, each from a different discipline. Authenticated-delegation work gives agents scoped, restrictable permissions and a verifiable chain of whom an agent acts on behalf of, extending established identity and access protocols [15]. Governance frameworks model human and machine actors relationally, as positions along continua rather than discrete categories, and treat decision authority and accountability configuration as separate dimensions [16] — a separation this article builds on rather than claims. Runtime frameworks monitor authorization continuously and apply graduated containment as agent behaviour drifts from its goal [17]. Between them these establish authority, accountability and containment as concerns requiring deliberate treatment: as an access-control problem, a governance problem, and an operational one respectively. What none provides is a design-time description in which those relationships can be reviewed before the system runs.

**Human–AI decision architectures** come closest of all. HADA wraps both language-model agents and legacy algorithms in role-specific stakeholder agents, propagates and versions alignment objectives and value constraints across them, and demonstrates end-to-end decision lineage — in a credit-scoring proof of concept across retail-bank scenarios, the same domain as the example used throughout this article [18]. Its contribution is a stakeholder-agent reference architecture and an alignment mechanism: it prescribes a structure to build. The viewpoint proposed here abstracts over the decomposition instead, describing the reasoning relationships of a system built to whatever architecture its designers chose, and adds the contribution semantics, scoped authority limits, and containment boundaries that a lineage record does not itself supply.

Two recent results reinforce why contribution semantics belong in the architecture rather than in the implementation. One formalises how propositions carrying weak or absent warrant become admissible simply by crossing an architecturally trusted interface, and shows the effect is architecturally determined rather than accidental [19]. The other argues that the epistemic status and temporal validity of decisions require explicit representation, including mechanisms that surface evidence which has expired [20].

Existing work increasingly treats authority, accountability, provenance, epistemic validity, runtime containment, and human oversight as concerns deserving deliberate treatment. What remains less directly addressed is their integration as a concern-specific, design-time software-architecture viewpoint that represents how heterogeneous human, AI, and deterministic participants collectively shape a consequential outcome — the epistemic status of each contribution, the evidence on which it depends, the authority under which it may influence the result, and the containment boundaries through which reasoning reaches consequential system state.

We call the architectural representation of these relationships a **reasoning viewpoint**, in the established sense of a viewpoint as the conventions governing how a particular concern is framed in a view of a system [21]. Its proposed contribution is not a new provenance or governance mechanism, but a design-time view of how heterogeneous human and computational participants collectively reason toward an outcome.

# The Reasoning Viewpoint

The concern the viewpoint frames is narrow and specific: how heterogeneous participants contribute to a consequential outcome, what epistemic status those contributions carry, what evidence they depend on, what authority governs their influence, who is accountable for the result, and where reasoning is contained before it changes consequential state. Its stakeholders are architects, risk and compliance functions, auditors and regulators, accountable operators, and the owners of the models and services involved. It prescribes no component decomposition, orchestration technology, or governance process. It describes a reasoning structure that those can then be built to serve. The viewpoint is concern-specific rather than comprehensive: deployment, performance, scalability, security, and other architectural concerns remain in complementary views unless they materially affect the reasoning or the consequential decision path.

Tables 2 and 3 give the elements and the relations among them.

::: {custom-style="Caption"}
**TABLE 2.** Elements of the reasoning viewpoint.
:::

| Element | Definition | Lending instance |
|:-------------|:-------------------------------|:------------------------|
| Participant | Human or computational entity that produces, constrains, evaluates, or commits contributions | Credit-risk model; policy engine; credit officer |
| Contribution | A claim, assessment, constraint, or judgment produced by a participant | Credit-risk estimate; eligibility constraint |
| Evidence | Information on which a contribution depends, and whose provenance and temporal validity may affect it | Application documents; customer history |
| Authority | A directed, scoped grant of permitted influence held by a participant | Officer's delegated authority over referred cases |
| Containment boundary | A control through which specified contributions must pass before they can affect consequential state | Policy check; referral rules; officer approval |
| Outcome | A consequential conclusion or state transition jointly shaped by the structure | Approve, decline, or refer |

::: {custom-style="Caption"}
**TABLE 3.** Relations. Together with Table 2 these define what a conforming view must represent.
:::

| Relation | Domain → range | Meaning |
|:--------------------|:------------------|:---------------------------|
| produces | Participant → Contribution | The participant is the responsible originator |
| reliesOn | Contribution → Evidence | Epistemic dependence; evidence change may affect validity or require reassessment |
| contributesTo | Contribution → Contribution or Outcome | Formative influence |
| constrains | Contribution → Contribution or Outcome | Bounds the permitted set |
| holdsAuthority | Participant → Authority | The participant holds this scoped grant |
| governs | Authority → Contribution or Outcome | Defines what the authority permits the participant to influence |
| mayOverride | Participant → Contribution | Permission to supersede a specific contribution |
| escalatesTo | Participant or Contribution → Participant | Transfers responsibility on a stated trigger |
| passesThrough | Contribution or Outcome → Containment boundary | Must cross this control before consequential effect |

Two distinctions do most of the work. The first separates epistemic status from authority. A credit-risk model produces an estimate that is advisory; a policy engine produces a constraint that is binding; an officer produces a judgment that is delegated. Epistemic status says what kind of claim a contribution makes; authority says how far that claim may influence an outcome. The two vary independently, and conflating them is how an advisory estimate acquires binding force in implementation without anyone having decided that it should. The second separates authority from accountability. A decision service may hold determinative authority to commit a state change while carrying no accountability for whether the outcome was right; an officer may carry statutory accountability while holding authority only over referred cases. Conventional architectural views do not necessarily make either distinction explicit.

Two representational choices follow. Epistemic status is a property of a contribution rather than of the participant producing it, because the same participant may return a retrieved fact on one path and an uncertain estimate on another. And authority is represented as a scoped grant — holder, level, scope, limit, and grantor — rather than as a label, because the useful statements about it are conditional. "The officer exercises delegated authority for referred cases but may not override binding policy" carries both a scope and a limit; a view recording only "delegated" has lost the part a reviewer needs.

A view conforms to the viewpoint if it satisfies five constraints:

- **R1, attribution.** Every contribution influencing an outcome is attributable to a producing participant, and every consequential outcome identifies an accountable participant.
- **R2, evidence identification.** Every evidence-dependent contribution identifies the evidence it relies on, with provenance and an as-at time.
- **R3, influence within authority.** Every contribution influencing an outcome does so within explicitly represented authority, and any determinative influence is supported by authority whose scope permits it.
- **R4, containment.** Every inference, estimate, or judgment able to affect consequential state has an explicitly represented containment boundary governing that effect.
- **R5, reconstructable justification.** For any consequential outcome, both the evidential path and the authority path can be reconstructed as they existed at the time of the decision.

The constraints matter more than the vocabulary. They are what turn the viewpoint into something a design review can check rather than admire, and they apply equally to a description that was never intended as a reasoning view: a conventional architecture can be asked the same five questions, and the difference in how much of each it can answer is measurable rather than rhetorical.

# Three Signs You Already Have This Problem

Three practical signs can indicate that a team is managing important reasoning concerns outside the architecture.

**Answering "why" requires reading code.** When a customer disputes an outcome or an auditor asks how a conclusion was reached, the answer may require examining orchestration logic and prompt templates. If the architecture cannot answer the question and only the implementation can, important reasoning assumptions remain implicit in the implementation.

**The blast radius of a model change is unclear.** Ask what changes if the credit model is replaced. Teams may be able to assess latency, cost, and interface compatibility while having less visibility into effects on explainability, accountability, and regulatory obligations. That uncertainty points to a reasoning concern not made explicit in conventional architectural views.

**Reasoning failures appear as model or prompt problems.** Findings such as "the model was wrong" or "the output was not grounded" may lead to a prompt change, model adjustment, or other local remedy. By contrast, execution failures such as failed transactions are often addressed through established structural patterns. When reasoning failures have no comparable architectural representation, durable remedies are harder to express at the architecture level.

None of these signs indicates poor engineering practice; each indicates a reasoning concern managed outside the architecture.

# When Reasoning Fails

Architects reason about failure, and this is where the gap becomes operational rather than conceptual.

Execution failures are well served by established patterns: a timeout, an unavailable service, a rolled-back transaction. Reasoning failures have a different character:

- a conclusion reached on evidence that has since been superseded;
- a participant that exceeded its authority;
- an unresolved disagreement between two participants — the fraud model says fraud, the credit model says approve;
- a confident recommendation that cannot be justified later.

None of these is necessarily visible to a conventional circuit breaker. Any of them can become a production or governance incident if left undetected.

Consider the disagreement case. The fraud model scores the application as likely fraudulent; the credit risk model recommends approval; the policy engine finds no violation; the language model's summary, on which both partly rely, was produced with low confidence from a poorly scanned document. What should the system do? Each answer has architectural consequences. Escalate to a human — but which human, with what authority, and holding what evidence? Let the more conservative model win — that is a policy encoded somewhere, and it should be somewhere reviewable. Ask the language model to re-interpret — now the reasoning has a cycle, and cycles need termination conditions. Encoded in orchestration logic, these choices stay invisible to architectural review and hard to change with confidence.

The containment question matters most. A degraded reasoning state — a hallucinated recommendation, an invalid inference, or superseded evidence — must not propagate unchecked into systems of record. Deterministic controls such as policy enforcement, decision rules, transaction boundaries, and, for referred cases, human approval can act as containment boundaries between probabilistic reasoning and consequential action. Making those boundaries explicit, and deciding deliberately where they belong, turns an implementation detail into an architectural decision.

# What Architects Can Do Now

None of this requires waiting for new notation. Six moves are available, and each is a modest extension of practice architects already have.

**Record epistemic status in the interface.** When a service returns a score, say in the contract what kind of thing it is: an assertion, an inference, an estimate with a confidence, or a binding constraint. Consumers otherwise infer that status from the implementation or ask the team that owns it. Stating it in the contract turns a tacit assumption into something a reviewer can challenge, and preserves it beyond the people who built the system.

**Make authority explicit and directional.** Document which participants can override which, and where that authority stops. "Policy constraints bound the permitted outcome; models cannot override them; the decision service applies referral rules; a credit officer exercises delegated authority only for referred cases" is four clauses, and it is architecture. Its absence makes escalation paths harder to reason about and leaves ambiguity about what happens when two participants disagree. Authority is directional, and representing it as a directed relation can expose cycles and gaps.

**Carry provenance and recency with conclusions.** Record which evidence a conclusion rested on and when that evidence was current. Superseded evidence is the reasoning equivalent of a stale cache, and deserves the same architectural attention we give to cache invalidation. The practical test is whether, given a decision made eight months ago, you can reconstruct what was known at the time. If reconstructing it requires archaeology across four systems, that is an architectural finding.

**Model the human as a participant, not a screen.** If a credit officer carries accountability for the outcome, they belong in the reasoning structure, not at the end of it as a user of an interface. Represent the authority they hold, the evidence they must be given to exercise it, and the obligations that come with it. Treating the accountable human as a UI concern leaves them responsible for conclusions they have no represented means to evaluate.

**Put deterministic containment between reasoning and systems of record.** Decide deliberately which boundary stops a bad inference from reaching the ledger, and make it visible in the architecture rather than incidental to it. Existing controls — policy checks, transaction boundaries, approval steps — can serve. Naming them as containment boundaries changes how they are reviewed, tested, and modified.

**Treat model substitution as an architectural change.** A model swap that is invisible in the deployment view may still change the explainability of outcomes, the balance of authority between model and human, and what you are able to tell a regulator. If it does, it warrants architectural review rather than a release note. A useful heuristic: if the substitution would change your answer to "why was this decided?", it is an architectural change regardless of how cleanly it fits behind the interface.

These six moves are what the reasoning viewpoint asks an architect to make explicit; the result is a view alongside the system's existing architectural views. It need not be formal or long: the accompanying lending reasoning view shows the whole thing. A single page naming the participants, their epistemic status, authority relationships, and evidence sources makes reasoning concerns explicit that may otherwise be distributed across component, data, governance, and operational artifacts.

::: {custom-style="SidebarHead"}
THE LENDING REASONING VIEW, IN ONE PAGE
:::

::: {custom-style="Sidebar"}
A view conforming to the reasoning viewpoint can be as concise as this. It is not notation; it brings together reasoning facts that may otherwise be distributed across architectural artifacts.
:::

::: {custom-style="Sidebar"}
**Participants and epistemic status.** LLM interpreter — inference, revisable, confidence reported. Knowledge/evidence layer — retrieved evidence, provenance and as-at date carried. Fraud, affordability, and credit-risk assessments — estimates under uncertainty, advisory. Policy engine — binding constraints. Decision service — deterministic orchestration of contributions and referral rules. Credit officer — accountable judgment for referred cases.
:::

::: {custom-style="Sidebar"}
**Authority.** Policy constraints bound the permitted outcome. The decision service applies those constraints and referral rules. The credit officer may exercise delegated authority for referred cases but cannot override binding policy. Models do not override policy or one another; defined disagreement or uncertainty thresholds trigger referral.
:::

::: {custom-style="Sidebar"}
**Accountability.** In this illustrative design, the credit officer is accountable for referred cases. For outcomes determined automatically within policy, accountability is assigned to the lending governance function that grants and oversees the decision service's authority. R1 requires that accountable party to be named explicitly rather than left implicit.
:::

::: {custom-style="Sidebar"}
**Evidence and recency.** Evidence-dependent conclusions identify the evidence on which they rely and its as-at date. Evidence outside the applicable policy window may invalidate the conclusion but not the historical record.
:::

::: {custom-style="Sidebar"}
**Containment.** No model output can drive a consequential update to core banking without passing through the policy and decision controls defined for the lending process. Referred cases additionally require the credit officer's approval. These controls act as containment boundaries and are tested as such.
:::

::: {custom-style="Sidebar"}
**Justification.** For any decision, the system can reproduce participants, contributions, evidence as-at the decision, and the authority exercised — without reading code.
:::

# Public-Artifact Study

::: {custom-style="Callout"}
**DRAFT — NO RESULTS EXIST.** The design below was frozen on 6 September 2026, before any corpus search was executed. Every span marked **[TO COMPLETE AFTER CODING]** and every empty table cell must be filled from the coding record, and the tense changed to past, before this document goes anywhere. Delete this notice only when both are done.
:::

The claim under examination is that the reasoning on which a consequential outcome depends is distributed across architectural, data, governance, and operational artifacts rather than represented as a coherent architectural concern. The most direct way to examine that claim is to inspect architecture descriptions themselves. This study therefore analyses a defined corpus of contemporary published AI-system architecture descriptions against R1–R5. It uses only publicly available documents and involves no human participants. The protocol, including the rubric, the sampling frame, the analysis plan, and the outcomes that would disconfirm the argument, was frozen and dated before the first search was run.

**Research questions.** **RQ1, applicability:** can the viewpoint's six elements, nine relations, and five constraints represent distributed reasoning across heterogeneous AI-enabled enterprise systems without domain-specific extension? **RQ2, explicitness:** to what extent do published AI-system architecture descriptions explicitly represent the five concerns captured by R1–R5? **RQ3, coherence:** where those concerns are represented, are they brought together in one coherent architectural representation, or distributed across multiple architectural and supporting artifacts? **RQ4, gap profile:** which concerns are least often explicit, and does the pattern differ by source stratum or domain?

RQ1 is answered analytically, by applying the viewpoint to three contrasting cases — insurance claims adjudication, clinical decision support for antimicrobial prescribing, and network incident remediation — and recording every point at which the metamodel had to be stretched. The lending example used throughout this article is the case against which the viewpoint was developed and is excluded from any claim about generality. RQ2 to RQ4 are answered by the corpus study.

**What the study can and cannot show.** The rubric measures the explicitness of a *representation*, not the quality of a *system*: an organisation may govern decision authority impeccably while its published architecture description says nothing about it. Published descriptions are also written to communicate a design externally and may omit what internal artifacts record. The study therefore establishes representational prevalence and fragmentation in published architecture artifacts. It does not establish the prevalence of these practices within organisations, nor their causal effect on engineering outcomes. Separately, that a conforming reasoning view satisfies R1–R5 is an analytic consequence of the definitions, not a finding, and is not reported as one.

**Corpus.** Four strata, assigned by publication route rather than author affiliation: peer-reviewed software-architecture literature; institutional, standards, and government technical architectures; cloud-provider and vendor reference architectures; and open-source project architecture documentation. The target is 40 artifacts with per-stratum quotas, a floor of 30 and a cap of 44, the caps preventing the largest and most accessible frame from dominating. Vendor reference architectures are included in the primary corpus as a declared stratum rather than relegated to an appendix, because they are what many practitioners build from; every result is consequently reported per stratum, and differences between strata are described rather than interpreted as one community practising architecture better than another. Marketing material is excluded by a detail gate applied to every source alike.

**Selection.** Artifacts published or last substantively revised between 1 January 2022 and 31 August 2026 are eligible. Each search is executed once, on a declared date, and its full result list is saved before any screening; where a frame yields more candidates than its quota, screening proceeds in a seeded random order that is published in full, including candidates never reached. To be included, an artifact must present an architecture description rather than a survey or a policy framework; include an AI, machine-learning, or agentic component whose output informs a decision or action; contain a decision or action path whose outcome affects a person's rights, money, health, safety, or access, changes production or infrastructure state, or is externally auditable; and name at least four distinct components and the interactions among them. Every included artifact is captured locally and in a public web archive at screening time, because published architectures change under their own URLs.

Two rules make the unit of analysis reproducible. The **boundary rule** admits the primary document plus what it directly links as part of the same architecture description, to depth one only, recorded and frozen before coding; an unbounded crawl would make every architecture eventually coherent, and a primary-document-only rule would make every architecture fragmented by fiat. The **focal decision path** is the single most consequential decision the artifact describes, recorded in one sentence with its source location, because many published architectures describe a class of system rather than one decision.

**Coding.** Each artifact is scored 0, 1, or 2 on each of R1–R5 against its focal decision path. Zero means the concern cannot be determined from the architecture description; one means the relevant information is present but an important relationship must be inferred; two means the description explicitly communicates the required relationship. Representation must be stated in text, table, figure, or a labelled diagram element inside the boundary — not inferable from what a reader knows about the named technology. A score of two requires a verbatim quotation or a specific figure reference for every condition of that criterion, and a score of zero requires a recorded negative search over a fixed list of terms for that concern before it is confirmed. The sum, reported only after the per-criterion profile, is a descriptive summary and not a validated instrument.

**Coherence.** For every criterion scoring one or two, the study records each locus in which its supporting evidence was found: architecture view; data or interface specification; security and policy; governance and risk; business process; audit and operations. Each artifact is then classified. *Absent or insufficient* where three or more criteria score zero, so that coherence is not a meaningful question. *Integrated* where every represented concern is recoverable from one coherent architecture representation. *Linked* where the concerns span two or more loci but the description carries explicit cross-references that name the target and the relationship. *Fragmented* where they span two or more loci with no such reference, or only a generic pointer. This classification is the direct test of the article's central claim.

**Bias and reproducibility.** A single coder, who is also the author of the rubric and of the viewpoint, cannot be blinded to the hypothesis. Six controls make each judgment auditable and the direction of any bias visible: the protocol is frozen and dated before searching; every judgment is published with its evidence, its locus, and the specific document and section relied on; a zero requires the recorded negative search described above; a two requires quoted evidence for each condition; ambiguity between two defensible readings resolves to the *higher* score, against the author's interest, is flagged, and is re-run in a sensitivity analysis that lowers every flagged score by one; and a quarter of the corpus is re-coded blind by the same coder after at least fourteen days, reported as intra-rater stability rather than as inter-rater reliability. Search results, screening decisions, the corpus manifest with archive links, the full coding evidence, the sensitivity analysis, and the analysis scripts are deposited and cited. Independent second coding of a subsample would strengthen the study further and is permitted as a dated amendment; the design does not depend on it.

**Pre-specified outcomes.** Declared before searching, so that no result can be reinterpreted afterwards. The argument is supported if the median score is at most four, R3 and R5 score zero or one in at least seventy per cent of artifacts, and at least sixty per cent of artifacts are fragmented or insufficient. It is partially supported if scores are moderate but fragmentation holds, in which case the contribution narrows from representation to coherence. It is disconfirmed if the median reaches seven — contemporary architecture descriptions already make these concerns explicit — or if at least half the corpus is integrated. Either disconfirming result is reported as the finding rather than buried, and would make the viewpoint a consolidation of existing practice: a smaller but honest contribution. Every artifact that reaches the coding stage is reported, whichever way it scores.

# Results

::: {custom-style="Callout"}
Structure only. No values may be entered until coding is complete.
:::

::: {custom-style="Caption"}
**TABLE 4.** Corpus composition by stratum.
:::

| Stratum | N | Domains | Years | Median length |
|:--------------------------------|:--|:--------|:------|:--------------|
| Peer-reviewed literature | | | | |
| Institutional and government | | | | |
| Cloud provider and vendor | | | | |
| Open-source documentation | | | | |
| All | | | | |

**[TO COMPLETE AFTER CODING — corpus.]** Report what the searches returned, what was screened out and on which criterion, and any stratum that fell short of its floor, with the frame size and exclusion tally.

::: {custom-style="Caption"}
**TABLE 5.** Explicitness of the five concerns across the corpus. Counts of artifacts at each score.
:::

| Criterion | 0 | 1 | 2 |
|:--------------------------------------|:--|:--|:--|
| R1 Attribution and accountability | | | |
| R2 Evidence identification | | | |
| R3 Influence within permission | | | |
| R4 Containment | | | |
| R5 Reconstructable justification | | | |

**[TO COMPLETE AFTER CODING — explicitness.]** Lead with the per-criterion profile, whole corpus and by stratum, before any total. Report which concerns are least often explicit and whether the pattern is consistent across strata and domains.

::: {custom-style="Caption"}
**TABLE 6.** Coherence classification by stratum.
:::

| Stratum | Integrated | Linked | Fragmented | Absent/insufficient |
|:-----------------------------|:--|:--|:--|:--|
| Peer-reviewed literature | | | | |
| Institutional and government | | | | |
| Cloud provider and vendor | | | | |
| Open-source documentation | | | | |
| All | | | | |

::: {custom-style="Caption"}
**TABLE 7.** Where evidence for each concern was found. Counts of artifacts in which a locus supplied evidence for that criterion; an artifact may contribute to several loci.
:::

| Criterion | Arch. view | Data/interface | Security/policy | Governance/risk | Business/process | Audit/operations |
|:----------|:--|:--|:--|:--|:--|:--|
| R1 | | | | | | |
| R2 | | | | | | |
| R3 | | | | | | |
| R4 | | | | | | |
| R5 | | | | | | |

**[TO COMPLETE AFTER CODING — coherence and loci.]** Report the classification distribution with per-artifact rationale, then the concern-by-locus matrix, which is the quantitative form of the claim that these concerns live in different places. Follow with the sensitivity analysis, the intra-rater stability figures, and the highest-scoring artifact for each criterion quoted as an exemplar of what explicit representation of that concern looks like when it occurs.

**[TO COMPLETE AFTER CODING — applicability.]** Report whether the six elements and nine relations sufficed across the three cross-domain cases, and name plainly any expressiveness gap recorded during construction, including gaps that are definitional rather than incidental.

# Threats to Validity

**Construct.** R1–R5 are the viewpoint's own concerns, so an instrument derived from the artifact under study is sympathetic to it by construction. This is why the per-criterion profile and the coherence classification — statements about current published practice rather than about the viewpoint — are the primary results, and why a conforming reasoning view's own score is never reported as a finding. The rubric measures representational explicitness, not system quality.

**Internal.** A single coder, who is also the author of the rubric and of the viewpoint, cannot be blinded to the hypothesis. The frozen protocol, the published per-judgment evidence, the negative search required before any zero, the quoted evidence required for any two, the ambiguity rule set against the author's interest with its sensitivity analysis, and the intra-rater stability check reduce the risk and make its direction visible. They do not eliminate it.

**Sampling.** Non-probability sampling from declared frames with quotas. The strata are convenience frames rather than populations, and the frames for the institutional and open-source strata reflect the author's enumeration of sources, declared before searching. Findings describe this corpus, not published architecture descriptions in general.

**Boundary.** The depth-one rule determines coherence outcomes; a different boundary would produce different classifications. The rule is stated, justified, and applied uniformly, but the sensitivity of the coherence results to it is a limitation the design cannot remove.

**Publication bias in the artifacts.** Published architecture descriptions are written to communicate a design to an external audience and may omit concerns that internal artifacts represent. This is the study's central external-validity limit, and every result is worded to respect it.

**Currency.** Living web documents change. Archive snapshots fix what was coded, and results are stated as of the recorded access dates.

**Case construction.** No log of consulted sources was kept while constructing the three cross-domain cases, so the exclusion of any such source from the corpus rests on declaration rather than on record.

# What Is Proposed, and What Remains Open

Significant shifts in software architecture have often been accompanied by new abstractions: the module, the object, the service, the microservice, the event. Such abstractions become architecturally important when practitioners need them to describe, govern, or evolve their systems.

This article proposes distributed reasoning as a distinct architectural concern and introduces a reasoning viewpoint for representing it. The viewpoint complements rather than replaces existing component, deployment, data, provenance, and governance representations. Its distinguishing concern is the relationship among contribution, evidence, epistemic status, authority, accountability, and containment across heterogeneous human and computational participants.

The public-artifact study described here examines whether these concerns are explicit in contemporary published AI-system architecture descriptions, and whether, where they are represented, they are brought together in one architectural representation or distributed across architectural and supporting artifacts. What it deliberately does not examine is whether architects who maintain such a view describe, review, and change their systems better than architects who do not: that requires human-participant evaluation, and remains future work. What seems no longer defensible is to keep assuming the question is settled while building systems whose most consequential behavior our architecture descriptions do not mention.

These systems are already being built and deployed, and their reasoning is increasingly distributed. The only real choice is whether we describe it deliberately, or continue to answer the question by default. The next generation of enterprise AI systems will be judged not only by what they decide, but by how well their reasoning can be described, governed, and evolved.

::: {custom-style="CalloutHead"}
FIVE QUESTIONS EVERY AI ARCHITECT SHOULD ASK
:::

::: {custom-style="Callout"}
1\. Who contributes to the reasoning?
:::

::: {custom-style="Callout"}
2\. What evidence supports the conclusion?
:::

::: {custom-style="Callout"}
3\. Who has authority — and where does it end?
:::

::: {custom-style="Callout"}
4\. Where are reasoning failures contained?
:::

::: {custom-style="Callout"}
5\. How can the decision be justified later?
:::

# Ethics and Data Availability

This study analyses publicly available architecture documents and does not involve human participants. The protocol — research questions, sampling frame, search strings, inclusion and exclusion criteria, coding rubric, coherence classification, analysis plan, and the outcomes that would disconfirm the argument — was frozen and dated before the corpus search began. The saved search results, the screening record for every candidate reached, the corpus manifest with archive links and access dates, the per-judgment coding evidence, the sensitivity analysis, and the analysis scripts are deposited in a public research artifact. **[TO COMPLETE AFTER CODING — deposit DOI.]**

# Acknowledgment

::: {custom-style="Bio"}
The author used OpenAI's ChatGPT for minor editing assistance; all intellectual content is solely the author's.
:::

# References

<!--REFERENCES-->

# Author Biography

::: {custom-style="Bio"}
**Nusrat Loli** is a software architect and AI platform engineering leader with two decades of experience in enterprise platforms and AI-enabled systems. Her research focuses on software architecture for AI-native enterprise systems and trustworthy AI.
:::
