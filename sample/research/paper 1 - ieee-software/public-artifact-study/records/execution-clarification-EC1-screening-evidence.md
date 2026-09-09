# Execution Clarification EC-1 — evidence basis for screening decisions

**Recorded 7 September 2026**, during Stratum C screening, before continuing past position 90.
**Not a protocol amendment.** It does not change I1–I7 / X1–X3, their order, or their meaning. It
states the evidence standard the frozen criteria are applied against, which the protocol left
implicit for Strata B, C and D.

## Why it is needed

§6.1's venue sweep carries an explicit rule for DBLP records: a candidate may be excluded on
title alone **only where the title is unambiguously ineligible**; anything else has its abstract
retrieved before a decision is recorded. Strata B, C and D have no equivalent clause, yet Stratum
C's frame contains thousands of provider catalogue entries whose ineligibility is obvious from the
URL (marketplace listings, partner directory entries, video cards) and many whose title settles
I2 beyond argument ("Migrate from SQL Server to Amazon EC2").

Retrieving every such page would be wasteful. Excluding on title without a declared standard
would be worse: it would let the evidence threshold drift silently as screening got tiring.

## The rule

> **Title/URL-only exclusion is permitted only where the title and URL unambiguously establish
> failure of I1 or I2. If there is any plausible ambiguity, the artifact is retrieved before a
> decision is recorded. Ambiguity always resolves toward retrieval, never toward exclusion. The
> evidence basis — title/URL, or retrieved artifact — is recorded for every screening decision.**

This is the same conservative principle already frozen for the DBLP sweep, applied to the
remaining strata.

**Inclusions are never decided on title/URL.** Every inclusion requires the artifact, and for
Stratum C that means reading the architecture diagram, not the surrounding page text.

## Audit of decisions already recorded

All Stratum C decisions through position 90 were audited against this rule. The outcome is
recorded in `EC1-audit-stratum-C.json`: each title/URL-only exclusion is classified UNAMBIGUOUS
or BORDERLINE, and every BORDERLINE candidate is retrieved and re-decided on the artifact.

## Separation of screening from coding, restated

Observations made while screening — for instance that an included artifact appears to represent a
threshold gate between a model output and an action — are recorded as notes and carry **no R1–R5
score**. The corpus freezes before coding begins (§18), the reconstruction sample is drawn before
coding, and no screening note may influence whether a later candidate is included.
