# Claim-to-file traceability

Every quantitative claim in the paper's evaluation section, and the file that
produces it. `verify.py` recomputes all of them and exits non-zero on any
disagreement, so this table is checked rather than asserted:

```
python3 verify.py        # 46 checks here; 77 alongside the manuscript
```

The column headed **recompute** is a command you can run yourself, from this
directory, without reading our code.

Where the manuscript is present, `verify.py` also checks the claims that are made
in prose and cannot be recomputed from a column: the seven transport item numbers
in §7.5, the six systems named individually in §8.5, the evidence date against
every manifest entry, the literature freeze date, the pre-registered failure
threshold, and the statement that the two prediction errors fall in different
deficit causes. Those checks fail if the paper and the data drift apart.

## §VIII.A — corpus construction

| Claim in the paper | File | Recompute |
|---|---|---|
| Sampling frame of 268 items, fixed before classification | `data/sampling-frame.csv` | `awk -F, 'NR>1{n+=$2}END{print n}' data/sampling-frame.csv` |
| 9 AI Act · 38 ISO · 211 NIST · 10 OWASP | `data/sampling-frame.csv` | column `items_in_frame` |
| Keyword filter admitted ~40 of 211 NIST actions; 8 taken | `protocols/classification-corpus.md` §1 Filter 2 | the 16 terms are listed there verbatim; `admitted_to_corpus` = 8 |
| At least 24 of 38 ISO Annex A controls are Class N | `data/iso42001-frame.csv` | `awk -F, 'NR>1&&$3=="yes"' data/iso42001-frame.csv \| wc -l` |
| 25 obligations remained | `data/development-corpus.csv` | `tail -n +2 data/development-corpus.csv \| wc -l` |

**The ISO Annex A result, and why the paper says "at least 24".** All 38
controls are now enumerated in `data/iso42001-frame.csv` with a per-control
Class N decision and the basis for it, so the scope finding can be recounted
instead of taken on trust. Recounting does not return 24. It returns **29**.

The `basis` column says why, and separates three groups:

- **16 controls** in the families the frozen note names — A.2.x policies,
  A.3.x roles, A.5.x impact assessment, A.8.x external reporting, A.10.x
  suppliers and customers — are Class N on the original coding. Not in dispute.
- **5 controls** entered the development corpus (A.6.2.5, A.6.2.6, A.6.2.8,
  A.7.5, A.9.4) and are therefore non-N. Not in dispute.
- **17 controls** were never individually recorded. The original 24 implies 8
  of them are Class N; this recount reads 13 as Class N. That difference is the
  whole of the disagreement.

The recount is a post-hoc reconstruction by the same single coder, made after
the fact, and its control titles should be checked against a copy of the
standard before anyone leans on it. It is not presented as a correction, since
there is no per-control original coding to correct. The manuscript claims "at
least 24 of 38", which both readings support, and `verify.py` checks that the
enumeration satisfies it rather than checking for a specific number. The scope
finding — that most of a governance standard is not architecturally placeable —
holds either way, and holds more strongly under the recount.

## §VIII.B — obligation classification

| Claim | File | Recompute |
|---|---|---|
| 15 Class T, 10 Class O | `data/development-corpus.csv` | `cut -d, -f8- data/development-corpus.csv \| ...` — or read column `class_norm` |
| The "40% figure" | same | 10/25 |
| 71% of agentic obligations are Class O | same, `source` = OWASP Agentic | 5 O of 7 |
| 50% of rights-based legal obligations | same, `source` = EU AI Act | 3 O of 6 |
| 17% of operational controls | same, `source` = ISO or NIST | 2 O of 12 |
| Art 9 and A.6.2.6 straddle Class N and were coded in opposite directions | `data/development-corpus.csv` | A.6.2.6 is row 7; Art 9 appears nowhere, being Class N |

**On the two class columns.** `class` is the frozen coding exactly as written
during the run, including `**T\***` — Class T whose facts exist but are not
routed to the cut. `class_norm` is its plain twin, with `T*` folded into `T`
because nothing is destroyed, only unrouted. The paper's 15 counts T\* as T.
`verify.py` checks the twin against the frozen column for every row, so the
convenience column cannot quietly disagree with the record.

**One correction is recorded, not silently applied.** The per-source table in
`protocols/classification-corpus.md` §4 read NIST 6 T / 2 O until 31 August
2026; the row-level coding gives 7 T / 1 O, and the derived table was corrected
to match the frozen coding. The correction moved the operational-controls rate
from 25% to 17%, which sharpens rather than softens the paper's contrast with
71%. The note in §4 gives the probable origin of the slip.

## §VII.E — the transport recursion

`data/transport-recursion.csv` lists all 18 transport (T2) cases across the
three studies, with whether the paper counts each one and why.

| Claim | File | Recompute |
|---|---|---|
| Seven transport cases, items 1, 3, 4, 19, 20, 21, 23 | `data/transport-recursion.csv` | `counted_in_paper_claim` = yes |
| Each derived obligation closed by T1 in one step | `protocols/classification-corpus.md` §5(e) | the ids there are parsed by `extract.py`, not retyped |
| Microsoft Purview discharges the same obligation in a shipped design | `data/retrodiction-cases.csv` P13 | `coding_rationale` |

**This claim was corrected on 31 August 2026.** The manuscript previously read
"the ten transport cases analysed in §8". The ten came from a working note in
`protocols/heldout-test.md` §3 — "7/7 in development, 3/3 here, 10/10 overall"
— and the three held-out cases are named nowhere. This study has **six** T2
obligations (H1, H2, H3, H9, H13, H14) and only H13 names its derived
obligation, so no three of them can be identified as the ones counted. The
number is not reconstructable and has been retired rather than guessed at.

The paper now claims the seven development instances, which are enumerated by
item number in the frozen note, plus Purview as a documented instance. That
also removes an inconsistency: §8 states that the three studies "differ in
independence, not only in size" and are not aggregated, which a single figure
of ten quietly did. Seven constructed cases and one documented one keeps the
separation the rest of the paper observes.

## §VIII.C — held-out applicability

| Claim | File | Recompute |
|---|---|---|
| 15 obligations from disjoint sources (GDPR, CSA AICM, SP 800-218A, AI Act Ch. V) | `data/held-out-corpus.csv` | column `obligation_and_source` |
| Applicable to 13 | same | column `applicable` = yes |
| 2 exceptions, which produced the actuation branch and the epistemic split | same | `applicable` = no → H4 (actuation) and H5 (approximable) |
| Prediction recorded before the independent answer | `protocols/heldout-test.md` §1 | the predicted and answer columns are separate and the file is dated |

`✓*` in the frozen `match` column means the predicted transformation was right
but the obligation carried a *second* deficit cause the single-valued
prediction missed (H3, H12). Those are applicable cases, and the paper counts
them in the 13; they are also what motivated per-fact composition.

## §VIII.E — documented-architecture retrodiction

| Claim | File | Recompute |
|---|---|---|
| 14 clean cases | `data/retrodiction-cases.csv` | `blind_status` is `[clean]` in all 14 |
| 8 agreement or extension | same | `code_norm` D0 (5) + D1 (3) |
| 3 argued gaps | same | `code_norm` D2 |
| 2 prediction errors | same | `code_norm` D3 — P17 Vertex AI Model Registry, P19 SageMaker Model Monitor |
| 1 undetermined | same | `code_norm` D4 |
| Result is at the boundary of the agreement band, not inside it | `protocols/retrodiction-protocol.md` §3, and the decision rule | the rule permits D3 ≤ 2; D3 = 2 |
| 7 first-party vendor sources, all read 19 August 2026 | `evidence/manifest.csv` | column `accessed` |

`code` carries the coder's qualifiers (`D1 (partial)`, `D2 (form b)`);
`code_norm` is the bare code. A qualifier annotates a code, it does not change
it, so both tally to the same 5/3/3/2/1.

**Why the counts are stated per code and never aggregated with the other two
studies.** The three studies differ in independence, not only in size. Only
retrodiction has an external oracle, and even it was coded by one researcher.
The paper reports them separately for that reason and this artifact keeps them
in three separate files.

## What this artifact cannot establish

`verify.py` passing means the paper's numbers are the numbers in the data. It
does not mean the codings are correct. One researcher selected every case, made
every prediction, read every document and assigned every code. The coding
rationale is published for each retrodiction case (`coding_rationale`) so a
reader can disagree with a specific code and see exactly what it would change —
which is the strongest form of checking a single-coder study supports.
