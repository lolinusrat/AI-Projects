# Novelty stress test — 2025–2026 neighbours

Verification status: **all seven works confirmed to exist** with the titles claimed. Six checked
directly against `arxiv.org/abs/<id>` (HTTP 200, exact title match); the ACM item verified via
Crossref. Assessments below are **based on abstracts, not full texts** — flagged per cell where
a full read would change confidence.

*Note on method: the arXiv API and Semantic Scholar both returned empty for these IDs from this
environment. Control queries with a known-good ID showed the arXiv API unreachable and Semantic
Scholar simply not yet indexing work this recent. Neither absence was evidence about the papers.
Direct page fetch was the reliable route.*

---

## 1. The seven neighbours

| # | Work | Type |
|---|---|---|
| N1 | **Authenticated Delegation and Authorized AI Agents** (arXiv 2501.09674) | Authorization protocol — OAuth 2.0 / OIDC extension with agent credentials |
| N2 | **Human-AI Governance (HAIG): A Trust-Utility Approach** (arXiv 2505.01651) | Governance framework — three levels, continua not categories |
| N3 | **HADA: Human-AI Agent Decision Alignment Architecture** (arXiv 2506.04253) | Reference architecture — role-specific stakeholder agents |
| N4 | **MI9: Integrated Runtime Governance for Agentic AI** (arXiv 2508.03858) | Runtime governance framework — six components |
| N5 | **Semantic Laundering in AI Agent Architectures** (arXiv 2601.08333) | Theoretical — architectural epistemology |
| N6 | **AI-Assisted Engineering Should Track Epistemic Status and Temporal Validity of Architectural Decisions** (arXiv 2601.21116) | Position paper — First Principles Framework |
| N7 | **Creating Characteristically Auditable Agentic AI Systems** (Phiri, Proc. Intelligent Robotics FAIR 2025) | Auditability characteristics |

---

## 2. The matrix

**●** first-class and explicit · **◐** partial or adjacent · **○** not addressed

| | Epistemic status | Evidence & time | Authority | Accountability | Containment | Reconstruction | Heterogeneous participants | Design-time architecture representation |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| **N1** Authenticated Delegation | ○ | ○ | **●** | ◐ | ◐ | ◐ | ◐ | ○ |
| **N2** HAIG | ○ | ○ | **●** | **●** | ○ | ○ | ◐ | ○ |
| **N3** HADA | ○ | ◐ | ◐ | ◐ | ○ | **●** | **●** | **●** |
| **N4** MI9 | ○ | ◐ | ◐ | ○ | **●** | ◐ | ◐ | ○ |
| **N5** Semantic Laundering | **●** | ◐ | ○ | ○ | **●** | ○ | ○ | ◐ |
| **N6** Epistemic status of decisions | **●** | **●** | ○ | ○ | ○ | ◐ | ○ | ◐ † |
| **N7** Auditable Agentic AI | ○ | ◐ | ◐ | ◐ | ◐ | **●** | ○ | ◐ |
| **Reasoning Viewpoint** | ● | ● | ● | ● | ● | ● | ● | ● |

† N6 is design-time, but about the *engineering process*, not the system's operational decision.

---

## 3. What this does to the claim

### The claim that survives

No neighbour brings the six concerns together as a **design-time, concern-specific architecture
viewpoint spanning human, AI, and deterministic participants**. Each covers two or three columns
strongly and leaves the rest untouched. Your reformulated claim holds as written.

### What must now be conceded

**Authority separated from accountability is no longer distinctive.** HAIG's three dimensions
are Decision Authority, Process Autonomy, and **Accountability Configuration** — it separates
exactly the two things the paper treats as one of its two key distinctions, and does so
explicitly. The viewpoint's version is still different in kind (an architectural representation
versus a governance configuration, positions on continua versus scoped grants with limits), but
**the distinction itself must be credited, not claimed.**

### The two most serious neighbours

**HADA (N3)** is the closest overall — the only neighbour scoring high on both heterogeneous
participants and design-time representation. It wraps LLM agents *and* legacy algorithms in
stakeholder agents, and supports auditing and contesting decisions with logging and versioning,
which is real decision lineage.

The distinction is the one already established for reference architectures in `novelty-matrix.md`
§Cluster D: HADA prescribes a structure to build — stakeholder agents, conversational APIs, a
deployment stack. The viewpoint describes a system decomposed however its designers chose. HADA
also carries no epistemic status for contributions, no scoped authority with stated limits, and
no containment boundary as an architectural element.

> ⚠️ **HADA's proof of concept is a production credit-scoring model, `getLoanDecision`, in five
> retail-bank scenarios.** The lending development case is the same domain. Coincidental, but a
> reviewer who knows HADA will notice, and it is better addressed in one clause than left for
> them to raise.

**Semantic Laundering (N5)** is not a competitor — it is the strongest *supporting* citation
found. It formalises exactly the failure the epistemic-status property exists to prevent:
propositions with weak warrant becoming admissible by crossing an architecturally trusted
interface, which it shows is architecturally determined rather than accidental. That is an
independent theoretical argument for why crossing a boundary must not silently upgrade a
contribution's status — which is precisely what R4 tests and what `epistemicStatus` records.

### The useful supporting pair

**N6** argues that epistemic status and temporal validity of architectural decisions need
explicit tracking, with evidence-decay detection. Its object is the *design process* — decisions
made by AI coding assistants — not the running system's decisions. Different object, same
underlying conviction, and worth citing for exactly that reason: two independent 2026 papers
arguing that epistemic status and temporal validity must be represented rather than assumed.

Together N5 and N6 convert R2 and the epistemic-status property from an authorial assertion into
a position with independent support.

---

## 4. Weight and venue

| | Weight as a competing citation |
|---|---|
| N3 HADA | **High** — reference architecture, overlapping domain, design-time |
| N2 HAIG | **High** on the authority/accountability point specifically |
| N1 Authenticated Delegation | Medium — well-known problem framing, but a protocol not an architecture description |
| N5, N6 | Medium, and **supporting rather than competing** |
| N4 MI9 | Lower — explicitly runtime, explicitly agentic-only |
| N7 Phiri | **Lower** — Proceedings of the Intelligent Robotics FAIR 2025 is a marginal venue for a software-architecture claim; acknowledge, do not treat as a primary threat |

All are arXiv preprints except N7. That matters for how they are cited and how much weight a
reviewer will give them — but not for whether they must be addressed.

---

## 5. Recommended handling

**Reference budget.** IEEE Software allows 15 and the paper is at 15. If the venue changes — as
the length now suggests it must — this constraint disappears. At a research venue, add N3, N2,
N5 and N6 as a group; N3 and N2 are the ones that must be cited whatever the venue.

**One paragraph, not a section.** The related-work section already has the right shape. The
addition belongs alongside the responsible-AI patterns paragraph, worded roughly as:

> Recent work addresses parts of this concern directly. Authorization frameworks give agents
> scoped, auditable delegated permissions [N1]; governance frameworks model decision authority
> and accountability configuration as distinct, continuous dimensions [N2]; reference
> architectures align heterogeneous agents and legacy algorithms to organisational objectives
> with decision lineage and contestability [N3]; and runtime frameworks monitor authorization
> and constrain agent behaviour in operation [N4]. Recent theoretical work also argues that
> crossing an architecturally trusted interface does not confer epistemic warrant [N5], and that
> the epistemic status and temporal validity of decisions require explicit representation [N6].
> These establish that authority, accountability, provenance and epistemic validity each need
> deliberate treatment. They address them as separate authorization, governance, runtime, or
> agent-design concerns; what remains is their combination as one design-time architectural
> representation across human, AI, and deterministic participants.

**Do not overclaim after this.** The honest form of the contribution is now *integration into a
single concern-specific viewpoint*, not the identification of any individual concern.

---

## 6. Open — needs full-text reading

The matrix rests on abstracts. Three cells would move with a full read:

- **HADA's audit and ethics stakeholder agents** — if they encode scoped authority with limits, its R3 cell rises from ◐ to ●.
- ~~MI9's sixth component~~ — **resolved**: it is *graduated containment strategies*, operating "transparently across heterogeneous agent architectures". Containment raised to ● and heterogeneity to ◐. MI9 is the only neighbour with containment as a named first-class mechanism — but it is runtime enforcement, not a design-time representation, so the distinction holds on the design-time column alone.
- **N7 Phiri** — ACM returns 403 to automated fetch; still assessed from title and venue only. **Obtain the abstract before characterising it in print.**
