# Enterprise AI Reference

> A collection of enterprise AI reference architectures, design
> patterns, engineering guidance, and implementation examples for
> building secure, scalable and governed AI systems.

------------------------------------------------------------------------

## Reading Path

```mermaid
flowchart LR
    D1["<b>01</b><br/>Architecture<br/>Principles"] --> D2["<b>02</b><br/>Capability<br/>Model"]
    D2 --> D3["<b>03</b><br/>RAG and<br/>GraphRAG"]
    D3 --> D4["<b>04</b><br/>Agentic AI<br/>Patterns"]
    D4 --> D5["<b>05</b><br/>Evaluation<br/>Framework"]
    D5 --> D6["<b>06</b><br/>Governance<br/>and Security"]
    D6 --> D7["<b>07</b><br/>Architecture<br/>Decisions"]
    D7 --> D8["<b>08</b><br/>Maturity<br/>Model"]
    D9["<b>09</b> Glossary"] -.-> D1
    D10["<b>10</b> References"] -.-> D1

    classDef found fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef build fill:#dcfce7,stroke:#15803d,color:#052e16
    classDef assure fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef ref fill:#f1f5f9,stroke:#475569,color:#0f172a
    class D1,D2 found
    class D3,D4 build
    class D5,D6 assure
    class D7,D8,D9,D10 ref
```

**Foundations** establish how to think about the platform. **Building blocks** cover knowledge and agents. **Assurance** covers evaluation and governance. **Reference** material — decisions, maturity, glossary and sources — supports the rest.

------------------------------------------------------------------------

## Vision

Enterprise AI adoption is accelerating rapidly, yet many organisations
continue to build isolated AI applications with duplicated
infrastructure, inconsistent governance, fragmented model integrations
and limited operational visibility.

The goal of this repository is to document proven architectural patterns
and engineering practices that help organisations build production-grade
AI systems using reusable platform capabilities rather than one-off
implementations.

This repository focuses on **reference architectures, engineering
patterns and implementation guidance** rather than complete enterprise
products.

------------------------------------------------------------------------

# Why Enterprise AI Platforms?

Building a single AI assistant is relatively straightforward.

Building hundreds of AI applications across multiple business domains is
an entirely different engineering challenge.

Enterprise AI requires consistent approaches to:

-   Model management
-   Prompt engineering
-   Retrieval-Augmented Generation (RAG)
-   Knowledge Graphs
-   Agentic AI
-   AI evaluation
-   Security
-   Governance
-   Observability
-   Platform engineering
-   Developer experience
-   Lifecycle management

Without reusable platform capabilities, organisations quickly accumulate
technical debt, duplicated implementations and inconsistent governance.

This repository explores architectural approaches to solving these
challenges.

------------------------------------------------------------------------

# Repository Goals

This repository aims to provide practical guidance for architects,
platform engineers and engineering leaders designing enterprise AI
capabilities.

Topics include:

-   Enterprise AI Architecture
-   Platform Engineering
-   AI Platform Capability Models
-   Agentic AI
-   Enterprise RAG
-   GraphRAG
-   AI Evaluation
-   AI Governance
-   AI Security
-   AI Observability
-   Enterprise AI Design Patterns
-   Reference Implementations

------------------------------------------------------------------------

# Guiding Principles

## Platform over Point Solutions

Build reusable platform capabilities instead of duplicating AI
functionality across applications.

## Governance by Design

Security, policy enforcement, evaluation and auditability should be
integrated into the platform rather than added after deployment.

## Technology Neutrality

Architectures should remain independent of specific model providers,
frameworks or cloud vendors wherever practical.

## Composable Capabilities

Enterprise AI platforms should expose reusable services that can be
combined to support diverse business scenarios.

## Developer Experience First

Reusable APIs, SDKs, templates and reference implementations should
reduce complexity rather than increase it.

## Observability by Default

Every AI interaction should be observable, including model usage,
latency, cost, retrieval quality, agent execution, policy decisions and
evaluation metrics.

------------------------------------------------------------------------

# Repository Structure

``` text
Enterprise-AI-Reference/

README.md
index.md                                     site landing page
_config.yml                                  GitHub Pages configuration

01-enterprise-ai-architecture-principles.md
02-ai-platform-capability-model.md
03-enterprise-rag-and-graphrag-patterns.md
04-enterprise-agentic-ai-design-patterns.md
05-enterprise-ai-evaluation-framework.md
06-enterprise-ai-governance-and-security.md
07-architecture-decision-records.md
08-enterprise-ai-platform-maturity-model.md
09-glossary.md
10-references-and-further-reading.md

examples/                                    illustrative artefacts
    README.md
    tool-contract/
    evaluation-suite/
    policy-decision/
    retrieval-request/
```

Diagrams are embedded in the documents as Mermaid source rather than kept
as separate image files, so they render on GitHub and stay reviewable in
pull requests.

------------------------------------------------------------------------

# Documentation

| # | Document | Description |
|---|----------|-------------|
| 01 | [Enterprise AI Architecture Principles](01-enterprise-ai-architecture-principles.md) | Ten architectural principles, platform layers and anti-patterns |
| 02 | [AI Platform Capability Model](02-ai-platform-capability-model.md) | Capability taxonomy across ten domains, with a maturity model |
| 03 | [Enterprise RAG & GraphRAG Patterns](03-enterprise-rag-and-graphrag-patterns.md) | Retrieval architecture: vector, graph, hybrid and security-aware |
| 04 | [Enterprise Agentic AI Design Patterns](04-enterprise-agentic-ai-design-patterns.md) | Ten reusable patterns for governed enterprise agents |
| 05 | [Enterprise AI Evaluation Framework](05-enterprise-ai-evaluation-framework.md) | Evaluation dimensions, lifecycle and continuous pipelines |
| 06 | [Enterprise AI Governance & Security](06-enterprise-ai-governance-and-security.md) | Identity, policy, audit, compliance and LLM-specific threats |
| 07 | [Architecture Decision Records](07-architecture-decision-records.md) | Ten worked ADRs and a template for writing more |
| 08 | [Enterprise AI Platform Maturity Model](08-enterprise-ai-platform-maturity-model.md) | Six-stage evolution from experimentation to operating platform |
| 09 | [Enterprise AI Glossary](09-glossary.md) | Controlled vocabulary — normative for these documents |
| 10 | [References & Further Reading](10-references-and-further-reading.md) | Standards and foundational literature underpinning the guidance |

Illustrative, technology-neutral artefacts accompanying the documents are
in [examples/](examples/).

------------------------------------------------------------------------

# What This Repository Is

-   Reference architectures
-   Architecture decision records
-   Design patterns
-   Sample implementations
-   Engineering guidance
-   Educational content

# What This Repository Is Not

This repository is **not** a commercial enterprise AI platform.

It intentionally omits:

-   proprietary platform internals
-   production deployment configurations
-   commercial product capabilities
-   implementation-specific algorithms

The focus is on reusable architectural knowledge rather than proprietary
software.

------------------------------------------------------------------------

# Intended Audience

-   Enterprise Architects
-   Software Architects
-   Platform Engineers
-   AI Engineers
-   Engineering Managers
-   CTOs
-   Technology Leaders
-   Researchers
-   Students

------------------------------------------------------------------------

# Repository Roadmap

## Phase 1 — Foundations — *complete*

-   Enterprise AI Architecture Principles
-   AI Platform Capability Model
-   Enterprise RAG & GraphRAG Patterns

## Phase 2 — Patterns and Assurance — *complete*

-   Agentic AI Design Patterns
-   Enterprise AI Evaluation Framework
-   Enterprise AI Governance & Security
-   Architecture Decision Records
-   Platform Maturity Model

## Phase 3 — Consolidation — *complete*

-   Architecture diagrams throughout
-   Controlled vocabulary (glossary)
-   References to standards and foundational literature
-   Documentation site
-   Illustrative example artefacts

## Phase 4 — Depth — *in progress*

-   Worked reference scenarios
-   Additional ADRs from practice
-   Capability assessment tooling

------------------------------------------------------------------------

# Contributing

Constructive feedback, architectural discussions and engineering
insights are welcome through GitHub Issues and Pull Requests.

------------------------------------------------------------------------

# License

Unless otherwise specified, documentation is released under the MIT
License.

------------------------------------------------------------------------

# Disclaimer

This repository provides architectural guidance and reference
implementations for educational and engineering purposes.

Production systems should always be designed according to organisational
requirements, security standards and regulatory obligations.

------------------------------------------------------------------------

# About

Enterprise AI Reference is an independent knowledge repository focused
on enterprise AI architecture, platform engineering and production AI
systems.

The repository documents architectural principles, engineering patterns,
reference implementations and design guidance intended to help software
architects, platform engineers and engineering leaders build secure,
scalable and governed enterprise AI platforms.

The content is technology-neutral and implementation-agnostic wherever
practical, with an emphasis on reusable architectural concepts rather
than proprietary software.

## Author

**Nusrat Loli**

## Contact

Contributions, feedback and architectural discussions are welcome
through GitHub Issues and Pull Requests.

## Citation

If you use material from this repository in academic or professional
work, please cite the repository appropriately.
