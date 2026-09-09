---
title: Agentic AI Patterns
nav_order: 4
---

# Enterprise Agentic AI Design Patterns

> Version 1.0  
> Enterprise AI Reference

---

# Executive Summary

Agentic AI extends traditional AI systems beyond question answering by enabling autonomous reasoning, planning, decision making and tool execution.

Unlike conventional Retrieval-Augmented Generation (RAG) systems, agentic AI systems can decompose problems into multiple tasks, interact with external systems, collaborate with specialised agents and continuously refine their outputs.

While many agent frameworks exist, the underlying architectural principles remain largely consistent.

This document presents technology-neutral design patterns for enterprise agentic AI systems.

The objective is not to prescribe a specific implementation framework but rather to define reusable architectural concepts applicable across enterprise environments.

---

# 1. What is Agentic AI?

Traditional AI applications generally follow a linear workflow.

```
Question

↓

Context

↓

LLM

↓

Answer
```

Agentic AI introduces reasoning and action.

```
Goal

↓

Reason

↓

Plan

↓

Execute

↓

Evaluate

↓

Improve

↓

Result
```

Instead of simply generating text, agents can actively perform work.

---

# 2. Characteristics of Enterprise Agents

Enterprise agents differ from consumer AI assistants.

Typical characteristics include:

- Goal-oriented execution
- Multi-step reasoning
- Tool usage
- Enterprise system integration
- Memory
- Policy enforcement
- Human oversight
- Continuous evaluation

Enterprise agents should operate within clearly defined organisational boundaries.

---

# 3. Agent Architecture

Although implementations vary, most enterprise agents consist of several logical components.

```mermaid
flowchart TB
    G([User Goal]) --> PL[Planner]
    PL --> RE[Reasoning Engine]
    RE --> TS[Tool Selection]
    TS --> POL{Policy Check<br/>is this tool permitted<br/>for this identity?}
    POL -->|denied| HALT[Halt or escalate]
    POL -->|allowed| EX[Execution]
    EX --> CU[Context Update]
    CU --> EVAL{Goal satisfied?}
    EVAL -->|no| RE
    EVAL -->|yes| RSP([Response])
    MEM[(Memory)] <--> CU
    EX -.-> TR[(Execution Trace)]
    POL -.-> TR

    classDef core fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef gate fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef stop fill:#fee2e2,stroke:#b91c1c,color:#450a0a
    classDef store fill:#f1f5f9,stroke:#475569,color:#0f172a
    class G,PL,RE,TS,EX,CU,RSP core
    class POL,EVAL gate
    class HALT stop
    class MEM,TR store
```

Each component performs a distinct responsibility. The loop back from evaluation to reasoning is what makes the system agentic; the policy gate in front of execution is what makes it safe to run in an enterprise.

---

# 4. Core Agent Capabilities

Enterprise agents commonly provide the following capabilities.

### Planning

Break large goals into smaller executable tasks.

---

### Reasoning

Determine the next action required to achieve the objective.

---

### Tool Execution

Invoke external systems when additional information or actions are required.

---

### Memory

Maintain context across multiple execution steps.

---

### Reflection

Evaluate intermediate outputs before continuing.

---

### Collaboration

Work alongside specialised agents.

---

### Human Approval

Pause execution before performing sensitive actions.

---

### Observability

Record execution traces for monitoring and audit.

---

# 5. Design Pattern 1 — Planner Pattern

Complex goals should first be decomposed into manageable tasks.

Example:

Goal:

```
Create a customer migration report.
```

Planner output:

```
Retrieve customer data

↓

Retrieve service inventory

↓

Identify migration status

↓

Generate summary

↓

Produce report
```

Separating planning from execution improves transparency and maintainability.

---

# 6. Design Pattern 2 — Tool Pattern

Language models should not directly access enterprise systems.

Instead, all interactions should occur through approved tools.

Examples include:

- Database query
- CRM lookup
- Inventory search
- REST API
- Graph query
- Document retrieval

Benefits include:

- security
- auditing
- permission enforcement
- easier testing

---

# 7. Design Pattern 3 — Memory Pattern

Enterprise tasks often span multiple reasoning steps.

Memory allows agents to retain relevant information during execution.

Typical memory categories include:

### Working Memory

Current task state.

---

### Conversation Memory

Previous interactions.

---

### Knowledge Memory

Previously retrieved enterprise information.

---

### Long-Term Memory

Persistent user or domain context where appropriate.

Memory should be governed by organisational privacy and retention policies.

---

# 8. Design Pattern 4 — Reflection Pattern

Enterprise agents should continuously review their own outputs.

Reflection can identify:

- missing information
- logical inconsistencies
- unsupported conclusions
- incomplete reasoning

Reflection improves overall quality before responses reach end users.

---

# 9. Design Pattern 5 — Reviewer Pattern

Independent review agents can improve reliability.

```mermaid
flowchart LR
    P[Planner] --> W[Worker]
    W --> R{Reviewer}
    R -->|rejected, with reasons| W
    R -->|approved, low risk| F([Final Response])
    R -->|approved, high risk| H[Human Approval]
    H -->|granted| F
    H -->|refused| W

    classDef core fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef gate fill:#fef3c7,stroke:#b45309,color:#3a2a05
    classDef human fill:#dcfce7,stroke:#15803d,color:#052e16
    class P,W,F core
    class R gate
    class H human
```

The rejection edge needs a bounded retry count. A reviewer and a worker that disagree indefinitely will consume budget without converging.

Reviewer agents may verify:

- factual accuracy
- policy compliance
- completeness
- formatting

This pattern is particularly useful for regulated industries.

---

# 10. Design Pattern 6 — Human-in-the-Loop

Certain enterprise actions should never be executed autonomously.

Examples include:

- financial approval
- customer compensation
- production deployment
- legal advice
- security changes

In these situations, the workflow pauses until explicit human approval is received.

Human oversight remains an essential control mechanism for enterprise AI.
---

# 11. Design Pattern 7 — Multi-Agent Collaboration

Not every problem should be solved by a single agent.

Complex enterprise workflows often benefit from specialised agents working together.

```mermaid
flowchart TB
    G([User Goal]) --> PA[Planner Agent]
    PA --> RA[Research Agent]
    PA --> AA[Analysis Agent]
    PA --> QA[Retrieval Agent]
    RA --> SY[Synthesis]
    AA --> SY
    QA --> SY
    SY --> RV{Reviewer Agent}
    RV -->|revise| PA
    RV -->|accept| F([Final Response])

    classDef plan fill:#e8f0fe,stroke:#1a56db,color:#0b1b3a
    classDef work fill:#dcfce7,stroke:#15803d,color:#052e16
    classDef gate fill:#fef3c7,stroke:#b45309,color:#3a2a05
    class G,PA,SY,F plan
    class RA,AA,QA work
    class RV gate
```

Each agent focuses on a well-defined responsibility. Note that the specialised agents run in parallel and each holds its own narrow tool grant — a single agent holding the union of those grants is the anti-pattern this decomposition avoids.

Benefits include:

- modularity
- scalability
- reuse
- easier testing
- improved explainability

---

# 12. Design Pattern 8 — Orchestrator Pattern

As the number of agents increases, coordination becomes increasingly important.

An orchestrator is responsible for:

- assigning work
- sequencing execution
- coordinating communication
- tracking progress
- handling failures
- enforcing policies

The orchestrator should coordinate execution rather than perform domain-specific reasoning.

---

# 13. Design Pattern 9 — Context Management Pattern

Context should be treated as a managed platform capability.

Effective context management includes:

- retrieving relevant information
- removing duplicate information
- prioritising important content
- managing context window limits
- preserving conversation state
- maintaining citations

Poor context management often leads to hallucinations and inconsistent behaviour.

---

# 14. Design Pattern 10 — Evaluation Pattern

Evaluation should be integrated throughout the execution lifecycle.

Rather than evaluating only the final response, enterprise agents should evaluate:

- planning quality
- tool selection
- retrieval quality
- intermediate reasoning
- policy compliance
- final response quality

Evaluation enables continuous improvement and operational confidence.

---

# 15. Agent Lifecycle

Enterprise agents typically follow a common lifecycle.

```mermaid
stateDiagram-v2
    [*] --> Planning : goal received
    Planning --> Reasoning
    Reasoning --> ToolExecution : action selected
    Reasoning --> Completion : no further action needed
    ToolExecution --> ContextUpdate
    ContextUpdate --> Reflection
    Reflection --> Reasoning : gap identified
    Reflection --> Planning : plan no longer valid
    Reflection --> Evaluation : work appears complete
    Evaluation --> Reasoning : quality threshold not met
    Evaluation --> Completion : accepted
    Reasoning --> Terminated : budget or step limit exceeded
    ToolExecution --> Terminated : unrecoverable error
    Completion --> [*]
    Terminated --> [*]
```

Some workflows may repeat multiple reasoning and execution cycles before producing a final outcome. Every enterprise agent needs the terminal states as well as the happy path: an agent without a step budget, a cost budget and an error exit is an unbounded process.

---

# 16. Enterprise Agent Operating Model

Enterprise agentic AI requires clear separation of responsibilities.

### Platform Team

Responsible for:

- runtime
- orchestration
- tool framework
- security
- governance
- evaluation
- observability

---

### Product Teams

Responsible for:

- business workflows
- prompts
- domain knowledge
- business rules
- user experience
- success metrics

This separation allows reusable platform capabilities while enabling domain-specific innovation.

---

# 17. Agent Observability

Agent execution should be observable from end to end.

Useful telemetry includes:

- execution trace
- reasoning steps
- tool calls
- retrieved knowledge
- latency
- token usage
- cost
- retries
- failures
- human approvals

Comprehensive observability improves debugging, governance and optimisation.

---

# 18. Agent Security Principles

Enterprise agents should operate within clearly defined security boundaries.

Typical controls include:

- authenticated users
- authorised tool access
- least privilege
- secure secrets management
- encrypted communication
- audit logging
- policy enforcement

Agents should never receive unrestricted access to enterprise systems.

---

# 19. Common Anti-Patterns

## Anti-Pattern 1 — One Agent for Everything

Attempting to solve every problem with a single general-purpose agent often results in poor maintainability and limited scalability.

---

## Anti-Pattern 2 — Unlimited Tool Access

Granting unrestricted access to enterprise systems increases operational and security risks.

Tools should be permissioned individually.

---

## Anti-Pattern 3 — No Reflection

Without reflection, agents may continue executing flawed reasoning.

Reflection provides an opportunity to detect and correct issues before completing a workflow.

---

## Anti-Pattern 4 — No Human Approval

Autonomous execution of high-impact actions without human oversight can introduce unacceptable operational risk.

Human approval should be configurable based on business context and risk.

---

## Anti-Pattern 5 — No Evaluation

Enterprise agent quality should be measured continuously rather than relying solely on user feedback.

---

# 20. Enterprise Agent Checklist

Before deploying an enterprise agent, architects should consider:

## Planning

- Can the agent decompose complex tasks?

---

## Reasoning

- Is reasoning observable?
- Can reasoning be evaluated?

---

## Tools

- Are tools approved?
- Are permissions enforced?

---

## Memory

- Is memory managed appropriately?
- Are retention policies defined?

---

## Governance

- Are policies enforced?
- Are approvals supported?
- Is auditing enabled?

---

## Evaluation

- Are quality metrics defined?
- Is continuous evaluation implemented?

---

## Operations

- Are logs collected?
- Are traces available?
- Are dashboards implemented?

---

# 21. Key Takeaways

Enterprise agentic AI extends traditional AI by introducing planning, reasoning, tool execution and autonomous workflows.

Successful enterprise agents should:

- remain modular
- consume reusable platform capabilities
- operate within governance controls
- support human oversight
- expose rich operational telemetry
- continuously evaluate execution quality

Rather than viewing agents as independent applications, organisations should treat them as reusable platform capabilities that can support multiple products and business domains.

---

# Further Reading

- Yao, S. et al., *ReAct: Synergizing Reasoning and Acting in Language Models* (ICLR 2023), arXiv:2210.03629 — the reason–act–observe loop in section 3.
- Wei, J. et al., *Chain-of-Thought Prompting Elicits Reasoning in Large Language Models* (NeurIPS 2022), arXiv:2201.11903.
- Shinn, N. et al., *Reflexion: Language Agents with Verbal Reinforcement Learning* (NeurIPS 2023), arXiv:2303.11366 — the basis of the reflection pattern.
- Schick, T. et al., *Toolformer* (2023), arXiv:2302.04761.
- Wang, L. et al., *A Survey on Large Language Model based Autonomous Agents* (2023), arXiv:2308.11432.
- Zaharia, M. et al., *The Shift from Models to Compound AI Systems* (BAIR, 2024).
- **OWASP Top 10 for LLM Applications** — excessive agency and insecure output handling, directly relevant to sections 18 and 19.

Full citations are collected in **10 – References & Further Reading**.

---

# Related Documents

- **01 – Enterprise AI Architecture Principles**
- **02 – Enterprise AI Platform Capability Model**
- **03 – Enterprise RAG & GraphRAG Patterns**
- **05 – Enterprise AI Evaluation Framework**
- **06 – Enterprise AI Governance & Security**

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |

---

# Next Reading

The next document introduces a framework for evaluating enterprise AI systems across quality, safety, performance, governance and operational dimensions.

**05 – Enterprise AI Evaluation Framework**
