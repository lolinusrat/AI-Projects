# Public-Artifact Study — Protocol v1 (Paper 1)

**FROZEN 6 September 2026, before any corpus search was executed.**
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

**Venue — settled 6 September 2026 (Amendment A-1).** **ICSA 2027, Research Track.** The
folder and the current manuscript are shaped for *IEEE Software* (~4,500 words, magazine
register), which cannot carry a 30–44 artifact corpus, a formal coding rubric, a reproducibility
package and a full threats section. §14's reporting depth and §8's corpus size assume a research
-paper page budget.

**The venue must be settled before the §6 corpus search begins** — not merely before coding —
because the corpus size in §8 is the part of the design a page budget constrains, and §8 is an
input to the search, not to the coding. This supersedes the earlier wording of this paragraph
and aligns it with §18 step 2.

---

## 1. Research questions

**RQ1 — Applicability.** Can the Reasoning Viewpoint's six elements, nine relations and five
constraints represent distributed reasoning across heterogeneous AI-enabled enterprise systems
without domain-specific extension to the metamodel?

*Evidence: the C2/C3/C4 modification logs. Not answered by the corpus. Reported as analytical
application, never as an empirical test of the viewpoint's value.*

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
| The metamodel applied to three contrasting domains without extension | **Analytical, author-produced.** Reported as applicability, not validation. |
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

**Databases.** Scopus, IEEE Xplore, ACM Digital Library, arXiv (cs.SE, cs.AI).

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

**Venue sweep (supplements the database search, does not replace it).** Full table-of-contents
screening on title and abstract for 2022–2026: ICSA, ECSA, CAIN, ICSE (main + SEIP), FSE, JSS,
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

## 7. Inclusion and exclusion criteria

Applied in this order. The first failing criterion is the recorded exclusion reason.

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

### 13.2 Intra-rater stability check

A **25% random subsample** (n = 10 at target corpus size), drawn under the §6 seed, is re-coded
by the same coder after a **≥ 14-day washout**, with the first-pass scores sealed and unread.
Report exact agreement and linearly weighted κ with a confidence interval, described as
**intra-rater stability, not inter-rater reliability**. If weighted κ < 0.60, the rubric is
reported as insufficiently stable and all criterion-level findings are labelled provisional.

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
classifications with rationales; the sensitivity analysis; and the analysis scripts. Deposited
with a DOI and cited in the paper.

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
8. **Intra-rater stability** (§13.2).
9. **Qualitative exemplars** — the highest-scoring artifact per criterion, quoted, so the paper
   shows what good representation of each concern looks like when it occurs. **Required.** A
   paper that only reports absence is less useful and reads as advocacy.
10. **RQ1** — the C2/C3/C4 applicability account and modification log summary, reported as
    analytical application, separately from the corpus study, and after it.

---

## 15. Pre-specified outcomes

Declared before any search, so no result can be reinterpreted as supportive afterwards.

**Supports the paper's claim.** Median RCS ≤ 4; **and** R3 and R5 score 0 or 1 in ≥ 70% of
artifacts; **and** ≥ 60% classified Fragmented or Absent/insufficient.

**Partially supports.** Median RCS 5–6; or the explicitness pattern holds but ≥ 40% classify as
Integrated or Linked — in which case the claim narrows from "these concerns are not represented"
to "these concerns are represented but not integrated", and the paper's framing changes
accordingly.

**Disconfirms RQ2.** Median RCS ≥ 7. Contemporary published architecture descriptions already
make these concerns explicit; the central claim is unsupported, and this is reported as **the
finding**, not buried. The viewpoint's contribution then narrows to consolidation and naming —
a smaller but honest contribution.

**Disconfirms RQ3.** ≥ 50% classified Integrated. The fragmentation thesis fails, and the paper
reports it.

**Disconfirms RQ1.** Two or more of C2/C3/C4 required new elements or relations. The metamodel is
reported as domain-specific pending revision.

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
the intra-rater stability check (§13.2). **Not eliminated**, and the paper says so in these
terms.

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
| Cross-domain application (C2/C3/C4) | Retain and reframe as RQ1 applicability, reported as analytical application |
| C1 lending | Retain as development case, excluded from generality |
| "What remains is empirical evaluation" | Rewrite: what remains is human-participant evaluation, which is deliberately out of scope here |
| Data availability statement | **New.** Points at the §13.7 deposit. |
| Ethics statement | **New.** States that the study analyses publicly available documents and involves no human participants. |
| Layout and register | **Outstanding.** The manuscript is in *IEEE Software* two-column magazine geometry, carries a "PERSPECTIVE" department label, and uses magazine register ("this article"). ICSA 2027 requires conference formatting and research-paper register. Not addressed in the Draft 10 method rewrite; scheduled separately. |

---

## 18. Sequence

1. Freeze this protocol. ✔ 6 Sep 2026
2. Venue settled: ICSA 2027 Research Track (§0, Amendment A-1). Settled **before** the §6 searches, because §8's corpus size depends on the page budget.
3. Execute §6 searches; save result lists **before** screening.
4. Randomise under the §6 seed; save orders.
5. Screen per §7; record per §9; capture per §6.5.
6. Freeze the corpus. **No artifact is added or removed after this point except under §19.**
7. Code per §10–§12, in randomised order, evidence trail per §13.1.
8. Washout ≥ 14 days; re-code the subsample per §13.2.
9. Analyse per §14 against §15.
10. Publish the §13.7 package.
11. **Only then** rewrite the manuscript per §17.

Step 6 completes before step 7 begins, so coding cannot inform corpus selection.

---

## 19. Freeze record and amendment log

| Date | Event | Note |
|---|---|---|
| 6 Sep 2026 | **Protocol v1 frozen** | Frozen before any corpus search was executed. |
| 6 Sep 2026 | **Design change recorded** | Public-artifact analysis becomes the sole empirical study for Paper 1; human-participant study retired for this paper; returned evaluator responses quarantined and unused (§0). |
| 6 Sep 2026 | **Amendment A-1 — venue settled, §0/§18 contradiction resolved** | See below. |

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

Amendments below this line, each dated, with the reason and the artifacts affected.
