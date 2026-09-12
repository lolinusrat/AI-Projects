# §11a.2 Reconstruction sub-study — record and synthesis

**Completed 11 September 2026.** Eight artifacts, reconstructed against the frozen Reasoning
Viewpoint metamodel (`reasoning-viewpoint-spec.md`, §9a as-built), each working only from the
documents inside its §3 boundary and against its recorded focal decision path.

| | |
|---|---|
| Draw | `RECONSTRUCTION_SAMPLE.json` — drawn `2026-09-11T08:44:05Z` under seed 20260906, **before coding began**, per §18 step 7 |
| Coding freeze | `records/CODING_FROZEN.json` — §18 step 9 discharged before this sub-study started |
| Instrument | `rv_model.py` — typed graph + §5 conformance as path queries |
| Per-artifact records | `views/*.json`, all seven §11a.2 items present in all eight |
| Machine summary | `RECONSTRUCTION_SUMMARY.json` |

**No frozen score was revised.** Where reconstruction disagreed with a §10 score, the frozen score
stands and the discrepancy is recorded — §11a.2 requires exactly this, and the discrepancies turned
out to be the most informative results in the sub-study.

## The instrument, and why it is built this way

§11a.3 turns on a distinction that is easy to blur under authorial pressure:

| Finding | Means |
|---|---|
| Information the viewpoint requires is **absent from the source** | **Not** a viewpoint failure. An RQ2 finding about the architecture description. |
| Information **present in the source** cannot be represented, or only by distortion | **Viewpoint expressiveness failure**, reported against the author's interest. |
| An **extension** was required | **Generality limitation.** |

Every required property the source does not supply is written as the sentinel `⊥ABSENT` rather than
invented, so the checker separates the two mechanically and a conformance failure always carries its
cause. A view is never made to conform by asserting something its source does not say.

## Results

Frozen §10 scores against viewpoint conformance (`xN` = N failures, all cause ABSENT):

| Artifact | Frozen R1–R5 | R1 | R2 | R3 | R4 | R5 | Authorities | Boundaries |
|---|---|---|---|---|---|---|--:|--:|
| A-2515 | 1 1 1 2 1 | x1 | x7 | x5 | **CONF** | x13 | 0 | 1 |
| A-6337 | 1 1 2 2 2 | x1 | x1 | **CONF** | **CONF** | **CONF** | 2 | 1 |
| A-7120 | 1 1 2 1 0 | x1 | x4 | x3 | **CONF** | x11 | 2 | 2 |
| B-107 | 2 1 2 2 1 | **CONF** | x4 | x2 | **CONF** | x10 | 2 | 4 |
| B-1155 | 2 1 2 2 1 | **CONF** | x4 | x2 | **CONF** | x9 | 2 | 1 |
| C-464 | 1 1 1 1 1 | x1 | x4 | x3 | x3 | x6 | 0 | 1 |
| C-628 | 1 1 1 1 1 | x1 | x5 | x3 | **CONF** | x7 | 0 | 2 |
| D-356 | 1 1 1 0 1 | x1 | x1 | x2 | x1 | x3 | 0 | 0 |

- **R2 conforms nowhere.** Not one of eight independently authored architectures supplies provenance
  and an as-at for the evidence its conclusions rest on.
- **R1 conforms twice**, and both are ATRS records. The schema mandates field 1.3 Senior responsible
  owner, so R1's D6 clause is satisfiable **by template**. Six of eight consequential outcomes —
  a graft entered in a surgical record, a live 5G core reconfiguration, an autonomous physical
  action, an EHS inspection record, a real brokerage order — have **no accountable participant at all**.
- **Four of eight views contain zero Authority elements.** The authority path the spec calls the
  second of its two paths cannot be drawn at all for half the sample.
- **`Authority.grantedBy` is `⊥ABSENT` in six of the eight authority elements** that exist. A-7120
  is the only artifact that says who granted an authority, via the SSLA.

## Findings **against** the viewpoint — ten expressiveness failures, two extensions

### The R4 family: D1 → D4 → D6, and the C-464 counter-case

This is the sub-study's main result and it is adverse.

- **D1 (A-2515).** `ContainmentBoundary` has `kind`, `determinism`, `bypassable` — and no property
  for **what the boundary contains or why it is there**. That is precisely the §10 distinction
  between R4=1 and R4=2. The coding rubric can see something the metamodel cannot record.
- **D1 recurs in B-107 and B-1155**, where the unrepresentable material is the **schema-mandated
  ATRS risks-and-mitigations pairing** — the very field the study's own Stratum B finding rests on.
  A reader who accepts that finding should ask why the proposed viewpoint omits the element that
  produced it.
- **D4 (A-7120).** The consequence. A resource-adequacy check satisfies the metamodel's definition
  of a boundary, so the view **CONFORMS on R4** where the rubric scored 1 — certifying an
  architecture in which an unsupervised ML detector drives live 5G core reconfiguration.
- **D6 (C-628).** The extreme. The view conforms on R4 on the strength of a box labelled *Autonomy
  Guardrails* with **all three required properties unknown**, because the bounded set contains no
  text about it anywhere. The viewpoint cannot distinguish a guardrail from a rectangle with the
  word "guardrail" in it.
- **The counter-case (C-464, Q14).** C-464 and C-628 were scored **R4=1 by the same rubric**, and
  the viewpoint splits them in **opposite directions**: C-464 fails because its only human control
  sits in the cloud operations plane while the decision is at the edge; C-628 conforms because its
  control is on-path and empty.

> **Conclusion, to be stated in the paper: the viewpoint's R4 is *position-sensitive* and
> *content-blind*.** It reliably answers whether a control sits on the consequential path — which
> conventional views do not — and cannot answer whether the control is for anything.
> **R4 conformance is not a containment claim.**

- **D5 (B-1155)** sharpens the same point from a different angle: `bypassable` is a boolean about
  avoidability and cannot express a control that is crossed and the error survives. B-1155 states
  its own residual — "there is still the potential for both solution and human error" — so the view
  reports **more** containment than its source claims. The viewpoint's containment element carries
  structure and no efficacy.

### Other expressiveness failures

- **D2 (A-6337).** `ContainmentBoundary.kind` is closed and gate-shaped. A governance operator that
  **repairs** a proposal by projection onto the admissible set is indistinguishable from an
  approval-only gate — the exact contrast the artifact's own experiments measure.
- **D3 (A-7120).** `Participant.kind` is closed over human / model / deterministic-service /
  knowledge-source. The SSLA's parties are **organisations**. Since R1 is total on Contribution they
  must be typed as Participants, so an OTT operator is recorded as `kind=human`. **The metamodel is
  internally inconsistent here**: §3.4 `Authority.grantedBy` admits an "organisational body" that
  cannot hold participant status or produce contributions.
- **D7 (D-356).** `Evidence` can say when an item was true (`asAt`) and cannot carry a **freshness
  policy** — TTL, staleness threshold, minimum interval.
- **D8 (D-356).** No way to express that an outcome's consequence is **conditional on a system
  mode** — `PaperTrading (if paper mode)` versus `BrokerAdapter::place_order (live)` — nor that the
  mode switch is something a participant holds authority over. Paper/live, shadow/enforcing,
  dry-run/apply, canary/full: this pattern is ubiquitous in the systems the viewpoint targets, and a
  viewpoint about permitted influence over consequential outcomes cannot represent the switch
  between consequential and inconsequential.

### Generality limitations — extensions the artifacts needed

- **E1 (A-6337).** No home for a participant's **producing configuration** — model parameters θ, the
  controlled randomness configuration Ξ. `Participant.identity` is explicitly the wrong home, being
  defined to survive substitution. R5 would pass this view while unable to record the identifiers the
  artifact says deterministic replay depends on, and the federated parameter-update path in the
  source's own figure is undrawable.
- **E2 (D-356).** The mode-conditional outcome of D8.

## Finding **for** the viewpoint

- **V1 (A-7120).** R3a quantifies universally over contributions reaching the outcome, so it asks a
  question the rubric did not: is the **ML detector's** influence authorised? Nothing in the artifact
  grants it any. The rubric scored R3=2 on the SSLA → SO → agent chain and never asked about the
  participant that starts the chain. The viewpoint is **stricter** here and catches a real gap.
  This is RQ1 evidence obtained from an independently authored architecture — which is the whole
  point of the sub-study — and it does not cancel D4, nor does D4 cancel it. Both are reported.
- The **`constrains` / `mayOverride`** distinction does real work in B-1155: the IRG constrains the
  match, the agent overrides it. The spec anticipates the confusion and the artifact instantiates
  both halves cleanly.
- The **access-vs-influence** distinction (A-2515 Q3) forces a question that matters: modelling the
  RBAC rows as Authority would have made the artifact appear R3-conformant on material the §10
  coding note explicitly caps at 1.

## Reporting obligations this sub-study creates

1. **The viewpoint's R5 and the §10 rubric's R5 do not measure the same thing** (A-7120, Q8). The
   rubric asks about **retention**; the viewpoint's R5 is a **design-time graph property**, per its
   own anti-scope ("not a runtime provenance record"). A-7120 retains nothing (frozen R5=0) while
   its authority path is fully identified. **The paper must not present the corpus R5 result as
   evidence about the viewpoint's R5**, and must not let a reader infer that an R5-conformant view
   implies a reconstructable system.
2. **R4 conformance must never be presented as a containment or safety claim** (D4, D5, D6).
3. **Reconstruction from diagram-only evidence is not determinate** (C-628, Q15). A single
   unexplained label — *Autonomy Guardrails* — can be placed in either `ContainmentBoundary` or
   `Authority`, and the choice determines which constraint passes. §12.3 permits labelled diagram
   elements as evidence; §4's claim that "another architect can construct this independently" does
   not hold for them.
4. **R4's formalisation is not determinate either** (A-2515, Q1): it does not say whether containment
   propagates along `contributesTo` or requires a `passesThrough` edge per contribution, so two
   conforming architects produce different edge sets.
5. **The `epistemicStatus` choice can hide a gap** (Q10, Q18). Scoring a classification as
   `inference` rather than `estimate` makes `confidence` optional and a missing confidence
   disappears from the record.
6. **`Outcome` is coarse** where a path commits state more than once (B-1155, Q12): registration and
   award are two state changes at different times under different authorities, collapsed into one node.

## §11a.4 residual limitation, restated

The reconstruction was performed by the viewpoint's author. What changed is the **input** —
independently authored descriptions of real systems rather than cases the author wrote. The judgment
remains self-assessment, and the paper says both. The instrument's `⊥ABSENT` discipline and the
published per-artifact records are what make each judgment auditable; they do not make it independent.

## Bottom line

The sub-study did what §11a.3 committed it to do: **every expressiveness failure and every required
extension found in the eight is reported, whatever it does to the argument.** Ten expressiveness
failures and two generality limitations were found, concentrated on `ContainmentBoundary`, which
four independent artifacts pressed on for four different reasons. The viewpoint reconstructed all
eight focal decision paths and drew distinctions conventional views do not — notably that four of
eight architectures have no representable authority over their own consequential outcome, and that
D-356's rich evidence machinery and its consequential path never meet. It also certified containment
it should not have, three times.
