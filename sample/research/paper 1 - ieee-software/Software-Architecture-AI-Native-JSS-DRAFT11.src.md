---
title: "Distributed Reasoning as a First-Class Architectural Concern: A Reasoning Viewpoint and a Study of 33 Published AI-System Architecture Descriptions"
author: "Nusrat Loli, Independent Researcher"
venue: "Journal of Systems and Software (target)"
draft: "DRAFT11 — JSS research-article structure, 12 September 2026"
---

<!-- §17 restructure of DRAFT10 (IEEE Software magazine geometry).
     Structure per protocol §17 / §18 step 13:
     Introduction · Related Work · Reasoning Viewpoint · Study Design · Results ·
     Discussion · Threats to Validity · Conclusion.
     NOTE: the IEEE custom-style divs of DRAFT10 are removed; build_ieee_software.py
     needs a JSS template before this produces a .docx. -->

# Abstract

Enterprise systems increasingly reason toward outcomes rather than merely executing predefined
workflows. A language model interprets a request, a knowledge layer supplies evidence, risk models
estimate, a policy engine constrains, and an accountable human decides. Conventional architectural
views describe that arrangement as components, interfaces, and a workflow, yet the reasoning on
which the outcome depends — what kind of claim each participant contributed, on what evidence, under
whose authority, and through which control — is not consistently represented as an architectural
concern.

We propose a **reasoning viewpoint**: six elements, nine relations, and five conformance constraints (C1–C5)
for describing, at design time, how heterogeneous human and computational participants jointly shape
a consequential outcome. We then report two studies against a protocol frozen and dated before any
search was run.

A **corpus study** coded 33 published AI-system architecture descriptions, drawn by seeded random
sampling from four declared strata, against five criteria, with every judgment published with its
verbatim evidence. Evidence identification is the flattest concern measured: 29 of 33 artifacts
score exactly 1 and only 4 reach 2 — architectures tie conclusions to information but almost never
represent the point in time that information describes. Reconstructable justification is the weakest,
and the only criterion whose mean falls below 1. Containment, by contrast, is the *strongest*
criterion at 48% fully explicit, so the familiar claim that such controls are rarely represented is
not supported; what the data support is that their representation is highly uneven across strata.
Where a mandated schema exists — the UK Algorithmic Transparency Recording Standard — attribution,
authority, and containment are represented near-uniformly, and point-in-time capture is not,
demonstrating that explicit representation can be designed into architecture descriptions and that
what a schema omits stays omitted. Across the corpus the five concerns occupy systematically
different loci, with a mean of 1.94 loci per criterion instance and several concern-by-locus cells
containing zero observations in a structured pattern.

A **reconstruction sub-study** applied the viewpoint to eight of those artifacts, drawn before coding
began. No evaluated case required a new metamodel element or relation; therefore, the pre-specified
structural disconfirmation condition was not met. However, ten distinct representational gaps across
eleven cases show that structural coverage does not imply representational completeness. Four of
those gaps fall on a single element, `ContainmentBoundary`, which records where a control sits but
not what it contains, when it acts, how it acts, or how well.

We report both studies' execution defects explicitly, including a coding order that confounds
stratum with coding position and a coherence measure that proved degenerate for structural reasons.

**Keywords:** software architecture; AI-native systems; architecture viewpoints; distributed
reasoning; accountability; trustworthy AI; empirical software engineering.

# 1. Introduction

A customer applies for a personal loan. A language model interprets the application and supporting
documents and produces a structured case. A knowledge layer supplies the customer's relationship
history, existing exposures, and relevant prior interactions. Fraud, affordability, and credit-risk
assessments contribute scores and indicators. A policy engine applies eligibility, regulatory, and
lending constraints. A decision service combines these contributions and either determines an
outcome within policy or refers the case to a credit officer, who evaluates the evidence and may
approve, decline, or override an advisory recommendation within delegated authority. The decision is
committed to the core banking system. Eight months later, a regulator asks why it was made.

Every step in that chain is something conventional architectural views can represent: components,
interfaces, workflow, transaction boundaries, and audit mechanisms. Such a diagram may be accurate
while leaving the reasoning on which the outcome depends distributed across other artifacts rather
than represented as one architectural concern.

The component-and-workflow view alone does not necessarily record that the credit model contributed
an estimate under uncertainty rather than a fact. Nor does it necessarily show that policy
constraints bound the permitted outcome while model recommendations remain advisory, that the officer
is accountable for the judgment while the models' outputs are not, that the evidence a conclusion
rested on was superseded three weeks later, or what a downstream participant may rely on when the
language model reports low confidence in its own interpretation.

These are not merely implementation details. They determine whether the decision can be explained to
the regulator, whether the credit model can be replaced without changing who is accountable for what,
whether the escalation path is sound, and how the system behaves when two participants disagree.
Much of this information may exist in prompt templates, orchestration logic, model documentation,
runbooks, and operational knowledge without being represented explicitly in the architecture.

Regulatory and risk-management frameworks increasingly require consequential AI-supported decisions
to be governed, traceable, and subject to appropriate human oversight. The EU AI Act provides one
explicit example: AI used to assess the creditworthiness of natural persons is classified as high
risk [1]. Meeting these concerns depends on the architecture of the overall system, not merely on any
single model inside it.

Lending is a convenient example, not a special case. The same shape appears in claims adjudication,
clinical decision support, fraud investigation, network fault triage, and benefits assessment: a
chain of heterogeneous participants, a consequential outcome, an accountable human somewhere in the
middle, and an obligation to explain later. What these have in common is not the presence of AI. It
is that AI has stopped being an analytical tool that informs a decision somewhere upstream and has
become an operational participant inside the decision itself.

**FIGURE 1.** The lending chain. Each stage is fully expressible in current architectural practice;
the questions beneath the stages expose reasoning concerns that may remain implicit.

![](media/figure1_reasoning_chain.png)

## 1.1 Execution is not reasoning

Conventional enterprise architecture is very good at execution. It tells us which component is
invoked, in what order, under what transactional guarantees, and with what failure semantics. That
competence is not in question, and none of it becomes obsolete.

Alongside execution, architects increasingly need to represent reasoning: who contributed to a
conclusion, on what evidence, with what confidence, under whose authority, and with what obligation
to justify it afterwards. These are structural properties. They constrain which participants may
contribute to an outcome, what may cross between them, and where authority ends — and structure is
the traditional subject matter of software architecture.

It helps to separate reasoning from decision-making. A decision is the selection of an outcome.
Reasoning is the process by which heterogeneous participants contribute knowledge, evidence,
inference, judgment, and authority that inform it. Architecturally, it is the contribution and the
authority — not the moment of selection — that determine whether an outcome can be explained,
governed, or safely changed.

Table 1 sets out the shift. Read it as additive rather than substitutive: services, workflows,
transactions, and interfaces all remain.

**TABLE 1.** What changes architecturally. The third column is additive: the deterministic constructs
remain.

| Element | Traditional | AI-native (additive) |
|:---|:---|:---|
| Units | Services, components | **+ reasoning participants**: models, agents, humans |
| Flow | Workflow | **+ reasoning flow**: contribution, deliberation, escalation |
| Correctness | Transactions, audit logs | **+ evidence and justification** |
| Interface | API contracts | **+ epistemic status, context, confidence** |
| Participants | Components, users | **+ humans as accountable participants** |
| Failure | Timeout, rollback | **+ reasoning failure**: superseded evidence, exceeded authority, disagreement |
| Question | Was it executed correctly? | Was it reasoned soundly, on what evidence, under whose authority? |

## 1.2 Contributions and research questions

This paper makes four contributions:

1. A **reasoning viewpoint** — six elements, nine relations, five conformance constraints — for
   representing distributed reasoning at design time (Section 3).
2. An **empirical account of current practice**: 33 published AI-system architecture descriptions
   coded against five criteria under a pre-registered protocol, with every judgment published with
   its evidence (Sections 4–5).
3. A **locus analysis** showing that the five concerns occupy systematically different kinds of
   architectural material, which is the quantitative form of the claim that they live in different
   places (Section 5.4).
4. An **evaluation of the viewpoint against independently authored architectures**, reporting ten
   representational gaps found, of which five appeared only in other people's architectures and not
   in cases we constructed ourselves (Sections 5.6 and 6).

**RQ1 (applicability).** Can the viewpoint's elements, relations, and conformance constraints C1–C5 represent
distributed reasoning across heterogeneous AI-enabled systems without domain-specific extension?

**RQ2 (explicitness).** To what extent do published AI-system architecture descriptions explicitly
represent the five concerns?

**RQ3 (coherence).** Where those concerns are represented, are they brought together in one coherent
architectural representation, or distributed across multiple kinds of artifact?

**RQ4 (gap profile).** Which concerns are least often explicit, and does the pattern differ by
source stratum?

# 2. Related Work

Existing architectural and engineering approaches already address important parts of this problem.
Each answers a different question well, and each leaves a different part of distributed reasoning
implicit.

**Service-oriented architecture** makes the service contract a first-class design concern [2]: the
credit model is one service and the policy engine another. But a contract expresses syntax, protocol,
and service level. It can promise a score within 200 milliseconds at a stated availability. A
conventional service contract does not inherently express whether the score is an estimate rather
than a fact, whether it is advisory and may be overridden, or whether it should not be relied on
below a confidence threshold. Consumers often encode those assumptions in implementation code, where
they are less visible to architectural review.

**Event-driven architecture** captures the lending chain naturally as a sequence of events [3], and
an append-only log provides a useful substrate for provenance. The limitation is semantic. An event
records that something happened; the event abstraction does not inherently distinguish an assertion
from an inference, or a binding constraint from an advisory opinion. Ordering and causality are well
served; justification and authority are not.

**Microservices** make independent deployability and bounded ownership first-class, answering a
question that matters enormously in enterprises: who can change what, and when [4]. From that
perspective, swapping one credit model for another can appear to be a routine substitution behind a
stable interface. The swap may still change the explainability of the outcome, the balance of
authority between model and officer, and what the bank can tell a regulator. Service boundaries
establish ownership and change boundaries; they do not make authority over conclusions explicit.

**Multi-agent systems** make autonomy, commitment, and interaction protocols first-class [5],
bringing them closer to the reasoning concerns considered here. The difficulty is fit rather than
adequacy. These abstractions typically model participants as agents interacting through shared
protocols and, in many formulations, possessing intentional state. Our chain is more heterogeneous: a
policy engine enforces binding constraints without possessing intentional state; a statistical model
contributes an estimate without acting as an intentional agent; and a credit officer carries human
accountability and delegated decision authority. Those differences are not naturally represented by a
uniform agent abstraction.

**AI engineering and MLOps** make the model lifecycle first-class — data, training, validation,
deployment, monitoring, retraining, and versioning — and provide practices for managing individual
models [6]. But their unit of concern is the model and its supporting system, not the heterogeneous
participants whose contributions jointly shape an outcome. Model cards document an individual model
[7]; they do not document the authority relationships among the participants surrounding it.

**Decision provenance and system-level accountability** come closer. Decision provenance records how
information and decisions flow through socio-technical systems, so that outcomes can be traced and
attributed [8]. Reviewability structures the record of an automated decision across its whole
lifecycle, drawing on how administrative law reviews the decisions of human officials [9].
Documentation practice has moved beyond the individual model to the service and the intended use case
[10], and work on human oversight establishes what an overseer actually requires: the authority to
intervene, sufficient access to the situation, and the information to judge it [11]. These approaches
establish that provenance, oversight, and accountability are system-level concerns rather than
model-level ones. They are organized around producing an account of a decision for later review. The
architectural question that remains is different: how to represent, at design time, the epistemic
status of heterogeneous contributions together with the authority relationships that determine what
each participant is permitted to influence.

**Responsible-AI patterns, reference architectures, and agent frameworks** make the composition of
models, retrieval, tools, and actions explicit, and increasingly treat responsible-AI qualities as
design concerns through pattern catalogues and reference architectures for foundation-model-based
systems [12]–[14]. This is close to the concern considered here, and supplies much of what a designer
needs: guardrails between a model and its environment, patterns for human involvement, and a layered
decomposition to build against. What it provides is a prescribed structure to build. What it does not
provide is a way to describe, for a system already decomposed however its designers chose, which
participant contributed what kind of claim, on whose authority, and through which boundary.

**Agent authorization, governance, and runtime control** address these relationships more directly,
each from a different discipline. Authenticated-delegation work gives agents scoped, restrictable
permissions and a verifiable chain of whom an agent acts on behalf of, extending established identity
and access protocols [15]. Governance frameworks model human and machine actors relationally, as
positions along continua rather than discrete categories, and treat decision authority and
accountability configuration as separate dimensions [16] — a separation this paper builds on rather
than claims. Runtime frameworks monitor authorization continuously and apply graduated containment as
agent behaviour drifts from its goal [17], and recent reference architectures decompose runtime
governance into enforcement planes with composite principals whose authority attenuates through
delegation chains [22]. Adjacent assurance work maps audit findings against a layered
decomposition to produce an architecture-aware assurance posture [23]. Between them these establish
authority, accountability and containment as concerns requiring deliberate treatment: as an
access-control problem, a governance problem, an operational one, and an assurance one respectively.
What none provides is a design-time description in which those relationships can be reviewed before
the system runs.

**Human–AI decision architectures** come closest of all. HADA wraps both language-model agents and
legacy algorithms in role-specific stakeholder agents, propagates and versions alignment objectives
and value constraints across them, and demonstrates end-to-end decision lineage — in a credit-scoring
proof of concept, the same domain as the example used throughout this paper [18]. Its contribution is
a stakeholder-agent reference architecture and an alignment mechanism: it prescribes a structure to
build. The viewpoint proposed here abstracts over the decomposition instead, describing the reasoning
relationships of a system built to whatever architecture its designers chose, and adds the
contribution semantics, scoped authority limits, and containment boundaries that a lineage record
does not itself supply.

Two recent results reinforce why contribution semantics belong in the architecture rather than in the
implementation. One formalises how propositions carrying weak or absent warrant become admissible
simply by crossing an architecturally trusted interface, and shows the effect is architecturally
determined rather than accidental [19]. The other argues that the epistemic status and temporal
validity of decisions require explicit representation, including mechanisms that surface evidence
which has expired [20].

**Empirical studies of AI system architecture** have begun to characterise design decisions at
corpus scale. The closest is a protocol-guided, source-grounded study of 70 agent-system projects,
which identifies recurring design dimensions including safety mechanisms and orchestration, and
reports that intermediate isolation is common while high-assurance audit is rare [24]. Its unit of
analysis is the project, read through source code and technical materials, rather than the published
architecture description read against a rubric, and it does not measure attribution, authority,
epistemic status or evidence provenance. It is nonetheless the nearest methodological neighbour to
the corpus study reported here, and Section 6.1 returns to it because one of its findings converges
with ours from an entirely different direction.

## 2.1 The boundary of this contribution

Prior work establishes that authority, accountability, provenance, epistemic validity, runtime
containment, and human oversight each deserve deliberate treatment, and supplies mechanisms for
each. **We claim none of those observations.** What remains less directly addressed is their
integration as a *concern-specific, design-time software-architecture viewpoint* that represents how
heterogeneous human, AI, and deterministic participants collectively shape a consequential outcome:
the epistemic status of each contribution, the evidence on which it depends, the authority under
which it may influence the result, and the containment boundaries through which reasoning reaches
consequential system state.

One distinction separates this proposal from the largest group of neighbours and is worth stating
once, plainly, rather than leaving it to be inferred. **Authenticated delegation, runtime governance
frameworks, five-plane enforcement architectures and stakeholder-agent architectures are all
mechanisms that prescribe a structure to build and, in most cases, enforce it while the system runs
[15], [17], [18], [22]. This paper proposes neither a mechanism nor a structure to build. It proposes
a description convention** — what an architecture description must represent about distributed
reasoning, for a system decomposed however its designers chose, reviewable before the system runs and
independent of whatever enforces it afterwards.

We call the architectural representation of these relationships a **reasoning viewpoint**, in the
established sense of a viewpoint as the conventions governing how a particular concern is framed in a
view of a system [21]. Its proposed contribution is not a new provenance or governance mechanism, but
a design-time view of how heterogeneous human and computational participants collectively reason
toward an outcome. The framing earns its place empirically as well as conceptually: **the locus
result in Section 5.4 — five accountability concerns occupying systematically disjoint kinds of
architectural material — is not obtainable without treating the five as one concern set**, which is
why no provenance or governance study reports it. Sections 5.6 and 6 then report an evaluation that
exposes where the first version of the view is insufficient.

# 3. The Reasoning Viewpoint

The concern the viewpoint frames is narrow and specific: how heterogeneous participants contribute to
a consequential outcome, what epistemic status those contributions carry, what evidence they depend
on, what authority governs their influence, who is accountable for the result, and where reasoning is
contained before it changes consequential state. Its stakeholders are architects, risk and compliance
functions, auditors and regulators, accountable operators, and the owners of the models and services
involved.

The viewpoint prescribes no component decomposition, orchestration technology, or governance process,
and it is explicitly **not** a runtime provenance record. It describes a design-time reasoning
structure that those can then be built to serve. It is concern-specific rather than comprehensive:
deployment, performance, scalability, security, and other concerns remain in complementary views
unless they materially affect the reasoning or the consequential decision path.

**TABLE 2.** Elements of the reasoning viewpoint.

| Element | Definition | Lending instance |
|:---|:---|:---|
| Participant | Human or computational entity that produces, constrains, evaluates, or commits contributions | Credit-risk model; policy engine; credit officer |
| Contribution | A claim, assessment, constraint, or judgment produced by a participant | Credit-risk estimate; eligibility constraint |
| Evidence | Information on which a contribution depends, and whose provenance and temporal validity may affect it | Application documents; customer history |
| Authority | A directed, scoped grant of permitted influence held by a participant | Officer's delegated authority over referred cases |
| Containment boundary | A control through which specified contributions must pass before they can affect consequential state | Policy check; referral rules; officer approval |
| Outcome | A consequential conclusion or state transition jointly shaped by the structure | Approve, decline, or refer |

**TABLE 3.** Relations. Together with Table 2 these define what a conforming view must represent.

| Relation | Domain → range | Meaning |
|:---|:---|:---|
| produces | Participant → Contribution | The participant is the responsible originator |
| reliesOn | Contribution → Evidence | Epistemic dependence; evidence change may affect validity or require reassessment |
| contributesTo | Contribution → Contribution or Outcome | Formative influence |
| constrains | Contribution → Contribution or Outcome | Bounds the permitted set |
| holdsAuthority | Participant → Authority | The participant holds this scoped grant |
| governs | Authority → Contribution or Outcome | Defines what the authority permits the participant to influence |
| mayOverride | Participant → Contribution | Permission to supersede a specific contribution |
| escalatesTo | Participant or Contribution → Participant | Transfers responsibility on a stated trigger |
| passesThrough | Contribution or Outcome → Containment boundary | Must cross this control before consequential effect |

Figure 4 in Section 3.3 shows all six elements and the relations among them instantiated on one
decision.

## 3.1 Two distinctions that do most of the work

The first separates **epistemic status from authority**. A credit-risk model produces an estimate
that is advisory; a policy engine produces a constraint that is binding; an officer produces a
judgment that is delegated. Epistemic status says what kind of claim a contribution makes; authority
says how far that claim may influence an outcome. The two vary independently, and conflating them is
how an advisory estimate acquires binding force in implementation without anyone having decided that
it should.

The second separates **authority from accountability**. A decision service may hold determinative
authority to commit a state change while carrying no accountability for whether the outcome was
right; an officer may carry statutory accountability while holding authority only over referred
cases. Conventional architectural views do not necessarily make either distinction explicit.

Two representational choices follow. Epistemic status is a property of a *contribution* rather than
of the participant producing it, because the same participant may return a retrieved fact on one path
and an uncertain estimate on another. And authority is represented as a scoped grant — holder, level,
scope, limit, and grantor — rather than as a label, because the useful statements about it are
conditional. "The officer exercises delegated authority for referred cases but may not override
binding policy" carries both a scope and a limit; a view recording only "delegated" has lost the part
a reviewer needs.

## 3.2 Conformance constraints

A view conforms to the viewpoint if it satisfies five constraints. **They are numbered C1–C5 to keep
them distinct from the coding criteria R1–R5 of Section 4.3, which are a separate instrument
measuring a different thing; Section 6.4 is about what happens when the two disagree.**

- **C1, attribution.** Every contribution influencing an outcome is attributable to a producing
  participant, and every consequential outcome identifies an accountable participant.
- **C2, evidence identification.** Every evidence-dependent contribution identifies the evidence it
  relies on, with provenance and an as-at time.
- **C3, influence within authority.** Every contribution influencing an outcome does so within
  explicitly represented authority, and any determinative influence is supported by authority whose
  scope permits it.
- **C4, containment.** Every inference, estimate, or judgment able to affect consequential state has
  an explicitly represented containment boundary governing that effect.
- **C5, reconstructable justification.** For any consequential outcome, both the evidential path and
  the authority path can be reconstructed as they existed at the time of the decision.

The constraints matter more than the vocabulary. They turn the viewpoint into something a design
review can check rather than admire, and they apply equally to a description never intended as a
reasoning view: a conventional architecture can be asked the same five questions, and the difference
in how much of each it can answer is measurable rather than rhetorical. That measurability is what
makes the corpus study of Section 4 possible.

## 3.3 A worked view

Figure 4 gives a complete conforming view for the lending decision used throughout this paper. It is
the smallest artifact that answers the question a reader is entitled to ask of any proposed
viewpoint: *what would an architect actually draw differently?*

The layout follows the metamodel's own structure. A reasoning view has **two paths converging on one
outcome** — an evidential path, in which a participant produces a contribution that relies on
evidence, and an authority path, in which a participant holds an authority that governs the outcome.
C5 requires both to be reconstructable as they stood. Conventional component-and-workflow views draw
the first and have no place to put the second, which is why the lower band of Figure 4 is the part
with no counterpart in existing practice.

Three things in the figure are not expressible in a component diagram. **Epistemic status is carried
per contribution, not per participant**: the credit-risk model emits an `estimate` with required
confidence while the policy engine emits a `constraint` whose `validAt` is a policy version, and the
same participant could emit either on different paths. **Authority is a scoped grant with a stated
limit, not a label**: A3 records that the officer's delegated authority covers referred cases only
and may not override A1, which is the conditional part a reviewer needs and a label loses.
**Accountability is separate from authority**: the decision service holds determinative authority to
commit while carrying no accountability for whether the outcome was right, and the outcome names an
accountable participant on both branches — including the fully automated one.

Constructing this view also produced a finding against the paper's own example. The constraint check
initially failed C1 on the non-referred branch, where no human is involved and the earlier informal
description named nobody answerable. The view records an accountable participant there as an
illustrative design assignment rather than a claim about how lending accountability generally works.
A metamodel that catches an omission in its author's own worked example is behaving as intended.

**FIGURE 4.** A conforming Reasoning View for the lending decision, transcribed from the frozen
worked instance. Upper band: the evidential path — participants produce contributions carrying an
epistemic status, which rely on evidence carrying provenance and an as-at time. Lower band: the
authority path — scoped grants, each with a level, a stated limit and a grantor, governing the
outcome. Contributions reach consequential state only through represented containment boundaries.
The outcome names the system of record it commits to and an accountable participant on every branch,
including the automated one. Element and relation names are those of Tables 2 and 3.

![](media/figure4_lending_view.png)

## 3.4 When to use a reasoning view

The viewpoint is concern-specific and deliberately narrow. It earns its cost when a system has the
following shape, and not otherwise.

**Use a reasoning view when** a model, agent or human contribution can affect consequential state;
**or** several participants hold different epistemic roles, so that an estimate, a retrieved fact and
a binding constraint are combined; **or** authority, override or escalation boundaries matter to the
outcome; **or** evidence can go stale between the moment it is retrieved and the moment it is acted
on; **or** the decision may have to be reconstructed, contested or explained after the fact.

**Do not use one** for ordinary deterministic workflows in which these relationships are immaterial.
A view that records a single service producing a single assertion under no contested authority adds
notation and no information. The viewpoint also does not replace deployment, performance,
scalability or security views, and says nothing about how reasoning is implemented, orchestrated or
executed.

## 3.5 Reasoning failures

Execution failures are well served by established patterns: a timeout, an unavailable service, a
rolled-back transaction. Reasoning failures have a different character: a conclusion reached on
evidence that has since been superseded; a participant that exceeded its authority; an unresolved
disagreement between two participants; a confident recommendation that cannot be justified later.
None is necessarily visible to a conventional circuit breaker.

The containment question matters most. A degraded reasoning state — a hallucinated recommendation, an
invalid inference, or superseded evidence — must not propagate unchecked into systems of record.
Deterministic controls such as policy enforcement, decision rules, transaction boundaries, and, for
referred cases, human approval can act as containment boundaries between probabilistic reasoning and
consequential action. Making those boundaries explicit turns an implementation detail into an
architectural decision. Section 6.2 reports what our own evaluation found about how well the
viewpoint represents them.

# 4. Study Design

The claim under examination is that the reasoning on which a consequential outcome depends is
distributed across architectural, data, governance, and operational artifacts rather than represented
as a coherent architectural concern. The most direct way to examine that claim is to inspect
architecture descriptions themselves.

We therefore analysed a defined corpus of contemporary published AI-system architecture descriptions
against R1–R5, and separately applied the viewpoint to a sample of those same artifacts. Both studies
used only publicly available documents and involved no human participants. **The protocol —
including the rubric, the sampling frame, the analysis plan, and the outcomes that would disconfirm
the argument — was frozen and dated before the first search was run**, and all ten versions of it,
including superseded ones, are in the reproducibility package.

RQ2–RQ4 are answered by the corpus study (Sections 4.1–4.5). **RQ1 is answered primarily by the
reconstruction sub-study** (Section 4.6), which applies the viewpoint to eight independently authored
architectures drawn before coding began; three cross-domain cases we constructed ourselves are
reported separately, and after, as illustrative application only (Section 5.7).

## 4.1 What the study can and cannot show

The rubric measures the explicitness of a *representation*, not the quality of a *system*: an
organisation may govern decision authority impeccably while its published architecture description
says nothing about it. Published descriptions are also written to communicate a design externally and
may omit what internal artifacts record. The study therefore establishes representational prevalence
and dispersion in published architecture artifacts. **It does not establish the prevalence of these
practices within organisations, nor their causal effect on engineering outcomes.**

Separately, that a conforming reasoning view satisfies C1–C5 is an analytic consequence of the
definitions, not a finding, and is not reported as one.

## 4.2 Corpus and sampling

Four strata, assigned by publication route rather than author affiliation: peer-reviewed
software-architecture literature (A); institutional, standards, and government technical
architectures (B); cloud-provider and vendor reference architectures (C); and open-source project
architecture documentation (D). The target was 40 artifacts — 12/8/12/8 by stratum — with a floor of
6 and a cap of 14 per stratum, and a corpus floor of 30. The caps prevent the largest and most
accessible frame from dominating.

Vendor reference architectures are in the primary corpus as a declared stratum rather than relegated
to an appendix, because they are what many practitioners build from. Every result is consequently
reported per stratum, and differences between strata are described rather than interpreted as one
community practising architecture better than another.

Artifacts published or last substantively revised between 1 January 2022 and 31 August 2026 were
eligible. Each search was executed once, on a declared date, and its full result list saved before any
screening. Screening then proceeded in a **seeded random order** (seed 20260906) published in full,
including candidates never reached. To be included, an artifact had to present an architecture
description rather than a survey or policy framework; include an AI, ML, or agentic component whose
output informs a decision or action; contain a decision or action path whose outcome affects a
person's rights, money, health, safety, or access, changes production or infrastructure state, or is
externally auditable; and name at least four distinct components and the interactions among them.
Every included artifact was captured locally at screening time, because published architectures change
under their own URLs.

Two rules make the unit of analysis reproducible. The **boundary rule** admits the primary document
plus what it directly links as part of the same architecture description, to depth one only, recorded
and frozen before coding; an unbounded crawl would make every architecture eventually coherent, and a
primary-document-only rule would make every architecture fragmented by fiat. The **focal decision
path** is the single most consequential decision the artifact describes — selected where several
compete by the greatest external effect on a person, on money, or on production state — recorded in
one sentence with its source location.

## 4.3 Coding

Each artifact was scored 0, 1, or 2 on each of R1–R5 against its focal decision path. Zero means the
concern cannot be determined from the architecture description; one means the relevant information is
present but an important relationship must be inferred; two means the description explicitly
communicates the required relationship.

Representation had to be stated in text, table, figure, or a labelled diagram element inside the
boundary — **not** inferable from what a reader knows about the named technology. **A score of 2
required a verbatim quotation or specific figure reference for every condition of that criterion**,
and **a score of 0 required a recorded negative search** over a fixed vocabulary for that concern
before it was confirmed. A score of 1 required recorded evidence of the partial representation plus a
one-line statement of what must be inferred. These requirements were enforced mechanically by the
tool that wrote each entry, which rejects a 2 without per-condition evidence and attaches the
recorded negative search to every 0.

The sum of the five scores is reported only after the per-criterion profile, and is a descriptive
summary rather than a validated instrument.

## 4.4 Locus and coherence

For every criterion scoring 1 or 2, we recorded each **locus** in which its supporting evidence was
found: L1 architecture view; L2 data or interface specification; L3 security and policy; L4
governance and risk; L5 business process; L6 audit and operations. Multiple loci per criterion are
expected and are the point of the measure.

Each artifact was then classified for **coherence**: *absent or insufficient* where three or more
criteria score zero; *integrated* where every represented concern is recoverable from one coherent
architecture representation; *linked* where the concerns span two or more loci but the description
carries explicit cross-references naming the target and the relationship; *fragmented* where they
span two or more loci with no such reference. Section 5.3 reports why this measure proved
uninformative on this corpus, and Section 5.4 reports the locus matrix that carries RQ3 instead.

## 4.5 Bias controls, as amended

A single coder, who is also the author of the rubric and of the viewpoint, cannot be blinded to the
hypothesis. **We make no reliability claim of any kind.** The controls that remain are designed to
make each judgment auditable and the direction of any bias visible:

- the protocol frozen and dated before searching;
- every judgment published with its evidence, its locus, and the specific document and section relied
  on — 165 rows, one per artifact per criterion;
- a recorded negative search required before any 0;
- quoted evidence required for every condition of any 2;
- ambiguity between two defensible readings resolved to the **higher** score, against the author's
  interest, flagged, and re-run in a sensitivity analysis lowering every flagged score by one.

An earlier version of the protocol specified re-coding a quarter of the corpus after a fourteen-day
washout, reported as intra-rater stability. **Amendment A-7 removed that check rather than shortening
it**, on the grounds that a substantially shortened washout leaves the second coding exposed to
memory of the first and yields a reliability figure that invites precisely the criticism it exists to
answer. A weak stability number claims a defence the design does not have. The study is weaker for
the removal, and we state that rather than list a control we do not perform.

**Pre-specified outcomes.** An earlier version declared dichotomous thresholds — a median at or below
four, R3 and R5 low in at least seventy per cent, at least sixty per cent fragmented. **Amendment A-3
removed them.** Those cut-points had no external justification, and converting distributions into a
supported/not-supported verdict imports exactly the inferential machinery the analysis plan forbids.
What is pre-specified instead is the *reporting discipline*: results reported as distributions and
not dichotomised; **claims calibrated to observed prevalence**, so that "rarely explicit" is written
only where the distribution shows it; **high explicitness or high integration narrows or disconfirms
the motivating claim and is never reinterpreted as support**; and the direction of every reporting
choice fixed in advance — profiles before totals, sensitivity analysis published alongside primary
figures, exemplars of good representation required rather than optional, stratum breakdowns beside
every pooled figure. Every artifact reaching the coding stage is reported, whichever way it scores.

## 4.6 Reconstruction sub-study

Eight artifacts — up to two per stratum, with freed slots reallocated by a frozen rule where a stratum
contributed fewer — were drawn from the frozen corpus by seeded random selection **immediately after
corpus freeze and before any coding began**, so that the selection could not be influenced by scores.
The realised allocation was three from stratum A, two from B, two from C, and one from D.

For each, working only from documents inside that artifact's boundary and against its recorded focal
decision path, we recorded seven things: the source architecture facts; the mapping of each fact onto
the elements and relations that carry it; the reconstructed reasoning view itself; facts present in
the source that the metamodel cannot represent, or can represent only by distorting an element's
semantics; information the viewpoint requires that the source does not supply; any extension the
artifact appeared to need; and ambiguities where two readings were both defensible.

Two rules govern interpretation and were frozen in advance. **Coding is not revised by
reconstruction**: if a reconstruction suggests a score was wrong, the frozen score stands and the
discrepancy is recorded. And the two failure modes are never conflated — information the viewpoint
requires that is *absent from the source* is a finding about the architecture description, not a
viewpoint failure; information *present in the source* that cannot be represented is a viewpoint
expressiveness failure, reported against the author's interest.

To keep that distinction mechanical rather than rhetorical, each view was built as a typed directed
graph and checked against R1–R5 as path queries, with any required property the source did not supply
written as an explicit `ABSENT` sentinel rather than invented. A view is therefore never made to
conform by asserting something its source does not say, and every conformance failure carries its
cause.

# 5. Results

Descriptive only. **No inferential statistics are reported.** With 33 non-probability-sampled
artifacts, significance testing would be a worse error than none.

## 5.1 Corpus composition

**TABLE 4.** Corpus composition by stratum.

| Stratum | Source class | Target | Achieved | Stopping condition |
|:---|:---|---:|---:|:---|
| A | Peer-reviewed publications | 12 | 12 | quota met |
| B | UK Algorithmic Transparency Recording Standard records | 8 | 8 | quota met |
| C | Cloud-provider and vendor reference architectures | 12 | 12 | quota met |
| D | Open-source project documentation | 8 | **1** | **frame exhausted at 361 — shortfall** |
| | **Total** | 40 | **33** | corpus floor of 30 met |

Three of four strata reached quota. Stratum D did not, and the shortfall is itself a measured
finding rather than a gap to be repaired: of 361 randomly ordered open-source repositories screened
to frame exhaustion, 209 carry no architecture document at all, and exactly one documents a
consequential AI decision path. Per the stopping rule, a stratum is never topped up from another
stratum or by unsystematic search.

## 5.2 Explicitness of the five concerns — RQ2 and RQ4

Per-criterion profiles are reported before any total. Figure 2 shows the same counts by stratum.

**TABLE 5.** Explicitness across the corpus. Counts of artifacts at each score (n = 33).

| Criterion | 0 | 1 | 2 |
|:---|---:|---:|---:|
| R1 Attribution and accountability | 0 (0%) | 22 (67%) | **11 (33%)** |
| R2 Evidence identification | 0 (0%) | **29 (88%)** | 4 (12%) |
| R3 Influence within permission | 5 (15%) | 17 (52%) | 11 (33%) |
| R4 Containment | 5 (15%) | 12 (36%) | **16 (48%)** |
| R5 Reconstructable justification | **8 (24%)** | 22 (67%) | 3 (9%) |

**TABLE 6.** Explicitness by stratum, as counts at 0 / 1 / 2.

| Stratum | R1 | R2 | R3 | R4 | R5 |
|:---|:---|:---|:---|:---|:---|
| A (n=12) | 0/9/3 | 0/9/3 | 3/6/3 | 0/6/6 | 3/6/3 |
| B (n=8) | 0/1/**7** | 0/7/1 | 0/0/**8** | 0/0/**8** | 0/**8**/0 |
| C (n=12) | 0/11/1 | 0/**12**/0 | 2/10/0 | 4/6/2 | 5/7/0 |
| D (n=1) | 0/1/0 | 0/1/0 | 0/1/0 | **1**/0/0 | 0/1/0 |

Four readings, each calibrated to what the distribution shows.

**Evidence identification is the flattest concern measured, and the finding is unambiguous.** 29 of
33 artifacts score exactly 1, none scores 0, and only four reach 2. Every architecture ties
*something* to *something*; almost none represents the point in time its evidence describes. R2 = 1
for **every single vendor reference architecture** in the corpus. The failure is specific and
consistent: conclusions are connected to their information, and the vintage of that information is
not represented.

**Reconstructable justification is the weakest concern**, and the only one whose mean falls below 1.
Eight artifacts can rebuild neither what an outcome rested on nor who was permitted to reach it; only
three can rebuild both as they stood.

**Containment is the strongest concern, and this narrows our own motivating claim.** R4 is fully
explicit in 48% of the corpus. It is not true, on this evidence, that controls between uncertain
conclusions and consequential effect are rarely represented. What the data support is that their
representation is highly **uneven**: 8 of 8 in stratum B, 6 of 12 in A, 2 of 12 in C, 0 of 1 in D.
We report this as a narrowing rather than reinterpreting it as support.

**Attribution never scores 0.** Producers of information are essentially always identifiable from a
published architecture description. The failure is specifically the *answerable-party* clause — who
answers for the outcome — which Section 5.6 quantifies independently.

One further pattern deserves its own statement because it is the most directly actionable result in
the paper. To our knowledge, and on the basis of the searches reported in Section 2, this is the
first rubric-based empirical coding of the ATRS record corpus. **Stratum B carries most of the 2s**: of 11 artifacts scoring R3 = 2, eight are ATRS
records; of 16 scoring R4 = 2, eight are. The ATRS schema mandates fields that carry attribution,
permitted influence, and risk-and-mitigation pairing, and it mandates nothing that carries
point-in-time capture. The result is a stratum that scores 2 on R1, R3 and R4 almost uniformly and is
**capped at 1 on R5 for all eight records**. Explicitness here is a property of the *template*, not
of authorial care — which is precisely why it is informative: it demonstrates that explicit
representation can be designed into architecture descriptions, and that what a schema omits stays
omitted.

**FIGURE 2.** Explicitness of the five concerns by stratum, as counts of artifacts scoring 0, 1 or 2
(n = 33). Three results are visible directly. **R2 Evidence is pinned at 1 almost everywhere** — no
artifact scores 0 and only four across the corpus score 2, and every vendor reference architecture
scores exactly 1. **R4 Containment is the most explicit concern**, not the least, reaching 2 in
roughly half the corpus. And **stratum B, whose records follow a mandated reporting schema, scores 2
on R1, R3 and R4 near-uniformly while being capped at 1 on R5 for all eight records** — the schema
mandates the fields carrying attribution, permitted influence and risk-and-mitigation, and mandates
nothing carrying point-in-time capture. Stratum D is shown faded because n = 1; its bars are not
comparable with the other strata and no stratum-level claim is made from it.

![](media/figure2_explicitness.png)

**TABLE 7.** Reasoning Coherence Score distribution (sum of the five criteria).

| RCS | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|:---|---:|---:|---:|---:|---:|---:|---:|---:|
| Artifacts | 3 | 7 | 8 | 3 | 2 | 8 | 1 | 1 |

Median 5, interquartile range 4–8, full range 3–10, mean 5.82. The distribution is **bimodal**, with
a mode at 4–5 and a second at 8, and the upper mode is almost entirely stratum B. Per-stratum
medians: A 5.5 (range 4–10), B 8.0 (7–9), C 4.5 (3–6), D 4.

Stratum A is the **widest-spread** stratum, containing both the corpus maximum and three artifacts at
4. Peer review does not produce a floor; it produces variance.

## 5.3 Coherence classification — a degenerate measure, reported with its cause

All 33 artifacts classified as **integrated**; none as linked, fragmented, or absent.

**This measure could not have returned any other answer on this corpus, and we report it as
uninformative rather than as a finding about architectures.** The classification rules are applied in
order, and the *integrated* rule is a traversal test — whether every represented concern is
recoverable without the reader traversing to a differently-purposed artifact. The rules that key on
locus count are reached only if that test fails. But the boundary rule admits the primary document
plus depth-one links *that are part of the same architecture description*, and explicitly excludes
differently-purposed material. The boundary rule therefore removes, by construction, exactly the
traversal the coherence rule tests for.

The pre-specified reporting discipline requires that high integration narrows or disconfirms the
motivating claim and is never reinterpreted as support. The honest statement is narrower still: the
measure did not fail to detect dispersion, it was **incapable** of detecting it. Reporting 33/33
integrated as a finding about architectures would be an error; silently dropping the measure would be
a different one. **RQ3 is therefore carried by the locus matrix**, which is not degenerate.

The general lesson is worth stating for others pre-registering document-corpus studies: **two
individually reasonable frozen rules can interact so that one nullifies the other**, and neither is
detectably wrong when read alone. A boundary rule that defines the unit of analysis and a coherence
rule that tests for traversal beyond it are each defensible; together they are not. Pre-registration
fixes the rules but does not test them against one another, and nothing in our protocol review caught
it.

## 5.4 Locus matrix — RQ3

Figure 3 renders the same matrix as a heatmap.

**TABLE 8.** Where evidence for each concern was found. Counts of artifacts in which a locus supplied
evidence for that criterion; an artifact may contribute to several loci.

| Criterion | L1 Arch. view | L2 Data/interface | L3 Security/policy | L4 Governance/risk | L5 Business/process | L6 Audit/ops | n (≥1) |
|:---|---:|---:|---:|---:|---:|---:|---:|
| R1 | **32** | 13 | 1 | 3 | 13 | 4 | 33 |
| R2 | 29 | **32** | **0** | 3 | 2 | 6 | 33 |
| R3 | 5 | **0** | **19** | 6 | 13 | **0** | 28 |
| R4 | 17 | **0** | 14 | 12 | 14 | **0** | 28 |
| R5 | 2 | 15 | **0** | 5 | 8 | **17** | 25 |

**FIGURE 3.** Where the supporting evidence for each concern was found. Cells are counts of artifacts
in which that locus supplied evidence for that criterion; an artifact may contribute to several loci,
so rows do not sum to n. **Counts are shown rather than percentages because the denominators differ
by criterion** — R1 and R2 have 33 artifacts scoring at least 1, R3 and R4 have 28, R5 has 25 — and a
normalised shading would make cross-row intensity look more comparable than it is. Dashes mark cells
with no occurrences. The five concerns occupy systematically different material: attribution in the
architecture view, evidence identification in the data and interface specification, permitted
influence in security and policy, reconstructable justification in audit and operations, and
containment dispersed across four loci with no dominant home. **No single locus carries more than two
of the five concerns**, and several cells are systematically empty in the observed corpus: evidence
identification never appears in security and policy, permitted influence never in the data
specification or in audit and operations.

![](media/figure3_locus.png)

147 criterion instances scored 1 or 2, carrying 285 locus assignments — a mean of **1.94 loci per
criterion instance**, with **106 of 147 (72%) spanning two or more**. **Every artifact spans at least
two loci, and 24 of 33 span four or more.**

The distribution is not diffuse; it is **systematic**. Each concern has a distinct signature, and
several cells are systematically empty in the observed corpus. Attribution lives in the architecture
view (32 of 33). Evidence identification lives in the data and interface specification and the
architecture view, and appears in security and policy material **zero** times. Permitted influence
lives in security and policy and in business process, and appears in the data specification **zero**
times and in audit and operations **zero** times. Reconstructable justification lives in audit and
operations and the data specification, and appears in security and policy **zero** times. Containment
is the most dispersed concern of the five, spread across four loci with no dominant home.

**No single locus carries more than two of the five concerns.** A reader assembling an account of how
one consequential AI decision is governed must visit a different kind of material for each question:
the architecture view for who produced this, the data specification for what it rested on, security
and policy for who was permitted, and audit and operations for whether it can be rebuilt. That is the
quantitative form of the claim that these concerns live in different places, and it holds even though
the coherence measure could not detect it.

## 5.5 Exemplars of explicit representation

A study that reports only absence is less useful and reads as advocacy. What good representation
looks like, per concern — each quotation verbatim from the captured artifact and auditable against
the per-judgment evidence trail in the deposit:

- **R1 — a healthcare contact-centre orchestration architecture.** Assigns an answerable party per
  automation tier: for consequential decisions, *"Supervisor approval required; structured
  justification captured"*; for critical cases, *"Senior clinical or supervisory authority
  required."*
- **R2 — a self-explanatory social robot.** A tabulated causal log with an explicit Cause column and
  a Unix timestamp per row, with point-in-time as a retained field rather than a display artefact.
- **R3 — a UK Health Security Agency TB classification record.** States the exact condition —
  cross-method agreement plus a sampled accuracy floor — under which machine output is permitted to
  stand unreviewed.
- **R4 — an LLM-driven military decision-support framework.** Four layered controls between model
  output and effect, each paired with the named failure mode it answers, including one the authors
  state they discovered empirically: *"LLM can generate fake kill chains that perfectly conform to
  the JSON Schema but are tactically absurd… the dynamic performance evaluation module serves as a
  filter."*
- **R5 — a governance-driven agentic architecture.** *"The audit trace is therefore not merely a log,
  but a formal representation of the governance-induced decision transformation,"* with replay
  conditions and an explicit warning that *"unlogged hyperparameters… invalidate deterministic
  replay."*

## 5.6 Reconstruction sub-study — RQ1

The interpretation rule is stated before the results, not after: information the viewpoint requires
that the source does not supply is a finding about the architecture description; information present
in the source that cannot be represented is a viewpoint expressiveness failure; a required extension
is a generality limitation.

**TABLE 9.** Viewpoint conformance for the eight reconstructed artifacts, against their frozen corpus
scores. ✓ = conforms; ✗ = fails, in every case because a required property was absent from the source.

| Artifact | Stratum | Frozen R1–R5 (rubric) | C1 | C2 | C3 | C4 | C5 |
|:---|:---|:---|:---:|:---:|:---:|:---:|:---:|
| Surgical BCI–ERP mesh | A | 1 1 1 2 1 | ✗ | ✗ | ✗ | **✓** | ✗ |
| Controlled agentic AI systems | A | 1 1 2 2 2 | ✗ | ✗ | **✓** | **✓** | **✓** |
| ZSM 5G security automation | A | 1 1 2 1 0 | ✗ | ✗ | ✗ | **✓** | ✗ |
| DfE apprenticeship vacancy QA | B | 2 1 2 2 1 | **✓** | ✗ | ✗ | **✓** | ✗ |
| DWP ESA medical matching | B | 2 1 2 2 1 | **✓** | ✗ | ✗ | **✓** | ✗ |
| AWS physical-AI smart machines | C | 1 1 1 1 1 | ✗ | ✗ | ✗ | ✗ | ✗ |
| SAP embodied-AI safety inspection | C | 1 1 1 1 1 | ✗ | ✗ | ✗ | **✓** | ✗ |
| Open-source trading terminal | D | 1 1 1 0 1 | ✗ | ✗ | ✗ | ✗ | ✗ |

**C2 conforms nowhere.** Not one of eight independently authored architectures supplies both
provenance and an as-at time for the evidence its conclusions rest on.

**C1 conforms twice, and both are ATRS records** — because the schema mandates a senior responsible
owner, so the accountability clause is satisfiable by template. **Six of eight consequential
outcomes have no accountable participant at all**: a graft selection entered in a surgical record, a
live 5G core reconfiguration, an autonomous physical action by industrial equipment, a workplace
safety inspection record, and a real brokerage order among them.

**Four of eight views contain zero authority elements**, so the authority path the viewpoint calls
one of its two paths cannot be drawn at all for half the sample. Where authority elements do exist,
the grantor is unrecorded in six of eight.

**RQ1, stated exactly.** No evaluated case required a new metamodel element or relation; therefore,
the pre-specified structural disconfirmation condition was not met. However, ten distinct
representational gaps across eleven cases show that **structural coverage does not imply
representational completeness**. The gaps and their consequences are the subject of Section 6.

## 5.7 Cross-domain application

Three cases we constructed ourselves — insurance claims adjudication, clinical decision support for
antimicrobial prescribing, and network incident remediation — were built with the viewpoint and their
modification logs retained. All six elements and all nine relations were used in each, and none
required a new element or relation.

These are reported **as illustrative application only, and after the empirical strands**, because
cases written by the viewpoint's author cannot carry RQ1. Their value here is comparative: three
constructed cases surfaced three gaps, while eight independently authored architectures surfaced
twelve gap occurrences, **five of which never appeared in our own cases at all**. Our own cases did
not stress the metamodel the way other people's architectures did.

# 6. Discussion

## 6.1 What the evidence supports, and what it narrows

**Supported.** Evidence identification is almost never fully represented: 29 of 33 artifacts at 1,
only 4 at 2, and R2 = 1 for every vendor architecture in the corpus. Reconstructable justification is
the weakest concern measured, and the only one whose mean falls below 1. The five concerns occupy
systematically different kinds of architectural material, with several concern-by-locus cells
containing zero observations in a structured pattern. And where a mandated schema exists,
representation of attribution, permitted influence and containment rises sharply while point-in-time
capture does not.

**Narrowed.** Containment is *not* rarely represented — it is the corpus's strongest concern at 48%
fully explicit, and the defensible claim concerns its unevenness across strata rather than its
absence. Attribution of producers is not absent either; the claim narrows to answerability for the
outcome, which the reconstruction shows missing in six of eight. And the coherence classification
supports nothing in either direction, being degenerate for structural reasons.

**Not claimed.** No significance, no effect size, no reliability figure, no inference from this
sample to any population, and no quality ranking between strata.

## 6.2 The Containment Paradox: commonly represented, insufficiently expressed

The two studies produce a result that looks at first like a contradiction and is not.

**Empirically, containment is the concern architects represent best.** R4 is the strongest criterion
in the corpus at 48% fully explicit, and in the stratum with a mandated schema it is explicit in
every single record. Architects evidently do care about what stands between an uncertain conclusion
and a consequential effect, and when a template asks them to write it down, they write it down.

**In the reconstruction, `ContainmentBoundary` is the viewpoint's weakest element.** Four of the ten
distinct representational gaps and eight of the twelve gap occurrences fall on that one element,
identified independently by one constructed case and seven real architectures, each pressing a
different way:

- it cannot record **what** the boundary contains or **why** it is there — five occurrences,
  including both ATRS records, where the unrepresentable material is precisely the schema-mandated
  risk-and-mitigation pairing that produces our own stratum B finding;
- it cannot express containment that operates **after** the state change, by detecting a consequence
  and reversing it — which is what containment looks like whenever actions are cheap and reversible;
- it cannot express containment that **transforms** a contribution rather than gating it, so a
  governance operator that projects a proposal onto an admissible set is indistinguishable from an
  approval-only gate;
- it cannot express containment that is **partial**, where the source states its own residual risk —
  in one ATRS record the architecture says plainly that human error inside the control remains a
  failure source, and the view reports fuller containment than its source claims.

Read together: **`ContainmentBoundary` carries position and nothing else.** It records that a control
sits on the consequential path — which conventional views do not — and records nothing about what the
control is for, when it acts, how it acts, or how well.

The consequence is concrete and adverse. Two artifacts scored R4 = 1 by the same rubric are split in
opposite directions by the viewpoint: one fails because its only human control sits in the cloud
operations plane while the decision is at the edge, and the other **conforms** on the strength of a
box labelled *Autonomy Guardrails* with all three of its required properties unknown, because nothing
in the bounded document explains it. **The viewpoint's containment constraint C4 is position-sensitive
and content-blind.** It reliably answers whether a control sits on the consequential path; it cannot
answer whether the control is for anything. **C4 conformance is therefore not a containment claim and
must not be read as a safety claim.**

This strengthens rather than rescues the proposal. The empirical study says architects already care
about containment; the reconstruction says the proposed architectural language needs a richer way to
describe what those controls actually do.

## 6.3 The ten gaps, and what they imply for the metamodel

**TABLE 10.** Representational gaps across eleven cases — three constructed, eight independently
authored.

| Gap | Occurrences | Found in |
|:---|---:|:---|
| Contribution cannot record the **version of the participant that produced it** | 4 | 3 constructed cases + 1 real |
| ContainmentBoundary cannot say **what it contains or why** | 5 | 5 real |
| ContainmentBoundary cannot express **post-commit reversal** | 1 | constructed |
| ContainmentBoundary cannot express **repair/projection** | 1 | real |
| ContainmentBoundary cannot express **partial containment with stated residual** | 1 | real |
| No epistemic status for a **preference** (will, not a claim) | 1 | constructed |
| Participant.kind cannot type an **organisation**, though grantedBy admits one | 1 | real |
| Evidence cannot carry a **freshness policy** | 1 | real |
| No **mode-conditional outcome** — paper/live, shadow/enforcing, dry-run/apply | 1 | real |
| R5 is **binary about a time-bounded property**; retention unrepresented | 2 | 1 constructed + 1 real |

Three observations follow.

First, **every gap is a candidate property addition or enumeration value, not a structural change.**
The metamodel's shape — six elements, nine relations — held against three constructed domains and
eight independently authored architectures spanning surgical robotics, agentic payments, military
decision support, 5G security automation, government benefits administration, vendor reference
architectures and an open-source trading terminal. That is the strongest claim the evidence licenses,
and it is deliberately narrow.

Second, **the generality limitation is substantially stronger than our own constructed cases
suggested.** Three gaps in three cases became ten distinct gaps in eleven, and five of them appeared
only in architectures we did not write. A viewpoint author's own cases are a weak test of generality,
and we report that as a lesson about method as much as about this metamodel.

These gaps are reported against a metamodel we deliberately did not revise. **Freezing the first
version through its own evaluation is a methodological requirement rather than an oversight**:
revising elements in response to the very cases testing them would destroy the evaluation's
independence, in the same way that revising a score in response to a reconstruction would. The change
set is specified and deliberately unapplied.

Third, the one gap found independently four times — that a contribution cannot record the version of
the participant that produced it — is confirmed by a published architecture that states in terms that
*"unlogged hyperparameters… invalidate deterministic replay."* The viewpoint's own reconstruction
constraint C5 would pass that view while being unable to record the identifiers its authors say
reconstruction depends on.

## 6.4 Conformance and fidelity come apart in both directions

Neither of our two instruments can validate the other, and the failure runs both ways.

**The rubric cannot see expressiveness gaps.** In one constructed case a reasoning view satisfies all
five constraints C1–C5 while misrepresenting a patient's treatment refusal as a judgment, because no
constraint in C1–C5 asks whether the epistemic status assigned to a contribution is the *right* one.
Conformance is not fidelity.

**The metamodel cannot record what the rubric can see.** The rubric's distinction between a named
control and a control whose role is stated is exactly what `ContainmentBoundary` has no property for.

And on real artifacts the two disagree in both directions — the viewpoint's C4 conforms where the rubric's R4
scored 1, and fails where R4 scored 1. Stated generally: **rubric conformance does not
establish viewpoint fidelity, and viewpoint conformance does not establish that all empirically
observable reasoning properties are representable.** We present this as a methodological contribution
rather than an apology. Evaluating a proposed representation with an instrument derived from it is
common in architecture research, and this is a worked example of how far that can and cannot go.

## 6.5 Implications for practice

For architects, the actionable finding is not that these concerns are absent — several are present
more often than we expected — but that they are **dispersed by kind of material**, and that a
template changes what gets written down. The ATRS stratum is the existence proof: a schema that
mandates a senior responsible owner, a statement of permitted influence and a risks-and-mitigations
pairing produces architecture descriptions in which those things are explicit, near-uniformly, across
eight independent authoring organisations. A schema that mandates nothing about point-in-time capture
produces eight records that cannot reconstruct what an outcome rested on as it stood.

The lesson generalises beyond this particular schema: **what an architecture description template
asks for is what an architecture description will contain.** For the concerns studied here, the
cheapest available intervention is not a new notation but an additional mandated field.

## 6.6 Correspondence between the empirical profile and the viewpoint's elements

The viewpoint was specified in full **before** the corpus search was executed, and its elements were
not derived from these results. What follows is therefore a statement of **correspondence, not
derivation** — an observation that the concerns the corpus represents least well are the concerns the
metamodel makes explicit, offered as an argument for the viewpoint's relevance rather than its
provenance.

| Observed in the corpus | Element or relation that makes it explicit |
|:---|:---|
| Producers are nearly always identifiable, but six of eight reconstructed outcomes name nobody answerable | `Participant.accountability`; `Outcome.accountableParticipant` |
| Conclusions are tied to information, but the vintage of that information is almost never represented (R2 = 1 in 29 of 33) | `Evidence.asAt`, `Evidence.provenance`; `Contribution.validAt` |
| Permitted influence appears as access control rather than influence over an outcome | `Authority` with `level`, `limit`, `grantedBy`; `holdsAuthority` / `governs` |
| Controls are dispersed across four loci with no dominant home | `ContainmentBoundary`; `passesThrough` |
| Reconstruction is the weakest concern; retention is rarely represented | C5, requiring both paths as at decision time |

The correspondence is imperfect in one direction, and Section 6.2 reports where: containment is the
concern architectures represent best and the one the metamodel represents worst.

# 7. Threats to Validity

**Construct.** R1–R5 are the viewpoint's own concerns, so an instrument derived from the artifact
under study is sympathetic to it by construction. This is why the per-criterion profile and the locus
matrix — statements about published practice rather than about the viewpoint — are the primary
results, and why a conforming reasoning view's own score is never reported as a finding. The rubric
measures representational explicitness, not system quality. Section 6.4 reports the limits of both
instruments explicitly.

The sharper form of this objection is that a rubric derived from a proposed viewpoint must
manufacture a gap, since any sufficiently novel viewpoint would find that architectures not written
to it fail to satisfy it. The data do not behave that way. **R4 — the rubric's most demanding
criterion, requiring both the control and an explicit statement of its role — is fully explicit in
48% of the corpus; R1 never scores 0 in 33 artifacts; and one entire stratum scores 2 on R1, R3 and
R4 almost uniformly.** An instrument incapable of discriminating does not produce 48%, 0% and
near-ceiling performance in the same study. Independently of that, **the locus matrix does not depend
on the rubric's normative force at all**: it records where evidence was found, not whether it
sufficed, so a reader who rejects R1–R5 as a standard must still account for 285 locus assignments
whose concern-by-locus zeros fall in a structured pattern.

**Internal — single coder.** A single coder, who is also the author of the rubric and of the
viewpoint, cannot be blinded to the hypothesis. The frozen protocol, the published per-judgment
evidence, the negative search required before any 0, and the quoted evidence required for any 2
reduce the risk and make its direction visible. They do not eliminate it. **No reliability figure is
offered, and none should be inferred.** The intra-rater check specified in an earlier protocol version
was removed rather than shortened, for reasons stated in Section 4.5; the study is weaker for it.

**Execution defect: coding order (ED-1).** The protocol requires coding order randomised across
strata, so that coder drift is not confounded with stratum. Coding was instead executed in four
contiguous stratum blocks — C, then B, then D, then A — and no randomised order was generated.
**Stratum is therefore perfectly confounded with coding position**, and the headline comparison is
between strata: any monotone drift in how the rubric was applied is indistinguishable from the
stratum effect. The defect is not repairable — a recode now would be contaminated by memory of the
first, which is the same ground on which the washout check was removed — and is reported rather than
repaired. We note, as an observation and not a defence, that the score order does not follow the
coding order: the stratum coded first scores lowest, the stratum coded second scores highest, and the
stratum coded last scores in between, which is not simple drift's shape.

We also ran the one diagnostic the confound permits. **Within** a stratum, coding position is not
confounded with stratum, so the relationship between within-stratum coding position and score bears
on drift directly; this is analysis of already-frozen scores, not recoding. The rank correlations
below are reported as **descriptive summaries of the observed ordering, with no significance test,
no p-value and no null model** — consistent with the analysis plan's exclusion of inferential
statistics. Across the 15
stratum-by-criterion cells, 11 have defined variance, of which **6 correlations are positive and 5
negative, the largest |ρ| is 0.47, and the three stratum-level RCS correlations have inconsistent
signs and small magnitudes (A +0.14, B −0.11, C −0.18)**. Four cells are undefined because the scores
do not vary at all — stratum B's R3, R4 and R5 are constant — which is the schema effect rather than
drift. **We found no consistent drift signal. With at most 12 artifacts per stratum this is weak
evidence, and we report it as weak**: it does not dissolve the confound, and it is not offered as a
repair.

**Execution defect: locus and coherence recorded late (ED-2).** The locus matrix and coherence
classification were not produced during coding as the protocol requires, and were produced afterwards
from the frozen evidence text. No score was changed, and completeness was verified mechanically.
But the coder knew every score at the time of assignment, and the coherence rules involve judgment
exercised with the result in view. Both defects share a cause worth stating: the coding step was
executed as "apply the rubric" rather than as "execute the full coding section under the bias
controls."

**Degenerate coherence measure.** As Section 5.3 reports, the coherence classification could not vary
on this corpus, because the boundary rule removes by construction the traversal the classification
tests for. Two individually reasonable frozen rules interact badly. We report the distribution, the
degeneracy and the cause, and let the locus matrix carry RQ3.

**Empty sensitivity analysis.** The protocol requires all results recomputed with every ambiguous
score reduced by one. **No artifact was flagged ambiguous**, so the sensitivity analysis has an empty
input and is identical to the primary analysis. The reason is recorded rather than left implicit: in
every contested case the rubric's stated conditions decided, so the tie-break was never reached. We
report this rather than omitting the analysis.

**Sampling.** Non-probability sampling from declared frames with quotas. The strata are convenience
frames rather than populations, and the frames for the institutional and open-source strata reflect
the author's enumeration of sources, declared before searching. Findings describe this corpus, not
published architecture descriptions in general. Stratum D contributes a single artifact, so no
stratum-level statement about open-source documentation is made.

**Frame duplication.** The peer-reviewed frame retains duplicate records by an amendment decided
before randomisation, on the argument that merging away a genuinely distinct work is irreversible
while a duplicate is recoverable at screening. An audit found 776 duplicate groups across the frame.
The consequence must be stated: an artifact duplicated *k* times had *k* chances to be drawn, so
sampling probability was not uniform.

**Boundary.** The depth-one rule determines coherence outcomes and shapes locus assignment; a
different boundary would produce different classifications. The rule is stated, justified, and
applied uniformly, but the sensitivity of the results to it is a limitation the design cannot remove.

**Unresolved retrieval.** Thirty-four positions in the peer-reviewed stratum could not be captured
after exhausting automated routes, and remain unresolved with respect to the substantive inclusion
criteria. They are reported as unresolved execution cases rather than converted into exclusions,
because the evidence needed to apply those criteria was never obtained. Ten of them fall before the
stratum's stopping position, so a later successful retrieval could in principle displace a current
member.

**Publication bias in the artifacts.** Published architecture descriptions are written to communicate
a design to an external audience and may omit concerns that internal artifacts represent. This is the
study's central external-validity limit, and every result is worded to respect it.

**Currency.** Living web documents change. Local captures fix what was coded, and results are stated
as of the recorded access dates.

**Case construction.** No log of consulted sources was kept while constructing the three cross-domain
cases, so the exclusion of any such source from the corpus rests on declaration rather than on record.

# 8. Conclusion

Significant shifts in software architecture have often been accompanied by new abstractions: the
module, the object, the service, the microservice, the event. Such abstractions become architecturally
important when practitioners need them to describe, govern, or evolve their systems.

This paper proposed distributed reasoning as a distinct architectural concern, introduced a reasoning
viewpoint for representing it, and then tested both the claim and the proposal against evidence.

The claim survives in a narrowed form. Published AI-system architecture descriptions do not ignore
these concerns — attribution is always at least partly present, and containment is explicit in nearly
half the corpus. What they do not do is represent the **vintage** of the evidence a conclusion rested
on, or the ability to reconstruct an outcome as it stood; and what they do, they do in
**systematically different kinds of material**, with no single locus carrying more than two of the
five concerns. Where a mandated schema exists, the picture changes sharply and in exactly the places
the schema specifies.

The proposal survives in a narrowed form too. No evaluated case required a new metamodel element or
relation; therefore, the pre-specified structural disconfirmation condition was not met. However, ten
distinct representational gaps across eleven cases show that structural coverage does not imply
representational completeness — most sharply for the containment element, which our own corpus study
shows is the concern architects represent best, and our own reconstruction shows is the concern the
viewpoint represents worst.

What this study deliberately does not examine is whether architects who maintain such a view describe,
review, and change their systems better than architects who do not. That requires human-participant
evaluation and remains future work. These systems are already being built and deployed, and their
reasoning is increasingly distributed. The choice is whether we describe it deliberately, or continue
to answer the question by default.

# Reproducibility

**Reproducibility package.** The study protocol and its superseded versions, corpus construction and
screening records, corpus manifests, analysis scripts, frozen coding evidence, reconstruction
records, and derived analysis materials are archived at Zenodo: **[DOI]**. Third-party source
artifacts, extracted full text, and redundant raw retrieval payloads are not redistributed because
source materials are subject to differing licences and terms of use. Corpus manifests instead record
source URLs, access information, and cryptographic hashes supporting provenance, re-retrieval, and
byte-level identity checking where the original source remains obtainable.

# Ethics

This study analyses publicly available architecture documents and does not involve human participants.
The protocol — research questions, sampling frame, search strings, inclusion and exclusion criteria,
coding rubric, coherence classification, analysis plan, and the outcomes that would disconfirm the
argument — was frozen and dated before the corpus search began.

# Acknowledgment

The author used AI assistance for editing and analysis support; all intellectual content is solely the
author's.

# References

<!-- References [1]-[21] carry over from DRAFT10 unchanged. CITATION PASS OUTSTANDING:
     (a) verify all 21 against the novelty-stress-test record;
     (b) JSS uses a different reference style from IEEE Software — convert;
     (c) add the Zenodo deposit DOI as a cited artifact per the reproducibility statement. -->
