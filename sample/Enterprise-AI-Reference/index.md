---
title: Home
nav_order: 0
---

# Enterprise AI Reference

Architecture principles, design patterns and governance for building secure,
scalable and governed enterprise AI platforms.

---

## What this is

Most organisations do not fail at enterprise AI because they chose the wrong
model. They fail because every team rebuilds the same retrieval pipeline,
prompt handling, security filtering and evaluation, with different assumptions
and no shared controls.

This reference documents an alternative: define the platform by the reusable
capabilities it provides, not by the technologies currently implementing them.
Models, frameworks and vector databases change on a vendor's release schedule.
Capabilities change on the business's.

---

## Where to start

| If you are | Start with |
|------------|-----------|
| Designing a platform from scratch | [Architecture Principles]({{ site.baseurl }}/01-enterprise-ai-architecture-principles) then [Capability Model]({{ site.baseurl }}/02-ai-platform-capability-model) |
| Building governed retrieval | [RAG & GraphRAG Patterns]({{ site.baseurl }}/03-enterprise-rag-and-graphrag-patterns) |
| Building or reviewing agents | [Agentic AI Design Patterns]({{ site.baseurl }}/04-enterprise-agentic-ai-design-patterns) |
| Responsible for quality or assurance | [Evaluation Framework]({{ site.baseurl }}/05-enterprise-ai-evaluation-framework) |
| Responsible for risk, audit or compliance | [Governance & Security]({{ site.baseurl }}/06-enterprise-ai-governance-and-security) |
| Assessing where your organisation stands | [Maturity Model]({{ site.baseurl }}/08-enterprise-ai-platform-maturity-model) |
| Unsure what a term means here | [Glossary]({{ site.baseurl }}/09-glossary) |

---

## The reading path

```mermaid
flowchart LR
    D1["<b>01</b><br/>Architecture<br/>Principles"] --> D2["<b>02</b><br/>Capability<br/>Model"]
    D2 --> D3["<b>03</b><br/>RAG and<br/>GraphRAG"]
    D3 --> D4["<b>04</b><br/>Agentic AI<br/>Patterns"]
    D4 --> D5["<b>05</b><br/>Evaluation<br/>Framework"]
    D5 --> D6["<b>06</b><br/>Governance<br/>and Security"]
    D6 --> D7["<b>07</b><br/>Architecture<br/>Decisions"]
    D7 --> D8["<b>08</b><br/>Maturity<br/>Model"]

    classDef found fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef build fill:#dcfce7,stroke:#15803d,color:#052e16
    classDef assure fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef ref fill:#f1f5f9,stroke:#475569,color:#0f172a
    class D1,D2 found
    class D3,D4 build
    class D5,D6 assure
    class D7,D8 ref
```

The [Glossary]({{ site.baseurl }}/09-glossary) and
[References]({{ site.baseurl }}/10-references-and-further-reading) support all
eight documents and can be consulted at any point.

---

## Scope

This is a reference architecture, not a product. It deliberately omits
proprietary platform internals, production deployment configuration and
implementation-specific algorithms. The [examples]({{ site.baseurl }}/examples/)
are declarative contracts and schemas intended to make the guidance concrete,
not a runnable system.

---

**Author:** Nusrat Loli · Documentation released under the MIT License.
