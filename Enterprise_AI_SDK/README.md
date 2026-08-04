# Enterprise AI SDK

A Spring Boot starter that application teams use **instead of** calling OpenAI, Anthropic, Gemini or Ollama directly.

```java
@Service
public class CustomerService {

    private final EnterpriseAIClient ai;   // one dependency, one interface

    public String summarise(String customerId, String notes) {
        return ai.chat(ChatRequest.builder()
                .promptId("customer-summary")
                .variable("customerId", customerId)
                .variable("notes", notes)
                .build()).content();
    }
}
```

Authentication, trace propagation, retries, circuit breaking, token and cost capture, prompt versioning, structured output, streaming and evaluation are all applied to that call. None of them appear in the code above.

---

## What this is, and what it deliberately is not

This SDK is a **client library**. It does not hold vendor credentials, choose models, store prompts, evaluate policy or run guardrails, and it speaks no provider's wire format. It submits an intent to the **Enterprise AI Runtime Service**, which executes prompt resolution, retrieval, guardrails, budget and routing against configuration owned by the **AI Control Plane**, then delegates model execution to the **Model Gateway**.

That boundary is the whole design:

| Concern | Owner | Why |
|---|---|---|
| Prompt registry, model registry, routing and guardrail policy, budgets, approval and audit | AI Control Plane (management plane) | Authoritative, versioned, approvable state — changing it must not deploy anything on the request path |
| Prompt resolution, retrieval, guardrail execution, budget enforcement, evaluation, caching | Runtime Service | Executes against approved configuration; owns none of it |
| Vendor API keys, wire formats, provider and model selection, failover, token accounting | Model Gateway | One rotation, one migration, one blast radius — not one per application |
| Identity, authentication, retries, error mapping, streaming, structured binding, metrics | **This SDK** | Per-process concerns that can only live in the caller |

An SDK that embedded provider adapters would put a vendor migration inside every application's release cycle. An SDK that embedded prompts or guardrails would let an application drift from — or simply bypass — the controls it is supposed to be under. Both belong on the far side of the boundary.

The SDK's only contact with platform policy is by **reference** (`promptId`, `modelProfile`, `agentId`) and by **typed outcome** (`GuardrailViolationException`, `BudgetExceededException`, `ApprovalRequiredException`).

---

## Modules

```
enterprise-ai-sdk
├── sdk-core            domain model, transport, resilience, error mapping, telemetry
├── sdk-autoconfigure   Spring Boot auto-configuration and @ConfigurationProperties
├── sdk-starter         the single dependency application teams add
└── examples/
    └── customer-service   chat, structured output, RAG, streaming, agent + approval
```

## Getting started

```xml
<dependency>
  <groupId>com.enterprise.ai</groupId>
  <artifactId>enterprise-ai-sdk-starter</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
```

```yaml
enterprise-ai:
  application:
    id: retail-customer-service
  use-case: customer-summary
  environment: production
  region: australia
  model-profile: enterprise-chat
  runtime-service:
    url: https://ai-runtime.internal
  auth:
    type: oauth2
    client-registration-id: enterprise-ai
```

That is the complete integration. `EnterpriseAIClient` is now injectable.

## Capabilities

| Capability | How a caller asks for it |
|---|---|
| Chat | `ai.chat("...")` |
| Managed prompt | `.promptId("customer-summary")` — resolved to a version at request time |
| Structured output | `.responseType(CustomerSummary.class)` — schema derived and enforced |
| Streaming | `ai.stream(request)` — terminal chunk carries usage and cost |
| Retrieval augmentation | `.ragQuery(question).ragTopK(5)` |
| Agent invocation | `.enableAgent("incident-investigator")` |
| Human approval gate | `.approvalReason("can issue credits")` |
| Model routing | `.modelProfile("cheap-batch")` — never a model name |
| Cost attribution | `response.cost()`, plus `enterprise.ai.cost` metrics |

## Authentication

| `enterprise-ai.auth.type` | Behaviour |
|---|---|
| `none` | No credential; local development, or deployments where mTLS *is* the credential |
| `api-key` | Static key or token from configuration or a secret store |
| `oauth2` | Client-credentials token, acquired and refreshed automatically |

mTLS is configured separately via `enterprise-ai.runtime-service.ssl-bundle`, and composes with any of the above.

## Observability

Every call emits `enterprise.ai.request.duration`, `enterprise.ai.requests`, `enterprise.ai.tokens`, `enterprise.ai.cost` and `enterprise.ai.evaluation.score`, tagged by application, use case, environment, region, provider and model.

User, session and tenant identifiers are **deliberately excluded from metric tags** — they are unbounded, and putting them on a time series is how a monitoring bill overtakes the AI bill. They travel on traces and the platform's usage ledger instead.

## Building

Java 21 and Maven 3.9. If you would rather not install them:

```bash
docker run --rm -v "$PWD":/w -v "$HOME/.m2":/root/.m2 -w /w \
  maven:3.9-eclipse-temurin-21 mvn verify
```

Integration tests use Testcontainers and are excluded from the default build:

```bash
mvn -Pintegration-tests verify
```

## Documentation

- [`docs/DESIGN.md`](docs/DESIGN.md) — architecture, component design, request lifecycle and the reasoning behind each boundary
- [`docs/Enterprise_AI_SDK_Design.docx`](docs/Enterprise_AI_SDK_Design.docx) — the same document in Word format
