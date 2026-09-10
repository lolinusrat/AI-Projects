# Execution Clarification EC-2 — Stratum D instrument corrections

**Recorded 9 September 2026**, during Stratum D screening, before the stratum was closed.
**Not a protocol amendment.** It changes no inclusion criterion, no criterion ordering, and no
frame definition. All three corrections below are **measurement and execution defects** in the
instruments used to apply the frozen §6.4 frame condition and §7 criteria. Every affected
repository was re-screened under the **unchanged** criteria.

## Correction 1 — truncated document discovery caused false "no architecture document"

**Defect.** `d_frame_check.py` recorded `arch_docs: hits[:12]` — the first twelve paths matching
the §6.4 pattern. Downstream classification then read that stored list to decide whether any
match was a *document* rather than an image or placeholder. For repositories with more than twelve
matches whose asset files sorted ahead of their documents in tree order, the stored slice contained
only assets, and the repository appeared to have no architecture document at all.

**Detection.** A verdict of "no architecture document" for `vllm-project/vllm` was implausible on
its face and was checked rather than accepted.

**Repair.** All 22 repositories whose stored slice was asset-only were re-queried with the full,
untruncated hit list. **10 of the 22 have real architecture documentation** and were screened
under §7 rather than excluded at D-FRAME:

| pos | repository | documents / total matches |
|--:|---|--:|
| 111 | nottelabs/notte | 1 / 2 |
| 125 | sgl-project/sglang | 1 / 1 |
| 167 | vllm-project/vllm | **29 / 76** |
| 214 | stablyai/orca | 2 / 8 |
| 222 | crewAIInc/crewAI | **152 / 152** |
| 236 | feast-dev/feast | 8 / 41 |
| 244 | zhayujie/CowAgent | 3 / 3 |
| 332 | mlflow/mlflow | 4 / 8 |
| 337 | aegra/aegra | 1 / 1 |
| 353 | chroma-core/chroma | 2 / 2 |

The remaining **12** (positions 71, 72, 78, 181, 215, 226, 269, 285, 305, 341, 342, 351) were
confirmed asset-only and excluded at D-FRAME, following the precedent already recorded at POS 21
(kubeflow/katib): an image file is not a document and a `docs/` assets folder is not a `docs/`
architecture section.

**Direction of the defect.** It produced false *exclusions*. No repository was wrongly included by
it. None of the 10 recovered repositories became an inclusion — all ten failed I1, I2 or I3 on the
merits — so the correction changed the exclusion *attribution* (D-FRAME → I1/I2/I3) and the count
of repositories credited with having architecture documentation, from 142 to 152. That count is
reported in the paper, so the correction matters even though it changed no inclusion.

**Correction to an earlier statement.** The commit message for `e1d4626` says 9 repositories were
recovered. The correct number is **10**; this record governs.

## Correction 2 — document picker preferred any `docs/` path over a repository-root document

**Defect.** The helper that selects which qualifying document to assess scored a `docs/` prefix as
a bonus. For a repository holding both a root `ARCHITECTURE.md` and a narrower `docs/` page, the
narrower page won.

**Detection.** For `koala73/worldmonitor` (POS 212) the picker selected a design-philosophy page
whose own opening line points the reader elsewhere: "Looking for the system reference? See
ARCHITECTURE.md".

**Repair.** All **8** positions where a root `ARCHITECTURE.md` or `DESIGN.md` existed but a
different document was picked were re-checked against the root document: 62, 69, 183, 212, 241,
264, 270, 286. Only **POS 212** changed materially — assessed against the 44 kB root
`ARCHITECTURE.md`, and excluded at I2 because the risk scores and five-factor scorecard are
computed from published indices with no AI/ML component in the architecture. For the other seven
the root file is a visual design system (colour palette, typography tokens) and the originally
picked document was the better artifact; those decisions stand unchanged.

**Direction of the defect.** It could have caused exclusion on an unrepresentative document. It did
not change any inclusion.

## Correction 3 — transport authentication (no methodological content)

`d_frame_check.py` issued unauthenticated GitHub API requests, capped at 60 per hour. It now sends
the local `gh` token, lifting the cap to 5,000 per hour. **The request URL, the match patterns
`PAT` and `DOCS`, and every classification branch are byte-identical.** This is a rate-limit
change only and has no effect on any verdict.

## Preserved artifacts

| artifact | SHA-256 (first 16) | what it is |
|---|---|---|
| `screening/d_frame_check-PRE-transport-patch.py` | `62867a4e02638663` | the checker as it ran, before Correction 3 |
| `screening/d_frame_check.py` | `44a8439cfcfefc9c` | the checker after Correction 3 |
| `screening/d_frame_check_61_361.json` | `9382679cc206123e` | **original** frame-check output, with the truncated `arch_docs` slices |
| `screening/d_frame_recheck_assets.json` | `87f7625665fcdb2d` | full re-query of the 22 suspect repositories |
| `screening/d_frame_verdict_61_361.json` | `fba88f6dfa2adcee` | **corrected** frame verdicts used for screening |
| `records/stratum-D-shortfall.json` | — | the closed-stratum result |

The original output is retained unmodified alongside the corrected one, so the effect of both
corrections is recomputable from files on disk. The pre-patch checker was reconstructed from the
patched file by removing the added transport block and is preserved here because it was never
committed in its original state — that gap is stated rather than papered over.

## What is NOT changed

- §6.4's frame condition, and its `**/{ARCHITECTURE,architecture,design}*.md` or `docs/`
  architecture-section wording.
- I1–I7, X1–X3, their order and their meaning.
- §8 quotas, floors, caps, the stopping rule or the shortfall rule.
- The frozen Stratum D frame (361) and its randomised order, or seed 20260906.

Inclusion logic was not touched by any of the three corrections. Stratum D's single inclusion,
D-356, was found at position 356 under the same criteria that governed positions 1–60 in the
previous session.
