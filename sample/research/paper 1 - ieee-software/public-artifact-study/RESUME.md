# RESUME HERE — Paper 1 public-artifact study

**Last updated: 9 September 2026 (second session: C frozen 12/12; D exhausted 1/8; B target met 8/8; only A remains).** Read this first. Everything is reconstructable from files on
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
| **A-15 human screening validation** (design frozen; sample NOT yet drawn) | `records/amendment-A15.md`, `human-validation/draw_validation_sample.py` |
| Human checking sheet (regenerable) | `REVIEW.md` ← `make_review.py` |
| Execution record | `records/execution-record-2026-09-06.md` |
| A-12 position mapping | `records/A12-position-mapping.json` (old→new positions) |
| EC-1 audit | `records/EC1-audit-stratum-C.json` |

**Seed 20260906** everywhere. **Corpus target 40** (A 12 / B 8 / C 12 / D 8), floors 6, caps 14.

## 2. State: corpus 23 of 40 — **C 12/12, B 8/8, D 1/8; A 2/12 in progress at position 4401**

| Stratum | Frame | Frame SHA-256 | Order SHA-256 | Screened | In-order INCLUDE | Next pos |
|---|--:|---|---|--:|--:|--:|
| A | 14,683 | `d8e959f8e8d6cdba` | `015ef6988bfbe653` | **4,400** | **2** | **4401 — IN PROGRESS** |
| B | 8,025 | `0eabbc4c95376d02` | `4ef0bf3ef8923538` | 2,052 | **8 — TARGET MET** | — **stopped at 2052** |
| C | 4,996 | `b6a9f1204d84ec22` | `3a0bb1eadfe63243` | 766 | **12 — TARGET MET** | — **stopped at 766** |
| D | 361 | `c400da065b6c8dfe` | `3b74973bf8257e1d` | **361 — FRAME EXHAUSTED** | **1 — SHORTFALL** | — |

All eight hashes were re-verified on 9 Sep 2026 and match.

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
4. **Rate figures are execution notes, never results prose.** Write "three inclusions were observed
   among the first 1,200 screened positions", not "one inclusion per 400". Any projection stays in
   this file.

**Stratum A is IN PROGRESS — resume at position 4401.** 4,400 of 14,683 screened (30.0%), **2
inclusions** (A-033, A-091), both captured.

**⚠ 5 PENDING positions must be resolved before A closes: 2515, 2563, 2823, 3085, 3829.** All are
Zenodo deposits that passed A0 by corroboration; Zenodo returned HTTP 504 on the record API on two
attempts — a server-side outage, not a block and not an EC-4 capture failure. Retry when Zenodo
recovers. Three of them are on-topic on their titles (agentic AI in insurance claims processing;
governed hyperautomation for CRM/ERP; multi-agent AI for autonomous network operations).

**Stratum A frame contains duplicates (X3).** Position 2543 corroborates to journal DOI
`10.52783/jisem.v11i1s.14197` — the identical article already included at position 33 as **A-033**.
Positions 3708 and 3941 are the same article deposited twice under consecutive Zenodo identifiers.
Both recorded X3. This is the Stratum A analogue of the Stratum C frame defect repaired by A-12,
and **the duplicate rate should be quantified across the whole A frame before the corpus is
frozen** — if the same article can occupy two randomised positions, the sampling is not what the
protocol assumes.

**Block workflow, in order:**
```
A_SCRATCH=<scratch> python3 screening/fetch_a_block.py  <start> <end>
A_SCRATCH=<scratch> python3 screening/screen_a_block.py <start> <end>   # A0 (EC-5 + deposit corroboration), then I1-I4
#   -> prints the residue needing hand-reading; decide those individually and append
python3 screening/verify_logs.py                                        # ALWAYS before committing
```
**`verify_logs.py` exists because a path bug silently lost a whole block.** An inline recording
script loaded from `screening/` but wrote to the study root, creating a stray
`screening-log-stratum-A.json` there; the next run then rebuilt the log from the stale copy and
750 decisions vanished from the tracked file. They were recovered from the stray file and merged,
and the verifier now checks contiguity, duplicates, and the presence of any stray log at the study
root. Run it before every commit.
Tooling: OpenAlex bulk metadata by DOI (50 per request, no `mailto` — do not send the author's
personal email to third-party APIs), then A0 under EC-5, then I1-I4.

**What A0 is doing to this stratum, and why it must be reported.** Across the 1,200 screened,
**A0 has removed 1,597 candidates (36%) before I1 was ever reached** — 1,332
`A0-PEER-REVIEW-UNVERIFIED` and 265 `A0-NOT-PEER-REVIEWED`. EC-5 recorded this expectation *before*
the tally: the removed material is disproportionately the low-tier open-access and deposit-hosted
"architecture of an AI system" article, which is exactly the genre most likely to satisfy I1-I4.
**If Stratum A under-delivers, the cause is substantially publication route, not architecture
content, and §16 must say so.** It must not be reported as evidence that peer-reviewed architecture
descriptions of AI systems are rare.

**Deposit corroboration is now a material part of that.** Deposits asserting a journal publication are now
tested automatically: **tested automatically in every block; see the per-block screener output.** The rule
attaches to the *record*, not the pass route — three of the four failures had passed A0 through the
DOAJ route because OpenAlex mapped the deposit to a DOAJ-listed source from the depositor's own
self-declared journal field.

**Second effect: capture.** 13 `I7-ACCESS` (no public route at all) and 7 `S6.5-CAPTURE-FAILURE`
(open access, uncapturable here) across the first 450. IEEE returns the empty HTTP 202 bot
challenge, Springer and Elsevier return script shells, MDPI and ACM return 403. Both counts are
reported separately in §16 per EC-4.

**Stratum B freeze record: `records/stratum-B-freeze.json`.** **Target met: 8 inclusions,
stopping position 2052** of a frame of 8,025. 2,052 positions screened contiguously; 2,044
exclusions (I1 1,963, I2 63, I3 17, I7 1); evidence basis 986 artifact-based, 1,066 title/URL-based
under EC-1. Two further ATRS records that would have satisfied I1-I4 were assessed **beyond** the
stopping position because retrieval ran ahead of adjudication in blocks — POS 2179 (GOV.UK One
Login liveness and likeness checks) and POS 2207 (Dorset Council Formulate for Adult Social Care).
They are recorded in the freeze record and are **not** in the corpus, on the same basis as C-778.
Positions 2053-2178 and 2208-8025 were never screened.

**Stratum D shortfall record: `records/stratum-D-shortfall.json`.** The randomised frame is
**exhausted** at 361 with **1** inclusion against a floor of 6. Per §8 this is reported as a
shortfall with the frame size and exclusion tally, and is **never** topped up from another stratum
or by unsystematic search. Do not reopen Stratum D.

**Stratum C freeze record: `records/stratum-C-freeze.json`.** Stopping position **766**; 766
positions screened; 754 exclusions (I1 420, I2 251, I3 68, I7 13, I5 2); **zero pending positions
below the 12th inclusion**. The seven remaining PENDING positions (818, 3610, 3657, 3849, 4174,
4218, 4962) all sit above the stopping position and are out of scope under the §8 stopping rule.

## 3. The 14 included artifacts

**Stratum A (2) — NOT YET CAPTURED. Must create `corpus/A-013/` and `corpus/A-033/` with files,
SHA-256 and boundary manifests before corpus freeze.**

| pos | What |
|---|---|
| A/13 | *Neural Graph-Augmented Retrieval for Generative Voice AI in Healthcare Insurance* — South African Computer Journal 38(2) |
| A/33 | *Engineering Scalable and Compliant Payment Systems for Autonomous Agentic Commerce* — JISEM |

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
4. **A: 2 → 12. THE ONLY REMAINING SCREENING WORK.** Resume at position 51. A is paused; see §5.
   Per the execution-order rules above, the seven `I7-ACCESS` cases may now be revisited, but
   **only** on a pre-existing protocol basis or a newly documented access defect — the 9 Sep 2026
   determination was that no such defect exists.
5. **Capture A-013 and A-033** into `corpus/` before any corpus freeze.
6. **Adjudication pass on flagged marginals** (§8) — B-459, B-1898, B-2052 and C-1507 together,
   plus the recorded near-misses. Do this once, before coding.
7. **Freeze the corpus** → draw the 8 reconstruction artifacts under **A-13** → R1–R5 coding →
   reconstruction → analysis → JSS rewrite.

**Corpus arithmetic now (A-14).** C 12 + B 8 + D 1 = **21 fixed**. Floor is 30, so **A must
contribute at least 9** of its possible 12 for the corpus to clear the floor. Recorded for
planning only; it must not influence any screening decision.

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

## 6. Pending positions (blocked, not decided)

**None. All strata are free of unresolved pendings below their stopping positions.**

- **A:** positions 32, 37 and 50 were resolved on 9 Sep 2026. 37 was a transient Zenodo rate block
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
- **A (4,400 screened, 4,393 excluded, 5 pending):** I1 2,739, A0-PEER-REVIEW-UNVERIFIED 1,332, A0-NOT-PEER-REVIEWED 265, I3 25, I7-ACCESS 15, S6.5-CAPTURE-FAILURE 14, X3 2, I2 1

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

| Included | Excluded | The line drawn |
|---|---|---|
| C-009 (hotel) | POS 212 (airports) | Structurally near-identical IoT+edge-ML. C-009's guidance describes "intelligent room controls" and its diagram shows arrows back into device groups; 212's outcome is monitoring, dashboards and notification. |
| C-372 (NCR disposition) | POS 349 (Maximo), POS 131 (Tulip Vision) | C-372: a human selects a final disposition and agents queue rework. 349/131 terminate at operator review — even though 131's model classifies "pass or fail". |
| C-070 (background checks) | POS 141 (ReadForMe), POS 615 (doc processing) | C-070's AI output becomes an immutable, contestable compliance record about a person; the others produce audio/extracted content for a user. |
| — | POS 324 (loan defaults), 100, 274 | Excluded as AutoML/MLOps pipelines terminating in a deployed model, despite highly consequential subject matter. |
| C-706 (live chat moderation) | POS 273, 423 (Foundry chat) | All three are LLM chat architectures. C-706's model verdict withholds a message from other users and is retained as a record; the Foundry architectures return a grounded answer and stop. |
| C-400 (travel assistant) | POS 749 (investment analysis), 718 (RAG) | C-400's agent action group "connects to booking systems to complete the booking". 749 and 718 terminate at a summary or a generated response for a human to read. |
| C-766 (Monitron → ERP work order) | POS 778 (casino analytics, out of corpus) | Both are ML-over-telemetry. C-766 raises an ERP work order at Step 7; 778's second path only "recommends" maintenance — 778 was included on its *offer* path, not its maintenance path. |
| **B-459 (NEET risk score)** | **B-1898, B-2052, C-1507, and against B/454 (DVSA MOT Risk Rating), excluded** | **UNRESOLVED — adjudicate as one cluster.** All four included cases are caseload prioritisation: an AI output about a *named person* determines who a caseworker contacts and when, with the record disclaiming that the tool "decides". B/454 was excluded because its subject is a *business*, the outcome is the *ordering* of routine visits every station receives anyway, and §3.1 explicitly narrows it. That line is thin. The manuscript needs an operational distinction between **output available as context** and **output contributing to a represented consequential decision or action**; until it exists these five must be re-decided together, not one at a time. |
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
