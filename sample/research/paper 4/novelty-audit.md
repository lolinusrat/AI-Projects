# Novelty audit — Paper 4: control placement for enterprise AI architectures

Working document. Purpose: fix the claim boundary **before** the abstract or framework is written,
so every novelty sentence survives a reviewer asking *"What about X?"*

Date of scan: **19 Aug 2026**. Field velocity is roughly 4–6 directly relevant arXiv preprints per
month, so this document has a shelf life measured in weeks, not months. Re-run before submission.

## Verification status

**Fetched directly from `arxiv.org/abs/<id>` — title, authors, date and abstract confirmed (12):**
2605.07728 (SARC, + full HTML read), 2605.20874, 2606.04306, 2606.12320, 2605.18672, 2605.31316,
2606.07119, 2606.21276, 2606.25189, 2607.03516, 2603.18829, 2512.13907.

**Verified directly on 19 Aug 2026, second pass, ahead of drafting §3 (5):**

| ID | Confirmed | Citation consequence |
|---|---|---|
| 2408.02205 | Swiss Cheese Model — Shamsujjoha, Lu, Zhao, Zhu. v1 5 Aug 2024, v4 27 Jan 2025. arXiv record carries **no venue note**. | ICSA 2025 acceptance is supported by the ICSA programme listing, *not* by the arXiv page. Cite the ICSA proceedings entry and verify page numbers there; do not cite arXiv as if it were the venue. |
| 2209.04963 | Responsible AI Pattern Catalogue — Lu, Zhu, Xu, Whittle, Zowghi, Jacquet. v1 12 Sep 2022, v4 28 Sep 2023. | Cite the journal version (*ACM Computing Surveys*, DOI 10.1145/3626234), not the preprint. |
| 2504.11703 | Progent: Securing AI Agents with Privilege Control — Shi, He, Wang, Li, Wu, Guo, Song. v1 16 Apr 2025, v3 14 May 2026. | Preprint. Note the title differs from the "Programmable Privilege Control" phrasing that appears in some secondary sources. |
| 2503.18666 | AgentSpec — Wang, Poskitt, Sun. v1 24 Mar 2025, v3 31 Jul 2025. **Accepted to ICSE 2026.** | **Cite as ICSE 2026, not arXiv.** This is a peer-reviewed neighbour at a top SE venue and should be treated as such in §3 — it raises the bar for how carefully the runtime-enforcement cluster is positioned. |
| 2508.03858 | MI9 — Wang, Singhal, Kelkar, Tuo. v1 5 Aug 2025, v4 18 Nov 2025. No venue. | Preprint. |

**Still unverified — peripheral to §3, verify only if cited (4):** 2203.00905, 2305.09300, 2603.03340,
2604.22789.

The three works flagged in the initial scan (Governance by Construction, Organizational Control
Layer, Five-Plane) **all exist as described**. No hallucinated citations.

---

## 1. The discriminating dimensions

Eight columns, derived from what a control-placement *method* would have to do. **D2 and D7 are the
load-bearing ones** — nearly all adjacent work proposes *an* architecture with enforcement points
rather than a procedure for choosing among candidate locations.

| # | Dimension | Question it answers |
|---|---|---|
| **D1** | Placement as object of study | Is "where should this control live" the research question, or a byproduct of proposing an architecture? |
| **D2** | Alternative-location comparison | Does it put *several* candidate locations side by side for the *same* requirement and adjudicate? |
| **D3** | Named placement criteria | Are the decision criteria named, reusable, and separable from the specific architecture proposed? |
| **D4** | Requirement-side derivation | Does it take a governance/regulatory obligation as input and decompose it? |
| **D5** | Enterprise scope | Does the location space extend beyond one agent loop — multiple applications, models, owners, platform vs. application-local? |
| **D6** | Lifecycle span | Design-time and deployment-time placement, or runtime enforcement only? |
| **D7** | Conflict and duplication reasoning | What happens when criteria disagree; when to place at one point vs. several (defence in depth)? |
| **D8** | Method vs. artifact | Could a different architect apply it to a requirement the authors never considered? |

Legend: **●** first-class and explicit · **◐** partial, implicit, or adjacent · **○** not addressed
*"Not addressed" is not a criticism — most of these deliberately scope elsewhere, and the related-work
text must say so.*

---

## 2. The matrix

### Cluster A — Standards and regulation *(the requirement supply, not the method)*

| Work | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| NIST AI RMF 1.0 + GenAI Profile | ○ | ○ | ○ | ● | ◐ | ● | ○ | ◐ |
| EU AI Act (Reg. 2024/1689), Arts. 9–15 | ○ | ○ | ○ | ● | ◐ | ● | ○ | ○ |
| ISO/IEC 42001, Annex A (38 controls) | ○ | ○ | ○ | ● | ◐ | ● | ○ | ○ |
| NIST COSAIS — SP 800-53 overlays for AI (concept paper, Aug 2025) | ◐ | ○ | ○ | ● | ● | ◐ | ○ | ◐ |
| NIST SP 800-207 Zero Trust Architecture | ◐ | ◐ | ◐ | ○ | ● | ○ | ◐ | ◐ |
| OWASP Top 10 for Agentic Applications 2026 + Securing Agentic Applications Guide | ○ | ◐ | ○ | ◐ | ◐ | ◐ | ◐ | ○ |

**Solves:** what must be true (obligations, outcomes, control catalogues); in ZTA's case, the
decision/enforcement split and "place enforcement near the resource."
**Leaves open:** which architectural element of an enterprise AI estate owns a given obligation, and why.

> **Concession required.** ZTA and XACML already separate PDP from PEP and already say enforcement
> must be unbypassable. Paper 4 must not present decision/enforcement separation or mandatory
> mediation as new. They are 1970s–2000s results (Anderson's reference monitor; Saltzer & Schroeder's
> complete mediation). The AI-specific difficulty is elsewhere — see §4.

### Cluster B — Responsible-AI patterns and guardrail architecture

| Work | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| RAI Pattern Catalogue — Lu et al., *ACM CSUR* 2024 (2209.04963) | ○ | ○ | ○ | ◐ | ● | ● | ○ | ◐ |
| Responsible-AI-by-Design pattern collection (2203.00905) | ○ | ○ | ○ | ◐ | ◐ | ● | ○ | ◐ |
| QB4AIRA question bank (2305.09300) | ○ | ○ | ○ | ● | ◐ | ● | ○ | ◐ |
| **Swiss Cheese Model for AI Safety — Shamsujjoha, Lu, Zhao, Zhu, ICSA 2025 (2408.02205)** | **◐** | **◐** | **●** | ◐ | ◐ | ◐ | **●** | ◐ |

**The Swiss Cheese paper is the closest peer-reviewed, architecture-venue neighbour.** It is an SLR-derived
*taxonomy* of runtime guardrails with explicit **design dimensions** and **quality attributes**, plus a
reference architecture organised on three axes (quality attributes × pipeline stages × agent artifacts),
and it argues multi-layer placement directly — layers with individual weaknesses composing into defence
in depth. It gets a **●** on D3 and D7.

**What it does not do:** it characterises the *space* of guardrail layers and their properties. It does
not give a procedure that takes a stated governance obligation and returns a placement with a
justification. D1/D8 stay at ◐ — and that is the gap Paper 4 must occupy.

### Cluster C — 2026 agent runtime governance *(the competitive core)*

| Work | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| **SARC — Besanson, 8 May 2026 (2605.07728)** | **●** | **◐** | **●** | **●** | ◐ | ◐ | **●** | **◐** |
| Governance by Construction (CUGA) — Shlomov et al., 20 May 2026 (2605.20874) | ○ | ○ | ◐ | ◐ | ◐ | ○ | ◐ | ◐ |
| Organizational Control Layer — Shi et al., 3 Jun 2026 (2606.04306) | ◐ | ○ | ○ | ◐ | ◐ | ○ | ○ | ○ |
| Five-Plane Reference Architecture — Tallam, 10 Jun 2026 (2606.12320) | ◐ | ○ | ◐ | ○ | ● | ○ | ◐ | ○ |
| **Position: Three-Layer Probabilistic Assume-Guarantee — Bensalem et al., 18 May 2026 (2605.18672)** | **●** | ◐ | **◐** | ○ | ○ | ○ | **●** | ○ |
| **ActPlane — Zheng et al., 23 Jun 2026 (2606.25189)** | **●** | **●** | ◐ | ○ | ◐ | ○ | ◐ | ○ |
| Agent Control Protocol — Fernandez, 19 Mar 2026 (2603.18829) | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ |
| MI9 runtime governance (2508.03858) | ○ | ○ | ○ | ◐ | ◐ | ○ | ○ | ○ |
| Progent (2504.11703) / AgentSpec (2503.18666) | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ◐ |

### Cluster D — Enterprise AI governance control planes

| Work | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| AGL-1 Enterprise AI Governance Layer — Sure, 3 Jul 2026 (2607.03516) | ◐ | ○ | ○ | ◐ | ● | ◐ | ○ | ○ |
| Three-Ring Architecture — Alvarez-Telena & Diez-Fernandez, 5 Jun 2026 (2606.07119) | ○ | ○ | ○ | ○ | ● | ○ | ○ | ○ |
| CEDAR-42001 — Surve, Shabtai, Elovici, 19 Jun 2026 (2606.21276) | ◐ | ○ | ◐ | ● | ● | ◐ | ○ | ◐ |
| TAIP — Trustworthy AI Posture (2603.03340) | ○ | ○ | ○ | ◐ | ● | ◐ | ○ | ○ |

CEDAR-42001 matters more than its profile suggests: it attributes each ISO/IEC 42001 audit row to a
**governance stratum or one of seven AI-CPS layers** via a rulebook. That is requirement→layer
attribution. It is scoped to cyber-physical systems and framed as *audit evidence attribution*, not as
architectural design guidance, and the placement rules are not the contribution. Cite it; distinguish
on purpose and on the direction of travel (evidence-backwards vs. design-forwards).

### Cluster E — Requirement-to-technical mapping

| Work | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Assessing High-Risk AI Systems under the EU AI Act (2512.13907) | ○ | ○ | ○ | ● | ◐ | ● | ○ | ● |
| Hoepman, Privacy Design Strategies (IFIP SEC 2014) | ◐ | ○ | ● | ● | ● | ● | ◐ | ● |
| UGAF-ITS standards harmonisation (2604.22789) | ○ | ○ | ○ | ● | ◐ | ◐ | ○ | ◐ |

**Hoepman is the structural precedent Paper 4 should claim kinship with, openly.** Eight strategies
(MINIMISE, HIDE, SEPARATE, AGGREGATE, INFORM, CONTROL, ENFORCE, DEMONSTRATE) derived *from legislation*,
pitched at architects, at design time, usable on requirements the author never saw. That is exactly the
shape of contribution Paper 4 wants — for AI governance instead of data protection, and about *location*
rather than *strategy*. Framing Paper 4 as "the placement analogue of privacy design strategies" is a
stronger and more honest pitch than "a new AI governance framework."

### Cluster F — Architecture decision methods and placement theory

| Work | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Architectural tactics / ADD / ATAM — Bass, Clements & Kazman | ◐ | ● | ● | ◐ | ● | ● | ● | ● |
| Saltzer & Schroeder (complete mediation); Anderson (reference monitor) | ◐ | ○ | ● | ○ | ● | ○ | ◐ | ◐ |
| XACML PEP/PDP/PAP/PIP | ◐ | ◐ | ○ | ○ | ● | ○ | ○ | ◐ |
| Governance-Aware Software Architecture for MSPs (2605.31316) | ● | ◐ | ● | ● | ● | ● | ◐ | ◐ |
| SDN controller placement / security VNF placement (e.g. 1905.04649) | ● | ● | ● | ○ | ○ | ○ | ● | ● |

Two notes. **(a)** Tactics score high because the *form* of Paper 4's contribution is a tactics-style
method; the novelty is the content, not the form — say so, and inherit the vocabulary rather than
inventing one. **(b)** "Control placement" is a taken term in networking, where it is an NP-hard
optimisation over topology. Paper 4 must disambiguate in the first paragraph or reviewers from that
community will misread the title.

---

## 3. What survives, and what must be conceded

### The claim that survives

No work takes **a stated governance obligation** and **a heterogeneous enterprise AI estate** and returns
**a justified placement among competing candidate locations**, using criteria that are separable from any
one proposed architecture. Cluster C proposes architectures; Cluster D proposes control planes;
Cluster B characterises the space; Cluster A supplies obligations; Cluster F supplies the method form.

### What must be conceded — four items, non-negotiable

**1. SARC (2605.07728) already has placement rules.** This is the biggest miss in the initial scan and
the paper cannot be written without engaging it head-on. SARC declares, per constraint, a *source, class,
predicate, verification point, response protocol and operating point*, and compiles these to four
enforcement sites (Pre-Action Gate, Action-Time Monitor, Post-Action Auditor, Escalation Router) under
**class-specific placement rules** — hard→PAG/ATM, soft→ATM/PAA, escalation→PAG/PAA — governed by real
criteria: *decidability timing*, *false-positive/false-negative cost asymmetry by class*, *reversibility
window* (escalation is "structurally too slow" when queue wait exceeds it), and a layer-robustness
hierarchy with the rule **"host each constraint at the lowest layer compatible with its class"** and
**"the strongest applicable point is preferred."** It also has an evaluation Paper 4 will be measured
against: 50-seed synthetic procurement benchmark, four baselines, an audit checker, noise sweeps.
→ *Paper 4 cannot claim placement criteria are absent from the literature.* The defensible line: SARC's
location space is four sites **inside one agent's execution loop**, its criteria are predicate-decidability
driven, and it is silent on coverage across many applications, control ownership, platform-wide vs.
application-local, and design-time placement. Paper 4 generalises the move from the agent loop to the
enterprise estate and supplies the criteria that only appear at that scale.

**2. The "insufficient context at the strong layers" argument is already published.** Bensalem et al.
(2605.18672) argue *categorically* that single-layer enforcement is structurally insufficient because the
three constituents of safe operation "each depend on a strictly distinct set of information that becomes
available at different stages of execution." That is very close to the proposed proposition's clause
about "the system boundary at which sufficient decision context exists."
→ Cite as position-level support, then differentiate: they argue **why one layer cannot suffice** and
derive compositional probabilistic bounds; Paper 4 answers **which layer, for which obligation**, in a
system with owners and budgets.

**3. Coverage/bypass-resistance as a placement argument has been made empirically.** ActPlane
(2606.25189): "policy context lives within the agent closest to the task, while enforcement must happen
at the OS to cover all execution paths," because "tool-call guardrails miss system actions that bypass
the tool layer" — with 1.9–8.4% overhead measured. One sentence, one stack, empirically backed.
→ The *observation* is not Paper 4's. The generalisation into a named criterion inside a reusable method
still is.

**4. Multi-layer defence in depth for AI guardrails is settled (Swiss Cheese, ICSA 2025).** Paper 4 must
not argue for layering. It must argue about *allocation across* layers.

---

## 4. The reframing this audit recommends

The proposition as drafted is now partly pre-empted. A sharper one is available, and I think it is the
paper's best available thesis:

> **In enterprise AI architectures, semantic decision context and enforcement strength are inversely
> distributed across the stack.** The locations holding enough context to evaluate a governance
> obligation (the application, the agent's reasoning step, the prompt assembler) are the easiest to
> bypass and the most numerous; the locations with the strongest mediation and widest coverage (gateway,
> network boundary, OS, data plane) hold the least context. Control placement is the discipline of
> resolving that inversion per obligation — by choosing a location, by moving context to the strong
> location, or by splitting the control across both and accepting a stated residual.

This does four useful things: it names a genuine architectural tension rather than restating that
governance matters; it makes placement a *problem* with structure instead of a checklist; it explains why
AI control placement is not simply zero trust re-run (in classical ZTA the PEP has sufficient context —
identity, resource, action — which is precisely what fails for semantic AI obligations); and it generates
the criteria set rather than asserting it. Note that the three resolutions — relocate the control,
relocate the context, or split with residual — are the method's actual output, and none of the neighbours
produce that shape of answer.

Criteria should then be **derived from the inversion**, not listed. The drafted ten
(coverage, bypass resistance, semantic context, latency, consistency, independence, auditability, failure
containment, lifecycle timing, ownership) are plausible but currently asserted. Reviewers at an
architecture venue will ask where they came from. Two of them — decision latency and lifecycle timing —
are already SARC's under different names.

## 5. Revised novelty rating

**6.5–7.5/10**, down from the initial 7.5–8. SARC, the Three-Layer position paper and ActPlane each take a
bite out of the original framing; none of them takes the whole thing. The rating recovers to ~8 if the
paper (a) leads with the context/mediation inversion, (b) treats SARC as the direct antecedent to
generalise rather than a competitor to dodge, and (c) derives the criteria instead of listing them.

The evaluation plan without human participants still holds, and Cluster A gives a defensible requirement
corpus. Two additions worth making: **retrodiction** — show the method reproduces placements that are
already consensus (why does content filtering belong at the gateway and not the SDK?) — and
**discrimination** — show it rejects plausible-but-wrong placements, which is the harder and more
convincing test.

## 6. Open items before the abstract

1. Read SARC §4.3 (layer-robustness hierarchy) and Table 3 in full. Decide explicitly what Paper 4 adds
   beyond it, in one sentence, and make that sentence the paper's thesis test.
2. Verify the nine Cluster-B/C items not yet fetched directly.
3. Disambiguate "control placement" from the SDN/NFV usage in the title or first paragraph.
4. Choose a venue with a short cycle and set a literature freeze date; at 4–6 preprints/month the
   related-work section decays fast.
5. Check for overlap with Paper 2 (capability-based reference architecture, ICSA 2027) — the enterprise
   location space in Paper 4 will look a lot like Paper 2's capability model, and reviewers who see both
   should see complementarity, not salami-slicing.
