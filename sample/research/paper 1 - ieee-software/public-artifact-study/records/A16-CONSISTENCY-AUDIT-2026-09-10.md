# Screening-consistency audit (A-15 sample, A-16 implementation) — 10 September 2026

**Not human validation. Not inter-rater reliability.** Per A-16, the permitted description is:

> To assess screening consistency, a pre-specified stratified sample of 82 screening decisions was
> independently re-screened by separate model instances without access to the original decisions or
> the validation key. Agreement is reported as a consistency audit.

## Execution

Three independent model instances, each given a disjoint third of the frozen 82-item sample
(28 / 27 / 27, interleaved so each saw a mix of strata). Each received **only** item id, stratum,
title, link and the A0 evidence string — the columns of the frozen instrument — plus the criteria
text, and each was forbidden from reading the project directory, the screening logs, `corpus/`,
`records/`, `RESUME.md` or the key. Packets were leak-checked before dispatch. The key was opened
only after all 82 judgments were written to disk.

**Artifact reach: 69 of 82** (22/28, 23/27, 24/27). 12 items were judged on abstract metadata, 1 on
title/URL only. The auditors defeated several blocks the original screening had recorded as
impassable — see "What the audit found about retrieval" below.

## Headline results

| measure | value |
|---|---|
| **Decision agreement, all 82** | **72/82 = 87.8%**, Cohen's κ = **0.751** |
| **Decision agreement, 78 eligibility-judged items** | **92.3%**, κ = **0.842** |
| First-failing agreement (both EXCLUDE), raw labels | 19/42 = 45.2% |
| **First-failing agreement, normalised labels** | **29/42 = 69.0%** |

**Why two decision figures.** Four of the 82 were recorded `S6.5-CAPTURE-FAILURE` — an execution
outcome, explicitly **not** an eligibility judgment, and formally *unknown* with respect to I1–I6.
Counting them as disagreements measures this environment's retrieval limits, not screening
consistency. Both figures are reported; the 78-item figure is the one that answers the question.

**Why two first-failing figures.** The study's vocabulary is finer than the instrument's:
`A0-PEER-REVIEW-UNVERIFIED` and `A0-NOT-PEER-REVIEWED` both map to the auditors' only available
label `A0`, and `D-FRAME` (the study's label for "no architecture document exists at all") maps to
`I1`. Ten of the 23 raw mismatches are purely this. **13 residual mismatches are genuine
criterion-order differences** — the two parties agreed the artifact fails, and disagreed about which
gate it fails at first. That is the honest finding, and it is the weakest result in this audit.

### By stratum

| stratum | agreement |
|---|---|
| C | 27/28 = 96% |
| D | 10/10 = 100% |
| A | 27/33 = 82% |
| B | 8/11 = 73% |

### By the original decision's evidence class (A-16 requirement)

| original `ec1_audit` | agreement |
|---|---|
| metadata-based | 20/21 = 95% |
| artifact-based | 34/39 = 87% |
| environment-limited | 0/4 = 0% |
| n/a (Stratum C/D records without the field) | 12/12 = 100% |

The `environment-limited` row is the capture-failure category and is 0% by construction.

## The ten disagreements, analysed

### Group 1 — four capture failures the auditors could retrieve (not eligibility disagreements)

| item | pos | original | audit |
|---|--:|---|---|
| HV-042 | 32 | `S6.5-CAPTURE-FAILURE` | **INCLUDE** (read the 30-page PDF via the Umeå DiVA mirror) |
| HV-008 | 887 | `S6.5-CAPTURE-FAILURE` | **INCLUDE** (§2.1 "System Architecture" + Fig. 1; Decision Tree classifier) |
| HV-062 | 1804 | `S6.5-CAPTURE-FAILURE` | **INCLUDE** (11 figures, DoDAF views, LLM+RAG generating DoDAF artefacts) |
| HV-016 | 13103 | `S6.5-CAPTURE-FAILURE` | **INCLUDE** (abstract-level: hierarchical multi-agent robot deliberation) |

**All four are INCLUDE.** The capture-failure category was suppressing eligible artifacts, not
merely unknown ones. This is the single most consequential result of the audit and is acted on
separately — see `records/RETRIEVAL-REOPENING-2026-09-10.md`.

### Group 2 — one internal inconsistency the audit caught in the study's own records

**HV-076 (pos 7778) and HV-001 (pos 10200) are the same work.** The auditor established this from
the Zenodo record's own journal metadata, which cites IJISAE 14(1), 112–126 — the article behind
position 10200. The study recorded them **inconsistently**: position 7778 as an INCLUDE (A-7778) and
position 10200 as `A0-PEER-REVIEW-UNVERIFIED`. The same work cannot both establish and fail to
establish a peer-review route. One of the two records is wrong, and X3 should have fired at
whichever is the later position. **This is a defect in the study's records, found by the audit.**

### Group 3 — five genuine criterion disagreements

| item | pos | original | audit | the substance |
|---|--:|---|---|---|
| HV-001 | A/10200 | EXCLUDE `A0` | INCLUDE | A0's literal second route — ISSN plus editorial-process markers — is satisfied (ISSN 2147-6799, "Original Research Paper", published date). The study read A0 more strictly. Ties directly to EC-6. |
| HV-030 | B/459 | INCLUDE | EXCLUDE `I4` | **ATRS field "2.8 System architecture" is blank**; the auditor assembled components only from scattered access-control text. |
| HV-060 | B/1586 | INCLUDE | EXCLUDE `I4` | **ATRS field "4.1.1 System architecture" reads "Withheld under FOI Act – S31"**, as do model name, version and datasets. |
| HV-059 | B/454 | EXCLUDE `I3` | INCLUDE | The DVSA MOT Risk Rating marginal, upheld as EXCLUDE under EC-7 Rule 1 hours earlier. The auditor read the Power BI → examiner → visit flow as a represented consequential path. |
| HV-078 | C/366 | EXCLUDE `I2` | INCLUDE (Low) | SAP CAP events-to-business-actions. The auditor called its own INCLUDE "the weakest", noting the GenAI element is configuration-time and optional — which is close to the study's I2 reasoning. |

**The Stratum B I4 finding is the one that should worry us.** Two of the three B disagreements are
the same defect: the study included ATRS records whose *architecture field is blank or withheld*.
I4 requires a diagram or ≥4 named components **and their interactions**. EC-3 governs how §7 applies
to ATRS records, and it is the natural place for this to have gone wrong. **Two independent auditors
were not needed to find it — one applied I4 strictly and it fell out.** Stratum B's 73% is the
lowest of the four strata and this is why.

## What the audit found about retrieval, which the study had recorded as impossible

The auditors defeated blocks the study had documented as impassable. This is recorded because it
falsifies a claim in the study's own §10 notes:

- **`mdpi-res.com`** serves MDPI PDFs with **no headers at all** while `www.mdpi.com` returns 403.
  The URL is constructible from the DOI: `d_attachment/<slug>/<slug>-<VV>-<AAAAA>/article_deploy/`,
  volume zero-padded to 2, article number to 5, issue absent. Only the journal slug is not in the
  DOI (`app`→`applsci`, `fi`→`futureinternet`).
- **Europe PMC `fullTextXML`** returns JATS where the NCBI PDF endpoint serves a 200 block page.
- **Semantic Scholar** returned an arXiv copy for a TSE article that **Unpaywall reports as
  `is_oa: false`**.
- A **DiVA institutional mirror** yielded an MDPI article directly.

**The study's §10 claim that MDPI is blocked by every route was wrong** — it had tried only the two
routes Unpaywall and OpenAlex advertise.

## Standing constraint

Per A-15 and A-16, **this audit does not retroactively change any screening decision.** Every
disagreement above stands as a documented disagreement. Changing any of them — including the
Stratum B I4 cases and the HV-076/HV-001 inconsistency — requires a separate documented adjudication
amendment, which this record does not make.

## Files

`human-validation/audit/results_block{1,2,3}.json` (the blinded judgments),
`human-validation/audit/comparison.json` (joined against the key),
`human-validation/validation_key.json` (opened only after all 82 were recorded).
