# RESUME HERE — Paper 1 public-artifact study

**Last updated: 10 September 2026 (sixth session: ⭐ STRATUM A SCREENING FRAME EXHAUSTED at 14,683 — 9 inclusions (provisional), zero pendings. All four frames are now exhausted or stopped. Final eligibility is UNRESOLVED pending capture-failure resolution and adjudication; corpus construction is nearly done and the empirical study has not started.)** Read this first. Everything is reconstructable from files on
disk; nothing depends on a chat session.

**Objective (set by the author):** get Paper 1 submission-ready fast. Prof. Gill asked for one or
two published papers before progressing the PhD discussion, so publication is priority 1.
Working venue **JSS** (A-4); final venue decided after results.

---

## 1. Governing documents

| | |
|---|---|
| **Protocol in force** | `../public-artifact-study-protocol-v3.7.md` |
| Superseded, preserved | v1, v2, v3, v3.1, v3.2, v3.3, v3.4, v3.5, v3.6 — **never edit a frozen version; create the next** |
| Amendments A-1 … A-15 | `records/amendment-A*.md` and §19 of each version |
| Execution clarification EC-1 | `records/execution-clarification-EC1-screening-evidence.md` |
| Execution clarification EC-2 (Stratum D instrument corrections) | `records/execution-clarification-EC2-stratum-D-instrument-corrections.md` |
| Execution clarification EC-3 (**how §7 applies to ATRS records — governs Stratum B**) | `records/execution-clarification-EC3-ATRS-records.md` |
| Execution clarification EC-4 (**§6.5 capture failure vs I7 — governs Stratum A**) | `records/execution-clarification-EC4-capture-failure-vs-I7.md` |
| Execution clarification EC-5 (**what establishes the A0 peer-review route — governs Stratum A**) | `records/execution-clarification-EC5-A0-evidence.md` |
| **EC-6 (A0 venue continuity — FROZEN 10 Sep 2026, before A closes)** | `records/execution-clarification-EC6-A0-venue-continuity.md` |
| **EC-7 (the I3 consequential boundary — FROZEN 10 Sep 2026, before adjudication)** | `records/execution-clarification-EC7-I3-consequential-boundary.md` |
| **A-15 human screening validation** (design frozen; sample NOT yet drawn) | `records/amendment-A15.md`, `human-validation/draw_validation_sample.py` |
| Human checking sheet (regenerable) | `REVIEW.md` ← `make_review.py` |
| Execution record | `records/execution-record-2026-09-06.md` |
| A-12 position mapping | `records/A12-position-mapping.json` (old→new positions) |
| EC-1 audit | `records/EC1-audit-stratum-C.json` |

**Seed 20260906** everywhere. **Corpus target 40** (A 12 / B 8 / C 12 / D 8), floors 6, caps 14.

## 2. State — **Stratum A screening frame exhausted; final eligibility unresolved pending pre-specified capture-failure resolution and adjudication.** A 9 (provisional), C 12/12, B 8/8, D 1/8; operational count 30.

> **Say it that way, and not "screening complete".** The frame was exhausted at position 14,683.
> The 35 capture failures are **not** a continuation of sequential frame screening — they are
> already-encountered execution cases awaiting resolution. **The manuscript must never say Stratum A
> screening continued after frame exhaustion, because it did not.**

| Stratum | Frame | Frame SHA-256 | Order SHA-256 | Screened | In-order INCLUDE | Next pos |
|---|--:|---|---|--:|--:|--:|
| A | 14,683 | `d8e959f8e8d6cdba` | `015ef6988bfbe653` | **14,683 — FRAME EXHAUSTED** | **9** | — |
| B | 8,025 | `0eabbc4c95376d02` | `4ef0bf3ef8923538` | 2,052 | **8 — TARGET MET** | — **stopped at 2052** |
| C | 4,996 | `b6a9f1204d84ec22` | `3a0bb1eadfe63243` | 766 | **12 — TARGET MET** | — **stopped at 766** |
| D | 361 | `c400da065b6c8dfe` | `3b74973bf8257e1d` | **361 — FRAME EXHAUSTED** | **1 — SHORTFALL** | — |

All eight hashes were re-verified on 10 Sep 2026 and match.

Stratum A's canonical frame is `searches/stratum-A/stratum-A-frame-doi-governs.json` (Reading B,
per A-8). Verify all eight hashes on resume before doing anything.

> ### A-013 REMOVED FROM THE CORPUS — resolved 9 Sep 2026
>
> **A-013 failed A0 on corroboration and is no longer an inclusion.** Its A0 pass rested on the
> Zenodo deposit asserting *South African Computer Journal* 38(2):22-33 — depositor-supplied
> metadata Zenodo does not verify. Corroboration failed: genuine SACJ articles carry DOI prefix
> `10.18489` and no such DOI matches this title in OpenAlex or Crossref; Crossref's complete SACJ
> record shows volume 38 **issue 1** but no issue 2; and the deposit sits in a bulk pattern of
> consecutive duplicate Zenodo DOIs asserting SACJ. Re-recorded `EXCLUDE` /
> `A0-PEER-REVIEW-UNVERIFIED`. **Corpus 24 → 23; Stratum A 3 → 2.** Full evidence:
> `records/PROVENANCE-QUERY-A013.md`.
>
> *(An earlier note here said "there is no volume 38". That was wrong — SACJ does have a volume 38;
> the `sacj.cs.uct.ac.za` OJS site is simply stale at Vol. 35 No. 1 (2023). The corroboration fails
> for the stronger reason above.)*
>
> ### EC-5 IS EXTENDED BY THAT RECORD — applies from position 451
>
> **Where A0 rests on a deposit asserting a journal publication, corroborate the assertion against
> the publication record** — a matching DOI under the journal's own prefix, or the article in the
> journal's issue listing. EC-5's artifact-level marker test (ISSN, venue DOI, Received/Accepted
> dates) is read off a document the depositor produced and cannot by itself establish that the
> named venue published the work.

> ### ▶ NEXT ACTION — the frame is exhausted; resolve the open execution cases, then adjudicate.
>
> `verify_logs.py` exits 0; A is contiguous 1..14683 with **zero pendings**; all nine current
> inclusions are captured in `corpus/` with SHA-256 and manifests. **Do not reopen any stratum, and
> do not add methodological machinery** unless retrieval or adjudication exposes an actual defect —
> the protocol has accumulated enough safeguards (author, 10 Sep 2026).
>
> **Order fixed by the author. Do not reorder. Do not compute N until every step before it is done.**
>
> 1. **Manual retrieval of all 35**, queue `records/CAPTURE-FAILURES-TO-RETRIEVE.md`. Strict
>    position order, no triage, no eligibility impression recorded. Automated routes exhausted
>    (71 attempts, 16 hosts, 0 PDFs) — needs a browser, and a library login where available
>    (logged as a route class distinct from public OA).
> 2. **Identity + hash of successful captures.** Stage to `retrieval-staging/<pos>/`, hash on
>    arrival, establish identity against the DOI and publication record.
> 3. **Frozen-criteria screening of successful captures** — A0 → I1 … X3, per EC-1/4/5/6/7.
>    **Without looking at the corpus count.**
> 4. **EC-6 venue-continuity audit**, position order, over every A inclusion and questionable A0
>    pass. Six of the nine are in scope. Failures leave even if A then falls below its floor.
> 5. **EC-7 adjudication of the two marginal clusters, IN ONE TABLE**:
>    `case | AI output | represented use | downstream decision/action | consequence | exact evidence
>    (quoted) | I3 result`.
> 6. **A-13819 vs POS 6662 — the I1 adjudication.** Re-decide the two expository-leaning cases
>    together.
> 7. **Resolve the final Stratum A inclusion set** (and write `records/stratum-A-freeze.json` here,
>    recording **frame exhaustion at 14,683**, not a quota stop — there is no separate "close A"
>    step before the audits, because the audits are what settle the set).
> 8. **Calculate achieved N.** Only here.
> 9. **Corpus freeze — `CORPUS_FROZEN.json`.**
> 10. **A-15 human-validation draw** (`human-validation/draw_validation_sample.py`).
>
> **No R1–R5 coding before that freeze.** Then: A-13 reconstruction draw → R1–R5 coding →
> reconstruction → 14-day washout recode → fragmentation/coverage analysis → JSS rewrite.

**Execution-order rules in force (author's direction, 9 Sep 2026).**

1. **Run B to 8 inclusions or frame exhaustion. Do not switch strata mid-stratum.** The order is
   frozen and the tooling works; context-switching buys nothing and muddies the execution history.
2. **Resolve flagged marginal cases in a single adjudication pass after B is closed**, not
   individually as they arise. Paired adjudication reduces criterion drift. **B-459 must be
   re-decided together with C-1507**, and not in isolation — see §8.
3. **Do NOT re-test Stratum A's seven `I7-ACCESS` exclusions until B is frozen**, and then only if
   there is a pre-existing protocol basis or a *newly documented* access defect. **Determination
   made 9 Sep 2026: there is no such new defect.** The Microsoft Learn correction in §10 was a
   different host (learn.microsoft.com) reached by a different route; Stratum A's seven were
   IEEE/ACM/T&F/MDPI/Zenodo publisher blocks already characterised in §10 at the time they were
   recorded, and Unpaywall was already used to separate genuinely-closed from merely-blocked. A
   re-test now, with A material to the 30-floor arithmetic, would read as selective rescue and
   would breach A-14's standing instruction. Leave them.
4. **Do NOT project inclusion rates in either direction (author, 10 Sep 2026).** 7 inclusions by
   position 8,400 is a major change from 2 by 4,400 — so the early "one per ~2,000" figure is dead.
   But the recent burst must not be projected either. **Sequential random screening does exactly
   this: yield clusters.** Do not use any running rate to decide how much of the frame to screen,
   how hard to retry a retrieval, or how to read a marginal case.
5. **Rate figures are execution notes, never results prose.** Write "three inclusions were observed
   among the first 1,200 screened positions", not "one inclusion per 400". Any projection stays in
   this file.

**Stratum A is IN PROGRESS — resume at position 12401, the FINAL block (12401-14683, 2,283
positions).** 12,400 of 14,683 screened (84.5%), **7 inclusions** (A-033, A-091, A-2515, A-2563,
A-3085, A-6889, A-7778), all seven captured. **Blocks 8401-10400 and 10401-12400 produced ZERO
inclusions between them** — 4,000 consecutive positions, after 5 inclusions in the preceding 4,000.
That is the clustering the no-projection rule anticipates; it is not evidence the frame is exhausted.

**✅ THE FIVE PENDING POSITIONS ARE RESOLVED — 10 September 2026. Stratum A has no pendings.**
Zenodo's HTTP 504 outage had become an HTTP 403 network block, so they were resolved *without*
Zenodo: each deposit's **corroborating non-deposit DOI — the one that carried A0 — is itself a
retrieval route**, and it had never been tried. All five retrieved from the publisher at HTTP 200.
EC-4's terminal capture-failure rule was therefore never reached. Outcome: **2515 INCLUDE
(marginal), 2563 INCLUDE (marginal), 3085 INCLUDE, 2823 EXCLUDE I3, 3829 EXCLUDE I3.**
Records: `records/PENDING-RESOLUTION-zenodo-five-2026-09-10.md` (route, A0, venue question) and
`records/PENDING-FIVE-assessment-2026-09-10.md` (gate by gate).

**⚠ 35 `S6.5-CAPTURE-FAILURE` positions — step 1, a RETRIEVAL-ORDER-BLINDED (NON-TRIAGE) pass.**

**The work queue is `records/CAPTURE-FAILURES-TO-RETRIEVE.md`.** Work from that file, in strict
screening-position order, with no triage, and record **no eligibility impression** during retrieval.
The protection is **not** literal title blindness — the retriever sees titles and needs them to
verify identity. The protection is that **relevance cannot determine retrieval selection or
effort**. All 35 are `is_oa=true`; **I7 passes for every one**, and all 35 are **UNKNOWN with
respect to I1–I6** — never substantive exclusions, because the evidence to apply those criteria was
never obtained. §16 reports them as unresolved execution cases. On failure
the `S6.5-CAPTURE-FAILURE` outcome stays intact — **a browser failure is NOT converted to
`I7-ACCESS`**, which the protocol nowhere defines as a terminal classification after a manual pass.

**Automated routes are exhausted.** On 10 Sep 2026 every OA location listed by Unpaywall and
OpenAlex was attempted for all 35 — 71 route attempts across 16 hosts. **Zero PDFs were obtained**;
every HTTP 200 returned a bot challenge or a metadata-only landing page. This pass needs a real
browser, and where available an institutional login (recorded as a distinct route class from public
OA). Per-position attempt logs are in the queue file.

> **Blinding defect, stated rather than hidden.** The screening log's `note` field for the 20
> positions recorded on 10 Sep 2026 already carries relevance impressions written during screening,
> and an earlier version of this paragraph named five of them as "likeliest inclusions". That prose
> pre-dates the blinding rule and is part of the recorded provenance, so it has not been deleted from
> the log — but it is removed from here, and appears nowhere in the queue file. **Do not consult
> those `note` fields until retrieval is complete.**

**Stratum A near-misses for the EC-7 adjudication (a separate, later pass — not retrieval):**
**12820** (TwinArch, excluded at I2), **13814** (ATLAS-Liver, excluded at I1 as an opinion piece),
**12947** (excluded at I6, the study's first, for being written in Ukrainian) and **6420**
(conversational telephony).

**Stratum A frame duplication — AUDITED 9 Sep 2026, NOT a defect.** Positions 2543 and 9365 carry
the same article as position 33 (A-033); 3708 and 3941 are one article deposited twice. A full-frame
audit found **776 duplicate groups, 951 extra rows (6.48%)**. **This is the known and deliberately
chosen consequence of Amendment A-8**, which computed both readings pre-randomisation and retained
the duplicated frame (Reading B, 14,683) over the deduplicated one (Reading A, 13,725) on an
explicit failure-mode argument: merging away a genuinely distinct work is irreversible, whereas a
duplicate is recoverable at screening via X3. The audit re-derives Reading A almost exactly (13,732
vs 13,725) and 1,692 of the 1,748 `DOI_CONFLICT` rows fall inside its merge groups. Its
author-overlap guard independently found **7 groups where deduplication would have been wrong** —
the population A-8 named. **Do not repair or re-randomise the frame.** Record:
`records/A-frame-duplicate-audit-2026-09-09.md` (+ `.json`).

**Two things this audit obliges the manuscript to report:** the A-8 sensitivity figure in its
stronger form, and the unequal-sampling-probability consequence — an artifact duplicated *k* times
had *k* chances to be drawn. A-8 accepted that trade knowingly; §16 must state it rather than leave
it implicit.

**Stratum D shortfall record: `records/stratum-D-shortfall.json`.** The randomised frame is
**exhausted** at 361 with **1** inclusion against a floor of 6. Per §8 this is reported as a
shortfall with the frame size and exclusion tally, and is **never** topped up from another stratum
or by unsystematic search. Do not reopen Stratum D.

**Stratum C freeze record: `records/stratum-C-freeze.json`.** Stopping position **766**; 766
positions screened; 754 exclusions (I1 420, I2 251, I3 68, I7 13, I5 2); **zero pending positions
below the 12th inclusion**. The seven remaining PENDING positions (818, 3610, 3657, 3849, 4174,
4218, 4962) all sit above the stopping position and are out of scope under the §8 stopping rule.

## 3. The 14 included artifacts

**Stratum A (9) — FINAL, frame exhausted 10 Sep 2026. All captured in `corpus/` with files, SHA-256 and boundary manifests.**

| Artifact ID | pos | What | note |
|---|--:|---|---|
| A-033 | 33 | Engineering Scalable and Compliant Payment Systems for Autonomous Agentic Commerce (JISEM) | |
| A-091 | 91 | The Future of Vehicle Maintenance: Fleet Management through Auto Diagnosis, Digital Twins and AI (IJRSI) | |
| **A-2515** | 2515 | Neural ERP Mesh: BCI for Cognitive ERP Navigation in High-Stakes Medical Environments | **MARGINAL** — I3(c), the C-070 line |
| **A-2563** | 2563 | Agentic AI in Claims Processing (JoCAAA) | **MARGINAL** — B-459 cluster |
| **A-3085** | 3085 | The Proactive Paradigm: Multi-Agent AI for Autonomous Network Operations | clean I3(b): BGP resets, QoS, backbone reroutes |
| **A-6889** | 6889 | SFI2: Enhancing Network Slicing Architectures with ML (IEEE Access) | clean I3(b); **arXiv copy captured, not the version of record** |
| **A-7778** | 7778 | AI-Assisted Workflow Orchestration in Regulated Healthcare Contact Centers (IJISAE) | **MARGINAL** — B-459 cluster |
| **A-12553** | 12553 | ESG Reporting Lifecycle Management with LLMs and AI Agents (ICSA-C) | I3(c) under **EC-7 Rule 2**; **arXiv copy captured** |
| **A-13819** | 13819 | Supporting Intelligence in Disaggregated O-RANs (IEEE Access) | clean I3(b); **MARGINAL on I1** — adjudicate with POS 6662 |

**Stratum C (12) — FINAL, frozen 9 Sep 2026.** All twelve are captured in `corpus/` with files,
SHA-256 and boundary manifests. ⚠️ Artifact IDs encode PRE-A12 positions for C-022 and C-009;
the post-A12 position is what the stopping rule used.

| Artifact ID | pos | Title |
|---|--:|---|
| C-027 | 27 | Microsoft Copilot Studio + MCP Gateway in SAP Integration Suite |
| C-070 | 70 | Automating Background Checks for Reporting & Audits (marginal, I3 limb c) |
| C-101 | 101 | Improving Workforce Health and Safety |
| C-022 | 377 | Retail Pricing Agent (supervisor + 3 agents) |
| C-009 | 394 | Connected Lodging Properties (edge ML actuation) |
| C-395 | 395 | Automotive Technician, Multimodal Agentic AI (supervisor + 6 agents) |
| **C-400** | **400** | **Building Travel Assistants Using Amazon Bedrock Agents — agent completes real bookings** |
| C-445 | 445 | Content Moderation (A2I human-in-the-loop) |
| C-464 | 464 | Physical AI / autonomous machines |
| **C-628** | **628** | **SAP Safety Inspection — embodied AI agents, results to S/4HANA EHS** |
| **C-706** | **706** | **Live Chat Content Moderation with Generative AI (Bedrock Guardrails + Claude Haiku)** |
| **C-766** | **766** | **Predictive Maintenance with Amazon Monitron — IoT Events raises an ERP work order (marginal)** |

**Displaced out of the corpus, exactly as A-12 anticipated.** These were inclusions found outside
the in-order prefix and are NOT part of the 12. Their `corpus/` directories are retained for
provenance only:

| Artifact ID | pos | Why it is out |
|---|--:|---|
| C-778 | 778 | Real-Time Casino Player Analytics — a genuine INCLUDE, but found *after* the 12th |
| C-057 | 1507 | Problematic Betting & Gaming — cached from the pre-A12 order |
| C-308 | 3469 | Health-insurance prior authorization — cached from the pre-A12 order |
| C-167 | 4872 | Dynamic Pricing for Airlines — cached from the pre-A12 order |
| C-372 | 4914 | Automating Non-Conformance Reviews — cached from the pre-A12 order |

## 4. Immediate next steps, in order

1. ~~C: 8 → 12~~ **DONE.** Frozen at 12; `records/stratum-C-freeze.json`.
2. ~~D: 0 → 8~~ **DONE — frame exhausted, shortfall at 1.** `records/stratum-D-shortfall.json`.
3. ~~B: 0 → 8~~ **DONE — target met at position 2052.** `records/stratum-B-freeze.json`.
4. ~~A: screening~~ **Frame exhausted at 14,683 with 9 inclusions (provisional).** No sequential
   frame screening remains in any stratum. What remains in A is resolution of 35 already-encountered
   capture failures, plus the EC-6 and EC-7 audits — see §2.
   Per the execution-order rules above, the seven `I7-ACCESS` cases may now be revisited, but
   **only** on a pre-existing protocol basis or a newly documented access defect — the 9 Sep 2026
   determination was that no such defect exists.
5. ~~Capture the Stratum A inclusions~~ **DONE — all seven are in `corpus/`.** Two follow-ups:
   compare A-6889's captured arXiv copy against the IEEE Access version of record, and retrieve the
   five `S6.5-CAPTURE-FAILURE` positions by hand (§2).
6. **Adjudication pass on flagged marginals** (§8). The cluster has grown to **seven**: B-459,
   B-1898, B-2052, C-1507, B/454, **A-2563** and **A-7778**; plus the separate records cluster
   C-070 / POS 141 / POS 615 / **A-2515**; plus the recorded near-misses including **pos 6420**.
   Do this once, before coding.
7. **Freeze the corpus** → draw the 8 reconstruction artifacts under **A-13** → R1–R5 coding →
   reconstruction → analysis → JSS rewrite.

**Corpus arithmetic now (A-14). ⚠ 30 IS AN OPERATIONAL COUNT, NOT THE CORPUS COUNT.** C 12 + B 8 +
D 1 = 21 fixed; A stands **provisionally** at 9, so the operational count is **30** — level with the
floor, and therefore exactly the number that must not be treated as settled. **No floor determination may be
made until the EC-6 venue-continuity audit and the EC-7 adjudication have both run** (author's
direction, 10 Sep 2026). **Four** of A's nine are marginal under EC-7 (A-2515, A-2563, A-7778,
A-13819) and **six** are in scope of the EC-6 audit, so the figure can still fall. It can also rise:
35 capture failures remain unretrieved and several are plausible inclusions. Screening is over, so
this arithmetic can no longer bias a screening decision — **it must not bias an audit decision
either.**

**Fixed execution sequence (author, 10 Sep 2026):**
`record EC-6/EC-7` ✅ → `continue A from 8401 unchanged` ✅ → `resolve the capture failures
uniformly` → `close A formally` → `EC-6 venue-continuity audit over all affected A records` →
`EC-7 adjudication of the two marginal clusters, in one table` → **only then** compute the achieved
corpus size.

## 5. Open decisions needing the author

1. **Stratum A publisher access.** Seven exclusions recorded `I7-ACCESS` may be mislabelled.
   **EC-4 now gives the rule**: publicly retrievable but uncapturable here is
   `S6.5-CAPTURE-FAILURE` with I7 passing; no public route at all is `I7`. Apply it to all seven
   **together, after A closes**, as a labelling correction — not selectively, and not now. Two
   fresh cases (positions 32 and 50) were recorded under the new label in this pass.
2. ~~Stratum D: continue or declare the shortfall?~~ **Resolved by execution.**
3. ~~§11a draw versus the D shortfall.~~ **Resolved: Amendment A-13.** Up to two artifacts per
   stratum subject to availability; freed slots reallocated in descending order of eligible stratum
   size, ties by fixed stratum order, all draws seeded 20260906. On the corpus as it stands that
   yields **A=2, B=2, C=3, D=1**, computed by the rule at draw time rather than fixed.
4. ~~Corpus size wording.~~ **Resolved: Amendment A-14.** 40 is the planned maximum, not a required
   achieved sample; the total floor of 30 stands. Maximum possible corpus is **33**; A+B must
   contribute **≥17 of 20**. **This arithmetic must not influence any screening decision** — see
   A-14's standing instruction.

5. **VENUE CONTINUITY — RESOLVED AS A RULE, PENDING AS AN AUDIT. See `EC-6`.** The screener's
   original framing was wrong and is corrected there: **current Crossref registrant metadata is not
   reliable evidence of who published an article**, because a DOI prefix transfer rewrites the
   metadata attached to genuine historical articles. The frozen rule tests **publication-sequence
   continuity at the article's own publication date**, and explicitly forbids "looks predatory",
   publisher reputation, APCs and the current registrant as criteria.
   **A-033 and A-091 do NOT leave the corpus merely because their publisher metadata looks odd** —
   each needs article-specific continuity verification, and each stands or falls on that.
   **Outstanding work:** run the audit **uniformly over every A inclusion and every questionable A0
   pass**, in position order, **after A closes** — never selectively, never before. Articles that
   fail leave the corpus even if A then falls below the floor. Six inclusions are in scope today
   (A-033, A-091, A-2515, A-2563, A-3085, A-7778); EC-6 carries the table and the note that a
   **2026** Computer Fraud & Security article needs continuity established *to 2026*, so EC-6 must
   not be read as a blanket rescue.

6. **Evidence defect in the A0 record (bounded, mostly harmless).** `screen_a_block.py` writes the
   generic `A0_basis` "see screen_a_block A0 determination (DBLP, DOAJ, or corroborated deposit)"
   and **discards the corroborating DOI it computed**. 67 Stratum A positions passed A0 by the
   deposit-corroboration route; 53 carry the specific DOI, 14 did not. Five of those 14 are the
   positions resolved on 10 Sep and now carry it; the other nine are all excluded at I1 or X3, where
   the A0 evidence is not load-bearing. ~~Fix the script to persist `corroborating_doi`~~ **DONE 10 Sep 2026** — `screen_a_block.py` now
   writes `corroborating_doi` into the log entry; it is also a retrieval route (§10). The nine
   historical entries are left as they are, the A0 evidence not being load-bearing for an I1/X3
   exclusion.

## 6. Pending positions (blocked, not decided)

**None. All four strata are free of unresolved pendings — Stratum A included, as of 10 Sep 2026.**

- **A:** **no pendings remain.** The five Zenodo pendings were resolved on 10 Sep 2026 via the
  corroborating-DOI publisher route (see §2). Earlier: positions 32, 37 and 50 were resolved on 9 Sep 2026. 37 was a transient Zenodo rate block
  — it retrieved on retry, A0 passed on the journal route, and it was excluded at I3 on the
  artifact. 32 and 50 are **`S6.5-CAPTURE-FAILURE`** under EC-4: both are open access and publicly
  retrievable, but this environment cannot capture them (MDPI 403 plus an Anubis proof-of-work
  challenge on the Umeå DiVA copy; Taylor & Francis 403 with no alternative location). **I7 passes
  for both.** A now has 0 pendings, 2 inclusions and 48 exclusions across positions 1-50.
- **B:** none below the stopping position (2052).
- **C:** none below the stopping position (766); seven remain above it and are out of scope.
- **D:** none; frame exhausted.

**EC-4 matters for the §5 open decision.** It gives the mechanical rule for separating an
environment capture failure from an I7 eligibility failure. The seven existing `I7-ACCESS`
exclusions were **deliberately not relabelled** in this pass — that correction is applied to all
seven together after A closes, never selectively while A decides whether the corpus clears its
floor.

## 7. Cumulative exclusion profile (the emerging result — do NOT write it up yet)

- **B (2,052 screened to the stopping position, 2,044 excluded):** I1 1,963, I2 63, I3 17, I7 1
- **C (766 screened to the stopping position, 754 excluded):** I1 420, I2 251, I3 68, I7 13, I5 2
- **D (361 screened, frame exhausted, 360 excluded):** D-FRAME 208, I3 83, I1 39, I2 30
- **A (14,683 screened — FRAME EXHAUSTED, 14,674 excluded, 0 pending):** I1 9,125, A0-PEER-REVIEW-UNVERIFIED 4,699, A0-NOT-PEER-REVIEWED 640, I3 111, S6.5-CAPTURE-FAILURE 35, I7 29, I7-ACCESS 15, X3 14, I2 5, I6 1

**⚠ NEW FINDING, 10 Sep 2026 — the core software-architecture venues are largely closed.** Of the
**15** Stratum A exclusions recorded `I7` (no public retrieval route exists at all, per EC-4),
**11 are at ECSA, ICSA, ICSA-C or ICSA Companion** — the field's primary architecture venues — with
the remainder at IST, JSS and NSE@ICSE. A further 24 positions are `S6.5-CAPTURE-FAILURE`
(retrievable in principle, not from here). **This is a §16 threat with teeth for a study about
*public* artifacts:** Stratum A systematically under-samples exactly the venues whose subject is
software architecture, because their proceedings are paywalled. It must be reported with the
numbers, and it must not be phrased as a claim about the literature's content.

**The Stratum D result is the sharpest finding in the study so far, and it is a measured one.**
Of 361 randomly ordered GitHub repositories meeting the §6.4 frame (≥1,000 stars, AI/agent/MLOps
topic), **209 have no architecture document at all**. Of the **152 that do**, the exclusions fall:

| first failing | n | what these are |
|---|--:|---|
| I3 | 83 | has an AI component, but the represented outcome is a response, an index, a trained model, a cheaper token bill or a generated artefact |
| I1 | 38 | the "architecture document" is an ADR, a design-system palette, a principles list, a PR plan, a TODO or a tutorial |
| I2 | 30 | a genuine architecture description with no AI component in it |
| INCLUDE | 1 | D-356 |

**Among the 361 repositories in the frozen Stratum D frame, only one satisfied the study's full
architecture and consequential-outcome inclusion criteria** — Fincept Terminal, where an LLM tool
call `place_order(symbol, qty, side)` routes through `UnifiedTrading` to
`BrokerAdapter::place_order` against 16 live brokers. The rest of the frame documents
**frameworks, runtimes, serving infrastructure and developer tooling**.

> **Manuscript wording rule — apply to every stratum.** Claims of this kind must stay tied to the
> frame and the operational criteria, never generalised to the ecosystem. Write "among the N
> artifacts in the frozen Stratum X frame, only k satisfied the study's inclusion criteria", not
> "only k repositories/architectures in the world do Y". The measured statement is the stronger
> one because it is exactly what was measured, and the generalised one invites the obvious
> challenge that the frame, the star threshold and the §4 window did the work.

Recurring shapes worth remembering when coding: AI systems whose represented outcome is an
**insight, a query result, a generated artefact, or a trained model** fail I3; and repeatedly a
**consequential path contains no AI** (Perfect Order, SAP CAP events-to-business-actions, retail
marketplace, SWIFT, the Temenos Payments Hub at C/640, World Monitor at D/212) or **AI-adjacent
framing conceals rule-based logic** (fraud detection by Timestream queries, threshold-based anomaly
flagging, SAP ETD pattern analysis, MHP FleetExecuter at C/798 whose "unique combination of
artificial intelligence" appears only in marketing prose).

**The Stratum B separation — an OBSERVATION, not yet a conclusion.** Hold this until the corpus is
frozen and coded; it is stated here so it is not lost, not so it can be written up. In Stratum B
the clearest *consequential automated decision logic* and the *AI-bearing systems* are largely
disjoint sets:

| the tool | what it decides | why it is out |
|---|---|---|
| Student Loans Company Postgraduate Assessment Rules (C/314) | sole decision tool for postgraduate student finance, England and Wales | I2 — RETE rules engine, states plainly it is not AI |
| Student Loans Company Advanced Learner Loan Rules (B/1602) | sole decision tool for Advanced Learner Loan finance, England | I2 — rules engine |
| Probation Service Effective Proposal Framework (B/1083) | shortlists Pre-Sentence Report proposals and licence conditions; mandatory for all practitioners | I2 — "uses a rule-based algorithm" |
| DESNZ Warm Homes: Local Grant (B/2206) | whether a household may even submit a grant referral | I2 — rule-based eligibility comparison |
| CQC Fees Calculator (B/1790) | the annual fee a provider is invoiced | I2 — deterministic fee arithmetic |
| STA Reception Baseline Assessment Routing (B/131) | which questions a reception-age child is shown | I2 — rules engine |

while the AI-bearing records overwhelmingly fail I3 because they assist retrieval, drafting,
classification or recommendation with no represented consequential outcome — GOV.UK Chat, Ask HMRC
online, the Cafcass, Barnet, NS&I, LGSCO and DBT chatbots, HMT HERMeS, the CPS Correspondence
Drafting Tool, the DBT BI Subject Tagger, HMRC Organisational Listening, Natural England Living
England, FCDO Consular Digital Triage, and Cabinet Office Assist, whose record states it "is not to
be used as a decision-making tool".

If it survives coding, the claim is about **what public architecture artifacts represent**, and it
must be stated against the frame and the operational criteria, never generalised. See the wording
rule above.

The I3 exclusions that most sharpen the paper's claim are the **chat, RAG and agent-framework
reference architectures**: C/273 and C/423 (Microsoft Foundry chat), C/717 (GraphRAG), C/718 (RAG
on Bedrock), C/749 (investment analysis), and in D the whole of LangChain, CrewAI, AutoGPT,
LlamaIndex-adjacent tooling, vLLM, SGLang, LiteLLM, MLflow and Kubeflow. These are the industry's
most-published AI architectures and essentially none of them represents what happens after the
model answers.

## 8. Recorded consistency pairs — a reviewer may re-decide these together

> **The I3 boundary is now FROZEN in `EC-7` (10 Sep 2026), before the adjudication pass and before
> Stratum A closes.** Three rules: (1) an AI output satisfies I3 only where the represented workflow
> shows it **changes, constrains, prioritises, triggers, recommends, determines, or supplies
> substantive content to** a consequential decision or action — mere availability to a human,
> informational display or generic "decision support" language is **insufficient**, an explicit
> "not used to make decisions" disclaimer is strong contrary evidence, and where the only
> represented fact is that practitioners may see the output, **I3 fails**; (2) I3(c) requires that
> the AI output **materially determines the content of an authoritative or contestable record**
> retained or used in a consequential process; (3) self-directed elasticity does not satisfy I3(b).
>
> **The seven-case cluster is adjudicated in ONE TABLE, not narratively case by case**, with
> columns: `case | AI output | represented use | downstream decision/action | consequence | exact
> evidence (quoted) | I3 result`. Narrative adjudication is what produced the drift EC-7 removes.

| Included | Excluded | The line drawn |
|---|---|---|
| C-009 (hotel) | POS 212 (airports) | Structurally near-identical IoT+edge-ML. C-009's guidance describes "intelligent room controls" and its diagram shows arrows back into device groups; 212's outcome is monitoring, dashboards and notification. |
| C-372 (NCR disposition) | POS 349 (Maximo), POS 131 (Tulip Vision) | C-372: a human selects a final disposition and agents queue rework. 349/131 terminate at operator review — even though 131's model classifies "pass or fail". |
| C-070 (background checks) | POS 141 (ReadForMe), POS 615 (doc processing) | C-070's AI output becomes an immutable, contestable compliance record about a person; the others produce audio/extracted content for a user. |
| — | POS 324 (loan defaults), 100, 274 | Excluded as AutoML/MLOps pipelines terminating in a deployed model, despite highly consequential subject matter. |
| C-706 (live chat moderation) | POS 273, 423 (Foundry chat) | All three are LLM chat architectures. C-706's model verdict withholds a message from other users and is retained as a record; the Foundry architectures return a grounded answer and stop. |
| C-400 (travel assistant) | POS 749 (investment analysis), 718 (RAG) | C-400's agent action group "connects to booking systems to complete the booking". 749 and 718 terminate at a summary or a generated response for a human to read. |
| C-766 (Monitron → ERP work order) | POS 778 (casino analytics, out of corpus) | Both are ML-over-telemetry. C-766 raises an ERP work order at Step 7; 778's second path only "recommends" maintenance — 778 was included on its *offer* path, not its maintenance path. |
| **B-459 (NEET risk score)** | **B-1898, B-2052, C-1507, and against B/454 (DVSA MOT Risk Rating), excluded** | **ADJUDICATE AS ONE CLUSTER UNDER EC-7, IN ONE TABLE.** The cluster is now seven: B-459, B-1898, B-2052, C-1507, B/454, **A-2563**, **A-7778**. All four included cases are caseload prioritisation: an AI output about a *named person* determines who a caseworker contacts and when, with the record disclaiming that the tool "decides". B/454 was excluded because its subject is a *business*, the outcome is the *ordering* of routine visits every station receives anyway, and §3.1 explicitly narrows it. That line is thin. The manuscript needs an operational distinction between **output available as context** and **output contributing to a represented consequential decision or action**; until it exists these five must be re-decided together, not one at a time. |
| **A-3085, A-6889 (network actuation)** | **POS 7143, POS 7550 (autoscaling one's own microservices)** | **DECIDED — EC-7 Rule 3, frozen 10 Sep 2026.** AI acting on the **operated domain** (BGP reset, QoS modification, rerouting, slice reconfiguration) alters externally meaningful operational state and **can pass I3(b)**. A system adjusting **its own computational resources** to maintain its own performance is internal runtime control and is **excluded**, unless the source explicitly connects it to a separately represented consequential outcome. Otherwise Kubernetes HPA, serverless scaling and replica management would all become "consequential AI action". 7143/7550 were excluded at I1 in any case, so I3 was never reached for either. |
| **A-2515 (neural ERP selection written to the case record)** | **POS 6420 (conversational telephony, near miss)** | Both are AI-mediated interfaces to enterprise systems of record. A-2515 was included because the classifier's confirmation "automatically enters the selection decision into the surgical case documentation system". 6420 was excluded because its own stated principle is a "divide between conversational intelligence and data access", with consequential operations held under deterministic control. Thin; re-decide together. |
| C-778 (casino offers) | C-057 (problematic betting) | Same industry, comparable ML, opposite ends: one targets the player, the other protects them. A reviewer may wish to re-decide these together. |

## 9. How to screen (EC-1)

```
position → cached artifact judgment? replay
        → unambiguous I1/I2 failure? record immediately
        → otherwise RETRIEVE and assess
```
Gates in order: **A0 (Stratum A only) → I1 → I2 → I3 → I4 → I5 → I6 → I7 → X1 → X2 → X3.**

- Title/URL exclusion **only** where unambiguous: marketplace/partner/video cards, or purely
  infrastructural concerns (networking, migration, storage, certificates, tagging). A
  **business-domain system title is NOT unambiguous** — the Tulip MES correction proved a title with
  no AI vocabulary can still contain SageMaker, Lookout for Vision and Rekognition.
- **Ambiguity always resolves toward retrieval**, never exclusion.
- **Inclusions are never decided on title/URL.** For Stratum C that means READING THE DIAGRAM:
  `sips -s format png diagram.pdf --out diagram.png`, then view it. C-009 and POS 212 both turned on
  the diagram rather than the prose.
- On inclusion: capture per §6.5 into `corpus/<ID>/` with files, SHA-256, boundary manifest.
- Record every decision with `first_failing`, `basis` and `ec1_audit`.
- **Screening and coding stay separate.** Observations about an artifact's apparent R4 structure are
  notes only. **No R1–R5 score exists for anything.** Corpus freezes before coding (§18).

## 10. Environment gotchas (hard-won; do not rediscover)

- **A recorded retrieval failure is not proof of a permanent block. RETRY BEFORE RECORDING ONE.**
  On 9 Sep 2026 all ten C pendings below the stopping position returned HTTP 200 on the first
  re-attempt with an ordinary desktop User-Agent plus `Accept-Language: en-US`. That included the
  three Microsoft Learn pages recorded as authorization walls. **The earlier note that Microsoft
  Learn "systematically removes Azure AI architecture content" was wrong**, and it was about to
  become a §16 threat-to-validity claim in the paper. Microsoft Learn pages do render an
  "Access to this page requires authorization" banner *as boilerplate above real content* — the
  banner is not evidence of a block. One of the ten re-retrievals (POS 400) was an INCLUDE that
  changed the corpus. Any remaining `I7-ACCESS` exclusion in Stratum A should be re-tested the
  same way before §5's acquisition amendment is drafted.
- **`corroborate()` HAS NOW FAILED THREE DIFFERENT WAYS. Treat every deposit-route A0 PASS as
  provisional until eyeballed.** (1) It discarded the corroborating DOI it computed — fixed 10 Sep,
  the DOI is now persisted and is also a retrieval route. (2) Short or generic titles false-match —
  guarded 10 Sep, see below. (3) **Its deposit blocklist omitted preprint servers**, so a
  Preprints.org DOI (`10.20944`) was accepted as corroboration of peer review at position 11297.
  Prefixes added: 10.20944, 10.1101, 10.26434, 10.31234, 10.22541, 10.32942, 10.31730.
  **10.12688 (F1000Research) deliberately NOT added — it is peer reviewed.** Audited before
  patching: zero recorded A0 passes rested on a preprint corroboration (141 corroborating DOIs
  checked) and no recorded entry's own DOI carried a newly added prefix, so no earlier decision
  changed.
- **`corroborate()` FALSE-MATCHES ON SHORT OR GENERIC TITLES.** It tests
  `title[:40].lower() in candidate_title.lower()`, so a deposit titled "Technical note" matched
  unrelated IODP Technical Notes and was handed a spurious A0 PASS (position 8812, now recorded
  `A0-PEER-REVIEW-UNVERIFIED`). **Audited and bounded:** of the 105 A0 PASSes reached by the
  deposit-corroboration route, only two others have a title shorter than the 40-character window —
  positions 4712 ("PATHFINDER") and 5688 ("Namma Raitha") — and both already fall at I1, where the
  A0 evidence is not load-bearing. **A guard now flags these automatically** (`SHORT_TITLE = 45`) and prints them at the end of a
  block run; it deliberately does NOT change the automatic decision, so blocks screened before and
  after the patch stay comparable. It caught its first case immediately: position 10583, titled
  `'HANU'`, had matched an Ayurvedic clinical study on TMJ osteoarthritis because "hanu" occurs in
  that title. Treat a corroboration whose matched container-title is unrelated as no corroboration
  at all.
- **A deposit's corroborating DOI is a RETRIEVAL ROUTE, not just an A0 evidence token.** This is
  how the five Zenodo pendings were cleared on 10 Sep 2026 after Zenodo blocked us outright. Where
  A0 passed by corroboration, try the publisher copy (`https://doi.org/<corroborating DOI>`, then
  the article page's `citation_pdf_url` meta tag) **before** considering `S6.5-CAPTURE-FAILURE` or
  `I7`. Small OJS publishers do not bot-block. `screen_a_block.corroborate()` computes this DOI and
  currently throws it away — see §5.7.
- **HAL uses an Anubis proof-of-work bot challenge** ("Making sure you're not a bot!"), on
  `hal.science` and its institutional subdomains alike, and on every URL form — `/document`,
  `/file/<name>.pdf`, versioned and unversioned. Same challenge as the DiVA copy in EC-4's position
  32. **epj-conferences.org** returns 403 on both PDF and abstract pages. **Elsevier/ScienceDirect**
  returns a ~2.7 kB challenge page via doi.org and 403 directly.
- **MDPI and SpringerOpen cannot be captured from here, by any route tried.** MDPI returns HTTP 403
  on both the PDF URL and the article landing page; SpringerOpen/link.springer.com return a
  3,038-byte JavaScript/CSP challenge on the counter PDF, the article page and the content PDF.
  Unpaywall and OpenAlex list no alternative location for these records. Both are EC-4
  `S6.5-CAPTURE-FAILURE` with I7 passing — not I7 failures.
- **arXiv and institutional preprints are a real capture route for closed publisher venues.**
  Unpaywall indexes them: it found the arXiv copy for IEEE Access (A-6889) and for an ECSA paper
  (pos 7350). Check `oa_locations`, not just `best_oa_location`. Where the captured copy is a
  preprint rather than the version of record, say so in the manifest — A-6889 carries that caveat.
- **Watch for over-narrow regex when detecting AI vocabulary.** A detector written as
  `\b(...|predict)\b` silently misses "predictive", which made Amazon Monitron predictive
  maintenance and retail video analytics look AI-free. Two genuine candidates were nearly excluded
  at I2 on that bug. Verify a no-AI verdict against the artifact body, not a keyword count.
- **AWS Prescriptive Guidance URLs without a trailing `.html` return a meta-refresh shell** of
  ~1.1-1.3 kB carrying only `subtitle`/`abstract` meta tags. Follow the `URL=` target
  (usually `introduction.html` or `welcome.html`) against the URL's *directory*, not the URL
  itself, or you will fetch a 404 and record a false I7.
- **`docs.aws.amazon.com/solutions/` pages are server-rendered**, so the guidance prose and the
  numbered steps ARE in the initial HTML. Do not assume a JS shell.
- **Never launch long jobs with `nohup`** — they get reaped, and the harness reports the launcher's
  exit as the job's. Use harness background mode. `pgrep -fc` is not valid BSD syntax and silently
  returns 0.
- **DBLP** 503s for ~an hour if hit harder than ~8 s spacing.
- **GitHub** unauthenticated: 60 core calls/hour. `raw.githubusercontent.com` isn't API-limited but
  only probes known paths — use `git/trees?recursive=1` for a definitive answer. `gh auth login`
  would lift the limit to 5,000/hour and make Stratum D fast. (`gh` IS authenticated on this
  machine as of 9 Sep 2026 — scopes gist, read:org, repo, workflow.)
- **Publisher blocks:** IEEE returns an empty HTTP 202 bot challenge; ACM, T&F, MDPI and Zenodo
  return 403 to curl *and* WebFetch. **Unpaywall** (`api.unpaywall.org/v2/<doi>?email=…`) gives an
  authoritative `is_oa` and is how genuinely-closed was distinguished from merely-blocked.
- **A relevance search is never a sampling frame.** Rejected for that reason: Crossref (A-6),
  Microsoft Learn generic search, GOV.UK `q=`. Enumerate categories, not queries.
- **OpenAlex lacks abstracts for 22% of works**, publisher-correlated (Elsevier 38.8%, Springer
  1.0%), so TITLE-ABS queries silently degrade to title-only. Recorded as a §16 threat; query NOT
  rewritten.
- PDF text: a venv with `pypdf` is at
  `/private/tmp/claude-501/-Users-nusrat-Desktop-AI-Projects-sample-research-paper-1---ieee-software/815bf371-37ec-4f63-805c-4917ca8c1050/scratchpad/venv/bin/python`
  (system python3 does NOT have pypdf). PDF→PNG: `sips`. SAP Architecture Center diagrams are
  fetchable as `.svg` and `.drawio` from the page's own asset links, and the SVG's text labels
  extract cleanly with a regex — that is how C-628's I4 was verified.
- Batch retrieval pattern that works: write `pos\turl` lines to a tsv, then
  `while IFS=$'\t' read -r pos url; do curl -sL -m 18 -A "$UA" -o "x$pos.bin" "$url" & done < f.tsv; wait`

## 11. Standing rules

- Uncertainty resolves to **retention**, never silent exclusion (A-8).
- Inclusion is mechanical. The diversity of the C artifacts is an outcome of the randomised order,
  never a reason any of them is in.
- Don't change a frame because its yield is inconvenient. §8: quota reached or frame exhausted.
- **No further amendments** unless execution is blocked or a genuine validity defect appears. Twelve
  is enough; A-12 was justified only because it was a real unequal-sampling defect.
- Six of ten §6.3 vendor registry sources and several §6.2 institutional sources could not be
  enumerated for an architecture category. Must be reported with the results.
