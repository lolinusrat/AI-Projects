# C4 — Findings (metamodel applicability only)

> **DO NOT GIVE THIS FILE TO RATERS.** Stimulus is `C4-network-incident-remediation.md`.

**No scoring in this file.** Under protocol deviation D-1, C4 is constructed without scoring, and
scoring of C2–C4 happens in a single later pass or is left entirely to the independent raters.
This file records only the RQ1 modification log.

---

## 1. Metamodel applicability — RQ1

**Elements used:** all six. **Relations used:** all nine.
**New element required:** none. **New relation required:** none.

C4 was the case most likely to break the metamodel — lowest regulation, highest autonomy,
agentic multi-step reasoning, and a human who is frequently absent. It did not break it. But it
produced the sharpest finding of the three.

### 1.1 New gap — containment that operates after the state change

`CN6` is post-apply health verification with automatic reversal: the orchestrator applies the
change, watches health indicators, and reverses if they do not recover. It is unquestionably a
containment boundary — it is the control that stops a bad inference from causing lasting harm —
but it does not match how the metamodel defines one.

`ContainmentBoundary` is "a control through which specified contributions must pass **before**
they can affect consequential state", and `passesThrough` carries the same before-semantics.
`CN6` operates *after*. The state has already changed; containment is achieved by detecting the
consequence and undoing it.

This is not a quirk of one design. It is what containment looks like whenever actions are cheap
and reversible, which is the defining property of C4's domain and of a large class of
operational automation. The pre-emptive gate model was learned from lending, where the state
change is a payment and reversal is not a design option.

**The dimension the sampling frame chose has done its job.** Decision reversibility was picked as
a sampling dimension precisely because it might change the answer, and it has: it turns out to
change what "containment" means, not merely how much of it there is.

**Candidate v2 change**, in order of preference:

1. Add `ContainmentBoundary.timing` with values `pre-commit` / `post-commit-reversal`, and
   relax the element definition to "a control governing whether specified contributions may
   affect consequential state, or may continue to". Minimal, keeps nine relations.
2. Add a relation `revertedBy` (Outcome → Containment Boundary). More expressive, more machinery.

Option 1 is preferable — it is a property, not a relation, and it leaves the graph shape alone.

**Not applied.** v1 remains frozen.

### 1.2 Recurring gap — producer version. Third independent occurrence.

C2 and C3 recorded that a contribution cannot record the version of the participant that
produced it. C4 surfaces it twice more, and worse:

- Anomaly baselines are relearned weekly, and the specification explicitly states nothing
  distinguishes a score that changed because conditions changed from one that changed because
  the baseline moved.
- The diagnostic assistant's model and prompt versions are recorded per invocation in the
  conventional architecture but have nowhere to go in the reasoning view.

Both had to be appended informally to `validAt` in §3.2, and the stimulus marks them "recorded
informally" to make the workaround visible rather than hide it.

**Three independent cases. `Contribution.producerVersion` is now the settled v2 change**,
pending only the decision to open v2.

### 1.3 Confirmations

**Bounded cycles work as specified.** `DiagnosticHypothesis → ToolObservation →
DiagnosticHypothesis` is a genuine cycle in `contributesTo`, bounded by the assistant's step
limit. The metamodel permits cycles, and removing the cycle clause from R5 in Step 2 — on the
grounds that termination is a liveness property rather than a justification property — now looks
right: the cycle is reconstructable, and its termination condition is a separate concern
recorded in the view.

**Absence of evidence is representable.** The hardest thing in this domain is that the failing
element is often the one that stops reporting, so the assistant reasons from missing data.
`Evidence` with a provenance of "named element, non-report" and an `asAt` of the expected
measurement time expresses this without strain. Worth noting because it was not anticipated.

**Threshold-dependent determinative authority scales.** `AN3`'s limit is a five-part conjunction.
The `limit` property absorbed it, as it absorbed C2's four-part automated-settlement condition.
This is the second confirmation that reifying Authority with a limit was the right call.

### 1.4 New observation — retention breaks R5 in a way the metamodel cannot express

R5 asks whether both paths can be reconstructed as they stood at decision time. In C4 they can,
for 90 days. After that the diagnostic trace is gone while the change record persists for seven
years, so the **authority path outlives the evidential path**.

The reasoning view can state this, as §3.8 does in prose, but nothing in the metamodel
represents retention, and R5 is binary about a property that is really time-bounded. A view that
satisfies R5 today may fail it next quarter without anything in the architecture changing.

Not proposing a change: retention is arguably a deployment concern, and adding it risks pulling
the viewpoint toward describing operations. Recorded because a reviewer asking "reconstructable
for how long?" has a fair point, and because it is a genuine limitation of R5 as written rather
than of any particular view.

---

## 2. Cross-case applicability summary — RQ1

| | C2 Claims | C3 Clinical | C4 Network |
|---|:-:|:-:|:-:|
| All six elements used | yes | yes | yes |
| All nine relations used | yes | yes | yes |
| New element required | no | no | no |
| New relation required | no | no | no |
| Expressiveness gap recorded | producer version | preference; producer version | containment timing; producer version |

**The claim this licenses, stated carefully:** the viewpoint was developed on lending and applied
to three contrasting cases without adding an element or a relation. Three expressiveness gaps
were recorded, none requiring a structural change — two are candidate property additions and one
a candidate enumeration value.

**The claim it does not license:** that the metamodel is complete. Three gaps in three cases is
not a low rate, and all three were found by construction rather than by the rubric, which cannot
see them (see `C3-findings.md` §1.4).

**Pre-specified outcome (§8) for RQ1:** "two or more evaluation cases require new elements or
relations" would disconfirm. None did. **RQ1's disconfirming condition is not met.**

---

## 3. Proposed v2 change set — for decision, not yet applied

Recorded together so v2 can be opened once, deliberately, rather than drifting.

| # | Change | Evidence | Confidence |
|---|---|---|---|
| **V2-1** | `Contribution.producerVersion` — version of the producing participant as at production | C2, C3, C4 independently | **Settled** |
| **V2-2** | `ContainmentBoundary.timing` ∈ {`pre-commit`, `post-commit-reversal`}, with the element definition relaxed accordingly | C4 | Strong; single case, but structural and well argued |
| **V2-3** | `epistemicStatus` gains `preference` for contributions expressing will rather than a claim | C3 | Moderate; single case, though the class (consent, customer choice, risk appetite) is broad |

None applied. v1 stays frozen through scoring, so that what the raters score is what was
specified. Opening v2 before scoring would invalidate the frozen-artifact claim.
