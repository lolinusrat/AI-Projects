# Expert Evaluation Protocol

Independent practitioner evaluation of the capability-based reference
architecture, for contribution **C3**.

The reviewer-facing instrument is `expert-review-pack.md`. This file holds only
what a reviewer must not see: the design, the ethics gate, and the rules for
reporting whatever comes back.

> ## ⚠ RESEARCH HOLD — no invitation sent, no response collected
>
> The pack is prepared and held. No invitation is to be sent and no response
> collected until the human-research ethics determination in the
> [Ethics gate](#ethics-gate) below is closed. **A determination obtained after
> collection cannot cover data already gathered** — this is why the hold is on
> the pack rather than on the analysis.
>
> The pack is also confidential: it contains unpublished research prepared for a
> manuscript intended for publication, and carries a non-distribution notice on
> its first page.
>
> This study is not part of the current submission, whose evaluation is
> analytical and documentary: requirements traceability, scenario demonstration,
> eight evaluation criteria, comparative commercial-platform coverage,
> six-source documentary triangulation, and the technology-substitution test in
> `technology-substitution-results.md`. Independent expert evaluation remains
> future work, which §§10 and 11.2 state plainly.
>
> **Informal feedback is unaffected.** Showing the architecture to experienced
> architects and asking whether a capability is missing is ordinary formative
> practice; if it surfaces a real weakness, the architecture is revised on the
> merits. What must not happen is presenting those conversations as a
> human-participant study — no structured dataset, no statistics, no
> "participants", no responses reported as empirical results.

## What this study would establish, and what it would not

§11.2 concedes that whether the boundaries generalize across organizations "is
not established here; that would require independent expert review". This
protocol specifies that review.

It would provide evidence about **perceived** completeness, coherence and
applicability. It would not establish that the architecture is correct.
Formulations such as "90% validated the architecture" are not permissible.

## Design

| | |
|:---|:---|
| Reviewers | 3–5 experienced practitioners, minimum 3 usable responses |
| Instrument | 5 Likert items, 2 open questions (`expert-review-pack.md`) |
| Time | 5–8 minutes |
| Constructs | completeness · architectural coherence · practical applicability |

Reviewers should not all come from one organization or one professional circle,
since the question at issue is precisely whether the boundaries generalize
beyond a single practitioner's judgment.

**Why the instrument is this short.** Each earlier version measured one
construct with several items and cost several ratings to do it. The instrument
is now one item per construct, plus a second applicability item separating
*assessing* an existing platform from *designing* one, because those are
different uses and an architect may accept one and not the other. Technology
independence was dropped as a rating: it now has direct evidence in
`technology-substitution-results.md`, and asking experts to intuit what was
measured would weaken rather than corroborate it.

No participant has seen any version, so instrument changes are pre-recruitment
design decisions, not retrospective amendments.

## Analysis

**At n = 3–5 the Likert items are structuring prompts, not a measurement.**
Medians, IQRs and distributions are not reportable as statistics. Report N and
the full set of responses; the open questions carry the substance.

**Open questions.** Simple thematic coding. Candidate codes, fixed in advance
and extensible if the data requires it: runtime/agent boundary,
governance/security boundary, missing data capability, platform-management
scope, cost ownership, technology-neutrality concern.

Recurring themes **and substantive disagreements** are both reported.
Disagreement about domain boundaries is evidence, not noise. Unfavorable results
are reported with the same prominence as favorable ones.

**Q2 is the one to watch.** Boundary coherence is where the internal analysis
already found strain — runtime/agent, cost ownership, governance/security. A low
or widely spread Q2 is a real finding and must not be smoothed over.

**Threats to state in §11.2 when reporting.** Reviewers recruited through the
author's professional network are not an independent sample, and
social-desirability bias survives anonymous collection. Small N limits
generalization. These bound the claim to "practitioners with the stated
backgrounds assessed the artifact as follows", not to a representative finding.
The framing is **exploratory independent expert review**, never "validation".

## Ethics gate

Complete before any invitation is sent. None of this is currently being worked.

- [ ] Determine whether the author's circumstances require human-participant
      ethics review, an exemption, or a formal determination of
      non-applicability. Do not assume exemption.
- [ ] Check the target venue's stated expectations for studies involving human
      participants, including any disclosure required at submission.
- [ ] Confirm what must be told to participants before they respond: purpose,
      voluntariness, what is collected, how it is stored, how it is reported,
      and how to withdraw. The consent text is in `expert-review-pack.md` and
      must appear on page 1 — consent cannot be obtained retrospectively.
- [ ] Confirm the retention and anonymization plan for raw responses.
- [ ] Choose the collection medium. It must support anonymous response and must
      not collect identifying metadata such as email or IP by default.

**Data minimization.** Names, employer names, email addresses and company
details are **not** collected in the research dataset. Contact details, if used
for distribution, are held separately from responses and never linked to them.

**Double-anonymous review.** The pack must not identify the author: no name,
affiliation, repository URL or product names traceable to an employer.
Reviewers will often know who sent it — unavoidable, and not a submission
problem — but the pack and any supplementary archive must be clean.

## Schedule note

Collection realistically takes several weeks from invitation to usable
responses, before analysis and writing. If that does not fit the submission
deadline, the review is better positioned as future work than rushed.
