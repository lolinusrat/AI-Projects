---
title: Examples
nav_order: 11
has_children: true
---

# Illustrative Examples

> Declarative artefacts that make the architectural guidance concrete.

---

## What these are

Each example is a **contract, schema or configuration** — the kind of artefact
an enterprise AI platform exchanges between components. Together they show what
the patterns in documents 01–08 look like when written down precisely.

They are illustrative and technology-neutral. They are not a runnable system,
and they are not the implementation of any commercial platform.

## Why contracts rather than code

An implementation demonstrates one way of building something, in one language,
with one framework, and dates quickly. A contract demonstrates what the
components must agree on, which is the part that survives the technology
choices underneath it.

The four examples correspond to the four decisions an enterprise AI platform
makes on every request: what may I retrieve, what may I do, was it any good,
and who said so.

---

## The examples

| Example | Demonstrates | Related document |
|---------|--------------|------------------|
| [tool-contract/](tool-contract/) | How an agent tool is declared, permissioned and bounded | 04 – Agentic AI Patterns |
| [retrieval-request/](retrieval-request/) | A retrieval service API that carries identity and returns provenance | 03 – RAG & GraphRAG Patterns |
| [policy-decision/](policy-decision/) | The request and response of a shared policy decision point | 06 – Governance & Security |
| [evaluation-suite/](evaluation-suite/) | A golden dataset and the thresholds that gate a release | 05 – Evaluation Framework |

---

## How they fit together

```mermaid
flowchart LR
    A([Agent step]) --> T[Tool Contract<br/>what may be invoked]
    T --> P[Policy Decision<br/>is it permitted now]
    A --> R[Retrieval Request<br/>what knowledge is visible]
    R --> P
    P --> X([Execution])
    X --> E[Evaluation Suite<br/>was the result acceptable]
    E -.->|thresholds gate the next release| A

    classDef contract fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef gate fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef eval fill:#dcfce7,stroke:#15803d,color:#052e16
    class T,R contract
    class P gate
    class E eval
```

---

## Using them

Treat these as starting points to adapt, not standards to adopt. In particular:

- identifiers, risk tiers and role names are illustrative and will not match
  your organisation's taxonomy;
- thresholds in the evaluation suite are placeholders — thresholds must be
  derived from your own baseline, not copied;
- the schemas describe shape and intent, not a wire protocol.

---

## Related Documents

- **03 – Enterprise RAG & GraphRAG Patterns**
- **04 – Enterprise Agentic AI Design Patterns**
- **05 – Enterprise AI Evaluation Framework**
- **06 – Enterprise AI Governance & Security**
- **09 – Enterprise AI Glossary**
