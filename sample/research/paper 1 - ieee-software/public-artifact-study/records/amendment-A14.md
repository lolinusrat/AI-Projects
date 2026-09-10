# Amendment A-14 — corpus target is a planned maximum, not a required achieved sample (§8)

**IN FORCE. Adopted 9 September 2026.** Applied to Protocol v3.7; all earlier versions preserved
unmodified.

## Timing

Adopted after Stratum D reached frame exhaustion and before corpus freeze. No R1–R5 score exists
for any artifact.

## Defect

§8's operative design is already **quota-or-frame-exhaustion**: "Screening within a stratum stops
when its target is met or its randomised frame is exhausted, whichever comes first," and a stratum
that cannot reach its floor "is reported as a shortfall … never topped up." That is unambiguous.

But §8 also presents "**Total 40**" in the quota table without saying what 40 is. Read alongside
the per-stratum floors it can be mistaken for a required achieved sample size. It is not, and it
was never operative: the stopping rule makes 40 a **planned maximum** that frame exhaustion may
legitimately prevent. Stratum D's result (1 of a possible 8) makes the ambiguity live, and leaving
it unresolved invites a reviewer — or a later reader of this protocol — to treat a legitimate
shortfall as a failure to execute the design.

This is a wording defect, not a design change. Nothing about how screening runs changes.

## Change

§8 is clarified to state:

> **40 is the planned maximum and target of the design, not a required achieved sample.** The
> achieved corpus is whatever the frozen frames and the §7 criteria yield under the stopping rule.
> A stratum that exhausts its randomised frame before meeting its target contributes what it has,
> and the shortfall is reported with the frame size and the exclusion tally. The **total floor of
> 30** remains the threshold below which the corpus is reported as insufficient for the §14
> analysis plan.

## Arithmetic recorded at adoption

With Stratum C frozen at 12 and Stratum D exhausted at 1:

| | |
|---|--:|
| Fixed contributions (C + D) | **13** |
| Maximum still available (A 12 + B 8) | **20** |
| **Maximum possible final corpus** | **33** |
| **Protocol total floor** | **30** |
| Therefore A + B must contribute at least | **17 of 20** |
| Combined shortfall tolerable across A and B | **3** |

Sensitivity, recorded so it stays visible during execution:

| If B reaches | A must reach | for the corpus to clear 30 |
|--:|--:|---|
| 8 | 9 | |
| 7 | 10 | |
| 6 | 11 | |
| 5 | 12 | A at cap; no margin |

## Standing instruction attached to this amendment

**This arithmetic must not influence any screening decision.** It is recorded for planning and for
honest reporting, not as a target. The §7 criteria, their order, and the EC-1 evidence standard are
unchanged, and a stratum reaching its quota must remain an outcome of the frozen order rather than
something screening reaches for. If A and B together fall short of 17, the corpus is reported as
below floor with its exclusion tallies — the same way Stratum D is reported — and §14 is
reconsidered on the record rather than the criteria being loosened to reach a number.

## What is NOT changed

- I1–I7, X1–X3, their order and their meaning.
- Per-stratum targets, floors, caps.
- The stopping rule, the shortfall rule, or the prohibition on topping up.
- Seed 20260906 or any frozen frame or order.
