# Rule R″5 — human validation anchor (result)

One human rated the 25-item disjoint pilot under `RATER_INSTRUCTIONS.md`, blind
to admission status and to both model outputs. Source:
`pilot_worksheet_humanCheckCompleted.numbers`, exported to CSV.

**No model, prompt, category, P3 estimate or ambiguity treatment was changed
after seeing this result.**

## Agreement (n = 25)

| pair | 8-way raw | 8-way κ | binary raw | binary κ |
|---|---|---|---|---|
| **human ↔ qwen2.5-coder:14b** | 0.840 | **0.787** | 0.960 | **0.918** |
| **human ↔ llama3.1:8b** | 0.800 | **0.725** | 0.960 | **0.920** |
| qwen ↔ llama (reference) | 0.800 | 0.728 | 0.920 | 0.839 |

**Human–model agreement is at least as high as model–model agreement**
(human↔qwen κ = 0.787 against qwen↔llama κ = 0.728). The two classifiers are
therefore not agreeing with each other through a shared bias that diverges from
human judgement — the failure mode this anchor was designed to detect.

On the binary outcome P3 actually uses, both models agree with the human on
**24 of 25 items** (κ ≈ 0.92).

## The `unclear` question

The human used `unclear` **zero times**, exactly as both models did.

This materially weakens — though it does not eliminate — the concern that the
models' zero-`unclear` rate reflects overconfidence. On these 25 items the
category went unused because the evidence was sufficient, not because the
classifiers were unwilling to admit doubt. The caveat remains that this is one
rater on 25 items.

## Disagreements

Seven of 25 items differ on the eight-category scheme; only **two** differ on
the binary outcome, and each involves a single model:

| item | human | qwen | llama |
|---|---|---|---|
| P06 | refactor | refactor | chore |
| P08 | chore | refactor | chore |
| **P11** | **bugfix** | **test-only** | bugfix |
| P17 | perf | perf | refactor |
| **P20** | **perf** | perf | **bugfix** |
| P24 | perf | refactor | refactor |
| P25 | test-only | chore | chore |

Disagreements are benign rather than systematic: they cluster on the
refactor/chore and perf/refactor boundaries, and neither model is directionally
biased toward or against `bugfix`. One asymmetry is worth noting — `llama3.1:8b`
never assigned `perf` in the pilot, where the human assigned it three times; this
does not affect the binary outcome.
