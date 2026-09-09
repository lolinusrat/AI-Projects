# Amendment A-12 — Stratum C frame duplicate repair

**IN FORCE. Adopted 8 September 2026.** Applied to Protocol v3.7; v3.6 and all earlier versions
preserved unmodified.

## Timing

Adopted during Stratum C screening, **before corpus freeze and before any R1–R5 coding**. 529
screening decisions existed; no artifact had been coded.

## Defect

Post-enumeration validation identified **342 duplicate frame records** representing artifacts
already present under another URL/locale representation — 6.4% of the assembled Stratum C frame.

**Root cause.** A-11's locale-stripping expression was `[?&]hl=[a-zA-Z-]+`. BCP-47 locale codes may
carry a **numeric region subtag**: `es-419` is Latin American Spanish (UN M.49 region 419). The
character class matched only letters and hyphens, so `?hl=es-419` was stripped to `?hl=es-` and the
residual `419` was welded onto the path:

`…/architecture/ai-ml/generative-ai-rag?hl=es-419` → `…/architecture/ai-ml/generative-ai-rag419`

The corrupted identity did not match its canonical form, so A-11's deduplication silently failed
for exactly those rows — reinstating, for 6.4% of the frame, the very bias A-11 existed to remove.

## Validation before repair

- All 342 affected records resolve to artifacts **otherwise represented in the frame**.
- Repair removes **zero unique artifacts**.
- **None of the six included Stratum C artifacts** was among the duplicate records.

## Change

Duplicate records collapsed to canonical artifact identity. Stratum C frame **5,338 → 4,996**.
The frozen randomisation procedure was re-run under the **unchanged seed 20260906**.

| Artifact | SHA-256 (first 16) |
|---|---|
| `stratum-C-frame-pre-A12.json` | `b1b44d8be04afff6` |
| `stratum-C-order-pre-A12.json` | `ae05c514d1a02b85` |
| `stratum-C-frame.json` (post-A12) | `b6a9f1204d84ec22` |
| `stratum-C-randomised-order.json` (post-A12) | `3a0bb1eadfe63243` |

Both pre- and post-repair frames and orders are retained. A machine-readable
`old_position → URL → new_position` mapping is at `records/A12-position-mapping.json`.

## Replay of existing judgments

Screening judgments attach to **artifact identity**, not to randomised position, and were replayed
onto the repaired order: 516 replayed, collapsing to **513 unique positions** (3 collapses where a
corrupted and a canonical row replayed onto the same artifact; the artifact-based judgment was kept
over the title/URL one). **13 orphaned** — recorded in the mapping file as decisions whose URL is
absent from the repaired frame.

Each replayed entry preserves `original_position`, `new_position`, `original_decision`,
`decision_basis` and `replayed_under_A12`. **Pending-retrieval and pending-boundary cases remain
pending**; replay converted no pending case into a determination. No substantive eligibility
judgment changed because its position changed.

## Consequence, recorded honestly

Removing 342 rows changes the permutation of the entire list. The six included artifacts now sit at
positions 377, 394, 1507, 3469, 4872 and 4914, and **the first undecided position in the repaired
order is 1**. Screening therefore resumes from position 1 of the repaired order, with the 513
replayed judgments applying wherever those artifacts recur.

This is a substantially larger schedule cost than anticipated when the amendment was proposed. It
was accepted because unequal inclusion probability in a **quota-stopped** randomised sample cannot
be corrected at screening time: an X3 duplicate exclusion removes the second copy but not the extra
opportunity the artifact had to be encountered before the stopping point.

**The repaired randomisation governs.** If an artifact previously included falls outside the first
twelve eligible artifacts under the repaired order, it is not in the corpus.

## Effect

No change to the source registry, eligibility criteria I1–I7 / X1–X3, target/floor/cap, seed,
coding rubric, coherence classification, reconstruction sub-study or research questions. Strata A,
B and D are untouched. The amendment removes duplicate sampling opportunities; it adds and removes
no unique candidate artifact.
