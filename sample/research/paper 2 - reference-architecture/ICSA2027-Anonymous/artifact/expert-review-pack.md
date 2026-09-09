# Expert Review Pack — reviewer-facing

> **DO NOT SEND until the consent/ethics pathway is resolved.** See
> `expert-evaluation-protocol.md`. Everything below is what a reviewer sees;
> nothing in this file may reveal the paper's claims, novelty argument, vendor
> results or stated limitations.
>
> **Figures to attach:** `media/figure1_capability_model.png` (Fig. 2),
> `media/figure2_reference_architecture.png` (Fig. 3),
> `media/figure3_interactions.png` (Fig. 4). Note the file numbering is offset
> by one from the figure numbering in the paper.

---

## Page 1 — Purpose and architecture context

**Expert Review: Capability-Based Reference Architecture for Enterprise AI
Platforms**

This review seeks independent practitioner feedback on a proposed
technology-neutral reference architecture for shared enterprise AI platforms.
The architecture organizes platform responsibilities into capability domains
intended to remain independent of particular model providers, orchestration
frameworks, retrieval technologies, or cloud platforms.

The review focuses on the proposed capability decomposition, domain boundaries,
architectural relationships, and applicability across enterprise AI platform
implementations. It is not an assessment of any particular vendor product.

**Capability-domain boundary.** A capability domain is a coherent set of
platform responsibilities that can be substituted, owned, and assessed
independently. Responsibilities remain together where they share substitution,
ownership, and assessment concerns, and separate where those concerns diverge.

*[Figure 2 — Enterprise AI Platform Capability Model]*

Ten capability domains, grouped into four concerns:

| Concern | Capability domains |
|:---|:---|
| Consumption | Developer Experience |
| Execution | AI Runtime, Model Services, Knowledge Services, Agent Services |
| Assurance | Governance, Security, Evaluation |
| Sustainment | Operations, Platform Management |

## Page 2 — Architecture being evaluated

*[Figure 3 — Capability-Based Reference Architecture]*

*[Figure 4 — Capability Interaction Model]*

| Capability domain | Purpose | Principal responsibilities |
|:------------------|:--------------------------------------------|:-------------------------------|
| Developer Experience | Makes shared platform capabilities consistently consumable by product teams. | SDKs, APIs, templates, local development, testing |
| AI Runtime | Coordinates execution of AI workloads, including context, orchestration, state, retries and approval steps. | Prompt execution, orchestration, context, execution state, approval steps |
| Model Services | Abstracts governed access to models across providers. | Registry, provider abstraction, routing, fallback, accounting |
| Knowledge Services | Provides governed retrieval over enterprise knowledge. | Ingestion, indexing, vector and graph retrieval, citation |
| Agent Services | Supports autonomous and semi-autonomous agent execution within defined enterprise controls. | Planning, tools, agent memory, reflection, collaboration |
| Governance | Defines and enforces AI policy, approvals, risk classification, audit and compliance. | Policy, approval, risk classification, audit, compliance |
| Security | Provides identity, authorization, secrets, data protection and AI-specific security controls. | Identity, authorization, secrets, data protection, tool permissions |
| Evaluation | Measures AI quality through offline and online assessment across the lifecycle. | Offline and online evaluation, groundedness, safety, outcomes |
| Operations | Provides AI-specific observability and operational management. | Tracing, logging, metrics, alerting, cost and capacity |
| Platform Management | Manages the AI platform itself as a product with its own lifecycle. | Tenancy, configuration, release, catalog, platform lifecycle |

## Page 3 — Independent review questions

Please complete this **independently**, without discussing it with other
reviewers. There are no expected or preferred answers. Critical feedback,
including disagreement with the proposed domains or their boundaries, is the
most useful outcome of this review.

### Background

| Reviewer background | Response |
|:--------------------------------------------------------------|:-------------------------------------------------|
| Years of technology experience | ____________ |
| Years of architecture / platform experience | ____________ |
| Years working with AI/ML platforms | ____________ |
| Current role category | ☐ Architect ☐ Engineering Leader ☐ AI/ML Platform Leader ☐ Other: ________ |
| Experience designing, building or operating enterprise AI platforms | ☐ Yes ☐ No |

### Assessment

**1 = Strongly disagree · 2 = Disagree · 3 = Neutral · 4 = Agree · 5 = Strongly agree**

Tick one box per row. If your editor does not support the checkboxes, type an X beside your choice.

| # | Statement | 1 | 2 | 3 | 4 | 5 |
|:---|:----------------------------------------------------------------|:-:|:-:|:-:|:-:|:-:|
| **Q1** | The ten capability domains collectively cover the major responsibilities expected of a shared enterprise AI platform. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q2** | Responsibilities are grouped into coherent capability domains. | ☐ | ☐ | ☐ | ☐ | ☐ |
|  | *Optional comment:* ______________________________________________ |  |  |  |  |  |
| **Q3** | Independent **substitutability** is a useful criterion for deciding capability boundaries. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q4** | Independent **ownership** is a useful criterion for deciding capability boundaries. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q5** | Independent **assessment** is a useful criterion for deciding capability boundaries. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q6** | Governance, Security and Evaluation are appropriately represented as assurance capabilities spanning AI execution. | ☐ | ☐ | ☐ | ☐ | ☐ |
|  | *Optional comment:* ______________________________________________ |  |  |  |  |  |
| **Q7** | Applying governance and policy controls on the request path is architecturally appropriate. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q8** | The proposed feedback relationships—Governance to Runtime, Evaluation to Developer Experience, and Operations to Model Services—are architecturally meaningful. | ☐ | ☐ | ☐ | ☐ | ☐ |
|  | *Optional comment:* ______________________________________________ |  |  |  |  |  |
| **Q9** | The architecture is sufficiently independent of specific vendors and technologies to be applicable across different enterprise AI platform implementations. | ☐ | ☐ | ☐ | ☐ | ☐ |
|  | *Optional comment:* ______________________________________________ |  |  |  |  |  |
| **Q10** | The architecture would be useful for designing, assessing, or evolving a shared enterprise AI platform. | ☐ | ☐ | ☐ | ☐ | ☐ |

### Open questions

**Q11.** Which capability-domain boundary, if any, would you change? Why?


ANSWERBOXHERE

**Q12.** Is an important enterprise AI platform capability missing? If yes, what?


ANSWERBOXHERE

**Q13.** Which architectural relationship or placement would you change?


ANSWERBOXHERE

**Q14.** What is the most significant weakness or limitation of the proposed architecture?


ANSWERBOXHERE

**Q15.** Are there specific responsibilities you would move between domains, or domains you would merge or split? Please explain.


ANSWERBOXHERE


---

## Withheld from reviewers — do not include

- Table 3 and the vendor comparison results
- The novelty argument and the EAIOF / IBM / Lu comparison
- Section 11 limitations and threats to validity
- Any statement of which boundaries the researchers are uncertain about
  (Governance/Security, Operations/Model Services, Runtime/Agent Services)
- Any indication of expected or hoped-for answers

Disclosing any of these primes the reviewer toward the researchers' own position and
destroys the independence the review exists to provide.

---

## Pending — consent statement (NOT in the reviewer build)

Held out of the pack until the consent/ethics pathway is resolved. If responses
are to be used as research evidence, this must appear on page 1 **before** the
pack is sent — consent cannot be obtained retrospectively.

> **Use of feedback.** Your responses may be analyzed in aggregate and used as
> part of the evaluation of this reference architecture in an academic
> publication. Your name and employer will not be identified in the publication.
> Participation is voluntary, and you may decline to answer any question or
> withdraw your response before analysis. By returning the completed review, you
> indicate that you agree to this use of your feedback.

## Interpretation caution — Q1

Q1 asks whether the ten domains "collectively cover the major responsibilities
expected" of the platform. Asking it is correct: the point is to let experts
test completeness. But agreement from two reviewers must not be reported as
evidence of exhaustive completeness — §10 E1 already concedes that requirements
coverage does not establish completeness of the requirement set, and expert
agreement does not change that.
