---
title: Governance & Security
nav_order: 6
---

# Enterprise AI Governance & Security

> Version 1.0  
> Enterprise AI Reference

---

# Executive Summary

Enterprise AI systems operate in environments where trust, security and governance are as important as model quality.

Unlike traditional software systems, AI applications introduce additional risks including hallucinations, prompt injection, unauthorised data disclosure, autonomous decision making and continuously evolving model behaviour.

Consequently, governance and security should not be implemented as isolated compliance activities.

They should be designed as reusable platform capabilities integrated throughout the AI lifecycle.

This document presents architectural principles for governing enterprise AI systems in a technology-neutral manner.

---

# 1. Why Governance Matters

As organisations deploy AI across multiple business domains, governance becomes increasingly important.

Typical concerns include:

- protecting sensitive information
- controlling model usage
- ensuring auditability
- complying with organisational policies
- reducing operational risk
- enabling responsible AI adoption

Without governance, organisations risk inconsistent implementations, security weaknesses and reduced stakeholder confidence.

---

# 2. Governance Principles

Enterprise AI governance should follow several principles.

## Governance by Design

Governance should be integrated into platform services rather than manually enforced by application teams.

---

## Policy-Driven

Platform behaviour should be determined by configurable policies instead of hard-coded business rules.

---

## Risk-Based

Controls should scale according to business impact and organisational risk.

Low-risk workloads may require minimal controls, while high-risk workloads require stricter governance.

---

## Transparent

Governance decisions should be observable and explainable.

---

## Continuous

Governance should operate throughout the AI lifecycle rather than only before deployment.

---

# 3. Governance Domains

Enterprise AI governance spans multiple domains.

```mermaid
flowchart LR
    subgraph Who["Who is acting"]
        ID[Identity]
    end
    subgraph What["What is permitted"]
        PO[Policy]
        DA[Data]
        MO[Models]
        PR[Prompts]
        AG[Agents]
    end
    subgraph Proof["What can be proven afterwards"]
        EV[Evaluation]
        AU[Audit]
        CO[Compliance]
    end

    ID --> PO
    PO --> DA
    PO --> MO
    PO --> PR
    PO --> AG
    DA --> AU
    MO --> AU
    PR --> AU
    AG --> AU
    AU --> CO
    EV --> CO

    classDef who fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef what fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef proof fill:#dcfce7,stroke:#15803d,color:#052e16
    class ID who
    class PO,DA,MO,PR,AG what
    class EV,AU,CO proof
```

Each domain addresses a different aspect of enterprise AI operations. The three groupings correspond to the three questions a regulator, auditor or incident reviewer will ask: who acted, what were they permitted to do, and what evidence exists.

---

# 4. Identity

Every AI request should have a verified identity.

Identity enables:

- authentication
- authorization
- auditing
- accountability

Typical identity sources include:

- enterprise identity providers
- workload identities
- service accounts
- API credentials

Anonymous AI requests should generally be avoided in enterprise environments.

---

# 5. Authorization

Authentication determines *who* is making a request.

Authorization determines *what* they are allowed to do.

Examples include:

- accessible models
- accessible knowledge
- approved tools
- permitted workflows
- administrative operations

Authorization should be consistently enforced across all platform capabilities.

---

# 6. Data Governance

Enterprise AI frequently interacts with sensitive information.

Data governance should address:

- classification
- ownership
- retention
- access control
- encryption
- residency
- lifecycle management

AI platforms should consume existing enterprise data governance policies rather than creating independent rules.

---

# 7. Model Governance

Enterprise organisations typically support multiple foundation models.

Model governance should define:

- approved providers
- approved model versions
- permitted workloads
- acceptable use
- lifecycle status
- retirement policies

Applications should consume approved models through platform services rather than integrating directly with providers.

---

# 8. Prompt Governance

Prompts represent executable business logic.

Consequently they should be managed with the same discipline as application code.

Prompt governance includes:

- versioning
- ownership
- review
- testing
- approval
- deployment
- rollback

Prompt changes should be traceable and auditable.

---

# 9. Agent Governance

Autonomous agents introduce additional governance requirements.

Typical controls include:

- execution limits
- tool permissions
- approval workflows
- runtime policies
- memory constraints
- escalation rules

Higher levels of autonomy generally require stronger governance.

---

# 10. Policy Enforcement

Policies should be evaluated throughout AI execution.

Examples include:

- model selection
- knowledge access
- tool execution
- response filtering
- human approval
- output restrictions

Policy enforcement should be consistent regardless of application or model provider. This is achieved by separating the component that *decides* from the components that *enforce*:

```mermaid
flowchart TB
    PAP[Policy Administration<br/>where policies are authored and versioned] --> PDP
    PIP[Policy Information<br/>identity, data classification, risk tier, context] --> PDP
    PDP{Policy Decision Point<br/>one shared decision service}

    PDP --> E1[Enforcement: model selection]
    PDP --> E2[Enforcement: knowledge access]
    PDP --> E3[Enforcement: tool execution]
    PDP --> E4[Enforcement: response filtering]
    PDP --> E5[Enforcement: human approval]

    E1 --> AUD[(Audit Log)]
    E2 --> AUD
    E3 --> AUD
    E4 --> AUD
    E5 --> AUD
    PDP --> AUD

    classDef admin fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef decide fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef enforce fill:#fef3c7,stroke:#b45309,color:#3a2a05
    class PAP,PIP admin
    class PDP decide
    class E1,E2,E3,E4,E5,AUD enforce
```

There are many enforcement points but there should be one decision point. Duplicating decision logic into each enforcement point is how organisations end up with policies that disagree with each other.

---

# 11. Auditability

Enterprise AI systems should generate comprehensive audit records.

Auditability enables organisations to understand:

- who initiated an AI request
- which model generated the response
- what knowledge sources were accessed
- which tools were executed
- which policies were applied
- whether human approval occurred

Typical audit events include:

- authentication
- authorisation
- model selection
- retrieval activity
- tool execution
- policy decisions
- prompt versions
- evaluation results
- final response metadata

Audit records should be immutable, searchable and retained according to organisational policy.

---

# 12. Responsible AI

Responsible AI extends beyond regulatory compliance.

Enterprise AI systems should demonstrate:

- fairness
- accountability
- transparency
- explainability
- privacy
- reliability
- human oversight

Responsible AI principles should influence platform architecture rather than relying solely on organisational policies.

---

# 13. Risk Management

Not every AI workload carries the same level of organisational risk.

A practical approach is to classify AI workloads into risk tiers.

| Risk Level | Example Workloads |
|------------|------------------|
| Low | Knowledge search, document summarisation |
| Medium | Internal copilots, workflow automation |
| High | Financial advice, healthcare, legal recommendations |
| Critical | Autonomous operational decisions affecting safety or regulatory compliance |

As risk increases, governance controls should become progressively stronger.

---

# 14. Human-in-the-Loop

Enterprise AI should support configurable human oversight.

Examples include:

- financial approvals
- customer compensation
- legal decisions
- production deployments
- security operations

Human review should be configurable rather than hard-coded into every workflow.

Possible approval models include:

- single approver
- multiple approvers
- delegated approval
- conditional approval
- emergency override

---

# 15. Compliance

Different organisations operate under different regulatory obligations.

The platform should therefore remain adaptable rather than embedding regulation-specific behaviour.

Compliance capabilities may include:

- audit reporting
- retention policies
- access controls
- evidence collection
- policy traceability
- change history
- approval records

Compliance should leverage existing enterprise governance processes wherever possible.

---

# 16. Enterprise AI Security Controls

Enterprise AI introduces security considerations beyond traditional application security.

Core platform controls should include:

## Identity

- Enterprise authentication
- Workload identity
- Service accounts

---

## Authorization

- Role-based access control
- Attribute-based access control
- Least privilege

---

## Data Protection

- Encryption in transit
- Encryption at rest
- Data masking
- Sensitive information detection

---

## Platform Protection

- Rate limiting
- API security
- Secret management
- Network isolation
- Dependency management

---

## Operational Security

- Continuous monitoring
- Security logging
- Incident response
- Vulnerability management

---

# 17. Prompt Injection Protection

Prompt injection represents one of the most common attacks against AI systems.

Example threats include:

- instruction override
- hidden prompts
- malicious documents
- indirect prompt injection
- retrieval poisoning

No single mitigation is sufficient, because the attack can enter through the user, through retrieved content, or through a tool response. Defence is layered along the whole path:

```mermaid
flowchart TB
    U([User Input]) --> V1[Input validation<br/>and classification]
    R([Retrieved Content]) --> V2[Source validation<br/>and content sanitisation]
    T([Tool Responses]) --> V3[Response validation<br/>treat as untrusted data]
    V1 --> CTX[Context Assembly<br/>with provenance labelling and isolation<br/>of instructions from data]
    V2 --> CTX
    V3 --> CTX
    CTX --> M[Model]
    M --> ACT{Requested action}
    ACT --> AUZ[Authorisation check against<br/>the human user's entitlements,<br/>not the agent's]
    AUZ --> OUT[Output filtering<br/>and data-loss checks]
    OUT --> RSP([Response])

    classDef untrusted fill:#fee2e2,stroke:#b91c1c,color:#450a0a
    classDef defence fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef flow fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    class U,R,T untrusted
    class V1,V2,V3,AUZ,OUT defence
    class CTX,M,ACT,RSP flow
```

The controlling assumption is that everything entering the context window is untrusted data, including content the platform itself retrieved. The decisive control is the authorisation check before action: an injected instruction that cannot exceed the calling user's own permissions has a bounded blast radius.

Prompt injection should be treated as an ongoing operational concern rather than a one-time implementation task.

---

# 18. Secret Management

Enterprise AI platforms frequently interact with:

- model providers
- APIs
- databases
- cloud services
- enterprise applications

Credentials should never be embedded within prompts, application code or configuration files.

Recommended practices include:

- centralised secret management
- short-lived credentials
- workload identities
- key rotation
- access auditing

---

# 19. Governance Operating Model

Successful governance requires clearly defined organisational responsibilities.

## Platform Team

Responsible for:

- platform governance
- security controls
- shared policies
- evaluation
- observability
- audit
- platform standards

---

## Product Teams

Responsible for:

- business workflows
- domain prompts
- business rules
- product quality
- domain-specific risk

---

## Governance Functions

Responsible for:

- policy definition
- compliance
- risk oversight
- periodic review
- assurance activities

Governance should be collaborative rather than centralised in a single team.

---

# 20. Common Anti-Patterns

## Anti-Pattern 1 — Governance After Deployment

Applying governance after systems reach production significantly increases operational risk.

---

## Anti-Pattern 2 — Hard-Coded Policies

Policies embedded directly into application code become difficult to maintain and audit.

---

## Anti-Pattern 3 — Shared Administrative Credentials

Administrative credentials should never be shared across applications or users.

---

## Anti-Pattern 4 — Unrestricted Tool Access

Agents should not receive unrestricted access to enterprise systems.

Tool permissions should be explicitly defined and continuously reviewed.

---

## Anti-Pattern 5 — No Audit Trail

Without audit records, organisations cannot explain or investigate AI behaviour.

---

# 21. Governance Checklist

Before deploying an enterprise AI solution, architects should consider:

## Identity

- Is authentication required?
- Are workload identities used?

---

## Authorization

- Are permissions enforced?
- Is least privilege applied?

---

## Data

- Is sensitive information protected?
- Are enterprise data policies respected?

---

## Models

- Are approved models used?
- Is model lifecycle managed?

---

## Prompts

- Are prompts versioned?
- Are changes reviewed?

---

## Agents

- Are execution limits defined?
- Are tool permissions enforced?

---

## Audit

- Are events logged?
- Are audit records retained?

---

## Evaluation

- Are quality metrics monitored?
- Are governance controls continuously evaluated?

---

# 22. Key Takeaways

Governance and security should not be viewed as external compliance activities.

Instead, they should be embedded into the enterprise AI platform as reusable capabilities.

Successful enterprise AI platforms integrate:

- identity
- policy
- governance
- security
- evaluation
- audit
- observability

throughout the entire AI lifecycle.

This approach improves trust, reduces operational risk and enables responsible AI adoption at enterprise scale.

---

# Further Reading

- **NIST AI Risk Management Framework (AI RMF 1.0)**, NIST AI 100-1 (2023), and the **Generative AI Profile**, NIST AI 600-1 (2024).
- **ISO/IEC 42001:2023**, *AI management system* — the certifiable management-system standard.
- **ISO/IEC 23894:2023**, *AI — Guidance on risk management*.
- **Regulation (EU) 2024/1689** — the EU AI Act, and its risk-tiering approach.
- **OWASP Top 10 for Large Language Model Applications** — the reference taxonomy behind sections 16 to 18.
- **MITRE ATLAS** — adversarial techniques against AI systems.
- **NIST SP 800-207**, *Zero Trust Architecture* (2020) — the PDP/PEP separation in section 10.
- Greshake, K. et al., *Not What You've Signed Up For: Compromising Real-World LLM-Integrated Applications with Indirect Prompt Injection* (2023), arXiv:2302.12173.
- Mitchell, M. et al., *Model Cards for Model Reporting* (2019), arXiv:1810.03993 — model documentation for section 7.

Verify the current edition of any standard before relying on it for compliance purposes. Full citations are collected in **10 – References & Further Reading**.

---

# Related Documents

- **01 – Enterprise AI Architecture Principles**
- **02 – Enterprise AI Platform Capability Model**
- **03 – Enterprise RAG & GraphRAG Patterns**
- **04 – Enterprise Agentic AI Design Patterns**
- **05 – Enterprise AI Evaluation Framework**
- **07 – Architecture Decision Records**

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |

---

# Next Reading

The next document introduces **Architecture Decision Records (ADRs)** and explains how architectural decisions should be documented, evaluated and evolved over time.

**07 – Architecture Decision Records**
