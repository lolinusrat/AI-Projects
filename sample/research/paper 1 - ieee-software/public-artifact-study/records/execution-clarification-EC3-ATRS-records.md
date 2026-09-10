# Execution Clarification EC-3 — how §7 applies to Algorithmic Transparency Records

**Recorded 9 September 2026**, during Stratum B screening, **before any Stratum B decision was
written to the log** and before position 3 was resolved. **Not a protocol amendment.** It changes
no criterion, no criterion ordering and no frame. It states how the frozen criteria apply to a
document genre that dominates the AI-relevant part of the Stratum B frame, so that the threshold
is fixed before the decisions are made rather than settling by drift.

## Why it is needed

§6.2 names the **Algorithmic Transparency Recording Standard (ATRS)** in the frozen Stratum B
source registry, so ATRS records are deliberately in the frame. But §7's I1 exclusion list names
**model cards**, and an ATRS record resembles one: a structured, form-driven disclosure about a
deployed algorithmic tool. Whether ATRS records pass I1 decides a large share of this stratum, and
the AI-bearing part of it almost entirely. That decision must not be made one record at a time.

The same question applies to `gov.uk/ai-assurance-techniques` case studies and to the
`government/case-studies` genre, which are also in the frame.

## The rule

**1. An ATRS record is not excluded at I1 merely for being an ATRS record.** A model card
documents a *model* — intended use, training data, performance, limitations. ATRS Tier 2 §3.1
requires "integration into a broader operational process", and §3.2 requires the human-review
arrangement. A record that answers those fields describes a *system in its operational context*,
which is what §3 defines the unit of analysis to be. Where a record does describe the tool and how
it sits in a workflow, I1 **passes**, consistent with §11's standing rule that uncertainty
resolves to retention rather than silent exclusion.

**2. Where an ATRS record answers §3.1 only in the abstract — naming no participants beyond "the
tool" and "the user" — the record is a disclosure about a model, and I1 fails** on the model-card
exclusion. The distinguishing test is whether the record represents a *process containing the
tool*, not whether the form was filled in.

**3. The detail gate I4 does the substantive work, and is applied unchanged.** The record must
contain an architecture diagram **or** a structured component/flow description naming **≥ 4
distinct components or participants and the interactions among them**. ATRS records vary enormously
on this axis: some trace draft → model → classification → routing rule → reviewer → published
outcome; others say only that a large language model answers questions. Thin records fail I4 on
exactly the criterion that excludes thin vendor and academic artifacts, which is §5's stated
intent — "marketing material is excluded by the §7 detail gate, not by judgement about the
publisher."

**4. Criterion order is unchanged: I1 → I2 → I3 → I4.** A record that fails I3 is recorded as I3
and the I4 question is not reached. ATRS covers algorithmic tools generally, **not only AI**, so
I2 genuinely fails for rules-engine records, and that is recorded as I2, not as a detail failure.

**5. `ai-assurance-techniques` case studies are assessed as case studies, not as architecture
descriptions.** Their subject is an assurance *technique* — a risk assessment, an impact
assessment, a compliance audit — applied during development. Where the artifact's substance is the
governance process rather than the system, I1 fails. Where such a case study does present the
system's components and flow, it is assessed on that content like any other artifact.

**6. Inclusions are still never decided on title or URL** (EC-1), and the §3 boundary rule and
focal-decision-path rule apply to any ATRS record that is included.

## What this does not do

It does not privilege or penalise the stratum. It applies I1's existing model-card exclusion and
I4's existing detail gate to a genre the protocol deliberately enumerated, and it fixes the
reading before the decisions rather than after. It creates no new criterion and relaxes none.

## Consequence to expect, stated in advance

Most ATRS records in the frame describe **retrieval and question-answering assistants**, whose
represented outcome is an answer to a user. Those fail **I3** before I4 is ever reached, on the
same basis as the Stratum C chat and RAG exclusions (C/273, C/423, C/717, C/718, C/749). This is
recorded now so that a later reader can see the expectation was stated before the tally, not
derived from it.
