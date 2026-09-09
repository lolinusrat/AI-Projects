# Amendment A-5 — Stratum A discovery frame substituted for accessibility

**IN FORCE. Adopted 6 September 2026.** Applied to Protocol v3
(`public-artifact-study-protocol-v3.md`); v2 preserved unmodified.

## Timing — stated exactly, and not called a pre-search amendment

This is **not** a pre-search amendment. One Stratum A source had already been searched when it
was drafted.

**What had occurred when this amendment was made:**

- The §6.1 arXiv search had been **executed once** and its 11 raw responses saved with SHA-256;
  619 unique candidates recorded.
- Technical inspection of the arXiv output had occurred **for the sole purpose of diagnosing the
  phrase-adjacency behaviour** documented in `database-access-record.md`. That diagnostic is
  itself recorded there.
- **Nothing else.** No OpenAlex search, no Crossref audit, no venue-sweep enumeration, no
  deduplication, no randomisation, no screening, no coding, and no assessment of any candidate
  against §7.

This is therefore a **pre-screening, pre-substitute-search amendment**, and is described that
way wherever it is reported.

## Defect

Protocol §6.1 names four Stratum A databases. Access testing on 6 September 2026
(`database-access-record.md`) found three unreachable to this researcher: Scopus 401 without an
institutional Elsevier key, IEEE Xplore 403 without an IEEE key, ACM Digital Library 403 to
automated querying with no public API. The §6.1 venue sweep is likewise unexecutable as written,
presuming table-of-contents browsing in those same inaccessible databases.

The sampling logic is unaffected. Only the instruments that enumerate Stratum A are.

## Change

**1. OpenAlex becomes the executable discovery frame for the three inaccessible sources.**

> Because the three protocol-specified subscription/API sources were inaccessible to the
> researcher, OpenAlex is substituted as the executable bibliographic discovery frame for those
> sources. **This is an accessibility-driven methodological amendment, not an assertion of
> equivalent database coverage.**

The §6.1 query is translated into OpenAlex `title_and_abstract.search` syntax with the same term
sets, the same 2022-01-01 to 2026-08-31 window, and the same restriction to journal articles and
conference papers. Executed **once**; the complete result list is saved before any screening.

**2. Crossref is a coverage audit, not a discovery engine.**

The same query runs against Crossref. Records found by Crossref and absent from OpenAlex are
counted and reported as a coverage-gap figure. **They are not added to the candidate pool.**
Unioning a second engine's records after seeing its output would make the sampling frame
impossible to define retrospectively.

**3. The venue sweep executes via DBLP.**

DBLP indexes every venue §6.1 names. Full table-of-contents enumeration for 2022–2026 is
retrieved by API and saved verbatim. DBLP carries titles without abstracts, where §6.1 specifies
screening on title and abstract, so: **a candidate may be excluded on title alone only where the
title is unambiguously ineligible; any title that cannot be excluded on its face has its
abstract retrieved before a screening decision is recorded.** Ambiguity resolves toward
retrieval, never toward exclusion.

**4. The arXiv results stand.** Produced under §6.1 as written; not re-run, and not re-queried
in the light of the phrase-adjacency finding.

## Deduplication — fixed before OpenAlex is run

A work may surface in arXiv, OpenAlex and the DBLP sweep. Without a deterministic identity rule,
deduplication becomes a discretionary selection step. Frozen here, before the substituted
searches execute:

**Identity, in precedence order.** Two records are the same work if they match on the first rule
that applies:

1. **Normalised DOI** — lowercased, `https://doi.org/` and `doi:` prefixes stripped.
2. **Normalised title + year** — title lowercased, non-alphanumerics removed, whitespace
   collapsed; year equal.
3. **Normalised title alone**, where a record carries no DOI. An exact normalised-title match
   across differing years is treated as the same work — this is the preprint-to-publication
   case — and **every** version's year is retained on the merged record.
4. **arXiv ID**, where no other identifier exists.

**Metadata precedence for the canonical record.** Field by field, from the highest-precedence
source that supplies it: **OpenAlex → DBLP → arXiv**. OpenAlex leads because it supplies DOI,
venue and abstract together; DBLP outranks arXiv for venue and publication year because it
records the published version; arXiv supplies the abstract where OpenAlex has none.

**Discovery flags are retained, never collapsed.** Every merged record carries
`found_arxiv`, `found_openalex`, `found_dblp`, and `found_crossref_only` (audit flag; such
records are counted, never pooled). The per-source raw records are kept alongside the merged
frame, so any merge can be undone and re-inspected.

**§4 eligibility on a merged record** is assessed against the **earliest in-window date** among
its versions, and every version's date is recorded.

## Limitation, to be reported in §16 and in the paper

> The difference in coverage relative to the originally specified databases cannot be quantified
> from this study, because those databases were inaccessible.

Stated as unquantified, not estimated. Two points belong in the same paragraph and cut the other
way: an open-index frame is reproducible by any reader, including one without institutional
subscriptions, whereas a Scopus frame is reproducible only by subscribers — which for a study
whose central claim is auditability is a defensible trade rather than a pure loss; and Stratum A
is one of four strata, and not the one most practitioners build from.

## Rejected

**Google Scholar** — no stable result list, no API, no reproducible ordering; a search there
cannot satisfy §6's save-before-screening rule.

**Delaying to obtain paid access** — a completely reproducible open frame with its coverage
limitation acknowledged is preferable to ad-hoc access or undocumented substitution. Were
legitimate institutional access obtained later, the correct response is a further amendment
running §6.1 as written, not a silent re-run.

## Unchanged

§3, §4, §5, §7, §8, §10, §11, §11a, §12, §13, §14, §15. The strata, quotas, window, inclusion
criteria, boundary rule, seed, rubric, coherence classification, reconstruction sub-study and
analysis plan all stand. The corpus target of 40 stands.
