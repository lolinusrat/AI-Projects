---
title: Maturity Model
nav_order: 8
---

# Enterprise AI Platform Roadmap

> Version 1.0
> Enterprise AI Reference

---

# Executive Summary

Enterprise AI adoption rarely happens all at once.

Most organisations begin with isolated experiments before gradually evolving toward enterprise-wide AI platforms supporting multiple business domains, engineering teams and operational workloads.

Understanding this evolution helps technology leaders prioritise investment, reduce technical debt and build reusable capabilities rather than isolated AI applications.

This document presents a technology-neutral roadmap describing how enterprise AI platforms typically mature over time.

---

# 1. Enterprise AI Evolution

Enterprise AI generally progresses through six maturity stages.

```mermaid
flowchart LR
    S1["<b>1. Experimentation</b><br/>prompts, pilots<br/>individuals"]
    S2["<b>2. AI Assistants</b><br/>first production use cases<br/>single teams"]
    S3["<b>3. Enterprise RAG</b><br/>governed knowledge access<br/>shared retrieval"]
    S4["<b>4. Agentic AI</b><br/>tool execution, approvals<br/>shared agent runtime"]
    S5["<b>5. AI Platform</b><br/>reusable capabilities<br/>central platform team"]
    S6["<b>6. AI Operating Platform</b><br/>AI as default enterprise capability<br/>federated ownership"]

    S1 --> S2 --> S3 --> S4 --> S5 --> S6

    classDef early fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef mid fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef late fill:#dcfce7,stroke:#15803d,color:#052e16
    class S1,S2 early
    class S3,S4 mid
    class S5,S6 late
```

Each stage introduces new capabilities while increasing governance, operational maturity and organisational adoption. Stages are rarely skipped successfully — an organisation that deploys agents before it has governed retrieval usually rediscovers the missing stage as an incident.

---

# 2. Stage 1 — Experimentation

## Objective

Explore AI capabilities.

## Typical Characteristics

- Individual developers
- Small prototypes
- Public models
- Limited governance
- Manual prompting

## Typical Use Cases

- Chat assistants
- Document summarisation
- Translation
- Code generation

## Success Measures

- Learning
- Rapid experimentation
- Proof of concept

---

# 3. Stage 2 — AI Assistants

## Objective

Deliver useful AI applications.

Typical capabilities include:

- Prompt engineering
- Basic APIs
- User authentication
- Simple retrieval
- Basic monitoring

Applications remain largely independent.

Typical examples:

- HR Assistant
- Finance Assistant
- Customer Support Bot

Common challenges:

- duplicated engineering
- inconsistent prompts
- inconsistent governance

---

# 4. Stage 3 — Enterprise RAG

## Objective

Connect AI with enterprise knowledge.

New capabilities include:

- document ingestion
- vector databases
- retrieval
- embeddings
- metadata
- citations
- knowledge governance

Typical applications:

- Enterprise Search
- Knowledge Assistants
- Policy Assistants
- Documentation Assistants

At this stage, reusable retrieval services begin emerging.

---

# 5. Stage 4 — Enterprise Agentic AI

## Objective

Automate multi-step work.

Capabilities introduced include:

- planning
- reasoning
- tool execution
- workflow orchestration
- memory
- reflection
- human approval

Typical examples:

- software engineering
- operations automation
- customer onboarding
- workflow orchestration

Enterprise AI begins moving beyond question answering toward action execution.

---

# 6. Stage 5 — Enterprise AI Platform

## Objective

Provide reusable AI capabilities across the organisation.

Platform capabilities include:

- AI Runtime
- Model Gateway
- Retrieval Platform
- Agent Platform
- Evaluation
- Governance
- Observability
- Developer SDK
- Shared APIs

Multiple engineering teams consume common platform services.

Benefits include:

- reduced duplication
- improved governance
- faster delivery
- lower operational cost

---

# 7. Stage 6 — AI Operating Platform

## Objective

AI becomes enterprise infrastructure.

Characteristics include:

- organisation-wide adoption
- reusable platform capabilities
- continuous evaluation
- autonomous workflows
- enterprise governance
- operational optimisation

AI becomes a standard enterprise capability similar to networking, identity or cloud infrastructure.

---

# 8. Capability Evolution

| Capability | Stage Introduced |
|------------|------------------|
| Prompt Engineering | Stage 1 |
| AI Assistants | Stage 2 |
| Enterprise RAG | Stage 3 |
| Knowledge Graphs | Stage 3 |
| Agentic AI | Stage 4 |
| Tool Execution | Stage 4 |
| AI Runtime | Stage 5 |
| Model Gateway | Stage 5 |
| Enterprise Evaluation | Stage 5 |
| Enterprise Governance | Stage 5 |
| AI Operating Platform | Stage 6 |

---

# 9. Organisational Evolution

Enterprise AI maturity is not only technical.

Organisational responsibilities also evolve.

## Stage 1

Developers experiment individually.

---

## Stage 2

Business teams begin delivering AI applications.

---

## Stage 3

Shared knowledge engineering emerges.

---

## Stage 4

Platform engineering begins supporting reusable AI capabilities.

---

## Stage 5

Dedicated AI Platform teams emerge.

---

## Stage 6

Enterprise-wide AI operating models become established.

---

# 10. Technology Evolution

Technology choices will continue to change.

Examples include:

- foundation models
- vector databases
- orchestration frameworks
- retrieval engines
- agent frameworks

Rather than building around individual technologies, organisations should evolve reusable capabilities.

Capabilities remain stable while technologies change.

---

# 11. Common Mistakes

## Building applications before platforms

Results in duplicated engineering.

---

## Ignoring governance

Creates operational risk.

---

## Framework lock-in

Reduces long-term flexibility.

---

## No evaluation

Makes quality difficult to measure.

---

## Scaling experiments directly into production

Leads to technical debt.

---

# 12. Recommendations

Organisations should:

- begin small
- standardise early
- invest in reusable capabilities
- separate platform and product responsibilities
- continuously evaluate AI quality
- embed governance throughout the platform

Enterprise AI should evolve incrementally rather than through large-scale replacement programmes.

---

# 13. Key Takeaways

Enterprise AI is a long-term organisational capability rather than a single technology project.

Successful organisations evolve gradually from experimentation toward reusable enterprise AI platforms supported by platform engineering, governance and continuous evaluation.

The roadmap described in this document provides a technology-neutral view of that evolution while allowing implementation technologies to change over time.

---

# Repository Reading Order

1. Enterprise AI Architecture Principles
2. Enterprise AI Platform Capability Model
3. Enterprise RAG & GraphRAG Patterns
4. Enterprise Agentic AI Design Patterns
5. Enterprise AI Evaluation Framework
6. Enterprise AI Governance & Security
7. Enterprise AI Architecture Decision Records
8. Enterprise AI Platform Roadmap
9. Enterprise AI Glossary — *reference, consult as needed*
10. References & Further Reading — *reference, consult as needed*

---

# Further Reading

- Skelton, M. and Pais, M., *Team Topologies* (2019) — the organisational evolution described in section 9.
- Forsgren, N., Humble, J. and Kim, G., *Accelerate* (2018) — measuring capability rather than asserting maturity.
- Beyer, B. et al. (eds.), *Site Reliability Engineering* (2016) — the operational discipline stages 5 and 6 assume.
- **CNCF Platforms White Paper** — platform maturity as a product concern.

Full citations are collected in **10 – References & Further Reading**.

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |

