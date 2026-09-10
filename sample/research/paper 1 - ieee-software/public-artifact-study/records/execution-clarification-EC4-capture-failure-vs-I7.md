# Execution Clarification EC-4 — §6.5 capture failure is not an I7 eligibility failure

**Recorded 9 September 2026**, during Stratum A screening, while resolving the three positions left
PENDING-RETRIEVAL in the previous session. **Not a protocol amendment.** It changes no criterion
and no criterion ordering. It separates two outcomes the protocol already defines but which a
screener can easily conflate, and fixes the label so the distinction survives into the results.

## The two outcomes

**I7 — Retrievable.** "Publicly retrievable without payment beyond standard institutional access,
and capturable per §6.5." This is a property **of the artifact**. A paywalled paper with no
open-access route fails I7.

**§6.5 — Snapshot requirement.** "An artifact that cannot be captured is excluded, with the reason
recorded." This is an outcome of **this execution environment** meeting the artifact. An
open-access artifact that a person could download in a browser, but which this environment cannot
fetch because of bot protection, satisfies I7 and fails §6.5.

Collapsing the second into the first would misreport an environment limitation as a property of the
literature. It would also inflate the apparent inaccessibility of the peer-reviewed corpus, which
is a claim the paper must not make on this evidence.

## The rule

> Where an artifact is established as publicly retrievable — an OA flag from an independent source,
> a publisher PDF URL, or an institutional-repository copy — but **this environment** cannot fetch
> it after a documented retry, record the exclusion as **`S6.5-CAPTURE-FAILURE`**, state that I7
> **passes**, and name the specific block encountered. Where no public route exists at all, the
> exclusion is **`I7`**.

Both are reported in §16, separately, with counts.

## Applied in this pass

| pos | artifact | evidence of public availability | block encountered | recorded |
|--:|---|---|---|---|
| 32 | *Building a Self-Explanatory Social Robot on the Basis of an Explanation-Oriented Runtime Knowledge Model*, Electronics 14(16):3178 | OpenAlex lists an OA publisher PDF **and** a second OA copy in DiVA at Umeå University | MDPI PDF returns HTTP 403; the DiVA copy sits behind an Anubis proof-of-work bot challenge | `S6.5-CAPTURE-FAILURE`, I7 PASSES |
| 50 | *Architecture and knowledge modelling for self-organized reconfiguration management of cyber-physical production systems*, Int. J. Computer Integrated Manufacturing | Unpaywall `is_oa=true`, publishedVersion; OpenAlex lists the location as OA | Taylor & Francis landing page returns HTTP 403 to curl and to WebFetch; no alternative location listed | `S6.5-CAPTURE-FAILURE`, I7 PASSES |

Position 37 was resolved on its merits and is not a capture failure: Zenodo returned the record on
retry, OpenAlex resolves its source to the *Journal of Information Systems Engineering & Management*
rather than to a bare repository deposit, so **A0 passes** on the same basis as the included A-033,
and the artifact was assessed and excluded at I3.

## What this pass deliberately does NOT do

**The seven existing `I7-ACCESS` exclusions in Stratum A are not relabelled here.** Several of them
may well belong under `S6.5-CAPTURE-FAILURE` by this rule — that is the suspicion already recorded
as open decision 1 in `RESUME.md` §5. But relabelling them is a **correction to be applied to all
seven together**, as a bounded maintenance task after Stratum A is closed, and never selectively
while A is the stratum that decides whether the corpus clears its floor. Applying it now, one case
at a time, would be indistinguishable from quota rescue and would breach A-14's standing
instruction. The rule is recorded now precisely so that the later correction is applied
mechanically rather than invented then.

---

## Extension, 9 September 2026 — terminal rule for positions blocked by a transient outage

A third outcome has appeared that neither `I7` nor `S6.5-CAPTURE-FAILURE` describes at the moment
it occurs: a host returning a **server-side error** rather than a block. Zenodo returned HTTP 504
on the record API for positions 2515, 2563, 2823, 3085 and 3829, on **three separate occasions**
(two on 9 Sep during block 2401-4400, and a further uniform retry the same day). A 504 is an
outage, not a refusal, so recording it as a capture failure at first encounter would misdescribe it
— and recording it as `I7` would be plainly wrong, since these artifacts are open access.

Such positions are held **`PENDING-RETRIEVAL`**, exactly as position 37 was, and as A-013 was
before its resolution.

> **Terminal rule, fixed in advance of the outcome.** A position held `PENDING-RETRIEVAL` for a
> transient host condition is retried under the same procedure at least **three times on separate
> occasions**, with each attempt recorded. If it is still unresolved **when its stratum reaches its
> stopping condition**, it is recorded terminally as **`S6.5-CAPTURE-FAILURE`**, with the outage
> history stated, and it joins the manual-retrieval hand-off list. It is **never** recorded as
> `I7`, because open-access status is established.
>
> This rule applies **uniformly to every such position**, in screening-position order, and
> **without reference to the apparent relevance of the artifact**. Three of the five currently
> pending positions have on-topic titles — agentic AI in insurance claims processing, governed
> hyperautomation for CRM and ERP, and multi-agent AI for autonomous network operations — and that
> fact must not influence how hard they are retried or how they are ultimately dispositioned.

Attempts recorded to date for all five: 9 Sep 2026 × 3, all HTTP 504 on
`https://zenodo.org/api/records/<id>`.
