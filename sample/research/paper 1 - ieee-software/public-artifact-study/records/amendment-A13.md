# Amendment A-13 — reconstruction draw under stratum availability (§11a.1)

**IN FORCE. Adopted 9 September 2026.** Applied to Protocol v3.7; all earlier versions preserved
unmodified.

## Timing

Adopted **after** Stratum C was frozen at 12 and Stratum D was screened to frame exhaustion, and
**before the corpus freeze and before any reconstruction artifact is drawn**. No R1–R5 score
exists for any artifact. The §18 order is unchanged: freeze corpus → draw → code.

## Defect

§11a.1 specifies the reconstruction sub-study draws **2 artifacts per stratum**, 8 in total. That
wording presumes every stratum reaches at least 2 eligible artifacts. Stratum D's randomised frame
was screened to exhaustion at 361 positions and yielded **1** inclusion (D-356). §11a.1 is
therefore unexecutable as written.

This is a genuine execution blocker, which is the standing-rules condition for an amendment.

## Options considered, and why they were rejected

**Run the sub-study on A/B/C only.** Rejected. It would systematically exclude the single stratum
whose corpus result is most extreme — the stratum where 209 of 361 repositories carry no
architecture document at all and only one documents a consequential AI path. Dropping D would
remove the most distinctive evidence from the sub-study precisely because it is distinctive.

**Top D up by relaxing criteria or searching outside the frame.** Rejected outright: §8 forbids
topping up a stratum from another stratum or by unsystematic search, and it would corrupt the
shortfall result, which is itself a finding.

**Choose the recipient of the freed slot by judgement.** Rejected. Any after-the-fact choice of
recipient is discretion exercised with the outcome partly in view.

## Change

§11a.1's "2 per stratum" is replaced by:

> **Up to two independently authored artifacts per stratum, subject to stratum availability.**
> Where a stratum contains fewer than two eligible artifacts, **all** available eligible artifacts
> in that stratum are included, and the remaining reconstruction slots are reallocated across the
> other strata by the pre-specified seeded procedure.
>
> **Reallocation rule (frozen).** Freed slots are offered to the other strata **in descending
> order of eligible stratum size** — the number of artifacts that stratum contributes to the
> frozen corpus. Ties are broken by fixed stratum order A, B, C, D. A stratum may receive at most
> one freed slot before every other stratum has been offered one. Within a stratum, every
> reconstruction artifact — original allocation and freed slot alike — is selected by the same
> seeded random procedure under **seed 20260906**, never by judgement.

The total remains **8**.

## Consequence under the corpus as it stands

Stratum D contributes 1 artifact, so it takes 1 reconstruction slot and frees 1. Stratum C is the
largest contributor at 12, so under the frozen rule the freed slot goes to C. The resulting
allocation is:

| Stratum | Corpus contribution | Reconstruction artifacts |
|---|--:|--:|
| A | up to 12 | 2 |
| B | up to 8 | 2 |
| C | 12 | **3** |
| D | 1 | **1** |
| **Total** | | **8** |

C receives the extra slot **because the rule places it there**, not because it was chosen. If
Stratum A or B ends up contributing more artifacts than C, the same rule reassigns the freed slot
accordingly; the allocation is computed at draw time from the frozen corpus, not fixed here.

## What is NOT changed

- I1–I7, X1–X3, their order and their meaning.
- §8 quotas, floors, caps and the stopping rule.
- §11a.2 procedure, §11a.3 frozen interpretation rule, §11a.4 residual limitation.
- The requirement that the draw happen **before any coding** (§18 step ordering).
- Seed 20260906.

## Note on D-356 as a reconstruction artifact

D-356 is retained in the sub-study by this amendment. It is an unusually informative case: the
artifact already documents the consequential path explicitly — model output → tool invocation →
MCP/service dispatch → `UnifiedTrading::place_order` → broker execution. It therefore tests
whether the Reasoning Viewpoint adds representational value even where the source architecture
already represents an AI action path well, rather than only where the source is silent. This is
stated as motivation for retaining the stratum, not as a hypothesis about the outcome; §11a.3's
frozen interpretation rule governs how the result is read.
