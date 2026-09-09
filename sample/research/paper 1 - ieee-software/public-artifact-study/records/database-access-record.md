# Stratum A — database access record

**Executed 6 September 2026.** Recorded per Protocol v2 §6 ("Execution rule") and §19.
This file exists because three of the four databases named in §6.1 could not be reached from
the research environment. **No alternative search has been executed.** Per the standing
instruction, an inaccessible database is recorded and formally amended, never silently
substituted.

## Access test — 6 September 2026

| §6.1 database | Endpoint tested | Result | Interpretation |
|---|---|---|---|
| **arXiv** | `export.arxiv.org/api/query` | **200 OK** | **Executable as specified.** Search run; see below. |
| **Scopus** | `api.elsevier.com/content/search/scopus` | **401 Unauthorized** | Requires an Elsevier API key tied to an institutional subscription. Not held. |
| **IEEE Xplore** | `ieeexploreapi.ieee.org/api/v1/search/articles` | **403 Forbidden** | Requires an IEEE API key. Not held. |
| **ACM Digital Library** | `dl.acm.org/action/doSearch` | **403 Forbidden** | Blocks automated querying. No public API. |

Alternatives tested for availability only, **not searched**:

| Index | Result | Notes |
|---|---|---|
| OpenAlex | 200 OK | Keyless, open, abstracts present, covers IEEE/ACM/Elsevier metadata |
| Crossref | 200 OK | Keyless, open, DOI metadata, abstracts inconsistent |
| DBLP | 200 OK (rate-limits; ≥4 s spacing required) | Bibliographic index covering every venue named in the §6.1 venue sweep |

## What was executed

**arXiv only.** Protocol v2 §6.1, run once on 6 September 2026.

- `TITLE-ABS-KEY` translated to `(ti:"term" OR abs:"term")`, arXiv exposing no keyword field.
- Six queries, one per architecture term, each conjoined with the full twelve-term AI block,
  `(cat:cs.SE OR cat:cs.AI)`, and `submittedDate:[202201010000 TO 202608312359]`.
- Every raw API response saved before any screening, with SHA-256, in
  `searches/stratum-A/arxiv/raw/` (11 files). Manifest: `arxiv_candidates_manifest.json`.
- Union: **619 unique candidates**, saved to `arxiv_candidates.json`. None screened.

| Architecture term | totalResults |
|---|--:|
| software architecture | 109 |
| reference architecture | 83 |
| architecture description | 9 |
| architectural view | 11 |
| architecture framework | 37 |
| architectural design | 411 |

### Execution note — arXiv phrase matching is not strict

The arXiv API does not enforce phrase adjacency for quoted strings. `"architectural design"`
returned 411 records, 387 of which matched no other architecture term, and inspection confirms
genuine loose matches — neural-architecture-search and architecture-pattern papers in which the
two words never appear adjacently.

**This is over-inclusion, not under-inclusion**, so no candidate that the §6.1 semantics would
have returned is lost. The §7 screening removes the surplus, and every excluded candidate is
recorded per §9 with its failing criterion. The query is a faithful translation; the divergence
is in the engine's phrase semantics, and it is recorded here rather than corrected, because
narrowing the query after seeing its output is precisely what §6's execute-once rule forbids.

## What is blocked

Stratum A cannot be completed under §6.1 as written. Pending a §19 amendment, the following
remain unexecuted:

1. The Scopus query — the primary and most comprehensive of the four.
2. The IEEE Xplore query.
3. The ACM Digital Library query.
4. The venue sweep (ICSA, ECSA, CAIN, ICSE main + SEIP, FSE, JSS, IST, IEEE Software, TSE) —
   executable via DBLP, but DBLP is not named in §6.1 and its records carry titles without
   abstracts, whereas §6.1 specifies screening "on title and abstract".

A proposed amendment is drafted at `proposed-amendment-A5.md`. **It is not in force**, and no
search beyond arXiv will run until it is accepted or replaced.
