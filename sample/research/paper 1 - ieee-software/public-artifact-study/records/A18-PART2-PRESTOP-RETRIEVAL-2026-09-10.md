# A-18 Part 2 — uniform re-retrieval of the Stratum A capture failures before the stop

**10 September 2026.** Applied to **all 11** `S6.5-CAPTURE-FAILURE` positions lying before Stratum
A's current stop at 8393, in screening-position order, **without reference to how relevant any
artifact looked**.

## Why only these 11

The asymmetry A-18 fixes: a capture failure **after** the stop cannot affect membership, because A
has already reached its quota by then. One **before** the stop can — if it resolves to INCLUDE, A's
twelfth inclusion arrives earlier, the stop moves earlier, and current members are displaced.

## Route classes applied

The classes the A-16 audit demonstrated and which had **not** been applied uniformly here:

| route class | result |
|---|---|
| **Semantic Scholar `openAccessPdf`** (surfaces arXiv where Unpaywall reports the record closed) | returned a URL for all 11, but **10 of them point back to the same blocked publisher endpoints** already tried (doi.org, dl.acm.org, tandfonline.com, research.tue.nl, springeropen.com). **One genuinely new route: position 27 → arXiv 2504.18602.** |
| **Europe PMC** DOI→PMCID lookup | no record for any of the 11 — none is in the PMC corpus |
| **`mdpi-res.com`** | not applicable; no MDPI remains in the pre-stop set |
| IEEE Access direct (4 positions) | still the empty HTTP 202 bot challenge |
| SpringerOpen counter-PDF (position 6917) | still the 3,038-byte JS/CSP challenge |

## Outcome

**1 of 11 retrieved.**

**Position 27** — `10.1016/j.infsof.2026.108016`, *Beyond Platforms: Growing Distributed Transaction
Networks for Digital Commerce*, Information and Software Technology. Identity verified from the PDF's
own title block, which reads "Journal for Information and Software Technology, In Press". Screened:
**EXCLUDE at I1** — it "reports empirical qualitative research on the development and governance of
the Beckn Protocol", using "a case study approach, combining interviews with core members of the
Beckn community", with a Research Method section, a Trustworthiness subsection and an interview
guideline appendix. An empirical study of a protocol community, not an architecture description of an
AI-enabled system. I2 would also fail: Beckn carries no AI component.

**Because it excludes, Stratum A's stop position does not move.**

## The 10 that remain, and what that means

`8, 31, 50, 78, 85, 188, 453, 1712, 3911, 6917` — at ACM (3), IEEE Access (4), Elsevier, Taylor &
Francis and Springer LNCS/SpringerOpen.

Every protocol-permitted route now demonstrated has been applied to each: publisher PDF and landing
page, every OA location listed by Unpaywall and OpenAlex, server-side fetch from different
infrastructure, institutional-repository copies, a full PubMed Central sweep, Europe PMC, Semantic
Scholar, and the MDPI asset CDN. **All refuse.**

> Under A-18 Part 2 this is **documented residual missingness**, and **Stratum A's stop at position
> 8393 stands.** These 10 remain `S6.5-CAPTURE-FAILURE` and **UNKNOWN with respect to I1–I6**. They
> are the honest residual risk to A's membership: if a browser session later retrieves any of them
> and it proves eligible, A's stop would move earlier and displace current members. That possibility
> is recorded rather than dismissed, and it is the reason the §16 limitation on capture failures must
> be stated in terms of **membership**, not merely coverage.

11 further capture failures lie **after** the stop and are now irrelevant to membership.
