# Stratum A frame duplicate audit — 9 September 2026

**Result: this is not a new defect. It is the known, quantified, deliberately chosen consequence
of Amendment A-8, and the audit independently reproduces A-8's own numbers.**

Run at position 4,400 of Stratum A screening, on objective bibliographic identity only, without
reference to any screening outcome.

## Method

Canonical identity by the hierarchy DOI → shared DOI stem → normalised title, with an
**author-overlap guard**: rows sharing a normalised title were merged only where at least one
author surname was common, or all DOIs shared a stem after stripping version and format suffixes
(`.v1`, `/pdf`), or authorship was unknown for a member. Groups whose members had disjoint known
authorship were **flagged and not merged**.

Generic and very short titles (`Editorial`, `Introduction`, anything under 25 normalised
characters) were excluded from the identity key.

## Findings

| | |
|---|--:|
| Frame rows | 14,683 |
| Exact-DOI duplicates | **0** — the frame is already deduplicated on DOI |
| Merge groups by canonical identity | 776 |
| Extra rows attributable to duplication | **951 (6.48%)** |
| Groups flagged, NOT merged (title match, disjoint authors) | 7 |
| Unique artifacts if repaired | **13,732** |

Composition of the duplicated rows: 1,512 of 1,741 carry deposit DOIs (Zenodo, arXiv, Figshare);
the remainder are publisher-side duplicates — Figshare version DOIs (`.v1`, `.v2`, `.v4`),
online-first versus issue DOIs, and one article carried under two journal DOIs.

## Why this is not a new defect

**Amendment A-8 already identified this population, quantified it, and chose to retain it.**

| | A-8 (7 Sep 2026) | this audit (9 Sep 2026) |
|---|--:|--:|
| Reading A — deduplicated frame | **13,725** | 13,732 |
| Reading B — canonical frame in force | **14,683** | 14,683 |
| Difference | **958 (7.0%)** | 951 (6.48%) |

**1,692 of the 1,748 `DOI_CONFLICT`-flagged rows fall inside this audit's merge groups.** The audit
has, in substance, re-derived Reading A.

A-8 was adopted **pre-freeze and pre-randomisation**, with both readings computed before either was
selected, and it chose Reading B on an explicit failure-mode argument:

> "Reading A's error destroys frame membership irreversibly: a distinct work is merged away and
> never enters the randomised order, and nothing downstream can recover it. Reading B's error is
> recoverable at screening, where X3 excludes the duplicate with a recorded reason. Uncertainty
> therefore resolves to retention rather than exclusion."

A-8 also names the exact population the guard in this audit protects — "genuinely distinct works
sharing a generic title — two different `Editorial.` items in *Inf. Softw. Technol.* 1996, two
`Currents.` columns in *IEEE Softw.* 2007". **This audit's 7 flagged-not-merged groups are that
population**, found independently: among them two *IEEE Software* 2022 items sharing the title
"Software design trends supporting multiconcern assurance" with entirely disjoint author sets, and
a 2022/2023 pair on AI technique optimisation where one is retracted. Reading A would merge each of
those pairs into a single work and delete the other from the frame permanently.

Reading A is **already retained** as `searches/stratum-A/stratum-A-frame.json` and A-8 already
commits to reporting it as a sensitivity figure.

## Consequence for the X3 duplicates found during screening

Positions 2543 and 9365 carry the same article as position 33 (A-033); positions 3708 and 3941 are
one article deposited twice. Recording the later occurrences X3 is **exactly the recovery mechanism
A-8 specified**, not a symptom of an unrepaired frame.

## What this audit is good for

1. **It is the empirical confirmation A-8 promised.** The predicted duplication materialised at the
   predicted rate, and the recovery mechanism is working.
2. **It supplies the §16 sensitivity figure** in a stronger form than a bare count: 776 groups, the
   composition of the duplicated rows, and 7 identified cases where deduplication would have been
   wrong.
3. **It gives an unequal-sampling-probability figure that must be reported.** Retention is not free:
   an artifact duplicated *k* times had *k* opportunities to be drawn. A-8 accepted that trade
   knowingly; the manuscript must state it rather than leave it implicit.

## Recommendation

**Do not repair or re-randomise the frame.** Doing so would reverse a pre-randomisation amendment
that was adopted with these numbers in hand, would adopt the reading A-8 rejected, and would
irreversibly delete at least 7 identified genuinely-distinct works. Continue screening under
Reading B with X3 handling duplicates, and report this audit as the A-8 sensitivity analysis.

Machine-readable group listing: `records/A-frame-duplicate-audit-2026-09-09.json`.
