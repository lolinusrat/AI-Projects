# §14 item 10 — Cross-domain application (C2/C3/C4) and the consolidated modification log

**Produced 11 September 2026.** Reported **as illustrative application, separately from and after
both empirical strands**, per §14.10, and **demoted from primary RQ1 evidence** per §11a.5. C1
lending remains the development case and is excluded from every generality claim.

Sources: `evaluation/C2-insurance-claims.md`, `C3-clinical-decision-support.md`,
`C4-network-incident-remediation.md` and their three findings files, which hold the modification
logs. §0 is explicit that the **author scores** in those files are *not* empirical evidence and are
retained as an audit trail only; **only the modification logs are used here**.

## 1. The three cases

| | C2 Claims | C3 Clinical | C4 Network |
|---|---|---|---|
| Domain | Insurance claims settlement | Clinical decision support | Network incident remediation |
| Regulatory intensity | High | High | Low |
| Human role | Handler in the loop | Prescriber + patient | Frequently absent |
| Reversibility | Payment — not reversible | Clinical act — poorly reversible | Config change — cheap to reverse |
| Autonomy | Bounded automated settlement | Advisory with binding stops | Agentic, multi-step |
| **All six elements used** | yes | yes | yes |
| **All nine relations used** | yes | yes | yes |
| **New element required** | **no** | **no** | **no** |
| **New relation required** | **no** | **no** | **no** |

The dimensions were chosen because they might change the answer. Reversibility did: C4 records that
it changes **what containment means**, not merely how much of it there is.

## 2. Modification log, consolidated across all eleven cases

Three constructed cases plus the eight §11a reconstructions of independently authored architectures.

| # | Gap | Where found | Occurrences |
|---|---|---|--:|
| **G-a** | **`Contribution.producerVersion`** — a contribution cannot record the version of the participant that produced it | C2, C3, C4, **A-6337 (E1)** | **4** |
| **G-b** | **`ContainmentBoundary` cannot say what it contains or why** | **A-2515 (D1), A-7120 (D4), B-107, B-1155, C-628 (D6)** | **5** |
| **G-c** | `ContainmentBoundary` is gate-shaped — no post-commit reversal | C4 (V2-2) | 1 |
| **G-d** | `ContainmentBoundary` is gate-shaped — no repair/projection | **A-6337 (D2)** | 1 |
| **G-e** | `ContainmentBoundary.bypassable` cannot express partial containment / stated residual | **B-1155 (D5)** | 1 |
| **G-f** | No `epistemicStatus` for a **preference** (will, not a claim) | C3 (V2-3) | 1 |
| **G-g** | `Participant.kind` cannot type an **organisation**, though `grantedBy` admits one | **A-7120 (D3)** | 1 |
| **G-h** | `Evidence` cannot carry a **freshness policy** (TTL, staleness) | **D-356 (D7)** | 1 |
| **G-i** | No **mode-conditional outcome** — paper/live, shadow/enforcing | **D-356 (D8/E2)** | 1 |
| **G-j** | **R5 is binary about a time-bounded property**; retention unrepresented | C4 §1.4, **reconstruction Q8** | 2 |

**Ten distinct gaps across eleven cases.**

## 3. What this changes about RQ1

### 3.1 The pre-specified disconfirming condition is still not met

§8's condition — "two or more evaluation cases require new elements or relations" — is **not met**,
now across **eleven** cases rather than three. No case required a new element. No case required a
new relation. Every one of the ten gaps is a candidate **property addition or enumeration value**.

That is the strongest claim the evidence licenses, and it is narrow: the metamodel's **shape** —
six elements, nine relations — held against three constructed domains and eight independently
authored architectures spanning surgical robotics, agentic payments, military decision support,
5G security automation, UK government benefits and vendor reference architectures.

### 3.2 …but the generality limitation is now substantially stronger

§15.5 requires that a pattern of required extensions be reported "**proportionate to how many
artifacts showed it**". The proportion has moved sharply:

- C2/C3/C4 alone: **3 gaps in 3 cases**, which C4-findings already called "not a low rate".
- With the reconstructions: **10 distinct gaps in 11 cases**, and **12 gap occurrences in the 8
  reconstructions alone**.

**Five gaps surfaced only in the independently authored architectures and never in three
constructed cases** — G-b, G-e, G-g, G-h, G-i. This is the sub-study justifying its own existence:
the author's own cases did not stress the metamodel the way other people's architectures did. It is
also the reason the generality claim must be stated more cautiously than C2/C3/C4 alone suggested.

### 3.3 `ContainmentBoundary` is the metamodel's weakest element

**Four of the ten distinct gaps (G-b, G-c, G-d, G-e) and eight of the occurrences fall on one
element**, found independently by a constructed case and by seven real architectures, each pressing
a different way:

- it cannot say **what** it contains or **why** (G-b, five occurrences);
- it cannot express containment that operates **after** the state change (G-c);
- it cannot express containment that **transforms** rather than gates (G-d);
- it cannot express containment that is **partial**, where the artifact states its own residual (G-e).

Read together: **`ContainmentBoundary` carries position and nothing else.** It records that a
control sits on the consequential path — which conventional views do not — and records nothing about
what the control is for, when it acts, how it acts, or how well. That is the single most important
thing this paper's own evidence says about its own proposal, and it must be in the Discussion, not
buried in Threats.

### 3.4 The two directions in which conformance and fidelity come apart

C3-findings §1.4 established one direction: **the rubric cannot see expressiveness gaps.** C3's
Representation B scores RCS 10 while misrepresenting the patient's refusal as a `judgment`, because
no constraint in R1–R5 asks whether the epistemic status assigned is *right*. "Conformance is not
fidelity."

The reconstruction establishes the **converse**: **the metamodel cannot record what the rubric can
see.** The §10 rubric's R4=1/R4=2 distinction turns on whether the artifact states the control's
role — and `ContainmentBoundary` has no property for it (G-b). Worse, the two disagree in both
directions on real artifacts: the viewpoint's R4 **conforms** where the rubric scored 1 (A-7120,
C-628) and **fails** where the rubric scored 1 (C-464).

**Both directions belong in Threats to Validity.** Neither instrument dominates the other, and the
paper should say so plainly rather than present the viewpoint as a refinement of the rubric.

## 4. Consolidated v2 change set — for decision, not applied

v1 remains frozen. Recorded together so v2 is opened once, deliberately, rather than drifting.

| # | Change | Evidence | Confidence |
|---|---|---|---|
| **V2-1** | `Contribution.producerVersion` | C2, C3, C4, A-6337 — **four independent cases, one a published architecture that states replay depends on it** | **Settled** |
| **V2-2** | `ContainmentBoundary.purpose` / `contains` — what failure mode the boundary answers | **Five occurrences**, incl. both ATRS records where it is the schema-mandated field | **Settled — new, and the strongest of the set** |
| **V2-3** | `ContainmentBoundary.timing` ∈ {`pre-commit`, `post-commit-reversal`} | C4 | Strong |
| **V2-4** | `ContainmentBoundary.kind` gains a transforming/repair value | A-6337 | Moderate; single case, structurally argued |
| **V2-5** | `ContainmentBoundary` efficacy — partial containment with stated residual | B-1155 | Moderate; single case, but the artifact states it in a mandated field |
| **V2-6** | `epistemicStatus` gains `preference` | C3 | Moderate; single case, broad class |
| **V2-7** | `Participant.kind` admits an organisational body, resolving the inconsistency with `grantedBy` | A-7120 | Moderate; also fixes an internal inconsistency |
| **V2-8** | Mode-conditional outcome | D-356 | Moderate; ubiquitous pattern, shape undesigned |

**V2-2 is new since C4 and is now the highest-value change in the set**, because it is the one the
study's own instrument shows the metamodel needs, on the element four independent sources
independently identified as weakest.

## 5. What this section does not claim

- These are **constructed cases written by the author**, and C1 is excluded entirely. §11a exists
  precisely because C2/C3/C4 cannot carry RQ1 alone, and §11a.5 demotes them.
- The **author scores** in the findings files are not used and are not reportable (§0).
- No claim of completeness. Ten gaps in eleven cases is not a low rate, and the honest summary is
  that the metamodel's **shape** survived contact with eleven cases while its **property set** did
  not.
