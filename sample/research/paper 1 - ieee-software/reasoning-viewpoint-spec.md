# The Reasoning Viewpoint — Specification (Step 2, draft for settling)

Working document. Purpose: fix elements, properties, relations, and constraints precisely
enough that another architect can construct a conforming reasoning view without asking us what
anything means, and another researcher can test whether a view satisfies the constraints.

Structured as an ISO/IEC/IEEE 42010 viewpoint definition, because that is the standard the
manuscript now cites [15]. Conforming to its shape is what makes the citation load-bearing
rather than decorative: 42010 asks a viewpoint to declare its concerns, its stakeholders, its
model kinds, and its correspondence rules, and a reviewer who knows the standard will look for
exactly those.

**Status: the metamodel is frozen and the section is in the manuscript.** §9a records the
as-built state and the deferred word budget; §9 has the original integration plan.

---

## 0. Decisions to settle first

Six points where the design as sketched is not yet constructible. My recommendation on each,
with the reasoning. These are the only places I have deviated from your proposal.

| # | Issue | Recommendation |
|---|---|---|
| **D1** | **Authority is both an element and a property.** It is listed as one of the six elements *and* as `Contribution.authorityLevel`, *and* it is implied by `mayOverride`/`constrains`. That is the same duplication you correctly removed for epistemic status. | Keep Authority as a first-class element, **reified**, carrying level, limit, and grantor, with holder and scope derived from the `holdsAuthority` and `governs` relations (D7). Make `Contribution.authorityLevel` **derived** from the governing Authority rather than independently asserted. Reasons in §3.4. |
| **D2** | **`Contribution.producer` duplicates the `produces` relation.** | Drop the property; keep the relation. R1 then constrains the relation's totality, which is what makes R1 checkable. |
| **D3** | **`reliesOn` and `contributesTo` overlap.** As written, "A reliesOn B" and "B contributesTo A" say the same thing when B is a Contribution. A modeller will not know which to use. | Give them **disjoint ranges**: `reliesOn` targets Evidence only; `contributesTo` targets Contribution or Outcome. Different semantics, no overlap — see §4. |
| **D4** | **`epistemicStatus` value set is inconsistent with the frozen manuscript.** The published sidebar lists five values and says "Systems may act on all five"; your property list has six (adds `judgment`). | Adopt **six** values — `judgment` is needed, since the officer's contribution is neither inference nor estimate and the paper calls it "accountable judgment" throughout. **This requires editing the frozen TERMS sidebar.** See §8. |
| **D5** | **Property applicability is undefined.** `confidence` is meaningless on a binding constraint; `validAt` is essential on retrieved evidence and irrelevant elsewhere. Without rules, two architects produce incompatible views. | Add a required/optional/prohibited matrix per epistemic status — §3.2. This is a large part of what makes the viewpoint constructible. |
| **D7** | **Authority was reified but unreachable.** No relation had Authority as domain or range, so R3 quantified over an element the graph could not connect to a participant or an outcome — the same defect D1 and D2 identify elsewhere, missed on the first pass. | Add `holdsAuthority` (Participant → Authority) and `governs` (Authority → Contribution \| Outcome), taking the model to nine relations. R3 becomes a path query. See §4. |
| **D6** | **No invariant requires an accountable participant for an outcome.** R1 attributes *contributions* to producers; nothing attributes the *outcome* to anyone accountable. Given that the paper's whole regulatory framing rests on the accountable human, this is the most consequential gap in R1–R5. | Extend **R1** to cover both attributions, keeping the count at five. Alternative: promote to a sixth constraint. Argument in §5.1. |

---

## 1. Viewpoint identification

**Name.** Reasoning Viewpoint.

**Concern framed.** How heterogeneous human and computational participants contribute to a
consequential outcome; what epistemic status those contributions have; what evidence they
depend on; what authority governs their influence; who is accountable for the outcome; and
where reasoning is constrained or contained before it affects consequential system state.

**Stakeholders.** Software and enterprise architects; risk, compliance, and model-governance
functions; internal and external auditors and regulators; accountable operators (the credit
officer and their management chain); model and service owners.

**Anti-scope — state this explicitly, it is half the novelty defence.** The viewpoint does not
specify how reasoning is implemented, orchestrated, or executed; it does not prescribe a
component decomposition; it is not a runtime provenance record, a governance process, or an
assurance argument. It is a design-time description of a reasoning structure, which existing
provenance, governance, and reference-architecture work can then consume.

**Model kind.** A single model kind: the *reasoning structure model* — a typed, directed graph
over the six elements of §3 under the nine relations of §4, satisfying the constraints of §5.

---

## 2. The six elements at a glance

| Element | Definition | Lending instance |
|---|---|---|
| **Participant** | A human or computational entity that produces, constrains, evaluates, or commits contributions toward an outcome | LLM interpreter; credit-risk model; policy engine; decision service; credit officer |
| **Contribution** | A claim, assessment, constraint, judgment, or intermediate conclusion produced by a participant | `CreditRiskEstimate`; `EligibilityConstraint`; `OfficerJudgment` |
| **Evidence** | Information on which a contribution depends, and whose provenance and temporal validity may affect that contribution | Application documents; customer history; exposure records |
| **Authority** | A directed, scoped grant of permitted influence held by a participant over a class of contributions or outcomes | Officer's delegated authority over referred cases |
| **Containment Boundary** | A deterministic or accountable control through which specified contributions must pass before they can affect consequential state | Policy check; decision-service referral rules; officer approval |
| **Outcome** | A consequential conclusion or state transition jointly shaped by the reasoning structure | Approve / decline / refer, committed to core banking |

---

## 3. Element properties

### 3.1 Participant

| Property | Domain | Required |
|---|---|---|
| `kind` | `human` \| `model` \| `deterministic-service` \| `knowledge-source` | yes |
| `accountability` | `none` \| `operational` \| `delegated-decision` \| `statutory-professional` | yes |
| `identity` | stable identifier surviving substitution of the underlying implementation | yes |

`accountability` is deliberately **not** a synonym for authority, and the distinction is one of
the viewpoint's more useful discriminations. A decision service may hold determinative
authority to commit a state change while carrying no accountability for whether the outcome was
right; an officer may carry statutory accountability while holding authority only over referred
cases. Conventional views represent neither.

`identity` exists to make the paper's "treat model substitution as an architectural change"
recommendation checkable: if a substitution preserves the interface but changes the
participant's epistemic status, authority, or accountability, the view changes.

### 3.2 Contribution

| Property | Domain | Notes |
|---|---|---|
| `epistemicStatus` | `assertion` \| `retrievedFact` \| `inference` \| `estimate` \| `judgment` \| `constraint` | see D4 |
| `confidence` | numeric or ordinal | applicability below |
| `validAt` | timestamp — the instant for which the contribution and its evidence are asserted to hold | applicability below |
| `revisability` | `revisable` \| `final-within-decision` \| `immutable` | applicability below |
| `authorityLevel` | **derived** from the governing Authority — never asserted independently | see D1 |

**Applicability by epistemic status** (D5). This matrix is what stops two architects producing
incompatible views:

| epistemicStatus | `confidence` | `validAt` | `revisability` |
|---|---|---|---|
| `assertion` | prohibited | optional | `final-within-decision` |
| `retrievedFact` | prohibited | **required** | `final-within-decision` |
| `inference` | optional | required if `reliesOn` any Evidence | `revisable` |
| `estimate` | **required** | required if `reliesOn` any Evidence | `revisable` |
| `judgment` | optional | required if `reliesOn` any Evidence | `revisable` |
| `constraint` | prohibited | **required** (the policy version in force) | `immutable` within the decision |

`confidence` is prohibited rather than defaulted on `retrievedFact` and `constraint`: a
retrieved fact carries provenance, not probability, and a binding constraint that carries a
confidence is a modelling error worth catching.

> **Known wrinkle, worth deciding consciously.** `constraint` is not strictly an *epistemic*
> status — it is deontic. It says what is permitted, not what is known. The taxonomy therefore
> mixes descriptive and normative kinds under one property name. Renaming to `contributionKind`
> would be cleaner but abandons a term the manuscript has already published and built its
> sidebar around. **Recommendation: keep `epistemicStatus`, and define it explicitly as "the
> kind of claim a contribution makes, whether descriptive or normative."** Flagging it because
> a philosophically-inclined reviewer may press on it, and having the answer ready is cheaper
> than being surprised.

### 3.3 Evidence

| Property | Domain | Required |
|---|---|---|
| `provenance` | origin of the information | yes |
| `asAt` | the instant the evidence describes | yes |
| `supersededBy` | reference to later evidence, where applicable | no |

`supersededBy` is what makes the paper's "conclusion reached on evidence that has since been
superseded" a detectable condition rather than an anecdote.

### 3.4 Authority

| Property | Domain | Required |
|---|---|---|
| `holder` | Participant — **derived** from `holdsAuthority` | — |
| `level` | `advisory` \| `binding` \| `delegated` \| `determinative` | yes |
| `scope` | the class of contributions or outcomes covered — **derived** from `governs` together with `limit` | — |
| `limit` | condition beyond which the authority does not extend | yes |
| `grantedBy` | Participant or organisational body | yes |

`holder` and `scope` are marked derived rather than asserted, for the same reason
`Contribution.producer` was dropped in D2: a property that restates a relation is a second place
for the same fact to be wrong. Read `holder` off `holdsAuthority` and `scope` off `governs`
qualified by `limit`. They remain in the vocabulary because "holder" and "scope" are how
architects talk about authority; they are notation over the graph, not independent state.

**Why reified rather than a bare relation (D1).** Three reasons. First, the lending case needs a
level, a limit, and a grantor — "delegated authority *for referred cases* but cannot override
binding policy, granted by the lending delegation framework" has all three, and a plain labelled
arrow has nowhere to put them. Second, R3 becomes checkable only if there is an Authority record
to check a contribution against. Third, `grantedBy` captures delegation without a further
relation.

This preserves the manuscript's claim that authority is directional: the pair
`holdsAuthority` / `governs` is a directed path from holder to scope, and still draws as a
single labelled arrow when a view wants one.

### 3.5 Containment Boundary

| Property | Domain | Required |
|---|---|---|
| `kind` | `policy-enforcement` \| `decision-rule` \| `transaction-boundary` \| `human-approval` | yes |
| `determinism` | `deterministic` \| `accountable-human` | yes |
| `bypassable` | boolean — whether any path reaches consequential state without crossing it | yes |

`bypassable` looks trivial and is among the most operationally useful fields in the model:
asking the question surfaces the answer. It is **descriptive only** — R4 requires that a
boundary be represented, not that it be unbypassable, since whether a control can in fact be
circumvented is an implementation and security property rather than something an architecture
description can guarantee.

### 3.6 Outcome

| Property | Domain | Required |
|---|---|---|
| `consequence` | the state change or commitment effected | yes |
| `committedTo` | the system of record affected | yes |
| `accountableParticipant` | Participant carrying accountability — see R1 | yes |

---

## 4. The nine relations

Domains and ranges are stated because "another architect can construct this independently" is
exactly the requirement they satisfy.

| Relation | Domain → Range | Semantics |
|---|---|---|
| `produces` | Participant → Contribution | The participant is the responsible originator. Total on Contribution (R1). |
| `reliesOn` | Contribution → **Evidence** | Epistemic dependence. A change in the evidence may affect the contribution's validity or require its reassessment. |
| `contributesTo` | Contribution → Contribution \| Outcome | Formative influence: this helped form that. |
| `constrains` | Contribution → Contribution \| Outcome | Bounds the permitted set. Only where `epistemicStatus = constraint`. |
| `holdsAuthority` | Participant → Authority | The participant holds this scoped grant. |
| `governs` | Authority → Contribution \| Outcome | Defines what the authority permits the participant to influence. |
| `mayOverride` | Participant → Contribution | Permission to supersede a specific contribution. Must be licensed by an Authority that `governs` it. |
| `escalatesTo` | Participant \| Contribution → Participant | Transfers reasoning responsibility. Carries a `trigger` (threshold, disagreement, or uncertainty condition). |
| `passesThrough` | Contribution \| Outcome → Containment Boundary | Must cross this control before affecting consequential state. |

**On D3 — why `reliesOn` targets Evidence only.** With overlapping ranges there are two ways to
record one fact and no rule for choosing. Restricting `reliesOn` to Evidence gives each relation
one job: `reliesOn` is backward-looking epistemic dependence carrying invalidation semantics;
`contributesTo` is forward-looking formative influence. Contribution-to-contribution dependence
is then recorded once, as `contributesTo` in the forward direction.

Effects still propagate: **a change in Evidence *e* may affect the validity of every Contribution
that `reliesOn` *e*, and that effect propagates along `contributesTo` to whatever those
contributions helped form.** Stated as *may affect* rather than *invalidates*, because new
evidence can equally leave a conclusion standing, reduce its confidence, or merely trigger
reassessment — invalidation is one outcome among several, and which one applies is a design
decision the view should record rather than a rule the viewpoint should impose. The separation
of the two relations is what makes the affected set computable at all.

**`constrains` vs `mayOverride`.** Frequently confused, so state it: `constrains` narrows the
set of permitted outcomes without naming what it displaces; `mayOverride` replaces a specific
identified contribution. Policy constrains; the officer overrides.

**The authority path.** `holdsAuthority` and `governs` were added late, and their absence was a
real defect: Authority was a reified element that no relation reached, so R3 quantified over
something the graph could not connect to a participant or an outcome. Together they give

```
Participant --holdsAuthority--> Authority --governs--> Contribution | Outcome
```

which is what makes R3 mechanically checkable rather than a statement of intent — the check is
now a path query, not a reading of prose. It is also the second path through the model: the
evidential path runs Participant → Contribution → Evidence, the authority path runs
Participant → Authority → Outcome, and R5 requires both to be reconstructable. Two paths, two
halves of "why was this decided?".

---

## 5. Conformance constraints

A reasoning view conforms if it satisfies R1–R5. Each is written to be checkable against a
view, because Step 3 evaluates exactly this: whether a conventional architecture description can
answer them and whether a reasoning view can.

### R1 — Attribution

Every contribution that influences an outcome is attributable to a producing participant, and
every consequential outcome identifies an accountable participant.

```
∀ c : Contribution . c contributesTo* o : Outcome  ⟹  ∃ p : Participant . p produces c
∀ o : Outcome . ∃ p : Participant .
      o.accountableParticipant = p  ∧  p.accountability ≠ none
```

**On D6 — why the second clause belongs here.** As you specified them, R1–R5 attribute every
contribution to a producer but never attribute the outcome to anyone answerable for it. A view
could satisfy all five constraints while leaving a high-risk lending decision with no
accountable human anywhere in it — which is the precise failure the EU AI Act framing in the
opening section is about, and the thing the officer exists in the example to embody. Folding it
into R1 keeps the count at five and keeps both attribution invariants in one place. Promoting it
to R6 would give it more prominence at the cost of the round number; either is defensible, but
it should not be absent.

### R2 — Evidence identification

Every contribution whose epistemic status is evidence-dependent identifies the evidence it
relies on, and that evidence carries provenance and an as-at time.

```
∀ c : Contribution . c.epistemicStatus ∈ {retrievedFact, inference, estimate, judgment}
    ⟹ ∃ e : Evidence . c reliesOn e  ∧  e.provenance ≠ ⊥  ∧  e.asAt ≠ ⊥
```

### R3 — Influence within authority

Two sub-rules, because the slogan is not checkable as one.

**R3a — authority coverage.** Every contribution influencing an outcome does so within an
explicitly represented authority held by its producer whose scope covers that outcome.

```
∀ c, o . c contributesTo* o ⟹
    ∃ p : Participant, a : Authority .
        p produces c  ∧  p holdsAuthority a  ∧  a governs o  ∧  ¬ a.limit(c, o)
```

**R3b — determinative influence is licensed.** Any contribution that determines an outcome is
supported by an authority whose scope permits that determination.

```
∀ c, o . determines(c, o) ⟹
    ∃ p : Participant, a : Authority .
        p produces c  ∧  p holdsAuthority a  ∧  a governs o
                     ∧  a.level ∈ {binding, delegated, determinative}
```

Both are now expressed entirely in relations, which is the point of adding `holdsAuthority` and
`governs`: R3 is a reachability question over the graph rather than a claim to be adjudicated by
reading property values.

**Why this replaced "no outcome is determined solely by advisory contributions."** The earlier
formulation prohibited architectures that are perfectly legitimate — a low-risk recommender in
which advisory models jointly produce an automated recommendation, or a system that
deliberately grants a model determinative authority within a bounded scope. A viewpoint should
not rule those out; it should require that the authority be represented. The rule now says: if
a model decides, show where that authority came from and where it stops. Every `mayOverride`
edge is likewise licensed by an Authority whose scope covers the overridden contribution.

### R4 — Containment of consequential probabilistic reasoning

Every contribution with a non-deterministic epistemic status that can affect consequential state
has an explicitly represented containment boundary governing that effect.

```
∀ c . c.epistemicStatus ∈ {inference, estimate, judgment}  ∧  c contributesTo* o : Outcome
    ⟹ ∃ b : ContainmentBoundary . c passesThrough b
```

Non-bypassability is deliberately **not** a conformance condition: whether a control can in fact
be circumvented is an implementation and security property, not something an architecture
description can guarantee. `ContainmentBoundary.bypassable` remains as a *descriptive* property,
because recording that a boundary is bypassable is exactly the kind of thing the viewpoint
should surface for review — it is simply not what R4 tests.

### R5 — Reconstructable justification

For every consequential outcome, the view supports reconstruction of both the evidential path
and the authority path as they existed at the time of the decision.

```
∀ o : Outcome . reachable(o, contributesTo⁻¹ ∪ reliesOn⁻¹) covers
      every contributing Contribution and its Evidence, each carrying validAt / asAt
  ∧   the Authority under which the committing contribution acted is identified
```

**Cycles are no longer part of R5.** `contributesTo` may contain cycles — the manuscript's
re-interpretation loop is a real design, not an error — and such cycles need termination
conditions. But that is a reasoning-control and liveness property, not a justification property,
and folding two distinct architectural concerns into one constraint made R5 harder to test and
harder to explain. The manuscript already treats cycles well in "When Reasoning Fails", which is
the right home for it. Candidate for a separate constraint in later work; deliberately not one
of the five.

---

## 6. Correspondence rules

42010 asks how a view relates to other views. Stating these is what makes "complements rather
than replaces" concrete instead of a reassurance, and it is cheap.

| Reasoning element | Corresponds to |
|---|---|
| Participant | A component, service, or actor in the component view — but not one-to-one: one component may host several participants, and an accountable human appears here who appears in no component view |
| Contribution | A message, event, or interface return in the component and data views |
| Evidence | A data store, retrieval result, or event-log entry in the data view |
| Containment Boundary | A component, transaction boundary, or approval step in the component and deployment views |
| Outcome | A committed transaction against a system of record |
| Authority, accountability, epistemic status | **No correspondent.** These are the elements with no home in any existing view — which is the claim of the paper, stated as a table rather than an assertion |

That last row is the novelty argument in its most compact form, and it is falsifiable: a
reviewer who can name the existing view that carries directional authority between heterogeneous
participants has refuted it.

---

## 7. Worked instance — the Lending Reasoning View

| Participant | kind | accountability | Contribution | epistemicStatus | authority (derived) | confidence | validAt |
|---|---|---|---|---|---|---|---|
| LLM interpreter | model | none | `StructuredCase` | inference | advisory | reported | required |
| Knowledge/evidence layer | knowledge-source | none | `CustomerHistory` | retrievedFact | advisory | prohibited | required |
| Fraud model | model | none | `FraudIndicator` | estimate | advisory | required | required |
| Affordability model | model | none | `AffordabilityEstimate` | estimate | advisory | required | required |
| Credit-risk model | model | none | `CreditRiskEstimate` | estimate | advisory | required | required |
| Policy engine | deterministic-service | operational | `EligibilityConstraint` | constraint | binding | prohibited | policy version |
| Decision service | deterministic-service | operational | `DecisionOrReferral` | assertion | determinative | prohibited | — |
| Credit officer | human | delegated-decision | `OfficerJudgment` | judgment | delegated | optional | required |

**Authority records.** Each is reached by `holdsAuthority` from its holder and reaches its scope
by `governs`.

- `A1` — policy engine `holdsAuthority` A1 · A1 `governs` LendingDecision · level: binding · limit: none · grantedBy: credit risk committee
- `A2` — decision service `holdsAuthority` A2 · A2 `governs` LendingDecision · level: determinative · limit: must not commit where referral triggered · grantedBy: lending governance
- `A3` — credit officer `holdsAuthority` A3 · A3 `governs` LendingDecision · level: delegated · limit: referred cases only; may not override `A1` · grantedBy: lending delegation framework

**Containment boundaries.** `B1` policy enforcement (deterministic, non-bypassable) · `B2`
decision-service referral rules (deterministic, non-bypassable) · `B3` officer approval
(accountable-human, non-bypassable for referred cases).

**Outcome.** `LendingDecision` · committedTo: core banking · accountableParticipant: credit
officer for referred cases, lending governance otherwise.

**Constraint check.** R1 ✓ — every contribution has a producer, and the outcome names an
accountable participant on both branches. R2 ✓. R3a ✓ via A1–A3; R3b ✓ — `DecisionOrReferral`
determines the outcome and is supported by A2, whose level is determinative and whose scope
covers outcomes within policy. R4 ✓ — every estimate, inference, and judgment has a represented
boundary in B1 and B2, referred cases also B3. R5 ✓ — evidential path via
`reliesOn`/`contributesTo`, authority path via A1–A3, both reconstructable as at `validAt`.

Outside the five: the LLM re-interpretation cycle carries a retry-limit termination condition.
Recorded here because it is good design, not because R5 tests it.

Worth noting what the check originally surfaced: the outcome needs an accountable participant on
the **non-referred** branch too, where no human is involved, and the manuscript's sidebar did not
name one. It now does, marked as an illustrative design assignment rather than a claim about how
bank accountability generally works. A real finding produced by the metamodel against the
paper's own example is a decent sign that the constraints do work.

---

## 8. Consistency debt against the frozen Step 1 text

Two published sentences no longer match the model and will need editing:

1. **TERMS sidebar, epistemic status.** Lists five values and says "Systems may act on all five
   without distinguishing them explicitly at the interface." Adding `judgment` makes it six.
2. **TERMS sidebar, reasoning viewpoint.** Currently: "participants, epistemic status, evidence,
   authority, containment, and justification." The six elements are participants,
   **contributions**, evidence, authority, containment boundaries, and **outcomes** — epistemic
   status is now a property of contribution, and justification is constraint R5 rather than an
   element. This sentence must be brought into line or the paper contradicts its own metamodel
   one page later.

Neither is a large edit; both are mandatory if the metamodel goes in.

---

## 9a. As-built status — **metamodel frozen**

The Reasoning Viewpoint section is **in the paper**, placed after the novelty statement and
before "Three Signs", with Table 2 (elements) and Table 3 (relations), the two distinctions,
the two representational choices, and R1–R5. The §0 recommendations were adopted as written.
The consistency debts in §8 are cleared, and the lending sidebar gained an **Accountability**
entry naming the accountable party on the non-referred branch — the gap R1 exposed.

**Frozen metamodel.** Six elements: Participant · Contribution · Evidence · Authority ·
Containment Boundary · Outcome. Nine relations: produces · reliesOn · contributesTo ·
constrains · holdsAuthority · governs · mayOverride · escalatesTo · passesThrough. Contribution properties: epistemic
status · confidence · temporal validity · revisability, with authority level derived. Authority
properties: holder · level · scope · limit · grantor. Participant carries accountability.
Five constraints: R1 attribution and accountability · R2 evidence identification · R3 influence
within authority · R4 containment · R5 reconstructable justification.

Three constraints were **weakened deliberately** in the final round, and the reasoning should
survive into the response letter: R3 no longer prohibits outcomes determined by advisory
contributions, R4 no longer demands non-bypassability, and R5 no longer carries the cycle
clause. In each case the earlier version asserted something the viewpoint has no standing to
assert — that certain legitimate architectures are disallowed, that an architecture description
can guarantee an implementation property, or that two distinct architectural concerns are one.
The viewpoint's job is to force representation, not to prescribe design.

**Step 2 frozen** as of 12 Aug 2026. No further changes to elements, relations, properties, or
constraints without an explicit decision to reopen.

### Deferred to after Step 3 — do not act on these yet

1. **Article type.** The paper is still labelled `PERSPECTIVE`, but its content is now novelty
   analysis → defined viewpoint → metamodel → conformance constraints → evaluation. That is no
   longer a Perspective. Reconsider the article type, and possibly the venue, once we know what
   evidence Step 3 produces — not before, since the evidence determines which type fits.
2. **Length and structure.** 7 pages and ~1,250 words over the IEEE Software limit, before
   evaluation is added. The trim plan below stands, but optimising structure for a venue we may
   not submit to would be wasted work. Decide venue first, then trim to its limits.
3. **Figure for the metamodel.** Tables 2 and 3 currently carry the metamodel as text. A single
   figure showing the two paths — Participant → Contribution → Evidence and Participant →
   Authority → Outcome — would likely communicate it better and could replace one of the tables
   at equal word cost. Worth considering when the structure is settled.

Shortening was deliberately deferred. Current state:

| | |
|---|---|
| Body words | **4,446** (was 3,689 before the section) |
| Exhibits | 1 figure + 3 tables = **1,000** charged |
| Total charged | **5,446** against a 4,200 limit |
| **Over by** | **1,246** |
| Pages | 7 |

Where the overage sits, measured:

| Section | Words |
|---|---|
| A Decision No Diagram Describes | 666 |
| Execution Is Not Reasoning | 417 |
| Why Existing Approaches Leave It Implicit | 906 |
| **The Reasoning Viewpoint** | **697** |
| Three Signs You Already Have This Problem | 211 |
| When Reasoning Fails | 301 |
| What Architects Can Do Now | 819 |
| What Is Proposed, and What Remains Open | 279 |

**Revised trim plan.** Half the overage comes off without touching an argument:

- **Merge Tables 2 and 3 into one exhibit** — saves 250 of allowance outright. They are read together anyway.
- **Drop Table 1 and its setup prose** — 250 allowance + ~180 prose = **430**. Table 1's additive-constructs argument is now made better by Tables 2–3 exhibiting the constructs.

That is **~680**. The remaining ~560 is ordinary prose tightening, and the two sections that
grew most recently are the natural sources: Why Existing Approaches (906, ~150 available in
hedging) and the new Reasoning Viewpoint section itself (697, ~60). Three Signs compressed to a
short list gives another ~140, What Architects Can Do Now ~100 without losing a move, the
opening ~80, When Reasoning Fails ~50. Total available ≈ 580 against ~560 needed.

Do not start this until the metamodel is settled — trimming prose that then changes is wasted.

---

## 9. Manuscript integration — and the word problem

**This is the binding constraint on Step 2, and it is tighter than it looks.**

Body is currently **4,189 words against a 4,200 limit**, where a figure or table costs 250. A new
section with an elements-and-relations table costs roughly **350 words of prose + 250 for the
table ≈ 600** — about 16% of the 3,700-word text body, which has to come from somewhere.

**The move that makes this affordable: replace Table 1 with the metamodel table.** Table 1
("What changes architecturally") argues that reasoning constructs are additive to execution
constructs. The new section makes that argument far better by exhibiting the constructs. Swapping
one table for the other costs **zero** of the 250-word table allowance, and the prose Table 1
carries (~90 words of setup and follow-on) comes back as well.

That leaves roughly 350 to find. Measured section sizes in the current build, rather than
estimates:

| Section | Words | Verdict |
|---|---|---|
| A Decision No Diagram Describes | 654 | Keep — the hook |
| Execution Is Not Reasoning | 413 | Includes Table 1's cells and its setup/follow-on prose; ~180 recoverable if the table goes |
| **Why Existing Approaches Leave It Implicit** | **900** | **Now the largest section in the paper** — Step 1 grew it substantially. Best trim target: ~120 available without losing any of the novelty defence |
| Three Signs You Already Have This Problem | 204 | Weakest section now the viewpoint carries the argument. Compress to a three-sentence list, saving ~140 |
| When Reasoning Fails | 298 | Trim ~40 from the discursive disagreement paragraph |
| What Architects Can Do Now | 767 | Do **not** cut — the practitioner payload, and the reason the article suits IEEE Software. ~50 of ordinary tightening at most |
| What Is Proposed, and What Remains Open | 272 | Keep |

The correction that matters: **"Why Existing Approaches" is now 900 words, the largest section**,
where I had assumed the recommendations were. Trimming there is safer than compressing Three
Signs, because it is length added in the last round rather than long-standing material — the
six related-work paragraphs can each lose a sentence of hedging without losing a citation or a
distinction.

Dropping Table 1 (~180) + trimming Why Existing Approaches (~120) + compressing Three Signs
(~140) + the disagreement paragraph (~40) yields **~480 against a ~350 need**, so there is
genuine headroom rather than a squeeze — and Three Signs could be left alone entirely if you
would rather keep it.

*Caveat on the arithmetic:* I have counted table cell text toward the body **and** charged 250
for the table, which is conservative. If IEEE's 250 replaces counting the cells, there is
another ~90 of slack.

**Structural placement**, as you proposed: new section immediately after the novelty statement,
before "Three Signs". Resulting spine — problem → existing approaches → **Reasoning Viewpoint**
→ symptoms → practitioner guidance → **Lending Reasoning View** → evaluation to come.

**One caution on §7.** The full worked instance above will not fit in the article and should not
try to. The existing sidebar stays roughly as it is; the instance table here is the version for
the thesis, the extended report, or supplementary material. If the article shows any of it, one
row per participant with three columns — participant, epistemic status, authority — is the most
that budget allows, and it duplicates the sidebar.

---

## 10. The contribution in one sentence

> The Reasoning Viewpoint defines six architectural elements — participants, contributions,
> evidence, authority, containment boundaries, and outcomes — together with nine relations and
> five conformance constraints, so that epistemic status, evidence dependence, authority,
> accountability, and reasoning containment can be represented and checked independently of a
> system's execution structure.

The addition to your version is "**and checked**". The constraints are what let Step 3 ask a
sharp question — can a conventional architecture description answer R1–R5, and can a reasoning
view — instead of the unfalsifiable one about whether the view is better.
