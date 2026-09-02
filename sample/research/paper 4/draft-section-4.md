<!--
Manuscript draft — §4 Mediation–Abstraction Coupling.  Budget: 700 words.
Normative: paper-spec.md (C1 and its "not claimed" column).
Derivation: theoretical-kernel.md §2 (the coupling) and §6(a) (why it must not be stated as a law).
Job: explain why the deficit structure of §5 exists structurally, so §§5-7 are not asserted.
Counts at foot.
-->

## 4 Why the deficit arises: mediation–abstraction coupling

### 4.1 The coupling

For some of the governance obligations that are hardest to enforce — particularly those turning on
purpose, intent, scope, entitlement or contextual judgement — the locations that hold enough information
to evaluate the obligation are not the locations that most broadly mediate its effects. This mismatch is
not merely an accident of current tooling. It follows from a recurring architectural pressure in how
broad mediation is obtained.

A location mediates many execution paths because those paths share an interface that passes through it —
an HTTP boundary, a chat-completions API, a syscall table. An interface is shared to the degree that it
is *general*, and generality is achieved by abstracting over whatever differs between the applications
that share it. What differs between them is precisely the application-specific state: which customer,
which case, which entitlement, which business purpose. The design move that lets a location mediate many
applications is therefore abstraction over application-specific state, and unless that state is
deliberately preserved across the interface, the enforcement location loses access to the facts on which
semantic governance predicates depend. Mediation is bought with abstraction; abstraction is paid for in
semantics.

> **Proposition 1 (Mediation–Abstraction Coupling).** For obligations whose decision predicates range
> over application-specific state, a location's information availability tends to fall as its cut-scope
> rises, because both are consequences of the generality of the interface it mediates.

The scoping clause carries weight. Obligations whose predicates range over facts the general interface
itself carries — destination, model identity and version, request rate, tenant, retention window —
suffer no such loss, and for them a strong cut is also a well-informed one. §6 turns this distinction
into the classification the method operates on.

### 4.2 A coupling, not a law

The relationship is a tendency produced by a design pressure, not a monotonic law, and stating it as a
law would invite refutation by a single counterexample. Counterexamples exist and are familiar:
application-aware gateways, mandatory SDKs with attestation, service meshes that propagate end-user
identity, data planes that carry classification labels.

What those constructions have in common is instructive. Each either moves context to a strongly
mediating location or hardens a semantically rich location into a cut — which are the transformations of
§7, applied in advance and frozen into a platform. The exceptions are therefore instances of the method
rather than refutations of the coupling. What the coupling asserts is the default: absent deliberate
work of exactly that kind, consolidating access behind a general interface trades semantics for
coverage, and the trade is usually made without being recognised as one.

### 4.3 This is not zero trust restated

The antecedents of §3 predate the problem addressed here. The difference is in what the policy ranges
over, and in why a required fact is missing when it is.
Classical access-control architectures are designed so that the policy-relevant attributes — subject
identity, resource, action, and contextual attributes retrieved as needed — are made available to the
decision function; the information point exists precisely to route attributes that are not local. For
semantic AI obligations, some required facts are not merely unrouted attributes. They may no longer be represented at the boundary, may require a judgement no mechanism at the cut can
render, may not yet exist at that point in the path, or may not be permitted to cross the boundary at
all. Routing does not address any of those, and distinguishing between them is what §5.5 formalises.

Two features of enterprise AI sharpen this further. Prompt assembly can act as a lossy join: content of different
provenance may be concatenated into a representation that no longer preserves the trust structure on
which an injection predicate depends. This makes provenance loss particularly consequential for
semantic AI enforcement. And the adversary is inside the trust
boundary — an agent acting on injected instructions can route around checks placed where the semantics
live, removing the well-informed locations from the cut set at exactly the moment they are needed.

### 4.4 What the coupling predicts

The coupling is not the placement method itself; it provides the mechanism that motivates and generates
the method. It predicts that
obligations partition according to whether their predicates survive abstraction (§6); that deficits have
enumerable causes, determined by how the fact was lost (§5.5); and that resolution consists of moving
something across the boundary the abstraction created, approximating what cannot cross, or declaring the
obligation unenforceable (§7).

It also locates this paper relative to its nearest neighbours. Multi-layered guardrail architectures take
layering as the response; recent position work argues that single-layer enforcement is categorically
insufficient; systems work observes the tension directly, noting that policy context sits with the agent
closest to the task while enforcement must occur where all execution paths can be covered. These works
expose different manifestations of the same tension, and we use them as antecedents. Proposition 1
supplies a common architectural mechanism — interface generalisation through abstraction — from which
that tension can be derived and connected to the placement method that follows.

<!--
WORD COUNTS: 879 (budget 700, +179). The five review corrections added ~115 words; de-duplicating
§4.3's feature list against the new access-control contrast recovered ~55. Remaining overrun is the
contrast paragraph itself, which is load-bearing against the "isn't this XACML?" objection — keep it.
TODO before merge:
  - §4.3 and §4.4 name neighbours generically; insert citations once §3 exists
  - §4.2's list of counterexamples should cite at least one documented instance from the retrodiction
    study, once enough pairs are coded; P4 (Azure control-plane attribute) is a candidate
  - check §4.3's "lossy join" phrasing against §5.5's representational-deficit example so the two
    reinforce rather than repeat
  - RESERVED FOR §9: "Do not reconstruct by inference what the architecture could have preserved by
    representation." Do not spend this line in §2, §4 or §7 — it lands hardest in the Discussion, after
    the retrodiction evidence (P5 Model Armor) has been presented.
-->
