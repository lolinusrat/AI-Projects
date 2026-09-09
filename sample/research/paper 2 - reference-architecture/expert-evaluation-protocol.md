# Expert Evaluation Protocol

Independent practitioner evaluation of the capability-based reference
architecture, for contribution **C3**.

> ## ⚠ DEFERRED — NOT PART OF THE ICSA 2027 SUBMISSION
>
> **Decision (2026-08-12).** This study is not run for ICSA 2027. That
> submission's evaluation remains analytical: requirements traceability,
> scenario-based demonstration, eight evaluation criteria and comparative
> commercial-platform coverage. Independent empirical validation stays framed
> as future work, which Sections 10 and 11.2 already state plainly.
>
> **Why.** IEEE Computer Society author guidance requires authors to indicate at
> submission whether approval was obtained from a relevant review board or
> equivalent local/regional review when an article reports research involving
> human subjects. ICSA publishes no track-specific exemption for expert
> surveys. Predefining Q1–Q9, collecting responses from identifiable
> professionals, computing medians and IQRs, coding themes and publishing the
> result is a structured human-participant evaluation, not informal feedback —
> so it is treated as in scope for planning purposes. Obtaining independent
> review would add cost and delay, and six friendly responses reported as high
> Likert scores would read as weak empirical validation rather than as
> strengthening the paper.
>
> **Informal feedback remains available and is unaffected.** Showing the
> architecture to experienced architects and asking whether a capability is
> missing or a boundary does not make sense is ordinary formative practice. If
> that surfaces a genuine architectural weakness, the architecture is revised on
> its merits. What must not happen is presenting those conversations as a
> human-participant study: no structured dataset, no statistics, no
> "participants", no reported responses as empirical results.
>
> **When this protocol becomes live.** Once the work is conducted through an
> institution with ethics review available, this becomes a multi-organization
> empirical validation of the capability model and its boundaries — a stronger
> follow-on paper. Everything below is preserved for that study. Until then, no
> invitation is sent and no response is collected; see
> [Ethics gate](#ethics-gate). A determination obtained after collection cannot
> retrospectively cover data already gathered.

## Why this exists

The evaluation currently rests on three forms of evidence — requirements
traceability, scenario demonstration and commercial-platform comparison — all
of which are assessed by the architecture's own author. Section 11.2 concedes
that "independent expert review is needed to assess whether the boundaries
generalize across organizations." This protocol specifies that review; it is
deferred, not performed — see the banner above.

The design target is 10–15 minutes to complete, so that experienced architects
actually finish it.

## Revision 2026-08-20 — design set to n = 3–5, instrument reduced

Supersedes the n≈2 revision below. Recruitment is now planned for **3–5
experienced practitioners, with a target of at least three completed
evaluations**, and the instrument has been cut to reduce participant burden
before any invitation is sent.

**Instrument as it now stands** (`expert-review-pack.md`): eight Likert items
Q1–Q8, two optional open questions Q9–Q10, optional comment fields after Q2 and
Q7. Estimated completion time 10–15 minutes.

**What changed and why:**

| Was | Now | Reason |
|:---|:---|:---|
| Q3, Q4, Q5 — substitutability, ownership, assessment as three separate items | single Q3 covering all three criteria | the three items measured one construct and cost three ratings to do it |
| Q6–Q10 | Q4–Q8, unchanged in substance | renumbering only |
| Q11–Q15, five open questions | Q9 (missing capability) and Q10 (most significant weakness / recommended change) | the five overlapped heavily; the two retained carry the substance |
| optional comments after Q2, Q6, Q8, Q9 | after Q2 and Q7 | burden |
| 15–20 minutes | 10–15 minutes | consequence of the above |

**No participant has seen either version**, so this is a pre-recruitment design
change, not a retrospective amendment. Nothing needs to be reconciled across
instrument versions.

**Consequence for analysis.** The pre-registered analysis below remains
superseded. At n = 3–5 the Likert items are structuring prompts, not a
measurement; medians, IQRs and distributions are not reportable as statistics.
The reporting discipline stated below still applies in full, and §11.2's
limitation about generalization across organizations survives any outcome.

## Revision 2026-08-16 — design changed to n≈2

*Superseded by the 2026-08-20 revision above; retained for the record.*

The available reviewer pool is now **two practitioners**, not the 6–10 this
protocol was written for. The reviewer-facing instrument has been rewritten
accordingly and lives in `expert-review-pack.md` (10 Likert items Q1–Q10, five
open questions Q11–Q15, with optional comments after Q2, Q6, Q8 and Q9). The
instrument described here no longer matches the file; see the revision above for
its current form.

**Consequences, which must be respected if any of this reaches the paper:**

- **The pre-registered analysis below does not apply.** Median, interquartile
  range and response distributions are meaningless at n=2, and reporting them
  would misrepresent two opinions as a measurement. If results are reported at
  all, the open questions (Q11–Q15) are the substance and the Likert items are
  structuring prompts, not data.
- **No generalization claim is available.** Two reviewers cannot support any
  statement about whether the boundaries generalize across organizations, which
  is the specific limitation §11.2 raises. That limitation survives regardless
  of the outcome.
- **The cost/benefit has inverted.** The ethics burden is unchanged at n=2 while
  the evidentiary payoff is small. Formative use — improving the architecture on
  the merits of what the reviewers say, and describing the result as a design
  decision rather than a finding — needs no approval and may serve the paper
  better. See the Deferred banner above.
- If results are reported, the framing is **exploratory independent expert
  review**, never "validation", and §11.2 must state that broader expert and
  enterprise evaluation remains necessary.

## Pre-registered analysis

Recorded **before** any response is seen, so that metrics are not selected
after the fact.

**Superseded at n≈2 — retained for the institutional study only.**

**Q1–Q10 (ordinal).** Report N, median and interquartile range per criterion.
Median and IQR are primary because Likert responses are ordinal. The count and
percentage selecting *Agree* or *Strongly agree* may be reported as secondary.
With N in single figures the IQR is coarse, so the **full distribution of
responses per criterion is reported as well**, not summary statistics alone.

**Q11–Q15 (open).** Simple thematic coding. Candidate codes, fixed in advance and
extensible if the data requires it:

- runtime/agent boundary
- governance/security boundary
- missing data capability
- platform-management scope
- cost ownership
- technology-neutrality concern

Recurring themes **and substantive disagreements** are both reported.
Disagreement about domain boundaries is evidence, not noise.

**Reporting discipline.** The claim supported is that independent practitioners
assessed the artifact on the ten stated criteria. Formulations such as "90%
validated the architecture" are not permissible: expert review provides
evidence about perceived completeness, clarity and applicability. It does not
establish that the architecture is correct. Unfavorable results are reported
with the same prominence as favorable ones.

**Threats to be stated in Section 11.2 when reporting.** Reviewers recruited
through the author's professional network are not an independent sample, and
social-desirability bias survives anonymous response collection. Small N limits
generalization. These bound the claim to "practitioners with the stated
backgrounds assessed the artifact as follows", not to a representative finding.

## Sampling

*Superseded at n≈2; the figures below apply to the institutional study.*
Target **8–10 invitations**, minimum **6 usable responses**. Quality over
volume: six experienced architects are worth more than twenty general software
engineers. Reviewers should not all come from one organization or one
professional circle, since the question at issue is whether the boundaries
generalize beyond a single practitioner's judgment.

## Ethics gate

Complete before any invitation is sent.

- [ ] Determine whether the author's circumstances require human-participant
      ethics review, an exemption, or a formal determination of
      non-applicability. Do not assume exemption.
- [ ] Check ICSA's stated expectations for studies involving human participants,
      including any disclosure required at submission.
- [ ] Confirm what must be told to participants before they respond: purpose,
      voluntariness, what is collected, how it is stored, how it is reported,
      and how to withdraw.
- [ ] Confirm the retention and anonymization plan for raw responses.

**Data minimization.** Names, employer names, email addresses and company
details are **not** collected in the research dataset. Contact details, if used
for distribution, are held separately from responses and are not linked to them.

## Double-anonymous review

The evaluation pack must not identify the author: no name, affiliation,
repository URL or product names traceable to the author's employer. Reviewers
will often know who sent it — that cannot be avoided and is not a submission
problem — but the pack and any supplementary archive must be clean.

---

# The evaluation pack

Three pages. Reviewers receive **only** what follows, plus Figure 2 (capability
model) and Figure 3 (reference architecture). They do **not** receive Section
10, Table 3, the discussion or the conclusion, all of which would tell them what
conclusions the author has already reached.

## Page 1 — Purpose and definitions

> **This evaluation concerns the proposed architecture rather than the quality
> of the accompanying research paper. There are no expected or preferred
> answers. Critical feedback, including disagreement with the proposed
> capability domains or their boundaries, is particularly valuable.**

This evaluation seeks independent practitioner feedback on a proposed
technology-neutral reference architecture for enterprise AI platforms. The
architecture organizes an enterprise AI platform around reusable capabilities
rather than specific technologies or vendor products.

A **capability domain** is a coherent set of platform responsibilities that can
be substituted, owned and assessed independently. Responsibilities remain
together where they share substitution, ownership and assessment concerns, and
separate where those concerns diverge.

| Concern | Capability domains |
|:---|:---|
| **Consumption** | Developer Experience |
| **Execution** | AI Runtime, Model Services, Knowledge Services, Agent Services |
| **Assurance** | Governance, Security, Evaluation |
| **Sustainment** | Operations, Platform Management |

*[Figure 2 — capability model]*

## Page 2 — Capability definitions and architecture

**Developer Experience** — SDKs, APIs, templates, development tooling,
documentation and testing utilities through which product teams consume
platform capabilities.

**AI Runtime** — Coordinates execution of AI workloads: prompt execution,
context assembly, workflow orchestration, execution state, agent and tool
invocation, retries and fallback, human approval steps.

**Model Services** — Provider-neutral model access, registry, routing,
versioning, fallback, rate limiting, consumption accounting, cost optimization.

**Knowledge Services** — Governed access to enterprise knowledge: document
processing, vector, graph and hybrid retrieval, metadata, citations, freshness,
versioning.

**Agent Services** — Planning, tool registry and permissions, agent registry,
agent memory, reflection, multi-agent collaboration, agent monitoring.

**Governance** — AI policy evaluation, model, prompt and agent approval, risk
classification, usage policy, audit, compliance.

**Security** — Identity, authorization, secrets management, data
classification, AI-specific protections, data-loss prevention, encryption, tool
permissions.

**Evaluation** — Offline and online evaluation of groundedness, faithfulness,
relevance, safety, cost, latency, business outcomes and regressions.

**Operations** — AI-specific tracing, logging, metrics, health monitoring,
alerting, cost and capacity monitoring, usage analytics, incident management.

**Platform Management** — Tenancy, environments, configuration, feature
management, releases, service catalog, platform documentation, metrics,
roadmap.

*[Figure 3 — capability-based reference architecture]*

## Page 3 — Questions

### Reviewer background

**Primary professional role** — ☐ Software Architect ☐ Enterprise Architect
☐ AI/ML Architect ☐ Solution Architect ☐ Platform/Cloud Architect
☐ Engineering Leader ☐ AI/ML Engineer ☐ Other: ____________

**Years of relevant professional experience** — ☐ 5–9 ☐ 10–14 ☐ 15–19 ☐ 20+

**Experience designing or reviewing AI/ML systems** — ☐ Limited ☐ Moderate
☐ Extensive

### Architecture assessment

1 = Strongly disagree · 2 = Disagree · 3 = Neither agree nor disagree ·
4 = Agree · 5 = Strongly agree

| ID | Statement | Rating |
|:---|:---|:---|
| Q1 | **Completeness.** The capability model covers the major capabilities required of an enterprise AI platform. | 1 2 3 4 5 |
| Q2 | **Boundary clarity.** The ten capability domains have sufficiently clear and distinct responsibilities. | 1 2 3 4 5 |
| Q3 | **Technology independence.** The architecture can remain applicable as models, providers, retrieval technologies and orchestration frameworks change. | 1 2 3 4 5 |
| Q4 | **Practical applicability.** The architecture could be used to guide the design or assessment of a real enterprise AI platform. | 1 2 3 4 5 |
| Q5 | **Governance and security.** Governance and security concerns are adequately represented as architectural capabilities. | 1 2 3 4 5 |
| Q6 | **Usefulness.** The capability model would be useful for activities such as architecture assessment, platform design, capability assessment or roadmap planning. | 1 2 3 4 5 |

### Open questions

**Q7 — Capability boundaries.** Is there any capability domain that you would
add, remove, split, merge or move? If so, which one and why?

**Q8 — Weaknesses.** What do you consider the most significant weakness,
ambiguity or omission in the proposed architecture?

**Q9 — Technology substitution** *(optional)*. Consider replacing a major
implementation technology — a model provider, a retrieval technology or an
agent framework. Would the proposed capability boundaries allow that technology
to be replaced without restructuring the overall architecture? Why or why not?

---

## Open questions for the author

1. **Schedule.** Collection realistically takes several weeks from invitation to
   usable responses, before analysis and writing. Confirm this fits the ICSA
   2027 deadline; if it does not, the review is better positioned as work in
   progress than rushed.
2. **Q2 is the one to watch.** Boundary clarity is where the internal analysis
   already found strain (runtime/agent, cost ownership, governance/security).
   A low or widely spread Q2 is a real finding and should be reported as such,
   not smoothed over.
3. **Instrument capture.** Decide the collection medium before sending. It must
   support anonymous response and must not itself collect identifying metadata
   such as email or IP by default.
