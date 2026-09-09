---
title: Glossary
nav_order: 9
---

# Enterprise AI Glossary

> A controlled vocabulary for the Enterprise AI Reference documents.

---

# Executive Summary

Enterprise AI suffers from unstable terminology. The same word — *agent*, *guardrail*, *context* — is used by vendors, researchers and engineering teams to mean materially different things, and architecture discussions stall on definitions rather than design.

This glossary defines the terms used across this repository. Definitions here are normative for these documents: where a term appears in documents 01–08, it carries the meaning defined below.

Terms are grouped by concern rather than listed alphabetically, because the definitions depend on one another. An alphabetical index is provided at the end.

---

# 1. Platform and Architecture

## Enterprise AI Platform

A set of reusable, governed capabilities that multiple applications and teams consume to build AI functionality, rather than each application implementing those capabilities independently.

A platform is defined by the capabilities it provides, not by the products used to implement them.

## Capability

A stable architectural responsibility that an organisation requires regardless of which technology currently satisfies it.

*Vector retrieval* is a capability; a specific vector database is an implementation of it. Capabilities change on the timescale of business needs; implementations change on the timescale of vendor releases.

## Reference Architecture

A technology-neutral description of the components, responsibilities and relationships in a class of system, intended to be instantiated differently in different organisations.

## AI Runtime

The platform component that executes an AI request: assembling context, applying prompts, calling models, invoking tools, coordinating agent steps, enforcing policy decisions and emitting telemetry.

The runtime is where an application's request becomes a governed execution.

## Model Gateway

Also *Model Access Layer*. The component through which all model invocations pass, providing provider abstraction, routing, credential management, quota enforcement, fallback, caching and cost attribution.

A gateway exists so that model choice becomes a configuration decision rather than an application code change.

## Golden Path

A supported, documented and pre-integrated route to building a common class of AI application, offered by the platform team.

A golden path is a default, not a mandate: teams may deviate, but they then own what they have taken on.

## Control Plane

The set of services that decide, configure and govern platform behaviour — policy, registry, entitlement, configuration and lifecycle management — as distinct from the *data plane* that executes individual requests.

## Data Plane

The execution path of an individual AI request: retrieval, model invocation, tool execution and response assembly.

---

# 2. Prompts and Context

## Prompt

The structured instruction supplied to a model, comprising a system instruction, task instruction, and any templated inputs.

A prompt is a versioned platform artefact, not a string literal embedded in application code.

## Prompt Template

A parameterised prompt with defined inputs, a version identifier and an owner. Templates are registered, reviewed and evaluated like any other deployed artefact.

## Context

The complete set of information supplied to a model for a single invocation: prompt, conversation history, retrieved knowledge, tool outputs, and metadata.

Context is assembled per request and is the primary determinant of response quality.

## Context Window

The maximum quantity of tokens a model can process in a single invocation, spanning both input and generated output.

## Context Engineering

The deliberate design of what enters the context window, in what order, with what provenance labelling, and within what budget.

Context engineering treats the context window as a constrained resource to be allocated, rather than a container to be filled.

## Token

The unit into which text is divided for model processing, and the unit in which cost, latency and context limits are measured.

## Grounding

Supplying a model with authoritative source material so that its response is derived from that material rather than from parametric knowledge alone.

Grounding is the mechanism; [groundedness](#groundedness) is the measured outcome.

---

# 3. Knowledge and Retrieval

## Retrieval-Augmented Generation (RAG)

An architecture in which relevant information is retrieved from enterprise knowledge sources at request time and supplied to a model as context, so that responses reflect current, authoritative and access-controlled information.

## Vector RAG

RAG in which retrieval is performed by embedding the query and searching for semantically similar content in a vector index.

## GraphRAG

RAG in which retrieval traverses an explicit graph of entities and relationships, returning connected knowledge rather than independently ranked text fragments.

GraphRAG is appropriate where the answer depends on relationships that no single document states.

## Hybrid Retrieval

Retrieval combining two or more strategies — typically vector, keyword, graph and metadata filtering — whose results are fused and reranked before context assembly.

## Chunk

A segment of a source document, indexed and retrieved as a unit. Chunk boundaries determine what context can be retrieved, and are a common root cause of retrieval quality problems.

## Embedding

A numeric vector representation of content, used to compute semantic similarity. Changing the embedding model requires reindexing, and is therefore a platform-level decision rather than an application-level one.

## Reranking

A second-stage scoring of retrieved candidates against the query, typically more accurate and more expensive than the first-stage retrieval that produced them.

## Knowledge Graph

A structured representation of entities and the typed relationships between them, queried by traversal rather than by similarity.

## Provenance

The recorded origin of a piece of retrieved information: source system, document, version, timestamp, classification and permissions.

Provenance is what makes a citation verifiable rather than decorative.

## Citation

A reference in a response to the specific source material that supports it, resolvable by the reader back to the original document.

## Security-Aware Retrieval

Retrieval that resolves the requesting user's entitlements and restricts results accordingly, both by filtering the candidate set before search and by re-verifying permissions before content enters the context window.

## Knowledge Freshness

The lag between a change in a source system and that change being reflected in retrievable content. Freshness is a service-level property of a retrieval platform and should be measured and published per source.

---

# 4. Agents and Tools

## Agent

A system that pursues a goal over multiple steps by deciding its own sequence of actions, invoking tools, observing results and revising its approach, within an explicitly bounded set of permissions, steps and cost.

The distinguishing property is that the sequence of steps is decided at runtime rather than fixed at design time.

## Workflow

A predetermined sequence of steps, in which a model may perform individual steps but does not decide the sequence.

Workflows are preferable to agents wherever the sequence is genuinely known in advance: they are cheaper, more testable and easier to govern.

## Tool

A capability the platform exposes for an agent to invoke — an API call, a query, a calculation, an action in a business system — defined by an explicit contract covering inputs, outputs, permissions, side effects and reversibility.

## Tool Grant

The specific set of tools a given agent is permitted to invoke in a given context, scoped to the entitlements of the human on whose behalf the agent acts.

## Planning

The decomposition of a goal into an ordered set of intended steps before execution begins.

## Reflection

An agent's evaluation of its own intermediate output, used to detect errors and revise its approach before producing a final result.

## Reviewer

A separate evaluating component — model, rule set or agent — that assesses a worker agent's output against accuracy, policy and completeness criteria before the result is released.

Independence is the point: an agent reviewing itself shares its own blind spots.

## Human-in-the-Loop (HITL)

An architecture in which defined classes of action pause for explicit human approval before execution, with the approval recorded in the audit trail.

## Orchestrator

The component that assigns work across multiple agents, sequences execution, coordinates communication, tracks progress, handles failure and enforces policy.

## Memory

Information an agent retains beyond a single model invocation. Four distinct kinds are used in these documents:

| Kind | Scope | Lifetime |
|------|-------|----------|
| **Working memory** | The current task | The task |
| **Conversation memory** | The current session | The session |
| **Knowledge memory** | Retrieved enterprise knowledge | External, per retrieval |
| **Long-term memory** | Durable learned facts and preferences | Persistent, governed |

Long-term memory carries the same data-governance obligations as any other retained personal or business data.

## Step Budget

The maximum number of reasoning or tool-execution cycles an agent may perform before terminating. A required control: an agent without one is an unbounded process.

---

# 5. Governance, Security and Safety

## Governance

The set of policies, controls, approvals and records that determine what AI systems in an organisation are permitted to do, and that demonstrate afterwards what they did.

## Policy

A machine-evaluable rule determining whether a given action is permitted for a given identity in a given context.

Policy is configuration, not code: it is authored, versioned and changed without redeploying the runtime.

## Policy Decision Point (PDP)

The single service that evaluates policy and returns a decision. Centralised so that decisions are consistent.

## Policy Enforcement Point (PEP)

A location in the execution path that requests a decision and enforces it — model selection, knowledge access, tool execution, output filtering, human approval.

There are many enforcement points and one decision point.

## Guardrail

A runtime control that constrains model or agent behaviour by inspecting, filtering, blocking or modifying inputs and outputs — for example, blocking disallowed content, redacting sensitive data or preventing an out-of-scope action.

A guardrail acts at runtime on a single request. A [policy](#policy) states what is permitted; a guardrail is one mechanism that enforces it. An [evaluation](#evaluation) measures behaviour across many requests. The three are frequently conflated and are not interchangeable.

## Prompt Injection

An attack in which instructions embedded in input or in retrieved content cause a model to act contrary to its intended instructions.

*Indirect prompt injection* is the variant in which the malicious instruction arrives through content the system itself retrieved, rather than from the user.

## Retrieval Poisoning

The insertion of malicious or misleading content into an indexed knowledge source, so that it is later retrieved and treated as authoritative.

## Blast Radius

The maximum extent of damage an action can cause if it executes incorrectly or maliciously — the property that permission scoping, tool grants and human approval gates exist to limit.

## Audit Trail

An immutable, searchable record of who initiated a request, which policies were evaluated, which model was used, which knowledge was accessed, which tools executed, whether human approval occurred, and what was returned.

## Risk Tier

A classification assigned to an AI use case that determines the controls applied to it — evaluation rigour, approval requirements, human oversight and monitoring intensity.

## Responsible AI

The organisational practice of assessing and managing AI systems for fairness, transparency, accountability, contestability and harm to people affected by their outputs.

---

# 6. Evaluation

## Evaluation

The systematic measurement of AI system behaviour against defined criteria, across a defined dataset or traffic sample, producing comparable results over time.

## Golden Dataset

A curated, version-controlled set of inputs with expected outputs or acceptance criteria, used as the stable basis for offline evaluation and regression detection.

Production failures should be added to it; otherwise the same defect recurs after every change.

## Offline Evaluation

Evaluation performed against a fixed dataset before deployment.

## Online Evaluation

Evaluation performed against real production traffic, typically on a sample, after deployment.

## Groundedness

The degree to which a response is supported by the retrieved context supplied to the model.

An ungrounded response may still be factually true — it is simply not derived from the evidence provided, and therefore cannot be verified from the citations offered.

## Faithfulness

The degree to which a response accurately represents the source material it draws on, without distortion, omission of material qualification, or unsupported inference.

Groundedness asks *is it in the context?* Faithfulness asks *does it represent the context correctly?* A response can be grounded and unfaithful.

## Hallucination

Content asserted by a model that is not supported by the supplied context or by fact. In enterprise systems, measured through groundedness and faithfulness rather than as a single count.

## Relevance

The degree to which retrieved content is pertinent to the query. A retrieval property, measured separately from response quality.

## Precision and Recall

For retrieval: *precision* is the proportion of retrieved items that are relevant; *recall* is the proportion of relevant items that were retrieved. Enterprise retrieval usually needs both, reported at a defined cut-off.

## LLM-as-a-Judge

The use of a language model to score outputs against a rubric. Scalable but requires its own validation against human judgement, and its own version control — a change of judge model changes the scores.

## Regression

A measurable decline in a quality metric relative to the current production baseline, caused by a change to a model, prompt, retrieval configuration or tool.

## Drift

A change in system behaviour or input distribution over time without a corresponding change to the system, arising from changed data, changed usage or a changed model endpoint.

## Benchmark

A standard task set used to compare options — models, retrieval strategies, agent designs or platforms — under controlled conditions.

## Scorecard

A consolidated view of a system's results across all evaluation dimensions, intended for a decision-making audience rather than an engineering one.

---

# 7. Operations

## Observability

The property of a system whose internal behaviour can be understood from its emitted telemetry — logs, metrics and traces — without modifying it.

## Trace

The end-to-end record of a single request across every component it touched, including retrieval calls, model invocations, tool executions and policy decisions.

## Cost Attribution

The assignment of token, compute and infrastructure cost to a responsible application, team or business unit.

Without attribution, AI cost is a platform problem; with it, it is a product decision.

## Fallback

A predefined alternative path — an alternative model, a cached response, a degraded mode or a human handoff — taken when the primary path fails or breaches a threshold.

## Tenancy

The isolation boundary separating one consuming organisation, business unit or application from another, across data, configuration, quota and audit.

---

# Alphabetical Index

Agent · AI Runtime · Audit Trail · Benchmark · Blast Radius · Capability · Chunk · Citation · Context · Context Engineering · Context Window · Control Plane · Cost Attribution · Data Plane · Drift · Embedding · Enterprise AI Platform · Evaluation · Faithfulness · Fallback · Golden Dataset · Golden Path · Governance · GraphRAG · Grounding · Groundedness · Guardrail · Hallucination · Human-in-the-Loop · Hybrid Retrieval · Knowledge Freshness · Knowledge Graph · LLM-as-a-Judge · Memory · Model Gateway · Observability · Offline Evaluation · Online Evaluation · Orchestrator · Planning · Policy · Policy Decision Point · Policy Enforcement Point · Precision and Recall · Prompt · Prompt Injection · Prompt Template · Provenance · RAG · Reference Architecture · Reflection · Regression · Relevance · Reranking · Responsible AI · Retrieval Poisoning · Reviewer · Risk Tier · Scorecard · Security-Aware Retrieval · Step Budget · Tenancy · Token · Tool · Tool Grant · Trace · Vector RAG · Workflow

---

# Terminology Conventions

These documents follow a small number of conventions deliberately:

- **Capability, not product.** Architectural discussion names capabilities; product names appear only as examples of implementations.
- **Agent implies runtime-decided steps.** A fixed sequence is called a workflow, even when a model performs each step.
- **Policy decides, guardrails enforce, evaluation measures.** These three terms are not used interchangeably.
- **Groundedness and faithfulness are distinct.** Both are reported; neither is called *accuracy*.
- **British English spelling** is used throughout, except where a term is a proper noun or an established standard title.

---

# Related Documents

- **01 – Enterprise AI Architecture Principles**
- **02 – AI Platform Capability Model**
- **03 – Enterprise RAG & GraphRAG Patterns**
- **04 – Enterprise Agentic AI Design Patterns**
- **05 – Enterprise AI Evaluation Framework**
- **06 – Enterprise AI Governance & Security**
- **10 – References & Further Reading**

---

# Version History

| Version | Date | Description |
|----------|------|-------------|
| 1.0 | August 2026 | Initial public release |
