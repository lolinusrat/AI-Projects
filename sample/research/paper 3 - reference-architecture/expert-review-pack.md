# Expert Review Pack — reviewer-facing

> **RESEARCH HOLD.** This pack is prepared and held. No invitation is to be sent
> and no response collected until the human-research ethics determination
> recorded in `expert-evaluation-protocol.md` is closed. A determination obtained
> after collection cannot cover data already gathered.
>
> Everything below the rule is what a reviewer sees; nothing in this file may
> reveal the paper's claims, novelty argument, vendor results or stated
> limitations.
>
> **Figure numbering is pack-local.** The pack is self-contained, so its figures
> are numbered 1–3; the same diagrams are Figs. 2–4 in the manuscript. Files:
> `media/figure1_capability_model.png`, `media/figure2_reference_architecture.png`,
> `media/figure3_interactions.png`.

---

## Page 1 — Purpose and architecture context

> **CONFIDENTIAL — NOT FOR DISTRIBUTION.** This evaluation pack contains
> unpublished research prepared for a manuscript intended for publication.
> Please do not share, copy, circulate, or distribute the pack or its contents.

<!-- INTERNAL CONTROL. The RESEARCH HOLD paragraph below is addressed to the
     researcher, not to the reviewer. Delete that paragraph — and only that
     paragraph — at the point the ethics determination closes and the pack is
     sent. The CONFIDENTIAL notice above and the consent statement below stay in
     every distributed copy. -->

> **RESEARCH HOLD.** This pack is prepared and held. No invitation is to be sent
> and no response collected until the human-research ethics determination
> recorded in the study protocol is closed. A determination obtained after
> collection cannot cover data already gathered.

**Expert Review: Capability-Based Reference Architecture for Enterprise AI
Platforms**

This review seeks independent practitioner feedback on a proposed
technology-neutral reference architecture for shared enterprise AI platforms.
The architecture organizes shared platform responsibilities into capability
domains intended to remain stable as model providers, orchestration frameworks,
retrieval technologies and cloud platforms change.

**You are being asked to assess the architecture's capability coverage, domain
boundaries, relationships, technology independence and practical usefulness.
This is not an assessment of any vendor product.**

**Estimated time: 6–10 minutes** — six rating questions and two short open
questions.

**Use of your feedback.** Your responses may be analysed and used in an academic
publication evaluating this reference architecture. You will not be identified by
name or employer. Please do not include confidential or employer-sensitive
information. Participation is voluntary: you may skip any question, stop at any
point, or withdraw your response at any time before it is de-identified and
analysed, with no consequence. Returning the completed review indicates your
agreement to this use.

**Capability-domain boundary.** A capability domain groups responsibilities that
can be independently replaced, owned and assessed. Responsibilities remain
together where those concerns align and separate where they diverge.

*[Figure 1 — Enterprise AI Platform Capability Model]*

## Page 2 — Architecture being evaluated

Ten capability domains, grouped into four concerns:

| Concern | Capability domains |
|:---|:---|
| Platform Consumption | Developer Experience |
| Execution | AI Runtime, Model Services, Knowledge Services, Agent Services |
| Assurance | Governance, Security, Evaluation |
| Sustainment | Operations, Platform Management |

| Capability domain | What it provides |
|:------------------|:--------------------------------------------------------------|
| Developer Experience | SDKs, APIs, templates and local development/testing used by product teams to build on the platform |
| AI Runtime | Prompt execution, context assembly, orchestration, execution state, retries and human approval steps |
| Model Services | Provider-neutral model access: registry, routing, fallback, versioning, consumption accounting |
| Knowledge Services | Governed retrieval over enterprise knowledge: ingestion, indexing, vector and graph retrieval, citation |
| Agent Services | Planning, tool registry and permissions, agent memory, reflection, multi-agent collaboration |
| Governance | AI policy evaluation, approvals, risk classification, audit and compliance |
| Security | Identity, authorization, secrets, data classification and protection, tool permissions |
| Evaluation | Offline and online evaluation of groundedness, safety, quality, cost, latency and outcomes |
| Operations | AI-specific tracing, logging, metrics, alerting, cost and capacity monitoring |
| Platform Management | Tenancy, configuration, release management, service catalog and platform lifecycle |

*[Figure 2 — Capability-Based Reference Architecture]*

*[Figure 3 — Capability Interaction Model]*

## Page 3 — Independent review questions

Please complete this **independently**, without discussing it with other
reviewers. There are no expected or preferred answers. Critical feedback,
including disagreement with the proposed domains or their boundaries, is the
most useful outcome of this review.

### Background

**Architecture / platform experience:** __________ years

**Current role:** ☐ Architect  ☐ Engineering Leader  ☐ AI/ML Platform Leader  ☐ Other: __________

**Have you designed, built or operated an enterprise AI platform?** ☐ Yes  ☐ No

### Assessment

**1 = Strongly disagree · 2 = Disagree · 3 = Neutral · 4 = Agree · 5 = Strongly agree**

Tick one box per row. If your editor does not support the checkboxes, type an X beside your choice.

| # | Statement | 1 | 2 | 3 | 4 | 5 |
|:---|:----------------------------------------------------------------|:-:|:-:|:-:|:-:|:-:|
| **Q1** | **Completeness.** The ten capability domains collectively cover the major responsibilities expected of a shared enterprise AI platform. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q2** | **Boundary coherence.** Responsibilities are grouped into coherent domains with architecturally appropriate boundaries. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q3** | **Relationships.** The relationships between capability domains shown in Figures 2 and 3 are architecturally meaningful. | ☐ | ☐ | ☐ | ☐ | ☐ |
|  | *Optional comment:* ______________________________________________ |  |  |  |  |  |
| **Q4** | **Technology independence.** The capability domains are sufficiently independent of specific vendors, products and implementation technologies to remain useful as those technologies change. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q5** | **Assessment applicability.** I could use this reference architecture to **assess** an existing enterprise AI platform. | ☐ | ☐ | ☐ | ☐ | ☐ |
| **Q6** | **Design applicability.** I could use it to **design or evolve** an enterprise AI platform. | ☐ | ☐ | ☐ | ☐ | ☐ |

### Open questions

*These two are the most useful part of this review.*

**Q7.** Is any important enterprise AI platform capability missing? If none, write "None."


ANSWERBOXHERE

**Q8.** If you could make one architectural change, what would it be?


ANSWERBOXHERE

---

## Withheld from reviewers — do not include

- Table 3 and the vendor comparison results
- The novelty argument and the EAIOF / IBM / Lu comparison
- Section 11 limitations and threats to validity
- The technology-substitution result, which reports on the same architecture
- Any statement of which boundaries the authors are uncertain about
  (Governance/Security, Operations/Model Services, Runtime/Agent Services)
- Any indication of expected or hoped-for answers

Disclosing any of these primes the reviewer toward the authors' own position and
destroys the independence the review exists to provide.

## Consent statement — now on page 1 of the built pack

**No longer pending.** The consent statement is part of the reviewer-facing page
1 above, so it reaches the reviewer before any question. Consent cannot be
obtained retrospectively, which is why it sits there rather than here.

The authoritative wording is Appendix D §D.2 of
`research/evaluation_eithics approval/Appendix_D_Participant_Information_And_Consent.md`.
If the ethics determination requires different wording or a separate signed
form, change it there and re-sync page 1 above. The historical draft is kept
below for the record; it is **not** what the pack now carries.

> **Use of feedback.** Your responses may be analyzed in aggregate and used as
> part of the evaluation of this reference architecture in an academic
> publication. Your name and employer will not be identified in the publication.
> Participation is voluntary, and you may decline to answer any question, or
> withdraw your response at any time before it has been de-identified and
> incorporated into the analysis. By returning the completed review, you indicate
> that you agree to this use of your feedback.

## Interpretation caution — Q1

Q1 lets experts test completeness, which is why it is asked. But agreement from
a handful of reviewers must not be reported as evidence of exhaustive
completeness: §10 E1 already concedes that requirements coverage does not
establish completeness of the requirement set, and expert agreement does not
change that.
