# Remediation Workflow — From Approved Review to Deployed Fix

This system is **advisory and non-invasive by design**. When a reviewer approves
a session in the Human-in-the-Loop (HITL) curation panel, the app produces
**exportable artifacts** — it never writes to, commits to, or pushes to the
reviewed repository. The developer keeps complete control of their own workspace
and Git history.

This document describes the workflow an engineering team follows to take those
artifacts and ship the fix.

---

## What approval produces

On **Approve & Export**, the app writes three artifacts (and offers the first two
as one-click downloads in the UI):

| Artifact | Name | Purpose |
|---|---|---|
| Curated report | `CODE_REVIEW_FINDINGS_<session>.md` | The reviewer-approved findings, severity-ranked, with rationale. The audit trail / PR description source. |
| Unified diff | `CODE_REVIEW_PATCHES_<session>.diff` | The auto-patch loop's fixes for **critical bugs**, in standard `git apply` format (`a/<path>` → `b/<path>`). |
| Patched sources | `CODE_REVIEW_PATCHED_<session>/` | The full patched file contents at their original relative paths — a fallback if the diff won't apply cleanly. |

> The diff only contains changes the **self-correction loop** made to critical
> bugs. Findings that were informational, or that you rejected in the panel, are
> reported but **not** patched — those are yours to address manually.

> **Path scope:** paths in the diff are relative to the **repository root**. If you
> reviewed a subfolder via a GitHub `/tree/<branch>/<subdir>` URL, the paths
> **include the subfolder prefix** (e.g. `test_code_review/app/src/main/java/...`),
> so apply the diff from the **repository root** of your clone — not from inside the
> subfolder.

---

## The developer workflow

### 1. Collect the artifacts
Download **`CODE_REVIEW_FINDINGS.md`** and **`CODE_REVIEW_PATCHES.diff`** from the
UI (or copy them from the project directory). Hand them to the owning developer.

### 2. Start from a clean branch
Work in your **own** clone of the repo — the review system never had write access
to it.

```bash
git checkout main
git pull
git checkout -b fix/code-review-<session-or-ticket>
```

### 3. Dry-run the patch
Confirm the diff applies cleanly against your current tree **before** changing
anything:

```bash
# from the repository root (paths are repo-root-relative, see "Path scope" above)
git apply --check CODE_REVIEW_PATCHES.diff
```

- **Exit 0** → it applies cleanly. Continue to step 4.
- **Errors** → the codebase has drifted since the review. Either re-run a fresh
  review, apply with 3-way merge (`git apply --3way`), or fall back to copying the
  relevant files from `CODE_REVIEW_PATCHED_<session>/` and resolving by hand.

### 4. Apply the patch
```bash
git apply CODE_REVIEW_PATCHES.diff
```

### 5. Review every change — do not rubber-stamp
The patches are LLM-generated. Treat them like a teammate's PR:

```bash
git diff
```

Read each hunk against the corresponding finding in `CODE_REVIEW_FINDINGS.md`.
Confirm the fix is correct, complete, and doesn't introduce regressions. Address
any **non-patched** findings (informational items, or ones outside the
auto-patch scope) manually in the same branch.

### 6. Build and test locally
Run the project's real gates — the system's internal `test_runner_node` only does
a **syntax-level** validation, not your full suite.

```bash
# e.g. for the sample Spring Boot fixture
mvn clean verify
```

### 7. Commit with traceability
```bash
git add -A
git commit -m "Fix issues from code review <session/ticket>

Applies auto-patches from the Adaptive Multi-Agent Code Review System and addresses
remaining findings. See CODE_REVIEW_FINDINGS.md for the full report."
```

Attaching or summarizing `CODE_REVIEW_FINDINGS.md` in the commit/PR keeps the
review rationale in your history.

### 8. Open a Pull Request
```bash
git push -u origin fix/code-review-<session-or-ticket>
gh pr create --fill
```

Paste the curated findings into the PR description so human reviewers see what was
flagged, what was auto-patched, and what was handled manually.

### 9. Deploy through your normal pipeline
From here it is your standard process — **the review system is not in the deploy
path**:

1. Human PR approval (the second human gate, after the in-app curation).
2. CI runs (tests, linters, security scans, build).
3. Merge to `main`.
4. CD promotes the build through your environments (staging → production).

---

## Why it works this way

| Property | How this workflow guarantees it |
|---|---|
| **Workspace trust** | The tool only emits files; your repo, branches, and remotes are untouched until *you* act. |
| **Developer control** | Every change lands as a reviewable diff on a branch you create — nothing is auto-merged or auto-pushed. |
| **Auditability** | The curated report is a durable record of what was flagged and approved, attachable to the commit/PR. |
| **Safe rollback** | Because fixes live on an isolated branch behind a PR, reverting is a normal Git operation. |
| **CI/CD compatibility** | The output is a plain unified diff + Markdown — no proprietary format, no integration required. |

---

## Quick reference

```bash
git checkout -b fix/code-review-123
git apply --check CODE_REVIEW_PATCHES.diff   # verify
git apply CODE_REVIEW_PATCHES.diff           # apply
git diff                                      # review every hunk
mvn clean verify                              # or your build/test gate
git add -A && git commit -m "Fix code-review findings (#123)"
git push -u origin fix/code-review-123
gh pr create --fill
```
