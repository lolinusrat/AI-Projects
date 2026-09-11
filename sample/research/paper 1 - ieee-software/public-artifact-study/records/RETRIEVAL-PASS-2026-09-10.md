# Manual retrieval pass — automated portion, 10 September 2026

**Outcome: 1 of 35 retrieved. 34 remain `S6.5-CAPTURE-FAILURE`.**

Run in strict screening-position order, non-triage, with no eligibility impression recorded during
retrieval. Three route classes were attempted, each applied uniformly to all 35.

## Route class 1 — automated HTTP (curl, desktop UA)

Every OA location listed by Unpaywall and OpenAlex for all 35 positions: **71 attempts across 16
hosts**. **0 PDFs.** Every HTTP 200 returned a bot challenge or a metadata-only landing page.
Per-position logs are in `CAPTURE-FAILURES-TO-RETRIEVE.md`.

## Route class 2 — server-side fetch from different infrastructure

Tested against each dominant blocking host, on the theory that an IP- or UA-based block might not
apply to a different stack. **It does not help.**

| host class | result |
|---|---|
| MDPI | HTTP 403 |
| EPJ Web of Conferences | HTTP 403 |
| Springer / SpringerOpen | 301 → 303 redirect into `idp.springer.com/authorize` (cookie auth flow) |
| Elsevier / ScienceDirect | HTTP 403 |
| IEEE Xplore | empty body (the HTTP 202 bot challenge in §10) |
| Pure repository file endpoint (research.tue.nl) | HTTP 403 |

## Route class 3 — repository-specific routes

Landing pages at non-blocking hosts were fetched and parsed for file links, and direct file
endpoints were retried with a `Referer` header set to the landing page.

- **research.tue.nl** (pos 85) and **research.vu.nl** (pos 12409) both publish a direct
  `citation_pdf_url`. Both file endpoints return **HTTP 403** to curl with and without a referer,
  and to server-side fetch. VU carries two versions (ECSA 2024 and a later FPV); neither is
  obtainable here.
- **cris.unibo.it** (pos 12305) exposes a direct PDF bitstream: HTTP 403.
- **urn.kb.se** (pos 32) resolves to an unstyled placeholder page, not a DiVA record.
- **DOAJ article pages** (18 positions) carry metadata only, as §10 already recorded.
- **PubMed Central:** all 35 DOIs were checked through the NCBI ID converter, not merely those PMC
  copies that Unpaywall happened to list. **Exactly one has a PMC copy.**

## The one retrieval

**Position 597** — `10.3390/s22197675`, *Leveraging IoT-Aware Technologies and AI Techniques for
Real-Time Critical Healthcare Applications*, Sensors 22(19).

| field | value |
|---|---|
| route class | **public OA** (PubMed Central, publisher-deposited) |
| source obtained | `https://www.ncbi.nlm.nih.gov/pmc/articles/9571691` |
| version / type | version of record, publisher-deposited to PMC |
| file | `retrieval-staging/597/article-pmc.html`, 262,856 bytes |
| SHA-256 | `b5356964ce18df841f5aafc5ade665a4ad450ccec636a56d033e6f83d68cd14a` |
| identity | PMC `citation_doi` = 10.3390/s22197675 and `citation_title` both exact matches to the screening-log record; journal *Sensors* |

Screened under the frozen criteria **without reference to the corpus count**, and recorded at the
position: **EXCLUDE, first failing I3**, under EC-7 Rule 1. Full reasoning in the screening log.

## What remains, and what it means

**34 positions remain `S6.5-CAPTURE-FAILURE`, and they stay that way.** A browser failure is not
converted to `I7-ACCESS`; nothing in EC-4 or the protocol defines that as terminal after a manual
pass, and `I7` is reserved for artifacts with no public route at all — which these are not.

**All 34 are UNKNOWN with respect to I1–I6.** The evidence to apply those criteria was never
obtained. §16 reports them as unresolved execution cases with the route classes attempted, and must
not read them as evidence about the literature's content.

**What would still resolve them:** a normal browser session (which clears the JS/cookie challenges
that defeat every automated stack tried here), and institutional or library access for the closed
portion. Those remain the outstanding manual step, and are recorded as such rather than written off.
