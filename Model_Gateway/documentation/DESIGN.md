# Enterprise AI Model Gateway — Design

**Version 1.0.0-SNAPSHOT · Java 21 · Spring Boot 3.5 · WebFlux**

---

## 1. What this component is

The Model Gateway is the single abstraction layer between the Enterprise AI
Runtime Service and every AI model provider. It is the **only** component in the
platform that:

- holds vendor credentials,
- speaks a vendor wire format,
- knows which concrete model a logical profile resolves to,
- knows what a token costs.

Everything else in the platform names a **model profile** — `enterprise-chat`,
`cheap-batch` — and receives a provider-neutral response.

That single property is the justification for the whole component. If provider
adapters lived anywhere else, then:

| Event | With adapters distributed | With this gateway |
|---|---|---|
| A vendor changes its wire format | Every application upgrades and redeploys | One service releases |
| An API key is rotated or leaked | The key exists in every application's secret store | One rotation, one blast radius |
| The organisation adds a provider | Every application needs a new library version | A catalog edit |
| A model is deprecated | Migration coordinated across every consuming team | A catalog edit |
| A team pins an old library version | That team silently keeps using a deprecated model | Not possible |

This is the same reasoning that puts database drivers behind a data access
service rather than in every application, and it is the difference between a
platform and a shared utility library.

---

## 2. Position in the platform

```
┌──────────────────────────────────────────────────────────────────────┐
│  AI CONTROL PLANE (MANAGEMENT PLANE)          (authoritative state)  │
│  authors, versions and publishes: prompt registry · model registry   │
│  routing policy · price catalogue · guardrail policy · evaluation    │
│  policy · budgets · approval · audit                                 │
└───────────────────────────────┬──────────────────────────────────────┘
                                │  approved, versioned configuration
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│  AI EXECUTION PLANE (DATA PLANE)                                     │
│                                                                      │
│   ┌──────────────────────────────────────────────────────────┐       │
│   │  ENTERPRISE AI RUNTIME SERVICE          (orchestration)  │       │
│   │  prompt resolution · retrieval · budgets · approval      │       │
│   │  guardrail orchestration · evaluation orchestration      │       │
│   │  response cache                                          │       │
│   └────────┬───────────────────────┬────────────────┬────────┘       │
│            │ detect                │ evaluate       │ POST           │
│            ▼                       ▼                │ /internal/chat │
│   ┌─────────────────┐   ┌─────────────────────┐     │                │
│   │ GUARDRAIL       │   │ EVALUATION SERVICE  │     │                │
│   │ SERVICE         │   │ advanced evaluation │     │                │
│   │ detection and   │   │ execution           │     │                │
│   │ execution       │   │                     │     │                │
│   └─────────────────┘   └─────────────────────┘     │                │
│   ┌─────────────────────────────────────────────────▼────────┐       │
│   │  MODEL GATEWAY               ←── this component          │       │
│   │  credentials · wire formats · routing · failover         │       │
│   │  rate limiting · token accounting · cost calculation     │       │
│   │  consumes the published price catalogue                  │       │
│   └───────────────────────────┬──────────────────────────────┘       │
└───────────────────────────────┼──────────────────────────────────────┘
                                │
        ┌───────────┬───────────┼───────────┬───────────┐
        ▼           ▼           ▼           ▼           ▼
     OpenAI     Anthropic    Gemini      Bedrock    Self-hosted
                                                    (vLLM / Ollama)
```

### 2.1 What the gateway must never own

| Concern | Owner | Why not here |
|---|---|---|
| Prompt registry and management | Control Plane / Runtime Service | Versioned, approvable state; changing it must not deploy the request path |
| Guardrail policy | AI Control Plane | Authored, versioned and approved state, governed outside the request path |
| Guardrail orchestration | Runtime Service | Sequencing belongs where policy is resolved and where the turn is owned |
| Guardrail detection and execution | Guardrail Service | Detection models and corpora with their own scaling and failure profile |
| Retrieval (RAG) | Runtime Service | Needs corpora and tenancy the gateway has no business seeing |
| Budgets and approval | Runtime Service | Financial decisions precede model execution |
| Evaluation policy | AI Control Plane | Which evaluators run, and at what thresholds, is governed configuration |
| Evaluation orchestration | Runtime Service | Runs on the response, after governance |
| Advanced evaluation execution | Evaluation Service | Judge models and scoring pipelines do not belong on the invocation path |
| Price catalogue authoring | AI Control Plane | The gateway executes pricing configuration; it must not govern it |
| Agent orchestration | Runtime Service | Multi-step control flow, not model invocation |

Pricing is the one entry worth stating in both directions, because the gateway
does hold a cost component. The Control Plane **authors, versions and publishes**
the price catalogue. The gateway **consumes the published catalogue**, owns
`CostCalculator`, and calculates and reports the cost of a request. It executes
pricing configuration; it does not author or govern it. See §7.2.

The gateway enforces a *throughput* quota, which is not a budget. See §8.

---

## 3. Module structure

```
enterprise-model-gateway
├── gateway-common          neutral domain model, error taxonomy
├── gateway-capabilities    capability vocabulary and negotiation
├── gateway-auth            pluggable vendor credentials
├── gateway-provider        ModelProvider SPI, registry, HTTP/SSE transport
├── gateway-token           token normalisation, published prices, cost
├── gateway-rate-limit      Redis token buckets, concurrency
├── gateway-health          health scoring, circuit breakers
├── gateway-routing         model resolution, routing, failover
├── gateway-observability   metrics and tracing
│
├── provider-openai         OpenAI, and the reusable OpenAI-compatible mapping
├── provider-anthropic      Anthropic Messages
├── provider-gemini         Google Gemini generateContent
├── provider-bedrock        Amazon Bedrock Converse (AWS SDK, not HTTP)
├── provider-azure-openai   Azure deployment addressing over the OpenAI format
├── provider-vllm           self-hosted vLLM
├── provider-ollama         self-hosted Ollama (NDJSON streaming)
│
├── gateway-api             the deployable: controller, pipeline, wiring
└── integration-tests       Testcontainers + WireMock
```

Modules below `gateway-api` carry **no Spring stereotypes**. All wiring is
constructor injection declared in one configuration class, which keeps them
unit-testable without a container and keeps the assembly of the system readable
in a single file.

---

## 4. The public API

Seven endpoints, all under `/internal`, all provider-neutral.

```
POST /internal/chat            blocking completion
POST /internal/chat/stream     server-sent events
POST /internal/embeddings      vectors
POST /internal/tools           tool selection
GET  /internal/models          model profiles and aggregate capabilities
GET  /internal/providers       providers, deployments and their health
GET  /internal/health          whether the gateway can serve traffic
```

There is deliberately **no endpoint that names a provider**, no field that
accepts a vendor model name, and no path that proxies a vendor API. A gateway
offering an escape hatch to the underlying provider would have every one of its
guarantees routed around within a quarter.

`GET /internal/models` reports the union of capabilities across a profile's
routes and the **minimum** context window: a request needing vision can be
served if *some* route has it, but a prompt only fits if it fits wherever
failover might send it.

---

## 5. Request lifecycle

```
  Runtime Service
        │  POST /internal/chat
        ▼
  ┌─────────────────────────────────────────────────────────────┐
  │ 1. Deserialise + validate           GatewayProtocol         │
  │ 2. Admission (model-independent)    AdmissionController     │
  │      message count, attachment size, tool consistency       │
  │ 3. Resolve profile → candidates     ModelResolver           │
  │      drop: disabled · wrong region · incapable              │
  │ 4. Order candidates                 ProviderRouter          │
  │      health first, then strategy                            │
  └───────────────────────┬─────────────────────────────────────┘
                          │  for each candidate, until one answers
  ┌───────────────────────▼─────────────────────────────────────┐
  │ 5. Admission (per model)            AdmissionController     │
  │      capabilities · context window                          │
  │ 6. Resolve credential               VendorCredentialStore   │
  │ 7. Take rate-limit budget           RateLimitManager        │
  │      concurrency → app quota → provider RPM → provider TPM  │
  │ 8. Dispatch                         ModelProvider adapter   │
  │ 9. Record outcome                   ProviderHealthMonitor   │
  └───────────────────────┬─────────────────────────────────────┘
                          │  on success
  ┌───────────────────────▼─────────────────────────────────────┐
  │ 10. Reconcile usage                 TokenMeter              │
  │ 11. Price                           CostCalculator          │
  │ 12. Settle rate-limit reservation   RateLimitLease          │
  │ 13. Metrics + span                  GatewayMetrics          │
  │ 14. Usage ledger row                UsageLedger             │
  └───────────────────────┬─────────────────────────────────────┘
                          ▼
                  InferenceResponse
```

### 5.1 Two orderings that carry the design

**Capability and context-window checks run per candidate, inside the failover
loop.** A prompt too long for the first model may fit the second. Hoisting the
check out of the loop would reject a request a valid route could have served.

**Rate limits are taken after the target is chosen.** They belong to a
deployment; taking them earlier would charge the wrong deployment's budget when
failover moved the request.

### 5.2 Failover

```
  enterprise-chat
        │
        ├─ 1. anthropic/anthropic-prod → claude-sonnet-5
        │       503 (retryable) ─────────┐
        │                                │
        ├─ 2. openai/openai-prod ────────┘ → gpt-4.1
        │       200 ✓
        │
        └─ trail reported on the response
```

Failover means **a different deployment**, never a retry against the same one.
Retrying in place is what a client library does; a gateway with three vendors
configured should use the second. It also interacts badly with the circuit
breaker, which is simultaneously trying to take that endpoint out of rotation.

Failover does **not** happen when:

- **The failure is not retryable.** A context-window overflow, a rejected
  credential, an unsupported capability — none improve on a second provider, and
  trying turns one clear error into three slow ones.
- **A stream has already emitted.** Restarting would duplicate the delivered
  prefix and splice two generations together. Past that point the failure is
  reported in band as a terminal `ERROR` chunk.

When every candidate fails, the error depends on how many were tried. With
several, a `ProviderUnavailableException` summarising the trail is more useful.
With **one** — a single-route profile, or a policy with failover disabled — the
original error is strictly better: a rate limit summarised as "unavailable"
loses its 429 status and its `Retry-After`, and the caller treats a busy
deployment as a dead one.

---

## 6. The provider abstraction

```java
public interface ModelProvider {
    String providerId();
    ProviderCapabilities capabilities();
    Mono<ChatResponse> chat(ProviderCall call);
    Flux<StreamChunk> stream(ProviderCall call);
    Mono<EmbeddingResponse> embeddings(EmbeddingCall call);   // defaulted
    Mono<ToolResponse> tools(ProviderCall call);              // defaulted
    Mono<ProviderHealth> probe(ProviderDeployment deployment);// defaulted
}
```

### 6.1 Why these return publishers

The obvious signature — `ChatResponse chat(...)` — cannot be used here. This is
a WebFlux service, and a blocking call on the request path parks an event-loop
thread for the entire duration of a model generation, which is seconds. With a
small fixed pool of event loops, a handful of concurrent generations stalls
every other request on those threads, including ones that would have been served
by a healthy provider.

The choice is between `Mono` in the interface and a hidden `.block()` inside
seven adapters. Returning a publisher makes the asynchrony explicit and keeps
back-pressure intact through to streaming.

### 6.2 What an adapter receives, and does not

`ProviderCall` carries the request, the deployment, a resolved model name, a
live credential and the model's capabilities. An adapter gets **no** registry,
**no** catalog, **no** router and **no** credential store. An adapter that could
reach the registry would eventually make a routing decision, and routing would
then be spread across seven vendor-specific classes.

### 6.3 What an adapter must guarantee

1. **Translate every error.** No vendor exception, status code or error body
   escapes. This is the adapter's most important job: it is where vendor
   knowledge stops.
2. **Normalise usage** to `TokenUsage`'s invariants, not the vendor's field
   names.
3. **Emit the documented stream shape**: one `MESSAGE_START`, then deltas, then
   exactly one terminal event.
4. **Stay stateless.** One instance serves every deployment of its provider.
5. **Price nothing.** Cost is the catalog's job, applied downstream.

### 6.4 `ChatResponse` vs `InferenceResponse`

An adapter returns `ChatResponse`: output, model, finish reason, usage, latency.
It contains no cost, no routing trail and no attempt count, because an adapter
knows none of those. `InferenceResponse` is the gateway-level result built from
it, adding what only the gateway knows. Keeping them separate is what stops each
of seven adapters growing its own opinion about how a token is priced.

---

## 7. Token accounting

`TokenUsage` enforces two invariants in its constructor, and cross-provider cost
comparison is meaningless without them:

- `cachedInputTokens` is a **subset** of `inputTokens`, never an addition.
- `reasoningTokens` is a **subset** of `outputTokens`.

The vendors do not agree, and the mapping is not always a rename:

| Vendor | Native shape | Mapping |
|---|---|---|
| OpenAI | `prompt_tokens` includes cached; `completion_tokens` includes reasoning | rename |
| Anthropic | `input_tokens` **excludes** `cache_read_input_tokens` | **add cache reads into input** |
| Gemini | `candidatesTokenCount` **excludes** `thoughtsTokenCount` | **add reasoning into output** |
| Bedrock | cache reads reported as siblings, like Anthropic | add cache reads into input |
| Ollama | `prompt_eval_count` / `eval_count`, absent on a KV-cache hit | map to zero, not to "cached" |

Getting Anthropic's wrong under-reports input tokens by exactly the amount the
cache saved — so the error grows with how well caching is working, which is
precisely the traffic that matters most.

### 7.1 Estimation, and why it is honest about itself

Some providers report no usage at all: OpenAI's streaming API is silent unless
`stream_options.include_usage` was set, and some OpenAI-compatible servers
accept that option and ignore it. Untreated, every such request costs exactly
zero — not a missing metric but a silent, systematic under-report of spend.

`TokenMeter` substitutes an estimate and **marks the result as estimated**, so
the number exists and its provenance is visible. `enterprise.gateway.usage.estimated`
counts them.

The gateway deliberately carries no real tokeniser. That would mean shipping one
per vendor family, keeping each in step with model releases, and spending CPU on
the request path for a number used only to decide whether to proceed. Estimates
are biased **high** throughout: over-estimating rejects a request the caller can
act on immediately; under-estimating produces a vendor error after the whole
payload has been uploaded, which looks like an outage.

### 7.2 Pricing

`CostCalculator` is the only component that prices a token. It reads the price
catalogue published by the Control Plane; it never authors or edits it. The
arithmetic is trivial; the conventions are not:

- Reasoning is **not** priced separately — it is already inside `outputTokens`
  and billed at the output rate. A separate line would double-charge every
  reasoning call.
- Cache reads are input tokens at a different rate, not a separate category.
- Cache writes are **additive**, a real charge on top of input.
- An unpriced model reports zero and is **counted**, never thrown. Failing a
  request a provider already served, and already charged for, because the
  published catalogue is incomplete would be a self-inflicted outage over a
  bookkeeping gap — and the gap is the Control Plane's to close, not the
  gateway's.

---

## 8. Rate limiting

Four ceilings, checked cheapest-first so an inevitable refusal costs least:

1. **Concurrency** — in-process semaphore, free.
2. **Application quota** — checked before the provider's budget, so a runaway
   application is refused on its own account rather than after consuming shared
   vendor budget.
3. **Provider RPM** — Redis.
4. **Provider TPM** — Redis, charged against an estimate and settled after.

Every refusal **unwinds** what earlier checks took. Without it, a request
refused at the token stage leaks the request token and concurrency slot it had
already acquired, and a deployment sitting at its token ceiling slowly appears
to be at its request ceiling too — an unusually confusing incident to diagnose.

### 8.1 Why a token bucket in Lua

The read-compute-write of a bucket is a race unless it is atomic. Doing it in
Java over three Redis round trips lets two replicas both observe one token left
and both spend it — which under load is not a rare edge case, it is the steady
state, and it is how a gateway that "has" rate limiting still gets 429s from its
vendor.

A bucket rather than a fixed window because a fixed window permits a double
burst across its boundary: a full budget spent in the last second of one minute
and again in the first second of the next is 2× the intended rate, arriving
exactly when a vendor is least willing to absorb it.

### 8.2 Failing open

When Redis is unreachable the limiter **allows** the request and logs. This is
the opposite of what a limiter protecting a database should do, and it is
deliberate. Failing open means a vendor may return some 429s — which the gateway
already handles as a first-class, retryable, fail-over-able condition. Failing
closed means a Redis outage takes down every AI feature in the organisation, to
protect a quota the vendor is perfectly capable of enforcing itself.

### 8.3 Why concurrency is not distributed

RPM and TPM protect a vendor's account-wide budget and must be shared across
replicas. Concurrency protects *local* resources — this instance's connection
pool, event loops and heap — so the limit is per-process.

Distributing it would mean holding a Redis lease for the duration of a
generation and reliably releasing it when a pod is killed mid-request. Getting
that wrong leaks leases that permanently shrink the effective limit until an
operator intervenes, which is a worse outage than the one being prevented.

The cluster-wide ceiling is therefore `maxConcurrent × replicas`. That is
documented rather than hidden, and it is the right shape: adding replicas should
add capacity.

---

## 9. Health and circuit breaking

Health is derived from **real traffic outcomes**, not from polling a vendor
status page. A vendor reporting itself green while returning 529s to this
account is, for routing purposes, down — and only observed traffic knows that.

Each deployment gets a Resilience4j breaker, and the breaker's own metrics are
the source of truth. Two independent tallies of the same events inevitably
disagree, and then nobody can say which one routing is acting on.

### 9.1 Which failures count

The most consequential judgement in the health layer, and the one usually got
wrong by counting every non-2xx response.

| Failure | Counts? | Why |
|---|---|---|
| Timeout, 5xx, transport | ✅ | The provider cannot serve a well-formed request |
| Rejected credential | ✅ | Unusable to us, and hammering a dead key is audit noise on their side |
| Mapping failure | ✅ | The vendor changed something; the adapter needs updating |
| **Rate limited (429)** | ❌ | The provider is **up** and busy. Opening a breaker removes capacity at peak demand and turns throttling into an outage |
| **Caller's bad request** | ❌ | One application looping on a malformed request would take a healthy provider offline for everyone else |

### 9.2 Three states, not two

`DEGRADED` exists so that "worse than the others" and "unusable" are different
answers. A degraded deployment still takes traffic when nothing healthy is
available, which during a partial vendor incident is the difference between a
slow response and a failed one.

### 9.3 Probing

Observed traffic is the better signal, but leaves one gap: a deployment with no
traffic has no observations. On a failover target — which by definition sees no
traffic until it is needed — the first real request after an outage begins is
the one that discovers it.

Probes fill that gap and are cheap by design (a model listing, never an
invocation). A probe result only ever **opens** a circuit, never closes one: a
successful listing says the endpoint is reachable, not that it can serve a
generation, and letting that reopen a breaker would undo a decision made on the
stronger evidence of real failed requests.

---

## 10. Routing

Ordering is **health first, then strategy** — always in that order. Applying the
strategy first and filtering health after would send a cost-optimised profile to
its cheapest deployment while that deployment's breaker is open, failing over
only after wasting an attempt.

| Strategy | For | Caveat |
|---|---|---|
| `PRIORITY` | The default | Predictable: an operator who put Anthropic first expects Anthropic |
| `LOWEST_LATENCY` | Interactive | Concentrates traffic on the fastest deployment, which is also how it becomes saturated |
| `LOWEST_COST` | Batch | An unpriced model sorts **last**, not first — zero would otherwise read as "free" |
| `WEIGHTED` | Migrations | Draws the whole order, not just a winner, so failover respects the same weights |

Policies are authored and approved in the control plane. The gateway **executes**
them and owns none of them, which is what lets an operator shift traffic between
vendors, or pin a profile to a region for a compliance review, without a gateway
release.

---

## 11. Capability negotiation

Capabilities are declared **per model** in the catalog, then narrowed by what
the **adapter** has implemented. The intersection is what routing uses.

That second narrowing matters: a vendor may offer tool calling on a model while
this gateway's adapter has not yet mapped it. The catalog is right and the
gateway is still unable to use it, and an honest declaration produces a clean
capability rejection rather than a confusing mapping failure at dispatch.

The vocabulary is fine-grained on purpose. `JSON_MODE` and `JSON_SCHEMA` are
separate because they are materially different guarantees: schema mode
constrains decoding so the model *cannot* emit a non-conforming document, while
object mode only asks for valid JSON. The gateway never silently downgrades one
to the other — a caller that asked for a schema and received best-effort JSON
has an unenforced contract it believes is enforced.

### 11.1 Why the check runs before dispatch

Sending a vision prompt to a text-only model does not reliably produce an error.
Several providers accept the request, ignore the image and answer from the
surrounding text. The caller receives a confident, plausible, **wrong** answer
with a 200 status. No amount of downstream retrying finds that bug. Checking
capabilities up front makes it structurally impossible.

---

## 12. Error taxonomy

Every provider error is mapped to one of eleven codes before it leaves the
gateway. A caller must never parse a vendor's error body to decide what to do —
that would put vendor knowledge back in the Runtime Service.

| Code | Status | Retryable | Meaning |
|---|---|---|---|
| `invalid_request` | 400 | no | Malformed or self-contradictory |
| `model_not_found` | 404 | no | Profile does not resolve to a reachable deployment |
| `capability_not_supported` | 422 | no | The model cannot do what the request needs |
| `context_window_exceeded` | 422 | no | Prompt plus reserved output does not fit |
| `rate_limited` | 429 | yes | Vendor or gateway budget hit |
| `quota_exceeded` | 429 | yes | The application's own quota |
| `authentication_failed` | **502** | no | **The gateway's** vendor credential was rejected |
| `provider_unavailable` | 503 | yes | Failover exhausted |
| `provider_timeout` | 504 | yes | No response within the deployment's timeout |
| `provider_error` | 502 | varies | Unresolvable vendor error |
| `provider_mapping_error` | 502 | no | The payload did not match its documented shape |

Two status choices are worth explaining because the obvious answers are wrong.

**`authentication_failed` is 502, not 401.** The caller's credential was fine;
*our* vendor credential was rejected. Returning 401 would tell the Runtime
Service its own token had expired, and it would helpfully re-authenticate and
retry into the same wall. 502 says what actually happened: an upstream
dependency of ours failed.

**`provider_mapping_error` is the most operationally interesting one.** A rise
in it for one provider is the earliest available signal that a vendor changed
something and an adapter needs updating — and it is visible to exactly one team
rather than to every application in the estate.

The wire envelope matches what the Enterprise AI SDK's error mapper already
parses, so a gateway failure can be passed straight through by the Runtime
Service and still surface in an application as a typed exception.

---

## 13. Streaming

Four vendors stream in four shapes:

| Vendor | Transport | Terminal signal | Usage arrives |
|---|---|---|---|
| OpenAI | SSE | literal `[DONE]` | Final frame, only if requested |
| Anthropic | SSE, named events | `message_stop` | Split: input on `message_start`, output on `message_delta` |
| Gemini | SSE (`alt=sse`) | `finishReason` on a candidate | Cumulative on every frame |
| Ollama | NDJSON | `done: true` | Final frame |
| Bedrock | AWS event stream | `messageStop` | `metadata` event |

All collapse into one event model with a contract a consumer can rely on
whatever served the request:

1. exactly one `MESSAGE_START`,
2. zero or more `TEXT_DELTA` / `TOOL_CALL_DELTA`,
3. exactly one terminal event — `MESSAGE_COMPLETE` carrying the whole
   generation's usage **and cost**, or `ERROR`.

Carrying cost on the terminal chunk is what keeps streamed calls as accountable
as blocking ones. A stream that only emits text leaves every streaming feature
invisible to chargeback, which is how an organisation ends up unable to say what
streaming costs it.

NDJSON needs line reassembly: a network read boundary has no relationship to a
line boundary, so parsing per buffer fails intermittently and only under load —
the worst possible way for it to fail.

---

## 14. Authentication

| Type | Use | Notes |
|---|---|---|
| `api-key` | OpenAI, Anthropic, Gemini, Azure | Header name is per-deployment; the vendors disagree and there is no winning default |
| `oauth2` | Internal brokers | Client credentials, cached against reported expiry |
| `aws-iam` | Bedrock | Default chain only — IRSA, instance profile, task role, SSO |
| `azure-identity` | Azure OpenAI | Entra ID; opt-in because the credential chain probes on first use |
| `none` | vLLM, Ollama | Explicit, so "unauthenticated" is a reviewable decision |

mTLS is configured separately via an SSL bundle and **composes** with any of the
above.

There is deliberately no option to supply a static AWS access key: making the
insecure path unavailable is more effective than documenting that it should not
be used.

Catalog configuration holds **references** (`env:OPENAI_API_KEY`), never
secrets, which is what makes it safe to publish from the control plane, store in
git and paste into a support ticket.

### 14.1 Credential caching

`VendorCredentialStore` is the one place credentials are obtained. Three
properties matter:

- **Single flight** — concurrent requests for the same uncached credential share
  one resolution. Without it, a cold start under load sends one token request
  per in-flight call, and OAuth endpoints rate-limit long before a model does.
- **Refresh before expiry** — 60 s early, so a request never picks up a
  credential that dies in flight.
- **A ceiling even on static keys** — 10 minutes, so a rotated key is picked up
  unattended rather than requiring a restart.

Failures are **not** cached: a cached authentication failure would keep a
provider down for the full TTL after an operator had already fixed the secret.

---

## 15. Observability

### 15.1 Metrics

`enterprise.gateway.` — `request.duration`, `provider.latency`, `provider.calls`,
`errors`, `tokens`, `cost`, `failovers`, `rate.limited`, `stream.duration`,
`usage.estimated`, `cost.unpriced`.

Tenant, user, session and request identifiers are **deliberately excluded from
metric tags**. Each is unbounded, and an unbounded tag multiplies into a new
time series per distinct value — which is how a monitoring bill quietly
overtakes the AI bill it was bought to watch.

`model` *is* a tag and is bounded in practice: an enterprise has tens of models,
and cost-per-model is the question this data is most often asked.

Tokens are split by kind rather than summed, because input, output and cached
tokens have prices differing by an order of magnitude. A single "tokens" counter
cannot answer why a bill moved, which is the only question anyone asks of it.

### 15.2 Tracing

Every provider invocation is a child span. A request that failed over twice is
one trace with three provider spans, and seeing that at a glance is most of the
operational value. A single span covering the whole request would show four
seconds of latency with no indication that three of them were two dead
providers.

Spans carry the high-cardinality attribution metrics exclude. Prompt and
completion text are never attached: that is user content, and a trace is a place
many people can read.

### 15.3 The usage ledger

One durable row per served request, in PostgreSQL. Not a duplicate of metrics —
metrics are aggregated and bounded, the ledger is per-request and carries the
identifiers metrics exclude, because chargeback and audit must answer "which
tenant, which application, which principal".

Recording never fails a request. The model has already answered and the vendor
has already charged; losing the answer because a bookkeeping insert failed would
turn a database blip into a user-visible outage.

---

## 16. Configuration and the catalog

`CatalogSource` is the seam between this gateway and the Control Plane. The
shipped implementation binds from Spring configuration, so the gateway runs
standalone; swapping it for one that polls a control-plane API, watches a
ConfigMap or reads a published object changes **one bean**.

Refresh applies deployments before profiles — a profile whose deployment has not
arrived resolves to nothing, so the other order would leave a window where live
requests see a broken catalog. **A failed refresh keeps the previous catalog**: a
control-plane outage or a malformed publication must never take away routes the
gateway is currently serving traffic with. A stale catalog is a far better
failure than an empty one.

The registry separates two lifecycles:

- **Adapters** are discovered from the Spring context at startup and never
  change. Adding one is a code change.
- **Deployments** are published by the control plane and change at runtime.
  Adding one is a configuration change.

That split is what makes "never hardcode providers" concrete.

---

## 17. Security

The threat model is narrow and drives everything. The gateway holds every vendor
credential in the organisation. Anyone who can call it can spend the entire AI
budget, and can do so while bypassing the prompt registry, guardrails and budget
enforcement the Runtime Service applies. **It should not be routable from
outside the mesh.**

Two supported shapes: JWT bearer tokens when an issuer is configured, mTLS or a
service mesh otherwise.

`StartupSecurityCheck` refuses to start when `gateway.require-auth` is true and
no issuer is configured. The failure it prevents is quiet: an operator assumes
callers are authenticated, and nothing in a log line or a dashboard says
otherwise. Running without application-layer authentication stays fully
supported — it just has to be *stated*.

Actuator exposure is deliberately narrow: `env` and `configprops` would
otherwise expose the catalog, including every credential reference in it.

---

## 18. Onboarding a provider

1. Add a module and implement `ModelProvider` (extend `HttpModelProvider` if it
   speaks HTTP).
2. Declare `ProviderCapabilities` — what the **adapter** implements, not what
   the vendor offers.
3. Route all failures through `ProviderErrorTranslator`.
4. Register the bean in `GatewayConfiguration`.
5. Add a deployment and routes to the catalog.

Steps 1–4 are the only code. Everything after is configuration — which is the
whole point.

See [`PROVIDER_ONBOARDING.md`](PROVIDER_ONBOARDING.md) for the full walkthrough.

---

## 19. Testing

| Layer | What it proves |
|---|---|
| Domain unit tests | Usage and cost invariants hold |
| Capability tests | Incapable routes are rejected before dispatch |
| Rate-limit tests | Leases unwind, refunds settle, double release is safe |
| Health tests | 429s and caller errors do not open circuits |
| Routing tests | Failover moves, stops and reports correctly |
| Provider contract tests | Real HTTP against a mock server: the wire format |
| Endpoint tests | The published API end to end through the real pipeline |
| Integration tests | Real Redis, real PostgreSQL, real Flyway schema |

Integration tests are tagged `integration` and excluded from the default build,
so `mvn install` needs no Docker daemon. Run them with
`mvn -Pintegration-tests verify`.

---

## 20. Deliberate limitations

Stated plainly, because a design document that lists only strengths is not one.

- **Concurrency limits are per-instance.** §8.3 explains why. The cluster
  ceiling scales with replicas.
- **Token estimation is a heuristic.** §7.1. It is used only for admission
  decisions, never reported as usage.
- **Image token cost is a flat estimate.** Real cost depends on resolution,
  which the gateway does not decode payloads to discover.
- **Audio is priced as text.** Providers bill audio per second on an unrelated
  scale; the current figure is a placeholder that keeps estimates non-zero.
- **The context-length check is string matching.** No vendor uses a
  machine-readable code for it. A missed match yields a plain provider error
  rather than a wrong outcome.
- **Gemini tool-call ids are function names.** Gemini issues no ids. Two parallel
  calls to the same function share one — Gemini does not distinguish them
  either, so no information the provider had is lost.
- **Bedrock capabilities are the Converse common denominator.** Converse spans
  several model families and JSON-schema output has no equivalent there. The
  catalog narrows per model; over-claiming would produce failures that look like
  outages.
