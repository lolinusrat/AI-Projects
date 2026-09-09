# Rule R' — change-type annotation instructions

You are one of **two independent raters**. Do not discuss items with the other
rater before both worksheets are complete. Disagreements are expected and are
resolved in a later adjudication pass — do not try to anticipate what the other
rater will say.

## What you are labelling

Each row is one merged pull request. Assign **exactly one** `change_type` from
the closed set below, based only on the columns in the worksheet: the PR title
and body excerpt, and a sample of the changed file paths.

## The categories

| label | use when |
|---|---|
| `bugfix` | corrects behaviour that was wrong — a defect, regression, crash, incorrect output, security fix |
| `feature` | adds capability that did not exist, or extends existing capability |
| `refactor` | changes structure without intending to change behaviour |
| `perf` | intended primarily to improve speed, memory or resource use |
| `test-only` | changes only tests or test infrastructure |
| `chore` | build, CI, dependency bumps, release mechanics, formatting, docs |
| `mixed` | genuinely two or more of the above with no dominant purpose |
| `unclear` | the available text does not let you decide |

**Precedence when a PR does more than one thing:** label the *stated primary
purpose*. A bugfix that adds a regression test is `bugfix`, not `mixed`. Use
`mixed` only when no purpose dominates.

Use `unclear` freely. It is a real answer, it is carried through the estimator
as a bounded interval, and guessing is worse than admitting uncertainty.

## What you must NOT do

- **Do not look up the PR on GitHub.** The worksheet text is the instrument.
  Opening the PR exposes labels, linked issues and merge status — the very
  things this rule exists to avoid depending on.
- Do not infer from the repository which label is likely.
- Do not skip rows. Every row gets a label.

## Why the worksheet looks the way it does

Rows are shuffled across repositories and carry no information about whether a
PR was selected by the benchmark criteria. That blinding is deliberate: the
study measures whether benchmark selection is associated with change type, so
a rater who could see selection status could not produce an unbiased label.

## Filling it in

Edit `rprime_worksheet.csv`. Rater 1 fills `rater_1_change_type`; rater 2 fills
`rater_2_change_type`. Leave `adjudicated` empty — it is filled in the later
pass, only for rows where the two of you differ.

Save as `rprime_worksheet_completed.csv` when both columns are done.

## Adjudication (later, both raters together)

For each disagreement, re-read the row and agree a label using the rules above.
If you cannot agree, write `ambiguous`. Record the count; it is reported with
Cohen's kappa in the paper.
