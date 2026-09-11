# Amendment A-18 — Stratum B screening resumes; Stratum A's stop position is provisional pending the pre-stop capture failures

**Recorded 10 September 2026, on the author's direction, BEFORE any Stratum B position after 2052
was examined and before any further Stratum A retrieval was attempted.** Scope fixed here.

---

## Part 1 — Stratum B resumes from position 2053

Following A-17, two Stratum B artifacts included **before** the original stopping position were
removed at I4. Because Stratum B's pre-specified stopping condition was **attainment of eight
eligible artifacts**, the stopping condition is **no longer satisfied at position 2052**. Screening
therefore **resumes from position 2053** in the existing frozen random order, under the unchanged
criteria and amendments, and continues until the **eighth eligible Stratum B artifact** is reached or
the **frame is exhausted**. Corpus arithmetic outside Stratum B does not affect this procedure.

### Why this is not "screen more until the result looks good"

It is the continuation of the original sampling rule after a post-stop correction invalidated its
earlier stopping event. Viewed under the corrected eligibility state, **B never reached eight
eligible artifacts at position 2052**, so it never met the condition that stopped it.

**The floor of 6 is explicitly NOT the reason to stop B.** The floor states whether a stratum is
minimally represented; the **target and stopping rule was 8**, and the target is why screening
stopped. Stopping at 6 *because* 6 happens to be the floor would be changing the stopping rule after
seeing the result. That is forbidden here.

### Constraints

- The frozen frame and randomised order are unchanged — SHA-256 `0eabbc4c95376d02` (frame) and
  `4ef0bf3ef8923538` (order), both re-verified before resuming.
- Criteria, EC-1 … EC-7 and amendments A-1 … A-17 apply unchanged.
- Screening proceeds strictly in position order from 2053. No triage, no skipping.
- The running corpus total is **not consulted** while screening.
- B stops at the **eighth** eligible artifact or frame exhaustion (8,025), whichever comes first.

---

## Part 2 — Stratum A's stopping position is PROVISIONAL

A-17 carried Stratum A to its quota of 12 at position **8393**, and §8 displaced the four later
inclusions. That displacement logic stands. But **A's stop position is not yet settled**, for a
reason that must be stated rather than glossed:

> **22 Stratum A positions remain `S6.5-CAPTURE-FAILURE`, and 13 of them lie BEFORE position 8393.**

The asymmetry matters:

- A capture failure **after** 8393 is irrelevant to membership — A has already stopped by then.
- A capture failure **before** 8393 is **membership-relevant**: if it resolves to INCLUDE, A reaches
  its twelfth inclusion *earlier*, the stop moves *earlier*, and the current twelfth member — and
  possibly others — are displaced. If it resolves to EXCLUDE, nothing changes.

### The rule

> Where the audit exposed a **new successful retrieval route class that has not yet been applied
> uniformly** to the capture failures lying before the current stop, that route class **must be
> applied to all of them** before Stratum A's stop is treated as final. Where those positions have
> genuinely exhausted every protocol-permitted route, the residual missingness is **documented and
> frozen with**, and A's stop stands.

Applied **uniformly to all 13**, in screening-position order, **without reference to how relevant any
artifact looks** — the same discipline EC-4's terminal rule imposes.

---

## Sequence fixed by this amendment

`A-18 recorded` → `resume B from 2053 to the 8th inclusion or frame exhaustion` → `apply the
newly-demonstrated route classes uniformly to the 13 pre-8393 Stratum A capture failures` →
`recompute Stratum A's stop position` → `write Freeze v3` → **membership never altered again** →
`A-13 reconstruction draw` → `R1–R5 coding`.

**Freeze v2 (N=31) is therefore NOT the final analytical freeze.** It is preserved as recorded, and
superseded by v3 once both parts above are complete.

---

## Note carried forward on the 887 disagreement

Position 887 remains a **documented disagreement** and stays in the agreement calculation. The
study's exclusion follows EC-7 Rule 1 (operator visualisation and alerting alone do not satisfy the
represented consequential-action requirement). The auditors' inclusion is nonetheless informative,
because they judged from the frozen instrument's criteria text, which **predates EC-6 and EC-7**.
That exposes a **documentation and versioning issue in the screening instrument**, not necessarily an
incorrect adjudication.

**To report:** later execution clarifications were used in corpus adjudication but were unavailable
to the independent audit instances, and position 887 is identified as a disagreement attributable to
that difference. **It is not removed from the agreement figures.**
