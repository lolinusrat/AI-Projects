# Paper 5 — EMSE submission package

**Target:** Empirical Software Engineering, Special Issue *"Agentic Software
Engineering: The Rise of AI Teammates"*. Rolling review; deadline 28 Sep 2026.
Guest editors: Ahmed E. Hassan, Hao Li, Haoxiang Zhang.

## Package contents

| item | file | status |
|---|---|---|
| Manuscript (6,535 words) | `PAPER.md` | ready |
| Cover letter | `COVER_LETTER.md` | **needs author name** |
| Figure 1 — study flow | `figures/fig1_flow.svg` | ready |
| Figure 2 — effect estimates | `figures/fig2_effects.svg` | ready |
| Table 1 — 18 repositories | `figures/table1_repos.tex` | ready |
| References (Springer style) | in `PAPER.md` §References | ready |
| Reference verification log | `REFERENCES.md` | ready |
| Data availability statement | in `PAPER.md` | ready |

## Reproducibility archive

Protocol `FEASIBILITY_PROTOCOL.md` (frozen `62ec91d`, 15 logged amendments) ·
`FROZEN.md` · `SAMPLE.md` + both manifests · `data/` 18 JSONL files ·
`DATASET_LOCK.json` (SHA-256 `792304e0…`) · `annotation/` worksheets, frozen
prompt, classifier outputs, human anchor · `scripts/` full chain ·
`RESULTS.md` · `GATE_DECISION.md` · `REVIEW.md`.

## Consistency audit — PASS (10 Sep 2026)

- No stale terminology: zero occurrences of "change magnitude", "direct
  mechanism", "predictable consequence", "full SWE-bench selection", "25–41%",
  "9.5%", or RealClawBench.
- Zero `[RESULT PENDING]`, TODO or TBD markers.
- All 26 headline figures consistent between manuscript, `RESULTS.md`,
  `GATE_DECISION.md` and cover letter.
- Attribute-stage scoping appears 13 times including the title.

## Remaining before upload

1. **Insert author name(s), affiliation, ORCID** — `[Author]` in the cover letter.
2. Convert `PAPER.md` to the journal's template (Springer LaTeX or Word).
3. Convert figures SVG → PDF/EPS if the template requires.
4. Deposit the reproducibility archive (Zenodo or figshare) and paste the DOI
   into the Data Availability statement.
5. Declarations: competing interests, funding, author contributions, ethics
   (none — public repository metadata only).

## Known limitations carried into the submission

- Attribute stage only; execution-based filtering not measured and could
  attenuate or reverse P2. Stated in title, abstract, RQ, results, discussion
  and threats.
- P1's measure is concentrated (81.1% at one component) and its null is reported
  as uninformative rather than as evidence of similarity.
- P3 is an automated classification validated by one human rater on 25 items.
- 18 repositories, permissively licensed open-source GitHub projects only.
