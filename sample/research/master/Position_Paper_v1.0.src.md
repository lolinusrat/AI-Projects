::: {custom-style="PaperTitle"}
Distributed Reasoning as a First-Class Software Architecture Concern for AI-Native Hybrid Enterprise Systems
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

::: {custom-style="PaperAffiliation"}
Position Paper — Master Research Version v1.0 — 6 August 2026
:::

::: {custom-style="MasterNote"}
**Master Research Version — locked.** This document is the PhD foundation document and the source for derived publications: journal papers, conference papers and an IEEE Software adaptation. It is not to be edited for the formatting requirements of any single venue; publication versions are derived from it.
:::

::: {custom-style="Abstract"}
**Abstract.** Enterprise software appears to be evolving from predominantly deterministic, transaction-centric architectures towards hybrid architectures that integrate deterministic execution with AI-enabled reasoning. In such AI-native hybrid enterprise systems, business outcomes are shaped by collaboration among artificial intelligence models, enterprise applications, knowledge systems, rule engines and human participants. While contemporary software architecture provides mature abstractions for services, workflows, transactions and data, it remains unclear whether these abstractions adequately represent reasoning distributed across heterogeneous participants. This paper positions distributed reasoning as a candidate software architecture concern rather than simply an implementation detail of AI systems or multi-agent applications. It reviews the architectural evolution that has shaped enterprise software, characterises AI-native hybrid systems through an end-to-end regulated lending scenario, and assesses what six established architectural styles and approaches — service-oriented architecture, event-driven architecture, microservices, multi-agent systems, AI engineering and enterprise AI platforms — represent well and what each leaves implicit. On that basis it proposes a research agenda investigating whether existing architectural abstractions are sufficient, require extension or synthesis, or warrant the development of new abstractions to represent, govern and evolve distributed reasoning in enterprise systems. By framing distributed reasoning as a software architecture concern rather than solely an AI implementation problem, the paper motivates systematic investigation of the architectural foundations of AI-native hybrid enterprise systems. It therefore provides an architectural framing through which future research can investigate whether distributed reasoning should become a first-class software architecture abstraction, and serves as the conceptual foundation for a broader research programme on software architecture for AI-native enterprise systems.
:::

::: {custom-style="Abstract"}
**Keywords:** Software architecture, AI-native systems, Enterprise architecture, Distributed reasoning, Human-AI collaboration, Trustworthy AI.
:::

# 1 Introduction

Software architecture has continually evolved to address new forms of computation. Structured programming introduced modular decomposition. Object-oriented architecture introduced encapsulated objects that combined state and behaviour. Service-oriented architecture introduced services as reusable business capabilities with explicit contracts. Cloud-native architecture introduced independently deployable microservices, elastic infrastructure and event-driven interaction. In each case the significant change was not only technological. Each evolution introduced or elevated characteristic abstractions that allowed architects to describe, reason about and govern emerging forms of computation. [@parnas;@shaw-garlan;@perry-wolf;@erl;@fielding;@newman]

A similar transition now appears to be underway with the emergence of AI-native hybrid enterprise systems. In traditional enterprise systems, business logic is executed deterministically through predefined workflows, services and transactions. In emerging AI-native hybrid systems, deterministic execution may be combined with multiple forms of reasoning — including probabilistic, non-deterministic and judgement-based reasoning — distributed across artificial intelligence models, autonomous agents, enterprise applications, knowledge systems, rule engines and human participants. The outcome of a business process is no longer determined solely by the path through a workflow; it is shaped by inference, judgement, evidence and delegation among participants of very different kinds. [@amershi-se4ml;@nahar;@liu-agent-patterns]

This draws attention to the following overarching architectural question.

**Research Question.** What architectural contribution, if any, is required to adequately represent and govern distributed reasoning in trustworthy AI-native hybrid enterprise systems?

**Scope.** This paper addresses software architecture concerns arising from AI-native hybrid enterprise systems. It does not propose new AI models, orchestration frameworks or implementation technologies.

This paper does not answer that question. The position it takes is that distributed reasoning is an architectural concern in its own right and warrants first-class treatment as one; what remains open is whether the abstractions already available represent it adequately and, if they do not, which are required. The paper argues that the question provides a credible basis for a software architecture research agenda, that it remains unclear whether existing architectural approaches adequately address it when AI is treated as an implementation detail within established styles, and that it warrants systematic investigation.

The contribution intended here differs in kind from that of adjacent work. Unlike research on AI engineering, MLOps, multi-agent systems or enterprise AI platforms, this paper proposes no new implementation technology, framework or platform. It asks instead whether software architecture itself requires additional abstractions for AI-native hybrid enterprise systems — and treats that as a question to be settled by evidence rather than asserted.

This paper is organised as follows. Section 2 reviews the architectural evolution of enterprise software. Section 3 characterises AI-native hybrid enterprise systems. Section 4 develops distributed reasoning as an architectural concern through a worked example. Section 5 assesses why established architectural styles do not, on their own, appear sufficient. Section 6 surveys adjacent research domains. Sections 7 and 8 set out a research agenda and its expected contributions. Section 9 concludes.

## 1.1 Aim and Objectives

The aim of this research is to investigate whether distributed reasoning should be treated as a first-class software architecture concern in AI-native hybrid enterprise systems and, if warranted by the evidence, to identify the architectural principles, abstractions and relationships required to represent and govern it. Four objectives follow from that aim.

**O1.** Examine the architectural concepts that existing software architecture, enterprise architecture and adjacent research domains already provide for representing distributed reasoning.

**O2.** Determine whether those concepts are sufficient, require extension or synthesis, or whether new architectural abstractions are warranted.

**O3.** Develop any architectural artefacts indicated by that determination, which may include principles, abstractions, a conceptual model and a reference architecture.

**O4.** Evaluate the resulting artefacts through representative enterprise scenarios, comparison with current practice and expert review.

## 1.2 Contributions of This Paper

This is a position paper, and its contributions are conceptual rather than empirical. No architectural artefact is proposed here and no empirical claim is made. The paper makes four contributions.

**C1: Distributed reasoning is defined as a candidate software architecture concern.** The paper gives a provisional definition of distributed reasoning in AI-native hybrid enterprise systems that is specific enough to be argued with, refined or refuted, and argues that the concern is architecture-significant because it affects structure, quality attributes and evolution (Sections 3 and 4).

**C2: Reasoning is distinguished from execution, and from decision-making.** The paper separates the reasoning by which heterogeneous participants contribute knowledge, evidence, inference, judgement and authority from both the deterministic execution that carries it and the moment of decision that concludes it, and shows why the distinction has architectural consequences (Sections 3 and 4).

**C3: The gap in existing architectural abstractions is identified.** The paper assesses six established architectural styles and approaches against the concerns raised by an end-to-end enterprise scenario, and states what each represents well and what each leaves implicit, sharpening the research gap from a general claim of insufficiency into a specific one (Section 5).

**C4: A research agenda is proposed.** The paper sets out four research questions, an ordered research progression in which each stage depends on evidence produced by the previous one, and the criteria by which the outcomes should be evaluated (Sections 7 and 8).

# 2 Evolution of Enterprise Software Architecture

Enterprise software engineering has evolved through multiple computational and architectural paradigms. Each has been characterised less by its implementation technology than by the abstractions it made available to architects (Fig. 1).

::: {custom-style="Figure"}
![](media/image1.png){width=4.6in height=2.457in}
:::

::: {custom-style="Caption"}
**Fig. 1.** Illustrative examples of software paradigms and characteristic abstractions; not a complete or strictly successive history.
:::

Structured programming established the procedure and the module, and with them the principles of decomposition and information hiding. Object orientation established the object, encapsulating state with behaviour, and made inheritance, polymorphism and interface separation available as design instruments. Service orientation established the service: a coarse-grained, independently governed unit of business capability with a published contract, which allowed architecture to be discussed in the language of the business rather than the language of the code. Cloud-native architecture established the container, the microservice and the event, and with them elasticity, independent deployability and eventual consistency as first-class design concerns. [@fielding;@newman;@kruchten;@bass;@iso42010]

These evolutions were associated with characteristic abstractions, design principles and architectural styles. The abstractions made the paradigm more explicitly expressible; the principles guided their use; and the styles captured recurring solutions. Where suitable abstractions were absent or immature, architects often described systems in terms that only partially matched their behaviour — distributed systems described as if local, asynchronous interaction described as if synchronous — with potential consequences for reliability, evolvability and governance. [@clements-views;@garlan-shaw-intro]

::: {custom-style="Caption"}
**Table 1.** Characteristic abstractions and concerns across illustrative enterprise software paradigms. The unresolved final row motivates this paper.
:::

| Paradigm | Characteristic abstractions | Principal architectural concern |
|----|----|----|
| Structured programming | Procedure, module | Decomposition and information hiding |
| Object-oriented | Object | Encapsulation and dependency |
| Service-oriented | Service | Contract, reuse and business capability |
| Cloud-native | Container, microservice, event | Deployability, elasticity, failure |
| AI-native hybrid | To be established | Reasoning, authority, evidence, governance |

The final row of Table 1 summarises the question this paper addresses. Systems exhibiting some of these characteristics can increasingly be observed in enterprise settings. What is not yet established is which architectural abstractions, if any, characterise them. [@amershi-se4ml;@nahar;@serban]

# 3 AI-Native Hybrid Enterprise Systems

In this paper, an *AI-native hybrid enterprise system* is an enterprise system in which computational and human participants combine deterministic execution with probabilistic, non-deterministic and judgement-based forms of reasoning, often under uncertainty, to achieve business outcomes. Participants may include enterprise applications, AI models, knowledge systems, rule engines and human decision-makers. The term *hybrid* refers to this integration across heterogeneous computational and human participants, rather than merely to the coexistence of legacy enterprise systems and AI technologies.

At a high level, distributed reasoning concerns the architectural process by which heterogeneous participants contribute knowledge, evidence, inference, judgement and decision authority. Decisions are one possible outcome of that reasoning rather than the reasoning itself. Such systems may include the following participants.

- **Large language models and foundation models** used for interpretation, inference, summarisation, planning and generation.
- **Autonomous or semi-autonomous agents** that decompose objectives, invoke tools and delegate work to other participants.
- **Enterprise applications** — ERP, CRM, core banking, claims and case management systems — which remain the systems of record.
- **Rule engines and policy engines** encoding regulatory, contractual and business constraints that must hold deterministically.
- **Knowledge systems** including knowledge graphs, document repositories and retrieval services that supply evidence.
- **Human participants** acting as reviewers, approvers, escalation points and accountable decision-makers.
- **External services** operated by third parties and outside the organisation's control.

The defining characteristic is not simply the presence of artificial intelligence, but the architectural integration of deterministic execution with probabilistic, non-deterministic and judgement-based reasoning across heterogeneous participants, often under uncertainty. Business outcomes are shaped by reasoning distributed across these participants rather than by deterministic execution alone. A conclusion may be proposed by a model, checked against policy by a rule engine, supported by evidence retrieved from a knowledge system, revised in light of an exception raised by an enterprise application, and accepted, amended or rejected by a human participant who remains accountable for the outcome. [@liu-agent-patterns;@gorton]

::: {custom-style="Figure"}
![](media/image2.png){width=4.7in height=1.6in}
:::

::: {custom-style="Caption"}
**Fig. 2.** Illustrative shift from execution-centred architecture towards integrated reasoning and execution. Reasoning may span execution rather than occurring only before it: it may occur before, during, after or across execution steps.
:::

This shift changes what architecture is being asked to manage (Fig. 2). Conventional enterprise software architecture provides mature mechanisms for managing execution: which component is invoked, in what order, under what transactional guarantees, with what failure semantics. AI-native hybrid systems appear to require architecture to manage not only execution but also reasoning — who contributed to a conclusion, on what evidence, with what confidence, under whose authority, and with what obligation to justify it afterwards. These reasoning-related concerns appear architecture-significant because they affect system structure, participant responsibilities, interaction semantics and the properties that can be guaranteed. They cannot be reduced to properties of any individual model, because they arise from relationships among participants, evidence, authority and execution.

## 3.1 What Changes Architecturally

Table 2 summarises the shift in a form intended to be read as additive rather than substitutive. AI-native hybrid systems do not discard services, workflows, transactions or APIs; enterprise systems of record continue to depend on them, and the deterministic constructs in the second column remain necessary. What changes is that each established construct acquires a reasoning counterpart that current architectural practice does not represent with comparable rigour.

::: {custom-style="Caption"}
**Table 2.** Illustrative comparison of architectural elements in traditional enterprise systems and AI-native hybrid enterprise systems. The third column is additive: the deterministic constructs remain, and the emphasised terms are the concerns whose architectural status is unresolved.
:::

| Architectural element | Traditional enterprise system | AI-native hybrid enterprise system |
|----|----|----|
| Unit of composition | Services and components | Services and components **+ reasoning participants** (models, agents, humans) |
| Flow | Workflow | Workflow **+ reasoning flow** (contribution, deliberation, escalation) |
| Record of correctness | Transactions and audit logs | Transactions **+ evidence and justification** |
| Interface | API contracts | API contracts **+ knowledge, context and confidence** |
| Participants | Components and users | Components **+ agents + humans as accountable participants** |
| Failure model | Execution failure: timeout, unavailability, rollback | Execution failure **+ reasoning failure**: superseded evidence, exceeded authority, unresolved disagreement |
| Governing question | Was the process executed correctly? | Was the conclusion reasoned soundly, on what evidence, and under whose authority? |

The emphasised terms in the third column are not claimed here to be new abstractions. They are the concerns whose architectural status is unresolved, and establishing that status is the purpose of the agenda proposed in Section 7.

## 3.2 Why Now

Recent advances in foundation models, retrieval-augmented generation, agent frameworks and enterprise AI adoption have accelerated the emergence of AI-native hybrid enterprise systems. Enterprise applications are beginning to position AI as an active participant in business operations rather than solely as an analytical tool. This transition raises architectural questions whose treatment within existing enterprise software engineering remains unclear. Together, these works establish important enabling technologies and the engineering difficulty of AI-enabled systems. They provide preliminary foundations for the proposed category, whose boundaries and empirical prevalence remain to be established. [@amershi-se4ml;@nahar;@liu-agent-patterns;@serban;@gorton;@vaswani;@brown;@lewis-rag;@wei-cot;@yao-react;@sculley;@lu-taxonomy;@lai]

At the same time, industry is rapidly developing AI orchestration frameworks, agent platforms and control-plane technologies for coordinating AI-enabled systems. These implementations demonstrate growing practical demand and provide important engineering approaches, but it remains unclear whether they collectively embody an agreed software architecture for representing, governing and evolving distributed reasoning. The architectural question addressed by this paper is therefore independent of any specific implementation or vendor platform.

# 4 Distributed Reasoning as an Emerging Architectural Concern

For the purposes of this position paper, distributed reasoning is defined provisionally as a collective reasoning process in which relevant knowledge, evidence, inference, judgement or decision authority is distributed across heterogeneous computational and human participants whose contributions jointly shape an outcome. Establishing whether the phenomenon is architecturally distinct — and if so, how it should be bounded — is part of the research agenda proposed in Section 7, not a premise of it.

Distributed reasoning should also be distinguished from decision-making. A decision is the selection of an outcome. Distributed reasoning is the architectural process by which heterogeneous participants contribute knowledge, evidence, inference, judgement or decision authority that ultimately informs one or more decisions. A system may reason extensively and decide little, or decide frequently on reasoning that is shallow. The distinction matters architecturally because it is the contribution, authority and traceability of the participants — not the moment of selection — that determine whether an outcome can be explained, governed or safely changed.

## 4.1 A Worked Example: Lending in a Regulated Bank

Consider a lending decision in a regulated bank. The setting is chosen because the reasoning is consequential, the participants are genuinely heterogeneous, and the obligation to justify the outcome is not discretionary. Under the European Union's Artificial Intelligence Act, AI systems used to evaluate the creditworthiness of natural persons are classified as high-risk and attract obligations concerning record-keeping, transparency and human oversight — obligations that are ultimately discharged by the architecture of the system, not by any single model within it. [@eu-ai-act]

A customer submits an application. What follows is an end-to-end reasoning chain across eight stages, shown in Fig. 3 and elaborated in Table 3.

::: {custom-style="Figure"}
![](media/image4.png){width=4.8in height=4.72in}
:::

::: {custom-style="Caption"}
**Fig. 3.** An end-to-end lending scenario in an AI-native hybrid enterprise system. The left-hand column is fully expressible in current architectural practice. The right-hand column is the reasoning on which the outcome actually depends, and which current practice leaves largely implicit.
:::

::: {custom-style="Caption"}
**Table 3.** The lending scenario decomposed by participant, epistemic status and architectural representation.
:::

| Stage and participant | Epistemic status | What is not represented architecturally |
|----|----|----|
| 1. *Request.* The customer submits an application, supporting documents and prior correspondence | Asserted claims, partly unverified | Which claims are assertions and which have been independently verified |
| 2. *Interpretation.* A large language model parses the application and documents into a structured case | Probabilistic interpretation, revisable | The confidence attached to the interpretation, and what may be relied upon when it is low |
| 3. *Evidence assembly.* A knowledge graph and a retrieval service supply the relationship record, group structure, prior decisions and product terms | Retrieved evidence with provenance and recency | The provenance and currency of the evidence, and what follows when it is later superseded |
| 4. *Policy evaluation.* A policy engine applies regulatory limits, affordability rules and lending policy | Deterministic constraint, binding | That the engine holds veto authority over the models but not the reverse, and where that authority ends |
| 5. *Risk assessment.* A fraud detection model and a credit risk model return scores with confidence | Probabilistic estimate, advisory | That an estimate is advisory rather than factual, and what happens when two estimates conflict |
| 6. *Human review.* A credit officer reviews the case and may override any model or system recommendation | Accountable judgement | The officer as a reasoning participant bearing accountability, rather than as a user of an interface |
| 7. *Decision.* The decision is recorded and executed in the core banking system | Deterministic commitment | Which reasoning, and whose, the commitment actually rests upon |
| 8. *Audit.* A regulator, an internal auditor or the customer subsequently asks why | Retrospective justification | The obligation to reconstruct and justify the conclusion after the fact |

Contemporary architectural practice describes this system clearly in one respect and less explicitly in another. It describes the components, the APIs between them, the workflow that sequences them, the data they exchange, the transactions they commit and the availability guarantees they offer. Every arrow in Fig. 3 is expressible today, and the resulting architecture is a fair description of the execution.

What may not be represented explicitly, at least not as a first-class architectural construct, is the reasoning. A conventional component, workflow and data-flow description may not record that the credit model contributed a probabilistic estimate rather than a fact; that the policy engine holds veto authority over the model but not the reverse; that the officer's judgement is accountable while the models' outputs are advisory; that a conclusion was reached on evidence that has since been superseded; or what may be relied upon by a downstream participant when a model reports low confidence.

The question the scenario is intended to provoke is therefore a simple one: where, in this architecture, is the reasoning described?

These are not merely implementation details. They materially affect whether the decision can be explained to a regulator, whether a model can be replaced without altering the system's accountability structure, whether an escalation path is sound, and whether the system behaves acceptably when participants disagree. In current practice this information exists — in prompt templates, orchestration code, model cards, runbooks and the tacit knowledge of the teams involved — but it often exists outside explicit architectural representations, limiting the extent to which it can be analysed, governed or evolved architecturally. [@mitchell-cards]

## 4.2 When Reasoning Fails

Architects reason about failure. Consider a situation in which the fraud detection model classifies an application as fraudulent while the credit risk model recommends approval, or in which a large language model generates a recommendation inconsistent with regulatory policy. Conventional component, interaction and workflow descriptions can represent the services involved and the execution flow, but may provide limited explicit support for representing conflicting reasoning, authority relationships, escalation paths or failure isolation. These situations suggest that reasoning failures may themselves constitute architectural concerns rather than solely implementation or model-quality issues.

The point generalises. Execution failures — a timeout, an unavailable service, a rolled-back transaction — are well served by existing architectural constructs. Reasoning failures are of a different kind: a conclusion reached on superseded evidence, a participant exceeding its authority, an unresolved disagreement between participants, or a confident recommendation that cannot be justified afterwards.

Equally important is the architectural containment of reasoning failures. A degraded reasoning state — a hallucinated recommendation, an invalid inference or superseded evidence — should not propagate unchecked into downstream systems of record such as ERP, CRM or core banking platforms. How reasoning failures are isolated, contained and recovered may therefore constitute an architecture-significant concern, potentially related to resilience, reliability and fault containment. In many enterprise systems, deterministic execution mechanisms may also serve as architectural containment boundaries, preventing non-deterministic reasoning outcomes from propagating directly into systems of record. Whether such failures have distinct architectural remedies — and whether containment of this kind should be represented explicitly as an architectural construct — is part of what the proposed agenda sets out to establish.

## 4.3 Why This Is an Architectural Question

It might be objected that this is a matter for orchestration, for governance process, or for the models themselves. Three reasons suggest that it is at least plausibly an architectural question, and therefore worth investigating as one.

- **It concerns structure.** Which participants may contribute to a decision, what information, evidence or authority may cross between them, and where authority ends are structural properties of a system, and structural properties are the traditional subject matter of software architecture.
- **It concerns quality attributes.** Explainability, accountability, provenance and governability may be treated as architecture-significant qualities because they are cross-cutting, are often difficult and costly to retrofit, and are substantially influenced by early structural decisions.
- **It concerns evolution.** Substituting one model for another, delegating a decision to an agent, or moving an approval from a human to a rule are changes whose architectural consequences should be analysable before implementation.

Whether existing abstractions already cover these concerns adequately is precisely what remains to be established, and is the subject of the next section.

# 5 Why Existing Architectural Styles Are Not Enough

The claim advanced in this section is deliberately narrow. It is not that established architectural styles are wrong, nor that AI-native hybrid enterprise systems cannot be built with them: they are being built with them, and successfully. The claim is that each style makes a different concern first-class, that in none of them is that concern reasoning, and that as a result the properties identified in Section 4 are expressed, when they are expressed at all, outside the architecture rather than within it. Each style is assessed below against the lending scenario of Section 4.1.

## 5.1 Service-Oriented Architecture

Service orientation makes the contract first-class: a coarse-grained unit of business capability with a published interface, independently governed and reusable. Applied to the lending scenario it works well. The credit risk model is exposed as a service, the policy engine as another, and both are described in the language of business capability rather than implementation. [@erl]

What the service contract expresses is syntax, protocol and service level. It can state that an operation accepts an application identifier and returns a score within 200 milliseconds at a stated availability. It has no vocabulary for stating that the returned score is an estimate under uncertainty rather than a fact, that it is advisory and may be overridden by an accountable human, or that it may not be relied upon when the confidence attached to it falls below a threshold. Epistemic status, authority and reliance are not contract terms in service orientation, and consumers therefore encode their own assumptions about them in code.

## 5.2 Event-Driven Architecture

Event-driven architecture makes the event first-class: an immutable record that something happened, together with temporal decoupling between producers and consumers. This is the most promising of the established styles for the problem at hand, because an append-only event log is a natural substrate for provenance, and the lending chain of Fig. 3 can be represented faithfully as a sequence of published events. [@hohpe]

The limitation is one of semantics rather than mechanism. An event asserts that something occurred; it does not distinguish an assertion from an inference, an observation from a judgement, or a binding constraint from an advisory opinion. Ordering and causality are represented well; justification and authority are not. Nor does the style offer a construct for retraction of the relevant kind: an event log records that a conclusion was reached and that evidence later changed, but the relationship between the two — that the conclusion now rests on superseded evidence and may need revisiting — is left to application logic.

## 5.3 Microservices

The microservices style makes independent deployability and bounded ownership first-class, and answers a question that matters greatly in enterprise settings: who may change what, and when, without coordinating with everyone else. [@newman]

Its unit of reasoning about change is the deployable component behind a stable interface. From that perspective, replacing one credit risk model with another is a routine substitution: the interface is unchanged, the consumers are unaffected, the deployment is independent. But the substitution may alter the explainability of the outcome, shift the balance of authority between the model and the credit officer, and change what the bank is able to tell a regulator — consequences with no representation in any deployment or component view. Bounded contexts bound data and ownership; they do not bound authority over conclusions.

## 5.4 Multi-Agent Systems

Multi-agent systems constitute the closest existing candidate, and the one this paper takes most seriously. The field makes autonomy, delegation, commitment and interaction protocols first-class, and offers mature organisational models and communication languages for coordinating independent reasoning entities. [@wooldridge;@jennings;@rao-georgeff;@bratman]

The difficulty is one of fit rather than of adequacy. Multi-agent abstractions generally presuppose agents that are broadly homogeneous in kind, communicate through shared protocols and possess something like intentional state. The lending scenario contains none of these uniformly: a policy engine has veto authority but no intentions; a statistical model produces a score with no communicative intent and no protocol adherence; a core banking system is a system of record with transactional semantics; and a credit officer is a legally accountable person whose judgement carries a form of authority that no software agent possesses. Multi-agent systems provide coordination semantics for a population of agents; the enterprise setting additionally requires integration of that coordination with deterministic execution, systems of record and regulatory accountability. The human, in particular, tends to appear in multi-agent models as environment or as user, rarely as a first-class reasoning participant bearing legal accountability.

## 5.5 AI Engineering and MLOps

AI engineering and MLOps make the model lifecycle first-class: data, training, validation, deployment, monitoring, drift detection and versioning. This body of work is essential and directly applicable, and it governs the individual credit and fraud models in the scenario well. [@amershi-se4ml;@sculley;@kreuzberger]

Its unit of analysis, however, is the model rather than the collective. It addresses whether a given model is fit for purpose, adequately monitored and correctly versioned; it does not address whether the conclusion produced jointly by a language model, a knowledge graph, a policy engine, two risk models and a human officer is sound, explainable or safely revisable. Model cards document a component, and are valuable for doing so, but there is no comparable artefact describing the reasoning arrangement into which those components are placed. [@mitchell-cards]

## 5.6 Enterprise AI Platforms and Orchestration Frameworks

Enterprise AI platforms, agent frameworks and orchestration tooling make the pipeline first-class: a graph of calls linking prompts, tools, retrievers, routers and guardrails, with tracing and evaluation attached. These are of considerable practical value and reflect genuine demand. [@liu-agent-patterns;@wang-llm-agents]

Two observations limit their standing as an answer to the question posed here. First, a graph of calls is an execution description: authority, provenance, epistemic status and accountability appear within these systems as prompt text, configuration and policy code rather than as architectural constructs that can be analysed, reviewed or evaluated independently of the implementation. Second, these are products and frameworks rather than architectural styles. They are vendor-specific, they change rapidly, and they do not yet constitute a shared vocabulary in which architects can describe a system, compare alternatives or evaluate a design before building it.

## 5.7 The Gap

::: {custom-style="Caption"}
**Table 4.** Assessment of established architectural styles and approaches against the concerns raised in Section 4.
:::

| Style or approach | First-class abstraction | Question it answers well | What it leaves implicit |
|----|----|----|----|
| Service-oriented architecture | Service contract | What capability is offered, by whom, at what service level? | Epistemic status, authority, reliance |
| Event-driven architecture | Event | What happened, in what order, and who needs to know? | Assertion versus inference; justification; supersession |
| Microservices | Independently deployable component | Who may change what, and when? | Accountability consequences of substitution |
| Multi-agent systems | Agent, protocol, commitment | How do autonomous entities coordinate? | Heterogeneous participants; enterprise execution; legal accountability |
| AI engineering and MLOps | Model lifecycle | Is this model fit, monitored and versioned? | Soundness of the collective conclusion |
| Enterprise AI platforms | Orchestration pipeline | How are calls to models and tools sequenced? | Reasoning as an analysable architectural structure |

Taken together, and as summarised in Table 4, these styles describe the execution of AI-native hybrid enterprise systems well and their reasoning only incidentally. In none of them is there an abstraction whose purpose is to represent who contributed to a conclusion, on what evidence, with what confidence, under whose authority, and with what obligation to justify it afterwards. On the evidence assembled so far, **none of these styles treats distributed reasoning itself as a first-class architectural concern.**

Two qualifications are important. The first is that this is a preliminary assessment rather than a systematic one: it is drawn from a targeted reading of the primary sources for each style, and the systematic review proposed in Section 7 is the instrument by which it should be tested and, if necessary, corrected. The second is that the assessment does not presuppose its own conclusion. It remains entirely possible that the abstractions surveyed above are sufficient in combination, and that the contribution required is a synthesis showing how they compose for this purpose rather than anything new. What appears not to be possible is to continue asserting either outcome without examining it.

# 6 Related Research

Section 5 assessed architectural styles as candidate answers. This section surveys the research communities whose work bears on the problem, several of which have addressed parts of it in depth. The following review is indicative rather than systematic; a systematic review is the first activity of the proposed agenda.

## 6.1 Software Architecture

Software architecture research provides mature treatments of components and connectors, architectural styles, views and viewpoints, quality attributes and scenario-based evaluation. These have proved durable across paradigm shifts. The open question is whether reasoning, justification, authority and epistemic contribution — such as supplying evidence, inference or confidence — are already representable within these abstractions, or whether they must be encoded informally outside them. [@shaw-garlan;@perry-wolf;@kruchten;@bass;@iso42010;@clements-views;@kazman-atam]

## 6.2 Enterprise Architecture and Modelling

Enterprise architecture frameworks and modelling languages describe capabilities, processes, applications, services and information, and relate them to business motivation. They are well suited to describing what an organisation does and with which systems. It is not yet clear whether their existing constructs are sufficient to represent reasoning participation, authority, evidence and obligations explicitly. [@zachman;@lankhorst]

## 6.3 Multi-Agent Systems

Multi-agent systems research offers a particularly relevant body of work: agent architectures, coordination mechanisms, organisational models, interaction protocols and communication languages, together with substantial theory on autonomy, delegation and commitment. [@wooldridge;@jennings;@rao-georgeff;@bratman]

As discussed in Section 5.4, the difference lies in the setting rather than in the sophistication of the abstractions. AI-native hybrid enterprise systems distribute reasoning across probabilistic language models, deterministic enterprise applications, policy engines, knowledge systems and legally accountable human decision-makers, operating under enterprise governance, regulatory constraints and service-level agreements. The challenge is therefore not merely coordinating autonomous agents, but architecting reasoning across heterogeneous participants with fundamentally different computational semantics, authority models and accountability obligations. Whether existing multi-agent abstractions extend to this broader architectural context is an open question, and a substantial part of the proposed review.

## 6.4 Human-AI Teaming

Work on human-AI teaming, mixed-initiative interaction and shared decision-making addresses complementarity, appropriate reliance, handover and trust calibration. Much of this literature focuses on interaction, collaboration and the allocation of authority between humans and AI systems. The architectural question is different but adjacent: in what way is the human represented within the architecture — as a user, as a supervisor, or as a participant in the reasoning itself? [@horvitz;@amershi-guidelines;@shneiderman;@miller]

## 6.5 AI Governance and Trustworthy AI

Regulatory frameworks and risk-management standards articulate requirements for transparency, human oversight, record-keeping, robustness and accountability. These requirements are often operationalised through organisational processes, model-level controls and system-level safeguards. The unresolved architectural question is which concerns should be represented explicitly in architecture, and through what constructs. [@eu-ai-act;@nist-airmf;@doshi-velez;@amodei]

## 6.6 Supporting Theory

Further relevant work exists in distributed decision-making, knowledge-based and decision-support systems, computational argumentation, distributed cognition and collective intelligence, self-adaptive and self-aware systems, reflective architectures and socio-technical systems design. Each offers concepts that may transfer: argumentation frameworks provide structures for justification and conflicting inference; distributed cognition provides theory for reasoning spread across people and artefacts; and self-adaptive architectures provide models of systems that reason about their own behaviour. [@dung;@hutchins;@hollan;@baxter;@kephart;@weyns;@cheng;@gruber;@hogan]

These fields contribute important ideas. This paper makes no claim of novelty against them; establishing what they already provide is the first step of the agenda. A legitimate result may be that existing abstractions suffice, require extension or synthesis, or that new abstractions are warranted.

Candidate architectural concepts may ultimately include constructs representing participants, interactions, context, boundaries and contracts, including concerns such as evidence provenance, authority relationships and confidence semantics. Whether these constitute genuinely new architectural abstractions, refinements of existing architectural concepts, or a synthesis of ideas across adjacent domains remains part of the proposed investigation.

Collectively, these domains suggest that important elements of distributed reasoning have already been studied. However, this preliminary review has not established whether existing software architecture perspectives collectively provide a coherent model integrating reasoning, governance, human participation, knowledge systems and enterprise execution. The central research question is whether existing architectural concepts already support such integration, require extension or synthesis, or whether new abstractions are warranted.

# 7 A Research Agenda

**Why this matters now.** Section 3.2 described why AI-native hybrid enterprise systems have become technically possible. The reason the architectural question is pressing is a different and more practical one. Enterprise AI adoption is accelerating across regulated industries including banking, healthcare, telecommunications and government, in which decisions carry legal, financial and safety consequences and must be justified to supervisory authorities. As AI becomes an operational participant in those decisions rather than an analytical tool supporting them, software architecture requires ways to reason about authority, evidence, accountability and governance across heterogeneous reasoning participants. Architectural decisions of this kind are being taken now, in production systems, whether or not abstractions exist in which to express them — and structural decisions are among the most costly to revisit once a system is in service. [@eu-ai-act;@nist-airmf]

The following research questions are proposed for investigation.

**RQ1: Conceptualisation.** What distinguishes distributed reasoning from conventional service orchestration, workflow execution and multi-agent coordination, and when does collaboration between participants constitute reasoning rather than execution?

**RQ2: Abstractions.** What architectural abstractions, if any, are required to represent reasoning participants, their interactions, the context that shapes their reasoning, and the boundaries and contracts under which they operate?

**RQ3: Integration and governance.** How can any identified or developed abstractions be integrated with established enterprise constructs — services, workflows, rules, knowledge systems, transactions and human decision points — while making authority, provenance and accountability explicit?

**RQ4: Evaluation.** To what extent do the identified or developed abstractions improve architectural expressiveness, governability, explainability, evolvability, usefulness and composability, and by what means can this be assessed?

In this research agenda, trustworthiness is examined architecturally through governability, explainability, provenance, accountability and safe architectural evolution, rather than through model performance characteristics alone.

The literature reviewed suggests several candidate architectural concepts that warrant investigation, including reasoning participant, reasoning interaction, reasoning context, reasoning boundary and reasoning contract. Whether these are genuinely new abstractions, refinements or syntheses remains a research question.

These questions imply a progression in which each stage depends on evidence produced by the previous one (Fig. 4). A design science orientation is expected to be appropriate, since the work develops and evaluates artefacts, while the detailed methodology and evaluation design will be refined following the literature review and supervisory guidance. Evaluation is expected to compare the resulting architectural artefacts against existing architectural representations using representative enterprise scenarios and structured expert review. The study will define explicit criteria for selecting scenarios, expert participants and comparison baselines. [@hevner;@peffers;@yin;@runeson]

::: {custom-style="Figure"}
![](media/image3.png){width=4.8in height=2.56in}
:::

::: {custom-style="Caption"}
**Fig. 4.** Proposed research progression. A prototype, in the form of a provisional reference implementation, may be developed where appropriate to support evaluation; it instantiates the architectural contribution but is not itself the contribution.
:::

The ordering matters to the argument. The prototype is conditional, depends on the preceding architectural work, and is introduced only where appropriate to support evaluation. A control plane developed before the architectural contribution had been determined would risk privileging an implementation form before the research had shown which architectural constructs are warranted; developed afterwards, it is an instantiation through which the architecture can be demonstrated and evaluated across representative enterprise scenarios.

# 8 Expected Contributions of the Research Programme

Section 1.2 stated the contributions of this position paper. The following are the expected contributions of the wider research programme it motivates. They are expectations rather than results, and none is claimed here.

**Primary architectural contributions.**

- **Architectural principles** for engineering distributed reasoning, identified, adapted or developed and evaluated through the research.
- **Architectural abstractions** for representing distributed reasoning, identified, extended, synthesised or developed and evaluated through the research.
- **A conceptual model** defining the relationships among the abstractions, developed, evaluated and refined through the research.

**Supporting artefacts.**

- **A reference architecture** for integrating distributed reasoning with existing enterprise constructs.
- **A prototype**, where appropriate, in the form of a provisional reference implementation, potentially taking the form of a distributed reasoning control plane. In design science terms the prototype supports evaluation of the architectural contribution; it is not itself the contribution.
- **An evaluation framework and evidence** concerning architectural expressiveness, governability, explainability, evolvability, usefulness and composability.

The literature review will determine whether existing architectural concepts are sufficient, require extension or synthesis, or whether new abstractions are warranted.

# 9 Conclusion

AI-native hybrid enterprise systems appear to challenge existing software architecture by distributing reasoning across heterogeneous computational and human participants. Established architectural styles describe the execution of such systems well and their reasoning only incidentally; adjacent research disciplines supply important foundations without yet having been brought together into a coherent architectural account. This paper has positioned distributed reasoning as a candidate software architecture concern and outlined a research agenda for determining its architectural implications. Its immediate contribution is not a solution, but a well-posed question, a sharpened gap and a programme for closing it. The research progression outlined in Fig. 4 provides a structured path for investigating, developing and evaluating any resulting architectural contributions.

The implications extend beyond the immediate research question. If the proposed programme confirms that distributed reasoning constitutes an architecture-significant concern, the consequences would be felt in several places at once: in enterprise architecture modelling languages, which would require constructs for reasoning participation, authority and evidence; in software architecture viewpoints and documentation practice, which would require a means of describing reasoning alongside structure and behaviour; in reference architectures for enterprise AI, in which provenance and accountability would become explicit rather than incidental; and in platform engineering practice, in which the governance of reasoning would become a design obligation rather than a configuration detail. If instead the programme establishes that existing abstractions suffice, that too is a useful result, since it would tell practitioners which combination of existing constructs to reach for, and why.

Every significant shift in software architecture has been accompanied by new abstractions: the module, the object, the service, the microservice, the event. Each began life as an implementation detail and became architecture when practitioners found that they could no longer describe, govern or evolve their systems without it. AI-native hybrid enterprise systems may represent the next such shift. Whether distributed reasoning becomes one of those abstractions — or whether the abstractions already available prove sufficient once properly composed — is the question this research agenda sets out to answer. It is a question worth asking deliberately, because the alternative is to answer it by default. The research programme proposed here therefore seeks not merely to improve AI implementations, but to determine whether software architecture itself is entering a new stage of its evolution.

**Disclosure of Interests.** The author has no competing interests to declare that are relevant to the content of this article.

# References

<!--REFERENCES-->

# Document History

::: {custom-style="Caption"}
**Table 5.** Document history. Versions 0.1 to 0.4 are superseded; v1.0 is the frozen master from which publication versions are derived.
:::

| Version | Date | Notes |
|:------|:-------------|:--------------------------------------------------------------|
| 0.1 | — | Initial concept |
| 0.2 | 2 August 2026 | Research question, aim and objectives, research agenda, expected contributions, initial figures and reference base |
| 0.3 | 6 August 2026 | Explicit contributions; comparison against six architectural styles (Sect. 5); end-to-end regulated lending scenario (Sect. 4.1); traditional versus AI-native comparison (Table 2); strengthened conclusion; reformatted to Springer LNCS |
| 0.4 | 6 August 2026 | Title revised to state the position; abstract framing sentence; future-impact paragraph in the conclusion; Fig. 3 redrawn at print scale |
| **1.0** | **6 August 2026** | **Master Research Version.** Scope statement; novelty positioned explicitly against AI engineering, MLOps, multi-agent systems and enterprise AI platforms; "Why this matters now"; prototype wording aligned with design science; closing sentence on the evolution of software architecture |
