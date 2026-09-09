# Novelty / Related-Work Matrix — Reasoning Viewpoint

Working document for Step 1 (novelty). Purpose: fix the exact claim boundary of the
**Reasoning Viewpoint** before any prose is written, so that every novelty sentence in the
revised paper survives a reviewer asking *"What about X?"*

Status: all references below verified against Crossref / dblp (title, venue, volume, pages,
year, DOI). Nothing here is unverified.

**Step 1 is frozen** as of 12 Aug 2026 — the new related-work paragraph, the replaced novelty
claim, the rewritten closing section, the viewpoint/view terminology, and the 15-reference
budget in §5 are all in the built `.docx`/`.pdf`. Body is 4,189 words against the 4,200 limit.

Novelty is addressed at the *positioning* level only. It has not been demonstrated empirically,
and the paper no longer claims otherwise: the closing says "What remains is empirical
evaluation" and makes no claim that such evaluation has begun.

This document remains the reviewer-defense reference: §3 is the spine of the response letter,
and the reserve references in §4 are the ones to reach for there.

---

## 1. The discriminating dimensions

Seven dimensions, derived from what the paper already claims a reasoning viewpoint must
represent. These are the columns of the matrix. **D7 is the load-bearing one** — most
adjacent work is a runtime record, a process, or a documentation artifact, not a design-time
architecture description.

| # | Dimension | Question it answers |
|---|---|---|
| **E** | Epistemic status | Is this contribution an assertion, a retrieved fact, an inference, an estimate under uncertainty, or a binding constraint — stated *at the interface*? |
| **V** | Evidence and recency | What evidence did this conclusion rest on, and as at when? Can that be reconstructed later? |
| **A** | Authority | Who may influence what, who may override whom, and where does each participant's authority stop — as a *directional relation*? |
| **J** | Justification / accountability | Is there a standing obligation to account for the outcome, and can it be discharged? |
| **C** | Containment | Which boundary stops a degraded inference from reaching a system of record — named as such in the architecture? |
| **H** | Heterogeneous participants | Are models, deterministic policy engines, and *accountable humans* all first-class architectural elements, without forcing them into one abstraction? |
| **D** | Design-time architecture description | Is this a representation an architect writes and a reviewer challenges *before* the system runs, as opposed to a record it emits, a process it follows, or a document about it? |

Legend: **●** first-class and explicit · **◐** partial, implicit, or adjacent · **○** not addressed / out of scope
(*"Out of scope" is not a criticism — several of these deliberately scope elsewhere, and the
revised text must say so.*)

---

## 2. The matrix

### Cluster A — Execution and composition structure *(currently cited)*

| Work | E | V | A | J | C | H | D |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| SOA — Erl [2] | ○ | ○ | ○ | ○ | ◐ | ○ | ● |
| EDA / EIP — Hohpe & Woolf [3] | ○ | ◐ | ○ | ◐ | ◐ | ○ | ● |
| Microservices — Newman [4] | ○ | ○ | ◐ | ○ | ◐ | ○ | ● |
| Multi-agent systems — Wooldridge [5] | ◐ | ◐ | ◐ | ◐ | ○ | ◐ | ◐ |
| Agent pattern catalogue — Liu et al. [9] | ○ | ◐ | ◐ | ◐ | ◐ | ◐ | ● |

**Solves:** execution structure, ownership and change boundaries, interaction protocols,
composition of models/tools/actions. **Leaves open:** every column left of D.

### Cluster B — Model lifecycle and artifact documentation *(partly cited)*

| Work | E | V | A | J | C | H | D |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| SE4ML / MLOps — Amershi [6], Kreuzberger [7] | ○ | ◐ | ○ | ◐ | ○ | ○ | ◐ |
| Model cards — Mitchell et al. [8] | ◐ | ◐ | ○ | ◐ | ○ | ○ | ○ |
| FactSheets — Arnold et al. **(new)** | ◐ | ◐ | ○ | ◐ | ○ | ○ | ◐ |
| Use case cards — Hupont et al. **(new)** | ◐ | ◐ | ○ | ◐ | ○ | ◐ | ◐ |

**Solves:** lifecycle discipline for an individual model; documentation that has already moved
*beyond* the model to the service (FactSheets) and to the use case in AI Act terms (use case
cards). **Leaves open:** authority relations among participants; per-decision epistemic status.

> This is where the "system cards" objection lands. Note that *"system card"* is largely
> industry practice (Meta, OpenAI, Red Hat) with no strong peer-reviewed anchor. Cite the
> peer-reviewed instances of the same idea — FactSheets and use case cards — and refer to
> system cards in-text as practice, not as a numbered reference.

### Cluster C — Decision provenance, reviewability, accountability **(new — the main gap)**

| Work | E | V | A | J | C | H | D |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Decision provenance — Singh, Cobbe & Norval **(new)** | ◐ | ● | ◐ | ● | ◐ | ◐ | ◐ |
| Reviewable ADM — Cobbe, Lee & Singh **(new)** | ◐ | ● | ◐ | ● | ○ | ● | ◐ |
| Internal algorithmic auditing — Raji et al. *(reserve)* | ○ | ◐ | ○ | ● | ○ | ◐ | ○ |
| Algorithmic accountability SLR — Wieringa *(reserve)* | ○ | ◐ | ◐ | ● | ○ | ◐ | ○ |

**Solves — say this explicitly:** that provenance and accountability are *system-level,
socio-technical* concerns, not model-level ones; that data flow can be harnessed to make
decisions traceable; that reviewability can be structured across the whole decision process,
before, during, and after the decision, drawing on administrative law.

**Leaves open (the precise wedge):** these are organized around *producing an account of what
happened*, for review after the fact. The reasoning viewpoint is organized around *constraining
what may happen*: a design-time statement of which participant may contribute which epistemic
kind, under whose authority, and through which containment boundary. Provenance records the
flow; it does not state the permission.

### Cluster D — Responsible-AI architectural patterns and reference architectures **(new — the sharpest threat)**

| Work | E | V | A | J | C | H | D |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| RAI Pattern Catalogue — Lu et al., CSUR 2024 **(new)** | ○ | ◐ | ◐ | ◐ | ◐ | ◐ | ● |
| FM-based reference architecture — Lu et al., **IEEE Software 2024** **(new)** | ○ | ◐ | ◐ | ◐ | ● | ◐ | ● |
| Responsible-AI-by-Design — Lu et al., IEEE Software 2023 *(reserve)* | ○ | ◐ | ◐ | ◐ | ◐ | ◐ | ● |
| FM-based systems taxonomy — Lu et al., CAIN 2024 [10] | ○ | ◐ | ○ | ○ | ◐ | ◐ | ● |

**Why this cluster is the real risk:** it is design-time (D ●), it is architectural, it is
responsible-AI framed, and one of it is *in IEEE Software*. An editor who read "lacks novelty"
was plausibly holding this cluster in mind. It must be cited and distinguished, not omitted.

**The distinction that holds:** a *pattern catalogue* supplies reusable solutions to recurring
problems; a *reference architecture* prescribes a component and layer decomposition (system /
operation / supply chain). Both tell you **what to build**. A *viewpoint* fixes the concerns,
elements, and relations that any conforming description of a *given* system must represent —
it tells you **what must be described and reviewed**, whatever you built. Patterns are selected;
viewpoints are conformed to. Neither of these works defines a relation type for epistemic
status or for directional authority among heterogeneous participants, and in both the
accountable human is a component-level concern rather than a first-class architectural element.

### Cluster E — Human oversight, authority, accountability **(new)**

| Work | E | V | A | J | C | H | D |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Effective human oversight — Sterz et al. **(new)** | ○ | ○ | ● | ◐ | ◐ | ● | ○ |
| HCAI governance — Shneiderman *(reserve)* | ○ | ○ | ◐ | ◐ | ○ | ◐ | ○ |

**Solves:** the conditions under which human oversight is actually *effective* — the overseer
needs causal power, sufficient epistemic access to the situation, and the right intent. This is
exactly the substance behind the paper's "model the human as a participant, not a screen."

**Leaves open:** it states what effective oversight *requires*; it does not give architects a
way to *represent* those requirements so that a reviewer can see, at design time, whether the
credit officer actually holds the authority and the evidence the design assumes.
**Use this one supportively, not adversarially** — it supplies the normative requirement the
viewpoint is designed to make visible.

### Cluster F — Assurance cases and argument structure *(reserve — not on your list, but a live threat)*

| Work | E | V | A | J | C | H | D |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| ML assurance argument patterns — Picardi et al. *(reserve)* | ◐ | ● | ○ | ● | ◐ | ○ | ◐ |

**Why it matters:** an SE or architecture reviewer knows GSN. Claims, evidence, argument, and
justification are *literally* the elements of an assurance case, and it is a design-time
artifact. This is the strongest objection nobody has raised yet.

**Answer:** an assurance case argues, from outside the system, that a stated claim (typically
safety) holds, and it is written once per system or release. The reasoning viewpoint describes,
from inside the architecture, the standing structure through which every operational decision is
reached — which participant may contribute what, under whose authority, contained by what. An
assurance case could *consume* a reasoning view as evidence; it does not replace it, and it
carries no representation of authority relations between participants.

### Cluster G — Architecture description framework *(the frame, not a competitor)*

| Work | Role |
|---|---|
| ISO/IEC/IEEE 42010:2022 **(new)** | Defines *architecture viewpoint* (conventions for constructing and interpreting views that frame specific concerns) vs *view* (a conforming representation of one system). Explicitly anticipates new viewpoints being defined for new stakeholder concerns. |
| Software Architecture in Practice — Bass et al. [12] | The practitioner framing of multiple views. |

**Strategic value:** 42010 makes the contribution a *recognized type* of architectural
contribution rather than a vague proposal. The claim becomes: *distributed reasoning is a
stakeholder concern not framed by any established viewpoint; here is a viewpoint that frames
it.* That is a well-formed, reviewable claim.

---

## 3. "What about X?" — rebuttal table

Keep this as the spine of the response-to-reviewers letter. One sentence each.

| Objection | Answer |
|---|---|
| "Decision provenance already does this." | Provenance records how information and decisions *did* flow; the viewpoint states, before execution, what each participant is *permitted* to contribute and under whose authority. Records versus permissions. |
| "Reviewable ADM already covers the socio-technical decision process." | Reviewability structures the account rendered to an external reviewer across the decision lifecycle; the viewpoint is an internal architecture description that a design review challenges. Complementary: a reasoning view makes a system more reviewable. |
| "System cards / FactSheets already document beyond the model." | Those document *an artifact* — a service, a model, a use case — at a point in time. The viewpoint represents *relations between participants*: authority, epistemic dependency, containment. Documentation of parts is not a description of structure. |
| "The Responsible AI Pattern Catalogue already has these patterns." | A catalogue offers solutions to pick from; a viewpoint fixes what must be represented regardless of which solutions were picked. Neither authority-as-a-directed-relation nor epistemic status appears as a first-class element there. |
| "Lu et al.'s FM reference architecture (IEEE Software 2024) already prescribes this." | A reference architecture prescribes a decomposition into layers and components. It answers "what should I build"; the viewpoint answers "what must my description of *this* system show about how it reasons." Its guardrails are the closest overlap — on containment (C) — and the revised text should credit that directly. |
| "Multi-agent systems already model authority and commitment." | MAS assumes a broadly uniform agent abstraction; the lending chain contains a policy engine with binding authority and no intentional state, a statistical model with neither, and a human with delegated legal accountability. |
| "Assurance cases / GSN already structure claims, evidence, and justification." | An assurance case argues one claim about the system from outside, per release; the viewpoint describes the standing internal structure through which each decision is reached. The former can consume the latter. |
| "Human oversight research already covers authority." | It establishes what effective oversight *requires* of the human; it does not give architects a representation in which those requirements can be checked at design time. Cite it as the requirement the viewpoint serves. |
| "This is governance, not architecture." | Authority, evidence dependency, and containment constrain which participants may influence which outcomes and what may cross between them. Constraints on structure are architecture, by the standard definition. |
| "This is just a new name for existing views." | 42010 defines the mechanism precisely so that new concerns can be framed by new viewpoints. The test is whether the concern is real and unframed — which is what the evaluation in Step 2 has to establish. |

---

## 4. Verified references (IEEE Software style, ready to paste)

New, all verified:

- J. Singh, J. Cobbe, and C. Norval, "Decision Provenance: Harnessing Data Flow for Accountable Systems," *IEEE Access*, vol. 7, 2019, pp. 6562–6574, doi: 10.1109/ACCESS.2018.2887201.
- J. Cobbe, M. S. A. Lee, and J. Singh, "Reviewable Automated Decision-Making: A Framework for Accountable Algorithmic Systems," *Proc. 2021 ACM Conf. Fairness, Accountability, and Transparency (FAccT)*, 2021, pp. 598–609, doi: 10.1145/3442188.3445921.
- Q. Lu et al., "Toward Responsible AI in the Era of Generative AI: A Reference Architecture for Designing Foundation Model-Based Systems," *IEEE Software*, vol. 41, no. 6, 2024, pp. 91–100, doi: 10.1109/MS.2024.3406333.
- Q. Lu et al., "Responsible AI Pattern Catalogue: A Collection of Best Practices for AI Governance and Engineering," *ACM Computing Surveys*, vol. 56, no. 7, 2024, art. 173, doi: 10.1145/3626234.
- I. Hupont, D. Fernández-Llorca, S. Baldassarri, and E. Gómez, "Use Case Cards: A Use Case Reporting Framework Inspired by the European AI Act," *Ethics and Information Technology*, vol. 26, no. 2, 2024, art. 19, doi: 10.1007/s10676-024-09757-7.
- S. Sterz et al., "On the Quest for Effectiveness in Human Oversight: Interdisciplinary Perspectives," *Proc. 2024 ACM Conf. Fairness, Accountability, and Transparency (FAccT)*, 2024, pp. 2495–2507, doi: 10.1145/3630106.3659051.
- *Software, Systems and Enterprise — Architecture Description*, ISO/IEC/IEEE 42010:2022, 2022.

Reserve — for the response letter, where no reference limit applies:

- M. Arnold et al., "FactSheets: Increasing Trust in AI Services through Supplier's Declarations of Conformity," *IBM J. Research and Development*, vol. 63, no. 4/5, 2019, pp. 6:1–6:13, doi: 10.1147/JRD.2019.2942288.
- I. D. Raji et al., "Closing the AI Accountability Gap: Defining an End-to-End Framework for Internal Algorithmic Auditing," *Proc. 2020 Conf. Fairness, Accountability, and Transparency (FAT\*)*, 2020, pp. 33–44, doi: 10.1145/3351095.3372873.
- M. Wieringa, "What to Account for When Accounting for Algorithms: A Systematic Literature Review on Algorithmic Accountability," *Proc. 2020 Conf. Fairness, Accountability, and Transparency (FAT\*)*, 2020, pp. 1–18, doi: 10.1145/3351095.3372833.
- B. Shneiderman, "Bridging the Gap Between Ethics and Practice: Guidelines for Reliable, Safe, and Trustworthy Human-Centered AI Systems," *ACM Trans. Interactive Intelligent Systems*, vol. 10, no. 4, 2020, art. 26, doi: 10.1145/3419764.
- Q. Lu, L. Zhu, X. Xu, and J. Whittle, "Responsible-AI-by-Design: A Pattern Collection for Designing Responsible Artificial Intelligence Systems," *IEEE Software*, vol. 40, no. 3, 2023, pp. 63–71, doi: 10.1109/MS.2022.3233582.
- C. Picardi, C. Paterson, R. D. Hawkins, R. Calinescu, and I. Habli, "Assurance Argument Patterns and Processes for Machine Learning in Safety-Related Systems," *Proc. Workshop Artificial Intelligence Safety (SafeAI)*, CEUR-WS vol. 2560, 2020, pp. 23–30.

---

## 5. Reference budget

**IEEE Software allows 15 references, not 12.** The build script's cap of 12 is wrong —
current guidelines state "a maximum of 15 references," and biographies are excluded from the
word count. That gives three free slots before any consolidation.

Seven adds against three free slots means four drops. Proposed:

| Action | Ref | Rationale |
|---|---|---|
| Drop | [6] Amershi, SE4ML | Cited jointly with [7]; [7] Kreuzberger covers overview, definition, *and* architecture. Collapse the pair. |
| Drop | [10] Lu et al., CAIN taxonomy | Superseded for our purposes by the same group's IEEE Software 2024 reference architecture, which is both closer and a stronger citation. |
| Drop | [11] Gorton et al. | Weakest load-bearing citation; "state of practice and challenges" is doing general scene-setting the new clusters now do better. |
| Drop | [12] Bass et al. | Its one job — grounding multiple views — is done more precisely by ISO/IEC/IEEE 42010, which also grounds the viewpoint/view distinction the paper now depends on. |

Result: 8 retained + 7 added = **15 exactly**. Retained: [1] AI Act, [2] Erl, [3] Hohpe &
Woolf, [4] Newman, [5] Wooldridge, [7] Kreuzberger, [8] Mitchell, [9] Liu.

If a slot is wanted back, dropping Sterz is the least damaging — human authority can then be
carried by Cobbe et al., which is already socio-technical. Do not drop Singh, Cobbe, or the two
Lu papers; those four are the ones that answer "lacks novelty."

---

## 6. Terminology change — exact edit sites

Rule: **Reasoning Viewpoint** = the proposed abstraction (concerns, elements, relations).
**Lending Reasoning View** = the page-5 instance conforming to it.

| Where | Current | Becomes |
|---|---|---|
| "Three Signs" §, blast-radius para | "points to a missing architectural view" | "points to a concern no existing viewpoint frames" |
| "What Architects Can Do Now", final para | "maintaining a reasoning view alongside the system's existing architectural views" | "defining a reasoning **viewpoint** and maintaining the corresponding view alongside the system's existing views" |
| Same para | "the accompanying reasoning view shows the whole thing for the lending system" | "the accompanying **lending reasoning view** shows the whole thing" |
| Sidebar head | "A REASONING VIEW, IN ONE PAGE" | "THE LENDING REASONING VIEW, IN ONE PAGE" |
| Sidebar first line | "a reasoning view can be as concise as this" | "a view conforming to the reasoning **viewpoint** can be as concise as this" |
| "The Open Question" | "how reasoning views relate to existing architectural views" | "how the reasoning **viewpoint** relates to established viewpoints" |

Also add one sentence, on first use, defining the distinction with the 42010 citation — without
it the terminology change reads as relabelling rather than as rigour.

---

## 7. Source of truth (resolved)

The `.src.md` recovered from Trash was the **6 August draft**, four days and 127 Word revisions
behind the submitted `.docx`. It predated the whole hedging pass, the addition of the decision
service as a participant, the "styles" → "approaches" rename, the Acknowledgment section, and
the DOIs on the references. It has been preserved as `...IEEE-Software.src.v1-aug06.md`.

`...IEEE-Software.src.md` has been **rebuilt from the submitted `.docx`** and verified: a
rebuild through `build_ieee_software.py` produces 94 paragraphs whose normalized text is
character-identical to the submitted document, in the same 5 pages, with the figure, Table 1,
both sidebars, the callout, and the reference list rendering the same.

Remaining cosmetic deltas versus the submitted PDF, all Word autoformat artifacts, none
affecting content:

- DOIs and the `[12]` citation render as blue hyperlinks in the submitted PDF, plain text in the rebuild.
- One paragraph following the bullet list takes a first-line indent in the submitted version and not in the rebuild.
- The rebuild sets roughly three lines tighter across pages 4–5; page count is unchanged.

`build_ieee_software.py` was also brought back in sync: the `REFS` list was missing the DOIs
and carried stale wording for reference 1, and the 12-reference cap in the docstring was wrong.
