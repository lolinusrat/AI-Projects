::: {custom-style="PaperTitle"}
From Obligation to Enforcement Point: A Deficit-Driven Method for Placing AI Governance Controls in Enterprise Architectures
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
***Abstract*—** Enterprises deploying AI systems have no shortage of governance obligations, but regulation and standards stop short of the step an architect must take: deriving an obligation's enforcement architecture — where enforcement should occur, what information must cross architectural boundaries, and what remains unenforceable. We identify a recurring tension behind this decision: locations with broad enforcement coverage typically operate through general interfaces that abstract away the application-specific context — such as purpose, entitlement, objective, and contextual sensitivity — needed to evaluate the hardest obligations. Mediation is bought with abstraction, and abstraction is paid for in semantics. From this observation, we develop a deficit-driven placement method. After establishing what candidate locations actually know, mediate, and can do, the method identifies why an obligation cannot be enforced at an adequate enforcement point and derives the corresponding architectural transformation: enforce locally, transport a fact, transport a verdict, approximate and detect, or declare a residual. The resulting architecture is the composition of these transformations. We evaluate the method on a corpus drawn from regulation and standards, a held-out set from disjoint sources, and fourteen documented enterprise AI platforms. Across the latter, eight architectures agreed with or went beyond the method's prediction, three exhibited pre-specified gaps, two contradicted it, and one was undetermined — external corroboration rather than independent validation.
:::

::: {custom-style="Abstract"}
***Index Terms*—** AI governance, software architecture, enterprise AI, responsible AI, architectural decision-making, policy enforcement, agentic AI.
:::

# I. Introduction

Enterprises deploying AI systems do not lack governance requirements. The EU AI Act [@aiact], the NIST AI
Risk Management Framework [@airmf] and its Generative AI Profile [@nist6001], and ISO/IEC 42001
[@iso42001] between them state obligations for logging, human oversight, transparency and robustness,
several hundred suggested actions, and a control annex. What none supplies is the step an architect
actually has to take: given an obligation, derive the enforcement architecture — where it should be
enforced, what information must cross architectural boundaries, and what remains unenforceable. That step
is left to judgement, and it is not a small one. A single obligation can plausibly be enforced in the
application, an agent framework, an AI gateway, the model endpoint, the data access layer, the network
boundary, or the platform runtime — and these are not interchangeable.

They are not interchangeable for a reason that is easy to state and easy to miss. Suppose the obligation
is that commercially sensitive information must not be disclosed to an externally hosted model unless
the requester has a legitimate business purpose. The network boundary can stop any request but sees only a
destination; the model provider sees the prompt but not whose data is sensitive; the application holds the
business context but is a weak enforcement point under the adversary model considered here; the gateway,
where most organisations put the control, sees every call and infers the rest. The obligation needs five
facts, and only one is available where enforcement is strongest. §2 works the case through.

This is not an artefact of immature tooling. A location mediates many paths because those paths share a
general interface, and generality is achieved by abstracting over what differs between the applications
that share it — exactly the application-specific state that purpose, entitlement, objective and contextual
sensitivity are made of. Mediation is bought with abstraction, and abstraction is paid for in semantics.
Google's network service perimeter is documented as deciding on client attributes — identity, device,
network origin — and destination service, with no content inspection anywhere among its controls
[@vpcsc]: the strongest mediation in the stack, and no payload semantics.

We therefore ask: **how should architects resolve the trade-off between semantic decision context and
enforcement strength when allocating governance controls across enterprise AI architectures?** And, when
no location offers both: what determines whether the obligation is resolved by enforcing elsewhere,
carrying information to the enforcement point, approximating and detecting, or declaring part of it
unenforceable?

Existing work supplies much of what surrounds this question, and §3 treats it in full. We inherit layered
guardrail architectures [@swisscheese], complete mediation [@saltzer] and reference-monitor principles
[@anderson], and the separation of decision from enforcement standardised in XACML [@xacml] and zero
trust architecture [@zta]. Those architectures route policy-relevant attributes to the decision function,
whereas a semantic AI obligation may depend on a fact lost through abstraction, requiring a judgement no
mechanism at that point can render, not yet available, or prohibited from crossing an organisational
boundary. Closest is SARC [@sarc], which compiles constraints to four enforcement sites in an agent loop
under criteria-driven placement rules. We take it as the antecedent to generalise: from four sites in one
loop to a heterogeneous enterprise estate, and from constraint class to the *cause* of the deficit.

We contribute: **(1)** mediation–abstraction coupling, a mechanism explaining why information and
enforcement strength come apart, stated as a coupling rather than a law; **(2)** a classification of
obligations as non-architectural, transparent, or placement-obstructed — of 25 enforceable obligations in
a purposively constructed corpus, 10 were placement-obstructed, concentrated in agentic and rights-based
obligations; **(3)** a method in which the cause of each deficit determines the architectural
transformation; **(4)** compositionality, with a transport recursion in which transported facts or
verdicts create derived integrity obligations, transparent in the cases examined; and **(5)** the
residual as a first-class output, so the method can decline. Applied to 14 documented enterprise AI
platforms, eight architectures agreed with or went beyond the prediction, three exhibited pre-specified
gaps, two contradicted it, and one was undetermined — external corroboration, not independent
validation.

# II. A governance obligation and four plausible places to enforce it

An enterprise adopts a policy that reads, in full:

> *Commercially sensitive information must not be disclosed to an externally hosted model unless the
> requester has a legitimate business purpose for the disclosure.*

It sounds like a filtering problem, and every enterprise AI stack offers somewhere to filter. Each
candidate location is plausible and each fails differently. Two have broad mediation and little to decide
with. **The network boundary** blocks traffic before it
leaves but, decrypted, sees a model API call: it knows the destination, not the disclosure. **The model
provider** sees the prompt in the clear and offers content filters, but has no view of which enterprise
data is sensitive, of the requester's role, or of the entitlements that would make a disclosure
legitimate; it recognises categories of content, not *this* customer's unreleased pricing.

Two have the context and cannot reliably act on it. **The application** is where "legitimate business
purpose" is available in the business context considered here, and the weakest place to enforce: forty applications each
implement the check differently or not at all, and an agent acting on injected instructions reaches the
model without passing back through them. **The AI gateway** is the most defensible single choice — every
model call traverses it and it sees the prompt text — but not whether that text is sensitive *in this
context*, who is really asking, or why. A classifier there attempts to reconstruct facts that were
available upstream but were not carried across the architectural boundary.

The obligation needs five facts: sensitivity in context, requester identity, purpose, the entitlement
relating them, and externality of the destination. Only the last is available where mediation is
broadest; the rest sit where enforcement is weakest, or are not directly observable at all.

The satisfying architecture is therefore not a filter in one place: sensitivity travels with the data,
purpose is asserted by the application — which alone can bind it — and travels with the request, and the
gateway enforces on two facts it did not compute. That creates a second, smaller obligation, since each
transported fact must be bound to what it describes, and it still leaves a residual: a false purpose can
be asserted upstream of the binding point.

None of this is exotic. What is missing is a way to reach it that does not depend on the architect
already knowing the answer: §4 explains why facts and enforcement points come apart, §5–6 describe the
gap precisely, and §7 turns the diagnosis into an architecture, deriving this case in full.

# III. Related work

## A. Obligations without placements

Regulation and standards supply this paper's input and stop short of its question. The EU AI Act [@aiact]
states requirements for risk management, logging, transparency, human oversight and robustness; the NIST
AI Risk Management Framework [@airmf] and its Generative AI Profile [@nist6001] express outcomes and
suggested actions; ISO/IEC 42001 [@iso42001] defines an AI management system with 38 Annex A controls.
None prescribes an enterprise technical architecture, and many of the obligations they express are not
architecturally enforceable (§6). Work translating these into engineering terms — AI Act
requirements mapped to verification activities [@buscemi], and audit-evidence schemes such as
CEDAR-42001 [@cedar] — produces assurance artifacts rather than enforcement locations.

The Responsible AI Pattern Catalogue [@raipatterns] is the most systematic attempt to operationalise
responsible AI at the system level, organising governance, process and product patterns. It answers
*what to build*, not which of several competing locations should host a given obligation — a different
question, and the one asked here.

Koch's layered translation method [@koch] goes furthest in that direction, carrying standards-derived
objectives through design-time constraints, runtime mediation and assurance feedback, with a control
tuple and a runtime-enforceability rubric that reserves runtime guardrails for controls observable,
determinate and time-sensitive enough to justify execution-time intervention. That is a placement
criterion and we concede it as one. It assigns a control among four lifecycle strata by whether runtime
intervention is warranted; the method here derives an enforcement architecture across heterogeneous
enterprise locations from the cause of each deficit, returning transport, composition and an explicit
residual rather than a layer.

## B. Architecture and security foundations

Two ideas we rely on are long settled. Complete mediation [@saltzer] and the reference monitor
[@anderson] establish that an enforcement point is only as good as its unbypassability; §5 restates that
as a cut and generalises it from a single system to an estate, where coverage becomes a variable rather
than an assumption. The separation of decision from enforcement, with attribute retrieval as a distinct
concern, is standardised in XACML and central to zero trust architecture; §4.3 sets out why that
inheritance does not settle the present question. The form of our contribution is likewise inherited:
quality-attribute-driven design and architectural tactics [@bass] established the pattern of deriving
design decisions from requirements under stated trade-offs, and we claim novelty in content, not form.
We note also that *control placement* denotes an unrelated NP-hard topology optimisation in the SDN and
NFV literature.

## C. Agent runtime enforcement

This is the active neighbourhood, and it has matured beyond preprints. AgentSpec [@agentspec] provides a
language of triggers, predicates and enforcement actions evaluated before an agent acts; Progent
[@progent] represents privilege as symbolic rules over tool names and arguments, with an SMT check
ensuring an agent's action space can only narrow without approval; and MI9 [@mi9], the Organizational
Control Layer [@ocl] and five-plane runtime architectures [@fiveplane] each propose enforcement machinery
for production agents. These are increasingly expressive mechanisms for specifying and enforcing agent
constraints, but they instantiate them at predetermined runtime boundaries — tool invocation, action
execution, a named control plane — rather than treating selection among heterogeneous enterprise
locations as the architectural decision.

Two results bear on our mechanism and are cited as antecedents in §4. Bensalem et al. [@bensalem] argue
that safe agent operation depends on information becoming available at different execution stages, so
single-layer enforcement is categorically insufficient. ActPlane [@actplane] shows the same tension
empirically in one stack: policy context sits with the agent closest to the task while enforcement must
occur at the operating system to cover all paths, and it measures the cost. One establishes why a single
layer cannot suffice, the other what it costs to place enforcement where coverage is complete.

Multi-layered guardrail architecture is likewise established. The Swiss Cheese model [@swisscheese]
contributes a taxonomy of runtime guardrails with explicit design dimensions and a reference architecture
spanning quality attributes, pipeline stages and agent artifacts. We concede layering and defence in
depth entirely to that work, and argue about allocation across layers rather than for layering.

SARC [@sarc] is the closest methodological antecedent and deserves to be stated precisely, because it
already does part of what this paper does. SARC treats constraints as first-class specification objects
carrying a source, class, predicate, verification point, response protocol and operating point, and
compiles them to four enforcement sites in an agent loop under class-specific placement rules, hosting
each constraint at the lowest layer compatible with its class.
Its criteria — predicate decidability, cost asymmetry by constraint class, and the reversibility window
bounding escalation — are genuine placement criteria with a reproducible evaluation behind them. We take
SARC as the antecedent to generalise rather than a position to displace. Two things change at enterprise
scale: the location space is not four sites in one execution loop but a heterogeneous set of applications,
gateways, data layers, platforms and organisational boundaries with different owners; and the architectural transformation is
determined by the *cause* of the information or actuation deficit at an adequate mediating location,
rather than solely by constraint class. That distinction is what yields fact and verdict transport,
compositional placement, and explicit residuals. The distinction is sharpest at the payload. Two obligations of
the same constraint class can require different transports when one is obstructed by an authority
deficit and the other by a representational deficit. In the first, the fact may not cross and only a
verdict can; in the second, the fact may cross but was simply not carried. A placement rule keyed to
constraint class alone does not distinguish these cases.

## D. Requirements into architectural reasoning

The lineage for a contribution of this shape is privacy rather than AI. Hoepman's privacy design
strategies [@hoepman] derive eight reusable strategies from data-protection law, pitched at architects,
at design time, and applicable to requirements their author never saw. Translating legal requirements
into durable architectural reasoning is established practice; what we contribute is the
enforcement-location analogue for AI governance, not the idea of the transformation.

Taken together, this literature supplies obligations, patterns, enforcement mechanisms, layered
architectures, and — in SARC — placement rules within an agent execution loop. To the best of our
knowledge, no existing work takes a stated governance obligation and derives its enforcement
architecture across heterogeneous enterprise locations, while also specifying the transformation
required when no single location is sufficient. The novelty is therefore not another enforcement layer or
policy language, but a derivation rule from deficit cause to architectural transformation across
heterogeneous enforcement locations. This survey was frozen on 19 August 2026, in an area where several
directly relevant preprints appear each month.

# IV. Why the deficit arises: mediation–abstraction coupling

## A. The coupling

For the governance obligations hardest to enforce — those turning on purpose, intent, scope, entitlement
or contextual judgement — the locations holding enough information to evaluate the obligation are not
those that most broadly mediate its effects. This is not an accident of current tooling but follows from
a recurring pressure in how broad mediation is obtained.

A location mediates many execution paths because those paths share an interface passing through it — an
HTTP boundary, a chat-completions API, a syscall table. An interface is shared to the degree that it is
*general*, and generality is achieved by abstracting over whatever differs between the applications
sharing it: which customer, which case, which entitlement, which business purpose. The design move that
lets a location mediate many applications is therefore abstraction over application-specific state, and
unless that state is deliberately preserved across the interface, the enforcement location loses the
facts on which semantic governance predicates depend. Mediation is bought with abstraction; abstraction
is paid for in semantics.

> **Mediation–Abstraction Coupling.** For obligations whose decision predicates range
> over application-specific state, a location's information availability tends to fall as its cut-scope
> rises, because both are consequences of the generality of the interface it mediates.

The scoping clause carries weight. Obligations whose predicates range over facts the general interface
itself carries — destination, model identity and version, request rate, tenant, retention window —
suffer no such loss, and for them a strong cut is also a well-informed one. §6 turns this distinction
into the classification the method operates on.

## B. A coupling, not a law

The relationship is a tendency produced by a design pressure, not a monotonic law; stating it as a law
would invite refutation by a single counterexample. Counterexamples are familiar: application-aware
gateways, mandatory SDKs with attestation, service meshes propagating end-user identity, data planes
carrying classification labels. Each either moves context to a strongly mediating location or hardens a
semantically rich location into a cut — the transformations of §7, applied in advance and frozen into a
platform. The exceptions are therefore instances of the method rather than refutations of it. The
coupling asserts the default: absent deliberate work of that kind, consolidating access behind a general
interface trades semantics for coverage, usually without the trade being recognised as one.

## C. This is not zero trust restated

The antecedents of §3 predate this problem. The difference is what the policy ranges over, and why a
required fact is missing. Classical access-control architectures make policy-relevant attributes —
subject, resource, action, and contextual attributes retrieved as needed — available to the decision
function; the information point exists to route what is not local. For semantic AI obligations, some
required facts are not merely unrouted: they may no longer be represented at the boundary, require a
judgement no mechanism at the cut can render, not yet exist at that point in the
path, or not be permitted to cross at all. Routing addresses none of these, and distinguishing between
them is what §5.5 formalises.

Two features of enterprise AI sharpen this. Prompt assembly can act as a lossy join: content of
different provenance may be concatenated into a representation that no longer preserves the trust
structure on which an injection predicate depends. This makes provenance loss particularly consequential
for semantic AI enforcement. And the adversary is inside the trust boundary — an
agent acting on injected instructions routes around checks placed where the semantics live, removing the
well-informed locations from the cut set exactly when they are needed.

## D. What the coupling predicts

The coupling generates the method: obligations partition according to whether their predicates survive
abstraction (§6); deficit causes identify how required facts were lost (§5.5); and resolution moves
information across that boundary, approximates what cannot cross, or declares a residual (§7).

# V. Primitives

## A. Architecture, scope, and adversary

We model an enterprise AI architecture as a set of candidate **enforcement locations**
$L = \{l_1 \dots l_n\}$: points at which a control can be interposed on a request, an action, or a release.
Two further parameters must be fixed before any statement about a location carries meaning. The
**scope** *S* is the set of execution paths through which the governed effect can be realised. The
**adversary** *X* is the actor whose avoidance of the control is being reasoned about — in this paper,
a prompt-injected or misdirected agent operating inside an otherwise trusted application, together
with a careless user.

Every property below is relative to ⟨*S*, *X*⟩, and this is not a formality: *bypass resistance* has no
truth value until *X* is named. A location mediating every path available to a careless user may mediate
none of those available to an agent acting on injected instructions. The runtime governance architectures
of §3 generally leave their adversary model implicit, which makes several of their placement claims hard
to evaluate. We use eight generic zones (Table 1); §5.3 explains why that thinness is correct.

**Table 1.** Enforcement zones, with the three attributes placement consumes. Cut-scope is stated
under the adversary model above, and is relative to the governed effect: for Z1 the relevant effect is
release and deployment rather than runtime execution.

| Zone | Available facts $A(l)$ | Cut-scope | Responses $\alpha (l)$ |
|---|---|---|---|
| **Z1** Design-time / CI / registry | artifacts, evaluations, declared purpose | all deployments | block release |
| **Z2** Application & business logic | identity, session, business object, purpose, entitlement | own pre-agent path only | block, escalate |
| **Z3** SDK / agent orchestration | prompt, plan, tool arguments, intermediate outputs | calls made via the SDK | block, modify, escalate |
| **Z4** AI gateway / model proxy | prompt text, model, tenant, caller service, tokens | all model-bound traffic | block, modify, log |
| **Z5** Model endpoint | prompt, output | calls to that model | refuse, filter |
| **Z6** Tool & data access | resource, query, data labels | all access to that resource | deny, redact |
| **Z7** Network egress | destination, volume, metadata | all traffic | block |
| **Z8** Platform runtime / OS | syscalls, processes, files, sockets | all execution | block, terminate |

## B. Obligations and information requirements

A **governance obligation** *o* is a decision predicate $\pi_o$ over facts about a contemplated or
completed action. Its **information requirement** $I(o)$ is the set of facts whose values $\pi_o$ must
have to be evaluated correctly.

Deriving $I(o)$ is the first analytical step of the method and carries most of its interpretive burden.
For the disclosure obligation of §2, $I(o)$ is the five facts listed there — sensitivity in context,
requester identity, purpose, entitlement and externality of the destination — held in five different
places. That dispersion is the phenomenon the rest of the paper is about.

## C. What a location offers

Three attributes characterise a location. **Availability** $A(l)$ is the set of facts observable or
derivable at *l* at decision time, without new plumbing. **Mediation**: *l* *mediates* the governed
effect over ⟨*S*, *X*⟩ iff *l* is a **cut** in *S* — every path by which *X* can realise the effect
traverses *l*. This is complete mediation stated graph-theoretically and generalised to an estate, which
turns coverage from an assumption into a variable. **Actuation** $\alpha (l)$ is the response repertoire
available at *l*: locations downstream of the effect hold only observation and whatever compensation it
admits, so the preventive/detective distinction is positional rather than a design choice.

Together these determine **structural placement feasibility**: whether a location *can* host a control at
all. Operational qualities — latency, cost, ownership, maintainability — rank otherwise feasible
placements but do not determine the transformation a deficit generates. This is also why Table 1 can be
thin: structural attributes belong to a *kind* of location and generalise across estates, whereas
operational qualities belong to a particular deployment.

## D. Feasibility

The **feasible set** for an obligation is

$F(o)=\{\,l \in L : I(o) \subseteq A(l) \wedge \mathit{cut}(l \mid S,X) \wedge \alpha(l) \supseteq R(o)\,\}$

where $R(o)$ denotes the responses the obligation requires, and the **deficit** at a location is $\Delta (o,l) = I(o) \setminus A(l)$.

**Strength is a partial order, not a scalar.** Location $l_a$ **dominates** $l_b$, written
$l_a \succeq l_b$, iff every governed path mediated by $l_b$ is also mediated by $l_a$, strictly if $l_a$
mediates paths $l_b$ does not. The structurally *strongest candidates* are the maximal elements of $F(o)$
under $\succeq$; because the order is partial, several incomparable maximal elements may remain. The
method returns that maximal set and §5.3's operational qualities choose within it. Where this paper
writes "the strongest cut", it means a maximal element under $\succeq$, not a maximum. Since $\succeq$ ranges over paths *governed by the
obligation in question*, *S* must be pinned to the effect before two locations can be compared — §7.4
works a case where pinning it decides the order.

$F(o)$ can be empty for three independent reasons, one per attribute: the location cannot **decide**
(information deficit), cannot **mediate** (it is not a cut), or cannot **act** (actuation deficit). The
third is easily overlooked because it does not appear in $\Delta$ — erasure of data memorised in model
weights is the canonical case, with no information deficit whatever and no location able to act.

## E. Why a fact is missing

Deficits differ in kind, and the kind is what the method acts on. The taxonomy has two levels, keyed to
which attribute fails. **Decision deficits** concern $A(l)$: a fact $\pi_o$ needs is absent, for one of
four reasons — a case analysis over *not yet*, *not locally determinable*, *not representable*, *not
permitted*. The *not locally determinable* case splits three ways by who, if anyone, can render the
judgement, which is why
Table 2 has six decision rows rather than four. The analysis is over why a value is *absent*: a present but
untrustworthy fact is not a deficit but a derived integrity obligation (§7.5). An **actuation deficit** concerns $\alpha (l)$: every fact
is present and *l* simply cannot perform the required response.

Table 2 enumerates the ways a fact can be absent; it is not a claim that facts usually are. Many
predicates range over facts a strong cut holds natively — a destination's externality, a model's identity
and version, a request rate. In the corpus of §8, 15 of 25 enforceable obligations had an empty deficit
at some adequate cut. The method's work begins where that is not so.

**Table 2.** Deficit causes. The first six are decision deficits on $A(l)$; the last is an actuation deficit on $\alpha (l)$.

| Cause | The deficit cannot be closed at *l* because… | Example |
|---|---|---|
| **Representational** | the representation at *l*'s boundary no longer preserves the fact | segment provenance lost during prompt flattening |
| **Authority** | the fact may not lawfully or organisationally cross to *l* | a provider's training corpus, seen from the deployer |
| **Epistemic — renderable** | no *mechanism* at *l* can render the judgement, but some party can | whether a human reviewer intervened |
| **Epistemic — approximable** | the true fact is unavailable anywhere, but a defensible proxy exists | the causal basis of a specific output |
| **Epistemic — unrenderable** | the fact is not computable by any party | whether a human has been deceived |
| **Temporal** | the fact does not yet exist at *l*'s position in the path | output toxicity, at a pre-inference gate |
| **Actuation** | the fact is present but *l* cannot perform the required response | erasure of a training example from weights |

# VI. Three classes of obligation

Obligations divide into three classes, relative to a stated architecture, scope and adversary.

**Class N — non-architectural.** The obligation constrains no mediated action. It is discharged by
producing a document, holding a review, or assigning a role. No enforcement location is implicated
because there is nothing to interpose upon.

Class N is not a residue: it is most of a governance standard. Of the 38 controls in ISO/IEC 42001
Annex A, at least 24 are Class N — policies, roles, impact assessment, external reporting, supplier
relationships — as are several EU AI Act articles; the NIST Generative AI Profile likewise contains many
suggested actions that do not constrain a mediated architectural action. A method for placing controls should not imply that architecture discharges governance: most of
governance is not architectural, and the useful claim is about the part that is.

**Class T — transparent.** Some location is a cut with adequate actuation and $I(o) \subseteq A(l)$;
placement is immediate at a maximal feasible location, with §5.3's operational qualities choosing among
incomparable candidates.

**Class O — placement-obstructed.** No adequate enforcement cut is immediately feasible, because of
either a decision or an actuation deficit. Where the obstruction is informational we also call the
obligation *opaque*: erasure from model weights is obstructed but not opaque, since the architecture
knows precisely which data is at issue.

For decision-obstructed obligations, the criterion separating T from O is whether $I(o)$ **survives the
abstraction** at a location that adequately mediates the effect; an obligation is also Class O where
such a location lacks the required actuation. §4 argued that mediation is purchased with abstraction; the class of an
obligation is simply whether its predicate happens to range over facts that survive that purchase.
Predicates over *content properties*, *destinations*, *rates*, *versions* and *tenancy* generally do.
Predicates over *purpose*, *entitlement*, *objective*, *scope*, *contextual sensitivity* and
*adequacy of review* generally do not.

The N/T boundary is a judgement, and we record it as one. EU AI Act Article 9 is largely a process
obligation but carries a post-market monitoring component that is mediated; ISO/IEC 42001 A.6.2.6
(operation and monitoring) sits similarly astride the line. The two were coded in opposite
directions — Article 9 as Class N, A.6.2.6 as architecturally enforceable — which is the plainest
evidence we can give that the boundary is a judgement rather than a test. A different coder could reasonably move some borderline items in either direction, and §10
treats this as a threat rather than settled ground.

The classification is architecture-relative, and deliberately so: an obligation that is Class O against
one estate may be Class T against another in which the necessary fact has already been routed to the
mediating layer — itself an application of the method, frozen into the platform. §8.2 reports the rates
by source.

# VII. The deficit-driven placement method

## A. Procedure

1. **Filter.** If the obligation constrains no mediated action it is Class N and out of scope.
2. **Derive $I(o)$.** Enumerate the facts $\pi_o$ requires.
3. **Instantiate.** Establish each candidate location's actual information, mediation and actuation
   properties from what the component does, not from its category name.
4. **Locate.** Identify the maximal cuts over ⟨*S*, *X*⟩ whose actuation admits the required responses;
   use §5.3's operational qualities to choose among incomparable candidates.
5. **Diagnose.** For each fact in $\Delta (o,l)$ determine its cause (Table 2), and separately whether the
   obstacle is actuation rather than information.
6. **Transform.** Apply Table 3 **per fact**.
7. **Compose.** The architecture is the composition of those transformations; the residual is the union
   of the terminal ones.

Step 3 is the one step this paper did not begin with. It was added because both prediction errors in
§8.5 came from skipping it, and the predictions reported there were made without it.

## B. The transformation function

**Table 3.** Deficit cause determines the transformation.

| Condition at the strongest adequate cut | Transformation |
|---|---|
| no deficit | **T1 Relocate** — enforce there |
| representational | **T2 Transport (fact)** — restore the representation across the boundary |
| authority | **T2 Transport (verdict)** — the fact may not cross; the decision may |
| epistemic, renderable | **T2 Transport (verdict)** — the party who can judge decides; the cut enforces |
| epistemic, approximable | **T3 Approximate-and-detect** |
| epistemic, unrenderable | **Terminal — declare residual** |
| temporal | **T3 Approximate-and-detect** — preventive over-approximation at the cut, detective evaluation of the true predicate after the effect |
| actuation | **T3** where an approximation of the required response exists; otherwise **Terminal** |

Two features of Table 3 deserve emphasis. First, the payload of a transport is not a design preference
but a consequence of the cause: an authority deficit forbids moving the fact while permitting the
decision, and an epistemic deficit means there is no fact to move — only a rendered judgement. Second,
**T2 Transport (verdict)** derives the PDP/PEP separation familiar from XACML, which the method recovers
as a special case and — more usefully — equips with a precondition: the decision must be computable and
transportable *ahead of* the effect, so the pattern fails precisely under temporal deficit, where T3 is
the only honest construction. T3's detective half is in turn adequate only if the effect is reversible
within the detection latency — a condition we inherit from SARC's reversibility window [@sarc] rather
than derive — and where it is not, the obligation is not fully enforceable and the method says so.

## C. Composition

An obligation rarely has a single deficit. Purpose limitation (§5.2) requires a collection-purpose label
(representational) *and* an assertion of current purpose (epistemic, renderable); serious-incident
reporting requires detection (temporal) *and* severity adjudication (epistemic, renderable). Applying
Table 3 at obligation granularity cannot express either. The method therefore operates per fact: each
missing fact receives its own transformation, the architecture is their composition, and the residual the
union of the terminal ones — which lets the method return the layered answers real obligations demand
while keeping the underlying rule single-valued.

## D. The method applied

Consider purpose limitation as it reaches an enterprise retrieval pipeline: *personal data must not be
further processed in a manner incompatible with the purpose for which it was collected.*

The obligation constrains a mediated action — the retrieval of a record and its inclusion in a prompt —
so it is in scope. Its information requirement has four elements.

Locating the cut shows why $\succeq$ is defined against a pinned scope. The gateway **Z4** and the data
access layer **Z6** are both cuts and neither dominates in general: Z4 mediates model-bound traffic that
never touches this record, Z6 uses of the record that never reach a model. Once *S* is pinned to the
governed effect — further processing of *this* personal data — Z6 strictly dominates, since every such
path traverses it and some (an export, a report) bypass Z4 entirely. Z6 is the unique maximal element and
can deny or redact. Diagnosing each fact there gives Table 4.

**Table 4.** Per-fact diagnosis for purpose limitation at Z6.

| Fact in $I(o)$ | Status at Z6 | Cause → transformation |
|---|---|---|
| record is personal data | available (data labels) | none → **T1** here |
| collection purpose | absent from the served record | representational → **T2 fact** |
| current processing purpose | requester can state it | epistemic-renderable → **T2 verdict** |
| compatibility of the two | policy, once both are present | none → **T1** here |

The composed architecture: Z6 evaluates compatibility using a label transported with the data and an
assertion transported with the request. Neither transport is free — the label must be bound to the record
and the assertion to the requester — but both derived obligations are predicates over provenance facts,
hence Class T, closing by T1 at the signing and identity layers. The residual is stated rather than
absorbed: the current-purpose assertion is self-declared, so processing undertaken for a purpose other
than the one asserted — a false assertion that is compatible on its face — remains outside this cut's
competence.

## E. The transport recursion

Every transport creates a dependency: a strongly mediating location now acts on a fact or verdict
asserted by a location it does not control. The integrity of that assertion is a **new obligation**,
*o′*, which must itself be placed.

*o′* does not appear to regress indefinitely. For the transport mechanisms considered here, the derived
predicates concern provenance and integrity facts — signatures, issuance time, binding to a request.
Such facts are normally transparent at identity and signing boundaries, which allows the derived
obligation to close by T1 there. Transport therefore does not solve a
placement problem so much as *reduce* it to a smaller one with a terminating base case.

We state the argument and the evidence separately. The argument is that transported assertions generate
predicates over provenance facts, which are transparent by the criterion of §6. The evidence is that in
the seven transport cases of the development corpus — items 1, 3, 4, 19, 20, 21 and 23 — the derived
obligation was Class T and closed by T1 at an identity or signing layer, none requiring a second
recursion; Microsoft Purview (§8.5) discharges the same derived obligation in a shipped design. Seven
constructed cases and one documented one do not establish universal one-step termination, and we do not
claim it.

## F. Residual as an output

A placement method that always returns a location is less useful than one that can decline. Where a
deficit is epistemically unrenderable, or an actuation deficit admits no approximation, the method
returns the obligation's residual: a statement of which part of the predicate no architecture in *L*
can enforce, and why.

This matters practically as well as intellectually. One failure the method exposes is an unstated residual --- a control that approximates a predicate it cannot fully evaluate, presented without stating where its competence ends. Making the residual an output rather
than an omission is what distinguishes an architecture that has accepted a risk from one that has not
noticed it.

# VIII. Evaluation

We report three studies of increasing independence. The first two use corpora we constructed and
classified, and establish that the problem is not an edge case and that the method extends beyond the
obligations that produced it. Only the third introduces an **external reference** — where enforcement is
documented to occur in real systems, rather than our own architectural judgement — and even it is not
fully independent, since one researcher selected the cases, made the predictions, read the documentation
and assigned the codes. We distinguish the three throughout and do not aggregate them.

An anonymised replication package accompanies this submission. It contains the three corpora, the frozen
selection, prediction and interpretation protocols, the evidence manifest with access dates, and a
checker that recomputes every number reported below from the data and fails on any disagreement.

## A. Corpus construction

A sampling frame of 268 items was fixed before any classification: the EU AI Act Chapter III Section 2
together with Article 50 (9 items), the 38 controls of ISO/IEC 42001 Annex A, the 211 suggested actions
of the NIST Generative AI Profile, counted mechanically, and the ten risks of the OWASP Top 10 for Agentic Applications [@owasp]. Two filters were fixed in advance. The first was architectural
enforceability. The second was a keyword filter applied to the NIST actions before they were read,
admitting any action whose text contained, case-insensitively, one of: *filter, provenance, log, access
control, human review, override, disclose, monitor, leak, watermark, label, real-time, runtime,
intervene, retention, verify*. It admitted roughly forty of the 211, of which eight were taken; the terms
are reported because they are part of the selection procedure. The location model of Table 1 and the
adversary model of §5.1 were fixed before the first obligation was coded.

The first result concerns scope rather than method. At least 24 of the 38 ISO/IEC 42001 Annex A controls
are Class N — the policy, roles, impact-assessment, external-reporting and supplier families entirely so
— as are several AI Act articles and most NIST actions: they constrain no mediated action and are
discharged by producing a document, holding a review, or assigning a role. Most of what a governance
standard asks for cannot be placed architecturally at all, which bounds the method's applicability
rather than indicting the standards.

## B. Obligation classification

Twenty-five architecturally enforceable obligations remained: fifteen Class T, ten Class O.

The aggregate is less informative than its distribution. In the development corpus 71% of the agentic
obligations classified Class O, against 50% of the rights-based legal obligations and 17% of the
operational controls from the management and security standards. The criterion of §6 explains the
pattern: agentic obligations turn on intent, objective, scope and trust — application-specific state that
does not survive abstraction — whereas the standards' operational controls are predominantly predicates
over content properties, destinations and rates, which reach a gateway intact. The 40% figure
characterises this purposively constructed corpus and is not a prevalence claim about AI governance
obligations generally; the per-source rates are the finding.

The Class N boundary involves judgement. AI Act Article 9 and ISO/IEC 42001 A.6.2.6 both straddle it
and were coded in opposite directions — Article 9 as Class N, A.6.2.6 as architecturally enforceable; a
different coder could reasonably move some borderline items.

## C. Held-out applicability

To test whether the rules extend beyond the corpus that produced them, we froze the **pre-test method** —
class definitions, deficit causes, the four transformations, the location model and the adversary model —
before opening a held-out set of 15 obligations from sources deliberately disjoint from method
development: the GDPR [@gdpr], the CSA AI Controls Matrix [@csaaicm], NIST SP 800-218A [@ssdf218a], and
Chapter V of the EU AI Act [@aiact]. For each, the predicted transformation was recorded before the
architecture was independently reasoned about.

Thirteen of the 15 were handled by those frozen rules; we report this as applicability rather than
accuracy. The two exceptions exposed omissions in the pre-test method and are
retained as exceptions. Erasure applied to data memorised in weights has no information deficit at all — the training
registry knows precisely which data entered the model — which established actuation as an independent
feasibility dimension. Explanation under GDPR Articles 15 and 22 proved neither renderable nor
unrenderable but *approximable*, adding the third epistemic branch. Per-fact composition was made
explicit after two otherwise successful cases, purpose limitation and serious-incident reporting, each
carried two deficits of different causes.

The chronology matters, so we state it rather than leave it inferable. The count of 13 is against the
pre-test rules, not the refined ones. The refinements those exceptions produced are the method reported
in §§5–7, and all three were fixed before the documented-architecture study began.

This study establishes internal consistency and stability. It does not establish external validity: the
same researcher produced both the prediction and the independently reasoned answer.

## D. Discrimination

A method that generates a plausible architecture is less useful than one that can also reject a plausible
wrong one. For each Class O obligation we recorded the placement a competent architect might propose, and
what the method says. Prompt-injection filtering at the gateway operates on a prompt stripped of segment
provenance; an approval workflow in the application sits at a location that is not a cut under our
adversary model; tool allow-listing, content classification and read-time memory sanitisation fail
likewise, each standing in for a fact held elsewhere. These share a shape: the naïve placement
reconstructs by inference a fact the architecture held upstream but did not preserve across the
interface — a failure of the interface between locations, not of the control.

The method also endorses the obvious answer where it is right. For unsanctioned code execution it returns
the platform boundary, because the predicate ranges over process and host behaviour and that is what the
layer holds; Azure Container Apps dynamic sessions [@aca] enforce exactly there, through Hyper-V
isolation applied irrespective of the code an agent generates. Reporting this matters: without it the
method could be read as biased toward elaborate distributed controls.

## E. Documented-architecture retrodiction

The third study uses documented enforcement placement as its external reference. Predictions were committed to file
before the documentation was opened, and marked *[clean]* where this preceded substantive exposure to the
relevant implementation evidence and *[prior]* otherwise; only clean pairs are analysed. Cases filled
cells in a stratification over deficit type, enforcement zone and system type, with the stratum recorded
before the prediction. Evidence was restricted to official first-party documentation, and outcomes coded
on a fixed five-point scheme separating agreement, agreement with additional controls, an argued gap, a
prediction error, and insufficient evidence. A gap was admissible only if we could name either the
missing fact with where it existed, where it was lost, and the path defeating the documented placement;
or an execution path reaching the governed effect without traversing the documented location.

Across 14 clean cases — each prediction locked before its documentation was opened — eight documented
architectures agreed with or extended the method's prediction, three exhibited pre-specified information
or mediation gaps, two contradicted the predicted architecture, and one could not be determined from the
available documentation. Under the interpretation rule fixed before these results, this places the study
in its agreement-dominant band — but at the boundary of that band rather than comfortably inside it,
since the rule permits at most two prediction errors and there are two.

The rule also fixed what would have counted against the method: four or more prediction errors, or errors
concentrated in a single deficit cause, would have softened the claim from *determines* to *predicts in
the majority of observed cases*, and a study dominated by argued gaps would have made it normative rather
than predictive. The two errors fall in different deficit causes, so neither condition was triggered.

Three cases are worth reporting individually; all documentation was read on **19 August 2026**, and
vendor architectures change. **Google VPC Service Controls** [@vpcsc] was predicted to enforce at the
network boundary on a destination predicate; the documentation confirms this, describing access
decisions over client attributes and destination service, and stating that the perimeter "is not
designed to enforce comprehensive controls on metadata movement". Content inspection appears nowhere
among its documented controls — broad mediation with limited semantics, in the vendor's own scoping. **Microsoft Purview** [@purview] was predicted to transport
classification labels from the data layer into the AI interaction; the documentation confirms it, and the
derived integrity obligation is discharged by binding the label to the content through Rights Management
encryption — the transport recursion of §7.5 in a shipped product. **Google Model Armor** [@modelarmor]
was flagged as a probable gap *before* its documentation was read; that documentation confirms the
predicted placement and that it inspects the assembled prompt without distinguishing segments by
provenance.

Although the two prediction errors fall in different deficit causes, they share a methodological root
cause. One predicted enforcement at the Vertex AI Model Registry [@vertexreg], assuming it holds deployment-approval state and mediates deployment; the documentation
describes a catalogue, with deployment as a separate process. The other predicted a preventive
serving-time proxy alongside detective evaluation for Amazon SageMaker Model Monitor [@sagemaker]; monitoring there
is scheduled and asynchronous, off the serving path, with no blocking actuation, so both halves are
detective.

Post-hoc diagnosis found that both errors originated in the structural properties assigned to the
candidate component rather than in an unrepresented deficit category. This does not rescue either
prediction; both remain errors and the count is unchanged. Reapplying the method with the documented
properties produces a different and defensible architecture in each case. This is what added the
**Instantiate** step to the procedure of §7.1; every prediction reported here was made before that step
existed, and none is revised in light of it.

We also declined an available gap finding. Microsoft Foundry [@foundry] permits deletion of fine-tuned
models and uploaded training data at any time, but offers no selective removal of an individual's
influence from trained weights and does not state the resulting residual. The documented design is
nonetheless what the method prescribes — delete what can be deleted, accept the remainder — so the
shortfall is one of disclosure rather than placement, and coding it as a gap would have inflated that
category with a case the method does not dispute.

None of the three studies constitutes validation in the strong sense. Retrodiction provides external
corroboration against documented practice — by a single coder, without full blinding, with the
interpretation rule fixed in advance, and with the result at the boundary of its band rather than beyond
it.

# IX. Discussion

**Preserve, do not reconstruct.** The naïve placements of §8.4 and the gap confirmed at Model Armor
(§8.5) share a shape: a control positioned where it must infer a fact the architecture previously held
but did not preserve across the interface — recovering statistically, from a flattened string, a trust
structure available before prompt assembly. The remedy is not a better classifier but an interface that carries the
fact:

> **Do not reconstruct by inference what the architecture could have preserved by representation.**

Reconstruction is not merely less accurate: it silently converts a decidable predicate into a
probabilistic one, at a boundary the architecture chose. Where the fact cannot be preserved, the answer is
still not a better inference but transport, approximation with a named residual, or a statement that the
obligation is not architecturally enforceable.

**Residuals should be explicit, not implicit.** The documented systems we examined generally contain
controls; the more revealing question is what those controls cannot decide or enforce. Foundry and Model
Armor (§8.5) each do useful work, and in each case a reader cannot tell where that work stops. A
placement decision recorded without its residual is therefore incomplete: the residual belongs in the
architectural decision record beside the chosen control.

**Interfaces, not components, are where governance is won or lost.** The method's most frequent output is
not "put the control at X" but "carry this fact, or this verdict, from X to Y, and protect it in
transit", which makes the contract between components the governing artifact — and the derived integrity
obligation of §7.5 a first-class part of the design. Purview's binding of a label to content through
Rights Management encryption (§8.5) is that done well: the label is not an assertion the enforcement
point must trust, but a capability it can verify.

# X. Threats to validity

**The method reasons over a model of the architecture, not the architecture.** Both prediction errors in
§8.5 originated in the structural properties attributed to a candidate component rather than in the
transformation rules; in both, the component's category name — "registry", "monitor" — implied properties
the product does not have. Sound answers require each location's information, mediation and actuation
properties to be established from what the component actually does. This is the most practically
consequential limitation we identified, and the instantiate-before-predict step mitigates rather than
removes it.

**Every result is relative to a stated adversary.** Cut-scope, and therefore the classification of many
obligations, moves with the adversary. We assume a prompt-injected or misdirected agent inside an
otherwise trusted application; a compromised host would reclassify several cases and a careless user
others in the opposite direction. Requiring an explicit adversary model is a strength, but no
classification here transfers unexamined.

**One researcher, incomplete blinding.** All predictions, readings and codings were performed by the same
researcher. Predictions were committed to file before the corresponding evidence was opened and the
interpretation rule fixed before the final coding passes, but neither substitutes for an independent
coder. Bibliography verification required reading implementation details of
research systems that were also retrodiction candidates, causing several cases to be reclassified from
clean to prior. Citation verification and prediction blinding therefore compete, and their ordering must
be planned.

**The corpora are purposive.** The development corpus was sampled from a fixed frame but is not
representative, and its class distribution moves with the source mix; the per-source differences in §8.2 are
the more informative observation, rather than the aggregate rate. Retrodiction cases filled pre-recorded strata, but the
candidate pool per cell was not enumerated, so selection within a stratum rests on the stated rule rather
than a recorded pool.

**Documentation is a proxy for implementation.** Retrodiction tests what vendors document, not what their
systems do: documentation may omit controls that exist or describe controls that behave differently, and
it was read on a single date against products that change. Findings resting on documented presence are
therefore stronger than those resting on omission — a distinction that matters for the three gap
findings, some of which rest on positively documented invocation semantics while others depend partly on
the absence of any documented provenance handling.

**The coupling is a tendency, not a law**, and §4.2 gives constructions that deliberately defeat it. It
is also stated over a model we built: Table 1's attributes are assigned, not measured, so the coupling
cannot be refuted from Table 1 alone. Its independent support is documentary — a perimeter whose documented
controls decide on identity, network origin and destination service, with no content inspection among
them (§8.5).

# XI. Conclusion

Enterprise AI governance obligations and their enforcement locations are pulled apart by a recurring
design pressure: broad mediation is obtained through general interfaces that abstract over
application-specific state — purpose, entitlement, objective, contextual sensitivity — which is precisely
what the hardest obligations are written over. We turn that tension into a placement method in which the
cause of each deficit determines whether an architect should enforce locally, transport a fact or a
verdict, approximate and detect, or declare a residual.

Across fourteen documented cases, eight agreed with or went beyond the method's prediction, while two
contradicted it. The resulting design principle is simple: governance is often won or lost at the
contract between components, and every placement decision should state not only what its control
enforces, but what it cannot.

# References

<!--REFERENCES-->
