# Amendment A-11 — Stratum C locale deduplication

**IN FORCE. Adopted 7 September 2026**, immediately after A-10 and **before any Stratum C
screening decision**. Applied to Protocol v3.6; v3.5 and all earlier versions preserved.

## Defect — a deduplication failure in execution

The Strata B/C/D identity rule normalises a URL by lowercasing scheme and host, stripping the
fragment and trailing slash, and removing `utm_*`, `trk` and `did` tracking parameters. **It did
not strip the locale parameter.**

Google Cloud publishes the same architecture document at `...?hl=fr`, `?hl=es`, `?hl=pt-BR` and
so on. In the post-A-10 frame:

| | |
|---|--:|
| Frame entries | 9,104 |
| Entries carrying `?hl=` | 4,110 |
| Distinct URLs ignoring locale | 5,338 |
| **Rows that were translations of documents already present** | **3,766** |
| Most-translated single document (`cloud.google.com/architecture/ai-ml`) | **12 rows** |

## Why this mattered

This is not merely redundancy. Each locale variant is an independent row in the randomised
order, so **a document is drawn with probability proportional to how many languages Google
translates it into**. A widely translated document was up to twelve times more likely to reach
screening than an equivalent English-only one. That is a sampling bias introduced by the
implementation, not by the design.

## Correction

The locale parameter is stripped for identity, and the English variant is preferred as the
canonical row. I6 (English) is unaffected and still applies at screening.

Stratum C: **9,104 -> 5,338** entries. Re-frozen, re-hashed and re-randomised under the
unchanged seed 20260906.

| | |
|---|---|
| Frame SHA-256 | `b1b44d8be04afff69f9150b843115442bee61f108d46f1ad20f5cc00d611a61b` |
| Order SHA-256 | `ae05c514d1a02b8588fec01a3f853880c51b8dbb3f456bd23176f6625ac23ae0` |

Strata B and D were rebuilt by the same script and verified **byte-identical** to their previous
frames and orders. Both superseded Stratum C frames and orders are retained as the audit trail.

## Not corrected, and why

The AWS Architecture Center genuinely contains video, marketplace and partner cards - 2,074 such
entries. Unlike Snowflake's documentation site, these **are** entries in the provider's
architecture category, so they remain enumerated and are removed at screening by I1 with a
recorded reason. Removing them from the frame would be substituting my judgment for the
provider's own categorisation.

## Effect

No change to strata, criteria, quotas, seed, rubric or the corpus target of 40. Two consecutive
corrections to the same frame (A-10, A-11) are recorded separately rather than merged, so the
sequence of what was found and when remains legible.
