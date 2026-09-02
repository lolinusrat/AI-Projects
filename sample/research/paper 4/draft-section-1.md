<!--
Manuscript draft — §1 Introduction.  Budget 700 words (650–750).
Five jobs only: the requirements→enforcement gap · the context/mediation tension · the RQ ·
distinction from SARC, guardrail layering and zero trust · C1–C5 with restrained evidence.
No future work. No accuracy figures. 40% always corpus-qualified.
-->

## 1 Introduction

Enterprises deploying AI systems do not lack governance requirements. The EU AI Act states obligations
for logging, human oversight, transparency and robustness; the NIST AI Risk Management Framework and its
Generative AI Profile supply outcomes and several hundred suggested actions; ISO/IEC 42001 defines an AI
management system with a control annex. What none of them supplies is the step an architect actually
has to take: given an obligation, derive the enforcement architecture — where it should be enforced,
what information must cross architectural boundaries, and what remains unenforceable. That step is left to
judgement, and it is not a small one. A single obligation can plausibly be enforced in the application,
in an agent framework, at an AI gateway, at the model endpoint, in the data access layer, at the network
boundary, or in the platform runtime — and these are not interchangeable.

They are not interchangeable for a reason that is easy to state and easy to miss. Suppose the obligation
is that commercially sensitive information must not be disclosed to an externally hosted model unless
the requester has a legitimate business purpose. The network boundary can stop any request but sees only
a destination. The model provider sees the prompt but not which of the enterprise's data is sensitive or
who is entitled to it. The application holds most of the business context but is a weak enforcement point under
the adversary model considered here. The
gateway, where most organisations put the control, sees every call and infers the rest. The obligation
needs five facts; only one of them is available where enforcement is strongest.

This is not an artefact of immature tooling. A location mediates many execution paths because those
paths share a general interface, and generality is achieved by abstracting over what differs between the
applications that share it — which is exactly the application-specific state that purpose, entitlement,
objective and contextual sensitivity are made of. Mediation is bought with abstraction, and abstraction
is paid for in semantics. Google's own documentation for a network service perimeter states that it does
not inspect payload content: the strongest mediation in the stack, deliberately without semantics.

We therefore ask: **how should architects resolve the trade-off between semantic decision context and
enforcement strength when allocating governance controls across enterprise AI architectures?** And, when
no location offers both: what determines whether the obligation is resolved by enforcing elsewhere,
carrying information to the enforcement point, approximating and detecting, or declaring part of it
unenforceable?

Existing work supplies much of what surrounds this question. Multi-layered guardrail architectures
establish defence in depth as an architectural strategy; we address allocation across those layers
rather than arguing for layering itself. Complete mediation and reference-monitor principles establish
the importance of unbypassable mediation, and XACML and zero trust architecture the separation of
decision from enforcement; we inherit all of it. Those architectures are designed so that
policy-relevant attributes reach the decision function, whereas a semantic AI obligation may depend on a
fact lost through abstraction, requiring a judgement no mechanism at that point can render, not yet
available, or prohibited from crossing an organisational boundary. Closest is SARC, which compiles constraints to four enforcement sites in an
agent execution loop under genuine, criteria-driven placement rules. We take it as the antecedent to
generalise: from four sites in one loop to a heterogeneous enterprise estate, and from constraint class
to the *cause* of the deficit as the determinant.

We contribute: **(1)** mediation–abstraction coupling, a mechanism explaining why information and
enforcement strength come apart, stated as a coupling rather than a law; **(2)** a classification of
obligations as non-architectural, transparent, or placement-obstructed — in a purposively constructed
corpus of 25 enforceable obligations, 10 were placement-obstructed, concentrated in agentic and
rights-based obligations; **(3)** a method in which the cause of each information or actuation deficit
determines the architectural transformation; **(4)** compositionality — the architecture is the
composition of per-fact transformations — together with a transport recursion in which transported facts
or verdicts create derived integrity obligations; in the cases examined these derived obligations were
transparent; and **(5)** the residual as a first-class output, so the method can decline. Applied
to 14 documented enterprise AI platforms and systems, the method reproduced or extended the documented
placement in eight cases, identified pre-specified gaps in three, and failed in two, with one
undetermined — external corroboration, not independent validation.

<!--
WORD COUNT: see counter.
TODO: add the one-line section roadmap only if the venue's template expects one.
-->
