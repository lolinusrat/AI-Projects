# Reproducibility artifact — *From Obligation to Enforcement Point*

Everything needed to check the paper's analysis, or to apply the method to an
obligation the paper never saw.

## Contents

| Path | What it is |
|---|---|
| `method-summary.md` | The method in two pages: classes, location attributes, deficit causes, transformations, composition |
| `apply-the-method.md` | Worksheet — obligation to residual, one sheet per obligation |
| `data/development-corpus.csv` | 25 architecturally enforceable obligations, with `I(o)`, cut, deficit, class and transformation |
| `data/held-out-corpus.csv` | 15 obligations from disjoint sources; predicted transformation recorded before the independent answer |
| `data/retrodiction-cases.csv` | 14 documented-system cases: locked prediction, blind status, documented placement, D0–D4 code, rationale |
| `data/sampling-frame.csv` | The 268-item frame the corpus was drawn from, and how many each source contributed |
| `data/iso42001-frame.csv` | All 38 ISO/IEC 42001 Annex A controls, each with its Class N decision and the basis for it |
| `data/transport-recursion.csv` | All 18 transport cases across the three studies, and which the paper counts |
| `evidence/manifest.csv` | The 7 first-party vendor sources, with access dates |
| `CLAIMS.md` | Every number in the paper's evaluation section, and the file and column that produce it |
| `verify.py` | Recomputes all of them and fails if the paper and the data disagree |
| `protocols/` | The frozen selection, prediction and interpretation protocols, with their amendment history |
| `novelty-comparison.md` | Claim boundary against XACML/ZTA, Swiss Cheese, Koch and SARC |
| `expert-evaluation/` | A fourth study, **specified and not run** — see below |
| `extract.py` | Regenerates the CSVs from the protocol files |

## The CSVs are derived, not authored

`protocols/*.md` are the source of truth. `extract.py` reads them and writes
`data/*.csv`, checking that it recovers 25, 15 and 14 rows. Re-run it after any
change so the artifact cannot drift from the analysis:

```
python3 extract.py
```

`verify.py` re-runs it too, and fails if the CSVs are not byte-identical to what
the current protocol files produce — so a hand-edit to a CSV cannot survive a
verification run.

## Reproducing the paper's numbers

Run the checker. It recomputes every quantitative claim in the evaluation
section from the data files and exits non-zero if any of them disagrees with
what the paper states:

```
python3 verify.py
```

```
46/46 checks passed
```

Run from inside the author's working tree, where the manuscript sits alongside,
it adds a second layer and reports **77/77**: those extra checks tie the paper's
*prose* to the data — the transport case numbers named in §7.5, the systems named
in §8.5, the evidence and literature-freeze dates, and the claim that the two
prediction errors fall in different deficit causes. They are skipped here because
the manuscript is not part of the replication package.

`CLAIMS.md` is the same thing in prose: one row per claim, naming the file, the
column, and how to recompute it by hand if you would rather not trust our
script. In outline:

- **Classification (n=25).** `development-corpus.csv`, column `class_norm`:
  15 T, 10 O. Per-source Class O rates come from the `source` column — 71%
  agentic, 50% rights-based legal, 17% operational.
- **Held-out (n=15).** `held-out-corpus.csv`, column `applicable`: yes in 13.
  The two exceptions produced the actuation branch and the three-way epistemic
  split; both are documented in `protocols/heldout-test.md` §2.
- **Retrodiction (n=14).** `retrodiction-cases.csv`, column `code_norm`: D0 5,
  D1 3, D2 3, D3 2, D4 1. The interpretation rule was fixed before the final
  coding passes and is in the paper's evaluation section, not restated here, so
  there is one normative copy.
- **Transport recursion.** `transport-recursion.csv`: seven counted development
  instances. The file additionally records documented-system transport cases;
  the paper cites Microsoft Purview as its documented corroborating instance.
  The file also lists the transport cases the paper does *not* count, with the
  reason.
- **ISO Annex A scope finding.** `iso42001-frame.csv`: all 38 controls, each
  with a Class N decision. The paper claims "at least 24"; this enumeration
  reads 29. `CLAIMS.md` explains why the two differ and which controls are
  actually in dispute.

**Two columns per coded field, and why.** `class`, `match` and `code` are the
frozen coding exactly as written during the run, emphasis and qualifiers
included (`**T\***`, `✓*`, `D2 (form b)`). Each has a plain twin — `class_norm`,
`applicable`, `code_norm` — so that a tally reproduces the paper's numbers
rather than a histogram of typography. The twins are derived, never authored,
and `verify.py` recomputes each one from its frozen column, so the convenience
copy cannot drift from the record.

## Applying it to something new

Take an obligation the paper never used. Fix the scope and adversary, then work
`apply-the-method.md` top to bottom. Two failure modes are worth naming in
advance because the paper hit both:

1. **Do not read a location's attributes off its category name.** Establish what
   the component actually holds, mediates and can do, from its documentation.
   Both prediction errors in the paper came from skipping this.
2. **Do not leave the residual blank.** For a placement-obstructed obligation, an
   architecture recorded without its residual is incomplete.

## The fourth study

`expert-evaluation/` contains a pre-specified inter-rater reproducibility study —
whether architects other than the author reach the same diagnosis. It is
**not run**: it is human-participant research and is gated on an ethics
determination, which cannot be obtained retrospectively for data already
collected. The protocol is included because a pre-registered study that has not
been run is more useful to a reader than a description of one that might be.

## Honest limits of this artifact

It makes the analysis inspectable. It does not make it independent: one
researcher produced every prediction, read every document and assigned every
code. That limitation is stated in the paper and is not repaired by publishing
the working.
