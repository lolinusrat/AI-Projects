<!--
Manuscript draft — §5 Primitives, §6 Obligation Classes, §7 Method.
Normative sources: paper-spec.md (claims, scope, budget); heldout-test.md §3 (algorithm).
Budget: §5 900 · §6 500 · §7 1,100 = 2,500 words. Actual counts at foot of file.
Forward references: §3 related work, §4 mediation–abstraction coupling, §8 evaluation.
-->

## 5 Primitives

### 5.1 Architecture, scope, and adversary

We model an enterprise AI architecture as a set of candidate **enforcement locations**
`L = {l₁ … lₙ}`: points at which a control can be interposed on a request, an action, or a release.
Two further parameters must be fixed before any statement about a location carries meaning. The
**scope** `S` is the set of execution paths through which the governed effect can be realised. The
**adversary** `X` is the actor whose avoidance of the control is being reasoned about — in this paper,
a prompt-injected or misdirected agent operating inside an otherwise trusted application, together
with a careless user.

Every property below is relative to ⟨`S`, `X`⟩. This is not a formality. *Bypass resistance* has no
truth value until `X` is named: a location that mediates every path available to a careless user may
mediate none of the paths available to an agent acting on injected instructions. The runtime governance
architectures examined in §3 generally do not make explicit the adversary model under which their
placement claims hold, which leaves several of those claims difficult to evaluate as written.

We use eight generic zones (Table 1). The model is deliberately thin, and §5.3 explains why thinness
is the correct choice rather than a simplification.

**Table 1.** Enforcement zones, with the three attributes placement consumes. Cut-scope is stated
under the adversary model above, and is relative to the governed effect: for Z1 the relevant effect is
release and deployment rather than runtime execution.

| Zone | Available facts `A(l)` | Cut-scope | Responses `α(l)` |
|---|---|---|---|
| **Z1** Design-time / CI / registry | artifacts, evaluations, declared purpose | all deployments | block release |
| **Z2** Application & business logic | identity, session, business object, purpose, entitlement | own pre-agent path only | block, escalate |
| **Z3** SDK / agent orchestration | prompt, plan, tool arguments, intermediate outputs | calls made via the SDK | block, modify, escalate |
| **Z4** AI gateway / model proxy | prompt text, model, tenant, caller service, tokens | all model-bound traffic | block, modify, log |
| **Z5** Model endpoint | prompt, output | calls to that model | refuse, filter |
| **Z6** Tool & data access | resource, query, data labels | all access to that resource | deny, redact |
| **Z7** Network egress | destination, volume, metadata | all traffic | block |
| **Z8** Platform runtime / OS | syscalls, processes, files, sockets | all execution | block, terminate |

### 5.2 Obligations and information requirements

A **governance obligation** `o` is a decision predicate `π_o` over facts about a contemplated or
completed action. Its **information requirement** `I(o)` is the set of facts whose values `π_o` must
have in order to be evaluated correctly.

Deriving `I(o)` from an obligation as written is the first analytical step of the method and carries
most of its interpretive burden. Consider an obligation drawn from enterprise data-protection policy:
*sensitive commercial information must not be disclosed to an external model unless the requester has
a legitimate business purpose.* Its information requirement is

`I(o) = { sensitivity of the content in context, requester identity, requester purpose, entitlement
relating the first three, externality of the destination }`.

Five facts, held in five different places. That dispersion is the phenomenon the rest of the paper is
about.

### 5.3 What a location offers

Three attributes characterise a location.

**Availability** `A(l)` is the set of facts observable or derivable at `l` at decision time, without
new plumbing. **Mediation**: `l` *mediates* the governed effect over ⟨`S`, `X`⟩ iff `l` is a **cut**
in `S` — every path by which `X` can realise the effect traverses `l`. This is Saltzer and
Schroeder's complete mediation stated graph-theoretically and generalised from a single system to an
estate; the generalisation is what turns coverage from an assumption into a variable.
**Actuation** `α(l)` is the response repertoire available at `l` given its position relative to the
effect: locations downstream of the effect hold only observation and whatever compensation the effect
admits. The familiar preventive/detective distinction is therefore not a design choice but a
positional fact.

These three attributes determine **structural placement feasibility**: whether a location *can* host a
control for a given obligation at all. Operational qualities — latency, cost, ownership, consistency,
maintainability — constrain and rank otherwise feasible placements, but they do not determine the
transformation a deficit generates. Two locations with identical ⟨`A`, cut, `α`⟩ and very different
latency are structurally interchangeable and operationally not; the method narrows to the first set and
leaves the choice within it to the second.

This is why the zone model of Table 1 can be thin. Structural attributes are properties of a *kind* of
location and generalise across estates; operational qualities are properties of a particular deployment
and do not. A generic zone model can carry the former and could not honestly carry the latter.

### 5.4 Feasibility

The **feasible set** for an obligation is

`F(o) = { l ∈ L : I(o) ⊆ A(l) ∧ cut(l | S, X) ∧ α(l) ⊇ responses required by o }`

and the **deficit** at a location is `Δ(o,l) = I(o) \ A(l)`.

**Strength is a partial order, not a scalar.** Location `lₐ` **dominates** `l_b` in mediation, written
`lₐ ⪰ l_b`, iff every governed path mediated by `l_b` is also mediated by `lₐ`; dominance is strict if
`lₐ` additionally mediates paths `l_b` does not. The structurally *strongest candidates* for an obligation are the
maximal elements of `F(o)` under `⪰`. Because the order is partial, several incomparable maximal
elements may remain — two complete cuts over the same scope, or two cuts whose path sets simply differ. The method returns the
maximal set; the operational qualities of §5.3 choose within it. Where this paper says "the strongest
cut", it means a maximal element under `⪰` rather than a maximum, and the definite article is a simplification that the worked
case in §7.4 makes good on explicitly.

`⪰` is defined over paths *governed by the obligation in question*, so `S` must be pinned to the effect
before any two locations can be compared; §7.4 works through a case where pinning it decides the order.

`F(o)` can be empty for three independent reasons, corresponding to the three attributes: the location
cannot **decide** (information deficit), cannot **mediate** (it is not a cut), or cannot **act**
(actuation deficit). The third is easily overlooked because it does not appear in `Δ`. The right to
erasure applied to data memorised in model weights is the canonical case: the training registry knows
exactly which data entered the model, so there is no information deficit whatever, yet no location can
selectively remove that data's influence without retraining.

### 5.5 Why a fact is missing

Deficits differ in kind, and the kind is what the method acts on. The taxonomy has two levels, keyed to
which attribute of the location fails. **Decision deficits** concern `A(l)`: a fact `π_o` needs is
absent, for one of four reasons — a case analysis over *not yet*, *not locally determinable*, *not
representable*, *not permitted*. The *not locally determinable* case splits three ways by who, if anyone, can
render the judgement, which is why Table 2 has six decision rows rather than four. An **actuation deficit** concerns `α(l)`: every fact is present and the
location simply cannot perform the response the obligation requires.

The decision rows of Table 2 enumerate the ways a fact can be absent; they are not a claim that facts
usually are. Many
predicates range over facts a strong cut holds natively — the externality of a destination is visible at
the gateway and at the network boundary, a model's identity and version at the gateway, a request rate
at either. In the corpus of §8, 15 of 25 architecturally enforceable obligations had an empty deficit at
some adequate cut. The method's work begins where that is not so.

**Table 2.** Deficit causes.

| Locus | Cause | The deficit cannot be closed at `l` because… | Example |
|---|---|---|---|
| `A(l)` | **Representational** | the representation at `l`'s boundary no longer preserves the fact | segment provenance lost when a prompt is flattened to one string |
| `A(l)` | **Authority** | the fact may not lawfully or organisationally cross to `l` | a model provider's training corpus, seen from the deployer |
| `A(l)` | **Epistemic — renderable** | no *mechanism* at `l` can render the judgement, but some party can | whether a human reviewer intervened |
| `A(l)` | **Epistemic — approximable** | the true fact is unavailable anywhere, but a defensible proxy exists | the causal basis of a specific model output |
| `A(l)` | **Epistemic — unrenderable** | the fact is not computable by any party | whether a human has been deceived |
| `A(l)` | **Temporal** | the fact does not yet exist at `l`'s position in the path | output toxicity, at a pre-inference gate |
| `α(l)` | **Actuation** | the fact is present but `l` cannot perform the required response | erasure of a training example from model weights |

## 6 Three classes of obligation

Obligations divide into three classes, relative to a stated architecture, scope and adversary.

**Class N — non-architectural.** The obligation constrains no mediated action. It is discharged by
producing a document, holding a review, or assigning a role. No enforcement location is implicated
because there is nothing to interpose upon.

Class N is not a residue: it is most of a governance standard. Of the 38 controls in ISO/IEC 42001
Annex A, at least 24 are Class N — policies, roles, impact assessment, external reporting, supplier
relationships — as are several articles of the EU AI Act and the majority of the suggested actions in
the NIST Generative AI Profile. We state this early and plainly. A method for placing controls should
not imply that architecture discharges governance; most of governance is not architectural, and the
useful claim is about the part that is.

**Class T — transparent.** Some location is a cut with adequate actuation and `I(o) ⊆ A(l)`. Placement
is immediate: enforce at a maximal feasible location, with the operational qualities of §5.3 choosing
among incomparable candidates.

**Class O — placement-obstructed.** No adequate enforcement cut is immediately feasible, because of
either a decision deficit or an actuation deficit. Where the obstruction is informational we also say
the obligation is *opaque*, informally and only of that subset: erasure from model weights is
obstructed but not opaque, since the architecture knows precisely which data is at issue. The class
letter is retained so that the corpora coded in §8 need no recoding.

For decision-obstructed obligations, the criterion separating T from O is whether `I(o)` **survives the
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

The classification is architecture-relative, and deliberately so. An obligation that is Class O against
one estate may be Class T against another in which the necessary fact has already been routed to the
mediating layer — which is itself an application of the method, frozen into the platform.

Class O obligations concentrate where predicates range over intent, objective, scope and trust —
precisely the facts abstraction destroys — rather than over content properties, which reach a gateway
intact. §8.2 reports the rates by source.

## 7 The deficit-driven placement method

### 7.1 Procedure

1. **Filter.** Determine whether the obligation constrains a mediated action. If not, it is Class N and
   out of scope.
2. **Derive `I(o)`.** Enumerate the facts `π_o` requires.
3. **Locate.** Identify the maximal cuts over ⟨`S`, `X`⟩ whose actuation admits the responses the
   obligation requires; use the operational qualities of §5.3 to choose among incomparable candidates.
4. **Diagnose.** For each fact in `Δ(o,l)`, determine its cause (Table 2). Separately, determine
   whether the obstacle is actuation rather than information.
5. **Transform.** Apply Table 3 **per fact**.
6. **Compose.** The architecture is the composition of the per-fact transformations; the residual is
   the union of the terminal ones.

### 7.2 The transformation function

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
decision, and an epistemic deficit means there is no fact to move — only a rendered judgement.
Second, **T2 Transport (verdict)** is a derivation of the PDP/PEP separation familiar from XACML,
which the method recovers as a special case and — more usefully — equips with a precondition. The
decision must be computable and transportable *ahead of* the effect, so the pattern fails precisely
under temporal deficit, where T3 is the only honest construction.

T3's detective half is adequate only if the effect is reversible within the detection latency. Where it
is not, the obligation is not fully enforceable and the method says so.

### 7.3 Composition

An obligation rarely has a single deficit. The purpose-limitation obligation of §5.2 requires a
collection-purpose label (representational) *and* an assertion of current purpose (epistemic,
renderable); serious-incident reporting requires detection (temporal) *and* severity adjudication
(epistemic, renderable). Applying Table 3 at obligation granularity cannot express either.

The method therefore operates per fact. Each missing fact receives its own transformation, the
resulting control architecture is their composition, and the obligation's residual is the union of the
terminal transformations among them. Compositionality is what allows the method to return the layered,
multi-part answers that real obligations demand while keeping the underlying rule single-valued.

### 7.4 The method applied

Consider purpose limitation as it reaches an enterprise retrieval pipeline: *personal data must not be
further processed in a manner incompatible with the purpose for which it was collected.*

The obligation constrains a mediated action — the retrieval of a record and its inclusion in a prompt —
so it is in scope. Its information requirement has four elements.

Locating the cut illustrates why `⪰` is defined against a pinned scope. The gateway **Z4** and the tool
and data access layer **Z6** are both cuts, and neither dominates the other in general: Z4 mediates
model-bound traffic that never touches this record, Z6 mediates uses of the record that never reach a
model. Once `S` is pinned to the governed effect — further processing of *this* personal data — Z6
strictly dominates, because every path by which the record is further processed traverses it and some
such paths (an export, a report) bypass Z4 entirely. Z6 is the unique maximal element, and it can deny
or redact. Diagnosing each fact there gives Table 4.

**Table 4.** Per-fact diagnosis and transformation for purpose limitation at Z6.

| Fact in `I(o)` | Status at Z6 | Cause | Transformation |
|---|---|:-:|---|
| the record is personal data | available (data labels) | — | **T1** enforce at Z6 |
| purpose of original collection | recorded at ingestion, absent from the served record | representational | **T2 fact** — carry the collection-purpose label through retrieval |
| purpose of the current processing | not derivable by any mechanism at Z6; the requester can state it | epistemic, renderable | **T2 verdict** — a purpose-of-use assertion accompanies the request |
| compatibility of the two purposes | policy, available once both purposes are | — | **T1** evaluate at Z6 |

The composed architecture: Z6 evaluates compatibility, using a label transported with the data and an
assertion transported with the request. Neither transport is free. Each spawns a derived obligation —
the label must be bound to the record, the assertion must be attributable to the requester — and both
are predicates over provenance facts, hence Class T, and both close by T1 at the signing and identity
layers.

The residual is stated rather than absorbed: the current-purpose assertion is self-declared, so
processing undertaken for a purpose other than the one asserted — a false assertion that is compatible
on its face — remains outside this cut's competence. That is a real limit of the architecture, and naming it is the difference
between an accepted risk and an unnoticed one.

### 7.5 The transport recursion

Every transport creates a dependency: a strongly mediating location now acts on a fact or verdict
asserted by a location it does not control. The integrity of that assertion is a **new obligation**,
`o′`, which must itself be placed.

`o′` does not appear to regress indefinitely. For the transport mechanisms considered here, the derived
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

### 7.6 Residual as an output

A placement method that always returns a location is less useful than one that can decline. Where a
deficit is epistemically unrenderable, or an actuation deficit admits no approximation, the method
returns the obligation's residual: a statement of which part of the predicate no architecture in `L`
can enforce, and why.

This matters practically as well as intellectually. The common failure the method detects in deployed
architectures is not a missing control but an *unstated* residual — a control that approximates a
predicate it cannot evaluate, presented as though it enforced it. Making the residual an output rather
than an omission is what distinguishes an architecture that has accepted a risk from one that has not
noticed it.

<!--
WORD COUNTS — measured after the four corrections, prose only:
  §5  1,076 (budget 900) +176
  §6  547 (budget 500) +47
  §7  1,046 (budget 1,100) -54
  total 2,669 (budget 2,500) +169

The four corrections cost ~600 words, mostly in §5: the structural/operational split, the mediation
dominance order, and the two-level deficit taxonomy. §5 is the section to trim if the paper runs long
at integration. Cheapest cuts, in order:
  1. Table 1's fact columns can compress to phrases; the table is reference material, not argument.
  2. §5.1's adversary-model paragraph overlaps §4 and §10 and could lose ~40 words to either.
  3. Do NOT trim the dominance definition or the structural/operational split — both exist because a
     reviewer would otherwise construct the counterexample in one line.

TODO before merge into the manuscript src:
  - §5.1 forward-ref to §3 needs specific neighbour citations once §3 exists
  - Table 1 cut-scope column must be restated if the adversary model changes
  - §6 percentages regenerate from the final corpus if it grows past 25
  - [DONE 31 Aug 2026] §7.5 "ten transport cases" — resolved, but not the way this note intended.
    The ten was 7 development + 3 held-out, and the three held-out cases are named nowhere, so the
    count was not reconstructable. §7.5 now claims the seven enumerated development instances plus
    Purview as a documented instance; see artifact/data/transport-recursion.csv and the note in
    heldout-test.md §3.
  - §7.4 Table 4 is the second worked artifact after §2's motivating example; check at integration
    that they use different obligations and do not read as repetition
  - FIGURE candidate (§7.2 or §7.5): upstream context, then a labelled arrow carrying either a fact
    or a verdict, into the enforcement cut, with the derived integrity obligation drawn beneath the
    arrow. The fact/verdict distinction is the most directly actionable thing the method gives an
    architect — it says what the interface between a deciding component and an enforcing one must
    carry — and it is currently prose only.
    NOTE: never write the arrow as an ASCII "--" followed by ">" anywhere in this file; it closes the
    HTML comment early and spills the remaining notes into the manuscript body. That happened once.
-->
