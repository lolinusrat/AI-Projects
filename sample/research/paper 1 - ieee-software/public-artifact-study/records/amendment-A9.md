# Amendment A-9 — Stratum A peer-review eligibility gate (A0)

**IN FORCE. Adopted 7 September 2026.** Applied to Protocol v3.4; v3.3 and all earlier versions
preserved unmodified.

## Timing — stated exactly

Adopted after Stratum A frame assembly and randomisation and **during** screening, **before any
Stratum A candidate had been included** and before any corpus coding, reconstruction draw or
reconstruction. Positions 1–26 had been reached and provisionally recorded; **no candidate had
been included**.

## Defect

§5 defines Stratum A as **"Peer-reviewed software-architecture literature"** and assigns strata
**by publication route**. §6.1 names arXiv among its discovery sources, and §7's criteria
I1–I7 / X1–X3 contain no peer-review test. The literal screening criteria could therefore admit
self-deposited preprints, repository deposits and whitepapers into a stratum whose defining
characteristic is peer-reviewed publication.

This was not hypothetical. Screening reached three Zenodo self-deposits in the first 26
positions, one of which (POS 10, a 37-page provenance-first reference architecture with figures,
named participants and a payments decision path) passes I1–I7 as written and would have become
the stratum's first inclusion.

## Resolution — gate A0, Stratum A only

Peer review is a **Stratum A membership condition**, not a general inclusion criterion. No
criterion is added to Strata B, C or D. A0 is applied **before I1**.

> **A0 — Peer-reviewed publication route (Stratum A only).**
> A Stratum A candidate must have been published through a peer-reviewed journal, conference or
> workshop proceedings route. A preprint, repository deposit, technical report, whitepaper or
> other self-published artifact is **not** eligible for Stratum A solely by virtue of being
> indexed or discovered through arXiv, OpenAlex, DBLP or another bibliographic source.
>
> Where a preprint or repository deposit corresponds to a peer-reviewed publication, the work
> remains eligible and the **peer-reviewed version is the publication of record**. The
> preprint/repository copy may be used for retrieval where necessary, provided its equivalence
> to the peer-reviewed work is established bibliographically.
>
> Where peer-review status cannot be established from the saved bibliographic metadata or the
> publication record, the candidate fails A0. The reason is recorded as
> `A0-NOT-PEER-REVIEWED` or `A0-PEER-REVIEW-UNVERIFIED`, as applicable.

**Operational test, fixed here.** PASS where the publication route is a journal, conference or
workshop with a verifiable peer-review process — including every venue in the §6.1 venue sweep.
`A0-NOT-PEER-REVIEWED` where the record's publication route is a repository or self-publication
(Zenodo, arXiv, SSRN, figshare, institutional repository, vendor whitepaper) with no
corresponding peer-reviewed version. `A0-PEER-REVIEW-UNVERIFIED` where a journal route is
claimed but peer review cannot be established from saved metadata or the publication record.

## Reason

Resolves an internal inconsistency between the already-frozen stratum definition and its
discovery sources. arXiv is read as a **discovery source**, not as a licence to admit
self-publication into the sampled population. The gate does not change I1–I7 / X1–X3, does not
inspect or privilege R1–R5 outcomes, and does not consider any candidate's architectural quality.

**Rejected alternatives.** Renaming Stratum A to "scholarly and preprint literature" — permissible
but it sacrifices the design property that four *different publication environments* are being
compared, and would make any headline claim about peer-reviewed architecture literature false.
Reclassifying excluded deposits into Strata B, C or D — rejected outright: those strata have
independently declared source registries, and moving an artifact into one after seeing it would
contaminate that frame.

## Effect

**Stratum A screening is re-run under A0 from position 1**, so the first-failing-criterion rule
stays consistent: A0 precedes I1, and some exclusions previously recorded against I1 or I7 become
A0 exclusions. Every provisional decision from the pre-amendment pass is retained in the log
alongside its re-screened outcome. No candidate had been included and none coded, so nothing
downstream is invalidated.

Strata B, C and D are unaffected. The seed, frames, randomised orders, quotas and corpus target
of 40 all stand.
