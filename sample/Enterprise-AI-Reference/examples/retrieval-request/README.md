---
title: Retrieval Contract
parent: Examples
nav_order: 2
---

# Example — Retrieval Service Contract

**File:** [`retrieval-contract.yaml`](retrieval-contract.yaml)
**Related:** 03 – Enterprise RAG & GraphRAG Patterns, sections 11 and 13

---

## What it shows

The interface of retrieval treated as a shared platform capability: a request
that carries identity, and a response that carries provenance and honest
diagnostics.

---

## The four decisions worth copying

**Identity is a mandatory request field.** Not a header the service may
consult, not a token it might decode — a required part of the contract, with an
`on_behalf_of` field so an agent's own identity can never be the one whose
entitlements are resolved. A retrieval service that accepts anonymous queries
has no way to be secure later in the pipeline.

**Context assembly happens inside the service, within a declared budget.**
The alternative — returning fifty results and letting each application decide
what to truncate — reproduces context engineering in every consuming team, with
different answers. `max_context_tokens` moves that decision to the platform.

**Denials are counted, never described.** `results_withheld_by_permission`
returns a count. It deliberately does not return titles or identifiers,
because the existence of a document is often as sensitive as its contents —
"you have 3 results you may not see" is safe, "you may not see the acquisition
memo" is a disclosure.

**Partial results are labelled.** If a source times out, the response says
so. Silently returning results from four of five sources produces confident
answers built on incomplete evidence, and nothing downstream can detect it.

---

## The guarantee block

The `guarantees` section is not documentation of intent. It is the list of
properties the service's own test suite verifies, and the list an auditor can
ask for evidence against. A guarantee with no corresponding test is a claim.

---

## Adapting it

- `classification` values should map to your existing information
  classification scheme, not a new one.
- Freshness lag should be published per source and treated as a service-level
  objective, not reported only on request.
- If you support graph retrieval, keep `graph_path` — the traversal is the
  explanation, and discarding it makes graph results indistinguishable from
  vector results in an incident review.
