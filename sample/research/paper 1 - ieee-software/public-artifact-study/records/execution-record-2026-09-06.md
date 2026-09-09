# Execution record — 6 September 2026

Protocol v3.2 (A-1 … A-7). Nothing in this file is a protocol change; it records what was
executed, what failed, and what remains, per §6's requirement that technical re-runs be
documented.

## Completed

| Step | Status |
|---|---|
| §6.1 arXiv search | **Complete.** Run once. 11 raw responses, SHA-256 recorded, gzip-verified byte-identical. 619 unique candidates. |
| §6.1 OpenAlex search (A-5) | **Complete.** Run once. 31 raw pages, SHA-256 recorded, gzip-verified. 6,171 records (reported total 6,165; index drift during cursor paging, both figures recorded). |
| §6.1 DBLP venue sweep | **Partial** — see below. |
| SEIP determination | **Partial but decisive on the main question** — see below. |
| Frame assembly, §6.7 audit, freeze/hash, randomisation | **Not started.** Blocked on sweep completion. |
| Screening, coding, reconstruction | **Not started.** |

## DBLP venue sweep — state

| Venue | Stream | Enumerated | Total | Status |
|---|---|--:|--:|---|
| ICSA | conf/icsa | 842 | 842 | complete |
| ECSA | conf/ecsa | 1,227 | 1,227 | complete |
| CAIN | conf/cain | 155 | 155 | complete |
| ICSE | conf/icse | 7,894 | 7,894 | complete |
| FSE | conf/sigsoft | 3,951 | 3,951 | complete |
| JSS | journals/jss | 3,400 | 6,221 | **incomplete** |
| IST | journals/infsof | 0 | 4,077 | **not started** |
| IEEE Software | journals/software | 0 | 4,384 | **not started** |
| TSE | journals/tse | 0 | unknown | **not started** |

177 raw pages saved. **Page contiguity verified per venue**: every saved page begins exactly
where the previous ended.

### Incident 1 — detached process, faulty liveness check, concurrent duplicate run

Run 1 was launched detached (`nohup`), outside harness supervision. A liveness check using
`pgrep -fc` — an option BSD `pgrep` does not accept as written — failed silently into an
`|| echo 0` fallback. The 0 was read as proof the process had died. It had not. On that false
basis the sweep was twice reported dead, and **a second concurrent process was started against
the same output directory**, running alongside the first for roughly fifteen minutes.

Both processes were killed on discovery. **Contiguity was then verified per venue and found
intact**, so no page was corrupted or lost: identical offsets against the same API produce
identical files, so the concurrent writes were idempotent rather than destructive. That is a
property of the situation, not a safeguard that had been designed.

**Corrective action:** the sweep now runs under supervision with an explicit `--budget`
wall-clock limit and resume-from-saved-pages logic, so an interruption costs nothing and
liveness is never inferred from a shell builtin's exit status.

### Incident 2 — DBLP rate limiting (open)

After the day's request volume DBLP began returning HTTP 503 to all requests, including single
venue lookups. The sweep exhausted its retry budget and stopped; request spacing was widened
from 4.5 s to 8 s and retries from 6 to 10 with 20 s linear backoff, but the block persists.

**Status: open.** The remaining enumeration (JSS tail, IST, IEEE Software, TSE) resumes when the
block clears. No workaround is attempted: substituting a different source for a frozen venue
sweep would require an amendment, and rate limiting is a temporary technical condition, not an
access failure of the kind A-5 addressed.

## SEIP determination — §6.1 "ICSE (main + SEIP)"

Decided on enumeration grounds only. No inspection of SEIP content, relevance or quality.

**Finding: ICSE-SEIP is not present in the `conf/icse` stream.** From the complete 7,894-record
enumeration:

- No record carries a venue label containing "SEIP". DBLP distinguishes `ICSE-SEIS` (Software
  Engineering in **Society**, 119 records) and `ICSE-NIER`, but no SEIP label exists.
- **Zero** records carry a DOI or `ee` URL containing `seip`, against 89 carrying `icse-seis`,
  119 `icse-nier`, 534 `icse-companion`. ICSE-SEIP proceedings carry DOIs of the form
  `10.1109/ICSE-SEIP…`; none appears.
- The single "SEIP" string match in the whole stream is a 2015 keynote **title**, outside the
  §4 window.

**Consequence:** the DBLP implementation did **not** completely enumerate the frozen
`ICSE (main + SEIP)` specification.

**Open sub-question:** whether DBLP exposes a separately enumerable SEIP stream. A single venue
probe returned HTTP 503 (Incident 2) and the question is unresolved. It resolves to one of:

- **separate stream exists** → complete the already-frozen specification by enumerating it
  before frame assembly, with an execution note. Not a broadening of the venue set;
- **no separately enumerable stream** → record the coverage limitation in §16 and proceed.

Either way this is a **technical failure to execute an already-frozen source specification**,
not the discovery of a desirable new source after seeing results. It is resolved before frame
assembly, and on enumeration grounds alone.

## Protocol changes adopted today

A-5 (Stratum A discovery frame substituted for accessibility), A-6 (freeze header corrected;
title-only dedup requires compatible authorship; Crossref audit replaced and its interpretation
fixed), A-7 (intra-rater stability check removed rather than shortened). Each recorded in
`records/` and applied in a new protocol version, with every prior version preserved unmodified.

## Stratum D — enumerated (6 Sep 2026)

Six §6.4 term searches run once against the GitHub search API, sorted by stars descending.
Raw responses saved with SHA-256 in `searches/stratum-D/raw/`. **361 unique repositories.**

| Term | total_count | returned |
|---|--:|--:|
| llm | 1,846 | 100 |
| agent | 2,260 | 100 |
| mlops | 108 | 100 |
| ml-platform | 21 | 21 |
| ai-infrastructure | 44 | 44 |
| decision | 42 | 42 |

**Execution note — "top 100".** §6.4 says "enumerate via GitHub search, sorted by stars
descending, top 100" without stating whether that is per term or over the union. Both are saved:
`stratum-D-enumeration-full.json` (361) and `stratum-D-enumeration-top100.json`. The ambiguity is
preserved rather than resolved by preference; the reading used at screening is recorded then.

**Execution note — architecture-document condition.** §6.4's frame also requires a maintained
architecture document. Verifying it costs one contents API call per repository against an
unauthenticated budget of 60/hour. The star/term/pushed frame is therefore enumerated and saved
in full, and the architecture-document condition is evaluated per candidate **during screening,
in randomised order**, where only tens of repositories are reached before quota. This is
over-inclusive at enumeration — the conservative direction — and every exclusion is recorded per
§9 with its reason.

## Strata B and C — endpoint discovery (6 Sep 2026), not yet enumerated

Reachability and machine-readability probed. **No enumeration executed.**

| Source | Probe result |
|---|---|
| Microsoft Learn — Architecture Center | **Category browse API found**: `learn.microsoft.com/api/contentbrowser/search/architectures` returns structured entries with categories. Usable for true category enumeration. |
| Microsoft Learn — generic search API | **Rejected as a frame.** Relevance-ranked, 151,076 hits for "AI architecture". Using it would repeat the A-6 Crossref defect: an ordering presented as a set. |
| AWS | `aws.amazon.com/api/dirs/items/search` responds with valid structured JSON; the correct directory alias for architecture content is not yet identified. |
| Google Cloud | sitemap.xml reachable (200). |
| IBM | HTML only (200). |
| NIST / EC digital strategy | HTML only (200). |
| GOV.UK | Search API returns structured JSON with dates and organisations. |
| OECD | **HTTP 403** to automated requests. Alternative access route required, or record as an enumeration limitation. |

**Assessment.** Strata B and C require a per-source category enumerator, since neither stratum
has a common index and relevance search is not an acceptable substitute for category
enumeration. This is the largest remaining automation task in §6.

---

# 7 September 2026

## Stratum A enumeration COMPLETE

| Source | Result |
|---|--:|
| arXiv | 619 unique candidates |
| OpenAlex | 6,171 records |
| DBLP venue sweep (10 streams) | 34,133 records; **8,044 in the §4 window** |

All nine §6.1 venues complete, plus ICSE-SEIP (below). 346 raw pages, per-page SHA-256.

### SEIP — resolved, and the frozen specification completed

The earlier finding stands: the complete 7,894-record `conf/icse` enumeration contains **zero**
`10.1109/ICSE-SEIP` DOIs. On DBLP's recovery, a venue probe resolved the open sub-question:
**DBLP does expose a separate stream, `conf/icse-seip`.**

This is therefore the second of the three declared outcomes — a separate stream existed and was
omitted — so the already-frozen `ICSE (main + SEIP)` specification was **completed**, not
broadened: **458 records, 283 in the §4 window**. Decided on enumeration grounds alone; no SEIP
content was inspected.

## §6.7 coverage audit — executed

Reference set: DBLP venue sweep, in-window, records carrying a DOI. **8,024 records.**

| Figure | Result |
|---|---|
| **1. Indexing coverage** (property of the index) | **7,950 / 8,024 = 99.08%** of reference DOIs are held by OpenAlex |
| **2. Query recall within the index** (property of the frozen query) | **28 / 7,950 = 0.35%** were returned by the frozen §6.1 OpenAlex query |
| (a) unique in-window reference records | 8,024 |
| (b) also present in the OpenAlex frame | 28 |
| (c) reference-set-only | 7,996 |

**Interpretation rule (§6.7) applies.** These are bibliographic-overlap figures. Reference-set-only
records were **not** screened for §7 eligibility. Permitted: *"7,996 bibliographic records in the
audit reference set were not represented in the OpenAlex frame."* Forbidden: *"OpenAlex missed
7,996 relevant architecture papers."* Most of the reference set is general software-engineering
output that the §6.1 query is not designed to return.

### Diagnostic — the frozen query degrades to title-only for 22% of works, and it is publisher-correlated

Investigating figure 2 revealed a mechanism that must be reported rather than corrected.

**22.0% of the reference works OpenAlex holds (1,758 of 7,982) carry no abstract in OpenAlex.**
For those, a `title_and_abstract.search` query necessarily operates on the **title alone**, so the
frozen §6.1 query — a faithful TITLE-ABS-KEY translation — silently degrades to TITLE-only.

The gap is strongly publisher-correlated:

| Publisher / host | Works | Have abstracts |
|---|--:|--:|
| ACM | 466 | 100.0% |
| IEEE Computer Society | 1,610 | 96.9% |
| **Elsevier BV** | 2,169 | **38.8%** |
| **Springer** | 210 | **1.0%** |

**This matters for Stratum A specifically:** JSS and Information and Software Technology are both
Elsevier titles named in §6.1, and are therefore the venues worst affected.

**Not corrected.** Rewriting the query after observing its output is precisely what §6's
execute-once rule forbids, and the degradation is a property of the index, not an error in the
translation. It is recorded here and belongs in §16 as a threat to Stratum A's discovery
coverage.

**Partial mitigation, by existing design.** The §6.1 venue sweep is an independent discovery
route that enumerates **by venue and does not depend on abstracts at all**. Every Elsevier and
Springer work in the nine named venues is therefore in the Stratum A frame via DBLP regardless of
whether OpenAlex holds its abstract. The sweep was specified as a supplement; this audit shows it
carrying substantially more weight than that, and the paper should say so.

## Frame assembly — both rule-2 readings computed, decision pending

| | Reading A (literal) | Reading B (`--doi-governs`) |
|---|--:|--:|
| merged works | 39,507 | 40,741 |
| **in-window works** | **13,725** | **14,683** |
| `DOI_CONFLICT` flags | 790 | 1,748 |
| `TITLE_COLLISION` flags | 1 | 1 |
| rule-2 conflicting pairs | 1,238 | 1,238 |

Difference: **958 works, 7.0%** — material, not an edge case.

**Bibliographic character of the 1,238 conflicting pairs** (examined per the standing rule on
bibliographic grounds only; no eligibility judgment):

- 1,094 same DOI prefix, different suffix; 144 different registrant.
- Two distinct populations. **Genuinely distinct works sharing a generic title** — two different
  `"Editorial."` items in *Inf. Softw. Technol.* 1996, two `"Currents."` columns in *IEEE Softw.*
  2007 — which Reading A merges into one work. And **one work carrying duplicate DOIs** — Zenodo
  deposits alongside publisher DOIs — which Reading A correctly merges and Reading B duplicates.

**Failure-mode asymmetry, which is the deciding consideration.** Reading A's error destroys frame
membership irreversibly: a distinct work is merged away and never enters the randomised order.
Reading B's error is recoverable at screening, where X3 excludes the duplicate with a recorded
reason.

**Status: awaiting decision before randomisation. The frame is not frozen.**

## Stratum A — FROZEN AND RANDOMISED (7 Sep 2026)

Amendment A-8 adopted (Reading B). Canonical frame is the Reading B assembly; the Reading A
assembly retained as a sensitivity figure.

| | |
|---|---|
| Canonical frame | `stratum-A-frame-doi-governs.json`, **14,683 works** |
| Frame SHA-256 | `d8e959f8e8d6cdba5680826601d5e0294f3674b42995f57338c0d82953b4c0df` |
| Seed | 20260906 (frozen in v1, before any search) |
| Randomised order SHA-256 | `015ef6988bfbe6536039154fe157ea029940ba7581d862a6714135fa8a1ff856` |
| Sort-key uniqueness | asserted before shuffling; script aborts on a non-total order |

Screening has **not** begun.

## Stratum B — enumerated in part (7 Sep 2026)

### Enumerated

| Source | Method | Result |
|---|---|--:|
| GOV.UK (CDDO, GDS, DSIT, AI Safety Institute, NHS England) | Organisation-scoped API enumeration | **8,146 records; 5,049 in the §4 window** |
| NIST CSRC | Declared category pages, `ipp=100` | 268 items across 3 queries |
| European Commission | Declared category pages | 69 items |
| WHO / Singapore AI Verify / NIST main | Declared category pages | 14 items |
| | **Unique HTML items** | **288** |

GOV.UK's `q=` relevance parameter was **not** used as a frame, for the same reason Crossref was
rejected in A-6: it returns an ordering, not a set. Organisation-scoped enumeration is complete
for each body.

### Enumeration limitations — recorded, not worked around

| Source | Limitation |
|---|---|
| OECD | HTTP 403 to automated requests |
| MITRE | Returns 410 bytes; no parseable listing |
| Alan Turing Institute | JS-rendered; no server-side links |
| Australia DTA | Server-rendered but no link matched the declared pattern; **0 items** |
| NIST CSRC | Two queries returned exactly 100 items, the `ipp` ceiling — **likely truncated** |
| Government of Canada, ISO/IEC JTC 1/SC 42 | Not attempted in this pass |

**Consequence, to be reported in §16.** The Stratum B frame is heavily weighted toward UK
Government output, because that is the registry source with a complete enumeration API. Items
from other registry bodies enter the frame only through declared category pages, some truncated.
Stratum B's quota of 8 is satisfiable from the frame, but the frame's composition is not an even
sample of the frozen registry, and no claim to the contrary may be made.

## Stratum C — three of ten sources (7 Sep 2026)

| Source | Result |
|---|--:|
| AWS Architecture Center | 4,801 en_US entries |
| Azure Architecture Center | 206 entries |
| Google Cloud Architecture Center | 4,497 unique `/architecture/` URLs, 0 failed sitemaps |

**Not mechanically enumerable:** IBM, Salesforce, ServiceNow — all JS-rendered with no API and no
server-side links. NVIDIA, Snowflake, SAP and Databricks not yet attempted. Recorded under the
same rule as Stratum B's limitations.

## Where execution stands

Enumerated: Stratum A (frozen, randomised), Stratum D (361 repositories), Stratum C partial,
Stratum B partial. **No screening, no corpus freeze, no reconstruction draw, no coding.**

---

## STEP 1 COMPLETE — all four strata frozen and randomised (7 Sep 2026)

Seed 20260906 throughout, frozen in v1 before any search was executed.

| Stratum | Frame | Dated | Dated in §4 window | Date unknown (retained) | Frame SHA-256 | Order SHA-256 |
|---|--:|--:|--:|--:|---|---|
| A | 14,683 | — | — | — | `d8e959f8…c0d82953b4c0df` | `015ef698…4135fa8a1ff856` |
| B | 8,025 | 7,737 | 4,719 | 288 | `0eabbc4c…255112d010edf7` | `4ef0bf3e…8940672254b920` |
| C | 17,671 | 9,103 | 8,453 | 8,568 | `3f0ac493…7f587ec0ef2a2af` | `fbf46133…0378dad97a6a239` |
| D | 361 | 361 | 361 | 0 | `c400da06…7842d3946afc601` | `3b74973b…cf72114fecd06017` |

**Total candidate frame: 40,740.** Screening stops per stratum at quota (A 12 / B 8 / C 12 / D 8),
not at frame exhaustion, so this size is expected and is not screening work.

**Date handling, recorded.** Entries whose source supplies no date are **retained** in the frame,
with §4 eligibility decided at screening under I5. This follows the A-8 principle that
uncertainty resolves to retention rather than exclusion: a frame must not silently drop a
candidate that might be in window. 8,568 Stratum C entries and 288 Stratum B entries are in this
condition.

**Identity for B/C/D** is the normalised URL (these strata carry no DOIs): scheme and host
lowercased, fragment and trailing slash stripped, `utm_*`/`trk`/`did` tracking parameters
removed. Sort-key totality asserted before shuffling in every stratum.

### Stratum C final source position — 5 of 10 enumerated

| Enumerated | Result |
|---|--:|
| AWS Architecture Center | 4,801 |
| Google Cloud Architecture Center | 4,497 |
| Snowflake (sitemap) | 8,567 (2,062 in the guides view) |
| Azure Architecture Center | 206 |
| SAP Architecture Center (sitemap) | 185 (169 docs) |

| Not enumerable | Reason |
|---|---|
| IBM, Salesforce, ServiceNow | JS-rendered; no API, no server-side links |
| NVIDIA | No sitemap (404); docs pages expose nav anchors only |
| Databricks | Sitemap covers only `/dataaisummit/` conference pages, no architecture content |

**Consequence for §16.** Like Stratum B, Stratum C's frame is drawn from the enumerable half of
its frozen registry. Its quota of 12 is satisfiable, but the frame is not an even sample of the
registry and no claim to the contrary may be made.

**Next: step 2, screening in frozen randomised order under I1–I7 / X1–X3.** Not begun.
