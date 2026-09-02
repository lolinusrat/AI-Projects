# Reviewer #2 risk assessment — Paper 4

**Version assessed:** `From-Obligation-to-Enforcement-Point-ANON.docx`, 10 pages, built 31 Aug 2026.
**Question:** if a hostile ICSA reviewer wanted to reject this paper, what are the strongest arguments
available, and which are still fixable without collecting new data?

Companion to `novelty-audit.md`, which fixes the claim boundary. This document assumes the claims are
settled and asks only what could still sink the submission.

---

## The arguments, ranked by how likely they are to cause rejection

### R1. "The empirical contribution is one person's judgement, end to end" — OPEN, NOT FIXABLE

**How a reviewer puts it.** Every layer of evidence traces to a single rater. The author classified the
development corpus; wrote both the prediction *and* the "independent architecture answer" in the held-out
study; and selected, read and coded every retrodiction case. Three studies, one judgement function. The
replication package makes those judgements inspectable, not correct.

**What the paper already does.** It never claims validation, only corroboration. The limitation is stated
in each study's own subsection rather than deferred to §10. Both prediction errors are reported and
analysed without rescue. One available gap finding was declined because the method did not dispute the
design. The interpretation rule was pre-registered, and §8.5 now states what result would have counted
against the method.

**Residual risk.** High and irreducible. A reviewer who holds that an ICSA research paper must carry
validated empirical claims will reject on this alone. A reviewer who reads it as a method paper with
corroborating evidence will not.

**Fixable without new data?** No. Only a second coder closes it, and that decision has been made.
This is a priced risk, not an oversight.

### R2. "Nothing here could have failed" — CLOSED

**How a reviewer puts it.** Proposition 1 is a tendency; the location model is constructed; the
transformation function was derived from the development corpus and adjudicated on the held-out set by
its own author. What result would have counted against the method?

**Status.** Closed 31 Aug 2026. §8.5 now states the pre-registered failure conditions in the decision
rule's own terms — four or more prediction errors, or errors concentrated in a single deficit cause,
would have softened the central claim; a study dominated by argued gaps would have made it normative
rather than predictive — and records that the two errors fall in different deficit causes (P17: no
predicted deficit; P19: temporal), so neither condition was triggered.

**Note for the rebuttal.** The rule's fourth row fires on "D3 ≥ 4, *or* D3 concentrated in one deficit
cause". §8.5 also says the two errors "share a single cause". Those are different senses of *cause* —
the shared one is component-property mis-instantiation, a failure mode, not a deficit cause in the
taxonomy. The manuscript now says so explicitly, but expect the question.

### R3. "The agreements are unsurprising" — CLOSED (mitigated)

**How a reviewer puts it.** Eight of fourteen agreements are on placements that are already industry
consensus — filtering at the gateway, blocking at egress. The method predicts what everyone already does,
and the interesting cases are the author asserting vendors got it wrong.

**Status.** Mitigated. The results sentence in §8.5 now carries the pre-commitment inline: "each
prediction locked before its documentation was opened." These are predictions, not rationalisations.
§8.4's discrimination cases and the Azure positive case do the rest of the work.

**Residual risk.** Low-moderate. The point cannot be fully retired at n = 14.

### R4. "This is governance taxonomy, not software architecture" — OPEN, ACCEPTED

**How a reviewer puts it.** §8 counts AI Act articles, ISO controls and NIST actions. The contribution
reads as a classification scheme for regulations plus a decision table.

**What the paper already does.** The apparatus is architectural throughout — cuts, dominance as a partial
order, feasibility, composition, the transport recursion, interfaces-as-contracts in §9, and the ADR
recommendation. Regulation is framed as input; Class N is explicitly a scope boundary.

**Residual risk.** Moderate and reviewer-dependent. The defence is distributed across §§5, 7 and 9 while
the regulatory counting is concentrated in one visible block. Not restructurable at this stage.

**Fixable without new data?** Only by restructuring, which is out of scope for this cycle.

### R5. "Related work rests on preprints that may be superseded" — CLOSED

**How a reviewer puts it.** SARC, Bensalem, ActPlane, AgentSpec, Progent, MI9, OCL and the five-plane
architecture are 2026 arXiv preprints. Reviewing happens around January 2027.

**Status.** Closed. §3.4 states the survey was frozen on 19 August 2026, in an area where several
directly relevant preprints appear each month. This pre-empts "you missed X" without claiming coverage
the paper cannot have.

**Outstanding administrative item.** `novelty-audit.md` records two citations that must resolve to
venues rather than preprints: Swiss Cheese via the ICSA 2025 proceedings entry, and the Responsible AI
Pattern Catalogue via *ACM Computing Surveys* (DOI 10.1145/3626234).

### R6. "'External oracle' overclaims" — CLOSED

**How a reviewer puts it.** Vendor documentation is not an oracle, particularly when the same researcher
interprets it.

**Status.** Closed. Both occurrences now read "external reference", which is consistent with §10's
"documentation is a proxy for implementation". No methodological content was lost.

---

## Where the submission stands

| Argument | Status | Fixable without new data |
|---|---|---|
| R1 single rater, end to end | **open** | no — requires a second coder |
| R2 unfalsifiable | closed | yes, done |
| R3 agreements unsurprising | mitigated | partly, done |
| R4 governance not architecture | open, accepted | no, needs restructuring |
| R5 preprint dependence | closed | yes, done |
| R6 "external oracle" | closed | yes, done |

**Verdict.** No acceptance-threatening internal inconsistency remains, and no desk-rejection exposure:
the submission copy is 10 pages with the conclusion ending on page 10, carries no identifying
information in body or metadata, and ships a replication package that recomputes every number in §8.

Two arguments remain open. R4 is a framing risk that depends on which reviewer the paper draws. **R1 is
the one that can actually cause rejection**, and everything a single-coder design can do to earn trust
has been done: frozen protocols, pre-committed predictions, clean/prior separation, a pre-registered
failure condition with its outcome reported at the boundary rather than rounded up, both errors analysed,
a declined gap finding, and a checker that fails if the paper and the data disagree.

Further wording changes will not move acceptance probability. The remaining work is administrative:
bibliography resolution to final venues, and artifact upload.
