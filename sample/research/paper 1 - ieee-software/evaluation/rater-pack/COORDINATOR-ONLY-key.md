# COORDINATOR ONLY — stimulus key

**Not for raters.** Reveals which representation each label is.

Generated from seed 20260812; rerunning `build_rater_pack.py` reproduces it exactly.

| Label | Case | Representation |
|---|---|---|
| S-06 | Case A (C2) | Conventional architecture |
| S-02 | Case A (C2) | Reasoning view |
| S-04 | Case B (C3) | Conventional architecture |
| S-03 | Case B (C3) | Reasoning view |
| S-01 | Case C (C4) | Conventional architecture |
| S-05 | Case C (C4) | Reasoning view |

## What to send each rater

- `00-instructions.md`
- `01-rubric.md`
- `02-score-sheet.md`
- `03-presentation-order.md`
- the six files in `stimuli/`

## What must never be sent

- this key
- the manuscript, or any description of the Reasoning Viewpoint
- `evaluation-protocol-v1.md`, which states the expected direction
- any `C*-findings.md`, which contain provisional author scores
- the other rater's scores, until both are returned
