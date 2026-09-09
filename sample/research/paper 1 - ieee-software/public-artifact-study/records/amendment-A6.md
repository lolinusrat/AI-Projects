# Amendment A-6 — freeze-header correction, deduplication authorship rule, and coverage-audit substitution

**IN FORCE. Adopted 6 September 2026.** Applied to Protocol v3.1
(`public-artifact-study-protocol-v3.1.md`); v3, v2 and v1 preserved unmodified.

## Timing — stated exactly

**What had occurred when this amendment was adopted:**

- The §6.1 **arXiv** search: executed once, 11 raw responses saved with SHA-256, 619 unique
  candidates.
- The §6.1 **OpenAlex** search (under A-5): executed once, 31 raw pages saved with SHA-256,
  6,171 records retrieved. Raw responses subsequently gzip-compressed, verified byte-identical
  against the manifest hashes.
- The **DBLP venue sweep**: in progress, raw responses being saved as retrieved.

**What had not occurred, and is what this amendment governs:**

- No Crossref audit of any kind.
- No deduplication, no frame assembly, no randomisation.
- No screening of any candidate against §7. No coding. No reconstruction draw.

**This is a pre-deduplication, pre-screening amendment.** It is neither pre-search nor
pre-OpenAlex, and must never be described as either. Every rule it changes governs work that had
not begun.

---

## Item 1 — Freeze-header correction (administrative)

**Defect.** v3 opens "FROZEN 6 September 2026, **before any corpus search was executed**." That
is false of v3: the arXiv search had already run when v3 was frozen. The following paragraph
described the true sequence, so the document contradicted itself on page one — the first thing a
reviewer would find.

**Correction.** The header now reads:

> **FROZEN 6 September 2026.** Protocol v3 was frozen after the §6.1 arXiv search had been
> executed and its raw output saved, and before any other search, deduplication, randomisation,
> screening or coding. Protocol v3.1 was frozen after the arXiv and OpenAlex searches and before
> any deduplication, randomisation, screening or coding.

No substantive rule changes. The inherited wording was carried forward unexamined from v1, where
it was true.

## Item 2 — Title-only deduplication requires compatible authorship

**Defect.** §6.6 identity rule 3 treated an exact normalised-title match across differing years
as the same work, to catch the preprint-to-publication case. Generic titles in this field are
common — *"Reference Architecture for Artificial Intelligence Systems"* is a plausible title for
several genuinely independent papers — and the rule as written would silently collapse them,
removing a distinct work from the frame before randomisation ever saw it.

**Correction.** Rule 3 becomes:

> **Normalised title alone**, where a record carries no DOI, **provided authorship is also
> consistent**. An exact normalised-title match across differing years **with substantially
> overlapping authorship** is treated as the preprint-to-publication case; every version's year
> is retained. Where titles match but authorship does not overlap, the records are **kept
> separate** and both flagged `TITLE_COLLISION` for inspection at screening.

**Overlap test, fixed here rather than at merge time:** at least one author surname in common
after case-folding and diacritic stripping, **and** neither author list empty. Where either list
is empty, the records are kept separate and flagged.

**No re-collection is required.** Authorship is present in the already-saved raw responses from
all three sources — verified 6 September 2026 — and is recovered by re-parsing saved files. No
source is re-queried.

## Item 3 — The Crossref same-query audit is not executable, and is replaced

**Defect.** A-5 specified that "the same query runs against Crossref". Crossref cannot execute
it: `query.bibliographic` is relevance-ranked free text with no boolean parsing. Tested
6 September 2026, window filtered to 2022-01-01 → 2026-08-31:

| Query | Crossref total-results |
|---|--:|
| `software architecture` | 288,984 |
| `"software architecture" AND "machine learning"` | **1,743,313** |
| `"software architecture" OR "reference architecture"` | 359,878 |

Adding `AND` *increased* the count roughly six-fold. A conjunction cannot enlarge a set. Crossref
therefore returns an ordering, not a set, and "records Crossref returns that OpenAlex does not"
has no well-defined referent.

**Correction.** The coverage audit is computed instead against the **DBLP venue sweep**, which is
already being collected under A-5 §3, was not built by the query under audit, and enumerates
exactly the IEEE-, ACM- and Elsevier-published venues whose databases were inaccessible.

Two figures, reported separately because they measure different things:

1. **Indexing coverage.** For every DBLP sweep record in the §4 window carrying a DOI, look the
   DOI up in OpenAlex. Report the proportion OpenAlex indexes at all. A property of the index.
2. **Query recall within the index.** Of those OpenAlex indexes, report the proportion the frozen
   §6.1 OpenAlex query returned. A property of the query, not of OpenAlex.

**Crossref is retained in a narrower role only:** DOI resolution and validation for sweep records
carrying no DOI, and reconciliation of DOI variants during §6.6 deduplication. It is not a
discovery engine and not a comparison set.

**Rejected:** forcing an approximate Crossref query and reporting the difference anyway. The
number would measure relevance ranking, not coverage. A protocol that publishes a meaningless
figure because an earlier draft promised one is not more rigorous for having kept its word.

## Item 4 — Coverage-audit denominator and interpretation rule

**Fixed before the audit runs**, so that neither the denominator nor the reading of the result
can be chosen once the numbers are visible.

**Reporting.** Report (a) the number of unique in-window records in the audit reference set,
(b) the number also present in the OpenAlex frame under §6.6 identity rules, and (c) the number
reference-set-only.

**Interpretation, binding on the manuscript.** The audit concerns **bibliographic overlap only**.
Reference-set-only records are **not** screened for §7 eligibility, and the difference is
therefore **not** interpreted as the number of eligible architectures missed by OpenAlex.

| Permitted | Forbidden |
|---|---|
| "N bibliographic records in the audit reference set were not represented in the OpenAlex frame." | "OpenAlex missed N relevant architecture papers." |

The forbidden reading would require screening every reference-set-only record against §7, which
the audit does not do and is not designed to do. Most such records may be ineligible; the audit
cannot say. This rule applies to **both** figures in Item 3.

## What this still cannot do

**It does not quantify the difference from Scopus, IEEE Xplore or ACM DL.** The §16 statement
adopted under A-5 stands unchanged and unweakened:

> The difference in coverage relative to the originally specified databases cannot be quantified
> from this study, because those databases were inaccessible.

§16 gains one sentence recording that the audit's reference set is DBLP, and that auditing
against DBLP is a different question from auditing against the inaccessible databases.

## Unchanged

§3, §4, §5, §7, §8, §10, §11, §11a, §12, §13, §14, §15. The strata, quotas, window, inclusion
criteria, boundary rule, seed, rubric, coherence classification, reconstruction sub-study and
analysis plan all stand. The corpus target of 40 stands. No collected data is affected: the
arXiv and OpenAlex results are untouched and un-re-queried, and the DBLP sweep continues under
its existing rules.

## Standing decision reaffirmed

Should institutional access to Scopus, IEEE Xplore or the ACM Digital Library become available
later, it is **not** added to this study without a further explicit amendment running §6.1 as
written. A-5's standing decision is unchanged.
