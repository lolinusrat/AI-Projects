<!--
Manuscript draft — §3 Related Work.  Budget: 900 words.  Four movements, not six clusters.
Citation style here is author-year for checkability; convert to the venue's numeric style at integration.
Verified citation facts (novelty-audit.md §Verification): AgentSpec = ICSE 2026 (peer-reviewed, do not
bundle with preprints); RAI Pattern Catalogue = ACM CSUR 2024, not the preprint; Swiss Cheese = cite the
ICSA 2025 proceedings record, not arXiv; Progent's title is "Securing AI Agents with Privilege Control".
Boundary discipline: every "not claimed" in paper-spec.md §4 must survive this section.
-->

## 3 Related work

### Obligations without placements

Regulation and standards supply the input to this paper and stop short of its question. The EU AI Act
states requirements for risk management, logging, transparency, human oversight and robustness; the NIST
AI Risk Management Framework and its Generative AI Profile express outcomes and suggested actions; ISO/IEC
42001 defines an AI management system with 38 Annex A controls. None prescribes an enterprise technical
architecture, and many of the obligations they express are not architecturally enforceable (§6). Work translating these into engineering terms — mappings from AI Act requirements to verification
activities, and audit-evidence attribution schemes such as CEDAR-42001 — moves in the direction of
systems, but produces assurance artifacts rather than enforcement locations.

The Responsible AI Pattern Catalogue (Lu et al., *ACM CSUR* 2024) is the most systematic attempt to
operationalise responsible AI at the system level, organising governance, process and product patterns
for practitioners. It answers *what to build*. It does not adjudicate between competing locations for a
given obligation, which is a different question and the one asked here.

Koch's layered translation method goes furthest in that direction. It carries standards-derived
governance objectives through design-time constraints, runtime mediation and assurance feedback, and
introduces a control tuple with a runtime-enforceability rubric for layer assignment, reserving runtime
guardrails for controls observable, determinate and time-sensitive enough to justify execution-time
intervention. That is a placement criterion and we concede it as one. It assigns a control among four
lifecycle strata according to whether runtime intervention is warranted; the method developed here
derives an enforcement architecture across heterogeneous enterprise locations from the cause of each
information or actuation deficit, and returns transport, composition and an explicit residual rather
than a layer.

### Architecture and security foundations

Two ideas we rely on are long settled. Complete mediation (Saltzer and Schroeder) and the reference
monitor (Anderson) establish that an enforcement point is only as good as its unbypassability; §5
restates that property as a cut and generalises it from a single system to an estate, where coverage
becomes a variable rather than an assumption. The separation of decision from enforcement, with attribute retrieval as a distinct concern, is
standardised in XACML and central to NIST's zero trust architecture. §4.3 sets out why that inheritance
does not settle the present question.

The form of our contribution is also inherited rather than invented. Quality-attribute-driven design and
architectural tactics (Bass, Clements and Kazman) established the pattern of deriving design decisions
from requirements under stated trade-offs; we adopt that vocabulary deliberately, and claim novelty in
content, not form. We note also that *control placement* denotes an unrelated NP-hard topology
optimisation in the SDN and NFV literature.

### Agent runtime enforcement

This is the active neighbourhood, and it has matured beyond preprints. AgentSpec (Wang, Poskitt and Sun, ICSE 2026) provides a domain-specific language of triggers, predicates
and enforcement actions evaluated before an agent acts; Progent (Shi et al.) represents privilege as
symbolic rules over tool names and arguments, with an SMT-based check ensuring an agent's action space
can only narrow without approval; and MI9, the Organizational Control Layer and five-plane runtime
architectures each propose enforcement machinery for production agents. These systems demonstrate increasingly
expressive mechanisms for specifying and enforcing agent constraints, but they generally instantiate
those mechanisms at predetermined runtime boundaries — tool invocation, action execution, a named control
plane — rather than treating selection among heterogeneous enterprise enforcement locations as the
architectural decision.

Two results bear directly on our mechanism and are cited as antecedents in §4. Bensalem et al. argue that
the constituents of safe agent operation depend on information becoming available at different execution
stages, and that single-layer enforcement is therefore categorically insufficient. ActPlane (Zheng et al.)
demonstrates the same tension empirically in one stack, observing that policy context sits with the agent
closest to the task while enforcement must occur at the operating system to cover all execution paths, and
measuring the cost. The two are not equivalent contributions: one establishes why a single layer cannot
suffice, the other shows what it costs to place enforcement where coverage is complete.

Multi-layered guardrail architecture is likewise established. The Swiss Cheese model (Shamsujjoha et al.,
ICSA 2025) contributes a taxonomy of runtime guardrails with explicit design dimensions and a reference
architecture spanning quality attributes, pipeline stages and agent artifacts. We concede layering and
defence in depth entirely to that work and argue about allocation across layers, not for layering.

SARC (Besanson) is the closest methodological antecedent and deserves to be stated precisely, because it
already does part of what this paper does. SARC treats constraints as first-class specification objects
carrying a source, class, predicate, verification point, response protocol and operating point, and
compiles them to four enforcement sites in an agent loop under class-specific placement rules, preferring
the strongest applicable point and hosting each constraint at the lowest layer compatible with its class.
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

### Requirements into architectural reasoning

The lineage for a contribution of this shape is privacy rather than AI. Hoepman's privacy design
strategies derive eight reusable strategies from data-protection law, pitched at architects, at design
time, and applicable to requirements their author never saw. That translating legal requirements into
durable architectural reasoning is possible and useful is established practice; what we contribute is the
enforcement-location analogue for AI governance, not the idea of the transformation.

Taken together, this literature provides governance obligations, reusable patterns, enforcement
mechanisms, layered architectures, and — in SARC — explicit placement rules within an agent execution
loop. To the best of our knowledge, existing work does not provide a method that takes a stated
governance obligation and derives its enforcement architecture across heterogeneous enterprise
locations, while also specifying the architectural transformation required when no single location is
sufficient.

<!--
WORD COUNTS: see counter output.
TODO before merge:
  - convert author-year to the venue's numeric style; check the reference budget against the page limit
  - Swiss Cheese needs ICSA 2025 proceedings page numbers, not the arXiv record
  - verify 2203.00905 / 2305.09300 / 2603.03340 / 2604.22789 only if any survives into the final cut
  - the closing gap sentence is load-bearing: it must remain true after the pre-submission novelty
    re-scan, and it is the first thing to re-check when that scan is run
  - SARC paragraph is the one a reviewer who knows the field will read first; keep it the most
    concrete paragraph in the section
-->
