---
title: Tool Contract
parent: Examples
nav_order: 1
---

# Example — Agent Tool Contract

**File:** [`refund-tool.yaml`](refund-tool.yaml)
**Related:** 04 – Enterprise Agentic AI Design Patterns, sections 6 and 18

---

## What it shows

A tool declaration for a high-risk business action, written as a governed
contract rather than a function signature.

Most agent frameworks define a tool as a name, a description and a parameter
schema. That is sufficient for the model to call the tool. It is not sufficient
for an enterprise to allow the call.

The additional properties in this example are the ones an operator, a reviewer
or an incident investigator needs:

| Section | Question it answers |
|---------|---------------------|
| `classification` | How much control does this action warrant? |
| `behaviour` | Is it idempotent? Can it be undone if wrong? |
| `authorisation` | Whose permissions apply — the agent's or the user's? |
| `human_approval` | When does a human have to say yes first? |
| `limits` | How much damage can repeated invocation do? |
| `observability` | What will exist in the record afterwards? |
| `evaluation` | What evidence gates promotion? |

---

## The load-bearing decisions

**The agent holds no standing permissions.** `acts_on_behalf_of:
calling_user` means an agent that is successfully manipulated cannot exceed
what the human could have done directly. This single property bounds the blast
radius of prompt injection more effectively than input filtering does.

**Reversibility is declared, not assumed.** `reversible: false` with an
explicit `reversal_procedure` tells the orchestrator that retry-on-uncertainty
is not available here, and tells the approval design why the threshold is low.

**Approval conditions are data.** They are evaluated by the platform, not
implemented in the agent's prompt. A prompt instruction to seek approval is a
suggestion; a policy condition is a control.

**Limits are cumulative, not per-call.** Three correct-looking refunds of
£90 each may be a worse outcome than one obviously wrong refund of £270.

---

## Adapting it

- Replace `risk_tier` values with your organisation's risk taxonomy.
- `required_permissions` should reference your existing entitlement model
  rather than introducing an AI-specific one.
- Retention in this example reflects a seven-year financial-records
  assumption; set it from your own obligations.
