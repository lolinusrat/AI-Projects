# Paper 4 — locked specification

**Status: FROZEN as of 19 Aug 2026.** Research question, contribution claims, title, scope conditions
and section structure below are fixed. Changes require a recorded reason and a check against
[novelty-audit.md](novelty-audit.md), because every claim here is bounded by a concession made there.

Prose drafting may begin. The wording of C3 and C4 is provisional on the retrodiction results — see §7.

---

## 1. Title

**From Obligation to Enforcement Point: A Deficit-Driven Method for Placing AI Governance Controls in
Enterprise Architectures**

Chosen over "control placement" phrasings because *control placement* is a taken term in SDN/NFV, where
it denotes an NP-hard topology optimisation. "Enforcement point" is unambiguous and is the term used by
ZTA, XACML and the 2026 agent-governance literature we are positioned against.

Reserve alternatives, in order: *Mediation Is Bought With Abstraction: Placing Governance Controls in
Enterprise AI Architectures* (stronger, riskier — leads with the mechanism); *Where Governance
Obligations Can and Cannot Be Enforced: A Deficit-Driven Placement Method*.

## 2. Research question

**RQ.** How should architects resolve the trade-off between semantic decision context and enforcement
strength when allocating governance controls across enterprise AI architectures?

**RQ1.** Under what conditions is a governance obligation enforceable at an architectural location that
adequately mediates the governed action?

**RQ2.** When no such location exists, what determines whether the obligation is resolved by relocating
enforcement, transporting a fact, transporting a verdict, approximating and detecting, or declaring an
irreducible residual?

RQ2 is the one that carries the contribution. RQ1 exists to establish that the question is non-trivial
for a substantial fraction of real obligations.

## 3. Central proposition

> Given a governance obligation, an adversary model, and **correctly instantiated candidate locations**,
> the cause of each information or actuation deficit at an adequate enforcement cut determines the
> architectural transformation the method prescribes. The control architecture for the obligation is the
> composition of those per-deficit transformations, with residuals explicitly preserved.

The instantiation precondition is empirical, not housekeeping. Both prediction errors in the retrodiction
study (P17, P19) arose from assigning a generic zone's ⟨A, cut, α⟩ to a real product component without
first verifying it, and neither arose from the transformation function. C3 must carry this precondition
visibly wherever it is stated.

## 4. Contribution claims, and what each does *not* claim

| | Claim | Explicitly **not** claimed |
|---|---|---|
| **C1** | The context/mediation inversion in enterprise AI architectures, explained by **mediation–abstraction coupling**: a location acquires broad mediation by exposing a general interface, and generality is obtained by abstracting away application-specific state. | That layered defence is necessary (Swiss Cheese, ICSA 2025). That single-layer enforcement is structurally insufficient (Bensalem et al. 2605.18672). That OS-level mediation beats tool-level (ActPlane 2606.25189). All three are cited as antecedents; C1 supplies the mechanism they assume. |
| **C2** | A three-way classification of governance obligations — **non-architectural / transparent / placement-obstructed** — with a decidable criterion (does `I(o)` survive abstraction at an adequate cut, and does that cut have adequate actuation?). *"Opaque" is retained informally for the decision-deficit subset only; the class letter O is unchanged so coded corpora need no recoding.* and the observation that Class O concentrates in agentic and rights-based obligations. | A complete or canonical taxonomy of governance obligations. The class boundary is relative to a stated architecture and adversary. |
| **C3** | The **deficit-cause → transformation function**, applied per missing fact. *Central contribution.* | Optimality. That placement criteria are absent from prior work — **SARC (2605.07728) has genuine placement rules** (class → verification point, decidability, cost asymmetry, reversibility, lowest-compatible-layer) within an agent execution loop. C3 generalises that move to a heterogeneous enterprise estate and adds the deficit-cause determinant SARC does not have. |
| **C4** | **Compositionality**: the architecture is the composition of per-fact transformations and the residual is the union of the terminal ones; plus the **transport recursion**, in which each transported fact or verdict spawns an integrity obligation that is itself Class T. | Universal one-step termination of the recursion. Observed 10/10; argued theoretically from the derived predicate being over provenance facts. State both, separately. |
| **C5** | **Residual as a first-class output**: the method can return *"this obligation is not architecturally enforceable, and here precisely is the part that is not."* | That the residual is quantified. It is identified, not measured. |

## 5. Scope conditions — to be stated in the paper, not buried

1. Every property is relative to ⟨**S**, **X**⟩ — a path scope and an **adversary model**. Without a
   stated adversary, "bypass resistance" is undefined. None of the Cluster C neighbours state one; we do,
   and it is a differentiator rather than a limitation.
2. The method applies to obligations that constrain a **mediated action**. Class N is out of scope, and
   Class N is *most of a governance standard* — 24 of 38 ISO/IEC 42001 Annex A controls. Say this early;
   it pre-empts "why does your method ignore two thirds of ISO 42001?" and it avoids implying that
   architecture discharges governance.
3. The location model is deliberately thin — 8 zones × ⟨A, cut-scope, α⟩ — **because the kernel shows
   that is all placement consumes.** This is derived, not a concession, and it is the answer to a
   reviewer who has also read Paper 2.

## 6. Relationship to Papers 1–3 (for the cover letter and any reviewer who sees two)

- **Paper 2** (capability-based reference architecture, ICSA 2027): *what* capabilities an enterprise AI
  platform requires and how they relate. Paper 4: *where* an obligation must be enforced and *why*.
  Paper 4 consumes a thin generic topology, not Paper 2's capability model, and §5.3 says so.
- **Paper 1** (reasoning viewpoint): design-time architecture description of epistemic status and
  authority. Adjacent but non-overlapping — Paper 1 describes, Paper 4 decides.

## 7. Section structure and budget

Target: full research track, ~10–12 pages / ~8,000 words.

| § | Content | Words |
|---|---|---:|
| 1 | Introduction — the requirements-to-enforcement gap; the inversion in one paragraph; contributions | 700 |
| 2 | Motivating example — sensitive information + legitimate business purpose, worked end to end, ending in a three-part answer with a named residual | 600 |
| 3 | Related work — five clusters; **SARC positioned as the antecedent we generalise**, not a competitor | 900 |
| 4 | The inversion and its mechanism — mediation–abstraction coupling (C1) | 700 |
| 5 | Primitives — `I(o)`, `A(l)`, cut-scope, `α`, `F(o)`, deficit causes, adversary-relativity | 900 |
| 6 | Obligation classes N/T/O (C2) | 500 |
| 7 | The method — deficit → transformation, per fact, composition, recursion (C3, C4) | 1,100 |
| 8 | Evaluation — corpus construction; classification; **documented-architecture retrodiction**; discrimination | 1,600 |
| 9 | Discussion — what is not architecturally enforceable (C5); *do not reconstruct by inference what the architecture could have preserved by representation* | 500 |
| 10 | Threats to validity | 400 |
| 11 | Conclusion | 250 |

**Compression risk is in §§4–7 (3,200 words for the entire theory).** If it overruns, move the formal
primitives to an appendix or an online supplement rather than thinning the method in §7.

## 8. Venue

**Primary: ECSA 2027.** Architecture venue, right length, and it avoids putting two of our papers in
front of the same ICSA PC in the same cycle. **Fallback: ICSA 2027** technical track. **Short-form
alternative: IEEE Software**, which would require cutting §5 to a sidebar and would weaken C3.

I have not verified ECSA 2027's dates or call — confirm before committing.

## 9. What must be true before prose is final

1. **RESOLVED — 19 Aug 2026.** Retrodiction completed and frozen at n = 14 clean cases: D0 = 5, D1 = 3,
   D2 = 3, D3 = 2, D4 = 1 (see [retrodiction-protocol.md](retrodiction-protocol.md)). Under the decision
   rule fixed before the final coding passes, **C3 remains "determines"**, subject to the
   correctly-instantiated-location precondition introduced after the two D3 cases and now carried in §3
   above. Retrodiction is reported as **external corroboration, not independent validation**. The result
   sits at the boundary of its band — the rule permits D3 ≤ 2 and there are two — and §8 must say so
   without rounding upward.
2. Re-run the novelty scan. At 4–6 relevant preprints per month, roughly 4 months of new work will have
   appeared between the 19 Aug 2026 scan and submission.
3. Never report the held-out result as an accuracy figure. Agreed wording: *"a held-out feasibility
   analysis found the frozen transformation rules remained applicable to 13 of 15 previously unseen
   obligations; the two exceptions exposed boundary conditions without requiring additional
   transformation classes."*
