# Execution Clarification EC-5 — what establishes the A0 peer-review route

**Recorded 9 September 2026**, during Stratum A screening, **before any decision in the 51-450
block was written to the log**. **Not a protocol amendment.** It changes no criterion. It states
the evidence standard A0 is applied against, which Amendment A-9 left to the screener.

## Why it is needed

A-9 requires that a Stratum A candidate "have been published through a peer-reviewed journal,
conference or workshop proceedings route", and fails it where "peer-review status cannot be
established from saved metadata or the publication record". Stratum A's frame is dominated by
low-tier open-access journals whose names are indistinguishable from one another and whose
peer-review claims cannot be taken at face value. A0 therefore decides a large share of this
stratum, and the threshold must be fixed once rather than settle case by case.

## The standard, read off the decisions already made

The two Stratum A inclusions set the bar, and it is **not** DBLP indexing — both A-013 (*South
African Computer Journal*) and A-033 (*Journal of Information Systems Engineering & Management*)
are `found_dblp=false` and both passed A0. A-013's recorded basis was an ISSN, an article-type
designation ("Research Article") and Received/Accepted dates. The recorded failures were
Zenodo self-deposits with no publication of record, and journals where no process evidence could
be found at all.

## The rule

> **A0 PASSES** where the publication record evidences a journal, conference or workshop route
> **and** at least one independent indicator of an editorial process: the venue is indexed in a
> curated venue list (DBLP), **or** the artifact carries an ISSN or venue DOI **together with**
> editorial-process markers — Received / Revised / Accepted / Published dates, or an explicit
> article-type designation.
>
> **`A0-PEER-REVIEW-UNVERIFIED`** where a venue, ISSN or DOI exists but no editorial-process
> indicator can be established from the artifact or the publication record.
>
> **`A0-NOT-PEER-REVIEWED`** where the artifact is a self-deposit, preprint, whitepaper or
> technical report with no corresponding publication of record.

An ISSN or a DOI **alone is not sufficient**: both are purchasable registrations and neither
evidences review. Conversely, a venue's reputation is **not** the test — the protocol asks about
the publication route, not about quality, and judging journals by prestige would import exactly the
bias A0 exists to avoid. The screener records which indicator was found.

## Applied in the 51-450 block

| pos | venue | indicator found | A0 |
|--:|---|---|---|
| 91 | International Journal of Research and Scientific Innovation | ISSN 2321-2705, venue DOI, "Received: 27 July 2026; Accepted: 01 August 2026; Published: 29 August 2026" | **PASS** |
| 389 | International Journal of Scientific Research in CSE&IT | ISSN 2456-3307, "Article History: Accepted: 20 April 2024; Published: 05 May 2024" | **PASS** |
| 120 | International Journal of Computer Applications | ISSN only; no editorial-process marker found in the full text | `A0-PEER-REVIEW-UNVERIFIED` |
| 159 | International Journal of Emerging Research in Engineering and Technology | ISSN 3050-922X only | `A0-PEER-REVIEW-UNVERIFIED` |
| 276 | International Journal for Multidisciplinary Research | E-ISSN 2582-2160 only | `A0-PEER-REVIEW-UNVERIFIED` |
| 444 | International Journal of Advances in Signal and Image Sciences | no ISSN or process marker located | `A0-PEER-REVIEW-UNVERIFIED` |

## Consequence to expect, stated in advance

A0 will remove a large fraction of Stratum A before I1 is ever reached, and the removed material
will be disproportionately the low-tier open-access "architecture of an AI system" article — which
is precisely the genre most likely to satisfy I1-I4. **Stratum A may therefore under-deliver
against its target for reasons that are about publication route rather than about architecture
content, and that must be reported as such in §16**, not presented as evidence that peer-reviewed
architecture descriptions of AI systems are rare. This expectation is recorded before the tally.
