# Enterprise AI SDK — Design Document

**Version:** 1.0
**Status:** Implemented
**Component:** Client library (Spring Boot Starter)
**Platform position:** Application tier of the Enterprise AI Platform

---

## 1. Purpose

Application teams need to use large language models. Left to themselves, each team integrates a vendor SDK directly. The result, repeated across an organisation, is:

- vendor API keys distributed to every application and every CI pipeline
- model names hard-coded in dozens of repositories, so changing the default model becomes a company-wide migration
- retry, timeout and error handling reimplemented inconsistently, usually incorrectly
- no consistent way to answer "what is this costing us, and who is spending it"
- prompts embedded in application code, so a prompt fix requires a production release
- guardrails, approval gates and budget caps applied by whichever teams remembered

The Enterprise AI SDK removes that duplication. Application teams depend on one artifact and call one interface. Everything else is supplied by the platform.

**Before:**

```java
OpenAIClient client = new OpenAIClient(System.getenv("OPENAI_API_KEY"));
// ~200 lines: retry loop, timeout handling, trace headers, token counting,
// cost calculation, prompt template, JSON parsing, error translation, logging
```

**After:**

```java
ChatResponse response = enterpriseAI.chat(
        ChatRequest.builder().promptId("customer-summary").build());
```

---

## 2. Architectural position

The SDK is one tier of a three-tier platform. Its correctness depends on what it does **not** do.

```
┌──────────────────────────────────────────────────────────────────────┐
│  APPLICATION TIER                                                    │
│                                                                      │
│   ┌────────────────┐  ┌────────────────┐  ┌────────────────┐         │
│   │ retail-        │  │ claims-        │  │ code-review-   │         │
│   │ dashboard      │  │ assistant      │  │ bot            │         │
│   └───────┬────────┘  └───────┬────────┘  └───────┬────────┘         │
│           │                   │                   │                  │
│           └───────────────────┴───────────────────┘                  │
│                               │                                      │
│                   ┌───────────▼────────────┐                         │
│                   │  ENTERPRISE AI SDK     │  ← this document        │
│                   │  (Spring Boot Starter) │                         │
│                   │                        │                         │
│                   │  identity · auth       │                         │
│                   │  retry · breaker       │                         │
│                   │  error mapping         │                         │
│                   │  streaming · binding   │                         │
│                   │  metrics · cost capture│                         │
│                   └───────────┬────────────┘                         │
└───────────────────────────────┼──────────────────────────────────────┘
                                │  HTTPS / mTLS
                                │  POST /v1/chat, /v1/chat/stream
┌───────────────────────────────▼──────────────────────────────────────┐
│  AI EXECUTION PLANE (DATA PLANE)                                     │
│                                                                      │
│   ┌──────────────────────────────────────────────────────────┐       │
│   │  ENTERPRISE AI RUNTIME SERVICE                           │       │
│   │  prompt resolution · retrieval orchestration             │       │
│   │  guardrail execution · budget enforcement                │       │
│   │  approval orchestration · evaluation · response cache    │       │
│   │  usage reporting · routing-policy execution              │       │
│   └───────────────────────────┬──────────────────────────────┘       │
│                               │                                      │
│   ┌───────────────────────────▼──────────────────────────────┐       │
│   │  MODEL GATEWAY                                           │       │
│   │  vendor credentials · wire-format adapters · failover    │       │
│   │  provider selection · rate limiting                      │       │
│   │  price catalog · token accounting                        │       │
│   └───────────────────────────┬──────────────────────────────┘       │
└───────────────────────────────┼──────────────────────────────────────┘
                                │
        ┌───────────┬───────────┼───────────┬───────────┐
        ▼           ▼           ▼           ▼           ▼
     OpenAI     Anthropic    Gemini      Bedrock     Self-hosted
                                                     (vLLM / Ollama)
```

The execution plane holds no authoritative state of its own. **It is
intentionally disposable: any instance can be replaced without loss of
configuration, because all authoritative state resides in the Control Plane or
in enterprise data stores.** Scaling out, rolling a deployment, losing a node or
rebuilding a region is therefore a capacity event rather than a data-recovery
one.

Prompts, model profiles, routing policy, guardrail policy and budgets are owned
and versioned by a separate control plane, and published to the Runtime Service
as approved configuration:

```
┌──────────────────────────────────────────────────────────────────────┐
│  AI CONTROL PLANE (MANAGEMENT PLANE)           (authoritative state)  │
│                                                                      │
│   prompt registry · model registry · routing-policy registry         │
│   guardrail-policy registry · application and use-case registry      │
│   budget and quota configuration · evaluation registry · audit       │
│                                                                      │
│   backed by: prompt-management-service · guardrail-service           │
│              policy-service                                          │
└───────────────────────────────┬──────────────────────────────────────┘
                                │  approved, versioned configuration
                                │  (published to a runtime config cache)
                                ▼
                    ENTERPRISE AI RUNTIME SERVICE
                       consumes; does not own
```

The split is the same one Kubernetes draws between its control plane and the
kubelets that act on it, and the one Istio draws between istiod and the Envoy
sidecars. Configuration is authored, approved and versioned in one place, and
read from a cache by the components on the request path. Those components stay
available while the management plane is being deployed to, and an operator can
change behaviour without a release anywhere.

This split matters operationally. If the Runtime Service were also the system of
record, then approving a prompt, changing a routing policy and serving live
traffic would share a failure domain and a release cycle. Keeping the registries
in the control plane means the request path reads a cache and stays available
even while the management plane is being deployed to — and it keeps approval,
versioning and audit out of a latency-sensitive service.

### 2.1 Why provider adapters are not in the SDK

An earlier draft of this SDK contained `AnthropicProvider`, `OpenAiCompatibleProvider` and `GoogleGeminiProvider` — HTTP adapters speaking each vendor's wire format. That design was wrong, and the reason is worth stating plainly.

If provider adapters live in the client library, then:

| Event | Consequence |
|---|---|
| A vendor changes its wire format | Every application must upgrade the SDK and redeploy |
| An API key is rotated or leaked | The key exists in every application's configuration and secret store |
| The organisation adds a new provider | Every application needs a new SDK version to reach it |
| A model is deprecated | The migration is coordinated across every consuming team |
| A team pins an old SDK version | That team silently keeps using a deprecated model |

Moving adapters behind the Model Gateway makes each of these a **single-service change**. The gateway is the only component holding vendor credentials, the only one that needs a new release when a vendor changes, and the only place a model migration has to happen.

This is the same reasoning that puts database drivers behind a data access service rather than in every application, and it is the difference between a platform and a shared utility library.

### 2.2 Responsibility boundaries

| Concern | Owner | Rationale |
|---|---|---|
| Prompt registry, model registry, routing-policy registry, guardrail-policy registry, budget and quota configuration, application and use-case registry, approval and audit | **AI Control Plane** | Authoritative, versioned, approvable state. Changing it must not require deploying anything on the request path |
| Prompt resolution, retrieval orchestration, guardrail execution, budget enforcement, approval orchestration, evaluation, response cache, usage reporting, routing-policy execution | **Runtime Service** | Executes against approved configuration; owns none of it |
| Vendor credentials, wire formats, provider and model selection, failover, rate limiting, price catalog, token accounting | **Model Gateway** | One rotation, one migration, one blast radius |
| Request identity, authentication to the platform, retry, circuit breaking, error mapping, streaming, structured binding, client metrics | **SDK** | Per-process concerns that can only live in the caller |
| Business logic, which prompt and profile to reference, what to do with the answer | **Application** | The only thing a product team should be writing |

The distinction between the first two rows is the one most often collapsed, and
collapsing it is expensive: if the service serving live traffic is also the
system of record for prompts and policy, then approving a prompt and answering a
customer share a deployment, a database and an outage.

---

## 3. Module structure

```
enterprise-ai-sdk
├── sdk-core             no Spring Boot dependency; usable outside Boot
│   ├── api/             EnterpriseAIClient, ChatRequest, ChatResponse, StreamChunk,
│   │                    TokenUsage, CostEstimate, exception hierarchy
│   ├── client/          RuntimeServiceClient, StreamingClient, RuntimeProtocol,
│   │                    DefaultEnterpriseAIClient
│   ├── config/          SDKConfiguration
│   ├── auth/            CredentialProvider, AuthenticationInterceptor
│   ├── tracing/         TracingInterceptor
│   ├── resilience/      RetryPolicy
│   ├── error/           ErrorMapper
│   ├── structured/      StructuredOutputBinder
│   ├── context/         RequestContext, RequestContextHolder
│   └── observability/   AIMetrics
├── sdk-autoconfigure    EnterpriseAIProperties, EnterpriseAIAutoConfiguration,
│                        OAuth2CredentialsConfiguration
├── sdk-starter          dependency aggregation only
└── examples/
    └── customer-service reference application
```

`sdk-core` deliberately has no dependency on Spring Boot, only on `spring-web` for its HTTP client. A batch job or a plain Java service can construct the client directly. Auto-configuration is a convenience, not a requirement.

---

## 4. Component design

### 4.1 `EnterpriseAIClient`

The entire public API is three methods:

```java
ChatResponse chat(ChatRequest request);
Flux<StreamChunk> stream(ChatRequest request);
<T> T chat(ChatRequest request, Class<T> responseType);
```

The interface is intentionally small. Everything configurable is expressed on `ChatRequest` rather than as overloads, so adding a capability never breaks the interface or forces a new method on every implementation.

### 4.2 `ChatRequest`

An immutable builder-constructed value object.

A request must carry an instruction the platform can act on: either a **prompt reference** (`promptId`) or **literal prompt text** (`prompt`), alongside any runtime variables and user input. In governed production use cases the application supplies a `promptId` plus variables and the end user's message; the Runtime Service resolves the approved prompt version and composes the final prompt. Literal text remains available for ad hoc and low-risk calls, and for teams migrating an existing integration before their prompts are onboarded to the registry.

`prompt` and `promptId` are mutually exclusive, because they are two ways of saying the same thing — where the instruction comes from. **User input is not one of them.** It travels separately, as `variable(...)` values or as `Message` turns in `history`, so the governed shape composes naturally:

```java
ChatRequest.builder()
        .promptId("customer-qa")             // approved template, resolved server-side
        .variable("customerId", customerId)  // runtime variables
        .addMessage(Message.user(question))  // end user input
        .build();
```

That separation is what lets the platform treat the operator-authored template and the user-supplied content differently — which is a precondition for prompt-injection defence, not merely a modelling preference.

Notably absent: any way to name a provider or a model. A caller selects a **model profile** (`enterprise-chat`, `cheap-batch`, `sovereign-only`), which is an operator-owned policy. This is what makes "switch the default model" a configuration change rather than a code change.

### 4.3 `ChatResponse`

Carries the answer plus the governance metadata the platform recorded: provider, model, resolved prompt version, token usage, cost, cache status, evaluation score, latency and the full request context.

`evaluationScore` is nullable by design. A response that carries no score has not necessarily gone unevaluated — safety-critical checks that run inline block a failing response before it reaches the caller at all, and expensive quality scoring is usually asynchronous or sampled. Callers read a score when one is present; they must not infer anything from its absence.

Cost is `BigDecimal`, not `double`. These values aggregate into per-tenant chargeback; binary floating-point drift across millions of calls is not acceptable in a figure a finance team will act on.

### 4.4 `RuntimeServiceClient` and `StreamingClient`

Two transports, one protocol, deliberately separated because they have different lifetime characteristics:

| | Blocking | Streaming |
|---|---|---|
| Read timeout | Applied (`request-timeout`) | **None** |
| Reason | A hung call must not hold a request thread indefinitely | A stream may legitimately pause between tokens; a read timeout would sever healthy streams mid-answer |
| Cancellation | Timeout | Subscriber cancels |

Both build their payload through the same `PayloadFactory`, so a flag honoured on `chat` cannot silently be dropped on `stream`.

### 4.5 `RuntimeProtocol`

The wire contract between SDK and Runtime Service, kept in a single file because it is an interface between two independently deployed components and should be readable at once.

Response types are tolerant readers (`@JsonIgnoreProperties(ignoreUnknown = true)`). The SDK is the component that lags — applications upgrade slowly — so it must accept fields a newer runtime service adds.

### 4.6 `ErrorMapper`

Translates HTTP status and platform error bodies into a typed exception hierarchy:

| Platform error | Exception | Retryable |
|---|---|---|
| `budget_exceeded` | `BudgetExceededException` | No |
| `guardrail_violation` | `GuardrailViolationException` | No |
| `approval_required` / `approval_rejected` | `ApprovalRequiredException` | No |
| `rate_limited` | `RateLimitExceededException` | No |
| `provider_error` | `ProviderException` | Per the gateway's verdict |
| unclassified 5xx, transport failure | `RuntimeServiceException` | Yes |

The retryable/non-retryable split is the single most important decision in this class. **Policy rejections are never retried.** A refused budget will refuse identically three times; retrying it triples load during exactly the incident that exhausted the budget.

Error bodies that are not JSON — a proxy's HTML error page, a truncated response — fall back to status-code classification rather than failing to produce an exception at all.

### 4.7 `RetryPolicy`

Resilience4j `Retry` composed with a `CircuitBreaker`, with two non-obvious choices:

- **Exponential backoff with jitter.** Without randomisation, every instance in a fleet retries in lockstep and recreates the spike that caused the failure.
- **Breakers are scoped per operation.** Streaming failures must not open the breaker for blocking calls.
- **Policy rejections are excluded from the breaker's failure rate.** A refused budget says nothing about the runtime service's health; counting it would open the breaker for healthy traffic.

### 4.8 `AuthenticationInterceptor` and `TracingInterceptor`

Both are Spring `ClientHttpRequestInterceptor`s, applied to both transports.

Authentication supports three schemes — none, static API key, OAuth2 client credentials — behind one `CredentialProvider` interface, so the scheme is a configuration change. OAuth2 support lives in a separate auto-configuration class so Spring Security remains an optional dependency. mTLS is configured one layer lower on the HTTP client's SSL bundle and composes with any of the header schemes.

Tracing propagates two things:

- W3C `traceparent`, so an AI call appears in the same trace waterfall as the database query beside it. An existing header is never overwritten — doing so would sever the call from its parent span.
- `X-Enterprise-AI-*` headers carrying application, use case, environment, region, tenant, user and session.

That second set is what makes spend attributable to a team six months later. It is also the piece most reliably forgotten when teams call vendor SDKs directly.

### 4.9 `StructuredOutputBinder`

Derives a JSON schema from a Java record or bean by reflection, caches it per type, and binds the response back.

The schema is **sent to the platform**, not described in prose inside the prompt. A schema the gateway can hand to a provider's structured-output mode is enforced during generation. "Please reply with JSON matching this shape" is a request the model is free to ignore — usually at 3am, on the request that mattered.

Binding is lenient about Markdown code fences. Models emit them even when instructed not to; failing a request over three backticks is pedantry, not rigour.

### 4.10 `AIMetrics`

Five meters, tagged by application, use case, environment, region, provider, model and outcome:

`enterprise.ai.request.duration` · `enterprise.ai.requests` · `enterprise.ai.tokens` · `enterprise.ai.cost` · `enterprise.ai.evaluation.score`

User, session and tenant identifiers are **excluded from tags**. They are unbounded; putting them on a time series is how a monitoring bill overtakes the AI bill. They travel on traces and the platform's usage ledger, where high-cardinality data belongs.

Streamed calls report the same meters as blocking calls, because the terminal `StreamChunk` carries usage and cost. An SDK that exposes only text deltas leaves every streaming feature invisible to chargeback.

---

## 5. Request lifecycle

```
Application
    │  ai.chat(request)
    ▼
DefaultEnterpriseAIClient
    │  1. build RequestContext  (trace id, request id, application,
    │                            use case, environment, region,
    │                            tenant, user, session, tags)
    │  2. bind to thread + SLF4J MDC
    ▼
RetryPolicy
    │  3. circuit breaker gate  → fail fast if open
    │  4. retry loop            → only for retryable failures
    ▼
RuntimeServiceClient
    │  5. build wire payload    (schema derived if responseType set)
    ▼
TracingInterceptor  → traceparent + X-Enterprise-AI-* headers
AuthenticationInterceptor → platform credential
    │
    ▼  HTTPS / mTLS
Runtime Service
    │  prompt resolution → retrieval → guardrails → budget check
    │  → approval gate → routing policy → Model Gateway → provider
    │  → evaluation → usage ledger
    ▼
RuntimeServiceClient
    │  6. non-2xx → ErrorMapper → typed exception
    │  7. 2xx     → map usage, cost, provider, model, prompt version
    │  8. bind structured output if requested
    ▼
DefaultEnterpriseAIClient
    │  9. record metrics (success or failure)
    │ 10. restore prior context
    ▼
Application receives ChatResponse
```

Context is established **first**, before any network call, so a failure that never reaches the platform is still attributable to an application and use case. Metrics are recorded on both paths, so failures are counted rather than silently missing — the usual reason a dashboard shows a suspiciously perfect success rate.

---

## 6. Configuration

```yaml
enterprise-ai:
  application:
    id: retail-customer-service      # required
  use-case: customer-summary
  environment: production
  region: australia
  model-profile: enterprise-chat     # a policy name, never a model name

  runtime-service:
    url: https://ai-runtime.internal # required
    connect-timeout: 5s
    request-timeout: 60s
    ssl-bundle: enterprise-ai-mtls   # optional; enables mTLS

  auth:
    type: oauth2                     # none | api-key | oauth2
    client-registration-id: enterprise-ai

  resilience:
    max-attempts: 3
    initial-backoff: 250ms
    backoff-multiplier: 2.0
    circuit-breaker:
      enabled: true
      failure-rate-threshold: 50
      wait-duration: 30s

  rag:
    enabled: false
  evaluation:
    enabled: true
  observability:
    enabled: true

  tags:
    business-unit: retail
    cost-centre: cc-4417
```

Two properties are mandatory: the application id and the runtime service URL. Everything else has a defensible default.

The auto-configuration **fails fast** when either is missing. Refusing to start is better than discovering at 3am that every AI call has been going nowhere.

Every bean is `@ConditionalOnMissingBean`, so a deployment that needs different behaviour replaces one bean rather than abandoning the starter.

---

## 7. Failure modes and their handling

| Failure | Handling |
|---|---|
| Runtime service unreachable | Retried with jittered exponential backoff; breaker opens under sustained failure |
| Runtime service returns 5xx | Retried; counted toward the breaker |
| Budget exceeded | `BudgetExceededException`, not retried, not counted toward the breaker |
| Guardrail block | `GuardrailViolationException` with every reason preserved |
| Approval pending or rejected | `ApprovalRequiredException` carrying the approval id, distinguishing pending from rejected |
| Provider failure upstream | `ProviderException` carrying the gateway's own retryable verdict |
| Malformed platform response | `RuntimeServiceException`, **not** retryable — deploy skew, not a transient fault |
| Model output fails schema binding | `StructuredOutputException` retaining the raw text for diagnosis |
| Mid-stream platform error | Mapped to the same typed exception a blocking call would have thrown |
| Stream ends without a final event | Synthetic terminal chunk, so subscribers see a well-formed end rather than silence |
| Circuit breaker open | Immediate `RuntimeServiceException`; no load added to a failing service |

---

## 8. Testing strategy

| Level | Scope | Mechanism |
|---|---|---|
| Unit | Error mapping, schema derivation and binding, retry and breaker behaviour | JUnit 5, AssertJ |
| Component | Wire protocol, headers, identity propagation, metrics, streaming | MockWebServer, `SimpleMeterRegistry`, Reactor `StepVerifier` |
| Auto-configuration | Bean wiring, property binding, fail-fast behaviour, user-bean back-off | `ApplicationContextRunner` |
| Integration | Real network hop, real HTTP client, real headers | Testcontainers (WireMock), tagged `integration` |

47 unit and component tests run in the default build. Integration tests are tagged and run under the `integration-tests` profile, keeping the inner loop fast for developers without a container runtime.

Tests assert on **behaviour that matters operationally**, not on implementation detail: that a policy rejection is sent exactly once, that a streamed call records the same cost meters as a blocking one, that a breaker opens for one operation without affecting another, that the SDK tolerates fields a newer runtime service adds.

---

## 9. Design decisions, restated

| Decision | Alternative rejected | Reason |
|---|---|---|
| Provider adapters behind the gateway | Adapters in the SDK | A vendor migration must not enter every application's release cycle |
| Model *profiles*, never model names | Model name on the request | Routing is operator policy, not application code |
| Prompt ids resolved server-side | Prompts in application code | Prompt fixes must not require a production release |
| `BigDecimal` for cost | `double` | These figures reach a finance team |
| Policy failures never retried | Uniform retry | Retrying a refused budget multiplies load during an incident |
| Policy failures excluded from breaker | Count all failures | A refused budget says nothing about service health |
| No read timeout on streams | Uniform timeout | A read timeout severs healthy streams mid-answer |
| Bounded metric tags only | Tag by user and tenant | Unbounded cardinality is a self-inflicted outage |
| Tolerant JSON reading | Strict schema | The client lags the server; it must be the tolerant party |
| Fail fast on missing config | Lazy failure | Silent misconfiguration is discovered at the worst time |

---

## 10. Extension points

| To change | Replace |
|---|---|
| How the application authenticates | `CredentialProvider` bean |
| What identity is propagated | `TracingInterceptor` bean |
| Retry and breaker behaviour | `RetryPolicy` bean |
| Error classification | `ErrorMapper` bean |
| Schema derivation | `StructuredOutputBinder` bean |
| Transport (e.g. gRPC) | `RuntimeServiceClient` / `StreamingClient` beans |

Each is a single `@ConditionalOnMissingBean` away from being overridden without forking the SDK.

---

## 11. Out of scope

Explicitly the responsibility of other platform components, and deliberately not implemented here.

**Model Gateway** — `ModelProvider`, `AnthropicProvider`, `OpenAIProvider`, `GoogleGeminiProvider`, `BedrockProvider`, `OllamaProvider`, `ProviderRouter`, `ModelFailoverService`, `VendorCredentialStore`, `AdmissionController`, `TokenMeter`

**AI Control Plane** — `PromptRegistry`, `ModelRegistry`, `RoutingPolicyRegistry`, `GuardrailPolicyRegistry`, `ApplicationRegistry`, `UseCaseRegistry`, `EvaluationRegistry`, `BudgetAndQuotaRegistry`

**Prompt Management Service** — `PromptRepository`, `PromptVersionService`, `PromptApprovalService`, `PromptLifecycleService`

**Guardrail Service** — `InputGuardrailEngine`, `OutputGuardrailEngine`, `GuardrailPolicyResolver`, `PromptInjectionDetector`, `PIIDetectionService`, `ContentSafetyService`

**Policy Service** — `PolicyEngine`, `RoutingPolicyResolver`, `BudgetPolicyResolver`, `ApprovalPolicyResolver`

**Runtime Service** — `RequestOrchestrator`, `PromptResolver`, `ContextBuilder`, `GuardrailExecutor`, `PolicyResolver`, `BudgetEnforcer`, `ApprovalCoordinator`, `EvaluationExecutor`, `ResponseCache`, `ModelGatewayClient`, retrieval corpora, agent orchestration

A note on that naming, because it encodes a real distinction. Components are
named for the **role they play**, not for the fact that they collaborate with
something:

| Component | Collaborator | Why the name |
|---|---|---|
| `PromptResolver` | runtime config cache (in-process) | Resolves a prompt id to an approved version. No network hop; calling it a client would imply latency and a failure mode it does not have |
| `PolicyResolver` | runtime config cache (in-process) | Same — routing and budget policy are read from published configuration |
| `ContextBuilder` | retrieval store | Orchestrates retrieval and composes context; the store access is an implementation detail it owns |
| `GuardrailExecutor` | guardrail-service | Executes the guardrail stage. It holds a thin remote client internally, but its role in the orchestration is execution |
| `BudgetEnforcer` | usage store | Enforces a decision, rather than fetching one |
| `ApprovalCoordinator` | approval workflow | Coordinates a human-in-the-loop pause and resume |
| `EvaluationExecutor` | evaluation service | Runs the evaluation stage according to policy: lightweight or safety-critical checks — schema and citation validation, deterministic business rules, groundedness gates on high-risk use cases — execute synchronously and can block a response; expensive quality scoring runs asynchronously or on a sample |
| `ModelGatewayClient` | **Model Gateway** | Genuinely a separate deployable on the other side of a network boundary. `Client` is retained here deliberately — it is the one place the suffix carries information |

Naming every collaborator `*Client` would flatten that distinction and make an
in-process cache lookup read like a remote call — which is precisely the
confusion that leads to timeouts, retries and circuit breakers being wrapped
around things that need none of them.

> **Deferred to the Runtime Service design.** The orchestrator should not call
> `ModelGatewayClient` directly. Fronting it with an `InferenceExecutor` gives
> one seam behind which streaming, synchronous, asynchronous, batch, tool-calling
> and agent inference can each be added without the orchestrator changing shape.
> That decomposition belongs in the Runtime Service document; it is noted here
> only so the boundary this SDK depends on — one protocol, one gateway — is not
> mistaken for the whole of the runtime's internal structure.

The SDK's only contact with any of the above is through **references** on the
request (`promptId`, `modelProfile`, `agentId`) and **typed outcomes** on the
response — `GuardrailViolationException`, `BudgetExceededException`,
`ApprovalRequiredException`. An in-memory prompt registry or guardrail
implementation may exist as a *test fixture for the Runtime Service*; it is
never a production SDK component.

A useful check when reviewing a change to this SDK: if a class would let an
application change what a policy *means*, rather than merely name the policy it
wants, it belongs on the other side of the boundary.
