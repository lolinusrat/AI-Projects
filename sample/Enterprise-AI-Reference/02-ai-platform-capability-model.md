---
title: Capability Model
nav_order: 2
---

# AI Platform Capability Model

> Version 1.0  
> Enterprise AI Reference

---

# Executive Summary

Enterprise AI platforms should not be defined by the technologies they use.

Cloud providers, LLMs, orchestration frameworks and vector databases will continue to evolve rapidly.

Instead, enterprise AI platforms should be defined by the **capabilities they provide**.

A capability model provides a stable architectural framework that remains valid even as implementation technologies change.

Rather than asking:

> Which framework should we use?

Enterprise architects should ask:

> Which capabilities must our platform provide?

This document introduces a technology-neutral capability model for Enterprise AI Platforms.

---

# 1. Why a Capability Model?

Many enterprise AI discussions focus on technology.

Examples include:

- LangGraph
- CrewAI
- MCP
- OpenAI
- Ollama
- vLLM
- Neo4j
- pgvector

These technologies are implementation choices.

They are **not architectural capabilities**.

Technology changes rapidly.

Capabilities remain relatively stable.

Examples:

| Technology | Capability |
|------------|------------|
| OpenAI | Model Inference |
| Claude | Model Inference |
| Ollama | Model Hosting |
| Neo4j | Graph Knowledge |
| pgvector | Vector Retrieval |
| LangGraph | Agent Orchestration |

By designing around capabilities, organisations reduce technology lock-in and create architectures that evolve more gracefully.

---

# 2. Capability Domains

Enterprise AI capabilities can be grouped into several logical domains.

```mermaid
flowchart TB
    subgraph Consume["Consumption"]
        DX[Developer Experience]
    end
    subgraph Execute["Execution"]
        RT[AI Runtime]
        MS[Model Services]
        KS[Knowledge Services]
        AS[Agent Services]
    end
    subgraph Assure["Assurance"]
        GV[Governance]
        SE[Security]
        EV[Evaluation]
    end
    subgraph Sustain["Sustainment"]
        OP[Operations]
        PM[Platform Management]
    end

    classDef dx fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef ex fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef as fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef su fill:#dcfce7,stroke:#15803d,color:#052e16
    class DX dx
    class RT,MS,KS,AS ex
    class GV,SE,EV as
    class OP,PM su
```

Each domain represents a collection of related capabilities. The four groupings answer four different questions: how teams consume the platform, how requests are executed, how the organisation gains confidence in results, and how the platform is kept running.

---

# 3. Developer Experience

The first capability domain focuses on developer productivity.

Enterprise AI adoption depends heavily upon how easy it is for engineers to build AI applications.

Typical capabilities include:

- SDKs

- APIs

- Templates

- Project Scaffolding

- Documentation

- CLI Tools

- Testing Utilities

- Local Development

Goals include:

- reduce onboarding time

- standardise implementation

- encourage reuse

- simplify upgrades

---

# 4. AI Runtime

The runtime coordinates execution of AI workloads.

Core capabilities include:

- Prompt Execution

- Context Assembly

- Workflow Orchestration

- Agent Execution

- Memory

- Tool Invocation

- Retry Logic

- Human Approval

The runtime should remain independent from individual model providers.

---

# 5. Model Services

Model Services abstract access to foundation models.

Capabilities include:

- Model Registry

- Provider Abstraction

- Model Routing

- Version Management

- Fallback

- Rate Limiting

- Token Accounting

- Cost Optimisation

- Usage Monitoring

Applications should consume models through platform services rather than direct integrations.

---

# 6. Knowledge Services

Knowledge is one of the defining capabilities of enterprise AI.

Knowledge capabilities include:

- Document Management

- Chunking

- Embeddings

- Metadata Management

- Vector Search

- Graph Retrieval

- Hybrid Retrieval

- Citation

- Knowledge Freshness

- Knowledge Versioning

Knowledge services should remain reusable across all applications.

---

# 7. Agent Services

Agentic AI introduces additional platform capabilities.

Examples include:

- Planner

- Task Decomposition

- Tool Registry

- Agent Registry

- Memory

- Reflection

- Collaboration

- Human Approval

- Agent Monitoring

These capabilities support reusable autonomous workflows.

---

# 8. Governance

Governance capabilities ensure enterprise AI remains trustworthy.

Capabilities include:

- AI Policy

- Audit

- Approval

- Model Approval

- Prompt Approval

- Risk Classification

- Usage Policy

- Compliance

Governance should operate independently from application logic.

---

# 9. Security

Enterprise AI security extends beyond traditional application security.

Platform capabilities include:

- Authentication

- Authorization

- Secret Management

- Data Classification

- Prompt Protection

- Data Loss Prevention

- Encryption

- Tool Permissions

- Identity Federation

Security capabilities should be consistently applied across all AI workloads.

---

# 10. Evaluation

Evaluation becomes a reusable enterprise capability.

Examples include:

- Offline Evaluation

- Online Evaluation

- Hallucination Detection

- Faithfulness

- Relevance

- Cost Analysis

- Latency

- Safety

- Business Metrics

Evaluation should operate continuously throughout the AI lifecycle.

# 11. Operations

Operating enterprise AI at scale requires capabilities beyond traditional application monitoring.

Operational capabilities include:

- Distributed Tracing
- Centralised Logging
- Metrics Collection
- Health Monitoring
- Alerting
- Performance Analytics
- Cost Monitoring
- Capacity Planning
- Usage Analytics
- Incident Management

These capabilities enable engineering teams to understand how AI workloads behave in production and support continuous improvement.

---

# 12. Platform Management

Platform management capabilities enable long-term governance and lifecycle management of the platform itself.

Typical capabilities include:

- Tenant Management
- Environment Management
- Configuration Management
- Feature Flags
- Version Management
- Release Management
- Service Catalogue
- Platform Documentation
- Platform Metrics
- Platform Roadmaps

These capabilities ensure the platform remains manageable as adoption grows.

---

# 13. Capability Relationships

Although capabilities are presented individually, they operate together.

```mermaid
flowchart TB
    DX[Developer Experience] --> RT[AI Runtime]
    RT --> MS[Model Services]
    RT --> KS[Knowledge Services]
    RT --> AS[Agent Services]
    MS --> EV[Evaluation]
    KS --> EV
    AS --> EV
    EV --> OB[Observability]
    OB --> GS[Governance and Security]
    GS --> PO[Platform Operations]
    GS -.->|policy decisions| RT
    EV -.->|quality signals| DX
    PO -.->|capacity and cost| MS

    classDef dx fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef ex fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef as fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef su fill:#dcfce7,stroke:#15803d,color:#052e16
    class DX dx
    class RT,MS,KS,AS ex
    class EV,OB,GS as
    class PO su
```

The dotted edges matter as much as the solid ones. Governance feeds decisions back into the runtime, evaluation feeds quality signals back to developers, and operations feeds capacity and cost constraints back into model routing.

The capability model should therefore be viewed as an interconnected ecosystem rather than independent modules.

---

# 14. Capability Maturity Model

Enterprise AI capabilities typically mature over time.

## Level 1 — Experimentation

Characteristics:

- Individual AI applications
- Manual prompting
- Limited governance
- Little reuse

---

## Level 2 — Standardisation

Characteristics:

- Shared prompt libraries
- Common model access
- Basic RAG
- Basic monitoring

---

## Level 3 — Platform

Characteristics:

- Reusable AI Runtime
- Shared Knowledge Services
- Standard SDK
- Enterprise governance

---

## Level 4 — Enterprise Scale

Characteristics:

- Multi-team adoption
- Multiple business domains
- Central platform engineering
- Enterprise observability
- Continuous evaluation

---

## Level 5 — AI Operating Platform

Characteristics:

- AI-native engineering
- Enterprise-wide platform
- Autonomous workflows
- Self-service AI
- Continuous optimisation

---

# 15. Capability Mapping

The following table illustrates how capabilities relate to enterprise concerns.

| Enterprise Concern | Capability Domain |
|--------------------|------------------|
| Developer Productivity | Developer Experience |
| AI Execution | AI Runtime |
| Foundation Models | Model Services |
| Enterprise Knowledge | Knowledge Services |
| Autonomous Workflows | Agent Services |
| Governance | Governance |
| Security | Security |
| AI Quality | Evaluation |
| Operations | Operations |
| Platform Lifecycle | Platform Management |

This mapping helps organisations understand which platform capabilities support business objectives.

---

# 16. Enterprise Operating Model

An enterprise AI platform should enable a federated delivery model.

```
Platform Team

↓

Reusable Platform Capabilities

↓

Product Teams

↓

Business Solutions
```

### Platform Team Responsibilities

- Build shared capabilities
- Operate platform services
- Define engineering standards
- Provide reusable tooling
- Maintain governance

### Product Team Responsibilities

- Build business applications
- Develop domain-specific prompts
- Create business workflows
- Define success metrics
- Manage product lifecycle

This separation allows platform teams to focus on reusable capabilities while enabling product teams to innovate rapidly.

---

# 17. Capability Heatmap

Not every capability has equal priority.

Suggested implementation order:

| Capability | Priority |
|------------|---------|
| Model Access | High |
| Knowledge Services | High |
| AI Runtime | High |
| Security | High |
| Governance | High |
| Developer Experience | High |
| Evaluation | Medium |
| Agent Services | Medium |
| Platform Management | Medium |
| Cost Optimisation | Medium |
| Advanced Automation | Low |

This prioritisation helps organisations adopt enterprise AI incrementally.

---

# 18. Capability Assessment Checklist

Enterprise architects can use the following checklist when evaluating AI platforms.

## Developer Experience

- SDK available
- Documentation
- Templates
- Local development support

---

## Runtime

- Workflow execution
- Prompt management
- Memory
- Human approval

---

## Models

- Multiple providers
- Routing
- Versioning
- Monitoring

---

## Knowledge

- Vector search
- Graph retrieval
- Metadata filtering
- Citations

---

## Agents

- Tool execution
- Planning
- Reflection
- Collaboration

---

## Governance

- Policies
- Audit
- Compliance
- Risk management

---

## Security

- Authentication
- Authorization
- Secrets
- Encryption

---

## Evaluation

- Offline testing
- Online monitoring
- Safety
- Quality metrics

---

## Operations

- Logs
- Metrics
- Traces
- Dashboards

---

## Platform Management

- Configuration
- Release management
- Service catalogue
- Documentation

---

# 19. Applying the Capability Model

The capability model should be used as a planning tool rather than a technology selection guide.

Possible applications include:

- Enterprise AI strategy
- Platform architecture
- Capability assessments
- Vendor evaluations
- Platform roadmaps
- Technology investment planning
- Architecture reviews

Because the model is technology-neutral, organisations can adopt new frameworks and model providers without fundamentally changing their architectural approach.

---

# 20. Key Takeaways

Enterprise AI platforms should be defined by **capabilities**, not products or technologies.

Capabilities provide a stable architectural foundation while allowing implementation technologies to evolve.

A capability-based approach helps organisations:

- reduce vendor lock-in
- improve architectural consistency
- accelerate AI adoption
- strengthen governance
- simplify platform evolution
- improve developer productivity

Ultimately, capabilities represent the long-term value of an enterprise AI platform, whereas technologies are implementation choices that will continue to change.

---

# Further Reading

- Skelton, M. and Pais, M., *Team Topologies* (2019) — the federated operating model in section 16.
- **CNCF Platforms White Paper** — platform-as-a-product framing and platform capability maturity.
- Forsgren, N., Humble, J. and Kim, G., *Accelerate* (2018) — evidence for treating delivery capability as measurable.
- Evans, E., *Domain-Driven Design* (2003) — capability boundaries and ownership.
- **ISO/IEC 22989:2022**, *Artificial intelligence — Concepts and terminology* — an independent cross-check on capability vocabulary.

Full citations are collected in **10 – References & Further Reading**.

---

# Related Documents

- **01 – Enterprise AI Architecture Principles**
- **03 – Enterprise RAG & GraphRAG Patterns**
- **04 – Enterprise Agentic AI Design Patterns**
- **05 – Enterprise AI Evaluation Framework**
- **06 – Enterprise AI Governance & Security**

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |

---

# Next Reading

The next document in the Enterprise AI Reference series explores retrieval architectures for enterprise knowledge systems:

**03 – Enterprise RAG & GraphRAG Patterns**

