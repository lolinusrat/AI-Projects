# Amendment A-8 — conflicting-DOI records retained

**IN FORCE. Adopted 7 September 2026.** Applied to Protocol v3.3; v3.2 and all earlier versions
preserved unmodified.

## Timing — stated exactly

**What had occurred:** Stratum A enumeration complete (arXiv 619, OpenAlex 6,171, DBLP 34,133
across ten streams); the §6.7 coverage audit executed; the frame assembled under **both** rule-2
readings for comparison.

**What had not occurred, and is what this amendment governs:** no Stratum A frame freeze, no
randomisation, no screening, no coding, no reconstruction draw. **A pre-freeze,
pre-randomisation amendment.**

## Defect

§6.6 rule 2 ("normalised title + year") carries no DOI qualifier, while rule 3 does ("where a
record carries no DOI"). Under "the first rule that applies" this admitted two readings, and the
drafting did not settle it. Both were computed before either was selected:

| | Reading A (literal) | Reading B |
|---|--:|--:|
| in-window works | 13,725 | 14,683 |
| `DOI_CONFLICT` flags | 790 | 1,748 |
| rule-2 conflicting pairs | 1,238 | 1,238 |

Difference: **958 works, 7.0%** — material, not an edge case.

**Bibliographic character of the conflicts** (examined on bibliographic grounds only; no
eligibility or architecture content considered): two distinct populations. Genuinely distinct
works sharing a generic title — two different `"Editorial."` items in *Inf. Softw. Technol.*
1996, two `"Currents."` columns in *IEEE Softw.* 2007 — which Reading A merges into one work; and
one work carrying duplicate DOIs (Zenodo deposits alongside publisher DOIs), which Reading A
correctly merges and Reading B duplicates.

## Change

> Where records match on normalised title + year but carry **different** normalised DOIs, they
> are **not** merged solely under §6.6 rule 2. Both records are retained and flagged
> `DOI_CONFLICT`. This resolves bibliographic identity uncertainty conservatively before
> randomisation and prevents a potentially distinct work from being removed from the sampling
> frame. No eligibility or substantive architecture information was considered in making this
> decision.

## Reason

**Failure-mode asymmetry.** Reading A's error destroys frame membership irreversibly: a distinct
work is merged away and never enters the randomised order, and nothing downstream can recover it.
Reading B's error is recoverable at screening, where X3 excludes the duplicate with a recorded
reason. Uncertainty therefore resolves to **retention rather than exclusion** — the same logic
already adopted for `TITLE_COLLISION` in v3.2, now applied consistently.

The decision was made from the comparative counts and the bibliographic character of the
conflicts, both computed before selection, and against the author's convenience: the retained
frame is 958 works larger and requires more screening, not less.

## Effect

Stratum A's canonical frame is the Reading B assembly. The Reading A assembly is retained as
`stratum-A-frame.json` and reported as a sensitivity figure; the canonical frame is
`stratum-A-frame-doi-governs.json`. No change to §3, §4, §5, §7, §8, §10, §11, §11a, §12, §13,
§14 or §15, to the seed, or to the corpus target of 40. No collected data is affected; both
frames were assembled from the same saved raw responses.
