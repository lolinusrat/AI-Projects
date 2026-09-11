# Execution Clarification EC-6 — A0 venue continuity

**Recorded 10 September 2026, on the author's direction, and deliberately frozen BEFORE Stratum A
closes** so that it cannot be influenced by whether the corpus reaches its floor of 30. **Not a
protocol amendment.** It changes no criterion and no criterion ordering. It states what evidence
establishes, and what evidence fails to establish, the peer-reviewed publication route A0 requires.

## The problem it fixes

EC-5 and its extension (recorded in the A-013 provenance query) let a deposit's A0 claim be
corroborated against "a matching DOI under the journal's own prefix, or the article in the journal's
issue listing". While screening block 6401-8400, the screener observed that several Stratum A
venues have a **current Crossref registrant that is not the publisher historically associated with
the ISSN**, and raised it as an open question rather than acting on it.

**The author's determination is that the observation, as framed, rested on unreliable evidence.**
Current Crossref registrant and publisher metadata is **not** reliable evidence of who actually
published an article, least of all an older one. A DOI prefix transfer rewrites the metadata
attached to genuine historical articles. *Computer Fraud & Security* is the demonstration: the
authoritative ISSN record shows the journal under Elsevier and later Mark Allen Group, while current
bibliographic feeds can attribute old Elsevier DOI records to a different present-day registrant. A
changed registrant does not make earlier articles retrospectively non-peer-reviewed.

The *Journal of Information Systems Engineering & Management* is a genuinely harder case and is not
resolved by this clarification. The ISSN International Centre confirms ISSN 2468-4376 as a real
continuing journal — historically Lectito/Modestum, from 2022 IADITI — and lists the current
`jisem-journal.com` URL; its authoritative publisher record does **not** currently name the
registrant that Crossref shows. That discrepancy is a reason to **investigate the article**, not a
reason to treat every article at the current site as invalid.

## The rule

> **A0 venue continuity.** Peer-review verification is based on the publication state applicable to
> the article **at its publication date**, not on the current Crossref registrant alone. A
> venue/article **passes** where an independent authoritative record establishes the journal *and*
> the article can be linked to that journal's legitimate publication sequence. Publisher or
> registrant transfers, and metadata changes, **do not invalidate earlier publications**. Where the
> current article/publisher relationship conflicts with authoritative ISSN or historical publication
> records **and continuity cannot be independently established**, the article is classified
> `A0-PEER-REVIEW-UNVERIFIED`.

## What this rule forbids as a criterion

The following must **never** be used to fail A0, alone or in combination:

- "looks predatory", or any impression of quality, prestige or production values;
- publisher reputation, inclusion on or absence from any list of questionable publishers;
- article processing charges, their size, or their existence;
- **the current Crossref registrant, by itself**;
- scope mismatch between the article and the journal's historical subject area, by itself;
- the screener's view of the artifact's writing quality.

A0 asks one question — was there a peer-reviewed publication route — and EC-6 answers it with
publication-sequence continuity, not with a prestige test.

## How it is applied

1. **Uniformly, to every Stratum A inclusion and to every previous A0 pass where publisher
   continuity is questionable** — never only to the articles that bear on the corpus floor.
2. **As a single audit pass after Stratum A closes**, in screening-position order, and **without
   reference to the apparent relevance of any artifact** — the same discipline EC-4's terminal rule
   imposes. This mirrors the treatment of the seven `I7-ACCESS` exclusions: a bounded maintenance
   task applied to all affected records together.
3. Articles that fail the uniform test **leave the corpus, even if Stratum A then falls below the
   floor and even if the total corpus falls below 30.** The shortfall is reported, exactly as
   Stratum D's was. See `records/prospective-note-2026-09-09-corpus-floor-reporting.md`.
4. **Screening from position 8401 continues unchanged.** The automated A0 pass in
   `screen_a_block.py` cannot perform a continuity check; it continues to record the corroboration
   route and the corroborating DOI, and continuity is settled in the audit at close.

## Records in scope of the audit at Stratum A close

Every A0 PASS whose publisher continuity is questionable. The inclusions known to be in scope today:

| Artifact | venue as named | why it is in scope |
|---|---|---|
| A-033 | JISEM, ISSN 2468-4376 | current site/registrant differs from the authoritative ISSN publisher record |
| A-091 | IJRSI, RSIS International | continuity of the named venue not yet independently established |
| A-2515 | JISEM, ISSN 2468-4376 | as A-033 |
| A-2563 | JoCAAA, ISSN 1521-1398 | Crossref journal record names a different publisher than the article's site |
| A-3085 | Computer Fraud & Security, ISSN 1361-3723 | ISSN record shows Elsevier then Mark Allen Group; article published 2026 under a third registrant, so continuity **to the article's own publication date** must be established |
| A-7778 | IJISAE | continuity not yet independently established |

**A-033 and A-091 do not leave the corpus merely because their current publisher metadata looks
odd.** Each requires article-specific continuity verification, and each stands or falls on that.

Excluded records reached by the same audit — every `A0-PEER-REVIEW-UNVERIFIED` and every A0 PASS at
these venues — are re-checked too, so the correction runs in both directions and cannot function as
a one-way filter.

## Note on A-3085 and the 2026 Computer Fraud & Security articles

EC-6's "publication state applicable at the article's publication date" cuts both ways. For a
**2026** article, the relevant question is not whether Elsevier once published the journal but
whether the publication sequence the article sits in is a legitimate continuation of the journal
that holds ISSN 1361-3723 at that date. That is exactly the evidence the audit must gather. It is
recorded here so the audit is not tempted to read EC-6 as a blanket rescue.

---

## Feasibility probe, 10 September 2026 — the audit is executable from this environment

Recorded so the audit is not started blind. **No continuity determination is made here.**

| source | result |
|---|---|
| `portal.issn.org/resource/ISSN/<issn>` | HTTP 200, reachable |
| `publishers.issn.org/resource/ISSN/<issn>` | HTTP 200, reachable, larger record |

Two notes for whoever runs the audit:

1. **Publisher detail on the public `portal.issn.org` record is partly behind paid full access.**
   The freely visible fields include title proper, title variants, country, medium, dates of
   publication and URL. The `publishers.issn.org` view returns more. Budget for the possibility that
   the publisher field itself is not freely readable for every ISSN, and have a second authoritative
   route ready (the journal's own archive of back issues, a national library catalogue, or the
   Keepers registry, all of which the ISSN record links).
2. **A field-level parser is needed.** A naive regex over the rendered HTML mis-picks the publisher
   field because the label appears in navigation furniture as well as in the record. The ISSN 
   2468-4376 record did cleanly yield `Dates of publication: 2016-9999` and
   `URL: https://www.jisem-journal.com`, which is consistent with what the author reported: the ISSN
   Centre treats it as a **real continuing journal** whose current URL is the site now in question.
   That is why EC-6 requires article-specific verification rather than a site-level verdict.

**Order of evidence for each record in the audit:** authoritative ISSN record (title, dates,
URL, publisher where readable) → the journal's own issue sequence around the article's date →
the article's place in that sequence → only then a conclusion of `PASS` or
`A0-PEER-REVIEW-UNVERIFIED`.
