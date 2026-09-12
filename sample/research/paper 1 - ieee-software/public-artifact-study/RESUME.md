# RESUME HERE — Paper 1 public-artifact study

**Last updated: 12 September 2026 (ninth session: ⭐ §17 DRAFT11 WRITTEN — `Software-Architecture-AI-Native-JSS-DRAFT11.src.md`, 10,522 words, full JSS structure, all 11 non-negotiables verified. Seven STALE passages from DRAFT10 that contradicted the amended protocol are fixed. Outstanding: citations, figures, JSS docx template, DOI substitution. Eighth session: ⭐ STEPS 11 AND 12 CLOSED — no further analysis before the rewrite. Protocol, corpus, coding, reconstruction, analysis and venue are all SETTLED and not to be reopened. Only the deposit and §17 remain. ⭐ ALL TEN §14 ITEMS PRODUCED · VENUE CONFIRMED (JSS) · §13.7 PACKAGE ASSEMBLED — only the DOI deposit and the §17 rewrite remain. ⭐ §14 ANALYSIS COMPLETE — `ANALYSIS.md`. ⚠ Two results demand attention: the §11.2 coherence classification is DEGENERATE (33/33 Integrated, structurally forced) and R4 is the corpus's STRONGEST criterion at 48%, which narrows the motivating claim. ⚠ New execution defect ED-2: §11 was never executed at coding; executed now, after the freeze. Earlier this session: ⭐ CODING FROZEN (§18 step 9) AND THE §11a.2 RECONSTRUCTION SUB-STUDY IS COMPLETE (§18 step 10) — all 8 reconstructed, `reconstruction/RECONSTRUCTION_RECORD.md`. Ten viewpoint expressiveness failures and two generality limitations found and reported, per §11a.3's advance commitment. ⚠ Execution defect **ED-1** stands: coding order was not randomised across strata. Next is §18 step 11, analysis per §14 under §15.)** Read this first. Everything is reconstructable from files on
disk; nothing depends on a chat session.

**Objective (set by the author):** get Paper 1 submission-ready fast. Prof. Gill asked for one or
two published papers before progressing the PhD discussion, so publication is priority 1.
Working venue **JSS** (A-4); final venue decided after results.

---

## 1. Governing documents

| | |
|---|---|
| **Protocol in force** | `../public-artifact-study-protocol-v3.7.md` |
| Superseded, preserved | v1, v2, v3, v3.1, v3.2, v3.3, v3.4, v3.5, v3.6 — **never edit a frozen version; create the next** |
| Amendments A-1 … A-15 | `records/amendment-A*.md` and §19 of each version |
| Execution clarification EC-1 | `records/execution-clarification-EC1-screening-evidence.md` |
| Execution clarification EC-2 (Stratum D instrument corrections) | `records/execution-clarification-EC2-stratum-D-instrument-corrections.md` |
| Execution clarification EC-3 (**how §7 applies to ATRS records — governs Stratum B**) | `records/execution-clarification-EC3-ATRS-records.md` |
| Execution clarification EC-4 (**§6.5 capture failure vs I7 — governs Stratum A**) | `records/execution-clarification-EC4-capture-failure-vs-I7.md` |
| Execution clarification EC-5 (**what establishes the A0 peer-review route — governs Stratum A**) | `records/execution-clarification-EC5-A0-evidence.md` |
| **EC-6 (A0 venue continuity — FROZEN 10 Sep 2026, before A closes)** | `records/execution-clarification-EC6-A0-venue-continuity.md` |
| **EC-7 (the I3 consequential boundary — FROZEN 10 Sep 2026, before adjudication)** | `records/execution-clarification-EC7-I3-consequential-boundary.md` |
| **A-16 (A-15's human-validation implementation withdrawn; frozen sample retained for a model-based consistency audit)** | `records/amendment-A16.md` |
| **A-15 human screening validation** (design frozen; sample NOT yet drawn) | `records/amendment-A15.md`, `human-validation/draw_validation_sample.py` |
| Human checking sheet (regenerable) | `REVIEW.md` ← `make_review.py` |
| **CODING FROZEN (§18 step 9) — 11 Sep 2026** | `records/CODING_FROZEN.json` — the 33 frozen scores, integrity digests, descriptives, and the controls discharged |
| **Execution defect ED-1 (coding order not randomised across strata)** | `records/execution-defect-ED1-coding-order-2026-09-11.md` |
| **A-13 reconstruction draw — EXECUTED 11 Sep 2026, the eight are fixed** | `reconstruction/RECONSTRUCTION_SAMPLE.json` |
| **§14 ANALYSIS (§18 step 11) — 11 Sep 2026** | `ANALYSIS.md` |
| **§14 item 10 — cross-domain application + consolidated modification log** | `CROSS-DOMAIN-APPLICATION.md` |
| **VENUE DECISION — JSS confirmed** | `records/VENUE-DECISION-2026-09-11.md` |
| **§13.7 PACKAGE manifest + deposit checklist** | `PACKAGE.md`, `coding/CODING_SHEET_PUBLISHED.csv` |
| **§11 locus matrix + coherence (executed late, ED-2)** | `records/LOCUS_AND_COHERENCE.json`, `records/execution-defect-ED2-section-11-not-executed-2026-09-11.md` |
| **RECONSTRUCTION COMPLETE (§18 step 10) — 11 Sep 2026** | `reconstruction/RECONSTRUCTION_RECORD.md`, `reconstruction/views/*.json`, `reconstruction/RECONSTRUCTION_SUMMARY.json` |
| Execution record | `records/execution-record-2026-09-06.md` |
| A-12 position mapping | `records/A12-position-mapping.json` (old→new positions) |
| EC-1 audit | `records/EC1-audit-stratum-C.json` |

**Seed 20260906** everywhere. **Corpus target 40** (A 12 / B 8 / C 12 / D 8), floors 6, caps 14.

## 2. State — **CORPUS FROZEN v3 (FINAL), 11 September 2026. N = 33. Floor MET. Screening is over.**

`records/CORPUS_FROZEN.json` · **A 12 / B 8 / C 12 / D 1** · **three of four strata reached quota.**
Freeze v1 (N=28) preserved at `records/CORPUS_FROZEN_v1_pre-audit.json`.

| Stratum | target | achieved | stop | how it stopped |
|---|--:|--:|--:|---|
| A | 12 | **12** | 8393 | **quota met** (frame had been screened to 14,683; 4 later inclusions displaced per §8/A-12) |
| B | 8 | **8** | 2224 | **quota met**, after resuming from 2053 under A-18 |
| C | 12 | 12 | 766 | quota met |
| D | 8 | **1** | 361 | **frame exhausted — shortfall, reported and never topped up** |

**33 is the maximum the design could have produced** given Stratum D's exhausted frame (A-14 records
the ceiling as 33). The floor of 30 is met on a corpus that reached quota in every stratum whose
frame permitted it.

### How it got here — the full chronology to report

`pre-audit freeze (v1, N=28)` → `blinded consistency audit` → `audit-detected defects` →
`A-17 corrective adjudication (v2, N=31)` → `A-18: B's stopping event invalidated, A's stop probed`
→ **`final freeze (v3, N=33)`**

- **A-17** resolved 15 recovered MDPI artifacts (9 included), the 7778/10200 identity, and removed
  B-459 and B-1586 at I4. Reopening was triggered by an **independently detected execution defect**,
  not by the floor.
- **A-18 Part 1** resumed Stratum B because A-17's removals meant B's stopping condition — eight
  eligible artifacts — **had never been satisfied at 2052**. 172 further positions screened;
  **B-2179** (One Login genuine presence assurance, the strongest I4 record in the stratum) and
  **B-2224** (Salix fraud-risk Copilot, **marginal**) brought B to 8 at position 2224.
- **A-18 Part 2** probed A's stop: only position 27 gained a new route, and it excluded at I1, so
  **A's stop holds at 8393**.

### ✔ The A-13 allocation was recomputed at draw time — SPENT, draw executed

A-13 allocates up to two per stratum, freed slots reallocated in descending eligible stratum size,
ties by fixed stratum order. On **this** corpus (A 12, B 8, C 12, D 1): D supplies 1, freeing one
slot; A and C tie at 12, and fixed stratum order puts **A** first. **Allocation = A 3, B 2, C 2,
D 1.** The earlier figure of A 2 / B 2 / C 3 / D 1 was computed against A=7 and is **superseded** —
A-13 requires computing it at draw time, which is exactly why. **This was executed on 11 Sep 2026**
(`reconstruction/RECONSTRUCTION_SAMPLE.json`, commit `bae943d9`) and the draw's own derivation
records the same allocation. Nothing further to recompute; do not re-draw.

> ### ▶ NEXT ACTION — **DRAFT11 exists. Remaining: citations → figures → hostile review → JSS formatting**
>
> **§17 first full pass is DONE:** `Software-Architecture-AI-Native-JSS-DRAFT11.src.md` (10,522 words).
> Structure per §17: Introduction · Related Work · Reasoning Viewpoint · Study Design · Results ·
> Discussion · Threats · Conclusion, plus Reproducibility / Ethics / Acknowledgment / References.
> All 11 non-negotiables from the brief below verified present. Plan and stale-passage inventory:
> `../SECTION17-REWRITE-PLAN.md`.
>
> **⚠ DRAFT10 contained SEVEN passages that contradicted the amended protocol** — it predates A-3,
> A-7 and A-13. All fixed in DRAFT11; see the plan for the inventory. The two most dangerous were a
> claimed **intra-rater stability check that A-7 removed**, and the **old dichotomous pass-marks that
> A-3 removed**. Either would have been a false statement about the method.
>
> **Remaining before submission, in order:**
>    ~~1. Citations~~ — **DONE 12 Sep 2026**, `../CITATION-AUDIT-2026-09-12.md`. All 14 DOI/arXiv
>    references verified live against Crossref and arXiv: **zero fabricated, zero wrong years,
>    volumes or page ranges**. Three new neighbours found and cited (N8 agent-harness corpus study,
>    N9 five-plane runtime governance, N10 CEDAR-42001); reference list now 24. Boundary strengthened
>    with an explicit design-time/runtime sentence. **Still outstanding: confirm the ACM CSUR article
>    number for [13]; convert to JSS/Elsevier bibliography style; cite the deposit DOI.**
> ~~2b. Worked view + practitioner framing~~ — **DONE 12 Sep 2026.** §3.3 worked Reasoning View
>    (**Figure 4**, from the frozen spec §7 lending instance, laid out as the metamodel's two
>    converging paths), §3.4 "When to use a reasoning view" incl. when NOT to, and §6.6 correspondence
>    table — framed as **correspondence, NOT derivation**, since the metamodel was specified before
>    the corpus search. `make_figure4.py`.
>
> ~~2. Figures~~ — **DONE 12 Sep 2026.** `make_figures.py` builds Fig 2 (explicitness by stratum)
>    and Fig 3 (locus heatmap) as **.pdf + .svg vector plus 600 dpi .png**, grayscale-readable, with
>    build-time assertions against `CODING_FROZEN.json` and `LOCUS_AND_COHERENCE.json` so a figure
>    can never silently disagree with the frozen record. Counts, never percentages — denominators
>    differ by criterion. Stratum D faded, marked "not comparable" (n=1). Captions stand alone.
>    **⚠ Source references the .png for docx embedding; swap to .pdf for JSS submission.**
>    **⚠ Tables 6 and 8 are now fully redundant with Figs 2 and 3** — every count appears in both.
>    Recommend retiring them in the polish pass and renumbering; deferred as a presentation call.
>
> ~~2b.~~ (superseded) **Figures** — Figure 1 carries over. Consider a locus-matrix figure (RQ3's headline) and a
>    reconstruction-conformance figure. Tables 1–10 are in place.
> ~~3. Hostile-reviewer pass~~ — **DONE 12 Sep 2026**, `../HOSTILE-REVIEW-2026-09-12.md`. No FATAL
>    objection survives as fatal. The two dangerous ones were **H1 circularity** (answered from the
>    score distribution itself: an instrument that manufactures gaps does not yield R4=48%, R1 never 0,
>    and a near-ceiling stratum) and **H2 the ED-1 confound** (the within-stratum drift diagnostic
>    ED-1 specified was finally run: no consistent signal, reported as weak evidence at n≤12).
>    Six fixes applied, incl. renaming the viewpoint's conformance constraints to **C1–C5** so they
>    stop colliding with the rubric's R1–R5. Residual irreparable risk: **H7 self-evaluation**.
>
> ~~3b.~~ (superseded) **Hostile-reviewer pass** — ask specifically: which sentence overclaims novelty? Could the R4
>    finding be dismissed as ordinary over-representation? Is the Containment Paradox a real finding
>    or an artefact of our own rubric? Does ED-1 sink the between-stratum comparison?
> 4. **JSS submission formatting** — `build_ieee_software.py` targets IEEE Software magazine
>    geometry and needs a JSS template before DRAFT11 produces a .docx.
> 5. **`[DOI]` substitution** once Zenodo mints it.
>
> **Do NOT reopen** the protocol, corpus, coding, reconstruction, analysis or venue.

> ### (superseded) NEXT ACTION — deposit → DOI → §17 rewrite
>
> **Steps 11 and 12 are CLOSED (author's direction, 11 Sep 2026).** Do **not** reopen the protocol,
> the corpus, the coding, the reconstruction, the analysis or the venue. No further analysis before
> the manuscript rewrite. No further experiments.
>
> **Path:** deposit package → obtain DOI → freeze and cite the deposited package → **§17 rewrite** →
> submission checks → JSS submission.
>
> **⛔ The archive is FROZEN — do not rebuild it.** A rebuild changes the hash even with identical
> content (gzip timestamp, tar mtimes), which would invalidate the sha256 the manuscript will cite.
>
> **§17 is NOT blocked on the DOI** (author, 12 Sep 2026). Rewrite now with a `[DOI]` placeholder in
> the reproducibility statement; substitute when Zenodo mints it.
>
> **Deposit archive is BUILT and verified:**
> `paper1-public-artifact-study-deposit-20260912.tar.gz`, **19.4 MB**, sha256
> `63ca88aa29d199d7760ecbfaece590c3cc55f6a76bad3fb71bacc3bc7e2bc2be`, 226 files, root
> `public-artifact-study/`. Sits beside the study directory. **The only remaining step is the Zenodo
> upload, which needs the author** — there is no browser or Zenodo credential available here. After
> the DOI is minted, record it in `PACKAGE.md` and here, then start §17.
>
> **Deposit:** local preparation is DONE — `protocol/` holds all ten protocol versions (v3.7 verified
> byte-identical), `__pycache__` stripped, no quarantined rater file anywhere. **One decision is
> outstanding and it is not mechanical: the deposit scope.** See `PACKAGE.md` — the tree is 673 MB
> including 176 MB of third-party PDFs, §13.7 asks only for the manifests (which already carry a
> per-file sha256 for all 42), and depositing the captures would republish copyrighted material.
> Recommended: deposit manifests + hashes, exclude the binary captures, and say so in the deposit
> description.

### ▶▶ §17 WRITING BRIEF — author's direction, 11 Sep 2026. Follow this, not earlier phrasings.

**The rewrite is RESULTS-LED, not proposal-led.** Build the paper around four claims:

1. **The concerns are systematically distributed across architectural loci.** (Locus matrix — mean
   1.94 loci per criterion-instance, 72% spanning ≥2, every artifact ≥2, cells empty by pattern.)
2. **Temporal evidence and reconstructable justification are particularly weak.** (R2: 29/33 at
   exactly 1, only 4 at 2. R5: the only criterion whose mean falls below 1.)
3. **Mandated schemas demonstrate that explicit representation can be DESIGNED INTO architecture
   descriptions.** (Stratum B: R1/R3/R4 near-uniformly 2 by template, R5 capped at 1 for all eight
   because the schema mandates nothing that carries point-in-time capture.)
4. **The Reasoning Viewpoint is structurally general but its first version has empirically exposed
   property-level limitations — especially `ContainmentBoundary`.**

**RQ1 must be framed as: _structural expressiveness held; descriptive richness did not._** The
structural vocabulary generalised; several **element specifications require enrichment**.

>  **Use this sentence (author's wording, preserved verbatim for the rewrite):**
>
> > **No evaluated case required a new metamodel element or relation; therefore, the pre-specified
> > structural disconfirmation condition was not met. However, ten distinct representational gaps
> > across eleven cases show that structural coverage does not imply representational completeness.**
>
> That is the posture for JSS: **neither "validated" nor a failed metamodel — structural generality
> accompanied by empirically exposed limitations**, with the Containment Paradox as the clearest
> design implication.
>
> ❌ **Never write that the metamodel is "validated" or "complete."** Ten distinct gaps across eleven
> cases — five found only through independently authored architectures — rule that out. Turning "no
> new element/relation" into "validated" is the single easiest way to lose this paper in review.

**`ContainmentBoundary` goes in Discussion / design implications, NOT merely Threats.** Four distinct
gaps and eight occurrences concentrated on one element is actionable design evidence. Make the
connection to the corpus result explicitly:

> **Containment was the strongest represented concern in the corpus (R4 = 2 for 48%), yet the
> proposed viewpoint's containment construct is its weakest representational element.** This is not a
> contradiction — it shows why an architecture viewpoint must represent more than the *location* of a
> containment boundary.

**Give it a named Discussion subsection** (author's direction): working title
**"The Containment Paradox: Commonly Represented, Insufficiently Expressed."** The framing is that
this **strengthens rather than rescues** the viewpoint:

> The empirical study says **architects already care about containment**; the reconstruction study
> says the **proposed architectural language needs a richer way to describe what those controls
> actually do**.

R4 is the strongest criterion at 48% fully explicit and highly uneven across strata, while
reconstruction showed `ContainmentBoundary` captures **position** but not the **semantics** of the
control — what it contains, when it acts, how it acts, how well.

**State the bidirectional instrument limitation explicitly; do not bury it:**

> **Rubric conformance does not establish viewpoint fidelity, and viewpoint conformance does not
> establish that all empirically observable reasoning properties are representable.**

Neither instrument can validate the other — which is unusually useful methodological evidence and
should be presented as a contribution, not an apology.

**§13.7 reproducibility statement — author's wording, use verbatim with the `[DOI]` placeholder.**
The archive is frozen and uploaded separately; the DOI is a mechanical substitution later and is
**not** to be written into `DEPOSIT_MANIFEST.json`.

> **Reproducibility package.** The study protocol and its superseded versions, corpus construction
> and screening records, corpus manifests, analysis scripts, frozen coding evidence, reconstruction
> records, and derived analysis materials are archived at Zenodo: **[DOI]**. Third-party source
> artifacts, extracted full text, and redundant raw retrieval payloads are not redistributed because
> source materials are subject to differing licences and terms of use. Corpus manifests instead
> record source URLs, access information, and cryptographic hashes supporting provenance,
> re-retrieval, and byte-level identity checking where the original source remains obtainable.

**Also carry into the rewrite (unchanged):** per-criterion profiles lead, no aggregate leads (§10) ·
**R4 is the corpus's strongest criterion at 48%, so the containment claim is NARROWED to unevenness,
not absence** · R1 never scores 0, so that claim narrows to answerability for the OUTCOME · the
coherence measure is **degenerate (33/33) and could not have been otherwise** — report it with its
cause, and let the locus matrix carry RQ3 · **§16 reports ED-1 and ED-2 in their own right** · the
sensitivity analysis has an **empty input** — say so and say why · never present R4 conformance as a
containment/safety claim · never present the corpus R5 result as evidence about the viewpoint's R5 ·
**no reliability figure anywhere** (A-7 removed §13.2).

### ✔ Venue — **JSS LOCKED 11 Sep 2026** (`records/VENUE-DECISION-2026-09-11.md`)

A-4 set JSS before the §6 searches and the results give no reason to move. No page limit, so the
disclosures this study owes — ED-1, ED-2, the degenerate coherence measure, the narrowed containment
claim, the both-directions conformance/fidelity finding — have room; a page-limited venue would
squeeze exactly them. Moving venue after seeing results would also look like venue-shopping, which
pre-registering the venue was meant to foreclose. **Accepted cost: JSS review is slow**, against a
stated objective of publishing fast. **LOCKED — do not revisit unless an EXTERNAL constraint changes:
a deadline, a publication requirement, or an unacceptable review-time trade-off.**

### ⚠ Execution defect ED-2 — §11 was never executed at coding (`records/execution-defect-ED2-section-11-not-executed-2026-09-11.md`)

§18 step 8 says "Code per **§10–§12**". Only §10 was executed. The **locus matrix (§11.1)** and the
**coherence classification (§11.2)** were skipped entirely and the omission survived the coding
freeze, because the freeze checked the scores it was freezing rather than all of what step 8 owed.
§14 items 4 and 5 — the RQ3 headline and "the quantitative form of the paper's central claim" —
were therefore unproducible, and **step 11 was blocked**.

Executed now from the **frozen evidence text only**; no score changed; completeness verified
mechanically (all 147 criterion-instances scoring ≥1 carry loci, none of the 18 zeros does).
**Residual cost, stated:** §11 done after the scores are known is not equivalent to §11 done during
coding, and coherence classification under rules 2–4 involved judgment exercised with the result in
view. §16 reports it beside ED-1. **Common cause with ED-1:** step 8 was executed as "apply the
rubric" rather than "execute §10–§12 under §13".

### ⚠ Execution defect ED-1 — coding order (`records/execution-defect-ED1-coding-order-2026-09-11.md`)

**Recorded at the freeze, detected from the protocol rather than from the result.** §13.5 and §18
step 8 require coding order **randomised across strata**, so that coder drift is not confounded with
stratum. Coding was instead executed in four contiguous stratum blocks — **C (12) → B (8) → D (1) →
A (12)** — and no randomised order was generated or saved.

**Stratum is therefore perfectly confounded with coding position**, and the study's headline result
is a stratum-level difference. Any monotone drift in how the rubric was applied across the corpus is
indistinguishable from the stratum effect in the between-stratum comparison.

- **Not repairable.** A recode now would be memory-contaminated — the exact ground on which A-7
  removed the washout check. The defect is permanent and is **reported, not repaired**.
- **§16 must report it in its own right**, not folded into the single-coder limitation; §15 must not
  present the between-stratum comparison without it.
- **Diagnostic available at §14, and it is not a repair:** within a stratum, coding position is not
  confounded with stratum, so within-stratum position against per-criterion score bears on drift
  directly. Specify it before running it, report it whichever way it falls, and state that a null is
  weak evidence at n≤12 per stratum.
- **Not claimed as a defence:** the score order does not follow the coding order (C first scores
  lowest, B second scores highest, A last scores in between), which is not simple drift's shape.
  That is an observation only and discharges nothing.

### ▶ Coding state — **COMPLETE AND FROZEN, 33 of 33**, `coding/CODING_SHEET.json`

Rubric is **frozen §10, R1–R5, 0/1/2**. A **2 requires every listed condition to hold with a
verbatim quotation per condition**; a **0 requires the recorded §13.3 negative search**. Bar-setting
precedents held steady against: **C-027** R1=2, **B-2007** R2=2, **C-022** R4=2, **A-7778** R5=2,
**A-32** R2=2. **No artifact was flagged `AMBIGUOUS`** — in every contested case the §10 conditions
decided, so the §12.1 tie-break was never reached and the sensitivity analysis it mandates has an
empty input. State that in §15 rather than leaving it unexplained.

| Artifact | R1 R2 R3 R4 R5 | RCS |
|---|---|---|
| A-7778 | 2 2 2 2 2 | **10** — the corpus's only full marks; also a flagged marginal inclusion |
| A-033 | 2 2 1 1 2 | **8** — an artifact *about* agentic accountability; top of A on R1/R2/R5, still 1 on containment |
| A-6337 | 1 1 2 2 2 | 8 |
| A-1804 | 2 1 1 2 1 | **7** — best R4 in the corpus, beside an unattributed "fire control authorization" |
| A-2515 | 1 1 1 2 1 | 6 |
| A-091 | 1 1 1 2 1 | 6 |
| A-32 | 1 2 0 1 1 | 5 — reconstruction designed in, yet still R5=1 because permission is absent |
| A-6889 | 1 1 1 1 1 | 5 |
| A-7120 | 1 1 2 1 0 | 5 |
| A-7858 | 1 1 0 1 1 | 4 |
| A-8171 | 1 1 0 2 0 | 4 |
| A-8393 | 1 1 1 1 0 | 4 |
| B-2007 | 2 2 2 2 1 | 9 |
| B-107, B-1155, B-1898, B-1915, B-2179, B-2224 | 2 1 2 2 1 | 8 each |
| B-2052 | 1 1 2 2 1 | 7 |
| C-027 | 2 1 1 1 1 | 6 |
| C-022 | 1 1 1 2 0 | 5 |
| C-070, C-464, C-628, C-706 | 1 1 1 1 1 | 5 each |
| C-009 | 1 1 1 0 1 | 4 |
| C-400 | 1 1 1 1 0 | 4 |
| C-445 | 1 1 0 2 0 | 4 |
| C-101, C-395 | 1 1 1 0 0 | 3 each |
| C-766 | 1 1 0 0 1 | 3 |
| D-356 | 1 1 1 0 1 | 4 |

### Final descriptives — **per-criterion first, per §10; no aggregate leads the results**

| | n | R1 | R2 | R3 | R4 | R5 | RCS mean |
|---|--:|--:|--:|--:|--:|--:|--:|
| **Stratum A** | 12 | 1.25 | 1.25 | 1.00 | 1.50 | 1.00 | **6.00** |
| **Stratum B** | 8 | 1.88 | 1.12 | 2.00 | 2.00 | 1.00 | **8.00** |
| **Stratum C** | 12 | 1.08 | 1.00 | 0.83 | 0.83 | 0.58 | **4.33** |
| **Stratum D** | 1 | 1.00 | 1.00 | 1.00 | 0.00 | 1.00 | **4.00** |
| **All** | 33 | 1.33 | 1.12 | 1.18 | 1.33 | 0.85 | **5.82** |

Score distribution across all 33: **R1** 0/22/11 · **R2** 0/29/4 · **R3** 5/17/11 ·
**R4** 5/12/16 · **R5** 8/22/3 (counts of 0 / 1 / 2).

**Patterns — now safe to write up, all 33 are coded.** Still hold them until the scores are frozen.

- **R2 is the corpus's flattest criterion and the finding is now unambiguous: 29 of 33 artifacts
  score exactly 1, none scores 0, and only four reach 2** (A-7778, B-2007, A-32, A-033). Every
  artifact ties *something* to *something*; almost none represents the point in time its evidence
  describes. **R2 has the lowest variance of the five and no floor cases at all** — a different
  shape of failure from R5, which fails outright eight times.
- **R5 is the corpus's weakest criterion (mean 0.85) and the only one whose mean falls below 1.**
  Eight artifacts cannot rebuild either half; only three reach 2. Reconstruction is where published
  architectures are thinnest, across every stratum.
- **Stratum B is uniformly high (mean 8.00, n=8) and uniformly capped at R5=1.** R3=2 and R4=2 for
  all eight; R1=2 for seven. The ATRS schema mandates the fields that carry R1/R3/R4 and mandates
  nothing that carries R5 — the score is a property of the template, which is the point. **B is the
  only stratum with zero 0s on any criterion.**
- **Stratum C is uniformly low (mean 4.33, n=12)**, per-criterion R1 1.08, R2 1.00, R3 0.83,
  R4 0.83, R5 0.58. **R2 = 1 for every single C artifact** — no vendor reference architecture ties a
  conclusion to its information with a point in time.
- **Stratum A is the widest-spread stratum: RCS 4 to 10, mean 6.00** — it contains both the corpus
  maximum (A-7778) and three artifacts at 4. Peer review does not produce a floor; it produces
  variance. Worth stating against the intuition that the peer-reviewed stratum would be uniformly
  better than the vendor stratum.
- **The C-400 / C-464 "stated role, wrong path" pattern**: a well-described control that does not sit
  between an uncertain conclusion and its effect scores 1, not 2. A-8171's emergency-stop circuit is
  the counter-case — cruder, but **on** the path, so 2. **A-033 is the third instance and the
  cleanest**: attestation, sanctions screening and fraud detection are all on the payment path and
  all framed against *wrongful acts*, never against a mistaken conclusion, so R4=1 despite the
  artifact naming agent interpretation error as a first-class failure mode.
- **R2=2 with R3=0 (A-32) is the exact inverse of the Stratum B profile** (R3/R4=2, R5=1). Worth a
  paragraph in the results.
- **The two highest-consequence paths in the corpus sit at opposite ends of containment.** D-356
  diagrams an LLM tool call reaching a live financial transaction with **nothing** on the path
  (R4=0); A-1804 routes a missile launch through a similarity floor, Petri net verification, a
  Monte Carlo semantic filter and a commander approval node (R4=2, the best-evidenced in the
  corpus). Consequence does not predict containment — **the artifact's own enumeration of its
  failure modes does**. A-1804 and the Stratum B records that score R4=2 share exactly that: a
  place in the document where the authors name what can go wrong and pair it with a control.
- **A-1804's R4=2 beside R3=1 is the sharpest single observation the coding produced.** An
  architecture that instruments the LLM four separate ways mentions "fire control authorization"
  once, as an example of an error a Petri net can catch, and never says who holds it.

**All three artifacts coded on 11 September 2026 (`A-033`, `A-091`, `A-1804`) are Stratum A** and
were treated identically to the other 30 — **the A-13 reconstruction sample was not consulted while
coding them** (author's direction: "Treat them identically to the other 25"). A-1804's flagged
marginal I1 was re-read at coding as required and **holds**: §3 constructs a full DoDAF architecture
description (AV-1, CV-2, CV-4, OV-1, OV-2, OV-4, OV-5b, OV-6a, OV-6b) plus a module architecture
with a declared I/O protocol in Appendix A, so its long §2 survey does not make it a survey paper.

### Carried limitations

- **Stratum D contributes 1 against a floor of 6.** Its frame of 361 was exhausted. This is the
  study's sharpest measured finding, not a gap to be repaired.
- **21 Stratum A capture failures remain, 10 of them BEFORE A's stop at 8393** — still `UNKNOWN`
  with respect to I1–I6, and still membership-relevant: a later browser retrieval that proves
  eligible would move A's stop earlier and displace current members.
- **Marginal inclusions to re-read at coding:** A-2515, A-1804, A-6337, A-8393, A-10769, A-13819
  (I1), **B-2224** — which is also a consistency pair with position 2270.

**Execution-order rules in force (author's direction, 9 Sep 2026).**

1. **Run B to 8 inclusions or frame exhaustion. Do not switch strata mid-stratum.** The order is
   frozen and the tooling works; context-switching buys nothing and muddies the execution history.
2. **Resolve flagged marginal cases in a single adjudication pass after B is closed**, not
   individually as they arise. Paired adjudication reduces criterion drift. **B-459 must be
   re-decided together with C-1507**, and not in isolation — see §8.
3. **Do NOT re-test Stratum A's seven `I7-ACCESS` exclusions until B is frozen**, and then only if
   there is a pre-existing protocol basis or a *newly documented* access defect. **Determination
   made 9 Sep 2026: there is no such new defect.** The Microsoft Learn correction in §10 was a
   different host (learn.microsoft.com) reached by a different route; Stratum A's seven were
   IEEE/ACM/T&F/MDPI/Zenodo publisher blocks already characterised in §10 at the time they were
   recorded, and Unpaywall was already used to separate genuinely-closed from merely-blocked. A
   re-test now, with A material to the 30-floor arithmetic, would read as selective rescue and
   would breach A-14's standing instruction. Leave them.
4. **Do NOT project inclusion rates in either direction (author, 10 Sep 2026).** 7 inclusions by
   position 8,400 is a major change from 2 by 4,400 — so the early "one per ~2,000" figure is dead.
   But the recent burst must not be projected either. **Sequential random screening does exactly
   this: yield clusters.** Do not use any running rate to decide how much of the frame to screen,
   how hard to retry a retrieval, or how to read a marginal case.
5. **Rate figures are execution notes, never results prose.** Write "three inclusions were observed
   among the first 1,200 screened positions", not "one inclusion per 400". Any projection stays in
   this file.

**Stratum A is IN PROGRESS — resume at position 12401, the FINAL block (12401-14683, 2,283
positions).** 12,400 of 14,683 screened (84.5%), **7 inclusions** (A-033, A-091, A-2515, A-2563,
A-3085, A-6889, A-7778), all seven captured. **Blocks 8401-10400 and 10401-12400 produced ZERO
inclusions between them** — 4,000 consecutive positions, after 5 inclusions in the preceding 4,000.
That is the clustering the no-projection rule anticipates; it is not evidence the frame is exhausted.

**✅ THE FIVE PENDING POSITIONS ARE RESOLVED — 10 September 2026. Stratum A has no pendings.**
Zenodo's HTTP 504 outage had become an HTTP 403 network block, so they were resolved *without*
Zenodo: each deposit's **corroborating non-deposit DOI — the one that carried A0 — is itself a
retrieval route**, and it had never been tried. All five retrieved from the publisher at HTTP 200.
EC-4's terminal capture-failure rule was therefore never reached. Outcome: **2515 INCLUDE
(marginal), 2563 INCLUDE (marginal), 3085 INCLUDE, 2823 EXCLUDE I3, 3829 EXCLUDE I3.**
Records: `records/PENDING-RESOLUTION-zenodo-five-2026-09-10.md` (route, A0, venue question) and
`records/PENDING-FIVE-assessment-2026-09-10.md` (gate by gate).

**⚠ 34 `S6.5-CAPTURE-FAILURE` positions remain — step 1 partly done. See `records/RETRIEVAL-PASS-2026-09-10.md`.**

**Automated portion done 10 Sep 2026: 1 of 35 retrieved.** Position **597** came back from PubMed
Central (identity verified), was staged, hashed and screened — **EXCLUDE at I3** under EC-7 Rule 1.
**34 remain.** Three route classes were attempted uniformly and all are exhausted: automated HTTP
(71 attempts, 16 hosts), server-side fetch from different infrastructure (every dominant blocking
host still refuses), and repository-specific routes including a full PubMed Central sweep of all 35
DOIs — only one had a PMC copy. **What remains needs a real browser session and, for the closed
portion, institutional access.**

**The work queue is `records/CAPTURE-FAILURES-TO-RETRIEVE.md`.** Work from that file, in strict
screening-position order, with no triage, and record **no eligibility impression** during retrieval.
The protection is **not** literal title blindness — the retriever sees titles and needs them to
verify identity. The protection is that **relevance cannot determine retrieval selection or
effort**. All 35 are `is_oa=true`; **I7 passes for every one**, and all 35 are **UNKNOWN with
respect to I1–I6** — never substantive exclusions, because the evidence to apply those criteria was
never obtained. §16 reports them as unresolved execution cases. On failure
the `S6.5-CAPTURE-FAILURE` outcome stays intact — **a browser failure is NOT converted to
`I7-ACCESS`**, which the protocol nowhere defines as a terminal classification after a manual pass.

**Automated routes are exhausted.** On 10 Sep 2026 every OA location listed by Unpaywall and
OpenAlex was attempted for all 35 — 71 route attempts across 16 hosts. **Zero PDFs were obtained**;
every HTTP 200 returned a bot challenge or a metadata-only landing page. This pass needs a real
browser, and where available an institutional login (recorded as a distinct route class from public
OA). Per-position attempt logs are in the queue file.

> **Blinding defect, stated rather than hidden.** The screening log's `note` field for the 20
> positions recorded on 10 Sep 2026 already carries relevance impressions written during screening,
> and an earlier version of this paragraph named five of them as "likeliest inclusions". That prose
> pre-dates the blinding rule and is part of the recorded provenance, so it has not been deleted from
> the log — but it is removed from here, and appears nowhere in the queue file. **Do not consult
> those `note` fields until retrieval is complete.**

**Stratum A near-misses for the EC-7 adjudication (a separate, later pass — not retrieval):**
**12820** (TwinArch, excluded at I2), **13814** (ATLAS-Liver, excluded at I1 as an opinion piece),
**12947** (excluded at I6, the study's first, for being written in Ukrainian) and **6420**
(conversational telephony).

**Stratum A frame duplication — AUDITED 9 Sep 2026, NOT a defect.** Positions 2543 and 9365 carry
the same article as position 33 (A-033); 3708 and 3941 are one article deposited twice. A full-frame
audit found **776 duplicate groups, 951 extra rows (6.48%)**. **This is the known and deliberately
chosen consequence of Amendment A-8**, which computed both readings pre-randomisation and retained
the duplicated frame (Reading B, 14,683) over the deduplicated one (Reading A, 13,725) on an
explicit failure-mode argument: merging away a genuinely distinct work is irreversible, whereas a
duplicate is recoverable at screening via X3. The audit re-derives Reading A almost exactly (13,732
vs 13,725) and 1,692 of the 1,748 `DOI_CONFLICT` rows fall inside its merge groups. Its
author-overlap guard independently found **7 groups where deduplication would have been wrong** —
the population A-8 named. **Do not repair or re-randomise the frame.** Record:
`records/A-frame-duplicate-audit-2026-09-09.md` (+ `.json`).

**Two things this audit obliges the manuscript to report:** the A-8 sensitivity figure in its
stronger form, and the unequal-sampling-probability consequence — an artifact duplicated *k* times
had *k* chances to be drawn. A-8 accepted that trade knowingly; §16 must state it rather than leave
it implicit.

**Stratum D shortfall record: `records/stratum-D-shortfall.json`.** The randomised frame is
**exhausted** at 361 with **1** inclusion against a floor of 6. Per §8 this is reported as a
shortfall with the frame size and exclusion tally, and is **never** topped up from another stratum
or by unsystematic search. Do not reopen Stratum D.

**Stratum C freeze record: `records/stratum-C-freeze.json`.** Stopping position **766**; 766
positions screened; 754 exclusions (I1 420, I2 251, I3 68, I7 13, I5 2); **zero pending positions
below the 12th inclusion**. The seven remaining PENDING positions (818, 3610, 3657, 3849, 4174,
4218, 4962) all sit above the stopping position and are out of scope under the §8 stopping rule.

## 3. The 14 included artifacts

**Stratum A (9) — FINAL, frame exhausted 10 Sep 2026. All captured in `corpus/` with files, SHA-256 and boundary manifests.**

| Artifact ID | pos | What | note |
|---|--:|---|---|
| A-033 | 33 | Engineering Scalable and Compliant Payment Systems for Autonomous Agentic Commerce (JISEM) | |
| A-091 | 91 | The Future of Vehicle Maintenance: Fleet Management through Auto Diagnosis, Digital Twins and AI (IJRSI) | |
| **A-2515** | 2515 | Neural ERP Mesh: BCI for Cognitive ERP Navigation in High-Stakes Medical Environments | **MARGINAL** — I3(c), the C-070 line |
| **A-2563** | 2563 | Agentic AI in Claims Processing (JoCAAA) | **MARGINAL** — B-459 cluster |
| **A-3085** | 3085 | The Proactive Paradigm: Multi-Agent AI for Autonomous Network Operations | clean I3(b): BGP resets, QoS, backbone reroutes |
| **A-6889** | 6889 | SFI2: Enhancing Network Slicing Architectures with ML (IEEE Access) | clean I3(b); **arXiv copy captured, not the version of record** |
| **A-7778** | 7778 | AI-Assisted Workflow Orchestration in Regulated Healthcare Contact Centers (IJISAE) | **MARGINAL** — B-459 cluster |
| **A-12553** | 12553 | ESG Reporting Lifecycle Management with LLMs and AI Agents (ICSA-C) | I3(c) under **EC-7 Rule 2**; **arXiv copy captured** |
| **A-13819** | 13819 | Supporting Intelligence in Disaggregated O-RANs (IEEE Access) | clean I3(b); **MARGINAL on I1** — adjudicate with POS 6662 |

**Stratum C (12) — FINAL, frozen 9 Sep 2026.** All twelve are captured in `corpus/` with files,
SHA-256 and boundary manifests. ⚠️ Artifact IDs encode PRE-A12 positions for C-022 and C-009;
the post-A12 position is what the stopping rule used.

| Artifact ID | pos | Title |
|---|--:|---|
| C-027 | 27 | Microsoft Copilot Studio + MCP Gateway in SAP Integration Suite |
| C-070 | 70 | Automating Background Checks for Reporting & Audits (marginal, I3 limb c) |
| C-101 | 101 | Improving Workforce Health and Safety |
| C-022 | 377 | Retail Pricing Agent (supervisor + 3 agents) |
| C-009 | 394 | Connected Lodging Properties (edge ML actuation) |
| C-395 | 395 | Automotive Technician, Multimodal Agentic AI (supervisor + 6 agents) |
| **C-400** | **400** | **Building Travel Assistants Using Amazon Bedrock Agents — agent completes real bookings** |
| C-445 | 445 | Content Moderation (A2I human-in-the-loop) |
| C-464 | 464 | Physical AI / autonomous machines |
| **C-628** | **628** | **SAP Safety Inspection — embodied AI agents, results to S/4HANA EHS** |
| **C-706** | **706** | **Live Chat Content Moderation with Generative AI (Bedrock Guardrails + Claude Haiku)** |
| **C-766** | **766** | **Predictive Maintenance with Amazon Monitron — IoT Events raises an ERP work order (marginal)** |

**Displaced out of the corpus, exactly as A-12 anticipated.** These were inclusions found outside
the in-order prefix and are NOT part of the 12. Their `corpus/` directories are retained for
provenance only:

| Artifact ID | pos | Why it is out |
|---|--:|---|
| C-778 | 778 | Real-Time Casino Player Analytics — a genuine INCLUDE, but found *after* the 12th |
| C-057 | 1507 | Problematic Betting & Gaming — cached from the pre-A12 order |
| C-308 | 3469 | Health-insurance prior authorization — cached from the pre-A12 order |
| C-167 | 4872 | Dynamic Pricing for Airlines — cached from the pre-A12 order |
| C-372 | 4914 | Automating Non-Conformance Reviews — cached from the pre-A12 order |

## 4. Immediate next steps, in order

1. ~~C: 8 → 12~~ **DONE.** Frozen at 12; `records/stratum-C-freeze.json`.
2. ~~D: 0 → 8~~ **DONE — frame exhausted, shortfall at 1.** `records/stratum-D-shortfall.json`.
3. ~~B: 0 → 8~~ **DONE — target met at position 2052.** `records/stratum-B-freeze.json`.
4. ~~A: screening~~ **Frame exhausted at 14,683 with 9 inclusions (provisional).** No sequential
   frame screening remains in any stratum. What remains in A is resolution of 35 already-encountered
   capture failures, plus the EC-6 and EC-7 audits — see §2.
   Per the execution-order rules above, the seven `I7-ACCESS` cases may now be revisited, but
   **only** on a pre-existing protocol basis or a newly documented access defect — the 9 Sep 2026
   determination was that no such defect exists.
5. ~~Capture the Stratum A inclusions~~ **DONE — all seven are in `corpus/`.** Two follow-ups:
   compare A-6889's captured arXiv copy against the IEEE Access version of record, and retrieve the
   five `S6.5-CAPTURE-FAILURE` positions by hand (§2).
6. **Adjudication pass on flagged marginals** (§8). The cluster has grown to **seven**: B-459,
   B-1898, B-2052, C-1507, B/454, **A-2563** and **A-7778**; plus the separate records cluster
   C-070 / POS 141 / POS 615 / **A-2515**; plus the recorded near-misses including **pos 6420**.
   Do this once, before coding.
7. **Freeze the corpus** → draw the 8 reconstruction artifacts under **A-13** → R1–R5 coding →
   reconstruction → analysis → JSS rewrite.

**Corpus arithmetic now (A-14). ⚠ 30 IS AN OPERATIONAL COUNT, NOT THE CORPUS COUNT.** C 12 + B 8 +
D 1 = 21 fixed; A stands **provisionally** at 9, so the operational count is **30** — level with the
floor, and therefore exactly the number that must not be treated as settled. **No floor determination may be
made until the EC-6 venue-continuity audit and the EC-7 adjudication have both run** (author's
direction, 10 Sep 2026). **Four** of A's nine are marginal under EC-7 (A-2515, A-2563, A-7778,
A-13819) and **six** are in scope of the EC-6 audit, so the figure can still fall. It can also rise:
35 capture failures remain unretrieved and several are plausible inclusions. Screening is over, so
this arithmetic can no longer bias a screening decision — **it must not bias an audit decision
either.**

**Fixed execution sequence (author, 10 Sep 2026):**
`record EC-6/EC-7` ✅ → `continue A from 8401 unchanged` ✅ → `resolve the capture failures
uniformly` → `close A formally` → `EC-6 venue-continuity audit over all affected A records` →
`EC-7 adjudication of the two marginal clusters, in one table` → **only then** compute the achieved
corpus size.

## 5. Open decisions needing the author

1. **Stratum A publisher access.** Seven exclusions recorded `I7-ACCESS` may be mislabelled.
   **EC-4 now gives the rule**: publicly retrievable but uncapturable here is
   `S6.5-CAPTURE-FAILURE` with I7 passing; no public route at all is `I7`. Apply it to all seven
   **together, after A closes**, as a labelling correction — not selectively, and not now. Two
   fresh cases (positions 32 and 50) were recorded under the new label in this pass.
2. ~~Stratum D: continue or declare the shortfall?~~ **Resolved by execution.**
3. ~~§11a draw versus the D shortfall.~~ **Resolved: Amendment A-13.** Up to two artifacts per
   stratum subject to availability; freed slots reallocated in descending order of eligible stratum
   size, ties by fixed stratum order, all draws seeded 20260906. On the corpus as it stands that
   yields **A=2, B=2, C=3, D=1**, computed by the rule at draw time rather than fixed.
4. ~~Corpus size wording.~~ **Resolved: Amendment A-14.** 40 is the planned maximum, not a required
   achieved sample; the total floor of 30 stands. Maximum possible corpus is **33**; A+B must
   contribute **≥17 of 20**. **This arithmetic must not influence any screening decision** — see
   A-14's standing instruction.

5. **VENUE CONTINUITY — RESOLVED AS A RULE, PENDING AS AN AUDIT. See `EC-6`.** The screener's
   original framing was wrong and is corrected there: **current Crossref registrant metadata is not
   reliable evidence of who published an article**, because a DOI prefix transfer rewrites the
   metadata attached to genuine historical articles. The frozen rule tests **publication-sequence
   continuity at the article's own publication date**, and explicitly forbids "looks predatory",
   publisher reputation, APCs and the current registrant as criteria.
   **A-033 and A-091 do NOT leave the corpus merely because their publisher metadata looks odd** —
   each needs article-specific continuity verification, and each stands or falls on that.
   **Outstanding work:** run the audit **uniformly over every A inclusion and every questionable A0
   pass**, in position order, **after A closes** — never selectively, never before. Articles that
   fail leave the corpus even if A then falls below the floor. Six inclusions are in scope today
   (A-033, A-091, A-2515, A-2563, A-3085, A-7778); EC-6 carries the table and the note that a
   **2026** Computer Fraud & Security article needs continuity established *to 2026*, so EC-6 must
   not be read as a blanket rescue.

6. **Evidence defect in the A0 record (bounded, mostly harmless).** `screen_a_block.py` writes the
   generic `A0_basis` "see screen_a_block A0 determination (DBLP, DOAJ, or corroborated deposit)"
   and **discards the corroborating DOI it computed**. 67 Stratum A positions passed A0 by the
   deposit-corroboration route; 53 carry the specific DOI, 14 did not. Five of those 14 are the
   positions resolved on 10 Sep and now carry it; the other nine are all excluded at I1 or X3, where
   the A0 evidence is not load-bearing. ~~Fix the script to persist `corroborating_doi`~~ **DONE 10 Sep 2026** — `screen_a_block.py` now
   writes `corroborating_doi` into the log entry; it is also a retrieval route (§10). The nine
   historical entries are left as they are, the A0 evidence not being load-bearing for an I1/X3
   exclusion.

## 6. Pending positions (blocked, not decided)

**None. All four strata are free of unresolved pendings — Stratum A included, as of 10 Sep 2026.**

- **A:** **no pendings remain.** The five Zenodo pendings were resolved on 10 Sep 2026 via the
  corroborating-DOI publisher route (see §2). Earlier: positions 32, 37 and 50 were resolved on 9 Sep 2026. 37 was a transient Zenodo rate block
  — it retrieved on retry, A0 passed on the journal route, and it was excluded at I3 on the
  artifact. 32 and 50 are **`S6.5-CAPTURE-FAILURE`** under EC-4: both are open access and publicly
  retrievable, but this environment cannot capture them (MDPI 403 plus an Anubis proof-of-work
  challenge on the Umeå DiVA copy; Taylor & Francis 403 with no alternative location). **I7 passes
  for both.** A now has 0 pendings, 2 inclusions and 48 exclusions across positions 1-50.
- **B:** none below the stopping position (2052).
- **C:** none below the stopping position (766); seven remain above it and are out of scope.
- **D:** none; frame exhausted.

**EC-4 matters for the §5 open decision.** It gives the mechanical rule for separating an
environment capture failure from an I7 eligibility failure. The seven existing `I7-ACCESS`
exclusions were **deliberately not relabelled** in this pass — that correction is applied to all
seven together after A closes, never selectively while A decides whether the corpus clears its
floor.

## 7. Cumulative exclusion profile (the emerging result — do NOT write it up yet)

- **B (2,052 screened to the stopping position, 2,044 excluded):** I1 1,963, I2 63, I3 17, I7 1
- **C (766 screened to the stopping position, 754 excluded):** I1 420, I2 251, I3 68, I7 13, I5 2
- **D (361 screened, frame exhausted, 360 excluded):** D-FRAME 208, I3 83, I1 39, I2 30
- **A (14,683 screened — FRAME EXHAUSTED, 14,674 excluded, 0 pending):** I1 9,125, A0-PEER-REVIEW-UNVERIFIED 4,699, A0-NOT-PEER-REVIEWED 640, I3 111, S6.5-CAPTURE-FAILURE 35, I7 29, I7-ACCESS 15, X3 14, I2 5, I6 1

**⚠ NEW FINDING, 10 Sep 2026 — the core software-architecture venues are largely closed.** Of the
**15** Stratum A exclusions recorded `I7` (no public retrieval route exists at all, per EC-4),
**11 are at ECSA, ICSA, ICSA-C or ICSA Companion** — the field's primary architecture venues — with
the remainder at IST, JSS and NSE@ICSE. A further 24 positions are `S6.5-CAPTURE-FAILURE`
(retrievable in principle, not from here). **This is a §16 threat with teeth for a study about
*public* artifacts:** Stratum A systematically under-samples exactly the venues whose subject is
software architecture, because their proceedings are paywalled. It must be reported with the
numbers, and it must not be phrased as a claim about the literature's content.

**The Stratum D result is the sharpest finding in the study so far, and it is a measured one.**
Of 361 randomly ordered GitHub repositories meeting the §6.4 frame (≥1,000 stars, AI/agent/MLOps
topic), **209 have no architecture document at all**. Of the **152 that do**, the exclusions fall:

| first failing | n | what these are |
|---|--:|---|
| I3 | 83 | has an AI component, but the represented outcome is a response, an index, a trained model, a cheaper token bill or a generated artefact |
| I1 | 38 | the "architecture document" is an ADR, a design-system palette, a principles list, a PR plan, a TODO or a tutorial |
| I2 | 30 | a genuine architecture description with no AI component in it |
| INCLUDE | 1 | D-356 |

**Among the 361 repositories in the frozen Stratum D frame, only one satisfied the study's full
architecture and consequential-outcome inclusion criteria** — Fincept Terminal, where an LLM tool
call `place_order(symbol, qty, side)` routes through `UnifiedTrading` to
`BrokerAdapter::place_order` against 16 live brokers. The rest of the frame documents
**frameworks, runtimes, serving infrastructure and developer tooling**.

> **Manuscript wording rule — apply to every stratum.** Claims of this kind must stay tied to the
> frame and the operational criteria, never generalised to the ecosystem. Write "among the N
> artifacts in the frozen Stratum X frame, only k satisfied the study's inclusion criteria", not
> "only k repositories/architectures in the world do Y". The measured statement is the stronger
> one because it is exactly what was measured, and the generalised one invites the obvious
> challenge that the frame, the star threshold and the §4 window did the work.

Recurring shapes worth remembering when coding: AI systems whose represented outcome is an
**insight, a query result, a generated artefact, or a trained model** fail I3; and repeatedly a
**consequential path contains no AI** (Perfect Order, SAP CAP events-to-business-actions, retail
marketplace, SWIFT, the Temenos Payments Hub at C/640, World Monitor at D/212) or **AI-adjacent
framing conceals rule-based logic** (fraud detection by Timestream queries, threshold-based anomaly
flagging, SAP ETD pattern analysis, MHP FleetExecuter at C/798 whose "unique combination of
artificial intelligence" appears only in marketing prose).

**The Stratum B separation — an OBSERVATION, not yet a conclusion.** Hold this until the corpus is
frozen and coded; it is stated here so it is not lost, not so it can be written up. In Stratum B
the clearest *consequential automated decision logic* and the *AI-bearing systems* are largely
disjoint sets:

| the tool | what it decides | why it is out |
|---|---|---|
| Student Loans Company Postgraduate Assessment Rules (C/314) | sole decision tool for postgraduate student finance, England and Wales | I2 — RETE rules engine, states plainly it is not AI |
| Student Loans Company Advanced Learner Loan Rules (B/1602) | sole decision tool for Advanced Learner Loan finance, England | I2 — rules engine |
| Probation Service Effective Proposal Framework (B/1083) | shortlists Pre-Sentence Report proposals and licence conditions; mandatory for all practitioners | I2 — "uses a rule-based algorithm" |
| DESNZ Warm Homes: Local Grant (B/2206) | whether a household may even submit a grant referral | I2 — rule-based eligibility comparison |
| CQC Fees Calculator (B/1790) | the annual fee a provider is invoiced | I2 — deterministic fee arithmetic |
| STA Reception Baseline Assessment Routing (B/131) | which questions a reception-age child is shown | I2 — rules engine |

while the AI-bearing records overwhelmingly fail I3 because they assist retrieval, drafting,
classification or recommendation with no represented consequential outcome — GOV.UK Chat, Ask HMRC
online, the Cafcass, Barnet, NS&I, LGSCO and DBT chatbots, HMT HERMeS, the CPS Correspondence
Drafting Tool, the DBT BI Subject Tagger, HMRC Organisational Listening, Natural England Living
England, FCDO Consular Digital Triage, and Cabinet Office Assist, whose record states it "is not to
be used as a decision-making tool".

If it survives coding, the claim is about **what public architecture artifacts represent**, and it
must be stated against the frame and the operational criteria, never generalised. See the wording
rule above.

The I3 exclusions that most sharpen the paper's claim are the **chat, RAG and agent-framework
reference architectures**: C/273 and C/423 (Microsoft Foundry chat), C/717 (GraphRAG), C/718 (RAG
on Bedrock), C/749 (investment analysis), and in D the whole of LangChain, CrewAI, AutoGPT,
LlamaIndex-adjacent tooling, vLLM, SGLang, LiteLLM, MLflow and Kubeflow. These are the industry's
most-published AI architectures and essentially none of them represents what happens after the
model answers.

## 8. Recorded consistency pairs — a reviewer may re-decide these together

> **The I3 boundary is now FROZEN in `EC-7` (10 Sep 2026), before the adjudication pass and before
> Stratum A closes.** Three rules: (1) an AI output satisfies I3 only where the represented workflow
> shows it **changes, constrains, prioritises, triggers, recommends, determines, or supplies
> substantive content to** a consequential decision or action — mere availability to a human,
> informational display or generic "decision support" language is **insufficient**, an explicit
> "not used to make decisions" disclaimer is strong contrary evidence, and where the only
> represented fact is that practitioners may see the output, **I3 fails**; (2) I3(c) requires that
> the AI output **materially determines the content of an authoritative or contestable record**
> retained or used in a consequential process; (3) self-directed elasticity does not satisfy I3(b).
>
> **The seven-case cluster is adjudicated in ONE TABLE, not narratively case by case**, with
> columns: `case | AI output | represented use | downstream decision/action | consequence | exact
> evidence (quoted) | I3 result`. Narrative adjudication is what produced the drift EC-7 removes.

| Included | Excluded | The line drawn |
|---|---|---|
| C-009 (hotel) | POS 212 (airports) | Structurally near-identical IoT+edge-ML. C-009's guidance describes "intelligent room controls" and its diagram shows arrows back into device groups; 212's outcome is monitoring, dashboards and notification. |
| C-372 (NCR disposition) | POS 349 (Maximo), POS 131 (Tulip Vision) | C-372: a human selects a final disposition and agents queue rework. 349/131 terminate at operator review — even though 131's model classifies "pass or fail". |
| C-070 (background checks) | POS 141 (ReadForMe), POS 615 (doc processing) | C-070's AI output becomes an immutable, contestable compliance record about a person; the others produce audio/extracted content for a user. |
| — | POS 324 (loan defaults), 100, 274 | Excluded as AutoML/MLOps pipelines terminating in a deployed model, despite highly consequential subject matter. |
| C-706 (live chat moderation) | POS 273, 423 (Foundry chat) | All three are LLM chat architectures. C-706's model verdict withholds a message from other users and is retained as a record; the Foundry architectures return a grounded answer and stop. |
| C-400 (travel assistant) | POS 749 (investment analysis), 718 (RAG) | C-400's agent action group "connects to booking systems to complete the booking". 749 and 718 terminate at a summary or a generated response for a human to read. |
| C-766 (Monitron → ERP work order) | POS 778 (casino analytics, out of corpus) | Both are ML-over-telemetry. C-766 raises an ERP work order at Step 7; 778's second path only "recommends" maintenance — 778 was included on its *offer* path, not its maintenance path. |
| **B-459 (NEET risk score)** | **B-1898, B-2052, C-1507, and against B/454 (DVSA MOT Risk Rating), excluded** | **ADJUDICATE AS ONE CLUSTER UNDER EC-7, IN ONE TABLE.** The cluster is now seven: B-459, B-1898, B-2052, C-1507, B/454, **A-2563**, **A-7778**. All four included cases are caseload prioritisation: an AI output about a *named person* determines who a caseworker contacts and when, with the record disclaiming that the tool "decides". B/454 was excluded because its subject is a *business*, the outcome is the *ordering* of routine visits every station receives anyway, and §3.1 explicitly narrows it. That line is thin. The manuscript needs an operational distinction between **output available as context** and **output contributing to a represented consequential decision or action**; until it exists these five must be re-decided together, not one at a time. |
| **A-3085, A-6889 (network actuation)** | **POS 7143, POS 7550 (autoscaling one's own microservices)** | **DECIDED — EC-7 Rule 3, frozen 10 Sep 2026.** AI acting on the **operated domain** (BGP reset, QoS modification, rerouting, slice reconfiguration) alters externally meaningful operational state and **can pass I3(b)**. A system adjusting **its own computational resources** to maintain its own performance is internal runtime control and is **excluded**, unless the source explicitly connects it to a separately represented consequential outcome. Otherwise Kubernetes HPA, serverless scaling and replica management would all become "consequential AI action". 7143/7550 were excluded at I1 in any case, so I3 was never reached for either. |
| **A-2515 (neural ERP selection written to the case record)** | **POS 6420 (conversational telephony, near miss)** | Both are AI-mediated interfaces to enterprise systems of record. A-2515 was included because the classifier's confirmation "automatically enters the selection decision into the surgical case documentation system". 6420 was excluded because its own stated principle is a "divide between conversational intelligence and data access", with consequential operations held under deterministic control. Thin; re-decide together. |
| C-778 (casino offers) | C-057 (problematic betting) | Same industry, comparable ML, opposite ends: one targets the player, the other protects them. A reviewer may wish to re-decide these together. |

## 9. How to screen (EC-1)

```
position → cached artifact judgment? replay
        → unambiguous I1/I2 failure? record immediately
        → otherwise RETRIEVE and assess
```
Gates in order: **A0 (Stratum A only) → I1 → I2 → I3 → I4 → I5 → I6 → I7 → X1 → X2 → X3.**

- Title/URL exclusion **only** where unambiguous: marketplace/partner/video cards, or purely
  infrastructural concerns (networking, migration, storage, certificates, tagging). A
  **business-domain system title is NOT unambiguous** — the Tulip MES correction proved a title with
  no AI vocabulary can still contain SageMaker, Lookout for Vision and Rekognition.
- **Ambiguity always resolves toward retrieval**, never exclusion.
- **Inclusions are never decided on title/URL.** For Stratum C that means READING THE DIAGRAM:
  `sips -s format png diagram.pdf --out diagram.png`, then view it. C-009 and POS 212 both turned on
  the diagram rather than the prose.
- On inclusion: capture per §6.5 into `corpus/<ID>/` with files, SHA-256, boundary manifest.
- Record every decision with `first_failing`, `basis` and `ec1_audit`.
- **Screening and coding stay separate.** Observations about an artifact's apparent R4 structure are
  notes only. **No R1–R5 score exists for anything.** Corpus freezes before coding (§18).

## 10. Environment gotchas (hard-won; do not rediscover)

- **A recorded retrieval failure is not proof of a permanent block. RETRY BEFORE RECORDING ONE.**
  On 9 Sep 2026 all ten C pendings below the stopping position returned HTTP 200 on the first
  re-attempt with an ordinary desktop User-Agent plus `Accept-Language: en-US`. That included the
  three Microsoft Learn pages recorded as authorization walls. **The earlier note that Microsoft
  Learn "systematically removes Azure AI architecture content" was wrong**, and it was about to
  become a §16 threat-to-validity claim in the paper. Microsoft Learn pages do render an
  "Access to this page requires authorization" banner *as boilerplate above real content* — the
  banner is not evidence of a block. One of the ten re-retrievals (POS 400) was an INCLUDE that
  changed the corpus. Any remaining `I7-ACCESS` exclusion in Stratum A should be re-tested the
  same way before §5's acquisition amendment is drafted.
- **`corroborate()` HAS NOW FAILED THREE DIFFERENT WAYS. Treat every deposit-route A0 PASS as
  provisional until eyeballed.** (1) It discarded the corroborating DOI it computed — fixed 10 Sep,
  the DOI is now persisted and is also a retrieval route. (2) Short or generic titles false-match —
  guarded 10 Sep, see below. (3) **Its deposit blocklist omitted preprint servers**, so a
  Preprints.org DOI (`10.20944`) was accepted as corroboration of peer review at position 11297.
  Prefixes added: 10.20944, 10.1101, 10.26434, 10.31234, 10.22541, 10.32942, 10.31730.
  **10.12688 (F1000Research) deliberately NOT added — it is peer reviewed.** Audited before
  patching: zero recorded A0 passes rested on a preprint corroboration (141 corroborating DOIs
  checked) and no recorded entry's own DOI carried a newly added prefix, so no earlier decision
  changed.
- **`corroborate()` FALSE-MATCHES ON SHORT OR GENERIC TITLES.** It tests
  `title[:40].lower() in candidate_title.lower()`, so a deposit titled "Technical note" matched
  unrelated IODP Technical Notes and was handed a spurious A0 PASS (position 8812, now recorded
  `A0-PEER-REVIEW-UNVERIFIED`). **Audited and bounded:** of the 105 A0 PASSes reached by the
  deposit-corroboration route, only two others have a title shorter than the 40-character window —
  positions 4712 ("PATHFINDER") and 5688 ("Namma Raitha") — and both already fall at I1, where the
  A0 evidence is not load-bearing. **A guard now flags these automatically** (`SHORT_TITLE = 45`) and prints them at the end of a
  block run; it deliberately does NOT change the automatic decision, so blocks screened before and
  after the patch stay comparable. It caught its first case immediately: position 10583, titled
  `'HANU'`, had matched an Ayurvedic clinical study on TMJ osteoarthritis because "hanu" occurs in
  that title. Treat a corroboration whose matched container-title is unrelated as no corroboration
  at all.
- **A deposit's corroborating DOI is a RETRIEVAL ROUTE, not just an A0 evidence token.** This is
  how the five Zenodo pendings were cleared on 10 Sep 2026 after Zenodo blocked us outright. Where
  A0 passed by corroboration, try the publisher copy (`https://doi.org/<corroborating DOI>`, then
  the article page's `citation_pdf_url` meta tag) **before** considering `S6.5-CAPTURE-FAILURE` or
  `I7`. Small OJS publishers do not bot-block. `screen_a_block.corroborate()` computes this DOI and
  currently throws it away — see §5.7.
- **HAL uses an Anubis proof-of-work bot challenge** ("Making sure you're not a bot!"), on
  `hal.science` and its institutional subdomains alike, and on every URL form — `/document`,
  `/file/<name>.pdf`, versioned and unversioned. Same challenge as the DiVA copy in EC-4's position
  32. **epj-conferences.org** returns 403 on both PDF and abstract pages. **Elsevier/ScienceDirect**
  returns a ~2.7 kB challenge page via doi.org and 403 directly.
- **MDPI and SpringerOpen cannot be captured from here, by any route tried.** MDPI returns HTTP 403
  on both the PDF URL and the article landing page; SpringerOpen/link.springer.com return a
  3,038-byte JavaScript/CSP challenge on the counter PDF, the article page and the content PDF.
  Unpaywall and OpenAlex list no alternative location for these records. Both are EC-4
  `S6.5-CAPTURE-FAILURE` with I7 passing — not I7 failures.
- **arXiv and institutional preprints are a real capture route for closed publisher venues.**
  Unpaywall indexes them: it found the arXiv copy for IEEE Access (A-6889) and for an ECSA paper
  (pos 7350). Check `oa_locations`, not just `best_oa_location`. Where the captured copy is a
  preprint rather than the version of record, say so in the manifest — A-6889 carries that caveat.
- **Watch for over-narrow regex when detecting AI vocabulary.** A detector written as
  `\b(...|predict)\b` silently misses "predictive", which made Amazon Monitron predictive
  maintenance and retail video analytics look AI-free. Two genuine candidates were nearly excluded
  at I2 on that bug. Verify a no-AI verdict against the artifact body, not a keyword count.
- **AWS Prescriptive Guidance URLs without a trailing `.html` return a meta-refresh shell** of
  ~1.1-1.3 kB carrying only `subtitle`/`abstract` meta tags. Follow the `URL=` target
  (usually `introduction.html` or `welcome.html`) against the URL's *directory*, not the URL
  itself, or you will fetch a 404 and record a false I7.
- **`docs.aws.amazon.com/solutions/` pages are server-rendered**, so the guidance prose and the
  numbered steps ARE in the initial HTML. Do not assume a JS shell.
- **Never launch long jobs with `nohup`** — they get reaped, and the harness reports the launcher's
  exit as the job's. Use harness background mode. `pgrep -fc` is not valid BSD syntax and silently
  returns 0.
- **DBLP** 503s for ~an hour if hit harder than ~8 s spacing.
- **GitHub** unauthenticated: 60 core calls/hour. `raw.githubusercontent.com` isn't API-limited but
  only probes known paths — use `git/trees?recursive=1` for a definitive answer. `gh auth login`
  would lift the limit to 5,000/hour and make Stratum D fast. (`gh` IS authenticated on this
  machine as of 9 Sep 2026 — scopes gist, read:org, repo, workflow.)
- **Publisher blocks:** IEEE returns an empty HTTP 202 bot challenge; ACM, T&F, MDPI and Zenodo
  return 403 to curl *and* WebFetch. **Unpaywall** (`api.unpaywall.org/v2/<doi>?email=…`) gives an
  authoritative `is_oa` and is how genuinely-closed was distinguished from merely-blocked.
- **A relevance search is never a sampling frame.** Rejected for that reason: Crossref (A-6),
  Microsoft Learn generic search, GOV.UK `q=`. Enumerate categories, not queries.
- **OpenAlex lacks abstracts for 22% of works**, publisher-correlated (Elsevier 38.8%, Springer
  1.0%), so TITLE-ABS queries silently degrade to title-only. Recorded as a §16 threat; query NOT
  rewritten.
- PDF text: a venv with `pypdf` is at
  `/private/tmp/claude-501/-Users-nusrat-Desktop-AI-Projects-sample-research-paper-1---ieee-software/815bf371-37ec-4f63-805c-4917ca8c1050/scratchpad/venv/bin/python`
  (system python3 does NOT have pypdf). PDF→PNG: `sips`. SAP Architecture Center diagrams are
  fetchable as `.svg` and `.drawio` from the page's own asset links, and the SVG's text labels
  extract cleanly with a regex — that is how C-628's I4 was verified.
- Batch retrieval pattern that works: write `pos\turl` lines to a tsv, then
  `while IFS=$'\t' read -r pos url; do curl -sL -m 18 -A "$UA" -o "x$pos.bin" "$url" & done < f.tsv; wait`

## 11. Standing rules

- Uncertainty resolves to **retention**, never silent exclusion (A-8).
- Inclusion is mechanical. The diversity of the C artifacts is an outcome of the randomised order,
  never a reason any of them is in.
- Don't change a frame because its yield is inconvenient. §8: quota reached or frame exhausted.
- **No further amendments** unless execution is blocked or a genuine validity defect appears. Twelve
  is enough; A-12 was justified only because it was a real unequal-sampling defect.
- Six of ten §6.3 vendor registry sources and several §6.2 institutional sources could not be
  enumerated for an architecture category. Must be reported with the results.
