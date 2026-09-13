# Hard Novelty Check — Paper 3

Performed 11 September 2026 against literature published through September 2026.
This is a **web-search check, not a database search** of the IEEE and ACM digital
libraries; it is strong enough to decide whether to freeze the contribution, and
not strong enough to substitute for a librarian's search.

**Revised 11 September 2026, same day.** The first version of this check rested on
an unverified assumption — that reference-architecture evaluation practice is
essentially analytical — and flagged the 2026 systematic mapping study as the item
that would settle it. The study was subsequently retrieved and **contradicts that
assumption**. The gap claim built on it has been withdrawn and C5's verdict
downgraded accordingly. What follows is the corrected assessment; §3 records what
was wrong.

## 1 The claim under test

> A technology-neutral enterprise AI reference architecture organized around
> capability boundaries designed to remain stable under technology substitution,
> with those boundaries evaluated through cross-platform evidence and an
> implementation-based substitution experiment.

Tested as five components, because the conjunction is only as novel as its
weakest load-bearing part.

| # | Component | Verdict |
|:--|:---|:---|
| C1 | Technology-neutral enterprise AI reference architecture | **Not novel** |
| C2 | Capability boundaries with explicit criteria | **Weakly novel** — derivation only |
| C3 | Boundaries designed to survive technology substitution | **Not novel as an aspiration** |
| C4 | Evaluation by cross-platform documentary evidence | **Not novel as a method** |
| C5 | Boundaries tested by an executed substitution measuring cross-boundary change | **Potentially novel in its specific operationalization** — no direct prior instance found |

## 2 What did not survive

**C1.** Saturated, in both families. Practitioner and vendor reference
architectures for enterprise AI are now routine — five- and six-layer
decompositions (infrastructure, data, intelligence, orchestration, governance,
with security and observability as cross-cutting concerns) are the 2026 house
style across consultancies and vendor blogs. The paper already concedes this for
IBM's Generative AI Capability Model and the Enterprise AI Operating Framework;
the check found nothing that changes the concession, and nothing peer-reviewed
that pre-empts the specific ten-domain decomposition.

**C3.** "Replaceability" is the industry's 2026 watchword, not this paper's
insight. Grey literature independently describes the model abstraction layer as
"a stable internal interface that expresses organizational AI capability needs
independently of the provider that fulfills them" — which is E2 in different
words. What is absent from that literature is any test of the claim. The novelty
is in specifying and testing the property, never in asserting it.

**C4.** Established practice. Kreuzberger et al.'s MLOps reference architecture
was grounded in a literature review, a **tool review** and expert interviews;
Galster and Avgeriou argue for exactly this kind of empirical grounding. The
40-cell comparison is well executed and reproducible, but the method is not a
contribution.

## 3 What survived, and why — and the claim that did not

**Withdrawn: "reference-architecture evaluation is otherwise analytical."** The
2026 systematic mapping study in *Information and Software Technology* analysed
**139 primary studies** and found **experimental methods the most common
evaluation approach (50 studies), ahead of case studies (44) and scenario-based
methods (27)**, with architecture instances and prototypes among the most
frequently evaluated artifacts. It concludes explicitly that RA evaluation is not
limited to theoretical analysis. Experimental, implementation-based evaluation of
reference architectures is therefore **established practice, not a gap**, and the
following claims are all unavailable to this paper:

- "the first experimental evaluation of a reference architecture";
- "the first implementation-based falsification of a reference architecture";
- any framing in which instantiating an RA and changing something in it is itself
  the contribution.

This removes the easy version of the novelty argument. It does not remove the
narrow one.

**What the mapping study does not establish** is that anyone has operationalized a
capability boundary as a falsifiable architectural property and measured
*cross-boundary interface-change propagation* as the outcome of a deliberately
heterogeneous realization substitution. No instance of that construct was found in
the sources searched. That is the whole of the surviving claim, and it should be
stated as "no direct prior instance found in the searched literature" rather than
as novelty established.

The remaining observation about the field's newest methods still holds, but it is
now a point about coverage, not about the field being analytical.

- **ATRAF / RATRAM (2025)**, the newest unified evaluation framework treating
  reference architectures explicitly, instantiates candidate architectures only to
  walk scenarios through them: its evidence is "architectural artifacts and expert
  reasoning rather than runtime data". So the newest *method* does not cover what
  F3 does — but the mapping study shows the wider *practice* does include
  experimental work, so this is a statement about ATRAF, not about the field.
- **Classical methods** — Angelov's evaluation method, Martinez-Fernandez's
  framework for RA analysis and review, ALMA — are scenario-based or
  expert-based throughout.
So the surviving contribution is narrower than the claim as stated, and narrower
again than the first version of this check asserted:

> The distinctive contribution is not technology-neutral decomposition or provider
> abstraction themselves, but the **operationalization of a capability boundary as
> a falsifiable architectural property**: a materially heterogeneous realization is
> substituted under a failure criterion and interface inventory **fixed before
> execution**, and **cross-boundary interface change** is measured as the outcome.

Note the wording. Not "pre-registered" — the criterion was frozen in the artifact
before the substitution ran, which is pre-specification, not registration with an
external party. Not "first" anything. And the measured construct, not the act of
instantiating or experimenting, is what carries the claim.

## 4 Near misses that must be cited and distinguished

These are the papers a hostile reviewer will raise. None pre-empts the claim; all
of them narrow it. **All four load-bearing ones are now cited in the manuscript**
(§2.1 and §10.3), with metadata verified against Crossref and arXiv.

**(a) Substrate-portable execution for production LLM workflows (arXiv, Sep 2026)
— the most dangerous. CITED (§10.3).** Separates workflow definition from
execution substrate and compiles one definition for three substrates (in-process
streaming, AWS SWF, Apache Flink) without code changes, reporting no detectable
difference in output across bindings. This is a portability-by-construction claim
validated by implementation, in the LLM domain, published weeks before
submission. *Distinguish:* its unit is the orchestration substrate, not the model
provider; it has no capability decomposition of an enterprise platform; it
measures output equivalence across bindings rather than interface change
propagating into neighbouring domains; and it demonstrates portability rather
than attempting to falsify a stated architectural prediction.

**(b) MacCormack et al., propagation cost and DSM modularity — the direct
methodological ancestor.** Measures the percentage of system elements affected,
on average, by a change to a random element. *Risk:* a reviewer characterizes F3
as "propagation cost with n = 1". *Distinguish, in the manuscript, in roughly these words:* unlike
propagation-cost metrics, which estimate potential change propagation from static
dependency structure, the substitution test measures the observed
interface-change footprint of one specific heterogeneous realization change. The claims are different in kind — containment of a named
change at a named boundary, not a modularity score.

**(c) Reference software architecture for improving modifiability — a controlled
experiment (IJWET, 2016) — the sharpest prior art for the experiment's shape, and
CITED (§2.1).** A reference architecture evaluated by implementing five change
scenarios under an experimental architecture and a control architecture.
*Distinguish:* different domain (personalised web applications), and it is
methodologically **stronger** than F3 in one respect — it has a control
architecture, where F3 has none. Cite it honestly and say so; it is a model for
the future work F3 should grow into.

**(d) ALMA — Architecture-Level Modifiability Analysis.** Predicts change impact
from scenarios. F3 is its executed complement rather than its competitor. Cite as
the analytical tradition F3 departs from.

**(e) Facing the unplanned migration of serverless applications (UCC, 2019).**
Implemented four serverless use cases and manually migrated them across three
commercial providers to expose lock-in. Same experimental shape — build,
substitute provider, observe — in a different domain, without a pre-registered
failure criterion or a frozen interface inventory.

**(f) LLM-Rosetta and comparable cross-provider translation layers (2026).**
Confirms that a provider-neutral SPI over several model providers is not novel as
an artifact. The paper does not claim it as one; keep it that way.

## 5 Decision

**Go, with the narrowed claim — do not freeze the earlier wording.** C5 carries
the contribution and C2 contributes the derivation, but C5 is "no direct prior
instance found", not "novel". Before submission:

1. ~~Obtain the 2026 IST mapping study.~~ **Done; it contradicted the gap claim,
   which is withdrawn above.** Cite it, and cite it *for* the position that
   experimental RA evaluation is established — conceding this is what makes the
   narrow claim credible.
2. ~~Add three citations.~~ **DONE.** Four were added and cited, not three:
   Moreira et al. (the mapping study), Cobaleda et al. (the IJWET controlled
   experiment), MacCormack et al. (propagation cost) and Gopinath et al.
   (substrate portability). ATRAF/RATRAM was *not* added — once the mapping study
   removed the "field is analytical" framing, ATRAF's only remaining role was as
   one more analytical method, which the paper does not need. Add it only if a
   reviewer raises RA evaluation frameworks specifically.
3. ~~Add two distinguishing sentences.~~ **DONE for the first two of three.**
   §10.3 now separates the test from propagation-cost metrics and from
   substrate-portability work; §2.1 concedes that experimental RA evaluation is
   established. **Still outstanding:** the concession that Cobaleda et al.'s
   controlled design, having a comparison architecture, is stronger than a single
   substitution in that respect, and that such a design is the next experiment.
   §11.2 and §11.4 are where it belongs.
4. Do **not** strengthen any claim in C1, C3 or C4 — the check found independent
   corroboration that all three are common property.
5. Do **not** write "pre-registered", "first", or any claim that experimental or
   implementation-based RA evaluation is new. The mapping study refutes the last
   of these directly, and a reviewer who knows it will distrust everything else in
   the evaluation section.

**Verified against:** the manuscript makes none of these claims today — §2.1
already credits reference-architecture research with "empirically grounding"
architectural knowledge, and §10 describes only this paper's own criteria, never
the state of the field. The withdrawn claim existed only in the first version of
this note.

## 6 Status

**Frozen 11 September 2026.** The research claim is settled at the wording in §3.
No further broad novelty search is planned; only a genuinely new paper published
on this specific mechanism should reopen it. The remaining work is to make the
narrow claim unmistakable in the manuscript and ensure the F3 evidence supports
exactly that claim — not to look for more novelty.

The claim to carry into CAIN, verbatim:

> The distinctive contribution is the operationalization of a capability boundary
> as a falsifiable architectural property: a materially heterogeneous realization
> is substituted under a failure criterion and interface inventory fixed before
> execution, and cross-boundary interface change is measured as the outcome.
