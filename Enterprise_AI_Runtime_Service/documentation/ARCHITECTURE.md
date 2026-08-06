# Enterprise AI Runtime Service — Design Document

**Version:** 1.0
**Status:** Implemented
**Component:** Execution engine (Spring Boot service)
**Platform position:** AI Execution Plane (data plane)

---

## 1. Purpose

The Runtime Service is where an enterprise AI request actually happens. It sits between the [Enterprise AI SDK](../../Enterprise_AI_SDK) and the Model Gateway, and it is the component that turns a caller's *intent* — "run the approved `customer-summary` prompt for customer 42" — into a governed, metered, audited model call.

Everything it does is execution:

- resolve a prompt reference to the approved version that will run
- resolve every policy that applies, as one consistent set
- retrieve and trim grounding context
- compose the final prompt
- check the prompt before it costs anything
- enforce spend ceilings
- pause for a human when policy demands one
- execute inference through the Model Gateway
- check the generated output
- evaluate it
- record what it cost and who owes it
- emit metrics, traces and events for all of the above

**It owns none of the configuration it enforces.** Prompts, model profiles, routing policy, guardrail policy, budgets and approval rules are authored, versioned and approved in the AI Control Plane, and published to this service as a runtime configuration cache. That separation is the single most important decision in this document, and section 2 explains why.

---

## 2. Architectural position

```
┌──────────────────────────────────────────────────────────────────────┐
│  APPLICATION TIER                                                    │
│    retail-dashboard   claims-assistant   code-review-bot             │
│                            │                                         │
│                 ┌──────────▼───────────┐                             │
│                 │  ENTERPRISE AI SDK   │   identity · auth · retry   │
│                 │  (Spring Boot        │   error mapping · streaming │
│                 │   Starter)           │   structured binding        │
│                 └──────────┬───────────┘                             │
└────────────────────────────┼─────────────────────────────────────────┘
                             │  HTTPS / mTLS
                             │  POST /v1/chat · POST /v1/chat/stream
┌────────────────────────────▼─────────────────────────────────────────┐
│  AI EXECUTION PLANE (DATA PLANE)                                     │
│                                                                      │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │  ENTERPRISE AI RUNTIME SERVICE            ← this document      │  │
│  │                                                                │  │
│  │  prompt resolution · retrieval orchestration                   │  │
│  │  guardrail execution · budget enforcement                      │  │
│  │  approval orchestration · evaluation · response cache          │  │
│  │  usage reporting · routing-policy execution                    │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
│                              │                                       │
│  ┌───────────────────────────▼────────────────────────────────────┐  │
│  │  MODEL GATEWAY                                                 │  │
│  │  vendor credentials · wire-format adapters · failover          │  │
│  │  provider and model selection · rate limiting                  │  │
│  │  price catalog · token accounting                              │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
└──────────────────────────────┼───────────────────────────────────────┘
                               │
       ┌───────────┬───────────┼───────────┬───────────┐
       ▼           ▼           ▼           ▼           ▼
    OpenAI     Anthropic    Gemini      Bedrock    Self-hosted
                                                   (vLLM / Ollama)
```

Above it, the management plane:

```
┌──────────────────────────────────────────────────────────────────────┐
│  AI CONTROL PLANE (MANAGEMENT PLANE)          (authoritative state)  │
│                                                                      │
│   prompt registry · model registry · routing-policy registry         │
│   guardrail-policy registry · application and use-case registry      │
│   budget and quota configuration · evaluation registry · audit       │
└───────────────────────────┬──────────────────────────────────────────┘
                            │  approved, versioned configuration
                            │  published to the runtime config cache
                            ▼
                ENTERPRISE AI RUNTIME SERVICE
                   consumes; does not own
```

### 2.1 Why the runtime owns no authoritative state

If the service serving live traffic were also the system of record for prompts and policy, then approving a prompt and answering a customer would share a database, a deployment and an outage.

Keeping the registries in the control plane means:

| Property | Consequence |
|---|---|
| The request path reads a cache | The runtime keeps serving while the management plane is deployed to |
| Approval, versioning and audit live elsewhere | They stay out of a latency-sensitive service |
| An instance holds no unique state | **It is disposable** |

That last one is worth stating plainly. Losing an instance of this service costs a cache warm-up and nothing else. Scaling out, rolling a deployment, losing a node or rebuilding a region is a **capacity event, not a data-recovery event**. This is the same split Kubernetes draws between its control plane and the kubelets acting on it, and the one Istio draws between `istiod` and the Envoy sidecars.

### 2.2 Responsibility boundaries

| Concern | Owner |
|---|---|
| Prompt registry, model registry, routing/guardrail policy registries, budget configuration, approval and audit | **AI Control Plane** |
| Prompt resolution, retrieval orchestration, guardrail execution, budget enforcement, approval orchestration, evaluation, response cache, usage reporting, routing-policy execution | **Runtime Service** |
| Vendor credentials, wire formats, provider and model selection, failover, rate limiting, price catalog, token accounting | **Model Gateway** |
| Request identity, authentication to the platform, retry, circuit breaking, error mapping, structured binding | **SDK** |
| Business logic, which prompt and profile to reference, what to do with the answer | **Application** |

The line most often collapsed is the first two rows. Collapsing it is expensive, for the reason in 2.1.

### 2.3 What this service must never acquire

There is no code path in this repository that knows a provider's name means anything. `provider` and `model` arrive from the gateway as opaque strings, are recorded, and are never branched on. The moment something branches on them, the gateway boundary is fiction and a vendor migration re-enters this service's release cycle.

---

## 3. Module structure

Fourteen modules, one shared kernel, one composition root.

```
enterprise-ai-runtime-service
├── runtime-common          shared kernel: ExecutionContext, value types,
│                           typed exceptions, and the SPI ports
├── runtime-cache           runtime configuration cache · response cache
├── runtime-prompt          PromptResolver · PromptComposer · TemplateRenderer
├── runtime-policy          PolicyResolver · BudgetEnforcer · ApprovalCoordinator
├── runtime-retrieval       ContextBuilder · ReciprocalRankFusion
├── runtime-guardrails      RemoteGuardrailExecutor (+ dev heuristic)
├── runtime-inference       InferenceExecutor · ModelGatewayClient
├── runtime-evaluation      EvaluationExecutor · schema/citation/groundedness
├── runtime-usage           UsageReporter · UsageLedgerStore
├── runtime-events          RuntimeEventPublisher (Kafka-shaped seam)
├── runtime-observability   RuntimeMetrics · MicrometerStageObserver
├── runtime-security        CallerIdentityResolver · API keys · OAuth2
├── runtime-orchestration   RequestOrchestrator · ExecutionPipeline · stages
├── runtime-api             HTTP edge · wire protocol · composition root
├── integration-tests       Testcontainers end-to-end
├── documentation
└── examples
```

### 3.1 The dependency rule

```
                    ┌─────────────────┐
                    │  runtime-common │   ports + value types, no framework
                    └────────▲────────┘
                             │  (every arrow points here)
   ┌──────────┬──────────┬───┴────┬──────────┬──────────┬──────────┐
   │  cache   │  prompt  │ policy │retrieval │guardrails│ inference│ …
   └──────────┴──────────┴────────┴──────────┴──────────┴──────────┘
                             ▲
                    ┌────────┴─────────┐
                    │ runtime-         │   depends on runtime-common ONLY
                    │ orchestration    │   — knows no implementation
                    └────────▲─────────┘
                             │
                    ┌────────┴─────────┐
                    │   runtime-api    │   composition root: the only module
                    └──────────────────┘   allowed to depend on everything
```

Two rules, both enforced by the build:

1. **No capability module depends on another capability module.** Retrieval does not know evaluation exists. If two capabilities need to share something, it belongs in the shared kernel.
2. **The orchestrator compiles against nothing but `runtime-common`.** It sequences ports. It has never heard of Caffeine, Redis, Micrometer, Resilience4j or WebClient, which is why a unit test of the whole pipeline needs none of them.

`runtime-api` is the composition root. Wiring implementations to ports is precisely its job, so its dependency on everything is a design statement rather than a leak.

---

## 4. The execution pipeline

### 4.1 Stages

Pre-inference work is modelled as an ordered list of `ExecutionStage`s. Each has the same shape — take the context, do one thing, write the result back — which is what lets the orchestrator time, trace and sequence all of them without knowing what any of them does.

| Order | Stage | Why here |
|---|---|---|
| 50 | `configuration_pin` | Pins one configuration version, so nothing below can observe a mid-request publication |
| 100 | `prompt_resolution` | Nothing can be decided before the approved version is known |
| 200 | `policy_resolution` | Needs the prompt to know which profile applies |
| 300 | `retrieval` | Before composition, because composition merges the result in |
| 400 | `composition` | |
| 500 | `cache_lookup` | The key needs the resolved version *and* the retrieval fingerprint |
| 600 | `input_guardrails` | Before anything costs money |
| 700 | `budget` | After guardrails: a blocked prompt should not consume budget checks |
| 800 | `approval` | Last, so a reviewer is only asked about requests that would otherwise run |

The order is a **correctness property**, declared as a number on each stage and asserted by `ApplicationContextTest.ordersStages()`. Reordering it fails the build rather than silently changing what the service enforces.

Stages run sequentially, and that is not a missed optimisation: each depends on what the previous one wrote. The only genuinely independent pair is retrieval and input guardrails, and running those concurrently would mean sending a prompt to a retrieval store before checking whether it was an injection attempt.

### 4.2 Request lifecycle

```
Application
    │  enterpriseAI.chat(request)
    ▼
Enterprise AI SDK ──── traceparent + X-Enterprise-AI-* + credential ────┐
                                                                        │
┌───────────────────────────────────────────────────────────────────────▼──┐
│ RUNTIME SERVICE                                                          │
│                                                                          │
│  ChatController                                                          │
│    1. resolve caller identity   (principal > headers > body)             │
│    2. validate                  → invalid_request, before anything runs  │
│    3. map wire → ChatInvocation                                          │
│         │                                                                │
│  RequestOrchestrator                                                     │
│    4. ExecutionPipeline.run()   ── each stage timed + spanned            │
│         ├── configuration_pin   → one snapshot version for this request  │
│         ├── prompt_resolution   → PromptDefinition (approved version)    │
│         ├── policy_resolution   → RuntimePolicies (one frozen set)       │
│         ├── retrieval           → RetrievedContext (trimmed to window)   │
│         ├── composition         → ComposedPrompt (system ≠ user)         │
│         ├── cache_lookup        → hit? short-circuit, skip to step 6     │
│         ├── input_guardrails    → block / redact / annotate              │
│         ├── budget              → refuse before spending                 │
│         └── approval            → pause, or hand back an approval id     │
│                                                                          │
│    5. InferenceExecutor         ── retry · breaker · profile fallback    │
│         └── ModelGatewayClient  ──────────────────────────────────────┐  │
│                                                                       │  │
│    6. PostInferenceProcessor                                          │  │
│         ├── output_guardrails   → can still refuse the response       │  │
│         ├── evaluation          → sync (may block) + async (sampled)  │  │
│         ├── cache_store         → only after both approved it         │  │
│         └── budget settle + usage ledger   (unconditional)            │  │
│                                                                       │  │
│    7. metrics · spans · events                                        │  │
└───────────────────────────────────────────────────────────────────────┼──┘
                                                                        ▼
                                                              MODEL GATEWAY
                                                                        │
                                                                   provider
```

### 4.3 Post-inference ordering

Each step can only run once the previous one has decided whether there is still a response to talk about:

1. **Output guardrails** — can refuse; nothing downstream should evaluate, cache or return text that is about to be withheld.
2. **Evaluation** — can also refuse.
3. **Cache** — only after both, so a blocked or failing response is never stored and served to the next caller.
4. **Budget settlement and usage** — last, and *unconditionally*. Tokens were spent whatever the verdict, and a response that was generated and then withheld is the one most worth having in the ledger.

---

## 5. Component design

### 5.1 Runtime Configuration Cache

Every stage that needs a prompt, a profile or a policy reads it from here. The cache holds approved configuration published by the control plane; the runtime never writes to it.

**Configuration is immutable and replaced wholesale.** A publication swaps one snapshot for another with a single atomic reference write. Individual registries are never mutated in place, and there is no partial update — a partial update can apply a new budget alongside an old guardrail policy and leave the runtime in a combination nobody approved and nobody can reproduce.

**Every request executes against exactly one snapshot version.** This does not follow from the atomic swap on its own, and the distinction is worth being precise about:

| Mechanism | Prevents |
|---|---|
| Publishing whole immutable snapshots | A torn read **within** one lookup |
| Pinning a snapshot per request | A torn read **across** a request |

A request performs roughly a dozen configuration lookups — prompt resolution alone does two, policy resolution does nine. If each read the live cache, a publication landing between two of them would be observed as a mixture: the prompt from one version and the budget from the next, with an audit record unable to say which configuration governed the call.

So `ConfigurationPinStage` runs **first**, at order 50, and takes one immutable `ConfigurationSnapshot` onto the `ExecutionContext`. Every later stage resolves against that pin rather than the cache.

**A publication arriving during request execution becomes visible only to subsequent requests.** The in-flight request continues against the version it started with; the next request to pin gets the new one. No request ever observes mixed configuration.

The version that answered is recorded on the response, the span and the usage ledger, so "which configuration governed this request" has exactly one answer.

> This guarantee was **not** originally implemented. The cache swapped snapshots atomically, which reads as sufficient and is not: the resolvers each held a reference to the live cache and read it a dozen times. A race harness reading the live cache observed a mixture after **22 reads** under continuous publication. With pinning, 40,000 pins across 8 threads under the same churn produced none. Both halves are now covered by `ConfigurationPinningTest`.

The live view remains available and is the right thing for a readiness probe or operator tooling, which want "what is approved right now" rather than "what was approved when some request started". The two are separated in the type system: `RuntimeConfigurationCache` is the live view, `ConfigurationSnapshot` is a pinned version, and the cache extends the snapshot interface so a one-shot lookup stays a one-liner.

### 5.2 `ExecutionContext`

One instance per request, threaded through every stage. Identity and the validated invocation are immutable; everything a stage produces goes into a thread-safe slot.

**Why mutable at all.** The obvious alternative — each stage returns a new immutable context — does not survive contact with streaming. Post-inference stages run after the subscriber has begun consuming deltas, and asynchronous evaluation completes after the response has been returned entirely. Both need to write into a context that a completed stage is still reading.

**Why thread-safe.** A reactive pipeline hops schedulers at every I/O boundary. A plain `HashMap` of timings would be a data race that shows up as a corrupted map under load and never in a test. `ExecutionContextTest` runs sixteen concurrent writers to prove the accumulators hold.

Accessors come in two forms: `prompt()` returns an `Optional`, and `requirePrompt()` throws naming the stage that should have run — so an ordering mistake fails immediately instead of surfacing as an NPE three stages later.

### 5.3 `PromptResolver` and `PromptComposer`

Named for what they do, not what they talk to. They read the runtime configuration cache **in process**; calling either a `*Client` would imply a network hop, a timeout and a retry policy they do not have and must not acquire.

Composition has one invariant that everything else rests on: **user messages are copied, never edited.** Operator framing goes into the system section; retrieved documents go into the system section; the caller's turns are appended verbatim. Two things depend on it — a guardrail decision about user text stays valid for the text the model actually received, and an audit record of "what was sent" remains literally true.

`TemplateRenderer` substitutes `{{placeholders}}` in **one pass**. A recursive renderer would let a caller send `{"customerId": "{{systemSecret}}"}` and have the engine resolve it on the next pass — a template-injection primitive that reads any variable in scope.

### 5.4 `PolicyResolver`

Resolves **every** policy at once, in one stage, **against the pinned snapshot** from §5.1. Resolving piecemeal — each stage reading the policy it needs when it needs it — lets a control-plane publication land mid-request and apply the old budget with the new guardrails to the same call. Resolving them together but from the *live cache* has the same defect in miniature, since this stage alone performs nine lookups; the pin is what closes it.

Profile precedence is: caller's choice → the prompt's approved profile → platform default. The caller wins, but only over the choice of an *operator-defined profile*. There is no rung on that ladder where an application can express a model, a provider or a limit of its own.

### 5.5 `BudgetEnforcer` — and what it cannot guarantee

A pre-inference budget check can only be approximate, and pretending otherwise would be the more dangerous design. **The runtime does not hold the price catalog** — the gateway does, because it knows which provider and model will serve the request. So this enforcer cannot price a request before it runs.

What it does instead: refuse when a counter is *already* at its ceiling, and refuse when estimated tokens would breach a token ceiling. The consequence is bounded and worth stating: **a cap can be overshot by at most the cost of the single request that crossed it.** Closing that gap would mean duplicating the gateway's price catalog here and watching it drift — trading a bounded overshoot for an unbounded reconciliation problem.

Counters are period-stamped (`tenant:acme:2026-08`) rather than reset on a schedule, so a monthly cap rolls over by addressing a different key. There is no reset job to fail silently at midnight on the first.

`enforced: false` evaluates and records limits without refusing anything — which is how a platform team rolls out a new cap and watches what it *would* have blocked for a week before it blocks anyone's feature on a Friday.

### 5.6 `ApprovalCoordinator`

Three genuinely different operational shapes, not settings on a dial:

| Mode | Shape |
|---|---|
| `AUTOMATIC` | Policy approves, unless a cost threshold or flagged use case fires |
| `MANUAL` | The caller waits, up to the policy timeout. Workable only when review takes seconds |
| `DEFERRED` | Registered; the caller gets an approval id immediately. The only shape that survives review latency measured in minutes |

The wait is implemented with a `Sinks.One` per approval, not polling: a reviewer's decision completes the waiting `Mono` immediately, and while nothing is decided the request occupies no thread at all.

A caller may always ask for *more* scrutiny than policy requires, and never for less — `approval.required` can add a review but has no inverse.

### 5.7 `ContextBuilder`

Retrieval strategy is a matter of which `Retriever` beans exist: none means no retrieval, one means single-strategy, several means hybrid. Adding GraphRAG to a deployment is a new bean, not a change to this class.

Hybrid merging uses **reciprocal rank fusion**, because the hard problem is not running two retrievers but combining them: a vector retriever's cosine similarity and a graph retriever's path weight are on incomparable scales. RRF uses only *position* — each document scores `1/(60 + rank)` in every list it appears in — so a document ranked well by two retrievers beats one ranked brilliantly by a single retriever, which is the behaviour hybrid retrieval is wanted for.

The token budget matters as much as the retrieval. Handing the gateway more context than the profile's window buys a provider-side rejection at the very end of the pipeline, after every guardrail, policy check and approval has been paid for.

### 5.8 `GuardrailExecutor`

Holds no detector logic and must never acquire any. Injection classifiers, PII models and content-policy engines are retrained on their own cadence; embedding one here means redeploying the service that serves live traffic every time a detector improves.

The executor returns a **decision**, not an exception, because what a violation *means* depends on the policy's failure mode — the same finding blocks under `BLOCK` and merely annotates under `ANNOTATE`.

**Fail-closed by default.** A control that stops being enforced the moment its service is unhealthy is not a control: an outage becomes the cheapest way around it, and the audit trail shows an unbroken run of allowed requests. Fail-open exists because some low-risk use cases genuinely prefer availability, but it is an explicit per-policy decision made in the control plane, not something this service falls back to under load.

A `HeuristicGuardrailExecutor` exists for local development. It is a handful of regular expressions, it logs a warning at construction, and it is **not a security control**.

### 5.9 `InferenceExecutor` and `ModelGatewayClient`

The orchestrator never calls the gateway client directly. Fronting it with `InferenceExecutor` gives one seam behind which blocking, streaming, batch, tool-calling and agent inference can each be added without the orchestrator changing shape.

Retry semantics differ between the two paths in a way that is easy to get wrong:

| | Blocking | Streaming |
|---|---|---|
| Read timeout | Applied, from the routing policy | **None** — a stream may pause between tokens |
| Retry | Freely; nothing was delivered | **Only before the first chunk reaches the subscriber** |
| Breaker | `model-gateway-chat` | `model-gateway-stream` (separate) |

Breakers are scoped per operation because streaming failures must not open the breaker for blocking calls — they exercise different gateway paths and timeouts.

**Routing fallback is a *profile* fallback, not a provider fallback.** Choosing another provider for the same profile is the gateway's job. Deciding that a failed `enterprise-chat` call is worth retrying on `cheap-batch` is a judgement about the business value of the request, which the gateway has no way to make.

The gateway's `retryable` verdict is honoured rather than re-derived: only the gateway knows whether it already failed over.

### 5.10 `EvaluationExecutor`

The split between synchronous and asynchronous is the whole design.

| | Synchronous | Asynchronous |
|---|---|---|
| Criterion | Local, deterministic, microseconds | Anything that needs a model |
| Checks | schema shape, citation existence, lexical grounding | quality score, LLM-as-judge, benchmark |
| May block the response | Yes, if policy says so | Never |

Putting LLM-as-judge inline would double the latency and cost of every request to produce a number no caller reads synchronously.

Sampling is **deterministic**, by hashing the request id rather than rolling a die: a retried request lands on the same side of the sample so it cannot be evaluated twice, and the decision is reproducible six weeks later from the request id alone.

`CitationValidator` deserves a note. It is the cheapest check here and the most valuable: a model inventing a plausible-looking citation is the single most damaging RAG failure — confident, specific, and exactly what a reader will trust — and catching it needs no model call, because the set of documents that went into the prompt is already known.

`GroundednessChecker` is explicitly a *proxy*: lexical overlap, useful as an asynchronous signal and usually a mistake to configure as blocking. Real groundedness assessment is model-graded and belongs in the Evaluation Service.

### 5.11 `ResponseCache`

The value is obvious; the danger is the key. `ResponseCacheKeyFactory` is a separate, public, directly-tested class because cache-key bugs are the silent kind — every one produces a plausible answer to a question nobody asked, and no health check notices.

| Key component | Omitting it means |
|---|---|
| tenant | one tenant is served another's answer — a data breach, not a cache miss |
| prompt id + version | a revised prompt keeps serving the old answer until the TTL expires |
| model profile | repointing a profile changes nothing until the cache drains |
| variables | every customer gets the first customer's summary |
| retrieval fingerprint | a re-indexed corpus keeps answering from the old index |
| response schema | a structured caller receives an unstructured cached answer |
| generation parameters | a deterministic request is served a high-temperature answer |

User id is deliberately *not* a component: tenant is the isolation boundary that matters, and per-user variation already enters through the variables.

A cache hit **zeroes cost** but retains usage. Replaying the original cost would inflate chargeback by exactly the amount the cache saved.

Input guardrails run *after* the cache lookup, which is a deliberate trade: the prompt that produced the cached answer was checked when it first executed. The cost is that a guardrail policy tightened after the entry was written does not apply until it expires — which is why cache TTLs are policy-configured and short, and why publishing a stricter guardrail policy is a documented cache-drain event.

### 5.12 `UsageReporter`

Records **every** request that got as far as having an outcome — successes, cache hits, guardrail blocks, budget refusals, gateway failures and cancelled streams. A ledger that only holds successes systematically understates what the platform did, and the missing rows are precisely the traffic worth investigating.

It never fails a request. The caller already has their answer; refusing to return it because a ledger write failed converts an accounting problem into an availability one.

### 5.13 Observability

`StageObserver` is a port in the shared kernel, so the orchestrator can be instrumented without knowing Micrometer or OpenTelemetry exist — and so a unit test of the pipeline needs no meter registry.

**Cardinality is the design constraint.** Metrics carry application, use case, environment, region, plus a stage or outcome. Tenant, user, session, request id, prompt id and model are **not** tags: each creates a new time series forever, and putting them on metrics is the most reliable way to make an observability bill overtake the AI bill it was meant to control. They travel on spans and the usage ledger, which are storage designed for high-cardinality data.

The rule: *metrics answer "is it healthy and how fast"; traces and the ledger answer "which request, whose, and why".*

Meters: `runtime.request.duration` · `runtime.stage.duration` · `runtime.tokens` · `runtime.cost` · `runtime.cache.lookups` · `runtime.errors`.

### 5.14 Security

Identity arrives three times and they can disagree. Precedence is a security boundary:

1. **The authenticated principal** — the only source the caller cannot choose. If a credential is issued to `retail-dashboard`, that is the application whatever the headers say. Without this rule, any application could bill its spend to another team's cost centre by editing one header.
2. **`X-Enterprise-AI-*` headers** — what an authenticating proxy can see and rewrite, and what the SDK sets.
3. **The request body** — caller assertion, honoured only for fields nothing above supplied.

The end user is the exception that proves the rule: on an on-behalf-of token the JWT subject *is* the user, so it outranks the header. On a client-credentials token the subject is the application, and treating it as a user id would fill per-user reporting with service names.

API keys are configured as **SHA-256 digests, never keys**, so a leaked config file or a `kubectl describe` of a ConfigMap does not hand anyone a working credential. Lookup by digest is also constant-time with respect to the key.

`/v1/health` and `/v1/ready` are unauthenticated — probes cannot carry a credential, and a readiness probe failing on a 401 takes a deployment down in a way that looks exactly like the application being broken. `/v1/metrics` is **not** open: it exposes per-application spend, and Prometheus can present a credential.

---

## 6. Streaming, and one honest limitation

Streaming is where naive implementations quietly lose their governance story, in two places.

**Accounting.** Tokens are already spent by the time the last delta arrives. Every stream that completes normally ends with exactly one terminal chunk carrying usage and cost, so a streamed call is metered exactly like a blocking one. A cancelled stream is recorded too — a caller who navigates away has still spent tokens, and without that row the spend arrives on an invoice with nothing to attribute it to.

**Output guardrails cannot recall text that has already been sent.** By the time the last token arrives, every earlier delta is rendered on someone's screen. There are three possible designs and each gives something up:

| Design | Cost |
|---|---|
| Buffer the whole response, then check | Loses streaming's only benefit |
| Check incrementally | A guardrail call per chunk |
| Stream, check at the end, withhold the terminal event | Deltas already sent are not retracted |

This service takes the third. On a violation the stream ends with an error rather than a `final` event, so the SDK raises the same typed exception a blocking call would have raised, the response is never completed, and the ledger records the violation. **What the caller has already rendered is not retracted, and no design can retract it** — so a use case that cannot tolerate a partial unsafe response should not be on the streaming endpoint, which is why the routing policy can forbid streaming per profile.

One further detail: an error *before the first byte* is propagated so the exception handler answers with a real 4xx. An SSE error event inside a `200 OK` would tell the SDK the request succeeded and then contradict itself in the body.

---

## 7. Error handling

Domain exceptions carry an `errorType` — the discriminator the SDK switches on — and a `details` map, and deliberately **no HTTP status**. Status is a transport concern mapped once at the edge; a domain module importing `HttpStatus` would have acquired a dependency on being served over HTTP.

| Error type | Status | Retryable |
|---|---|---|
| `invalid_request` | 400 | No |
| `prompt_not_found` | 404 | No |
| `policy_violation`, `approval_rejected` | 403 | No |
| `guardrail_violation` | 422 | No |
| `budget_exceeded` | 402 | No |
| `rate_limited` | 429 | Yes, after `retryAfterSeconds` |
| `approval_required` | 428 | Yes, with the same approval id |
| `configuration_error` | 503 | Yes |
| `provider_error`, `retrieval_error`, `evaluation_error` | 502 | Per the gateway's verdict |

Two choices worth defending:

- **402 Payment Required** for a budget refusal. Rarely used, and exactly right: the request is well-formed and permitted, and the money has run out.
- **4xx for policy refusals generally.** They are not server errors. Returning 5xx would put every guardrail block and budget cap on the error-rate dashboard and page somebody for the platform working as configured.

Unexpected failures return a **fixed** message plus the request id. An arbitrary exception message can carry a connection string, a file path or a fragment of a prompt, and an error body is the least controlled place any of those could surface.

Guardrail errors never echo the offending text: returning the input that tripped an injection detector hands an attacker a free oracle, and returning the output that tripped a PII detector re-emits the PII through the error path meant to contain it.

---

## 8. Testing strategy

| Level | Scope | Mechanism |
|---|---|---|
| Unit | Value types, cache keys, template rendering, RRF, schema/citation checks, budget arithmetic | JUnit 5, AssertJ |
| Component | Stage sequencing, guardrail failure modes, streaming semantics, cancellation | Reactor `StepVerifier`, hand-written fakes |
| Contract | The exact JSON the SDK reads, field by field | `WebTestClient` + WireMock gateway |
| Wiring | Every port resolves; stage order; executor selection | `@SpringBootTest`, `ApplicationContextRunner` |
| Concurrency | Context accumulators under 16 concurrent writers | Executor pools + latches |
| Integration | Real network hop, real containers | Testcontainers, tagged `integration` |

**298 tests** (292 unit + 6 integration), **82.5% instruction coverage** excluding declarative wiring.

Ports are faked by hand rather than mocked. These tests are about *sequence* — did inference run after guardrails, was usage written when a stream was cancelled — and a counter anyone can read expresses that far more clearly than a verification-order API.

Three real bugs were found by this suite and are now regression-tested:

1. **`@ConditionalOnProperty` treats an empty string as present.** `${GUARDRAIL_SERVICE_URL:}` with the variable unset wired the remote executor against an empty base URL; every guardrail call failed; the fail-closed policy then correctly blocked 100% of traffic. A correct-looking configuration that refused every request.
2. **`Map.copyOf` rejects null values.** `provider`, `model` and `promptVersion` are exactly the fields absent on an early failure, so recording a guardrail block raised a `NullPointerException` *while recording the failure*.
3. **`spring-boot-maven-plugin` replaces the main artifact.** The repackaged fat jar is still a valid, resolvable jar whose classes live under `BOOT-INF/classes` — and is completely unusable as a compile dependency. Fixed with a classifier.

---

## 9. Design decisions, restated

| Decision | Alternative rejected | Reason |
|---|---|---|
| Runtime owns no authoritative state | Registries in the runtime | Approving a prompt and answering a customer must not share an outage |
| All policies resolved in one stage | Each stage reads what it needs | A mid-request publication would mix old and new policy |
| Configuration pinned per request | Read the live cache per lookup | Atomic swap alone leaves a race across a request's dozen lookups |
| Orchestrator depends only on the kernel | Orchestrator wires implementations | The pipeline must be unit-testable without infrastructure |
| Stage order declared as a number | Annotation or bean order | Order is correctness; it should fail a test, not drift |
| Guardrails fail closed | Fail open under failure | Otherwise an outage is the cheapest bypass |
| Budget overshoot bounded by one request | Price catalog in the runtime | Duplicating the gateway's catalog trades bounded overshoot for unbounded drift |
| Profile fallback, not provider fallback | Runtime picks providers | Provider health is the gateway's knowledge; business value is not |
| No read timeout on streams | Uniform timeout | A read timeout severs healthy streams mid-answer |
| Stream retried only before first chunk | Uniform retry | Retrying after delivery replays rendered text |
| Cache key includes tenant + retrieval fingerprint | Key on prompt text | Both omissions are silent and one is a breach |
| Cache hit zeroes cost | Replay original cost | Otherwise the cache inflates chargeback by its own saving |
| Failures recorded in the ledger | Record successes only | The missing rows are the ones worth investigating |
| Bounded metric tags only | Tag by tenant and user | Unbounded cardinality is a self-inflicted outage |
| Typed exceptions carry no HTTP status | Status on the exception | Domain code should not depend on being served over HTTP |
| Policy refusals are 4xx | 5xx | A refused budget is not a service error |
| API keys stored as digests | Store keys | A leaked config file should not be a working credential |
| Deterministic evaluation sampling | Random | A retried request must not be evaluated twice |

---

## 10. Operational characteristics

| Property | Value |
|---|---|
| Startup state | Unready until the control plane publishes configuration |
| Liveness | Dependency-free; a gateway outage must not restart the fleet |
| Readiness | Configuration populated **and** gateway reachable |
| Scaling | Horizontal; instances hold no unique state |
| Single-instance-only defaults | In-memory budget ledger, in-memory approval gateway, in-memory usage store — each documented, each replaceable with one bean |
| Shutdown | Graceful; in-flight streams drain |

The single-instance defaults deserve emphasis. `InMemoryBudgetLedger` is **correct for exactly one instance**: run two and each enforces the cap against its own share of the traffic, so the fleet allows the cap multiplied by the instance count. That is the difference between a control and a suggestion. See [DEPLOYMENT.md](DEPLOYMENT.md) for the production checklist.

---

## 11. Out of scope

Explicitly other components' responsibility, and deliberately not implemented here.

**Model Gateway** — provider adapters, `VendorCredentialStore`, `ProviderRouter`, `ModelFailoverService`, price catalog, token metering, provider rate limiting.

**AI Control Plane** — `PromptRegistry`, `ModelRegistry`, `RoutingPolicyRegistry`, `GuardrailPolicyRegistry`, `BudgetAndQuotaRegistry`, prompt approval workflow, audit.

**Guardrail Service** — `PromptInjectionDetector`, `PIIDetectionService`, `ContentSafetyService`, and every model behind them.

**Evaluation Service** — LLM-as-judge, full JSON Schema validation, benchmark scoring.

A useful check when reviewing a change to this service: *if a class would let an application change what a policy means, rather than merely name the policy it wants, it belongs on the other side of a boundary.*
