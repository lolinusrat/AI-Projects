<!--
Manuscript draft — §2 Motivating Example.  Budget: 600 words.
Constraint from review: notation-free. No I(o), A(l), Z-numbers, no transformation names.
The reader should meet the problem here and the vocabulary later.
Obligation is the one fixed in paper-spec.md §7. Distinctness from §7.4 handled in the note at foot.
-->

## 2 A governance obligation and four plausible places to enforce it

An enterprise adopts a policy that reads, in full:

> *Commercially sensitive information must not be disclosed to an externally hosted model unless the
> requester has a legitimate business purpose for the disclosure.*

It sounds like a filtering problem, and every enterprise AI stack offers somewhere to filter. The
difficulty is that each candidate location is plausible, and each fails differently.

Two locations have broad mediation and little to decide with. **The network boundary** sees every
external path and can block traffic before it leaves, but the payload is encrypted and, decrypted, is a
model API call: it knows the destination, not the disclosure. **The model provider** sees the prompt in
the clear and offers content filters, but has no view of which enterprise data is sensitive, no notion
of the requester's role, and no access to the entitlements that would make a disclosure legitimate. It
recognises categories of content; it cannot recognise *this* customer's unreleased pricing.

Two have the context and cannot reliably act on it. **The application** holds most of the business
context — who the user is, what they are doing, which record they opened, and why — and is where
"legitimate business purpose" is available in the business context considered here. It is also the
weakest place to enforce: there
are forty applications, each implementing the check differently or not at all, and an agent acting on
instructions hidden in retrieved content reaches the model without passing back through them. **The AI
gateway**, where most organisations put the control, is the most defensible single choice: every model
call traverses it and it sees the prompt text. What it does not see is whether that text is sensitive
*in this context*, who is really asking, or why. A classifier there attempts to reconstruct facts that were
available upstream but were not carried across the architectural boundary.

The obligation needs five things to be decided: whether the content is sensitive in context, who the
requester is, what their purpose is, whether that purpose entitles them to this content, and whether the
destination is external. Only the last is available where mediation is broadest. The rest are held
where enforcement is weakest, or are not directly observable at all.

The architecture that satisfies the obligation is therefore not a filter in one place. Sensitivity is
determined where the data lives and travels with it as a label. Purpose is asserted by the application,
because no other component can bind it, and travels with the request. In this enterprise all model calls are required to traverse the AI
gateway, so that is where enforcement sits — but it now decides using two facts it did not compute. That
creates a second, smaller obligation: the gateway must be able to verify that the label is bound to the
data, and the purpose assertion to the requester and the request. This is an integrity and provenance
problem with well-understood mechanisms.

And something remains. A false purpose can still be asserted upstream of the binding point, and no
downstream location can determine from the assertion alone whether it is truthful. The honest output is a control
that enforces four of the five facts and a written statement of the fifth — which is the difference
between an architecture that has accepted a risk and one that has not noticed it.

None of this is exotic. What is missing is a way to reach it that does not depend on the architect
already knowing the answer. The rest of this paper supplies one: a mechanism that explains why the facts
and the enforcement points come apart (§4), a way to describe the gap precisely (§5–6), and a procedure
that turns the diagnosis into an architecture (§7).

<!--
WORD COUNTS: see counter output.
Distinctness from §7.4 — deliberate and worth preserving at integration:
  §2  enterprise policy · model-bound egress · gateway as the cut · narrative, no notation
  §7.4 GDPR Art 5(1)(b) · record-centred · data-access layer as the cut · tabular, procedural
  Shared element is that purpose is a judgement, which is one row of four in §7.4. If a reader still
  finds them repetitive at integration, switch §2 to the prompt-injection obligation — it is more
  topical and sets up the P5 Model Armor retrodiction, but it resolves to a single transformation and
  so would not show a composed architecture, which this section was asked to show.
TODO:
  - "an agent acting on instructions hidden in retrieved content" is the adversary model doing work
    before §5.1 defines it; check at integration that §1 has primed the reader enough
  - do not let the §9 aphorism migrate here
  - "compromised" was removed from the residual on review: it silently widened the adversary model
    beyond the injected/misdirected agent fixed in §5.1. Watch for the same slip in §8 and §9, where
    describing a bypass in terms of compromise is the easy phrasing and the wrong one. §10 is exempt:
    it uses the word while explicitly discussing an alternative adversary model, which is legitimate.
    The check is a prompt to look, not a prohibition.
-->
