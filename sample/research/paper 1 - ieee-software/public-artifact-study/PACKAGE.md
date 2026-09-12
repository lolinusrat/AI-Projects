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

## ✔ Deposit scope — **FROZEN by the author, 11 September 2026**

> **Deposit the reproducibility evidence and derived research records; exclude third-party
> source-artifact binaries and redundant raw retrieval payloads.**

Built deterministically by **`build_deposit.py`**, so the decision is auditable rather than
remembered, and the deposit is reproducible from the working tree:

```
python3 build_deposit.py /path/to/deposit-stage
```

Two exclusion principles, applied mechanically:

- **E1 — no redistribution of third-party source artifacts, in ANY form.** The captured PDFs and
  pages (`corpus/`, `corpus-removed/`, `retrieval-staging/`) **and** the extracted full text in
  `coding/text/`, which is the same content in another format. What ships instead is each **corpus
  manifest**, carrying retrieval URL, access date, byte count and SHA-256 for every captured file.
  **Verbatim evidence quotations in the coding sheet and reconstruction views are scholarly
  quotation, are required by §13.1, and stay.**
- **E2 — no redundant raw retrieval payloads** where the assembled frozen frames plus the executable
  scripts reproduce corpus construction. Raw API and sitemap responses stay in the working tree as
  provenance, and would be deposited only if some selection decision could not be reconstructed
  without them. **None currently is.**

**Result:** 225 files, **117 MB** — roughly **25 MB as a single archive**, which is the form Zenodo
wants. Excluded: 1,027 files / 584 MB (896 raw payloads, 68 extracted-text files, 63 captured
artifacts). What remains large is all the study's own derived record and is not redundant: the
Stratum A sampling frames under both A-8 readings (needed for the A-8 sensitivity figure), the
randomised orders, and the 10 MB Stratum A screening log.

### What the hashes do and do not support

State this accurately in the deposit description — the overclaim is easy to make and easy to attack:

> The manifests and hashes support **provenance, re-retrieval, and byte-level identity checking
> where the source remains obtainable.** A hash does **not** guarantee that a future reader can
> reproduce the corpus: URLs disappear and publishers revise documents. What it establishes is
> whether an artifact obtained from its legitimate source is byte-identical to the one analysed here.

### Suggested deposit description

> Source artifacts are intentionally excluded from this deposit because redistribution rights vary
> across the corpus. Each corpus manifest records the retrieval URL, access date, byte count and
> SHA-256 of every captured file, so a researcher can obtain the artifact from its legitimate source
> and verify byte-level identity with the document analysed here, where that source remains
> obtainable. Raw API and sitemap retrieval payloads are likewise excluded: the assembled frozen
> frames and the enumeration and randomisation scripts included here reproduce corpus construction.

## ✔ Deposit archive — BUILT 12 September 2026

| | |
|---|---|
| File | `../paper1-public-artifact-study-deposit-20260912.tar.gz` |
| Size | **19,418,558 bytes (19.4 MB)** |
| SHA-256 | `63ca88aa29d199d7760ecbfaece590c3cc55f6a76bad3fb71bacc3bc7e2bc2be` |
| Root folder | `public-artifact-study/` |
| Files | **226** — the 225 in `DEPOSIT_MANIFEST.json`, plus the manifest itself |

Verified before archiving: **0 missing files, 0 hash or size mismatches** against
`DEPOSIT_MANIFEST.json`; **0 PDFs, 0 docx, no `coding/text/`, no `retrieval-staging/`**; `corpus/`
and `corpus-removed/` contain manifests only (**42 corpus manifests**); all **10 protocol versions**
present; no macOS AppleDouble or `.DS_Store` junk.

### ⛔ FROZEN — do not rebuild this archive

**Author's direction, 12 September 2026: do not modify or rebuild the archive.** The verification
above is the record, and the SHA-256 is now the authoritative identifier of the deposited artifact.

This matters more than it looks: **a rebuild would change the hash even with byte-identical
content**, because gzip stores a timestamp and tar stores per-file mtimes. Re-running the build to
"check" it would silently invalidate every reference to
`63ca88aa29d199d7760ecbfaece590c3cc55f6a76bad3fb71bacc3bc7e2bc2be`, including the one that will
appear in the manuscript's reproducibility statement.

The command below is recorded so a third party can verify the deposit's **contents** are
reproducible from the working tree. It is **not** an instruction to regenerate the deposited file.

```
python3 build_deposit.py /tmp/deposit-stage
COPYFILE_DISABLE=1 tar -czf deposit.tar.gz -C /tmp deposit-stage
```

## Deposit checklist

- [x] Copy protocol v3.7 **and** superseded v1–v3.6 into the package — **done**, `protocol/` (10
      files; v3.7 verified byte-identical to the working original, `58253a1d0ddaf20a`).
- [x] Strip `__pycache__/` directories — **done**, 0 remaining.
- [x] Confirm no quarantined rater response file is present anywhere in the tree — **done, clean**.
- [x] **Deposit scope decided and frozen** — see above; built by `build_deposit.py`.
- [x] Run `build_deposit.py` and archive the output — **done**, details above.
- [ ] **Upload the archive to Zenodo — author's task.** No browser or Zenodo credential is available
      to the Claude Code session; it has filesystem access only.
- [ ] Return the **DOI** (and the final Zenodo record title, if changed) — then it gets recorded in
      `PACKAGE.md` and `RESUME.md` and used consistently in the manuscript and reproducibility
      statement.

## DOI

**Not yet minted.** Record here on return:

| | |
|---|---|
| DOI | _pending_ |
| Zenodo record title | _pending_ |
| Deposited archive | `paper1-public-artifact-study-deposit-20260912.tar.gz`, sha256 `63ca88aa…7eae403` → see above for the full hash |
- [ ] Use the deposit description above, including the accurate hash claim.
- [ ] Deposit (Zenodo or institutional repository), obtain DOI.
- [ ] Cite the DOI in the manuscript, per §13.7.
- [ ] Record the DOI back into `RESUME.md` and this file.
