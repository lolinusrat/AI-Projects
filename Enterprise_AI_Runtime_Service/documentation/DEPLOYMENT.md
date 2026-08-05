# Deployment Guide

---

## 1. The production checklist

Three defaults ship in this service that are **correct for one instance and wrong for a fleet**. Each says so in its own Javadoc. They are the defaults anyway, because the alternative is a service that will not start without Redis, Postgres and a workflow engine — making the first hour with the codebase an infrastructure exercise.

Before running more than one instance:

| Default | What goes wrong at scale | Replace with |
|---|---|---|
| `InMemoryBudgetLedger` | Each instance enforces the cap against its own share of traffic, so **the fleet allows the cap × instance count**. That is the difference between a control and a suggestion. | A shared `BudgetLedger` bean (Redis) |
| `InMemoryApprovalGateway` | A decision recorded on one instance is invisible to the instance holding the waiting request | An `ApprovalGateway` bean pointing at the organisation's workflow system |
| `InMemoryUsageLedgerStore` | Rows are lost on restart — disqualifying for the record chargeback settles against | A `UsageLedgerStore` bean (PostgreSQL / warehouse sink) |

Each is one `@Bean` away:

```java
@Bean
BudgetLedger budgetLedger(ReactiveStringRedisTemplate redis) {
    return new RedisBudgetLedger(redis);   // every @ConditionalOnMissingBean backs off
}
```

Also confirm:

- [ ] `runtime.security.mode` is `OAUTH2` (or `API_KEY`), not `NONE`
- [ ] `runtime.guardrails.url` is set — otherwise the **development heuristic** is in force, and it is not a security control
- [ ] `runtime.inference.gateway-url` points at the real gateway
- [ ] `runtime.configuration.*` is **empty**, and the control plane publishes
- [ ] `runtime.configuration.environment` matches the environment being deployed
- [ ] `/v1/metrics` is scraped with a credential, not exposed publicly
- [ ] An OTLP collector endpoint is configured

---

## 2. Container image

```bash
mvn clean install -DskipTests
docker build -t enterprise-ai-runtime:1.0.0 .
```

The image is built from the classifier artifact `runtime-api-*-app.jar`. The plain jar remains the artifact other modules depend on — repackaging in place produces a fat jar whose classes live under `BOOT-INF/classes`, which is still a valid jar and completely unusable as a compile dependency.

---

## 3. Local stack

```bash
docker compose up -d
curl localhost:8081/v1/ready | jq
```

Brings up a WireMock stand-in for the Model Gateway, Redis, Postgres, Jaeger (`localhost:16686`) and Prometheus (`localhost:9090`).

Note what is **not** there: no provider credentials and no vendor endpoints. The Runtime Service talks to one internal service, which is what makes running the whole thing locally possible with no accounts and no spend.

---

## 4. Kubernetes

### Probes

```yaml
livenessProbe:
  httpGet: { path: /v1/health, port: 8081 }
  initialDelaySeconds: 10
  periodSeconds: 10

readinessProbe:
  httpGet: { path: /v1/ready, port: 8081 }
  initialDelaySeconds: 5
  periodSeconds: 5
  failureThreshold: 3
```

**Do not point liveness at `/v1/ready`.** Readiness depends on the Model Gateway; wiring it to liveness means a gateway outage restarts every runtime instance simultaneously, adding a fleet-wide cold start to an incident the restarts cannot fix.

### Resources

```yaml
resources:
  requests: { cpu: "500m",  memory: "768Mi" }
  limits:   { cpu: "2000m", memory: "1536Mi" }
```

The service is reactive and mostly I/O-bound: it spends its time waiting on the gateway, the guardrail service and the retrieval store. CPU matters less than connection pool sizing (`runtime.inference.max-connections`).

### Graceful shutdown

```yaml
spec:
  terminationGracePeriodSeconds: 60
```

`server.shutdown: graceful` lets in-flight streams drain. A long completion can legitimately take 30 seconds; killing the pod mid-stream produces a truncated answer *and* an unmetered request.

### Deployment

```yaml
strategy:
  rollingUpdate: { maxSurge: 1, maxUnavailable: 0 }
```

`maxUnavailable: 0` matters because a new pod is unready until the control plane has published to it. Without it, capacity drops during every rollout.

---

## 5. Scaling

Instances hold no unique state, so scaling is horizontal and unremarkable — **provided the shared-state defaults above have been replaced.**

Scale on `runtime_request_duration_seconds` p99 and on in-flight requests rather than on CPU. A reactive service under load shows queueing long before it shows CPU saturation.

---

## 6. Control-plane publication

The runtime configuration cache is populated by the control plane. An instance reports itself **unready** until that happens, so a publication outage degrades to "no new instances join" rather than "instances serve stale or empty policy".

Publication is **whole-snapshot**, never incremental. A partial update can apply a new budget alongside an old guardrail policy and leave the runtime in a combination nobody approved and nobody can reproduce. Swapping one immutable snapshot for another means every request sees a set of policies approved together, and `policy.version` on the response says which one.

### After publishing a stricter guardrail policy

Drain the response cache. Cached entries were guardrail-checked when they were first written, so a tightened policy does not apply to them until their TTL expires. This is why policy-configured TTLs are short.

---

## 7. Observability wiring

| Signal | Endpoint | Notes |
|---|---|---|
| Metrics | `GET /v1/metrics` | Prometheus format; **authenticate the scrape** |
| Traces | OTLP → `management.otlp.tracing.endpoint` | One span per stage |
| Logs | stdout, JSON in production | Trace and span ids on every line |
| Events | In-process by default | Replace `RuntimeEventPublisher` with a Kafka producer |

Sampling defaults to 1.0. AI calls are low-volume and expensive relative to ordinary HTTP traffic, and the one request worth tracing is always the one that was not sampled.

---

## 8. Secrets

The Runtime Service holds **no provider credentials**. That is the gateway's job, and it is the main reason a compromise here is a smaller event than it would otherwise be.

What it does hold:

| Secret | Storage |
|---|---|
| Platform API key digests | ConfigMap is acceptable — they are digests, not keys |
| OAuth2 issuer/JWKS URI | ConfigMap |
| mTLS client certificate | Secret, mounted as an SSL bundle |
| Redis / Postgres credentials | Secret |
