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

---

# RESOLVED — 9 September 2026. A0 fails; A-013 leaves the corpus.

Zenodo recovered and the corroboration was completed. **My earlier statement that "there is no
volume 38" was wrong and is corrected here**: SACJ *does* have a volume 38. The
`sacj.cs.uct.ac.za` OJS site is stale, stopping at Vol. 35 No. 1 (2023), and is not the journal's
live record. That does not rescue A-013 — the corroboration fails for a different and stronger
reason.

## Evidence

**1. The SACJ claim is depositor-supplied.** The Zenodo API record for 10.5281/zenodo.21362708
carries a self-declared journal field: `{"title": "South African Computer Journal", "volume": "38",
"issue": "2", "pages": "22-33"}`. Zenodo does not verify this field. It is an assertion by the
depositor, not a publication record.

**2. Genuine SACJ articles carry DOI prefix 10.18489, and this article has no such DOI.** Of 62
works OpenAlex attributes to SACJ for 2024-2026, 40 carry real `10.18489/sacj…` DOIs and 22 are
Zenodo deposits asserting SACJ. **No real SACJ DOI matches this title**, in either OpenAlex or
Crossref.

**3. SACJ 38(2) does not appear to exist.** Crossref's complete `prefix:10.18489` record shows
volume 38 **issue 1** (3 articles) and no issue 2. The real SACJ volume-38 article that does exist
is `10.18489/sacjv38i1/22847`.

**4. The deposit is part of a bulk pattern.** OpenAlex shows consecutive duplicate Zenodo DOIs for
the same titles — 21362708/21362709 for this paper, 21362632/21362633 and 21362533/21362534 for two
others — all asserting SACJ, all lacking volume/issue in authoritative bibliographic data.

## Determination

A0 provides that a repository deposit is eligible only "where a repository deposit corresponds to a
peer-reviewed publication", with the peer-reviewed version as the publication of record, and that a
candidate fails A0 "where peer-review status cannot be established from saved metadata or the
publication record". The publication record does not place this article in SACJ. The only support
for the claim is the deposit's own metadata.

**A-013 is re-recorded as `EXCLUDE` / `A0-PEER-REVIEW-UNVERIFIED`** — the correct code, since the
evidence establishes that the route *cannot be verified*, not that the article was definitively
never reviewed.

**Corpus: 24 → 23.** Stratum A: 3 inclusions → 2 (A-033, A-091).

## Consequences for the rest of the study

**EC-5 is extended by this record.** Where A0 rests on a deposit asserting a journal publication,
the assertion **must be corroborated against the publication record** — a matching DOI under the
journal's own prefix, or the article appearing in the journal's issue listing. The artifact-level
marker test in EC-5 (ISSN, venue DOI, Received/Accepted dates) is read off a document the depositor
produced and cannot by itself establish that the named venue published the work. This applies to
all remaining Stratum A screening from position 451 onward.

**One prior decision is affected in reasoning but not in outcome.** Position 37 (Zenodo deposit
resolving to *Journal of Information Systems Engineering & Management*) was passed at A0 on the
same deposit-to-journal basis now found insufficient. Its recorded outcome is unchanged because it
was excluded at I3 on the artifact regardless, but the A0 reasoning in that entry should be read
subject to this record.

**A-033 is unaffected.** It was retrieved directly from the JISEM journal platform at
`jisem-journal.com`, which is the publication record itself, not a deposit asserting one.
