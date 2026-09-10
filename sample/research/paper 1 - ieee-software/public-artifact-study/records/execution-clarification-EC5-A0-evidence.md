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

---

## Extension, 9 September 2026 — deposit-asserted journal publication must be corroborated

Added after the A-013 provenance query (`records/PROVENANCE-QUERY-A013.md`). This tightens the
evidence standard; it changes no criterion.

> **Where A0 rests on a repository deposit asserting a journal publication, the assertion must be
> corroborated against the publication record** — an exact-title match under the journal's own DOI
> prefix, or the article appearing in the journal's issue listing. A deposit's self-declared
> journal, volume, issue and page metadata is supplied by the depositor and verified by no one; it
> cannot corroborate itself. The artifact-level marker test above (ISSN, venue DOI,
> Received/Accepted dates, article-type designation) is read off a document the depositor produced
> and likewise cannot establish that the named venue published the work.

**Applied retrospectively to every previously screened Stratum A artifact whose A0 pass rested on
deposit-supplied publication metadata** — not only to the artifact whose inclusion was at stake.
The full set was identified by sweeping the log for A0-PASS entries carrying a repository DOI
(Zenodo, figshare, OSF, arXiv, SSRN, Research Square, TechRxiv) or an A0 basis citing a deposit.
**Three artifacts qualified**, and the rule went both ways:

| pos | deposit | asserted venue | corroboration | A0 |
|--:|---|---|---|---|
| 13 | `10.5281/zenodo.21362708` | SACJ 38(2):22-33 | **FAILS** — no `10.18489` DOI matches the title; Crossref shows SACJ 38(1) but no 38(2) | **`A0-PEER-REVIEW-UNVERIFIED`** (was PASS; removed from corpus) |
| 22 | `10.5281/zenodo.18223569` | JISEM 11(1s) | **CONFIRMED** — exact title match at `10.52783/jisem.v11i1s.14081` | **PASS** (basis updated) |
| 37 | `10.5281/zenodo.19075682` | JISEM 11(2s) | **CONFIRMED** — exact title match at `10.52783/jisem.v11i2s.14497` | **PASS** (basis updated) |

Positions 22 and 37 keep their recorded outcomes (excluded at I1 and I3 respectively, on the
artifact). Only position 13's outcome changes.

That the rule **confirms two and rejects one** is the point: it is an evidence test, not a device
for removing an inconvenient artifact. Had it been applied only to position 13, a reviewer would be
entitled to ask why the tightened standard reached exactly the artifact whose inclusion mattered.

**Language discipline.** The finding for position 13 is that the peer-review route **cannot be
independently verified**. That is not a claim that the work was not peer reviewed, and the
manuscript must not make the stronger allegation. `A0-PEER-REVIEW-UNVERIFIED` is the correct code
and the correct wording.

## Further extension, 9 September 2026 — the DBLP/DOAJ routes are themselves spoofable via deposits

Found while screening positions 451-1200. Three Zenodo deposits (positions 748, 896, 1023) passed
A0 through the **DOAJ route**, because OpenAlex had mapped each deposit to the source *Advanced
Engineering Science* (工程科学与技术), which is DOAJ-listed. That mapping derives from the
**depositor's own self-declared journal field** — the same unverified metadata that produced the
A-013 error. The DOAJ listing is real; the article's presence in that journal is not established.

None of the three has any non-deposit DOI matching its title. All are re-recorded
`A0-PEER-REVIEW-UNVERIFIED`.

> **Corrected rule: the corroboration requirement attaches to the RECORD, not to the route.** Where
> the screened record is a repository deposit, A0 requires corroboration against the publication
> record **regardless of whether the DBLP or DOAJ route appears to pass it**, because an indexer's
> venue attribution for a deposit may itself be derived from the depositor's assertion. A venue's
> DOAJ listing establishes that *the venue* has a declared peer-review process; it does not
> establish that *this artifact* appeared in it.

The retrospective sweep of positions 1-450 already used this stronger test — it selected on the
record being a deposit, not on the pass route — and is unaffected. Positions 22 and 37 remain
corroborated and PASS; position 13 remains `A0-PEER-REVIEW-UNVERIFIED`.

Running tally of deposits tested under corroboration: **6 tested, 2 confirmed, 4 unverified.**
