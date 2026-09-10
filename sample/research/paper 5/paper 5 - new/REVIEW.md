# Paper 5 — hostile reviewer attack pass on PAPER.md (10 Sep 2026)

Written as an EMSE reviewer trying to reject. Severity: **FATAL** = reject,
**MAJOR** = major revision, **MODERATE** = fixable in text, **MINOR** = polish.

---

## MAJOR 1 — P1 is a near-degenerate measure, so its null is uninformative

**81.1% of the population touches exactly one component** (2 components 12.8%,
3+ only 5.7%; mean 1.30). A standardised mean difference on a variable that is
constant for four fifths of the data is dominated by a thin tail. The reported
P1 interval is therefore weak evidence about "change breadth", and the paper's
careful "precision met, equivalence not established" phrasing, while accurate,
obscures a blunter problem: **the instrument has little room to detect a shift.**

*Reviewer's line:* "The authors report no detectable difference in component
breadth, but 81% of their population takes the same value on this measure. What
would a meaningful shift even look like?"

**Fix (text only, no re-analysis):** report the distribution in Results, and
reframe P1 as *"we could not detect a shift in a measure heavily concentrated
at a single component"* rather than as evidence breadth is unchanged. Move it
from a headline to a reported-but-limited result.

---

## MAJOR 2 — the execution stage is omitted, so this is not SWE-bench selection

We run A1–A5 (attribute stage) from SWE-bench's own code, but not
execution-based filtering. The selected set is a **superset** of a real
SWE-bench build. Execution filtering plausibly selects *differently* — tasks
needing runnable environments and clean fail-to-pass behaviour may skew smaller
and better isolated, which could **attenuate or reverse P2**.

*Reviewer's line:* "The paper claims to measure how benchmark construction
shifts the distribution, but measures only the first of two filtering stages.
The omitted stage may act in the opposite direction."

**Fix:** already declared in §6, but it is currently buried. Promote it into
§3.3 and the Abstract's scope, and state explicitly that findings concern the
**attribute stage** of SWE-bench construction. Retitle in-text references
accordingly. This is a limitation to foreground, not defend.

---

## MAJOR 3 — P3's measurement instrument is unvalidated against humans

P3 is classified by two 8–14B local models. Inter-model kappa 0.721 is
substantial, but two models from a similar training regime agreeing is weak
evidence of validity. **Both returned zero `unclear` across 763 items**, for a
category that exists precisely for insufficient evidence. The human anchor
required by the protocol is **outstanding**.

*Reviewer's line:* "A primary outcome rests on unvalidated LLM annotation. The
zero-`unclear` rate suggests the classifiers are not calibrated to the task's
uncertainty."

**Fix:** obtain the 25-item human anchor (15 min) — this converts the weakest
claim into a defensible one. If unavailable, state the absence prominently in
the Abstract-level limitations, not only §6.

---

## MAJOR 4 — special-issue scope fit

The SI is "Agentic Software Engineering: The Rise of AI Teammates", and its
topics concern agents *doing* engineering: agent-authored artifacts, human-agent
collaboration, review dynamics. **This paper studies human-authored PRs and
benchmark construction, and contains no agent execution.**

**Fix:** the cover letter must carry this, arguing that agent evaluation is only
as sound as the benchmarks it rests on, and that the SI's own topics presuppose
valid measurement of agent performance. Accept that a desk rejection on scope
is a live risk.

---

## MODERATE 5 — P2 is mislabelled

`net_loc = insertions − deletions`, so `|net_loc|` is **net size change**, not
change magnitude. A PR adding 500 and deleting 500 lines scores ~0.

Checked empirically: `corr(log churn, log |net|) = 0.894`, and only **0.8%** of
the population has churn ≥200 with |net| ≤10. So the measure is a good proxy in
practice — but the label is wrong.

**Fix:** rename throughout to *"net change size"*, state the definition
explicitly in §3.4, and report the correlation with churn and the 0.8% figure
as evidence the proxy is adequate. Do **not** switch to churn: P2 was frozen
before results, and changing it now would forfeit pre-commitment.

---

## MODERATE 6 — two repositories supply 54% of the selected set

`bytedance/deer-flow` (31.7%) and `apache/superset` (22.7%) dominate. The
cluster bootstrap resamples repositories, so this is handled in principle, but
a reviewer will demand explicit robustness.

**Answered.** Leave-one-repository-out:

- **P2** SMD ranges **+0.477 to +0.609** (full sample +0.536) — every value
  well above the 0.20 SESOI.
- **P3** lowest bounded RR across all leave-one-out fits is **1.375**, still
  above the 1.25 SESOI.

Both conclusions are **stable**. Add this to Results as a robustness paragraph.

---

## MODERATE 7 — 18 clusters is modest for a cluster bootstrap

Percentile cluster bootstraps can be anti-conservative with few clusters.

**Fix:** state the cluster count prominently, acknowledge the limitation, and
note that the preregistered gate was precision-based, so interval width was the
design target rather than an afterthought.

---

## MODERATE 8 — the manuscript is far too short for EMSE

2,405 words. EMSE research papers typically run 8,000–12,000. As submitted it
reads as an extended abstract and invites desk rejection on substance.

**Fix:** expand Related Work, Method (replication-level detail), Results
(per-repository, per-criterion), and Discussion. Target ~7,000–9,000 words.

---

## MINOR

9. **"To our knowledge, the first…"** — keep, but it is doing real work. Ensure
   RealClawBench is cited *at that sentence*, not only in Related Work.
10. **Bot exclusion** removes 4,870 PRs (~20%) on an unstated definition. State
    the rule.
11. **`bytedance/deer-flow`** selects at 34.4%, far above every other repository,
    and is itself an LLM-agent framework. Worth a sentence: it is retained
    because the draw was random and removing it post hoc would be exactly the
    curation the paper criticises. The leave-one-out result covers it.
12. **Causal language.** "Selection-induced" is defensible here because the
    filter is deterministic and applied by us to a defined population — this is
    not an observational inference. Say so once, explicitly.

---

## Verdict

**No FATAL issues.** Nothing found invalidates the design or the data.

The two that most affect the paper's claims are **MAJOR 1** (P1's measure is
near-degenerate, so its null must be reframed) and **MAJOR 2** (attribute stage
only — must be foregrounded, not buried). Both are text fixes.

**MAJOR 3** is the only one requiring outside input: 15 minutes of one person's
time converts the weakest result into a defensible one.

Headline results survive: P2 and P3 are stable under leave-one-out and remain
above their preregistered thresholds.
