# Hostile-reviewer pass on DRAFT11

**12 September 2026.** Written as a JSS reviewer attempting to *reject*, not to improve. Each
objection is ranked, anchored to the exposed passage, and dispositioned:
**ANSWERED** (already in the manuscript) · **FIX** (wording or evidence restructuring, no research
redesign) · **IRREPARABLE** (must stand as an explicit limitation).

The frozen methodology is not reopened. Every FIX below is argumentation, wording, or analysis of
already-frozen scores.

---

## FATAL — objections that would end the paper if they land

### H1. "The instrument is the artifact. The gap is defined into existence." — **FIX**

> *Exposed:* §4.1, §7 Construct. The corpus study codes published architectures against R1–R5, which
> are the proposed viewpoint's own conformance constraints. A reviewer writes: *"The authors invent a
> viewpoint, derive a rubric from it, and discover that architectures which were not written to that
> viewpoint do not satisfy it. This is circular. Any sufficiently novel viewpoint would produce this
> result."*

This is the strongest available objection and the manuscript currently concedes it rather than
answering it. **It is answerable, and the answer is already in the data.**

If the rubric mechanically manufactured a gap, scores would be uniformly low. They are not:

- **R4 is fully explicit in 48% of the corpus** — the rubric's *most demanding* criterion, requiring
  both the control and its stated role, is the one architectures satisfy most often.
- **R1 never scores 0** in 33 artifacts.
- **Stratum B scores 2 on R1, R3 and R4 almost uniformly** — an entire stratum largely satisfies the
  instrument.

An instrument that cannot distinguish is not one that finds 48%, 0% and near-ceiling performance in
one stratum. **And the locus matrix is independent of the rubric's normative force altogether**: it
records *where* evidence was found, not whether it sufficed. A reviewer who rejects R1–R5 entirely
still has to account for 285 locus assignments across 147 instances with cells empty by pattern.

**Action:** add a short paragraph to §7 Construct making this defence explicitly, instead of leaving
the reader to assemble it. Currently the manuscript states the threat and stops.

### H2. "The headline comparison is confounded by your own admission." — **FIX (evidence now exists)**

> *Exposed:* §7, ED-1; §5.2 stratum table; §6.5. The most striking claim is the schema effect —
> stratum B far above C — and ED-1 concedes stratum is perfectly confounded with coding position.
> A reviewer writes: *"One coder, no reliability estimate, coded in stratum blocks. The authors
> report the confound and proceed to build their practice recommendation on the confounded
> comparison."*

ED-1's own record proposed a within-stratum drift diagnostic and **it had not been run**. It has now
been run, on frozen scores — analysis, not recoding:

| | R1 | R2 | R3 | R4 | R5 | RCS |
|---|---|---|---|---|---|---|
| Stratum A (n=12) | +0.31 | +0.14 | −0.34 | +0.10 | +0.14 | **+0.14** |
| Stratum B (n=8) | −0.25 | +0.08 | — | — | — | **−0.11** |
| Stratum C (n=12) | −0.39 | — | −0.19 | −0.31 | +0.47 | **−0.18** |

Spearman ρ between within-stratum coding position and score. Within a stratum, coding position is
*not* confounded with stratum, so this bears on drift directly.

**Result: no consistent drift signal.** Of 11 cells with defined variance, 6 are positive and 5
negative; the largest is |ρ| = 0.47; the three RCS correlations have inconsistent signs and are all
small. Four cells are undefined because the scores are constant — stratum B's R3, R4 and R5 do not
vary at all, which is itself the schema effect rather than drift.

**This is weak evidence and must be reported as weak** (n ≤ 12 per stratum; a null at this power is
not much). It does not dissolve ED-1. But it converts "we cannot address this" into "we tested for it
in the only way available and found no sign of it", which is a materially different review position.

**Action:** add the diagnostic to §7 under ED-1, with the power caveat stated in the same breath.

### H3. "You pre-registered a measure that could not vary." — **FIX (framing)**

> *Exposed:* §5.3. A reviewer writes: *"The coherence classification — described in the protocol as
> the direct test of the thesis — returns 33/33 and could not have returned anything else. That is a
> design error discovered at analysis time, and it undermines confidence in the rest of the
> pre-registration."*

The manuscript discloses this unusually well, and the disclosure is a genuine strength. But it
currently reads as *confession*. It should read as *diagnosis*: two individually reasonable frozen
rules — a depth-one boundary and a traversal-based coherence test — interact so that one nullifies
the other. That is a transferable methodological finding for anyone pre-registering a document-corpus
study, not merely an error report.

**Action:** reframe §5.3's closing sentences to state the general lesson. Keep every fact.

---

## MAJOR

### H4. The two R1–R5 sets are different things with identical names. — **FIX, and cheap**

> *Exposed:* throughout. §3.2 defines conformance constraints R1–R5; §4.3 defines coding criteria
> R1–R5; §5.6 reports "R4 conforms" and "R4 = 2" within pages of each other, meaning different things.
> §6.4's whole point is that the two come apart — which is hard to follow when they share names.

This is the most reader-hostile feature of the manuscript and the easiest to fix. A reviewer who
misreads this will conclude the paper is confused about its own instruments.

**Action:** rename one set. Keep **R1–R5** for the coding rubric (it is the empirical instrument, and
the reproducibility package uses those labels throughout). Rename the conformance constraints to
**C1–C5**. Mechanical, no content change, large legibility gain.

### H5. "Ten gaps in your own metamodel — why are you publishing v1?" — **FIX**

> *Exposed:* §6.2, §6.3, Table 10. A reviewer writes: *"The authors' own evaluation finds ten
> representational gaps, four on a single element. Fix the metamodel and resubmit."*

The answer exists but is not stated: **freezing v1 through its own evaluation is a methodological
requirement, not an oversight.** Revising the metamodel in response to the cases that tested it would
destroy the evaluation's independence, exactly as revising scores in response to reconstruction would.
The v2 change set is specified and deliberately not applied.

**Action:** one explicit sentence in §6.3. Without it, this is a plausible reject-and-resubmit.

### H6. "Distributed reasoning is provenance and governance repackaged." — **ANSWERED, strengthen**

> *Exposed:* §2.1. A reviewer writes: *"Each concern already has a literature. Integration under a new
> name is a modest contribution for a journal."*

Largely answered by the new design-time/runtime sentence. The strongest available reinforcement is
empirical rather than rhetorical: **the locus matrix is a finding you cannot obtain without the
framing.** No provenance or governance paper reports that five accountability concerns occupy
systematically disjoint architectural loci, because none of them treats the five as one concern set.

**Action:** add half a sentence to §2.1 pointing forward to §5.4 as the framing's empirical payoff.

### H7. Self-evaluation of the viewpoint. — **IRREPARABLE**

> *Exposed:* §4.6, §7. The viewpoint's author selected the criteria, wrote the rubric, drew the
> sample, performed every reconstruction, and judged every gap.

The input changed — independently authored architectures rather than self-written cases — and the
`ABSENT` sentinel makes each judgment auditable. The *judgment* remains self-assessment. Stands as a
limitation. **Already stated; do not soften, do not over-defend.**

### H8. n = 33, with n = 1 in one stratum. — **ANSWERED**

Reported as a measured finding (209 of 361 repositories carry no architecture document). No
stratum-level claim is made about open source. Watch only that no sentence generalises from D.

---

## MODERATE

| # | Objection | Disposition |
|---|---|---|
| H9 | ED-2: loci assigned after scores were known | **ANSWERED** — disclosed, mechanically completeness-checked; residual judgment conceded |
| H10 | Depth-one boundary rule drives coherence and shapes loci | **ANSWERED** — stated, justified, uniform; sensitivity conceded as irreducible |
| H11 | Frame duplication → unequal sampling probability | **ANSWERED** — disclosed with the *k*-chances consequence stated |
| H12 | 34 unresolved retrievals, 10 before the stopping position | **ANSWERED** — reported as unresolved rather than converted to exclusions |
| H13 | Published descriptions omit what internal artifacts hold | **ANSWERED** — named as the central external-validity limit |
| H14 | Exemplars are quoted from the coder's own reading | **FIX** — trivial: note they are verbatim and auditable in the deposit |

## MINOR

- Abstract is long for JSS; compressible once figures land.
- Figure 1 is the only figure in a paper whose contribution is empirical (see the figures step).
- "Reasoning Coherence Score" is introduced in Table 7 without ever being named in the text as RCS.

---

## Verdict

**No FATAL objection survives as fatal.** H1 and H2 were the two genuinely dangerous ones, and both
are now answerable from evidence already in hand — H1 from the score distribution itself, H2 from a
diagnostic that ED-1 had specified but nobody had run.

**The residual irreparable risk is H7**, self-evaluation, which is intrinsic to a single-author
viewpoint paper and is already stated plainly.

**Highest-value actions, in order:** H4 (rename C1–C5) · H2 (add the diagnostic) · H1 (state the
anti-circularity defence) · H5 (why v1 is frozen) · H3 (reframe as methodological finding) ·
H6 (point §2.1 forward to §5.4).
