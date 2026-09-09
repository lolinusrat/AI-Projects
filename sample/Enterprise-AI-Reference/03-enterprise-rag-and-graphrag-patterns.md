---
title: RAG & GraphRAG Patterns
nav_order: 3
---

# Enterprise RAG & GraphRAG Patterns

> Version 1.0  
> Enterprise AI Reference

---

# Executive Summary

Retrieval-Augmented Generation (RAG) has become one of the most widely adopted architectural patterns for enterprise AI systems.

Instead of relying solely on the knowledge embedded within foundation models, RAG enables AI systems to retrieve relevant enterprise information at runtime and use that information to generate grounded responses.

As enterprise AI adoption grows, retrieval architectures are evolving beyond simple vector search.

Knowledge graphs, metadata-aware retrieval, hybrid search, context engineering and multi-stage retrieval pipelines are becoming increasingly important for delivering accurate, explainable and trustworthy AI systems.

This document introduces technology-neutral architectural patterns for designing enterprise retrieval systems.

Rather than focusing on individual products or frameworks, it presents reusable retrieval capabilities applicable across multiple industries and technology stacks.

---

# 1. Why Retrieval Matters

Large Language Models have finite training data.

They:

- cannot access private enterprise knowledge
- may contain outdated information
- cannot answer questions about newly created documents
- cannot reliably reference proprietary business data

Retrieval addresses these limitations.

Instead of asking a model to answer purely from its training data, enterprise systems retrieve relevant information before inference.

The model then reasons over enterprise knowledge rather than relying entirely on its internal parameters.

---

# 2. What is Retrieval-Augmented Generation?

Retrieval-Augmented Generation combines two distinct capabilities:

1. Information Retrieval
2. Language Generation

The general workflow is:

```
User Question

↓

Retrieve Relevant Information

↓

Construct Context

↓

LLM Inference

↓

Grounded Response
```

The quality of the final response depends heavily on the quality of retrieval.

Poor retrieval cannot be compensated for by a better model.

---

# 3. Enterprise Retrieval Requirements

Enterprise retrieval differs significantly from internet search.

Enterprise systems must support:

- access control
- security
- governance
- auditability
- structured data
- unstructured documents
- multiple repositories
- citations
- freshness
- explainability

Retrieval therefore becomes an enterprise platform capability rather than an application feature.

---

# 4. Enterprise Knowledge Sources

Enterprise knowledge exists in many forms.

Examples include:

### Documents

- PDFs
- Word documents
- Policies
- Procedures
- Manuals

---

### Structured Data

- Databases
- Data Warehouses
- Data Lakes

---

### APIs

- CRM
- ERP
- HR
- Billing
- Inventory

---

### Knowledge Graphs

- Customers
- Products
- Assets
- Networks
- Dependencies

---

### Collaboration Platforms

- Confluence
- SharePoint
- Notion
- Wikis

---

### Source Code

- Git repositories
- APIs
- Architecture documentation

A successful retrieval platform should support multiple knowledge sources simultaneously.

---

# 5. Vector RAG

Vector RAG is currently the most common enterprise retrieval architecture.

Vector RAG has two distinct paths that are often conflated: an offline ingestion path and an online query path.

```mermaid
flowchart TB
    subgraph Ingest["Ingestion path — offline, scheduled"]
        D[Source Documents] --> P[Parse and Normalise]
        P --> CH[Chunk]
        CH --> EM[Embed]
        EM --> VDB[(Vector Index<br/>+ metadata)]
    end

    subgraph Query["Query path — online, per request"]
        Q([User Query]) --> QE[Embed Query]
        QE --> SS[Similarity Search]
        SS --> RR[Rerank]
        RR --> CA[Assemble Context]
        CA --> LLM[Language Model]
        LLM --> A([Answer with citations])
    end

    VDB --> SS

    classDef ing fill:#dcfce7,stroke:#15803d,color:#052e16
    classDef qry fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef store fill:#f1f5f9,stroke:#475569,color:#0f172a
    class D,P,CH,EM ing
    class Q,QE,SS,RR,CA,LLM,A qry
    class VDB store
```

Most enterprise retrieval quality problems originate in the ingestion path but are only observed in the query path.

Advantages include:

- semantic search
- flexible document retrieval
- relatively simple implementation
- broad tooling support

Limitations include:

- weak relationship modelling
- limited reasoning across connected entities
- dependence on chunk quality
- embedding drift

---

# 6. GraphRAG

GraphRAG extends retrieval by introducing explicit relationships.

Instead of retrieving isolated document chunks, GraphRAG retrieves connected knowledge.

Consider the question *"why was this customer's service degraded last week?"*. Vector search returns chunks that mention the customer. Graph traversal returns the chain that explains the outcome:

```mermaid
flowchart LR
    C([Customer]) -->|subscribes to| S[Service]
    S -->|delivered at| L[Location]
    L -->|served by| N[Network Element]
    N -->|affected by| I[Incident]
    I -->|closed by| R[Resolution]
    I -->|also affected| C2[Other Customers]

    classDef entity fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef event fill:#fee2e2,stroke:#b91c1c,color:#450a0a
    classDef outcome fill:#dcfce7,stroke:#15803d,color:#052e16
    class C,S,L,N,C2 entity
    class I event
    class R outcome
```

The answer depends on relationships that no single document states. This enables AI systems to reason across connected entities rather than independent text fragments.

GraphRAG is particularly valuable for domains involving complex relationships.

Examples include:

- telecommunications
- finance
- healthcare
- cybersecurity
- supply chains

---

# 7. Hybrid Retrieval

Neither vector retrieval nor graph retrieval is sufficient for every workload.

Hybrid retrieval combines multiple retrieval strategies.

```mermaid
flowchart TB
    Q([User Query]) --> ID[Intent Detection<br/>and Query Planning]
    ID --> VS[Vector Search<br/>semantic similarity]
    ID --> GS[Graph Search<br/>relationship traversal]
    ID --> KW[Keyword Search<br/>exact terms and identifiers]
    ID --> MF[Metadata Filters<br/>tenancy, classification, recency]
    VS --> FU[Fuse and Deduplicate]
    GS --> FU
    KW --> FU
    MF --> FU
    FU --> RK[Rerank against the query]
    RK --> CA[Context Assembly<br/>within token budget]
    CA --> LLM[Language Model]

    classDef q fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef ret fill:#dcfce7,stroke:#15803d,color:#052e16
    classDef fuse fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    class Q,ID q
    class VS,GS,KW,MF ret
    class FU,RK,CA,LLM fuse
```

Metadata filters are drawn as a retrieval strategy rather than a post-processing step deliberately: filtering after ranking wastes the ranking budget on results the user may not access.

Hybrid retrieval generally provides:

- improved relevance
- richer context
- greater explainability
- more accurate answers

---

# 8. Metadata-Aware Retrieval

Enterprise retrieval should rarely rely solely on similarity search.

Metadata significantly improves retrieval quality.

Examples include:

- business unit
- document owner
- confidentiality
- language
- geography
- product
- document type
- publication date

Metadata filtering reduces irrelevant context and improves retrieval precision.

---

# 9. Context Engineering

Retrieval is only the first step.

Retrieved information must be transformed into effective model context.

Context engineering includes:

- ranking
- deduplication
- summarisation
- compression
- citation generation
- ordering
- token optimisation

The objective is to maximise useful information within limited context windows.

---

# 10. Context Window Optimisation

Enterprise AI systems frequently retrieve more information than can fit into the model context.

Typical optimisation strategies include:

- top-k selection
- reranking
- summarisation
- semantic clustering
- duplicate removal
- hierarchical retrieval

Efficient context engineering improves both quality and cost.
---

# 11. Enterprise Retrieval Architecture

A modern enterprise retrieval platform should be designed as a reusable platform capability rather than an application-specific implementation.

A logical retrieval architecture typically consists of the following layers.

```mermaid
flowchart TB
    APP[Enterprise Applications] --> API[Retrieval Service API]
    API --> AZ[Identity and Entitlement Resolution]
    AZ --> QU[Query Understanding]
    QU --> RO[Retrieval Orchestration]
    RO --> VS[Vector Search]
    RO --> GS[Graph Search]
    RO --> MD[Metadata Filters]
    VS --> RR[Result Ranking]
    GS --> RR
    MD --> RR
    RR --> CE[Context Engineering]
    CE --> FM[Foundation Model]
    RR -.-> OB[(Retrieval Telemetry<br/>and Evaluation)]
    CE -.-> OB

    classDef app fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef svc fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef ret fill:#dcfce7,stroke:#15803d,color:#052e16
    classDef gov fill:#fef3c7,stroke:#b45309,color:#3a2a05
    class APP app
    class API,QU,RO,RR,CE,FM svc
    class VS,GS,MD ret
    class AZ,OB gov
```

Separating retrieval into logical layers improves maintainability, reuse and governance.

---

# 12. Multi-Source Retrieval

Enterprise knowledge rarely resides in a single repository.

AI systems should support retrieving information from multiple sources simultaneously.

Examples include:

- Enterprise documents
- Knowledge graphs
- Relational databases
- APIs
- Data lakes
- Wikis
- Source code repositories
- Ticketing systems

Instead of querying each source independently, retrieval orchestration should provide a unified access model.

---

# 13. Security-Aware Retrieval

Enterprise retrieval must respect organisational security policies.

Retrieval should never expose information that the requesting user is not authorised to access.

Security-aware retrieval typically considers:

- user identity
- role
- department
- business unit
- security classification
- tenancy
- document permissions

Security filtering should occur before retrieved information reaches the language model. Once content enters the context window, it has effectively been disclosed — no downstream instruction reliably retracts it.

```mermaid
flowchart LR
    Q([Query + User Identity]) --> ENT[Resolve Entitlements<br/>roles, groups, tenancy, classification]
    ENT --> PRE[Pre-filter the index<br/>restrict candidate set]
    PRE --> SEARCH[Retrieve]
    SEARCH --> POST[Post-check each result<br/>re-verify permissions at read time]
    POST --> CTX[Context Window]
    POST -->|denied| DROP[Drop and log<br/>never surface to model]
    CTX --> LLM[Language Model]

    classDef gate fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef deny fill:#fee2e2,stroke:#b91c1c,color:#450a0a
    classDef flow fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    class ENT,PRE,POST gate
    class DROP deny
    class Q,SEARCH,CTX,LLM flow
```

Both a pre-filter and a post-check are shown because index permissions drift from source-system permissions between ingestion runs.

---

# 14. Knowledge Freshness

Enterprise knowledge changes continuously.

Examples include:

- updated policies
- customer information
- network topology
- financial data
- support articles

Retrieval systems should minimise stale information by supporting:

- scheduled ingestion
- event-driven updates
- incremental indexing
- version tracking
- document expiration
- re-indexing

Knowledge freshness is essential for trustworthy AI systems.

---

# 15. Citation and Provenance

Enterprise AI responses should be traceable.

Where possible, responses should include references to the source material used during generation.

Typical provenance information includes:

- document identifier
- title
- publication date
- version
- author
- confidence
- retrieval score

Providing citations improves transparency and enables users to validate AI-generated responses.

---

# 16. Retrieval Evaluation

Retrieval quality should be measured continuously.

Evaluation should consider multiple dimensions.

### Retrieval Quality

- Precision
- Recall
- Relevance
- Coverage

---

### Response Quality

- Correctness
- Faithfulness
- Groundedness
- Completeness

---

### Operational Metrics

- Latency
- Cost
- Throughput
- Availability

---

### User Metrics

- User satisfaction
- Task completion
- Feedback
- Adoption

Evaluation should become part of the platform rather than individual applications.

---

# 17. Enterprise RAG Design Patterns

Several architectural patterns repeatedly appear in successful enterprise implementations.

## Pattern 1 — Central Retrieval Service

Provide retrieval through a shared platform service.

Benefits:

- consistency
- governance
- reuse

---

## Pattern 2 — Metadata First

Always combine semantic search with metadata filtering.

Benefits:

- higher precision
- improved security
- reduced hallucination

---

## Pattern 3 — Layered Context Engineering

Treat retrieval and context construction as separate capabilities.

Benefits:

- easier optimisation
- independent evolution
- reusable components

---

## Pattern 4 — Evaluation by Default

Evaluate every retrieval pipeline.

Benefits:

- continuous improvement
- measurable quality
- safer production deployments

---

# 18. GraphRAG Design Patterns

GraphRAG introduces additional architectural patterns.

## Relationship-Centric Retrieval

Retrieve connected entities rather than isolated documents.

---

## Neighbourhood Expansion

Expand retrieval beyond directly matching entities to include neighbouring relationships.

---

## Multi-Hop Reasoning

Support reasoning across multiple connected entities.

Example:

Customer

↓

Order

↓

Product

↓

Supplier

↓

Contract

↓

Risk

---

## Graph + Vector Retrieval

Combine graph traversal with semantic similarity search.

This often provides better results than either approach individually.

---

# 19. Common Anti-Patterns

## Anti-Pattern 1

Using vector search for every problem.

Not every domain benefits from embeddings alone.

---

## Anti-Pattern 2

Ignoring metadata.

Metadata frequently provides stronger filtering than similarity search.

---

## Anti-Pattern 3

Large context windows without ranking.

More context does not necessarily improve quality.

---

## Anti-Pattern 4

No retrieval evaluation.

Poor retrieval frequently becomes invisible until users complain.

---

## Anti-Pattern 5

Treating GraphRAG as a replacement for Vector RAG.

The two approaches are complementary.

---

# 20. Retrieval Architecture Checklist

Before deploying an enterprise retrieval solution, consider the following questions.

## Knowledge

- Are all required sources indexed?
- Is knowledge current?
- Is metadata available?

---

## Security

- Are permissions enforced?
- Are confidential documents protected?
- Is tenant isolation supported?

---

## Retrieval

- Is hybrid retrieval supported?
- Is reranking implemented?
- Is context engineered?

---

## Quality

- Is retrieval evaluated?
- Are citations available?
- Is hallucination monitored?

---

## Operations

- Is latency acceptable?
- Is cost monitored?
- Are dashboards available?

---

# 21. Key Takeaways

Retrieval is one of the most important capabilities within enterprise AI.

Rather than viewing RAG as a standalone technique, organisations should treat retrieval as a reusable platform capability supporting multiple applications and business domains.

Successful enterprise retrieval platforms combine:

- multiple knowledge sources
- metadata-aware retrieval
- vector search
- graph retrieval
- context engineering
- governance
- security
- evaluation
- observability

Technology will continue to evolve, but these architectural principles remain applicable across different retrieval engines, databases and language models.

---

# Further Reading

- Lewis, P. et al., *Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks* (NeurIPS 2020), arXiv:2005.11401 — the original RAG formulation.
- Karpukhin, V. et al., *Dense Passage Retrieval for Open-Domain Question Answering* (EMNLP 2020), arXiv:2004.04906.
- Robertson, S. and Zaragoza, H., *The Probabilistic Relevance Framework: BM25 and Beyond* (2009) — why keyword retrieval remains part of hybrid retrieval.
- Edge, D. et al., *From Local to Global: A Graph RAG Approach to Query-Focused Summarization* (2024), arXiv:2404.16130.
- Gao, Y. et al., *Retrieval-Augmented Generation for Large Language Models: A Survey* (2023), arXiv:2312.10997.
- Manning, C., Raghavan, P. and Schütze, H., *Introduction to Information Retrieval* (2008) — the retrieval evaluation vocabulary used in section 16.
- **OWASP Top 10 for LLM Applications** — retrieval poisoning and indirect injection through indexed content.

Full citations are collected in **10 – References & Further Reading**.

---

# Related Documents

- **01 – Enterprise AI Architecture Principles**
- **02 – Enterprise AI Platform Capability Model**
- **04 – Enterprise Agentic AI Design Patterns**
- **05 – Enterprise AI Evaluation Framework**

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |

---

# Next Reading

The next document explores architectural patterns for building enterprise agentic AI systems.

**04 – Enterprise Agentic AI Design Patterns**
