# Theoretical kernel — context/mediation inversion

> ## ⚠ SUPERSEDED — derivation and history only
>
> This file records how the theory was built and **is one revision behind**. It still uses the original
> four deficit causes and the R1–R4 resolution names. Do not draft manuscript prose from it.
>
> **Normative sources:** [paper-spec.md](paper-spec.md) for claims and scope ·
> [heldout-test.md](heldout-test.md) §3 for the algorithm (actuation deficits, the three-way epistemic
> split, per-fact composition, and the T1 / T2 / T3 / Terminal names).
>
> Retained because §2 (mediation–abstraction coupling), §6 (soft spots) and §7 (falsification criteria)
> are the derivation the manuscript's §4 is written from, and because the argument's history is worth
> keeping.

Purpose: test whether the inversion can be defined tightly enough to **generate** the placement
method, or whether it only describes a trade-off. Verdict in §7. Nothing here is written for the
paper; this is the load-bearing argument in its rawest form.

---

## 1. Primitives

Fix an **architecture** as a set of candidate enforcement locations `L = {l₁ … lₙ}` and a **scope**
`S`, the set of execution paths through which the governed effect can be realised. Fix an
**adversary model** `X` — who is trying to avoid the control (careless user / misconfigured
application / prompt-injected agent / compromised component / insider). *Every property below is
relative to ⟨S, X⟩ and is undefined without them.* This is not pedantry; see §6.

**Obligation `o`.** A governance obligation is a decision predicate `π_o` over facts about a
contemplated or completed action. Its **information requirement** `I(o)` is the set of facts whose
values `π_o` needs to be evaluated correctly.

**Availability `A(l)`.** The set of facts natively observable or derivable at `l` at decision time —
"natively" meaning without new plumbing.

**Decision sufficiency.** `l` is *sufficient* for `o` iff `I(o) ⊆ A(l)`.
**Context deficit** `D(o,l) = I(o) \ A(l)`.

**Mediation.** `l` **mediates** `o` over `⟨S,X⟩` iff `l` is a **cut** in `S` — no path realising the
governed effect exists that avoids `l`, given what `X` can do. Coverage is the fraction of `S` for
which this holds. This is Saltzer & Schroeder's complete mediation restated graph-theoretically and
generalised from one system to an estate; the generalisation is the enterprise content.

**Actuation authority `α(l,o)`.** The responses available at `l` given its position relative to the
effect: `{block, modify, delay, escalate, observe}`. Locations downstream of the effect hold only
`{observe}` plus whatever compensation the effect admits. Preventive/detective is not a taxonomy
choice — it is a positional fact.

So each location is characterised by a triple **⟨A(l), cut-scope(l), α(l)⟩**. Nothing else about a
location matters to placement. *This is what licenses a deliberately thin location model — see §6.*

## 2. The inversion, and why it is not an accident

> **Proposition 1 (Mediation–Abstraction Coupling).** A location becomes a cut over many paths by
> mediating a *general* interface. Interface generality is obtained by abstracting away
> application-specific state. Therefore, for obligations whose predicates range over
> application-specific state, `A(l)` falls as cut-scope`(l)` rises.

The inversion is a consequence of *how mediation is purchased*, not a contingent property of today's
tooling. **Mediation is bought with abstraction; abstraction is paid for in semantics.** A gateway
cuts every path precisely because it understands only HTTP and a model API; that is the same fact as
its not knowing what a "legitimate business purpose" is.

The scoping clause is doing real work. It immediately partitions obligations:

- **Class T (transparent).** `I(o)` survives abstraction — egress destination, model identity/version,
  token volume, request rate, tenant, retention window. Some cut already has `I(o) ⊆ A(l)`. Placement
  is trivial: take the strongest cut. *The method owes these nothing.*
- **Class O (opaque).** `I(o)` includes facts destroyed by the abstraction at every adequate cut —
  purpose, entitlement, sensitivity-in-context, harm, sufficiency of human review. Placement is hard.

A first usable result falls straight out: **an architect can classify an obligation before analysing
it**, by asking whether its predicate survives the abstraction at the candidate cut. Most published
enforcement architectures work well because their motivating examples are Class T.

## 3. Context distance and why deficits differ in kind

`δ(o,l)` = the cost of making `A(l) ⊇ I(o)` — i.e. of transporting `D(o,l)` to `l`. It is a relation
between obligation and location, not a property of either. Crucially `δ` is sometimes **infinite**,
and the reasons are enumerable:

| Cause | The deficit cannot be closed because… | Example |
|---|---|---|
| **Temporal** | the fact does not exist yet at `l`'s position in the path | output toxicity at a pre-inference gate |
| **Epistemic** | no mechanism at `l` can render the judgement the fact requires | "legitimate business purpose" |
| **Representational** | the abstraction at `l`'s boundary destroys the fact irrecoverably | payload under TLS; batched/tokenised context |
| **Authority** | the fact may not lawfully or organisationally be shared with `l` | cross-tenant, cross-jurisdiction attributes |

This four-way split is *derived*, not asserted: it is a case analysis on why a fact is absent —
not yet (temporal), not computable (epistemic), not representable (representational), not permitted
(authority). Everything in §4 is a case analysis over this table.

## 4. The three resolutions, as an exhaustive case split

Define the **feasible set** `F(o) = { l ∈ L : I(o) ⊆ A(l) ∧ l is a cut over ⟨S,X⟩ ∧ α(l,o) admits
the required response }`.

**R1 — Move Control.** `F(o) ≠ ∅`. Place at the **strongest sufficiently informed enforcement
point**: `argmax` over `F(o)` of cut-scope. Not the strongest point; not the best-informed point.

**R2 — Move Context.** `F(o) = ∅` *only* because of context deficit at some adequate cut `l`, and
`D(o,l)` is transportable (`δ < ∞`, affordable). Propagate the deficit; place at `l`.
XACML's Policy Information Point is the deployed name for this manoeuvre — which strengthens the
framing rather than weakening it: the mechanism is real and common, and the contribution is knowing
*when* it is the right move and *what it costs*.

> **Proposition 2 (Move-Context Recursion).** Propagating `D(o,l)` makes the strong location trust a
> fact asserted by a weaker one. The integrity of that assertion is a **new obligation** `o′`, which
> must itself be placed.

This is the sharpest consequence in the kernel: R2 does not solve a placement problem, it *reduces*
it to a smaller one. And the recursion terminates — `o′`'s predicate is over signature/provenance
facts, which survive abstraction, so `o′ ∈` Class T and R1 closes it in one step. A method that
reduces hard obligations to trivial ones with a proof of termination is doing more than a checklist.

**R3 — Split Control.** `F(o) = ∅` with `δ = ∞` at every adequate cut. Sub-cases follow the table:

- *(a) Epistemic or authority deficit.* The informed location computes the decision; the cut enforces
  it. **This re-derives PDP/PEP separation as a special case** — and, more usefully, states its
  precondition: the decision must be computable and transportable *ahead of* the effect. So
  PDP/PEP is not a universal pattern; it fails exactly under temporal deficit.
- *(b) Temporal deficit.* No pre-effect location can evaluate `π_o`. The only honest construction is
  a **preventive over-approximation** at the cut plus a **detective evaluation** of the true predicate
  after the effect, with the **residual** named as the gap between the two.
- *(c) Adequacy of (b).* The detective half is adequate iff the effect is reversible within the
  detection latency. **SARC's reversibility window enters here as an inherited adequacy condition,
  not as a borrowed criterion** — which is the right relationship to the antecedent.

**R4 — Irreducible residual.** (b) with an irreversible effect. No placement is complete. The method's
output is the residual and an escalation/authorisation decision. *A method that can return "no
adequate placement exists, and here is precisely what is unenforceable" is more credible than one
that always returns a layer.*

R1–R4 are exhaustive over the reasons `F(o)` can be empty. That exhaustiveness is the generativity
claim.

## 5. Where the operational criteria actually belong

Latency, cost, ownership, consistency, maintainability and observability **do not determine the shape
of the answer** and should not sit alongside sufficiency and mediation as peers. They act in two
specific places, and only there:

1. as **filters** pruning `F(o)` before the `argmax` in R1;
2. as the **price** of R2 — what makes a transportable deficit unaffordable and forces R3.

Demoting them from criteria to constraints removes the checklist smell and cuts the determinative
set to **three properties (availability, cut-scope, actuation), one relation (context distance, with
four failure causes), and four resolutions**.

## 6. Two soft spots, stated plainly

**(a) The anti-correlation is a tendency, not a theorem.** Gateways can be made application-aware;
applications can be made near-unbypassable with a mandatory SDK plus attestation. But note what those
exceptions *are*: they are R2 and cut-hardening applied in advance and frozen into the platform. The
exceptions are instances of the method's own manoeuvres, which is a defence — provided the paper says
so rather than overclaiming monotonicity. Proposition 1 should be stated as a coupling with a
mechanism, never as a law.

**(b) Everything is relative to ⟨S, X⟩.** "Bypass resistance" is meaningless without saying who is
bypassing. A location that cuts all paths against a careless user does not cut them against a
prompt-injected agent that can emit tool calls the tool layer never sees (ActPlane's empirical point,
now a corollary rather than a borrowed observation). **The paper must fix an adversary model, or the
whole apparatus is unevaluable.** This is a requirement, not a limitation — and it is a differentiator,
since none of the Cluster C neighbours state one explicitly.

**Consequence for the Paper 2 boundary.** §1 shows placement consumes exactly ⟨A, cut-scope, α⟩ per
location. So Paper 4's location model can be a thin 6–8 zone model with three attributes each,
*because the kernel says that is all placement needs*. The thinness is derived, not a concession to
avoid overlap — which is a much better answer to a reviewer who has read both papers.

## 7. Verdict on the hard test

**Pass, conditionally.** The inversion generates rather than describes. It yields, without further
assumption: the Class T / Class O partition; the feasible set and the "strongest sufficiently
informed point" rule; the three resolutions as an exhaustive case analysis rather than a list; the
four non-transportability causes; PDP/PEP separation as a derived special case *with its precondition
stated*; the move-context recursion with a termination argument; and a principled demotion of the
operational criteria to filters.

The condition is §6(a): if Proposition 1 is written as a law it will be falsified by one
counterexample in review. Written as a coupling with a named mechanism (mediation is bought with
abstraction), the counterexamples become instances of the method.

**What would falsify the kernel.** If, across the 15–25 obligation corpus, most obligations turn out
to be Class T — `I(o)` surviving abstraction at some adequate cut — then the inversion is real but
rare, the method resolves everything with R1, and the paper reduces to "put it in the gateway."
**Run that classification first, on the corpus, before writing anything else.** It is a day's work and
it is the cheapest possible test of the whole thesis. Target: enough Class O obligations, with at
least one clean instance of each of R2, R3(a), R3(b) and R4, to demonstrate the method has range.

## 8. Worked instance (sanity check)

> *"Do not disclose commercially sensitive information to an external model unless the user has a
> legitimate business purpose."*

`I(o)` = {sensitivity of the content in context, requester identity, requester purpose, entitlement
relation, destination is external}. Adversary `X`: a prompt-injected agent.

- Network egress: cuts all paths; `A` holds destination only. Deficit = sensitivity (representational,
  under TLS) + purpose (epistemic). `δ = ∞`.
- Gateway: cuts all model-bound paths; `A` holds destination, tenant, identity. Deficit = sensitivity
  (transportable — classify at the gateway or carry a label) + purpose (**epistemic, δ = ∞**).
- Application: `A` holds all five. Not a cut against `X` — an injected agent reaches the SDK directly.

`F(o) = ∅`. Deficit at the strongest adequate cut is mixed: sensitivity transportable, purpose not.
→ **R2 on the transportable part** (propagate a purpose *assertion* to the gateway) **+ R3(a) on the
rest** (the application, which alone can bind purpose, decides; the gateway enforces). R2 spawns `o′`:
*the purpose assertion must be unforgeable by the injected agent* — Class T, closed by R1 at the
identity layer with signed, short-lived, request-scoped claims. **Residual, named:** an application
compromised above the point where purpose is bound can assert a false purpose; the gateway cannot
detect it.

The kernel produced a non-obvious, three-part, recursively-justified answer with an explicit residual —
and specifically *not* "put it in the gateway." That is the behaviour the method needs to exhibit.
