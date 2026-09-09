---
title: Policy Decision
parent: Examples
nav_order: 3
---

# Example — Policy Decision

**File:** [`policy-decision.json`](policy-decision.json)
**Related:** 06 – Enterprise AI Governance & Security, section 10

---

## What it shows

One exchange between a policy enforcement point and the shared policy decision
point: the request an enforcement point sends, the decision it receives back,
and — for contrast — what a denial looks like.

The example is annotated inline with `$comment` fields rather than described
separately, so the reasoning sits next to the field it explains.

---

## The five decisions worth copying

**Three outcomes, not two.** `permit`, `deny` and `require_approval`. Without
the third, a platform must either forbid high-value actions outright or allow
them unconditionally, and organisations invariably choose the second and
regret it. Human approval is an architectural outcome of policy evaluation,
not a feature bolted onto the application.

**Obligations are mandatory, not advisory.** An enforcement point that cannot
satisfy an obligation must deny. If a PEP can silently skip the audit
obligation, the audit trail is a best-effort log rather than a record.

**Every rule that fired is returned.** Including the ones that permitted, and
including a warning on the rule that nearly denied. A decision that returns
only its outcome is unexplainable in an incident review, and undebuggable when
it is wrong.

**Policy versions are pinned in the response.** Six months later, an
investigator can replay the decision against the rules that actually applied
rather than the rules current at investigation time. This is the difference
between an audit trail and a log.

**Denial reasons are split.** The full reason goes to the audit log; the
subject receives an actionable message and a reference identifier. Returning
detailed policy reasoning to the caller turns the PDP into an oracle that can
be queried to map the policy set.

---

## The context block is doing real work

Note `conversation_contains_untrusted_content` and `agent_step_index`.

The same refund, by the same person, for the same amount, is a different risk
at step 7 of a supervised session than at step 40 of an autonomous one that
has ingested a customer-supplied document. Policy that evaluates only subject,
action and resource cannot express this. Policy that receives session context
can — and the rule `agent.untrusted-content-elevation` in the example is what
that looks like written down.

This is also why the decision is marked non-cacheable: a permit obtained
before untrusted content entered the session must not be replayed after.

---

## Adapting it

- Roles, business units and clearance levels are illustrative; map them to
  your existing identity model rather than inventing an AI-specific one.
- `assurance_level` assumes NIST authentication assurance levels; substitute
  your own scheme.
- The retention period reflects a seven-year financial-records assumption.
