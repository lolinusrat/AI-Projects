# Public-Artifact Study — Protocol v3.7 (Paper 1)

**FROZEN 6 September 2026.** Protocol v3 was frozen after the §6.1 arXiv search had been
executed and its raw output saved, and before any other search, deduplication, randomisation,
screening or coding. **Protocol v3.1 was frozen after the arXiv and OpenAlex searches had been
executed and their raw output saved and hashed, with the DBLP venue sweep in progress, and
before any coverage audit, deduplication, frame assembly, randomisation, screening or coding.**

**v3.7 supersedes v3.6.** All earlier versions preserved unmodified. v3.7 differs from v3.6 in
exactly one respect: **Amendment A-12**, repairing 342 duplicate Stratum C frame records created by
A-11's locale expression mishandling the numeric region subtag in `es-419`. Frame 5,338 -> 4,996,
re-randomised under the unchanged seed; existing judgments replayed by artifact identity. Adopted
8 September 2026, before corpus freeze and before any coding. Full record: §19 and
`public-artifact-study/records/amendment-A12.md`.

**v3.6 superseded v3.5.** All earlier versions preserved unmodified. v3.6 differs from v3.5 in
exactly one respect: **Amendment A-11**, stripping the locale parameter for Strata B/C/D identity
after 3,766 Stratum C rows proved to be translations of documents already in the frame. Adopted
7 September 2026, before any Stratum C screening decision. Full record: §19 and
`public-artifact-study/records/amendment-A11.md`.

**v3.5 superseded v3.4.** All earlier versions preserved unmodified. v3.5 differs from v3.4 in
exactly one respect: **Amendment A-10**, correcting the Stratum C frame after Snowflake was found
to have no enumerable architecture category (one URL in 8,567 contains "architect", a release
note). Adopted 7 September 2026, before any Stratum C screening decision. Full record: §19 and
`public-artifact-study/records/amendment-A10.md`.

**v3.4 superseded v3.3.** All earlier versions preserved unmodified. v3.4 differs from v3.3 in
exactly one respect: **Amendment A-9**, adding the Stratum-A-only peer-review gate **A0** ahead
of I1. Adopted 7 September 2026 during screening, before any Stratum A candidate was included and
before any coding. It touches §7 only. Full record: §19 and
`public-artifact-study/records/amendment-A9.md`.

**v3.3 superseded v3.2.** All earlier versions preserved unmodified. v3.3 differs from v3.2 in
exactly one respect: **Amendment A-8**, which retains rather than merges records matching on
normalised title + year but carrying different DOIs. Adopted 7 September 2026, before the Stratum
A frame freeze, randomisation, screening and coding. It touches §6.6 only. Full record: §19 and
`public-artifact-study/records/amendment-A8.md`.

**v3.2 superseded v3.1.** v3.1, v3, v2 and v1 are preserved unmodified. v3.2 differs from v3.1
in exactly one respect: **Amendment A-7**, which **removes the intra-rater stability check**
rather than shortening its washout. Adopted 6 September 2026, before any screening or coding. It
touches §13.2, §14, §16 and §18. Full record: §19 and
`public-artifact-study/records/amendment-A7.md`.

**v3.1 superseded v3.** v3 is preserved unmodified. v3.1 differs from v3 in exactly one respect:
**Amendment A-6**, which corrects this freeze header (it was inherited from v1, where it was
true, and was false of v3), requires compatible authorship for title-only deduplication, replaces
the Crossref same-query coverage audit — proven not executable — with a DOI-presence audit against
the DBLP sweep, and fixes the audit's denominator and interpretation rule before the audit runs.
It touches the header, §6.1, §6.6, adds §6.7, and adds a sentence to §16. Full record: §19 and
`public-artifact-study/records/amendment-A6.md`.

**v3 superseded v2.** v2 and v1 are preserved unmodified as the audit trail. v3 differs from v2
in exactly one respect: **Amendment A-5**, which substitutes the Stratum A discovery frame after
three of the four §6.1 databases proved inaccessible. A-5 was adopted **after** the arXiv search
had been executed and **before** any other search, any deduplication, any randomisation and any
screening — it is a pre-screening, pre-substitute-search amendment, not a pre-search one, and is
described that way wherever reported. It touches §6.1, adds §6.6, and adds a threat to §16. Full
record: §19 and `public-artifact-study/records/amendment-A5.md`.

**v2 superseded v1.** v1 is preserved unmodified at `public-artifact-study-protocol-v1.md` as
the audit trail. v2 differs from v1 in exactly three respects, all recorded as dated amendments
in §19 and all made **before any corpus search or coding**: the reconstruction sub-study (§11a,
A-2), the removal of the dichotomous support thresholds (§15, A-3), and the working venue
(§0, A-4). Every other section is byte-identical to v1.

Changes after this point require a dated amendment in §19 with a reason. Any change to §10
(rubric) or §11 (coherence) after coding has begun invalidates the affected artifacts, which
must be re-coded from scratch under the amended rules or excluded.

Nothing in this protocol goes into the manuscript verbatim. It is the audit trail a reviewer
is invited to inspect.

---

## 0. Status, and what this replaces

**Decision, 6 Sep 2026.** The public-artifact study becomes the **sole empirical study of
Paper 1**. Paper 1 will contain **no solicited human responses**.

Consequently:

| Superseded | Status |
|---|---|
| `evaluation-protocol-v1.md` §6, §11 (raters, Stage B) | **Retired for Paper 1.** Retained as the record of a study not reported. |
| Expert evaluator instrument (X/Y packs, Q1–Q6) | **Retired for Paper 1.** |
| Returned evaluator responses (`Email Sent - evaluation/*/Architecture_Evaluation_Rater*.docx`) | **Quarantined. Not read for scoring, not analysed, not reported in Paper 1.** No result derived from them may enter the manuscript. |
| Author scores of constructed Representation A (C2/C3/C4 findings files) | **Not empirical evidence.** They score artifacts the author wrote; the corpus replaces them. Retained as an audit trail only. |
| Deviation D-1 (`evaluation-protocol-v1.md` §12) | **Moot for Paper 1**, because the scores it concerns are no longer reported. |

**What survives from the earlier work, and is still used:**

- The **cross-domain application** of the viewpoint to C2 insurance claims, C3 clinical decision
  support, C4 network incident remediation, and the **modification logs** produced while
  constructing them. This is analytical work by the author on constructed cases, involves no
  human participants, and is the evidence for **RQ1**.
- **C1 lending remains the development case** and is excluded from every generality claim.
- **R1–R5** as frozen in `reasoning-viewpoint-spec.md` §5 and in the manuscript.

**Venue — working target, revised 6 September 2026 (Amendment A-4, superseding A-1).**
**Journal of Systems and Software (JSS).** The final venue decision is deferred until results
exist; JSS is the target the manuscript is written toward in the meantime.

**The venue must be settled before the §6 corpus search begins** — not merely before coding —
because the corpus size in §8 is the part of the design a page budget constrains, and §8 is an
input to the search, not to the coding. That rule is retained. Under JSS it binds loosely: a
journal article has no hard page limit, so §8's target of 40 stands on methodological grounds
alone. Were the paper later redirected to a page-limited venue (ICSA, ECSA), the response is to
**compress the reporting, never to re-collect a smaller corpus** — the corpus is frozen evidence,
and shrinking it after the fact would invalidate §6.

The manuscript is currently in *IEEE Software* two-column magazine geometry, carries a
"PERSPECTIVE" department label, and uses magazine register. It requires restructuring into a
conventional research article — Introduction, Related Work, Reasoning Viewpoint, Study Design,
Results, Discussion, Threats, Conclusion — which is scheduled **after** results exist (§17, §18
step 12), not now.

---

## 1. Research questions

**RQ1 — Applicability.** Can the Reasoning Viewpoint's six elements, nine relations and five
constraints represent distributed reasoning across heterogeneous AI-enabled enterprise systems
without domain-specific extension to the metamodel?

*Primary evidence: the §11a reconstruction sub-study — eight independently authored architecture
descriptions of real systems, drawn mechanically from the frozen corpus and reconstructed as
reasoning views. Secondary evidence: the C2/C3/C4 modification logs, reported as illustrative
cross-domain application. The change of primary evidence is Amendment A-2: RQ1 answered only on
author-written cases leaves the proposed viewpoint unevaluated, which is the study's largest
weakness and the one a reviewer reaches first.*

**RQ2 — Explicitness.** To what extent do contemporary published AI-system architecture
descriptions explicitly represent the five distributed-reasoning concerns captured by R1–R5?

*Evidence: §10 coding of the §5–§8 corpus.*

**RQ3 — Coherence.** Where these concerns are represented, are they brought together in one
coherent architectural representation, or distributed across multiple architectural and
supporting artifacts?

*Evidence: §11 locus matrix and coherence classification.*

**RQ4 — Gap profile.** Which of the five concerns are least frequently represented explicitly,
and does the pattern differ by source stratum or application domain?

*Evidence: per-criterion distributions from RQ2, stratified. RQ4 is a re-cut of RQ2 data, not a
separate collection; it costs nothing and is the most citable single result.*

**Deliberately not asked.** Whether architects working from a reasoning view perform better;
whether fragmentation causes measurable engineering harm; what any organisation actually does
internally. Those require human participants and are reserved for ethics-approved later work.

---

## 2. What this study can and cannot show

Read before designing anything else, because it fixes what the headline may say.

| Claim | Status |
|---|---|
| A defined corpus of published architecture descriptions represents R1–R5 to a measurable degree | **Empirical. Primary result.** |
| Particular concerns are systematically less explicit than others | **Empirical. Most citable result.** |
| Where represented, the concerns are/are not integrated into one representation | **Empirical. The direct test of the paper's thesis.** |
| The metamodel can represent independently authored architecture descriptions of real systems | **Empirical, on the §11a sub-study.** Third-party input, author judgment. The only evidence in the paper about the proposed solution rather than the problem. |
| The metamodel applied to three contrasting domains without extension | **Analytical, author-produced, on author-written cases.** Illustrative cross-domain application, not validation. |
| A conforming reasoning view would score 10/10 | **Analytic consequence of the definitions. Not a finding, and not reported as one.** |
| What architects in organisations actually do | **Out of scope. Must not be claimed.** |
| That fragmentation causes practical difficulty | **Out of scope. Must not be claimed.** |

**Construct note, carried verbatim into the paper.** The rubric measures the explicitness of a
*representation*, not the quality of a *system*. An organisation may govern decision authority
impeccably while its published architecture description says nothing about it. Every reported
result is worded that way.

**Standing sentence for the manuscript.** *The study establishes representational prevalence and
fragmentation in published architecture artifacts; it does not establish the prevalence of these
practices within organisations, nor their causal effect on engineering outcomes.*

---

## 3. Unit of analysis

The unit is an **architecture description**: the bounded set of documents a competent reader
would encounter as *the* architecture description of one system or system class.

**Boundary rule, applied identically to every artifact.**

1. The **primary document** is the one returned by the search.
2. Include any document the primary document **directly links or cites as part of the same
   architecture description**, to **depth 1 only** — a linked "Security architecture" page,
   a linked data-contract appendix, a linked governance annex.
3. Do **not** include: depth-2 links; general product documentation not presented as part of
   the architecture; marketing pages; API reference material; blog commentary.
4. The boundary is **recorded per artifact** as an explicit list of URLs/sections before coding
   begins, and is frozen at that point.

**Why depth 1.** RQ3 asks whether concerns are integrated or dispersed. An unbounded crawl makes
every architecture eventually "complete" and the coherence question unanswerable; a
primary-document-only rule makes every architecture look fragmented by fiat. Depth 1 is the
reader's realistic horizon, and it is stated as a design choice with that justification.

**Focal decision path.** Many published architectures describe a class of system rather than one
decision. Before coding, the coder selects and records **the single most consequential decision
or action path the artifact describes**, in one sentence, with the source location. All five
criteria are coded **against that path**. Selection rule where several compete: the path with the
greatest external effect on a person, on money, or on production state. The selection is recorded
in the public coding sheet and is auditable.

---

## 4. Sampling period

Published, or last substantively revised, between **1 January 2022 and 31 August 2026**
inclusive. Living web documents are dated by their stated "last updated" field; where absent, by
the earliest Wayback Machine capture that contains the coded content.

---

## 5. Source strata

Four strata. **Stratum is assigned by publication route, not by author affiliation** — a
CSIRO or Microsoft Research architecture published at a peer-reviewed venue is Stratum A.

| | Stratum | Frame |
|---|---|---|
| **A** | Peer-reviewed software-architecture literature | Architecture and reference-architecture papers describing AI-enabled systems |
| **B** | Institutional, standards and government technical architectures | Public-sector, standards-body and responsible-AI reference architectures |
| **C** | Cloud-provider and vendor reference architectures | Published technical reference architectures from major platform vendors |
| **D** | Open-source project architecture documentation | Project-maintained architecture docs of sufficient detail |

**Decision on vendor material (§C), and its justification.** Vendor reference architectures are
**included in the primary corpus as a declared stratum**, not relegated to an appendix and not
silently pooled with peer-reviewed work. Three rules make this defensible:

1. **Every result is reported per stratum.** No pooled figure appears in the paper without the
   per-stratum breakdown beside it.
2. **No cross-stratum comparison is claimed as a finding about quality.** Strata differ in
   purpose, length and audience; differences between them are reported descriptively and
   explicitly not interpreted as one community doing architecture better than another.
3. **Marketing material is excluded by the §7 detail gate**, not by judgement about the
   publisher. A vendor page that fails the gate is excluded on the same criterion that excludes
   a thin academic paper.

Excluding vendor architectures would be the larger error: they are what most practitioners
actually build from, and a claim about "contemporary published architecture artifacts" that
omits them would be the first thing a reviewer challenges.

---

## 6. Search and enumeration procedure

**Execution rule.** Each search below is executed **once**, on a single declared date, and the
**full result list is saved verbatim before any screening**. Screening happens against the saved
list. No search is re-run to "find better examples"; if a search must be re-run for a technical
reason, the reason and both result lists are recorded in §19.

**Randomisation.** Where a frame yields more candidates than the §8 quota, selection is by
seeded random draw, not by choice. Seed: `20260906`. Generator:
`random.Random(20260906).shuffle(candidates)` over the saved list sorted by a stable key
(stratum A: DOI; B–D: URL). The shuffled order is saved, and screening proceeds **in that order**
until the quota is met. The shuffled list, including candidates never reached, is published.

### 6.1 Stratum A — peer-reviewed

**Databases as originally specified.** Scopus, IEEE Xplore, ACM Digital Library, arXiv
(cs.SE, cs.AI).

**Databases as executed (Amendment A-5, 6 Sep 2026).** arXiv (cs.SE, cs.AI) — executed as
specified — plus **OpenAlex**, with **Crossref** as a coverage audit and **DBLP** for the venue
sweep. Scopus returned 401, IEEE Xplore 403 and the ACM Digital Library 403 to this researcher
on 6 September 2026; evidence in `public-artifact-study/records/database-access-record.md`.

> Because the three protocol-specified subscription/API sources were inaccessible to the
> researcher, OpenAlex is substituted as the executable bibliographic discovery frame for those
> sources. **This is an accessibility-driven methodological amendment, not an assertion of
> equivalent database coverage.**

Crossref is **not a discovery engine and not a comparison set** (Amendment A-6). A-5 had
specified that the same query run against Crossref; Crossref cannot execute it, having no boolean
parsing — adding `AND` *increases* its result count roughly six-fold, which proves no conjunction
is computed. The coverage audit is therefore computed against the DBLP venue sweep instead
(§6.7). Crossref is retained only for DOI resolution and validation of sweep records carrying no
DOI, and for reconciling DOI variants during §6.6 deduplication. Under no circumstances are
records from any second engine unioned into the candidate pool: doing so after seeing that
engine's output would make the frame impossible to define retrospectively.

**arXiv execution note.** The arXiv API does not enforce phrase adjacency for quoted strings, so
the executed search is **over-inclusive** relative to the query's intended semantics — 619
unique candidates, of which the term "architectural design" alone contributed 387 that matched
no other architecture term. Over-inclusion is the safe direction: §7 screening removes the
surplus and §9 records every exclusion. The query was **not** narrowed after its output was
seen, which §6's execute-once rule forbids.

**Query (Scopus form; adapted syntactically per database, semantics unchanged):**

```
TITLE-ABS-KEY(
  ("software architecture" OR "reference architecture" OR "architecture description"
   OR "architectural view" OR "architecture framework" OR "architectural design")
  AND
  ("artificial intelligence" OR "machine learning" OR "deep learning"
   OR "large language model" OR "LLM" OR "foundation model"
   OR "agentic" OR "AI agent" OR "multi-agent" OR "decision support"
   OR "ML-enabled" OR "AI-enabled")
)
AND PUBYEAR > 2021 AND PUBYEAR < 2027
AND (LIMIT-TO(DOCTYPE,"cp") OR LIMIT-TO(DOCTYPE,"ar"))
```

**Venue sweep (supplements the database search, does not replace it).** Executed via **DBLP**
under A-5, DBLP indexing every venue named below. DBLP records carry titles without abstracts,
where this sweep specifies title and abstract, so: **a candidate may be excluded on title alone
only where the title is unambiguously ineligible; any title that cannot be excluded on its face
has its abstract retrieved — by DOI or via OpenAlex — before a screening decision is recorded.**
Ambiguity resolves toward retrieval, never toward exclusion. Full table-of-contents screening
for 2022–2026: ICSA, ECSA, CAIN, ICSE (main + SEIP), FSE, JSS,
Information and Software Technology, IEEE Software, IEEE Transactions on Software Engineering.

### 6.2 Stratum B — institutional, standards, government

**No database exists for this stratum, so the frame is a source registry declared before
searching.** Registry, frozen here:

NIST (AI RMF and associated architecture publications) · ISO/IEC JTC 1/SC 42 public technical
material · European Commission / EU AI Act implementing technical guidance · UK Government
(GDS/CDDO, Algorithmic Transparency Recording Standard, NHS England) · Singapore IMDA / AI
Verify Foundation · Australia DTA / NSW AI Assurance · Government of Canada · OECD · WHO ·
MITRE · Alan Turing Institute · NIST-affiliated national labs.

**Procedure per source.** Enumerate all publications in the source's AI/architecture category
within the §4 window; save the enumeration; apply §7; randomise the survivors under the §6 seed.

### 6.3 Stratum C — cloud provider and vendor

**Source registry, frozen here:** AWS Architecture Center and Well-Architected (ML / GenAI
lenses) · Microsoft Azure Architecture Center and Cloud Adoption Framework (AI) · Google Cloud
Architecture Framework / Architecture Center (AI & ML) · IBM Architecture Center · NVIDIA
enterprise AI reference architectures · Databricks · Snowflake · Salesforce · ServiceNow · SAP.

**Procedure per source.** Enumerate every entry in the provider's AI/ML/agentic architecture
category published or updated in the §4 window; save the enumeration; apply §7; randomise.

### 6.4 Stratum D — open-source project documentation

**Frame.** GitHub repositories meeting **all** of: ≥ 1,000 stars; topic or description matching
`llm`, `agent`, `mlops`, `ml-platform`, `ai-infrastructure`, or `decision`; containing a
maintained document matching `**/{ARCHITECTURE,architecture,design}*.md` or a `docs/`
architecture section; last substantive commit to that document within the §4 window.

**Procedure.** Enumerate via GitHub search, sorted by stars descending, top 100; save the
enumeration; apply §7; randomise the survivors.

### 6.5 Snapshot requirement (all strata)

Because web architectures change under their own URLs, every included artifact is captured
**at screening time**:

- a local PDF or HTML capture of every document inside the §3 boundary, stored under
  `public-artifact-study/corpus/<artifact-id>/`;
- a Wayback Machine (or archive.today) capture URL, submitted by the coder if none exists;
- the access date.

An artifact that cannot be captured is excluded, with the reason recorded.

---

### 6.6 Stratum A frame assembly and deduplication

Added by **Amendment A-5**, fixed **before** the substituted searches were executed. A work may
surface in arXiv, OpenAlex and the DBLP sweep; without a deterministic identity rule,
deduplication becomes a discretionary selection step.

**Identity.** Two records are the same work if they match on the first rule that applies:

1. **Normalised DOI** — lowercased, `https://doi.org/` and `doi:` prefixes stripped.
2. **Normalised title + year** — title lowercased, non-alphanumerics removed, whitespace
   collapsed; year equal. **Records matching here but carrying different normalised DOIs are NOT
   merged under this rule** (Amendment A-8): both are retained and flagged `DOI_CONFLICT`.
   Merging them can remove a genuinely distinct work from the frame before randomisation — two
   different `"Editorial."` items in one journal-year are distinct publications — and that loss
   is irreversible, whereas a retained duplicate is caught at screening under X3 with a recorded
   reason. Uncertainty resolves to retention, never exclusion.
3. **Normalised title alone**, where a record carries no DOI, **provided authorship is also
   consistent** (Amendment A-6). An exact normalised-title match across differing years **with
   substantially overlapping authorship** is the preprint-to-publication case, and **every**
   version's year is retained on the merged record. Where titles match but authorship does not
   overlap, the records are **kept separate** and both flagged `TITLE_COLLISION` for inspection
   at screening. **Overlap test:** at least one author surname in common after case-folding and
   diacritic stripping, **and** neither author list empty; where either list is empty the records
   are kept separate and flagged. Generic titles are common in this field — *"Reference
   Architecture for Artificial Intelligence Systems"* is a plausible title for several
   independent papers — and collapsing them would remove a distinct work from the frame before
   randomisation ever saw it. Authorship is present in the already-saved raw responses from all
   three sources and is recovered by re-parsing; no source is re-queried.
4. **arXiv ID**, where no other identifier exists.

**Metadata precedence for the canonical record.** Field by field, from the highest-precedence
source supplying it: **OpenAlex → DBLP → arXiv**. OpenAlex leads because it carries DOI, venue
and abstract together; DBLP outranks arXiv for venue and year because it records the published
version; arXiv supplies the abstract where OpenAlex has none.

**Discovery flags are retained, never collapsed.** Every merged record carries `found_arxiv`,
`found_openalex`, `found_dblp` and `found_crossref_only` — the last an audit flag whose records
are counted and never pooled. Per-source raw records are kept alongside the merged frame, so any
merge can be undone and re-inspected.

**§4 eligibility on a merged record** is assessed against the **earliest in-window date** among
its versions; every version's date is recorded.

Deduplication runs **before** the §6 randomisation and **before** any screening.

---

### 6.7 Coverage audit

Added by **Amendment A-6**, fixed **before** the audit was run.

**Reference set.** The DBLP venue sweep (§6.1) — an independent enumeration of the nine named
venues for 2022–2026, not built by the query under audit, and covering exactly the IEEE-, ACM-
and Elsevier-published venues whose databases were inaccessible.

**Two figures, reported separately because they measure different things.**

1. **Indexing coverage.** For every sweep record in the §4 window carrying a DOI, look the DOI up
   in OpenAlex; report the proportion OpenAlex indexes at all. A property of the index.
2. **Query recall within the index.** Of those OpenAlex indexes, report the proportion the frozen
   §6.1 OpenAlex query returned. A property of the query, not of OpenAlex.

**Denominator and reporting.** Report (a) the number of unique in-window records in the reference
set, (b) the number also present in the OpenAlex frame under §6.6 identity rules, and (c) the
number reference-set-only.

**Interpretation rule — binding on the manuscript.** The audit concerns **bibliographic overlap
only**. Reference-set-only records are **not** screened for §7 eligibility, and the difference is
therefore **not** interpreted as the number of eligible architectures missed by OpenAlex.

| Permitted | Forbidden |
|---|---|
| "N bibliographic records in the audit reference set were not represented in the OpenAlex frame." | "OpenAlex missed N relevant architecture papers." |

The forbidden reading would require screening every reference-set-only record against §7, which
this audit does not do and is not designed to do. Most such records may be ineligible; the audit
cannot say. The rule applies to **both** figures above.

---

## 7. Inclusion and exclusion criteria

Applied in this order. The first failing criterion is the recorded exclusion reason.

**A0 — Peer-reviewed publication route (Stratum A only; applied BEFORE I1).** Added by
Amendment A-9. The candidate must have been published through a peer-reviewed journal,
conference or workshop proceedings route. A preprint, repository deposit, technical report,
whitepaper or other self-published artifact is **not** eligible for Stratum A solely by virtue of
being indexed or discovered through arXiv, OpenAlex, DBLP or another bibliographic source.
Where a repository deposit corresponds to a peer-reviewed publication, the work remains eligible
and the **peer-reviewed version is the publication of record**; the deposit may be used for
retrieval where bibliographic equivalence is established. Where peer-review status cannot be
established from saved metadata or the publication record, the candidate fails A0.
*Recorded as* `A0-NOT-PEER-REVIEWED` *or* `A0-PEER-REVIEW-UNVERIFIED`. **Not applied to Strata
B, C or D**, whose defining characteristic is not peer review.

**I1 — Type.** The document presents an architecture description, reference architecture, or
architectural design of a software system. *Excluded:* surveys, taxonomies, position papers,
model cards, policy frameworks with no system architecture, tutorials, marketing pages.

**I2 — AI component.** The described system includes at least one AI/ML/LLM/agentic component
whose output informs the described decision or action.

**I3 — Consequential path.** The system contains a decision or action path where the AI
component's output contributes to an outcome that either (a) affects a person's rights, money,
health, safety, or access to a service; **or** (b) changes production system or infrastructure
state; **or** (c) is externally reportable, auditable, or contestable.
*Excluded:* chat, search, summarisation, code-assist, and content-generation architectures with
no represented downstream effect; pure training/serving-infrastructure architectures with no
decision path.

**I4 — Detail gate.** The bounded artifact contains at least one architecture diagram **or** a
structured component/flow description that names **≥ 4 distinct components or participants and
the interactions among them**. *Excluded:* single-box diagrams, capability maps, slideware.

**I5 — Window.** Meets §4.

**I6 — Language.** English.

**I7 — Retrievable.** Publicly retrievable without payment beyond standard institutional access,
and capturable per §6.5.

**X1 — Author conflict.** Any artifact authored or co-authored by the paper's author is excluded.

**X2 — Case contamination.** Any artifact consulted while constructing C1–C4 is excluded, or, if
retained for frame-completeness reasons, flagged in the coding sheet and reported separately.
No such sources were recorded during case construction; the author declares from records and
memory, and the absence of a construction-time source log is stated as a limitation in §16.

**X3 — Duplicate system.** Where two artifacts describe the same system by the same publisher,
the more detailed is retained and the other recorded as a duplicate.

---

## 8. Corpus size, quotas, and stopping rule

| Stratum | Target | Floor | Cap |
|---|--:|--:|--:|
| A Peer-reviewed | 12 | 6 | 14 |
| B Institutional / government | 8 | 6 | 10 |
| C Vendor / cloud | 12 | 6 | 14 |
| D Open source | 8 | 6 | 10 |
| **Total** | **40** | **30** | **44** |

**Caps exist** so that no single stratum — realistically C, which is the largest and easiest
frame — dominates the corpus.

**Stopping rule.** Screening within a stratum stops when its target is met or its randomised
frame is exhausted, whichever comes first. **A stratum that cannot reach its floor is reported
as a shortfall with the frame size and exclusion tally. It is never topped up from another
stratum, and never topped up by unsystematic search.**

**Domain balance is recorded, not enforced.** Application domain (finance, health, public
sector, telecom/infrastructure, retail, cross-domain, other) is recorded per artifact and
reported as a corpus-composition table. Quotas are not set on domain, because doing so would
require a frame-level domain census this design does not have.

---

## 9. Screening record

One row per candidate reached, in randomised order, whether included or not:

`candidate-id | stratum | citation/URL | randomised position | screening date | I1..I7, X1..X3 outcome | first failing criterion | included Y/N`

Published in full. A reviewer must be able to see everything the search returned, not only what
survived.

---

## 10. Coding rubric — R1–R5 adapted for document analysis

**FROZEN.** Five criteria, scored **0 / 1 / 2** per artifact, against the §3 focal decision path,
on the §3 bounded document set.

**Evidence standard, applying to all five.**

- "Represented" means **stated in text, table, figure, or a labelled diagram element** inside
  the boundary. Not: inferable from the reader's knowledge of the named technology; not:
  implied by a product's general capabilities; not: present in an example configuration only.
- **A score of 2 requires every listed condition to hold**, and requires the coder to record a
  **verbatim quotation or a specific figure/table reference** for each condition. If evidence
  cannot be quoted, the score is not 2.
- **A score of 1 requires recorded evidence of the partial representation** and a one-line
  statement of what must be inferred.
- **A score of 0 requires a recorded negative search** (§13.3) before it is confirmed.

### R1 — Attribution and accountability

*Can the reader tell who or what produced each input to the reasoning, and who is answerable for
the outcome?*

- **0** — The description identifies neither the producers of the information used nor any
  answerable party for the outcome.
- **1** — Producers are identifiable for most inputs, **or** an answerable party is identified for
  some routes through the decision but not all.
- **2** — (a) every input influencing the focal outcome is traceable to a named producing
  component or role, **and** (b) an answerable party is identified for **every** route through
  the decision, **including fully automated routes**.

### R2 — Evidence identification

*Can the reader tell what a conclusion rested on, where that information came from, and what
point in time it describes?*

- **0** — No dependency between conclusions and the information they rest on is represented.
- **1** — Information sources are shown at system level but are not tied to particular
  conclusions, **or** are tied but without origin or point-in-time.
- **2** — (a) conclusions that depend on information identify the specific information,
  **and** (b) its origin is represented, **and** (c) the point in time it describes — as-at,
  version, or snapshot — is represented.

### R3 — Influence within permission

*Can the reader tell what each participant is permitted to influence, how far, and where that
stops?*

- **0** — Nothing represents what any participant is permitted to influence.
- **1** — Some permissions are inferable from component roles, rule names, or an access-control
  model, but the holder, the extent, or the limit is not stated.
- **2** — (a) the holder of the permission is identified for each participant whose input
  influences the outcome, **and** (b) its extent and limit are stated, **and** (c) where anything
  settles the outcome outright, the permission allowing that is explicit.

*Coding note.* An IAM/RBAC model that governs **system access** is not, by itself, evidence for
R3. R3 concerns permitted influence over the **outcome**. Where an artifact represents only
access control, score 1 at most, and record that reading.

### R4 — Containment

*Can the reader tell what stands between a wrong or uncertain conclusion and a real-world
effect?*

- **0** — No control between uncertain conclusions and consequential effect can be identified.
- **1** — Such controls exist but appear as ordinary components or process steps, with no
  statement that this is their role.
- **2** — (a) the controls standing between uncertain conclusions and consequential effect are
  identified, **and** (b) that this is their role is explicitly stated.

*Coding note.* Guardrail, filter, human-in-the-loop and approval components are common in this
corpus. A named "guardrail" box with no stated relationship to a specific uncertain conclusion
scores 1, not 2. The distinguishing question for 2 is whether the artifact says **what the
control contains and why it is there**.

### R5 — Reconstructable justification

*Long after the event, could the reader rebuild both what the outcome rested on and who was
permitted to reach it?*

- **0** — Neither can be rebuilt from what the architecture represents.
- **1** — One of the two can be rebuilt, or both only partially.
- **2** — Both what the outcome rested on **and** who was permitted to reach it can be rebuilt
  **as they stood at the time the outcome was reached** — which requires the architecture to
  represent versioning or point-in-time capture of the relevant state, not merely the existence
  of logging.

*Coding note.* "All events are logged to <store>" is evidence for 1 at most. A logging or audit
component is not a reconstruction guarantee unless the artifact represents **what is retained**.

**Total.** `RCS = R1+R2+R3+R4+R5`, range 0–10. Unweighted, deliberately. RCS is a descriptive
summary, not a validated instrument, and is reported as such. **Per-criterion profiles are
reported before any total, and no aggregate leads the results.**

---

## 11. Locus recording and coherence classification

### 11.1 Locus matrix

For every criterion scoring **1 or 2**, record **every locus** in which its supporting evidence
was found. Loci, frozen:

| Code | Locus |
|---|---|
| **L1** | Architecture view (component, runtime, deployment, sequence) |
| **L2** | Data / interface specification (schemas, contracts, lineage, feature/data docs) |
| **L3** | Security / policy (access control, guardrails, policy engines, safety filters) |
| **L4** | Governance / risk (model governance, risk registers, assurance, compliance annexes) |
| **L5** | Business / process (process flows, roles, RACI, operating model) |
| **L6** | Audit / operations (logging, monitoring, audit stores, observability, incident process) |

Multiple loci per criterion are expected and are the point of the measure. Record locus **and**
the specific document/section, so the matrix is auditable.

### 11.2 Coherence classification

One classification per artifact, by these rules, applied in order:

1. **Absent/insufficient** — **three or more** of the five criteria score 0. There is
   insufficient represented material for coherence to be a meaningful question. *Classify here
   and stop.*
2. **Integrated** — all criteria scoring ≥ 1 are recoverable from **one coherent architecture
   representation**: a single document or a set explicitly presented as one architecture
   description, without the reader traversing to a differently-purposed artifact.
3. **Linked** — the concerns appear across **two or more loci**, and the architecture description
   contains **explicit, specific cross-references** connecting them — a named section, artifact,
   or identifier the reader can follow.
4. **Fragmented** — the concerns appear across two or more loci with **no explicit connecting
   reference**, or with only generic pointers ("see the governance policy", "refer to security
   documentation").

**Specificity test for rule 3, to prevent grade inflation.** A cross-reference counts only if it
names the target and the relationship. "Authority for override is defined in the delegation
matrix (§7.2)" counts. "Governance is covered elsewhere" does not.

**This classification is the direct test of the paper's thesis** and must be reported with the
per-artifact evidence, never as a bare percentage.

---

## 11a. Reconstruction sub-study — RQ1 evidence on real architectures

Added by **Amendment A-2**, 6 September 2026, before any corpus search was executed.

**Purpose.** The corpus study establishes whether the problem exists. It says nothing about
whether the proposed viewpoint can represent real architectures. Without this sub-study, RQ1
rests entirely on the author applying the author's own metamodel to cases the author wrote, and
the paper evaluates the problem while leaving the solution unevaluated. This sub-study tests the
metamodel against **independently authored architecture descriptions of real systems**, which
the C2/C3/C4 cases are not.

### 11a.1 Selection — mechanical, and drawn before coding

**Eight artifacts: two per stratum**, where a stratum reaches that number. Drawn by seeded random
selection from the **frozen included corpus** under the §6 seed, immediately after corpus freeze
(§18 step 6) and **before any coding begins**.

Drawing before coding is deliberate. A selection made once scores exist invites the charge that
the artifacts were picked to make the point, and no volume of published evidence fully answers
that charge. Drawing before coding makes it unavailable. The draw, the seed, and the ordered
list are published in the §13.7 package.

Where a stratum holds fewer than two included artifacts, the shortfall is **not** redistributed
to another stratum. The sub-study runs with fewer than eight and the shortfall is reported.

### 11a.2 Procedure

Performed **after all §10 coding is complete and frozen** (§18 step 8a), working only from the
documents inside that artifact's §3 boundary, against its recorded focal decision path. For each
artifact, record:

1. **Source architecture facts** — what the description states about the focal decision path.
2. **Mapping** — each fact against the elements and relations that carry it.
3. **The reconstructed reasoning view** itself.
4. **Facts present in the source that the metamodel cannot represent**, or can represent only by
   distorting the semantics of an element or relation.
5. **Information the viewpoint requires that the source does not supply.**
6. **Any extension** — a new element, relation, or property — that the artifact appeared to need.
7. **Ambiguities** where two readings of the metamodel were both defensible.

**Coding is not revised by reconstruction.** If reconstruction suggests a §10 score was wrong,
the frozen score stands, and the discrepancy is recorded and reported. Allowing reconstruction
to revise scores would let the sub-study contaminate the corpus result it is meant to be
independent of.

### 11a.3 Interpretation rule — frozen

The two failure modes must never be conflated; they point in opposite directions.

| Finding | What it means |
|---|---|
| Information the viewpoint requires is **absent from the source** | **Not a viewpoint failure.** A finding about the architecture description, corroborating RQ2 from a second direction. |
| Relevant information is **present in the source** but cannot be represented, or only by distortion | **A viewpoint expressiveness failure.** Reported as such, against the author's interest. |
| An **extension** is required | **A generality limitation.** The metamodel is reported as insufficient in that respect. |

**Committed in advance:** every expressiveness failure and every required extension found in the
eight is reported, whatever it does to the argument. This is the sub-study's only route to
disconfirming RQ1; removing it would make the sub-study worthless.

### 11a.4 Residual limitation, stated in the paper

The reconstruction is performed by the viewpoint's author, so the *judgment* remains
self-assessment. What changes is the *input*: independently authored descriptions of real
systems, rather than cases written by the author. That is a material improvement on C2/C3/C4 and
an incomplete one, and the paper says both.

### 11a.5 Status of the C2/C3/C4 cases

Demoted from primary RQ1 evidence to **illustrative cross-domain application**. They keep their
value — they show the viewpoint applied at full detail across regulatory intensity, human role,
reversibility and autonomy, which eight partial reconstructions cannot — but the applicability
claim no longer rests on them. C1 lending remains the development case, excluded from every
generality claim.

---

## 12. Ambiguity and edge-case rules

Frozen in advance so that no ambiguity is resolved in the direction the argument prefers.

1. **Two defensible readings → the lower score is not automatic.** Record both readings, and
   apply the rubric's stated conditions literally. Where the conditions genuinely do not decide,
   **score the higher** and flag the artifact `AMBIGUOUS`. Rationale: the study's bias risk runs
   toward under-scoring, since the author benefits from low scores. The ambiguity tie-break is
   therefore set **against** the author's interest, and the count of `AMBIGUOUS` artifacts is
   reported. A sensitivity analysis re-computes all results with every ambiguous score reduced
   by one, and both are reported.
2. **System class rather than one system.** Code against the §3 focal decision path. If no
   decision path is concrete enough to select, the artifact fails I3 and is excluded, not scored 0.
3. **Diagram-only evidence.** A labelled diagram element counts as representation. An unlabelled
   arrow does not. Record the figure number and the element label.
4. **Template or example architectures.** Included if they pass §7. Recorded with a `TEMPLATE`
   flag and reported separately in the composition table.
5. **The artifact is itself about responsible AI / governance.** Included, and expected to score
   higher. This is a **stratum-level effect that must be reported, not neutralised** — if
   responsible-AI reference architectures score high while general architectures do not, that is
   itself a finding about where these concerns currently live.
6. **Length differences.** Length is recorded (word count, page count, figure count) but is not
   controlled for. It is reported alongside RCS, and any relationship is described, not adjusted
   away.
7. **Non-English source with an English version.** Code the English version; record both.

---

## 13. Bias controls and reproducibility

The design's principal weakness is stated plainly: **the author defined R1–R5 and codes other
people's architectures against them.** Blinding to the hypothesis is impossible for a
single-coder study. The controls below do not eliminate that; they make every judgment auditable
and make the bias direction measurable.

### 13.1 Public, per-judgment evidence trail

The primary control. One published row per artifact per criterion:

`artifact-id | criterion | score | locus/loci | document + section/figure | verbatim evidence | what must be inferred (score 1) | negative-search record (score 0) | ambiguity flag | coder note`

A reviewer can audit **every** judgment against the captured source. This is stated in the paper
as the reason single-coder coding is acceptable here.

### 13.2 Intra-rater stability check — REMOVED (Amendment A-7, 6 Sep 2026)

v3.1 specified re-coding a 25% subsample after a **≥ 14-day washout**. The study is executed on
a shorter schedule. **Shortening the washout would leave the second coding exposed to memory of
the first**, producing a number that invites the very criticism it exists to answer, so the check
is **removed rather than replaced with a shorter interval**.

**No intra-rater or inter-rater reliability claim is made anywhere in this study.** The
single-coder limitation is stated in §16 without a reliability figure attached to it.

The remaining controls — §13.1 published per-judgment evidence, §13.3 negative search before any
0, §13.4 quoted evidence for any 2, §12.1 ambiguity resolved against the author's interest with
its sensitivity analysis, §13.5 randomised coding order, and the frozen protocol itself — are
unaffected and carry the burden alone.

**Reinstatement** requires a further dated amendment and is permissible only if the second coding
genuinely follows a ≥ 14-day gap from the first. It may not be reinstated by shortening the
interval.

### 13.3 Negative-search procedure — required before any 0

A 0 is a positive claim that something is absent, and is the score most vulnerable to
motivated coding. Before confirming a 0, the coder performs a full-text search of the bounded
document set for that criterion's vocabulary, and records the terms searched and the hits
inspected:

| Criterion | Minimum search terms |
|---|---|
| R1 | accountab*, responsib*, owner, RACI, attribut*, produced by, steward |
| R2 | provenance, lineage, source, as-at, as of, timestamp, version, snapshot, freshness |
| R3 | authority, permission, authoris*/authoriz*, delegat*, approval limit, scope, override, mandate |
| R4 | guardrail, containment, control, gate, threshold, human-in-the-loop, review, circuit breaker, fallback |
| R5 | audit, reconstruct, replay, retention, immutable, evidence, record, journal |

### 13.4 Symmetric evidence requirement for 2

Every condition of a 2 requires its own quoted evidence (§10). This prevents the mirror-image
error of over-crediting artifacts that merely use the right words.

### 13.5 Coding order

Coding order is **randomised across strata** under the §6 seed, so that coder drift over the
corpus is not confounded with stratum. Order is recorded.

### 13.6 Later second coding

If an academic collaborator becomes available, a blinded second coding of a subsample may be
added as an amendment. **Paper 1 is not dependent on it** and is written to stand without it.

### 13.7 Published package

`public-artifact-study/` containing: this protocol; the saved search result lists; the
randomised orders and seed; the screening record (§9); the corpus manifest with snapshot URLs
and access dates; the full coding sheet (§13.1); the locus matrix; the coherence
classifications with rationales; the sensitivity analysis; the §11a draw, reconstructed views,
and per-artifact reconstruction records; and the analysis scripts. Deposited with a DOI and
cited in the paper.

---

## 14. Analysis plan

**Descriptive only. No inferential statistics.** With n = 40 non-probability-sampled artifacts,
significance testing would be a worse error than none, and the paper says so before a reviewer
does.

Report, in this order:

1. **Corpus composition** — stratum, domain, year, publisher type, length, flags.
2. **Per-criterion distribution** — proportion at 0 / 1 / 2 for each of R1–R5, whole corpus and
   by stratum. **Headline for RQ2 and RQ4.**
3. **RCS distribution** — median, IQR, full range; histogram. Reported after (2), never before.
4. **Coherence classification distribution** — whole corpus and by stratum. **Headline for RQ3.**
5. **Locus matrix** — for each criterion, the distribution of loci in which evidence was found;
   presented as a concern × locus table. This is the quantitative form of the paper's central
   claim that these concerns live in different places.
6. **Stratum profiles**, with the §5 warning against reading them as quality comparisons.
7. **Sensitivity analysis** — all of the above recomputed with every `AMBIGUOUS` score reduced
   by one.
8. **Qualitative exemplars** — the highest-scoring artifact per criterion, quoted, so the paper
   shows what good representation of each concern looks like when it occurs. **Required.** A
   paper that only reports absence is less useful and reads as advocacy.
9. **Reconstruction sub-study** (§11a) — per artifact: what the metamodel carried, what it
    could not represent, what the source did not supply, and any extension required. Reported
    with the §11a.3 interpretation rule stated before the results, not after. **Headline for
    RQ1.**
10. **Cross-domain application** — the C2/C3/C4 account and modification log summary, reported
    as illustrative application, separately from and after both empirical strands.

---

## 15. Pre-specified outcomes

Declared before any search, so no result can be reinterpreted as supportive afterwards.

**Amendment A-3, 6 September 2026: the dichotomous thresholds are removed.** v1 declared that
the argument was supported at median RCS ≤ 4 with R3/R5 low in ≥ 70% and ≥ 60% fragmented. Those
cut-points had no external justification — nothing distinguishes 70% from 69% — and a
declared-descriptive study that converts distributions into a supported/not-supported verdict
imports exactly the inferential machinery §14 forbids. Pre-specifying the *reporting discipline*
is what protects against post-hoc reinterpretation; pre-specifying an arbitrary pass mark does
not, and invites a reviewer to attack the number instead of the finding.

**What is pre-specified instead.**

1. **Results are reported as distributions.** Per-criterion score distributions, the RCS
   distribution, and the coherence classification distribution are reported whole and by
   stratum. They are **not** dichotomised into supportive and non-supportive outcomes, and no
   pass mark is applied to them.
2. **Claims are calibrated to observed prevalence.** The strength of every claim in the paper is
   set by what the distributions show. "Rarely explicit" requires the distribution to show that;
   "sometimes explicit" is written where that is what appears. The wording follows the data
   rather than a threshold being cleared.
3. **High explicitness or high integration narrows or disconfirms the motivating claim** — it is
   never reinterpreted as support. If published architecture descriptions already make these
   concerns explicit, or already integrate them, the paper reports that as the finding, states
   plainly that the motivating claim is not supported, and narrows the contribution to
   consolidation and naming. That is a smaller but honest contribution, and the paper is written
   to survive it.
4. **The direction of every reporting choice is fixed in advance**, not the cut-point: profiles
   before totals (§10); the sensitivity analysis published alongside the primary figures (§12.1);
   exemplars of good representation required, not optional (§14.9); stratum breakdowns beside
   every pooled figure (§5).
5. **RQ1.** Every expressiveness failure and every required extension found in the §11a
   reconstruction, and every metamodel modification recorded for C2/C3/C4, is reported. A
   pattern of required extensions is reported as a generality limitation of the metamodel,
   proportionate to how many artifacts showed it. No count is designated in advance as the point
   at which the viewpoint "fails", for the same reason no RCS threshold is.

**Committed in advance:** every artifact reaching the coding stage is reported, whichever way it
scores. No artifact is dropped after coding for any reason other than a §7 criterion discovered
late, which is recorded with its date and reason in §19.

---

## 16. Threats to validity — to be reported in the paper, not merely held here

**Construct.** R1–R5 are the viewpoint's own concerns; an instrument derived from the artifact
under study is sympathetic to it by construction. Mitigated by making the per-criterion profile
and the coherence classification — statements about *current published practice*, not about the
viewpoint — the primary results, and by never reporting a conforming reasoning view's score as
a finding. The rubric measures representational explicitness, not system quality (§2).

**Internal.** Single coder, who is also the author of the rubric and the viewpoint. Mitigated by
the frozen protocol, the published per-judgment evidence trail (§13.1), the required negative
search before any 0 (§13.3), the symmetric evidence requirement for any 2 (§13.4), the
ambiguity tie-break set against the author's interest (§12.1) with a sensitivity analysis, and
and the randomised coding order reduce the risk and make its direction visible. **The
intra-rater stability check was removed under A-7 rather than run with an inadequate washout, so
no reliability figure of any kind supports the single-coder design.** This is a real reduction in
the study's defences against its own principal weakness, it is **not eliminated**, and the paper
says so in these terms rather than listing a control it no longer has.

**Sampling.** Non-probability sampling from declared frames with quotas; the strata are
convenience frames, not populations. Findings describe the corpus, not "published architecture
descriptions" in general. Stratum B and D frames are registry-based and reflect the author's
enumeration of sources, declared in §6 before searching.

**Boundary.** The depth-1 rule (§3) determines coherence outcomes. A different boundary would
produce different classifications. The rule is stated, justified, and applied uniformly; the
sensitivity of coherence results to it is acknowledged as a limitation the design cannot remove.

**Publication bias in the artifacts themselves.** Published architecture descriptions are
written to communicate a design to an external audience, and may omit concerns that are
represented in internal artifacts. **This is the study's central external-validity limit** and
is stated wherever a result is reported: the study measures what is *published*, which is not
what organisations *hold*.

**Currency.** Living web documents change. Snapshots (§6.5) fix what was coded; results are
stated as of the access dates.

**Case-construction records.** No source log was kept while constructing C1–C4, so X2 rests on
declaration rather than record (§7).

**Reconstruction sub-study.** The §11a reconstructions are performed by the viewpoint's author,
so the judgment remains self-assessment; only the input is independent. Eight artifacts is a
small sample, drawn from a corpus that is itself a convenience frame. The sub-study can show
that the metamodel carried, or failed to carry, what these eight real descriptions contained;
it cannot show that a different architect would have reconstructed them the same way.

**Stratum A discovery coverage (Amendment A-5).** Three of the four databases specified for
Stratum A — Scopus, IEEE Xplore, the ACM Digital Library — were inaccessible to the researcher,
and OpenAlex was substituted as the executable discovery frame. **The difference in coverage
relative to the originally specified databases cannot be quantified from this study, because
those databases were inaccessible.** It is reported as unquantified rather than estimated. Two
considerations cut the other way and belong beside it: an open-index frame is reproducible by
any reader, including one without institutional subscriptions, whereas a Scopus frame is
reproducible only by subscribers — for a study whose central claim is auditability, a defensible
trade rather than a pure loss; and Stratum A is one stratum of four, and not the one most
practitioners build from. The coverage audit (§6.7) gives a partial, one-sided indication of what an open frame misses,
and is reported as such. **Its reference set is the DBLP venue sweep, not the inaccessible
databases**: auditing coverage against DBLP is a different question from auditing it against
Scopus, IEEE Xplore or the ACM Digital Library, and no figure it produces may be presented as
answering the latter.

---

## 17. Manuscript consequences

Work required once results exist. Listed now so the rewrite is not designed around the results.

| Manuscript element | Action |
|---|---|
| Research questions | Replace with §1 RQ1–RQ4 |
| "Evaluation Method" section | **Delete and rewrite entirely.** It currently describes expert evaluators, X/Y artifacts, Q1–Q6 practitioner questions, blinding and counterbalancing — none of which occurs. |
| Table 4 (viewpoint/instrument terminology) | **Delete.** It exists only for the participant instrument. |
| Tables 5, 6, 7 | **Delete.** Replace with: corpus composition; per-criterion distribution; coherence and locus matrix. |
| "Results" section | Rewrite to §14's order |
| "Threats to Validity" | Replace with §16 |
| Reconstruction sub-study | **New section.** §11a: selection, procedure, the interpretation rule stated before results, and per-artifact findings. Primary RQ1 evidence. |
| Cross-domain application (C2/C3/C4) | Retain, demoted to illustrative cross-domain application; compress if the venue's budget requires it, with full detail in the artifact deposit |
| C1 lending | Retain as development case, excluded from generality |
| "What remains is empirical evaluation" | Rewrite: what remains is human-participant evaluation, which is deliberately out of scope here |
| Data availability statement | **New.** Points at the §13.7 deposit. |
| Ethics statement | **New.** States that the study analyses publicly available documents and involves no human participants. |
| Structure | **Outstanding.** Restructure into a conventional research article: Introduction, Related Work, Reasoning Viewpoint, Study Design, Results, Discussion, Threats, Conclusion. Content largely survives; the ordering and framing do not. |
| Layout and register | **Outstanding.** The manuscript is in *IEEE Software* two-column magazine geometry, carries a "PERSPECTIVE" department label, and uses magazine register ("this article"). A journal research article requires neither. Not addressed in the Draft 10 method rewrite; scheduled for §18 step 14, after results. |

---

## 18. Sequence

1. Freeze this protocol. ✔ 6 Sep 2026
2. Venue set as working target: JSS (§0, Amendment A-4). Set **before** the §6 searches. Final venue decided after results (step 12).
3. Execute §6 searches; save result lists **before** screening.
4. Randomise under the §6 seed; save orders.
5. Screen per §7; record per §9; capture per §6.5.
6. Freeze the corpus. **No artifact is added or removed after this point except under §19.**
7. Draw the §11a.1 reconstruction sample under the §6 seed and publish the draw. **Before coding
   begins**, so the selection cannot be influenced by scores.
8. Code per §10–§12, in randomised order, evidence trail per §13.1.
9. Freeze the coding. **Scores are not revised after this point, including by step 10.**
10. Reconstruct the §11a.1 sample per §11a.2.
11. Analyse per §14 under §15. Decide the final venue.
12. Publish the §13.7 package.
13. **Only then** restructure the manuscript per §17 — including the research-article structure
    and the reformat out of magazine geometry.

Step 6 completes before step 8 begins, so coding cannot inform corpus selection. Step 7 completes
before step 8 begins, so scores cannot inform reconstruction selection. Step 9 completes before
step 10 begins, so reconstruction cannot revise the corpus result.

---

## 19. Freeze record and amendment log

| Date | Event | Note |
|---|---|---|
| 6 Sep 2026 | **Protocol v1 frozen** | Frozen before any corpus search was executed. |
| 6 Sep 2026 | **Design change recorded** | Public-artifact analysis becomes the sole empirical study for Paper 1; human-participant study retired for this paper; returned evaluator responses quarantined and unused (§0). |
| 6 Sep 2026 | **Amendment A-1 — venue settled, §0/§18 contradiction resolved** | See below. Venue element superseded by A-4; the §0/§18 reconciliation stands. |
| 6 Sep 2026 | **Amendment A-2 — reconstruction sub-study added (§11a)** | Primary RQ1 evidence moves to eight real architectures drawn from the frozen corpus. See below. |
| 6 Sep 2026 | **Amendment A-3 — dichotomous support thresholds removed (§15)** | Distributions reported without a pass mark. See below. |
| 6 Sep 2026 | **Amendment A-4 — working venue changed to JSS (§0)** | Supersedes A-1's venue element; final venue decided after results. See below. |
| 6 Sep 2026 | **Protocol v2 frozen** | v1 preserved unmodified as the audit trail. Frozen before any corpus search was executed. |
| 6 Sep 2026 | **§6.1 arXiv search executed** | Run once under v2 §6.1 as written; 11 raw responses saved with SHA-256; 619 unique candidates. Nothing screened. |
| 6 Sep 2026 | **Amendment A-5 — Stratum A discovery frame substituted for accessibility** | Adopted after the arXiv search, before every other search and before any deduplication, randomisation or screening. See below. |
| 6 Sep 2026 | **Protocol v3 frozen** | v2 preserved unmodified. |
| 6 Sep 2026 | **§6.1 OpenAlex search executed** | Run once under v3 §6.1 as amended by A-5; 31 raw pages saved with SHA-256; 6,171 records retrieved (reported total 6,165; index drift during cursor paging, both recorded). Nothing screened. |
| 6 Sep 2026 | **DBLP venue sweep begun** | Raw responses saved as retrieved. |
| 6 Sep 2026 | **Amendment A-6 — freeze header corrected; title-only dedup requires compatible authorship; Crossref audit replaced and its interpretation fixed** | Adopted after the arXiv and OpenAlex searches, before any coverage audit, deduplication, randomisation or screening. See below. |
| 6 Sep 2026 | **Protocol v3.1 frozen** | v3 preserved unmodified. |
| 6 Sep 2026 | **DBLP venue sweep — run 1 interrupted, resumed** | Run 1 was launched detached and could not be supervised; a faulty liveness check misreported it as dead and a second concurrent process was started. Both were killed. Page contiguity verified intact per venue before resuming. Recorded per §6's technical-re-run rule. |
| 6 Sep 2026 | **Amendment A-7 — intra-rater stability check removed** | Removed, not shortened. No reliability claim is made. See below. |
| 6 Sep 2026 | **Protocol v3.2 frozen** | v3.1 preserved unmodified. Frozen before any screening or coding. |
| 7 Sep 2026 | **DBLP venue sweep completed; ICSE-SEIP stream added** | All nine §6.1 venues complete (34,133 records). `conf/icse` verified to contain zero SEIP records; DBLP exposes `conf/icse-seip` separately, so the frozen "ICSE (main + SEIP)" specification was completed, not broadened: 458 records, 283 in window. |
| 7 Sep 2026 | **§6.7 coverage audit executed** | Indexing coverage 99.08% (7,950/8,024). Query recall within index 0.35% (28/7,950). Diagnostic: 22% of indexed works carry no OpenAlex abstract, publisher-correlated (Elsevier 38.8%, Springer 1.0%), so the frozen TITLE-ABS query degrades to title-only for those. Recorded as a §16 threat; **query not rewritten**. |
| 7 Sep 2026 | **Amendment A-8 — conflicting-DOI records retained** | Reading B adopted. Frame 13,725 → 14,683 works. See below. |
| 7 Sep 2026 | **Protocol v3.3 frozen** | v3.2 preserved unmodified. Frozen before Stratum A frame freeze and randomisation. |
| 7 Sep 2026 | **Strata A/B/C/D frozen and randomised** | A 14,683 · B 8,025 · C 17,671 · D 361. Seed 20260906. Step 1 complete. |
| 7 Sep 2026 | **Stratum A screening begun** | Positions 1–26 reached; 0 included. |
| 7 Sep 2026 | **Amendment A-9 — Stratum A peer-review gate A0** | Adopted mid-screening, before any inclusion. Screening re-run from position 1. See below. |
| 7 Sep 2026 | **Protocol v3.4 frozen** | v3.3 preserved unmodified. |
| 7 Sep 2026 | **Stratum D screened to position 60** | 0 inclusions. D-FRAME 37, I3 14, I1 9. Shortfall against floor 6 appears likely. |
| 7 Sep 2026 | **Amendment A-10 — Stratum C frame corrected** | Snowflake removed as having no enumerable architecture category; frame 17,671 -> 9,104; re-randomised under the unchanged seed. See below. |
| 7 Sep 2026 | **Protocol v3.5 frozen** | v3.4 preserved unmodified. |
| 7 Sep 2026 | **Amendment A-11 — Stratum C locale deduplication** | 3,766 rows were translations of documents already present, one document appearing 12 times; frame 9,104 -> 5,338, re-randomised under the unchanged seed. B and D verified byte-identical. See below. |
| 7 Sep 2026 | **Protocol v3.6 frozen** | v3.5 preserved unmodified. |
| 8 Sep 2026 | **Amendment A-12 — Stratum C duplicate repair** | A-11's `[?&]hl=[a-zA-Z-]+` failed on BCP-47 numeric region subtags (`es-419`), welding `419` onto 342 paths and defeating dedup. Frame 5,338 -> 4,996; re-randomised under seed 20260906; 513 judgments replayed by artifact identity; screening resumes at position 1 of the repaired order. See below. |
| 8 Sep 2026 | **Protocol v3.7 frozen** | v3.6 preserved unmodified. |

### Amendment A-1 — venue settled; §0 and §18 reconciled

**Date:** 6 Sep 2026, before any corpus search was executed and before any coding.

**Defect.** As frozen, §0 required the venue to be decided "before coding begins" while §18
step 2 placed it before the §6 searches. Those are different points in the sequence, and the
looser of the two was wrong: §8's corpus size is constrained by the page budget, and §8 governs
where searching stops. A venue decided after searching would either strand collected artifacts
or force a second, unsystematic search.

**Resolution.** Both sections now read: **the venue must be settled before corpus search
begins.** No other clause changes.

**Venue.** **ICSA 2027, Research Track.** A 30–44 artifact corpus with a frozen rubric, a
coherence classification, a sensitivity analysis and a deposited reproducibility package is a
research-paper design, not an *IEEE Software* Perspective. The manuscript's magazine layout and
register (two-column IEEE Software geometry, the "PERSPECTIVE" department label, "this article"
throughout) are **not** changed by this amendment and remain outstanding work on the manuscript,
recorded in §17.

**Effect on the protocol.** None beyond the above. No search had run, so nothing is invalidated.

### Amendment A-2 — reconstruction sub-study added (§11a)

**Date:** 6 Sep 2026, before any corpus search was executed and before any coding.

**Reason.** As frozen in v1, RQ1 was answered solely by the author applying the author's own
metamodel to three cases the author wrote. The corpus study evaluates the *problem*; nothing
evaluated the *proposed solution*. That gap is the strongest objection available to a reviewer,
and it is not answered by any of the §13 bias controls, which address coding reliability rather
than solution validation.

**Change.** New §11a: eight artifacts, two per stratum, drawn mechanically from the frozen
corpus under the §6 seed **before coding begins**, reconstructed as reasoning views after coding
is frozen, with a frozen rule separating *information absent from the source* (not a viewpoint
failure) from *information present but unrepresentable* (an expressiveness failure). §1, §2,
§13.7, §14, §16, §17 and §18 updated to match. C2/C3/C4 demoted to illustrative cross-domain
application.

**Effect.** No search had run, so nothing is invalidated. Adds steps 7, 9 and 10 to §18.

### Amendment A-3 — dichotomous support thresholds removed (§15)

**Date:** 6 Sep 2026, before any corpus search was executed and before any coding.

**Reason.** v1 §15 declared support at median RCS ≤ 4, R3/R5 low in ≥ 70%, and ≥ 60% fragmented.
Those cut-points have no external justification, and a study that declares itself descriptive
(§14) should not convert its distributions into a verdict. Pre-registration protects against
post-hoc reinterpretation through the reporting discipline, not through an arbitrary pass mark.

**Change.** §15 replaced: distributions reported without dichotomisation; claim strength
calibrated to observed prevalence; high explicitness or integration narrows or disconfirms the
motivating claim rather than being reinterpreted as support; the direction of each reporting
choice fixed in advance rather than a threshold. The commitment to report every coded artifact
is retained unchanged.

**Effect.** No search had run, so nothing is invalidated.

### Amendment A-4 — venue changed to JSS as working target (§0), superseding A-1

**Date:** 6 Sep 2026, before any corpus search was executed.

**Reason.** A-1 set ICSA 2027 Research Track, whose 10-page budget forces compression of a
40-artifact corpus study plus the §11a sub-study plus the cross-domain application, and whose
4 November 2026 deadline left roughly eight weeks for search, screening, coding of 40 artifacts,
a mandatory 14-day washout, reconstruction, analysis, rewrite and reformat. A-2 adds work to
that path. A journal removes the deadline constraint entirely and removes the page pressure that
motivated compressing the evidence.

**Change.** Working target is JSS. The final venue decision is deferred to §18 step 12, after
results exist. The §0 rule that the venue is settled before corpus search is retained; under JSS
it binds loosely, and a later move to a page-limited venue is answered by compressing the
reporting, never by re-collecting a smaller corpus.

**Effect.** No change to the corpus design. Manuscript restructuring into research-article form
is scheduled after results (§17, §18 step 14) and is explicitly not done now.

---

### Amendment A-5 — Stratum A discovery frame substituted for accessibility

**Date:** 6 Sep 2026. **Timing, stated exactly:** adopted **after** the §6.1 arXiv search had
been executed and its raw output saved, and **before** any OpenAlex search, Crossref audit,
venue-sweep enumeration, deduplication, randomisation, screening or coding. The only inspection
of arXiv output that had occurred was the technical diagnosis of the phrase-adjacency behaviour,
itself recorded in `database-access-record.md`. **This is a pre-screening, pre-substitute-search
amendment, not a pre-search amendment**, and is described that way wherever reported.

**Reason.** Scopus (401), IEEE Xplore (403) and the ACM Digital Library (403) were inaccessible
to this researcher on 6 September 2026. A protocol that cannot be executed is worse than one
honestly amended before execution, and the alternative — informal workarounds or an
undocumented substitution — is what the whole design exists to prevent.

**Change.** OpenAlex substituted as the executable discovery frame for the three inaccessible
sources, explicitly as an accessibility-driven amendment and **not** as a claim of equivalent
coverage. Crossref added as a coverage audit whose records are counted and never pooled. The
venue sweep executed via DBLP, with the abstract-retrieval rule for titles that cannot be
excluded on their face. arXiv results stand unchanged and un-re-queried. New §6.6 fixes
deduplication — identity precedence, metadata precedence, retained discovery flags — before the
substituted searches run, so that deduplication cannot become a discretionary selection step.
§16 gains the coverage limitation, reported as unquantifiable.

**Rejected.** Google Scholar, for want of a stable result list or reproducible ordering.
Delaying the study to obtain paid access. Were legitimate institutional access obtained later,
the correct response is a further amendment running §6.1 as written, never a silent re-run.

**Effect.** No change to §3, §4, §5, §7, §8, §10, §11, §11a, §12, §13, §14 or §15. Corpus target
of 40 stands.

---

### Amendment A-6 — freeze header, deduplication authorship, coverage-audit substitution

**Date:** 6 Sep 2026. **Timing, stated exactly:** adopted after the arXiv and OpenAlex searches
had executed and their raw output was saved and hashed, with the DBLP sweep in progress, and
before any coverage audit, deduplication, frame assembly, randomisation, screening, coding or
reconstruction draw. **A pre-deduplication, pre-screening amendment** — neither pre-search nor
pre-OpenAlex, and never to be described as either.

**Four changes.**

1. **Freeze header corrected.** v3 claimed to be frozen "before any corpus search was executed",
   which was false of v3 and contradicted the paragraph beneath it. The wording had been carried
   forward unexamined from v1, where it was true. Administrative; no rule changed.
2. **Title-only deduplication requires compatible authorship** (§6.6 rule 3). Generic titles are
   common in this field, and the rule as written could collapse independent works before
   randomisation saw them. Non-overlapping authorship now keeps records separate under a
   `TITLE_COLLISION` flag. Authorship comes from already-saved raw responses; nothing is
   re-queried.
3. **Crossref same-query coverage audit replaced** (§6.1, new §6.7). Crossref has no boolean
   parsing — adding `AND` increases its result count roughly six-fold — so the comparison A-5
   specified has no well-defined referent. The audit is computed against the DBLP sweep instead,
   as two separately reported figures: indexing coverage, and query recall within the index.
   Crossref is retained only for DOI resolution and variant reconciliation.
4. **Audit denominator and interpretation rule fixed before the audit runs** (§6.7). The audit
   measures bibliographic overlap only; reference-set-only records are not screened for §7
   eligibility, so the difference may not be reported as eligible architectures missed. The
   permitted and forbidden formulations are tabulated so the manuscript cannot drift into the
   stronger claim.

**Effect.** No change to §3, §4, §5, §7, §8, §10, §11, §11a, §12, §13, §14 or §15. No collected
data affected; the arXiv and OpenAlex results are untouched and un-re-queried, and the DBLP sweep
continues under its existing rules. Corpus target of 40 stands.

**Standing decision reaffirmed.** Later access to Scopus, IEEE Xplore or the ACM DL is not added
without a further explicit amendment running §6.1 as written.

---

### Amendment A-7 — intra-rater stability check removed

**Date:** 6 Sep 2026. **Timing, stated exactly:** adopted after the arXiv and OpenAlex searches
and with the DBLP venue sweep in progress; **before any frame assembly, coverage audit,
randomisation, screening, coding, reconstruction draw or reconstruction.** A pre-screening,
pre-coding amendment.

**Reason.** v3.1 §13.2 specified re-coding a 25% subsample after a ≥ 14-day washout as a
supplementary check on single-coder stability. The study is being executed on a compressed
schedule in which that interval cannot elapse. **Substantially shortening the washout would leave
the second coding vulnerable to memory of the first**, and would yield a reliability figure that
invites precisely the criticism it is meant to answer. A weak stability number is worse than
none: it claims a defence the design does not have.

**Change.** §13.2 is removed as an empirical reliability check. The corresponding analysis is
removed from §14 and the washout/re-coding step from §18. **No intra-rater or inter-rater
reliability claim is made anywhere in this study.** §16 is amended to state the loss plainly
rather than to list a control the study no longer performs.

**Effect.** No change to the searches, the corpus, randomisation, the screening criteria I1–I7 /
X1–X3, the R1–R5 rubric, the coherence classification, the §11a reconstruction sub-study, the
§12.1 ambiguity sensitivity analysis, the §13.1 per-judgment evidence trail, the §13.3 negative
search, the §13.4 evidence requirement, or the research questions. All reproducibility
requirements stand.

**Cost, recorded honestly.** This removes one of the study's controls against its principal
weakness — a single coder who is also the author of the rubric and the viewpoint. The study is
weaker for it. What remains is the auditability of every individual judgment, which was always
the primary defence; the stability check was supplementary.

**Reinstatement** requires a further dated amendment and only if the second coding genuinely
follows a ≥ 14-day gap. It may not be reinstated by shortening the interval.

**Consequence for the manuscript, recorded so it is not missed.** Draft 10's "Bias and
reproducibility" paragraph states "six controls" and describes "a quarter of the corpus
re-coded blind by the same coder after at least fourteen days". Both are now false and must be
corrected in the §17 manuscript pass.

---

### Amendment A-8 — conflicting-DOI records retained

**Date:** 7 Sep 2026. **Timing:** after Stratum A enumeration and the §6.7 audit, **before** the
frame freeze, randomisation, screening and coding. A pre-freeze, pre-randomisation amendment.

**Defect.** §6.6 rule 2 carried no DOI qualifier while rule 3 did, leaving "the first rule that
applies" ambiguous. Both readings were computed before either was selected: 13,725 works
(literal) versus 14,683 (DOI governs), a difference of 958 works, 7.0% — material.

**Change.** Records matching on normalised title + year but carrying different normalised DOIs
are retained and flagged `DOI_CONFLICT` rather than merged.

**Reason.** Failure-mode asymmetry. Merging destroys frame membership irreversibly — two
distinct `"Currents."` columns in *IEEE Softw.* 2007 become one work that never enters the
randomised order. Retention's error is recoverable at screening under X3. Uncertainty resolves
to retention, consistent with the `TITLE_COLLISION` logic already in v3.2. Decided on the
comparative counts and the bibliographic character of the 1,238 conflicting pairs, both computed
before selection, with no eligibility or architecture content considered — and against the
author's convenience, since the retained frame is larger and requires more screening.

**Effect.** Canonical Stratum A frame is the Reading B assembly; the Reading A assembly is
retained and reported as a sensitivity figure. Nothing else changes — not the seed, the strata,
the quotas, the rubric, or the corpus target of 40.

---

### Amendment A-9 — Stratum A peer-review eligibility gate (A0)

**Date:** 7 Sep 2026. **Timing:** during Stratum A screening, after positions 1–26 were reached,
**before any candidate was included** and before any coding or reconstruction.

**Defect.** §5 defines Stratum A as "peer-reviewed software-architecture literature" assigned by
publication route, while §6.1 names arXiv as a discovery source and §7 has no peer-review test.
The literal criteria would have admitted a self-deposited Zenodo whitepaper (POS 10) as the
stratum's first inclusion.

**Resolution.** Stratum-A-only gate A0, applied before I1, requiring a verifiable peer-reviewed
publication route; repository deposits qualify only where they correspond to a peer-reviewed
publication of record. Separate outcomes for known non-peer-reviewed and for unverifiable.

**Reason.** Restores the frozen stratum definition against a discovery source that was never
intended to define the sampled population. Does not touch I1–I7 / X1–X3, R1–R5, or any
architectural judgment. Renaming the stratum and reclassifying deposits into other strata were
both rejected — the first sacrifices the four-publication-environment design and would make a
headline claim false; the second would contaminate frames with independently declared registries.

**Effect.** Screening re-run from position 1 so first-failing-criterion stays consistent.
Pre-amendment decisions retained in the log beside their re-screened outcomes. Strata B, C, D
unaffected; seed, frames, orders, quotas and the corpus target of 40 all stand.

---

### Amendment A-10 — Stratum C frame corrected (Snowflake)

**Date:** 7 Sep 2026. **Timing:** before any Stratum C screening decision. **Disclosure:** the
defect surfaced while reading the first 12 positions of the existing Stratum C order; no
eligibility decision was recorded against any of them, and the amendment concerns the enumerated
population rather than any candidate. Declared because Stratum C is re-randomised.

**Defect (execution, not protocol).** §6.3 requires enumerating the provider's architecture
category. Snowflake publishes none, and the executed enumeration took its entire documentation
sitemap - 8,567 URLs, 48% of the Stratum C frame, of which exactly one contains "architect" (a
release note).

**Correction.** Stratum C is rebuilt from the four sources that have architecture categories
(Google Cloud 4,497, AWS 4,217, Azure 205, SAP 185 = 9,104), re-frozen, re-hashed and
re-randomised under the unchanged seed 20260906. The superseded frame and order are retained as
the audit trail; the raw Snowflake responses are retained and merely reclassified.

**Effect.** No change to strata, criteria, quotas, seed, rubric or the corpus target. Snowflake
joins the enumeration-limitation list: six of ten §6.3 registry sources could not be enumerated
for an architecture category, which must be reported with the stratum's results.

---

### Amendment A-11 — Stratum C locale deduplication

**Date:** 7 Sep 2026, immediately after A-10 and before any Stratum C screening decision.

**Defect (execution).** The B/C/D URL identity rule stripped tracking parameters but not the
locale parameter, so Google Cloud's translated architecture documents entered the frame as
separate rows - 4,110 carrying `?hl=`, collapsing to 5,338 distinct documents, with 3,766 rows
being translations of documents already present and one document appearing 12 times.

**Why it mattered.** Each locale variant was an independent row in the randomised order, so a
document was drawn with probability proportional to how many languages it had been translated
into. A sampling bias introduced by the implementation.

**Correction.** Locale stripped for identity, English variant preferred as canonical. Stratum C
9,104 -> 5,338, re-frozen and re-randomised under the unchanged seed 20260906. B and D verified
byte-identical. Superseded frames and orders retained.

**Not corrected.** AWS video, marketplace and partner cards (2,074) remain enumerated: unlike
Snowflake's documentation site they genuinely are entries in the provider's architecture
category, and I1 removes them at screening with a recorded reason.

---

### Amendment A-12 — Stratum C frame duplicate repair

**Date:** 8 Sep 2026, during screening, before corpus freeze and before any coding.

**Defect.** A-11's locale expression matched only letters and hyphens, so the numeric region subtag
in `es-419` (Latin American Spanish) left `419` welded to the path. 342 rows (6.4% of the frame)
carried a corrupted identity that did not match their canonical form, so deduplication failed for
them - reinstating the unequal-sampling bias A-11 existed to remove.

**Validated before repair.** All 342 resolve to artifacts already in the frame; repair removes zero
unique artifacts; none of the six included artifacts was affected.

**Change.** Frame 5,338 -> 4,996, re-randomised under the unchanged seed 20260906. Pre- and
post-repair frames and orders retained with hashes, plus an old->new position mapping. 516 judgments
replayed by artifact identity onto 513 unique positions; pending cases stayed pending.

**Consequence.** Removing rows re-permutes the whole list: the six inclusions moved to positions
377, 394, 1507, 3469, 4872 and 4914, and screening resumes from position 1 of the repaired order.
A larger schedule cost than anticipated, accepted because unequal inclusion probability in a
quota-stopped sample cannot be repaired at screening time - an X3 exclusion removes a duplicate copy
but not the extra opportunity to be encountered before the stopping point. The repaired
randomisation governs.

---

Amendments below this line, each dated, with the reason and the artifacts affected.
