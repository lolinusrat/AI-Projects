# §13.7 Published package — manifest and deposit checklist

**Assembled 11 September 2026 (§18 step 12).** §13.7 requires this directory to be deposited with a
DOI and cited in the paper. Every judgment in the study is auditable from what is listed here.

## Completeness against the §13.7 list

| §13.7 requires | Where | Status |
|---|---|---|
| This protocol | `../public-artifact-study-protocol-v3.7.md` (+ v1–v3.6 preserved) | **⚠ outside the directory — copy in at deposit; see below** |
| Saved search result lists | `searches/` (954 files, per stratum) | ✔ |
| Randomised orders and seed | `searches/stratum-*-randomised-order.json`, `searches/stratum-A/`; **seed 20260906** throughout | ✔ |
| Screening record (§9) | `screening/` (24 files incl. per-block logs and `verify_logs.py`) | ✔ |
| Corpus manifest, snapshot URLs, access dates | `corpus/*/manifest.json` (101 files) + `records/CORPUS_FROZEN.json` | ✔ |
| Full coding sheet (§13.1) | `coding/CODING_SHEET.json` + **`coding/CODING_SHEET_PUBLISHED.csv`** (165 rows in §13.1's row format) | ✔ |
| Locus matrix | `records/LOCUS_AND_COHERENCE.json` | ✔ |
| Coherence classifications with rationales | `records/LOCUS_AND_COHERENCE.json` | ✔ |
| Sensitivity analysis | `ANALYSIS.md` §7 — **empty input, zero AMBIGUOUS; reported, not omitted** | ✔ |
| §11a draw | `reconstruction/RECONSTRUCTION_SAMPLE.json` + `draw_reconstruction_sample.py` | ✔ |
| Reconstructed views | `reconstruction/views/*.json` (8) | ✔ |
| Per-artifact reconstruction records | same files — all seven §11a.2 items in each | ✔ |
| Analysis scripts | 30 `.py` files across `searches/`, `screening/`, `coding/`, `reconstruction/`, `human-validation/` | ✔ |

**Deposit action required:** copy `public-artifact-study-protocol-v3.7.md` **and the superseded
v1–v3.6** into the deposited package. §13.7 names the protocol as package content, and the
superseded versions are what make "never edit a frozen version; create the next" checkable.

## Integrity — frozen artefacts

| sha256 (first 16) | bytes | file |
|---|--:|---|
| `58253a1d0ddaf20a` | 87,041 | protocol v3.7 (in force) |
| `ca41d9e9e62a8a4a` | 19,555 | `records/CORPUS_FROZEN.json` — N=33 |
| `70f1a94b4985b2e6` | 176,917 | `coding/CODING_SHEET.json` — the frozen scores |
| `d78c5c4801da0e57` | 11,969 | `records/CODING_FROZEN.json` — freeze record (score digest `419f6d80…`) |
| `36ec447cc320cae8` | 205,079 | `coding/CODING_SHEET_PUBLISHED.csv` — §13.1 rows |
| `0a4b0c1298d85e1b` | 19,819 | `records/LOCUS_AND_COHERENCE.json` — §11 |
| `ac3d6d3f6463bfcd` | 2,140 | `reconstruction/RECONSTRUCTION_SAMPLE.json` — the §11a draw |
| `5580e8feedf837a7` | 5,024 | `reconstruction/RECONSTRUCTION_SUMMARY.json` |

## §13.1 published evidence trail — verified

`coding/CODING_SHEET_PUBLISHED.csv`, 165 rows (33 × 5), one per artifact per criterion, columns:
`artifact_id, stratum, criterion, score, loci, document_and_section, focal_decision_path,
verbatim_evidence, what_must_be_inferred, negative_search_record, ambiguity_flag, coder_note`.

Mechanically checked at generation, **all pass**:

- every score of **2** carries verbatim evidence (§13.4) — 45 of them;
- every score of **1** carries a what-must-be-inferred statement (§10) — 102;
- every score of **0** carries its recorded negative search (§13.3) — 18;
- every criterion scoring ≥1 carries at least one locus, and no 0 carries one (§11.1) — 147;
- **0 ambiguity flags**, consistent with the empty sensitivity analysis.

## Reading order for an auditor

1. `RESUME.md` — state of the whole study.
2. `../public-artifact-study-protocol-v3.7.md` — the frozen design; §19 has the amendment log.
3. `records/CORPUS_FROZEN.json` → `records/CODING_FROZEN.json` — what was fixed, and when.
4. `coding/CODING_SHEET_PUBLISHED.csv` — every judgment with its evidence.
5. `ANALYSIS.md` — §14 results under §15.
6. `reconstruction/RECONSTRUCTION_RECORD.md` — RQ1, including the findings against the viewpoint.
7. `CROSS-DOMAIN-APPLICATION.md` — §14 item 10 and the consolidated modification log.
8. **The defects, which the paper reports rather than hides:**
   `records/execution-defect-ED1-coding-order-2026-09-11.md`,
   `records/execution-defect-ED2-section-11-not-executed-2026-09-11.md`.

## Not in the package, deliberately

- **Returned evaluator responses** (`Email Sent - evaluation/*/Architecture_Evaluation_Rater*.docx`)
  are **quarantined** under §0: not read for scoring, not analysed, not reported, and no result
  derived from them may enter the manuscript.
- **Author scores of constructed Representation A** in `evaluation/C*-findings.md` are **not
  empirical evidence** (§0) and are retained as an audit trail only. Only the modification logs from
  those files are used (§14 item 10).
- **A-15 human screening validation** was withdrawn by **A-16**; the frozen sample is retained as
  history, not as a result.

## Deposit checklist

- [ ] Copy protocol v3.7 **and** superseded v1–v3.6 into the package root.
- [ ] Strip `__pycache__/` directories.
- [ ] Confirm no quarantined rater response file is present anywhere in the tree.
- [ ] Deposit (Zenodo or institutional repository), obtain DOI.
- [ ] Cite the DOI in the manuscript, per §13.7.
- [ ] Record the DOI back into `RESUME.md` and this file.
