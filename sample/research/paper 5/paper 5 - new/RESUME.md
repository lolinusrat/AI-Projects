# Paper 5 — resume point (9 Sep 2026, end of session)

## Where the study stands

**Topic locked.** *From Real Software Changes to Benchmark Tasks: An Empirical
Study of Selection Bias in Coding-Agent Evaluation.* Seven novelty checks in
one day killed six alternatives; see `NOVELTY.md`. Novelty ~6/10, and the
contribution rests on **which work benchmark curation excludes**, never on the
attrition rate — SWE-Bench++ already publishes 20.8%.

**Frozen artefacts (do not edit; amendments only):**

| what | commit |
|---|---|
| protocol §1-9 + Appendices A-B | `62ec91d` |
| freeze record (SHA-256 in `FROZEN.md`) | `b4e9b41` |
| Phase 1 sample manifest (10 repos) | `5c8f59b` |
| Phase 1 result + dataset lock | `33d71b8` |
| Phase 2 draw + P3 blocker | `0398fde` |

Twelve amendments logged in `FEASIBILITY_PROTOCOL.md` §11, all made **before**
any outcome was inspected.

## Immediate next action

**Finish mining the last 4 repositories.** Mining is resumable and idempotent —
`.done` markers cause completed repos to be skipped:

    cd <scratch>            # or copy data/ back to a working dir
    python3 scripts/mine.py <mine_dir> sample_manifest_phase2.json

Pending: `HumanSignal/label-studio` (1,125), `bytedance/deer-flow` (1,522),
`enso-org/enso` (805), `crowdsecurity/crowdsec` (499).
14 of 18 complete; 20,075 rows mined so far, preserved in `data/`.

## Then, in order

1. `scripts/lock_dataset.py` — re-lock at 18 repos, new `DATASET_LOCK.json`
   (the Phase 1 lock `b37d96da…` covers 10 repos only).
2. `scripts/analyse.py` — recompute P1/P2 against the 0.20 SESOI gate.
   Phase 1 at 10 repos: **P2 PASS** (half-width 0.163), **P1 FAIL** (0.248).
   The bootstrap projects P1 inside the gate at 16 repos (0.195); 18 gives
   0.181.
3. `scripts/draw_r_prime.py` — draw the stratified worksheet. It fetches PR
   title/body for the sampled PRs, since `mine.py` stores only `pr_body_len`.
4. **HUMAN BLOCKER — hand `annotation/rprime_worksheet.csv` plus
   `annotation/RATER_INSTRUCTIONS.md` to two raters.** Nothing automated gets
   past this point.
5. `scripts/estimate_p3.py` — kappa, adjudication, stratum-weighted P3.
6. Apply the frozen §9 gate to P1, P2 **and** P3 together.
7. `scripts/analyse_e3.py` — per-criterion exclusion analysis (the paper's
   mechanism section). Staged, deliberately not yet run.

## The two findings already in hand

**hibernate/hibernate-orm selects 0 of 2,004 PRs.** GitHub Issues are disabled;
work is tracked in JIRA with keys in PR titles (`HHH-20855 …`), so
`closingIssuesReferences` is empty for 2,003 of 2,004 PRs, criterion **A2**
fails universally and **A4** with it. SWE-bench's Selector A structurally
excludes any repository tracking issues off GitHub, regardless of how well
specified its work is. Verified, not a mining artefact. **This is the paper's
opening example.**

**Rule R was superseded by Rule R′** (Appendix D) because label coverage is
confounded with A2 — 3.2% unlabelled among PRs with a linked issue versus
43.6% without, and 5 of 10 Phase 1 repositories breached the 30% threshold.
Label-derived P3 would have been biased toward the study's own null. No P3
value was ever computed under Rule R. See `P3_BLOCKER.md`.

## Instrument defects found by conformance auditing (keep in the provenance)

1. **Rule K non-conformance** — source root derived from a PR's changed files
   rather than the default-branch tree, and varying *between PRs* inside one
   repository; K1 step 4 omitted entirely. Found before any P1 value was seen;
   all data discarded and re-mined.
2. **`gh api api graphql`** — an argument bug I initially misdiagnosed as a
   secondary rate limit, and acted on that misdiagnosis by killing a healthy run.
3. **No subprocess timeout** — a stalled HTTP request hung the miner for 32
   minutes with zero errors logged, because the adaptive backoff could never
   engage. Fixed with a hard 120s per-call timeout.
4. **Empty worksheet text column** — the R′ worksheet would have shipped to
   raters with nothing to classify from.
5. **Silent root-resolution failure** (found 10 Sep, flagged by the paper-1
   session). `resolve_source_root` returned `None` both for a legitimate **K1
   step 5** outcome (repository root — e.g. `backstage`) and for a
   **measurement failure** (`commit lookup failed` — `crowdsec`, `deer-flow`).
   The two are indistinguishable in `source_roots.json`, and Rule K then treats
   paths as repository-root-relative, which is silently wrong for any repo that
   actually has `src/`, `lib/` or `pkg/`. A measurement failure was being
   coerced into a valid Rule K outcome — precisely the confusion §6 exists to
   prevent. Fixed: resolution failure now returns a distinct `__UNRESOLVED__`
   sentinel and **blocks mining of that repository**, recording
   `MEASUREMENT_FAILURE_ROOT_UNRESOLVED` rather than producing data.

Also: the first Phase 1 draw returned three repositories created *inside* the
observation window and one catalog repository, fixed by amendments A1/A2 and a
re-draw on the same seed before any mining. And the pilot's
"Textualize/rich 0% eligible" story was **false** — an artefact of commit-first
mining; under PR-first mining rich selects at the highest rate of the original
four. That is why `mine.py` is PR-first and why the hibernate example replaced it.

These belong in the paper. A study about selection bias that documents its own
instrument nearly manufacturing artefacts makes its methodological point twice.

## Housekeeping

- `annotation/label_worksheet.csv` is the **superseded** Rule R artefact, kept
  for provenance only. The live instrument is `rprime_worksheet.csv`.
- `data/` holds the raw JSONL and `.done` markers for the 14 mined repositories.
- Reserved next paper: `PAPER6_IDEA.md` (evaluation-suite staleness, ~6/10,
  not to be started until Paper 5 clears its gate).
