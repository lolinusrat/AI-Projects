# Enterprise AI Runtime Service

The execution engine of an Enterprise AI Platform. It sits between the [Enterprise AI SDK](../Enterprise_AI_SDK) and the Model Gateway, and turns a caller's intent — *"run the approved `customer-summary` prompt for customer 42"* — into a governed, metered, audited model call.

```
Application → Enterprise AI SDK → Runtime Service → Model Gateway → OpenAI · Anthropic · Gemini · Bedrock · vLLM
                                  ▲ this repository
```

**Java 21 · Spring Boot 3.5 · WebFlux · Reactor · Resilience4j · Micrometer + OpenTelemetry · Redis · PostgreSQL · Testcontainers**

---

## What it does

Every request runs the same pipeline:

```
authenticate → validate → pin configuration → resolve prompt → resolve policy → retrieve → compose
   → cache lookup → input guardrails → budget → approval
   → INFERENCE
   → output guardrails → evaluation → cache store → settle budget → usage ledger
   → metrics · traces · events
```

## What it deliberately does not do

It owns **no authoritative state**. Prompts, model profiles, routing policy, guardrail policy and budgets are authored and approved in the AI Control Plane and published to this service as a configuration cache. Provider credentials and wire formats live in the Model Gateway.

The consequence: an instance of this service is **disposable**. Losing one costs a cache warm-up, so scaling out, rolling a deployment or rebuilding a region is a capacity event, not a data-recovery event.

There is no code path here that knows a provider's name means anything.

---

## Quick start

```bash
# Java 21 required
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

mvn clean install                      # build + 292 unit tests
mvn verify -Pintegration-tests         # + 6 Testcontainers tests (needs Docker)

# Run against a stubbed gateway
docker compose up -d model-gateway
mvn -pl runtime-api spring-boot:run
```

Then:

```bash
curl -s localhost:8081/v1/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Enterprise-AI-Application: retail-dashboard' \
  -H 'X-Enterprise-AI-Use-Case: customer-summary' \
  -H 'X-Enterprise-AI-Environment: local' \
  -H 'X-Enterprise-AI-Region: australia' \
  -H 'X-Enterprise-AI-Tenant: acme' \
  -d '{"promptId":"customer-summary","variables":{"customerId":"cust-42"}}' | jq
```

More in [examples/](examples/).

---

## Modules

| Module | Responsibility |
|---|---|
| `runtime-common` | Shared kernel: `ExecutionContext`, value types, typed exceptions, SPI ports |
| `runtime-cache` | Runtime configuration cache · response cache (Caffeine / Redis) |
| `runtime-prompt` | Prompt resolution and composition |
| `runtime-policy` | Policy resolution · budget enforcement · approval coordination |
| `runtime-retrieval` | Context building · reciprocal rank fusion for hybrid retrieval |
| `runtime-guardrails` | Guardrail stage execution against the Guardrail Service |
| `runtime-inference` | Inference execution · the Model Gateway client |
| `runtime-evaluation` | Schema, citation and groundedness checks; async dispatch |
| `runtime-usage` | The usage ledger chargeback settles against |
| `runtime-events` | Event publication (Kafka-shaped seam) |
| `runtime-observability` | Stage metrics and OpenTelemetry spans |
| `runtime-security` | Caller identity · OAuth2 / API keys / mTLS |
| `runtime-orchestration` | `RequestOrchestrator` and the ordered pipeline |
| `runtime-api` | HTTP edge, wire protocol, composition root |

**The dependency rule:** every capability module depends on `runtime-common` and nothing else. The orchestrator compiles against the shared kernel alone — it has never heard of Caffeine, Redis, Micrometer or WebClient. `runtime-api` is the only module allowed to depend on everything, because wiring implementations to ports is its job.

---

## API

| Endpoint | Purpose |
|---|---|
| `POST /v1/chat` | Blocking completion |
| `POST /v1/chat/stream` | Server-sent events; ends with usage and cost |
| `GET /v1/health` | Liveness — dependency-free by design |
| `GET /v1/ready` | Readiness — configuration published **and** gateway reachable |
| `GET /v1/metrics` | Prometheus scrape (authenticated) |
| `GET /v1/approvals` · `POST /v1/approvals/{id}/decision` | Reviewer console |

Full reference: [documentation/API.md](documentation/API.md).

---

## Documentation

| Document | Contents |
|---|---|
| [ARCHITECTURE.md](documentation/ARCHITECTURE.md) | The design document: boundaries, pipeline, every non-obvious decision and why |
| [API.md](documentation/API.md) | Wire contract, error types, streaming protocol |
| [CONFIGURATION.md](documentation/CONFIGURATION.md) | Every property, and what the control plane publishes |
| [DEPLOYMENT.md](documentation/DEPLOYMENT.md) | Production checklist — including the defaults that are wrong for a fleet |
| [RUNBOOK.md](documentation/RUNBOOK.md) | Alerts, symptoms, diagnosis |

---

## Testing

```bash
mvn test                            # 292 unit and component tests
mvn verify -Pintegration-tests      # + 6 Testcontainers tests
open runtime-api/target/site/jacoco/index.html
```

**298 tests, 82.5% instruction coverage** (excluding declarative wiring, which the context test covers end to end).

The suite is written around behaviour that matters operationally: that a blocked prompt never reaches the model, that a cache hit is still metered, that a cancelled stream still writes a ledger row, that changing a tenant changes the cache key, and that a stage reordering fails the build.

It found three real bugs, each now regression-tested — an empty-string environment variable that would have blocked 100% of production traffic, a `NullPointerException` raised while recording a failure, and a Spring Boot fat jar silently unusable as a dependency. See §8 of the architecture document.

---

## Status

Implemented and tested. The single-instance defaults (in-memory budget ledger, approval gateway and usage store) are documented as such and each replaceable with one bean — see [DEPLOYMENT.md](documentation/DEPLOYMENT.md) before running more than one instance.
