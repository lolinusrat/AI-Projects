# Resolution of the five Stratum A `PENDING-RETRIEVAL` positions — 10 September 2026

Positions **2515, 2563, 2823, 3085, 3829**. All five had been retained `PENDING-RETRIEVAL`
after four Zenodo record-API attempts (9 Sep ×3, 10 Sep ×1) all returned HTTP 504.

## 1. The Zenodo condition changed, and the route around it

On 10 September 2026 the Zenodo record API returned **HTTP 403** for all five record ids
(18317041, 18748970, 18913371, 19487264, 18524245), with the body
*"Access to this resource has been restricted due to unusual traffic from your network."*
That is the network-level Zenodo block already characterised in RESUME §10, **not** the
server-side 504 outage previously recorded. Either way it is an environment condition.

**The pendings were resolved without Zenodo.** Each of these five deposits asserts a journal
publication, and each passed A0 through `screen_a_block.corroborate()`, which requires a
**non-deposit** DOI in Crossref matching the title. That corroborating DOI is itself a retrieval
route, and it was never tried. Every one of the five resolves and retrieves:

| pos | corroborating DOI | resolves to | article page | PDF |
|--:|---|---|--:|--:|
| 2515 | `10.52783/jisem.v10i63s.14111` | jisem-journal.com | 200 | 200, 383,847 B, 13 pp |
| 2563 | `10.48047/jocaaa.2026.35.02.19` | eudoxuspress.com | 200 | 200, 262,703 B, 11 pp |
| 2823 | `10.52710/cfs.964` | computerfraudsecurity.com | 200 | 200, 299,235 B, 12 pp |
| 3085 | `10.52710/cfs.1014` | computerfraudsecurity.com | 200 | 200, 278,421 B, 10 pp |
| 3829 | `10.22399/ijcesen.4868` | ijcesen.com | 200 | 200, 581,986 B, 7 pp |

PDF galley URLs were taken from each article page's `citation_pdf_url` meta tag. Text extracted
with `pypdf` 6.18.0.

**EC-4 was therefore never reached for these five.** EC-4's terminal `S6.5-CAPTURE-FAILURE` rule
applies where an artifact is publicly retrievable but uncapturable *here*; these are both publicly
retrievable and capturable, by a route that does not involve Zenodo. **No position in Stratum A
now stands on an unresolved retrieval block.**

### Generalisable lesson — add to RESUME §10

**A deposit's corroborating DOI is a retrieval route, not just an A0 evidence token.** Where A0
passed by corroboration, the publisher copy should be tried *before* any capture-failure or
`I7` label is considered. `screen_a_block.corroborate()` already computes this DOI and currently
discards it; it should be persisted into the log entry (see §3 below).

## 2. A0 stands for all five, on the extended EC-5 test as written

Extended EC-5 (RESUME, A-013 record) requires corroboration against the publication record:
*"a matching DOI under the journal's own prefix, or the article in the journal's issue listing."*
For all five, **both** limbs are satisfied: the article sits in the journal's own issue listing,
under a DOI registered by the publisher Crossref associates with that ISSN.

This is what distinguishes them from **A-013**, which failed because no such article and no such
DOI existed anywhere outside the depositor's own assertion.

## 3. Evidence defect found in the A0 record (affects more than these five)

`screen_a_block.py` writes `A0_basis` for every one of these as the generic string
*"see screen_a_block A0 determination (DBLP, DOAJ, or corroborated deposit)"*. **The corroborating
DOI — the actual evidence — is not recorded**, and the three different pass routes are not
distinguished in the log. EC-1 requires every decision to carry its `basis`. The five entries
resolved here now carry the specific corroborating DOI; the same repair should be applied to every
other A0 PASS recorded by this route, and the script changed to persist `corroborating_doi`
before the remaining blocks are screened.

## 4. Venue-legitimacy question — RAISED, NOT ACTED ON

Three of the five sit at venues whose current Crossref registrant is not the publisher historically
associated with the ISSN:

| ISSN | journal as named | current Crossref registrant / prefix | note |
|---|---|---|---|
| 1361-3723 | Computer Fraud & Security | Auricle Global Society of Education and Research, `10.52710` | Elsevier's former title; all 100 most recent works under this ISSN are `10.52710`/2026 |
| 2468-4376 | J. of Information Systems Engineering & Management | Science Research Society, `10.52783` (jisem-journal.com) | no Crossref *journal* record for this ISSN; `10.20897` is Lectito |
| 1521-1398 | J. of Computational Analysis and Applications | Crossref journal record says Springer (Kluwer); article is `10.48047` (Institute for Advanced Studies) at eudoxuspress.com | JoCAAA is a mathematics journal; the article is an insurance-claims architecture |

`10.22399` (IJCESEN) **is** the registrant Crossref associates with ISSN 2149-9144 — position 3829
raises no such question.

**No action taken, deliberately.** A0 as written asks whether a peer-reviewed publication route is
established, and the extended EC-5 test is met. A venue-*legitimacy* test is a new criterion, and
introducing one mid-execution — selectively, against five positions, while Stratum A is material to
the §8 floor arithmetic — is precisely the selective-rescue failure mode A-14's standing
instruction forbids. It is recorded here as a question for the author and a candidate §16 threat,
to be decided **uniformly across all of Stratum A or not at all**.

## 5. Decisions recorded

See the Stratum A screening log at these five positions, and
`records/PENDING-FIVE-assessment-2026-09-10.md` for the gate-by-gate assessment.
