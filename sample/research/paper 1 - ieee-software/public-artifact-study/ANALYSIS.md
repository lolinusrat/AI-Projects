# §14 Analysis — public-artifact study

**Executed 11 September 2026 (§18 step 11), under §15.** Descriptive only. **No inferential
statistics**: with n = 33 non-probability-sampled artifacts, significance testing would be a worse
error than none, and the paper says so before a reviewer does.

Inputs, all frozen before this analysis: `records/CORPUS_FROZEN.json` (N=33) ·
`records/CODING_FROZEN.json` (scores, sheet sha256 `70f1a94b…`) ·
`records/LOCUS_AND_COHERENCE.json` (§11) · `reconstruction/RECONSTRUCTION_RECORD.md` (§11a).

**Two execution defects bear on how this is read, and are reported here rather than in a footnote:**
**ED-1** — coding order was not randomised across strata (C→B→D→A), so **stratum is confounded with
coding position** and any drift is indistinguishable from the stratum effect. **ED-2** — §11 was not
executed at coding and was executed after the freeze. Both are in `records/`.

---

## 1. Corpus composition

| Stratum | Source class | n | Achieved vs target |
|---|---|--:|---|
| A | Peer-reviewed publications | 12 | quota met |
| B | UK ATRS records | 8 | quota met |
| C | Vendor reference architectures | 12 | quota met |
| D | Open-source repositories | 1 | **frame exhausted at 361 — shortfall against a floor of 6** |
| | **Total** | **33** | floor of 30 met; 33 is the design's ceiling (A-14) |

Stratum D's shortfall is a measured finding, not a gap to be repaired: of 361 randomised
repositories, 209 carry no architecture document at all and one documents a consequential AI path.

## 2. Per-criterion distribution — **headline for RQ2 and RQ4**

Reported before any total, per §10.

| Criterion | 0 | 1 | 2 |
|---|---|---|---|
| **R1** Attribution | 0 (0%) | 22 (67%) | **11 (33%)** |
| **R2** Evidence identification | 0 (0%) | **29 (88%)** | 4 (12%) |
| **R3** Influence within permission | 5 (15%) | 17 (52%) | 11 (33%) |
| **R4** Containment | 5 (15%) | 12 (36%) | **16 (48%)** |
| **R5** Reconstructable justification | **8 (24%)** | 22 (67%) | 3 (9%) |

By stratum:

| | R1 (0/1/2) | R2 | R3 | R4 | R5 |
|---|---|---|---|---|---|
| A (12) | 0/9/3 | 0/9/3 | 3/6/3 | 0/6/6 | 3/6/3 |
| B (8) | 0/1/**7** | 0/7/1 | 0/0/**8** | 0/0/**8** | 0/**8**/0 |
| C (12) | 0/11/1 | 0/**12**/0 | 2/10/0 | 4/6/2 | 5/7/0 |
| D (1) | 0/1/0 | 0/1/0 | 0/1/0 | **1**/0/0 | 0/1/0 |

**Calibrated readings (§15.2 — wording follows the data, not a threshold):**

- **R2 is the flattest criterion in the corpus and the finding is unambiguous: 29 of 33 score
  exactly 1, none scores 0, and only four reach 2.** Every architecture ties *something* to
  *something*; almost none represents the point in time its evidence describes. R2 = 1 for **every
  single Stratum C artifact**.
- **R5 is the weakest: the only criterion whose mean falls below 1**, with 8 artifacts unable to
  rebuild either half and only 3 reaching 2.
- **R4 is the strongest, and this narrows the motivating claim.** Containment is fully explicit in
  **48%** of the corpus. It is not true, on this evidence, that containment is rarely represented —
  what is true is that it is represented **unevenly**: 8/8 in Stratum B, 6/12 in Stratum A, 2/12 in
  Stratum C, 0/1 in D.
- **R1 never scores 0**, so producers of information are essentially always identifiable. The
  failure is specifically the *answerable-party* clause — which the reconstruction sub-study
  quantified independently: **six of eight reconstructed outcomes have no accountable participant
  at all**.
- **Stratum B carries most of the 2s.** Of 11 R3=2s, 8 are ATRS records; of 16 R4=2s, 8 are. The
  explicitness is a property of a **mandated schema**, not of authorial care — which is the point,
  and is stated as such rather than as a quality comparison (§5).

## 3. RCS distribution

Reported **after** the per-criterion profiles, never before.

**n = 33 · median 5 · IQR 4–8 · range 3–10 · mean 5.82**

| RCS | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|---|--:|--:|--:|--:|--:|--:|--:|--:|
| artifacts | 3 | 7 | 8 | 3 | 2 | 8 | 1 | 1 |

The distribution is **bimodal** — a mode at 4–5 and a second at 8 — and the second mode is almost
entirely Stratum B. RCS is a descriptive summary, not a validated instrument, and is reported as such.

## 4. Coherence classification — **degenerate, and reported as such**

| Class | n |
|---|--:|
| Integrated | **33** |
| Linked | 0 |
| Fragmented | 0 |
| Absent/insufficient | 0 |

**This measure could not have returned any other answer on this corpus, and the paper must say so.**
§11.2's rules are applied in order; rule 2 is a **traversal** test ("without the reader traversing to
a differently-purposed artifact"), and rules 3–4, which key on locus count, are reached only if rule
2 fails. But §3's boundary rule admits the primary document plus depth-1 links *that are part of the
same architecture description* and **explicitly excludes differently-purposed material**. The
boundary rule therefore removes, by construction, exactly the traversal rule 2 tests for.

**§15.3 requires that high integration narrows or disconfirms the motivating claim and is never
reinterpreted as support.** The honest statement is narrower still: this result is **uninformative
rather than disconfirming** — the measure did not fail to detect fragmentation, it was incapable of
detecting it. Reporting 33/33 Integrated as a finding *about architectures* would be the error;
quietly dropping §14 item 4 would be a different error. Both are avoided by reporting the
distribution, the degeneracy, and the cause.

**RQ3 is therefore carried by item 5**, which the protocol already calls "the quantitative form of
the paper's central claim".

## 5. Locus matrix — **the quantitative form of the central claim**

Counts of artifacts whose evidence for that criterion was found in that locus (multiple loci per
criterion are expected and are the point of the measure).

| | L1 Architecture view | L2 Data/interface | L3 Security/policy | L4 Governance/risk | L5 Business/process | L6 Audit/ops | n (scoring ≥1) |
|---|--:|--:|--:|--:|--:|--:|--:|
| **R1** | **32** | 13 | 1 | 3 | 13 | 4 | 33 |
| **R2** | 29 | **32** | **0** | 3 | 2 | 6 | 33 |
| **R3** | 5 | **0** | **19** | 6 | 13 | **0** | 28 |
| **R4** | 17 | **0** | 14 | 12 | 14 | **0** | 28 |
| **R5** | 2 | 15 | **0** | 5 | 8 | **17** | 25 |

- **147** criterion-instances scored ≥1, carrying **285** locus assignments — **mean 1.94 loci per
  criterion-instance**, and **106 of 147 (72%) span two or more loci**.
- **Every artifact spans at least two loci; 24 of 33 span four or more.**
- **Each concern has a distinct locus signature, and several cells are empty by pattern, not by
  chance:** R2 appears in security/policy **zero** times; R3 appears in the data specification
  **zero** times and in audit/operations **zero** times; R5 appears in security/policy **zero**
  times; R3 and R4 never appear in the data specification.
- **No single locus carries more than two of the five concerns.** A reader assembling an account of
  how one consequential AI decision is governed must visit a different kind of material for each
  question: the architecture view for *who produced this*, the data specification for *what it
  rested on*, security/policy for *who was permitted*, and audit/operations for *whether it can be
  rebuilt*.

**This, not the coherence classification, is the evidence for RQ3.** The concerns are not absent and
they are not gathered; they are **distributed by kind of material**, and the distribution is
systematic.

## 6. Stratum profiles

| Stratum | RCS median | range | n |
|---|--:|---|--:|
| A Peer-reviewed | 5.5 | 4–10 | 12 |
| B ATRS | **8.0** | 7–9 | 8 |
| C Vendor | 4.5 | 3–6 | 12 |
| D Open-source | 4 | 4–4 | 1 |

**§5's warning applies and is not decorative: these are not quality comparisons.** Three further
cautions, all required:

1. **ED-1.** Strata were coded in the order C, B, D, A. Any monotone drift in applying the rubric is
   indistinguishable from the stratum effect here. The observed order does not follow the score
   order — C first scores lowest, B second highest, A last in between — which is not simple drift's
   shape, but that is an observation and not a defence.
2. **Stratum A is the widest-spread stratum** (4–10) and contains both the corpus maximum and three
   artifacts at 4. Peer review does not produce a floor; it produces variance.
3. **Stratum B's advantage is schema, not diligence.** Its R3=2 and R4=2 are 8/8 because ATRS
   mandates the fields that carry them, and its R5 is capped at 1 for all eight because ATRS
   mandates nothing that carries point-in-time capture. The template is the mechanism.

## 7. Sensitivity analysis

§12.1 requires all results recomputed with every `AMBIGUOUS` score reduced by one.

**Zero artifacts were flagged `AMBIGUOUS`, so the sensitivity analysis has an empty input and is
identical to the primary analysis.** The reason is recorded rather than left implicit: in every
contested case the §10 conditions decided, so the tie-break was never reached. Three contested cases
and their resolutions are documented in `records/CODING_FROZEN.json`. This is reported, not omitted.

## 8. Qualitative exemplars — **required (§14.9)**

A paper that only reports absence is less useful and reads as advocacy. What good representation
looks like, per criterion:

- **R1 — A-7778** (the corpus's only 10/10). Table 1 assigns an answerable party per automation
  tier: for consequential decisions, *"Supervisor approval required; structured justification
  captured"*; for critical cases, *"Senior clinical or supervisory authority required"*.
- **R2 — A-32.** A tabulated causal log with an explicit Cause column and a Unix timestamp per row:
  *"2 1727677626 Robot.task = explore Robot.wake_up = true"*. Point-in-time as a retained field, not
  a display artefact.
- **R3 — B-1915.** The most precisely bounded permission in the corpus: the record states the exact
  condition — cross-method agreement plus a sampled accuracy floor — under which machine output is
  permitted to stand unreviewed.
- **R4 — A-1804.** Four layered controls between an LLM's output and a missile launch, each paired
  with the named failure mode it answers, including one the authors state they found empirically:
  *"LLM can generate fake kill chains that perfectly conform to the JSON Schema but are tactically
  absurd… the dynamic performance evaluation module serves as a filter."*
- **R5 — A-6337.** *"The audit trace is therefore not merely a log, but a formal representation of
  the governance-induced decision transformation,"* with replay conditions and the explicit warning
  that *"unlogged hyperparameters… invalidate deterministic replay."*

## 9. Reconstruction sub-study — **headline for RQ1**

Full record: `reconstruction/RECONSTRUCTION_RECORD.md`. **§11a.3's interpretation rule is stated
before the results, not after** — information absent from the source is an RQ2 finding, not a
viewpoint failure; information present but unrepresentable is a viewpoint expressiveness failure;
a required extension is a generality limitation.

Eight artifacts, drawn before coding, reconstructed after the coding freeze. **No frozen score was
revised.** Result: **ten expressiveness failures and two generality limitations**, all reported per
§15.5.

- **The viewpoint's R4 is position-sensitive and content-blind.** `ContainmentBoundary` has no
  property for what a boundary contains or why — exactly the §10 R4=1/R4=2 distinction. C-464 and
  C-628 were both scored R4=1 by the same rubric and the viewpoint splits them in opposite
  directions; C-628 conforms on a box labelled *Autonomy Guardrails* with all three required
  properties unknown. **R4 conformance is not a containment claim.**
- In B-107 and B-1155 the unrepresentable material is the **schema-mandated risks-and-mitigations
  field that produces this study's own Stratum B finding**.
- **One finding runs the other way (V1):** R3a quantifies universally and exposed an unauthorised
  ML detector driving live 5G core reconfiguration that the rubric's R3=2 never asked about. RQ1
  evidence from an independently authored architecture.
- **R2 conforms in none of the eight.** **R1 conforms twice, both ATRS.**

**Reporting obligation carried forward:** the viewpoint's R5 and the rubric's R5 do not measure the
same thing — retention versus a design-time graph property, per the spec's own anti-scope. The
corpus R5 result must not be presented as evidence about the viewpoint's R5.

## 10. Cross-domain application (C2/C3/C4)

**Produced — `CROSS-DOMAIN-APPLICATION.md`.** Reported as illustrative application, separately from
and after both empirical strands (§14.10), and demoted from primary RQ1 evidence (§11a.5). Only the
modification logs are used; the author scores in those files are not empirical evidence (§0).

All six elements and all nine relations were used in each of C2, C3 and C4, and **none required a
new element or relation**. Consolidating their modification logs with the eight reconstructions
gives **ten distinct gaps across eleven cases**:

- **§8's pre-specified disconfirming condition for RQ1 — "two or more evaluation cases require new
  elements or relations" — is NOT met**, now across eleven cases rather than three. The metamodel's
  *shape* held; every gap is a candidate property or enumeration value.
- **The generality limitation is nonetheless substantially stronger than C2/C3/C4 alone suggested.**
  §15.5 requires proportionate reporting: 3 gaps in 3 constructed cases becomes 10 distinct gaps in
  11 cases, with 12 occurrences in the 8 reconstructions alone. **Five gaps surfaced only in
  independently authored architectures and never in the author's own cases** — which is §11a
  justifying its own existence.
- **`ContainmentBoundary` is the metamodel's weakest element**: four of the ten distinct gaps and
  eight occurrences fall on it, found independently by a constructed case and seven real
  architectures. It carries **position and nothing else** — not what the control is for, when it
  acts, how it acts, or how well. This belongs in the Discussion, not in Threats.
- **Conformance and fidelity come apart in both directions.** C3 §1.4 showed the rubric cannot see
  expressiveness gaps (RCS 10 on a view that misrepresents a patient's refusal); the reconstruction
  shows the metamodel cannot record what the rubric can see (R4's role clause), and the two disagree
  in *both* directions on real artifacts. Both belong in Threats.

An eight-item consolidated v2 change set is recorded for decision. **V2-2 (`ContainmentBoundary`
purpose) is new since C4 and is the highest-value change in the set.** v1 remains frozen.

---

## What this analysis supports, and what it does not

Stated in the §15.2 register — the wording follows the distributions.

**Supported.**
- Evidence identification is **almost never fully represented**: 29 of 33 at 1, only 4 at 2, and
  R2 = 1 for every vendor architecture in the corpus.
- Reconstructable justification is the **weakest concern measured**, and the only one whose mean
  falls below 1.
- The five concerns **live in different kinds of material**, systematically: mean 1.94 loci per
  criterion-instance, 72% spanning two or more, every artifact spanning at least two, and several
  concern×locus cells empty by pattern.
- Where a **mandated schema** exists, representation of attribution, permission and containment
  rises sharply and point-in-time capture does not — the ATRS stratum scores 2 on R1/R3/R4 almost
  uniformly and is capped at 1 on R5 for all eight.

**Not supported, and narrowed accordingly.**
- **Containment is not rarely represented.** It is the corpus's *strongest* criterion at 48%
  fully explicit. The defensible claim is about its **unevenness**, not its absence.
- **Attribution of producers is not absent** — R1 never scores 0. The claim must be narrowed to
  *answerability for the outcome*, which the reconstruction shows is missing in six of eight.
- **The coherence classification supports nothing either way.** It is degenerate for structural
  reasons and must be reported as uninformative.

**Not claimed.** No significance, no effect size, no reliability figure (§13.2 removed by A-7), no
inference from this sample to any population, and no quality ranking between strata.
