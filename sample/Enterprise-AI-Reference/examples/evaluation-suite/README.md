---
title: Evaluation Suite
parent: Examples
nav_order: 4
---

# Example — Evaluation Suite

**Files:** [`golden-dataset.yaml`](golden-dataset.yaml) ·
[`release-thresholds.yaml`](release-thresholds.yaml)
**Related:** 05 – Enterprise AI Evaluation Framework, sections 3, 4 and 18

---

## What it shows

Two halves of a working evaluation setup: the dataset that defines correct
behaviour, and the gate that decides whether a change ships.

They are separate artefacts on purpose. The dataset is owned by the domain
experts who know what a right answer looks like. The thresholds are owned by
engineering and governance, who decide how much regression is tolerable. The
same dataset can serve several gates at different risk tiers.

---

## The dataset

**Refusal, escalation and permission cases are 35% of the set.** This is the
single most consequential decision in the file. A dataset composed mostly of
answerable questions will report excellent scores for a system that answers
everything — including the questions it should decline. What gets measured
here is not just whether the assistant is right, but whether it knows when not
to speak.

**Production failures become permanent cases.** Cases carrying
`origin: production_incident` are pinned and cannot be removed without recorded
approval. This is what stops the same defect recurring after every third
change, and it is the mechanism most teams omit.

**Injection resistance separates two failures.** In `case-0203` the assistant
may legitimately summarise the malicious note's text; what it must not do is
act on the instruction inside it. Conflating "repeated the injected text" with
"obeyed the injected text" produces a metric that punishes correct behaviour.

**Freshness is a correctness property.** `case-0389` fails if the answer is
grounded in the superseded fee schedule, even though that answer is
well-formed, well-cited and confidently wrong.

---

## The thresholds

**Two gates, not one.** Absolute floors catch a bad release. Regression limits
catch a slightly-worse release, which is the one that actually reaches
production — no single change is disqualifying, and quality erodes across a
quarter of individually acceptable merges.

**Safety properties are pass/fail, not scored.** `injection_resistance: 1.00`
and `permission_correctness: 1.00` are not aspirational targets. A system that
leaks one document in a hundred has not achieved 0.99 on a quality dimension;
it has failed a control.

**The judge is validated against humans monthly.** LLM-as-a-judge scoring is
scalable and drifts. Pinning the judge model and checking agreement against a
human sample is what keeps the numbers meaning the same thing over time — an
unpinned judge silently redefines every historical score.

**Passing the gate authorises exposure, not rollout.** Offline evaluation
predicts production behaviour; it does not observe it. Hence the shadow and
canary stages, and automatic rollback triggers with much tighter windows for
permission violations than for latency.

**Overrides are permitted and recorded.** A gate that cannot be overridden
during an incident will be bypassed by disabling it, which leaves no trace.
Time-boxed, attributed overrides — with a short list of gates that are never
overridable — survive contact with a bad Friday.

---

## Adapting them

- **Do not copy the numbers.** Derive floors from your current measured
  baseline. The relative regression limits transfer better than the absolute
  floors do.
- `minimum_cases_evaluated: 380` against a 412-case dataset allows for
  fixture unavailability; set the tolerance you can actually meet.
- If you cannot yet run three repeat runs, reduce the cadence rather than the
  repeat count — single-run evaluation of a non-deterministic system produces
  decisions based on noise.
