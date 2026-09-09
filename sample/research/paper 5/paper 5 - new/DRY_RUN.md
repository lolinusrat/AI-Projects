# Paper 5 — instrument dry run (8 Sep 2026)

Purpose: confirm the §5 per-candidate schema is obtainable from public
repositories and that the §7-§9 estimand machinery runs end to end. **These are
not findings.** Sample is 4 repositories x the 50 most-recently-updated merged
PRs — not a random window sample — with a crude stand-in selector.

Tooling: `gh` authenticated (5,000 core + 5,000 GraphQL calls/hour). One
GraphQL query returns 50 PRs with files, labels, linked issues, merge commit
and author type. Cost is ~1 call per 50 PRs; the full study is cheap.

## Result 1 — the schema extracts cleanly

All §5 fields obtained for 200 PRs across TypeScript, Python, Go and Java, with
zero file-list truncation at 100 files/PR. No blockers.

## Result 2 — the "Rich 0%" example is WRONG, and it was our instrument

The pilot recorded Textualize/rich as 0/116 eligible because it "has 0 PR refs
(different merge style)". Checked directly:

- rich has **50 merged PRs** in the sampled window, **19 with linked issues**,
  **25 touching tests**;
- **10 of its last 60 default-branch commits** are `Merge pull request #NNNN`,
  so PR references do exist;
- under PR-first mining rich selects at **35.1%** — the *highest* of the four
  repositories tested.

The pilot mined **commit-first** and looked for PR references on the individual
source commit. Rich's merge style puts the reference on the *merge* commit one
level up, so the link was never found and rescue was never attempted
(`pr_reasons` is empty for rich, not populated with failures).

Two consequences:

1. **Rich must not be the paper's motivating example.** The exclusion was a
   defect in our miner, not a property of the repository or of benchmark
   construction. Publishing it would have been the exact construct-validity
   failure the protocol was written to prevent.
2. **Mine PR-first, never commit-first.** SWE-bench-style construction starts
   from the PR API. Commit-first mining also pollutes the denominator badly:
   fastapi's 1,210 commits are heavily automation ("Update release notes
   [skip ci]", dependency bumps), which is why only 42 reached source+test.

The pilot's dramatic per-repo spread (0% - 8.4%) is largely an artifact of
commit-first mining. Under PR-first the four repositories tested fall in a
narrow band: rich 35.1%, gin 33.3%, svelte 31.7%, gson 25.9%. **The
"huge repository variation" motivation is not currently supported.**

## Result 3 — the estimand pipeline runs, and the direction is surprising

Population = non-bot, source-changing merged PRs (126 of 200). Stand-in
selector = linked issue AND touches tests. Selected 40 (31.7%).

| characteristic | population | selected | effect | 90% CI | half-width |
|---|---|---|---|---|---|
| P1 components spanned | 2.33 | 2.65 | SMD 0.23 | [0.06, 0.36] | 0.15 |
| P2 net_loc (log1p abs) | 3.21 | 3.92 | SMD 0.47 | [0.37, 0.63] | 0.13 |
| P3 bugfix | 0.37 | 0.53 | RR 1.44 | [1.28, 1.69] | 0.21 |

Selected changes are **larger** and span **more** components, not fewer. The
intuition that benchmark curation selects small, narrow tasks is not supported
by this stand-in selector — requiring tests plus a linked issue appears to
select *substantial* work. Worth carrying as a hypothesis, not a result.

**The GO criterion is not yet met and cannot be judged here:** a cluster
bootstrap over **4** clusters is unreliable and its intervals are optimistic.
The variance observed is consistent with 10 repositories being sufficient, but
that must be re-estimated at Phase 1 scale.

## Result 4 — change-type classification is confounded with project convention

Unclassified rate by repository: gin **0.0%**, svelte **0.0%**, gson **66.7%**,
rich **73.0%**.

Repositories using conventional-commit discipline classify perfectly; those
without are unusable. Since convention discipline plausibly correlates with
benchmark eligibility, a title-prefix classifier would build a confound
directly into P3. Title-prefix heuristics alone are therefore prohibited.

## Protocol changes required

1. §2 - population unit stays the merged PR, and mining is **PR-first via the
   API**. Add an explicit prohibition on commit-first mining with the rich
   finding as rationale.
2. §3 - PR sampling within the window must be **random**, not
   most-recently-updated as used here.
3. §5 - `change_type` must come from linked-issue labels plus PR labels, with a
   hand-labelled subsample; title prefixes may only contribute where a
   repository's convention discipline is itself recorded as a covariate.
4. §8 - cluster bootstrap requires enough clusters; report the number of
   repositories resampled, and prefer BCa or a repository-level jackknife at
   Phase 1 scale.
5. Motivation - drop rich; the paper needs a real mechanism example found under
   PR-first mining.
