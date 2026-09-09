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
**Abstract**—Enterprise systems increasingly reach conclusions rather than merely execute steps. A language model interprets a request, a knowledge graph supplies evidence, a policy engine constrains the outcome, risk models estimate, and an accountable human decides. Our architectures describe that arrangement as components, interfaces and a workflow, and say almost nothing about the reasoning on which the outcome actually depends. This article argues that distributed reasoning deserves first-class architectural treatment, shows where six familiar architectural styles leave it implicit, and sets out what architects can do about it now.
:::

::: {custom-style="IEEEKeywords"}
**Index Terms**—Software architecture, AI-native systems, enterprise architecture, distributed reasoning, human-AI collaboration, trustworthy AI.
:::

<!--SECT-1COL-->

# A Decision No Diagram Describes

A customer applies for a business loan. A language model reads the application, the financial statements and two years of correspondence, and produces a structured case. A knowledge graph supplies the customer's group structure, relationship history and prior decisions. A policy engine applies regulatory limits and affordability rules. A fraud model and a credit risk model each return a score with a confidence. A credit officer reviews the file, occasionally overrides a recommendation, and signs. The decision is committed to the core banking system. Eight months later, a regulator asks why it was made.

Every step in that chain is something we know how to draw. There are components, interfaces, a workflow, a transaction boundary and an audit log. Any competent architect can diagram it in an afternoon, and the diagram will be accurate.

It will also be nearly silent about the thing the outcome actually depended on.

Nothing in that architecture records that the credit model contributed an estimate under uncertainty rather than a fact. Nothing records that the policy engine can veto the model while the model cannot veto the policy engine. Nothing records that the officer's judgement carries accountability while the models' outputs are advisory. Nothing records that the evidence a conclusion rested on was superseded three weeks later. And nothing records what a downstream participant may rely on when the language model reports low confidence in its own interpretation.

These are not implementation details. They determine whether the decision can be explained to the regulator, whether the credit model can be replaced without changing who is accountable for what, whether the escalation path is sound, and how the system behaves when two participants disagree. All of this information exists today — in prompt templates, orchestration code, model cards, runbooks and the heads of the people who built the system. It simply does not exist in the architecture.

Under the EU AI Act, creditworthiness assessment of natural persons is a high-risk application, attracting obligations for record-keeping, transparency and human oversight [1]. Those obligations are discharged by the architecture of the system, not by any single model inside it. That is an uncomfortable position to be in when the architecture does not describe the reasoning.

Lending is a convenient example, not a special case. The same shape appears in claims adjudication, clinical decision support, fraud investigation, network fault triage and benefits assessment: a chain of heterogeneous participants, a consequential outcome, an accountable human somewhere in the middle, and an obligation to explain afterwards. What these have in common is not the presence of AI. It is that AI has stopped being an analytical tool that informs a decision somewhere upstream and has become an operational participant inside the decision itself. That transition is what makes the architectural question urgent now rather than eventually, and structural decisions are the expensive ones to revisit once a system is in service.

::: {custom-style="Figure"}
![](media/figure1_reasoning_chain.png){width=3.4in height=5.35in}
:::

::: {custom-style="Caption"}
**FIGURE 1.** The lending chain. Each stage is fully expressible in current architectural practice; the question beneath it is the reasoning the outcome depends on, which current practice leaves implicit.
:::

::: {custom-style="SidebarHead"}
THE TERMS, BRIEFLY
:::

::: {custom-style="Sidebar"}
**AI-native enterprise system.** Sometimes called *AI-native hybrid* systems. An enterprise system in which computational and human participants combine deterministic execution with probabilistic, non-deterministic and judgement-based reasoning, often under uncertainty, to reach business outcomes. *Hybrid* here means integration across heterogeneous participants — models, applications, policy engines, knowledge systems and people — not merely the coexistence of legacy systems and AI.
:::

::: {custom-style="Sidebar"}
**Distributed reasoning.** A collective process in which knowledge, evidence, inference, judgement or decision authority is spread across those participants, whose contributions jointly shape an outcome. Distinct from the decision itself, which is the selection of one outcome from several.
:::

::: {custom-style="Sidebar"}
**Epistemic status.** What kind of claim a contribution is: an assertion, a retrieved fact, an inference, an estimate under uncertainty, or a binding constraint. Systems act on all five, and typically distinguish none of them at the interface.
:::


# Execution Is Not Reasoning

Conventional enterprise architecture is very good at execution. It tells us which component is invoked, in what order, under what transactional guarantees and with what failure semantics. That competence is not in question, and none of it becomes obsolete.

What AI-native systems add is a second thing to manage. Alongside execution there is now reasoning: who contributed to a conclusion, on what evidence, with what confidence, under whose authority, and with what obligation to justify it afterwards. These are structural properties. They constrain which participants may contribute to an outcome, what may cross between them, and where authority ends — and structure is the traditional subject matter of software architecture.

It helps to separate reasoning from decision-making. A decision is the selection of an outcome. Reasoning is the process by which heterogeneous participants contribute knowledge, evidence, inference, judgement and authority that inform it. A system can reason extensively and decide little, or decide constantly on reasoning that is shallow. Architecturally, it is the contribution and the authority — not the moment of selection — that determine whether an outcome can be explained, governed or safely changed.

Table 1 sets out the shift. Read it as additive rather than substitutive: services, workflows, transactions and interfaces all remain, and systems of record still depend on them. What changes is that each familiar construct acquires a reasoning counterpart that we currently represent with far less rigour.

::: {custom-style="Caption"}
**TABLE 1.** What changes architecturally. The third column is additive: the deterministic constructs remain.
:::

| Element | Traditional | AI-native (additive) |
|:--------------|:------------|:--------------------------|
| Units | Services, components | **+ reasoning participants**: models, agents, humans |
| Flow | Workflow | **+ reasoning flow**: contribution, deliberation, escalation |
| Correctness | Transactions, audit logs | **+ evidence and justification** |
| Interface | API contracts | **+ knowledge, context, confidence** |
| Participants | Components, users | **+ humans as accountable participants** |
| Failure | Timeout, rollback | **+ reasoning failure**: superseded evidence, exceeded authority, disagreement |
| Question | Was it executed correctly? | Was it reasoned soundly, on what evidence, under whose authority? |

The right-hand column is not a proposal for new notation. It is a list of things that are true of systems being built right now, and that our architecture descriptions do not capture.

It is worth being explicit about what this argument is not. It is not a call for a new platform, framework or orchestration technology; the market is supplying those at a healthy rate. Nor is it a criticism of AI engineering or multi-agent research, both of which are doing what they set out to do. It is a narrower and more awkward claim: that the most consequential behaviour of these systems is described outside the architecture, and we have not yet decided whether it belongs inside it.

# Why Familiar Styles Leave It Implicit

The natural objection is that we already have styles for this. It is worth taking that objection seriously, because each candidate genuinely answers an important question — just not this one.

**Service-oriented architecture** makes the contract first-class, and it serves this system well: the credit model is a service, the policy engine another, both described as business capabilities [2]. But a contract expresses syntax, protocol and service level. It can promise a score within 200 milliseconds at a stated availability. It has no vocabulary for saying that the score is an estimate rather than a fact, that it is advisory and may be overridden, or that it should not be relied on below a confidence threshold. Consumers encode those assumptions in code, where nobody reviews them.

**Event-driven architecture** is the most promising of the familiar styles: an append-only log is a natural substrate for provenance, and the lending chain publishes faithfully as a sequence of events [3]. The limitation is semantic. An event asserts that something happened; it does not distinguish an assertion from an inference, or a binding constraint from an advisory opinion. Ordering and causality are well served; justification and authority are not.

**Microservices** make independent deployability and bounded ownership first-class, answering a question that matters enormously in enterprises: who can change what, and when [4]. From that perspective, swapping one credit model for another is a routine substitution behind a stable interface. The swap may still change the explainability of the outcome, the balance of authority between model and officer, and what the bank can tell a regulator. Bounded contexts bound data and ownership; they do not bound authority over conclusions.

**Multi-agent systems** are the closest existing candidate, making autonomy, delegation, commitment and interaction protocols first-class [5]. The difficulty is fit rather than adequacy. These abstractions presuppose participants that are broadly alike, speak shared protocols and have something like intentional state. Our chain has none of that uniformly: a policy engine has veto authority but no intentions; a statistical model has no communicative intent; a credit officer is a legally accountable person whose authority no software agent possesses. The human appears in such models as environment or user, rarely as a participant carrying accountability.

**AI engineering and MLOps** make the model lifecycle first-class — data, training, validation, deployment, monitoring, drift, versioning — and govern each individual model well [6], [7]. But the unit of analysis is the model, not the collective. They tell us whether the credit model is fit, monitored and correctly versioned. They do not tell us whether the conclusion produced jointly by a language model, a knowledge graph, a policy engine, two risk models and a human officer is sound, explainable or safely revisable. Model cards document a component admirably [8]; nothing comparable documents the arrangement it sits in.

**Enterprise AI platforms and agent frameworks** make the pipeline first-class: a graph of calls linking prompts, tools, retrievers, routers and guardrails, with tracing attached [9], [10]. Two things limit them as an answer. A graph of calls is an execution description — authority, provenance and epistemic status live inside it as prompt text and configuration rather than as structures anyone can review independently of the implementation. And they are products rather than styles: vendor-specific, fast-moving, and not yet a shared vocabulary in which to compare designs before building them.


Taken together, these styles describe the execution of AI-native systems well and their reasoning only incidentally. In none of them is there an abstraction whose job is to say who contributed to a conclusion, on what evidence, with what confidence, under whose authority, and with what obligation to justify it later [11].

# Three Signs You Already Have This Problem

This is not a hypothetical concern for systems that do not yet exist. Three symptoms show up consistently in teams running AI-native systems in production, and each is a reasoning gap presenting as something else.

**Answering "why" requires reading code.** When a customer disputes an outcome or an auditor asks how a conclusion was reached, the answer is assembled by someone opening the orchestration service and the prompt templates. If the architecture cannot answer the question and only the implementation can, the reasoning is not architected — it is emergent.

**Nobody can size the blast radius of a model change.** Ask what breaks if the credit model is replaced with a better one. Teams can answer confidently about latency, cost and interface compatibility, and hesitate about explainability, accountability and regulatory position. That hesitation is the missing view speaking.

**Incident reviews have a category with no remedy.** Look for post-incident findings recorded as "the model was wrong" or "the output was not grounded". These are usually closed with a prompt change or a fine-tuning ticket. Compare that with how the same organisation handles a failed transaction, where the remedy is structural and durable. The asymmetry is not because reasoning failures matter less. It is because we have no architectural vocabulary in which to fix them.

None of these symptoms is a sign of a badly run team. They are what happens when a genuinely new concern arrives before the abstractions that would let us handle it.

# When Reasoning Fails

Architects reason about failure, and this is where the gap becomes operational rather than philosophical.

Execution failures are well served by what we have: a timeout, an unavailable service, a rolled-back transaction. We have patterns, and they work. Reasoning failures are a different species:

- a conclusion reached on evidence that has since been superseded;
- a participant that exceeded its authority;
- an unresolved disagreement between two participants — the fraud model says fraud, the credit model says approve;
- a confident recommendation that cannot be justified afterwards.

None of these trips a circuit breaker. Every one of them is a production incident waiting to be discovered by an auditor.

Take the disagreement case concretely. The fraud model scores the application as likely fraudulent; the credit risk model recommends approval; the policy engine finds no violation; the language model's summary, on which both partly rely, was produced with low confidence from a poorly scanned document. What should the system do? Every answer is architectural. Escalate to a human — but which human, with what authority, and holding what evidence? Let the more conservative model win — that is a policy encoded somewhere, and it should be somewhere reviewable. Ask the language model to re-interpret — now the reasoning has a cycle, and cycles need termination conditions. Teams resolve this competently today, but in orchestration code, where it is invisible to anyone reviewing the architecture and hard to change with confidence.

The containment question matters most. A degraded reasoning state — a hallucinated recommendation, an invalid inference, superseded evidence — must not propagate unchecked into the systems of record. In practice, the deterministic parts of these systems are already doing this work: the policy engine, the transaction boundary and the human approval step function as containment boundaries whether or not anyone designed them as such. Making that role explicit, and deciding deliberately where those boundaries belong, is an architectural decision that most teams are currently making by accident.

# What Architects Can Do Now

None of this requires waiting for new notation. Six moves are available today, and each is a modest extension of practice architects already have.

**Record epistemic status in the interface.** When a service returns a score, say in the contract what kind of thing it is: an assertion, an inference, an estimate with a confidence, or a binding constraint. Consumers are making that judgement anyway, usually by reading the implementation or asking the team that owns it. Writing it into the contract costs a field and a sentence of documentation, turns a tacit assumption into something a reviewer can challenge, and survives the departure of whoever knew.

**Make authority explicit and directional.** Document which participants can override which, and where that authority stops. "The policy engine may veto any model output; no model may override policy; the credit officer may override any model but not policy" is three clauses, and it is architecture. Its absence is precisely why escalation paths are hard to reason about and why nobody can answer confidently what happens when two components disagree. Authority is directional, and writing it as a directed relation exposes cycles and gaps immediately.

**Carry provenance and recency with conclusions.** Record which evidence a conclusion rested on and when that evidence was current. Superseded evidence is the reasoning equivalent of a stale cache, and deserves the same architectural attention we give to cache invalidation. The practical test is whether, given a decision made eight months ago, you can reconstruct what was known at the time. If reconstructing it requires archaeology across four systems, that is an architectural finding.

**Model the human as a participant, not a screen.** If a credit officer carries accountability for the outcome, they belong in the reasoning structure, not at the end of it as a user of an interface. Represent the authority they hold, the evidence they must be given to exercise it, and the obligations that come with it. Systems that treat the accountable human as a UI concern tend to discover at audit time that they were approving conclusions they had no practical means of evaluating.

**Put deterministic containment between reasoning and systems of record.** Decide deliberately which boundary stops a bad inference from reaching the ledger, and make it visible in the architecture rather than incidental to it. Most systems already have such boundaries — a policy check, a transaction, an approval step — doing this job by accident. Naming them as containment boundaries changes how they are reviewed, tested and modified, in the same way that naming a bulkhead changes how you treat it.

**Treat model substitution as an architectural change.** A model swap that is invisible in the deployment view may still change the explainability of outcomes, the balance of authority between model and human, and what you are able to tell a regulator. If it does, it warrants architectural review rather than a release note. A useful heuristic: if the substitution would change your answer to "why was this decided?", it is an architectural change regardless of how cleanly it fits behind the interface.

Practically, this amounts to maintaining a reasoning view alongside the component, deployment and data views you already keep [12]. It need not be formal to be useful, and it need not be long: the accompanying sidebar shows the whole thing for the lending system. A single page naming the participants, their epistemic status, their authority relationships and their evidence sources will tell a new team member — or a regulator — more about the system than the component diagram will.

::: {custom-style="SidebarHead"}
A REASONING VIEW, IN ONE PAGE
:::

::: {custom-style="Sidebar"}
For the lending system, a reasoning view need be no longer than this. It is not notation; it is the set of facts a component diagram omits.
:::

::: {custom-style="Sidebar"}
**Participants and epistemic status.** LLM interpreter — inference, revisable, confidence reported. Knowledge graph and retrieval — retrieved evidence, provenance and as-at date carried. Policy engine — binding constraint. Fraud and credit models — estimates under uncertainty, advisory. Credit officer — accountable judgement.
:::

::: {custom-style="Sidebar"}
**Authority.** Policy engine vetoes any model output. Credit officer overrides any model, never policy. No model overrides another; disagreement above a threshold escalates to the officer with both scores and their evidence.
:::

::: {custom-style="Sidebar"}
**Evidence and recency.** Every conclusion cites the evidence it rests on and the as-at date. Evidence older than the policy window invalidates the conclusion rather than the record.
:::

::: {custom-style="Sidebar"}
**Containment.** No model output reaches core banking except through the policy engine and the officer's approval. Both are containment boundaries and are tested as such.
:::

::: {custom-style="Sidebar"}
**Justification.** For any decision, the system can reproduce participants, contributions, evidence as-at the decision, and the authority exercised — without reading code.
:::

# The Open Question

Every significant shift in software architecture has been accompanied by new abstractions: the module, the object, the service, the microservice, the event. Each began as an implementation detail and became architecture when practitioners found they could no longer describe, govern or evolve their systems without it.

Whether distributed reasoning becomes one of those abstractions is genuinely open. It may be that the constructs we already have are sufficient once properly composed, and that the useful contribution is showing how to compose them. It may be that they are not. What seems no longer defensible is to keep assuming the question is settled while building systems whose most consequential behaviour our architecture descriptions do not mention.

The systems are already in production. The reasoning is already distributed. The only real choice is whether we describe it deliberately, or continue to answer the question by default. The next generation of enterprise AI systems will be judged not only by what they decide, but by how well their reasoning can be described, governed and evolved.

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

# Author Biography

::: {custom-style="Bio"}
**Nusrat Loli** is a software architect and AI platform engineering leader with nearly two decades of experience designing enterprise platforms, cloud-native systems and AI-enabled software architectures, based in Sydney, Australia. Her current research focuses on software architecture for AI-native enterprise systems, enterprise AI platforms and trustworthy AI. Contact: lolinusrat@gmail.com.
:::

# References

<!--REFERENCES-->
