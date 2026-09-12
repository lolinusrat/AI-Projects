# §17 — JSS rewrite plan

**Started 12 September 2026.** Source: `Software-Architecture-AI-Native-DRAFT10.src.md` (7,518 words,
6 Sep 2026, IEEE Software magazine geometry, PERSPECTIVE label). `.src.md` verified current for
DRAFT10 — the `.docx` was built 17s after it and not hand-edited since, so the usual drift noted in
project memory does not apply here.

Target structure (§17, §18 step 13): Introduction · Related Work · Reasoning Viewpoint · Study
Design · Results · Discussion · Threats to Validity · Conclusion.

---

## ⚠ STALE PASSAGES — factual contradictions with the frozen protocol

DRAFT10 predates amendments A-3, A-7 and A-13 and describes a study design that **no longer exists**.
Each of these would be a false statement about the method if it reached a reviewer. **Fix before
anything else.**

| # | DRAFT10 says | Actually | Fix |
|---|---|---|---|
| S1 | "a quarter of the corpus is re-coded blind by the same coder after at least fourteen days, reported as intra-rater stability" (Bias and reproducibility) | **Amendment A-7 (6 Sep) REMOVED §13.2 entirely.** No intra-rater or inter-rater reliability claim is made anywhere in this study. | Delete. Replace with A-7's own reasoning: the check was removed rather than shortened, because a shortened washout yields a reliability figure that invites the criticism it exists to answer. **State the loss plainly.** |
| S2 | Threats §Internal cites "the intra-rater stability check" as a control | Same as S1 — the control does not exist | Delete from the control list. |
| S3 | "The argument is supported if the median score is at most four, R3 and R5 score zero or one in at least seventy per cent of artifacts, and at least sixty per cent of artifacts are fragmented or insufficient… disconfirmed if the median reaches seven" | **Amendment A-3 REMOVED the dichotomous thresholds.** §15 now pre-specifies *reporting discipline*, not pass marks: distributions reported whole, claims calibrated to observed prevalence, direction of every reporting choice fixed in advance. | Replace the whole paragraph with §15's actual pre-specification. The old cut-points would invite a reviewer to attack the number instead of the finding — which is exactly why A-3 removed them. |
| S4 | "The target is 40 artifacts with per-stratum quotas, a floor of 30 and a cap of 44" | Target 40 (A 12 / B 8 / C 12 / D 8), floor **6 per stratum**, cap **14 per stratum**, corpus floor 30. There is no cap of 44. | Correct to the frozen §8 figures, and report the **achieved** corpus: N=33, three strata at quota, Stratum D exhausted at 1. |
| S5 | RQ1 "answered analytically, by applying the viewpoint to three contrasting cases" | **§11a.5 DEMOTED C2/C3/C4** from primary RQ1 evidence to illustrative cross-domain application. RQ1's primary evidence is now the **§11a reconstruction sub-study** on eight independently authored architectures. | Rewrite RQ1's answer: reconstruction is primary, C2/C3/C4 illustrative and reported after. |
| S6 | Ethics: "deposited in a public research artifact. **[TO COMPLETE — deposit DOI]**" | Package built and frozen; DOI pending | Replace with the author's §13.7 statement verbatim, carrying `[DOI]`. |
| S7 | "DRAFT — NO RESULTS EXIST" callout; empty Tables 4–7; every `[TO COMPLETE AFTER CODING]` span; future tense throughout the study section | Results exist | Delete callouts, fill tables, convert to past tense. |

---

## Carry over with edits

- **Opening ("A Decision No Diagram Describes")** → **Introduction**. Strong; keep the lending
  vignette and the regulator question. Trim magazine register. Keep Figure 1.
- **"Execution Is Not Reasoning"** → fold into Introduction/Related Work. Table 1 survives.
- **"Why Existing Approaches Leave It Implicit"** → **Related Work**. The strongest inherited
  section. Already organised by approach with a boundary paragraph at the end. Keep the structure;
  the final paragraph becomes the explicit novelty boundary.
- **"The Reasoning Viewpoint"** + Tables 2–3 → **Reasoning Viewpoint**. Keep.
- **Sidebars, "Three Signs", "Five Questions", "What Architects Can Do Now"** → **cut or demote.**
  Magazine furniture; JSS does not use it. Any surviving content moves into Discussion.

## Write new

- **Study Design** — past tense, from the frozen protocol: strata, boundary rule, focal decision
  path, §10 rubric, §11 locus + coherence, §13 controls **as amended**, §15 as amended.
- **Results** — the eight §14 items, per-criterion profiles first, no aggregate leading.
- **Discussion** — including the named subsection **"The Containment Paradox: Commonly Represented,
  Insufficiently Expressed."**
- **Threats** — must now carry **ED-1** and **ED-2** in their own right, the degenerate coherence
  measure, and the bidirectional instrument limitation.
- **Conclusion.**

## Non-negotiables for this rewrite (from the §17 brief in `public-artifact-study/RESUME.md`)

1. Per-criterion profiles lead; no aggregate leads.
2. **R4 is the corpus's strongest criterion (48%)** — containment claim narrowed to *unevenness*,
   not absence. R1 never scores 0 — narrowed to answerability for the *outcome*.
3. Coherence measure **degenerate (33/33) and could not have been otherwise** — report with cause;
   **locus matrix carries RQ3**.
4. RQ1 posture sentence, verbatim: *"No evaluated case required a new metamodel element or relation;
   therefore, the pre-specified structural disconfirmation condition was not met. However, ten
   distinct representational gaps across eleven cases show that structural coverage does not imply
   representational completeness."*
5. **Never** write "validated" or "complete" of the metamodel.
6. Containment Paradox = named Discussion subsection, framed as strengthening not rescuing.
7. Bidirectional instrument limitation stated, not buried.
8. ED-1 and ED-2 reported in their own right in Threats.
9. Sensitivity analysis has an **empty input** — say so and why.
10. Never present R4 conformance as a containment/safety claim; never present the corpus R5 result as
    evidence about the viewpoint's R5.
11. **No reliability figure anywhere.**
