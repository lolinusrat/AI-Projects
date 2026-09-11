# Execution Clarification EC-7 — the I3 consequential boundary

**Recorded 10 September 2026, on the author's direction, and deliberately frozen BEFORE the
adjudication pass and BEFORE Stratum A closes**, so that the boundary cannot be drawn to suit
whichever way the corpus count happens to fall. **Not a protocol amendment.** I3's text is
unchanged; EC-7 states the operational test by which it is applied.

## Why now

Seven recorded cases turn on the same unresolved line — B-459, B-1898, B-2052, C-1507, B/454,
A-2563 and A-7778 — plus a second cluster about AI-determined record content: C-070, POS 141,
POS 615 and A-2515. RESUME §8 has carried the note that the manuscript "needs an operational
distinction between *output available as context* and *output contributing to a represented
consequential decision or action*". This is that distinction. There are now enough cases to fix it.

---

## Rule 1 — the general I3 test

> An AI output satisfies **I3** only where the represented workflow shows that the output
> **changes, constrains, prioritises, triggers, recommends, determines, or supplies substantive
> content to** a consequential decision or action. **Mere availability to a human, informational
> display, or generic "decision support" language is insufficient.**

### How to apply it

- The test is on the **represented workflow**, not on what the system could in principle do, and not
  on the subject matter's importance. A highly consequential domain with no represented path still
  fails.
- **An explicit disclaimer is strong contrary evidence.** Where a source says the output is "not
  used to make decisions", or is "not a decision-making tool", that counts against I3.
- **A disclaimer is not automatically fatal.** The artifact can still pass where the represented
  workflow **independently** shows a concrete consequence — the output determines prioritisation,
  referral, eligibility for an intervention, escalation, or whether support is offered at all.
- **Where the only represented fact is that practitioners may see the output, I3 FAILS.**

### What this settles immediately

Cabinet Office Assist ("is not to be used as a decision-making tool", nothing further represented)
fails. GOV.UK Chat, Ask HMRC and the assistive chatbot family fail. The line does **not** turn on
whether a human is in the loop — a human sits in the loop in most of the included cases too.

---

## Rule 2 — I3 limb (c), AI-determined record content

> AI-generated or transformed information satisfies **I3(c)** when it **materially determines the
> content of an authoritative or contestable record** that is **retained or used** in a
> consequential administrative, clinical, legal, compliance, financial, employment, or comparable
> process.

**Excluded by this rule:** a transient generated summary, a narration, an index, an embedding, an
audio rendering, or any other output that does not itself become such a record.

This preserves the reasoning behind **C-070** (Textract output becomes an immutable QLDB compliance
record about a person) and is the test **A-2515** must be re-checked against (whether the classified
confirmation materially determines the content of the surgical case documentation entry, or merely
carries a human's already-formed selection into it). It excludes **POS 141** (ReadForMe) and
**POS 615** (document processing), whose outputs are content for a user to read.

---

## Rule 3 — self-directed elasticity does not satisfy I3(b)

> **Ordinary autoscaling of an AI system's own infrastructure does not satisfy I3(b).**

The author's reasoning, recorded because it is the load-bearing part: if it did, Kubernetes HPA,
serverless scaling, model-serving replica changes, caching and routine resource management would all
become "consequential AI action", and the distinction this corpus has been enforcing throughout
would collapse.

**The boundary:**

| | what the AI acts upon | result |
|---|---|---|
| **A-3085** (multi-agent network operations), **A-6889** (SFI2 slice supervision) | the **operated domain / the service being managed** — BGP session reset, QoS modification, traffic rerouting, network slice reconfiguration | alters externally meaningful operational state; **I3(b) can pass** |
| **POS 7143** (LLM-autoscaled microservices), **POS 7550** (AIMS content-aware resource management) | the system's **own computational resources**, to maintain its own performance | internal implementation and runtime control; **excluded**, unless the source **explicitly** connects that infrastructure act to a separately represented consequential outcome |

Positions 7143 and 7550 were in fact excluded at **I1** (an evaluation study and a technique paper
respectively), so I3 was never reached for either. EC-7 Rule 3 settles the question prospectively,
before the next elasticity case arrives, rather than after.

---

## How the adjudication pass must be run

The seven-case cluster is adjudicated **in one table, not narratively one case after another**, with
these columns:

| case | AI output | represented use | downstream decision/action | consequence | exact evidence (quoted) | I3 result |

Narrative, case-by-case adjudication is what produced the drift this clarification exists to remove.

**Sequence, fixed by the author:** record these rules → continue Stratum A from 8401 unchanged →
resolve the capture failures uniformly → close Stratum A → run the EC-6 venue-continuity audit over
all affected A records → adjudicate the two marginal clusters under EC-7 → **only then** compute the
achieved corpus size. The present count of 28 is an operational count, not the corpus count, and no
floor determination may be made before those audits complete.
