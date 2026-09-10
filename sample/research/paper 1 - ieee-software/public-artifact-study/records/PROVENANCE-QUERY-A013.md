# Provenance query — A-013's claimed publication of record

**Raised 9 September 2026**, during the §6.5 capture of the two previously uncaptured Stratum A
inclusions. **BLOCKING: must be resolved before corpus freeze.** No decision has been changed.

## What was recorded

A-013 (screening position 13) is one of only two Stratum A inclusions carried from the previous
session. Its recorded A0 basis is:

> "Zenodo deposit corresponds to South African Computer Journal 38(2):22-33, ISSN 1015-7999/
> 2313-7835, 'Research Article', Received/Accepted present. SACJ is the publication of record;
> deposit used as the retrieval route."

Under A0, a repository deposit is eligible **only** where it corresponds to a peer-reviewed
publication, and the peer-reviewed version is the publication of record. A-013's eligibility
therefore rests entirely on the claim that this article appeared in SACJ 38(2).

## What the capture attempt found

Attempting to capture the artifact, Zenodo returned **HTTP 504** on three consecutive attempts and
on its API — a server-side outage, not a block, and distinct from an EC-4 capture failure. The
deposit could not be re-read.

Going to the publication of record instead, the **South African Computer Journal's own site
contradicts the claim**:

- `https://sacj.cs.uct.ac.za/index.php/sacj/issue/current` → **Vol. 35 No. 1 (2023)** is the
  current issue.
- `https://sacj.cs.uct.ac.za/index.php/sacj/issue/archive` → the archive lists Vol. 35 No. 1 (2023)
  as newest and paginates **backwards** (Vol. 34, 33, 32 …).
- A title search of the journal returned no matching article.

**SACJ has published nothing beyond volume 35, and there is no volume 38.** The claimed publication
of record does not appear to exist.

## What this does and does not mean

It does **not** yet establish that A-013 is ineligible. Three readings remain open:

1. The Zenodo deposit's front matter asserts an SACJ volume, issue and page range that the journal
   never published. If so **A0 fails** — this would be a self-deposit dressed as a journal article,
   and the recorded basis was taken at face value from the deposit rather than corroborated against
   the journal.
2. The SACJ site is stale or is not the journal's live platform, and volume 38 exists elsewhere.
3. The previous session misread the front matter.

Reading 1 is the most likely, and it is the one that would change the decision.

## Required resolution, before corpus freeze

1. Retry Zenodo when the outage clears; re-read the deposit's front matter verbatim.
2. Corroborate the claimed SACJ 38(2):22-33 against the journal itself — not against the deposit's
   own assertion. A0's wording requires the publication record, and a deposit asserting a venue is
   not the publication record.
3. If the SACJ publication cannot be corroborated, re-record A-013 under A0
   (`A0-NOT-PEER-REVIEWED` or `A0-PEER-REVIEW-UNVERIFIED`), remove it from the corpus, and note
   that Stratum A's inclusions drop accordingly.
4. Whatever the outcome, record it here and in the screening log.

## Why this is being raised rather than quietly fixed

The author's standing instruction is not to reconsider an accepted inclusion merely because the
capture step is being performed — **unless the capture reveals that the artifact screened was not
the artifact recorded.** That is precisely the condition met here, and only that condition.

It also matters that this cuts **against** the study's interest: Stratum A is the stratum that
decides whether the corpus clears its floor of 30, and losing A-013 makes that harder. Raising it
is not quota-motivated, and resolving it must not be either.

## Related

A general lesson for the remaining Stratum A screening, and for EC-5: **where A0 rests on a deposit
asserting a journal publication, the assertion must be corroborated against the journal.** EC-5's
"ISSN or venue DOI together with editorial-process markers" test is read off the artifact; it does
not by itself confirm that the named venue published the work. A-033, captured in the same pass,
resolves cleanly — it was retrieved directly from the JISEM journal platform, not from a deposit.
