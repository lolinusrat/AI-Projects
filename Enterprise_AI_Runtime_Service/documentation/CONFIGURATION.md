# Configuration Guide

Two kinds of configuration, and the difference matters.

| | **Operator configuration** | **Control-plane configuration** |
|---|---|---|
| Where | `application.yml`, environment variables | Published to the runtime configuration cache |
| What | Infrastructure: URLs, pool sizes, timeouts, which cache | Policy: prompts, profiles, budgets, guardrails, approvals |
| Changing it | A deployment | A control-plane publication — no redeploy anywhere |
| Example | "use Redis for the response cache" | "which use cases are safe to cache at all" |

The `runtime.configuration.*` block in `application.yml` is a **local stand-in for the control plane**. In a real deployment it is empty and the control plane publishes. It exists so the service is runnable and testable without one, and so the shape of what the control plane publishes is written down somewhere executable.

---

## Operator configuration

### Security

```yaml
runtime:
  security:
    mode: OAUTH2          # NONE | API_KEY | OAUTH2
```

`NONE` logs a warning at startup and is only defensible when something in front of the service — a mesh, a gateway, mTLS — has already established identity.

**API keys are configured as digests, never keys.** A leaked config file or a `kubectl describe` of a ConfigMap should not hand anyone a working credential.

```yaml
runtime:
  security:
    mode: API_KEY
    api-keys:
      - id: retail-dashboard-2026-08
        application: retail-dashboard      # authoritative over any header
        digest: 9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08
        scopes: [ ai.invoke ]
```

```bash
# mint a key and compute its digest
KEY=$(openssl rand -hex 32); echo "key:    $KEY"
printf '%s' "$KEY" | shasum -a 256 | cut -d' ' -f1
```

OAuth2 uses the standard Spring resource-server properties:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://sso.internal/realms/platform
```

**mTLS is not in this enumeration.** Client certificates are configured on the server's SSL bundle one layer down and *compose* with any of these schemes rather than replacing them — a deployment can require both, and usually should.

### Model Gateway

```yaml
runtime:
  inference:
    gateway-url: https://ai-gateway.internal      # required
    connect-timeout: 5s
    max-connections: 200
    initial-backoff: 250ms
    backoff-multiplier: 2.0
    jitter: 0.5                    # without it, every instance retries in lockstep
    failure-rate-threshold: 50
    breaker-wait-duration: 30s
    breaker-sliding-window-size: 20
```

Per-request timeouts and attempt counts come from the **routing policy**, not from here — they are a property of the use case rather than of the deployment.

### Guardrails

```yaml
runtime:
  guardrails:
    url: https://guardrails.internal    # unset → development heuristic, NOT a control
    connect-timeout: 2s
    response-timeout: 5s
    max-connections: 100
```

Selection is on the presence of a URL rather than an `enabled` flag, so the production path follows from having the infrastructure instead of from remembering a second property.

> An empty string counts as unset. `${GUARDRAIL_SERVICE_URL:}` with the variable missing resolves to `""` — an earlier version treated that as *configured*, wired the remote executor against an empty base URL, and the fail-closed policy then blocked every request. Regression-tested in `RuntimeGuardrailConfigurationTest`.

### Caching

```yaml
runtime:
  cache:
    provider: caffeine        # caffeine | redis | none
    maximum-entries: 10000
    maximum-ttl: 1h           # backstop only; per-entry TTL comes from policy
    redis-timeout: 50ms       # a slow cache is a miss
```

`caffeine` is process-local and right for most deployments: Redis adds a network hop to every request to raise a hit rate usually driven by a small hot set each instance sees anyway. Choose `redis` when the workload has a long tail of expensive repeats worth sharing across the fleet.

### Retrieval

```yaml
runtime:
  retrieval:
    default-top-k: 5
    maximum-top-k: 20      # an unbounded topK is a DoS vector against the corpus
    fail-on-error: false   # true for citation-required use cases
```

`fail-on-error: false` suits a best-effort assistant — an answer without retrieved context beats no answer. Set `true` where a confident ungrounded answer is precisely the failure retrieval exists to prevent.

### Usage and events

```yaml
runtime:
  usage:
    in-memory-capacity: 10000     # only while the non-durable default store is in use
  events:
    buffer-size: 1024             # bounded: an unbounded buffer is an OOM under a slow consumer
```

### Observability

```yaml
management:
  tracing:
    sampling:
      probability: 1.0            # AI calls are low-volume and expensive; sample all of them
  otlp:
    tracing:
      endpoint: http://collector:4318/v1/traces
```

---

## Control-plane configuration

What the AI Control Plane publishes. Shown here in its local-properties form.

### Model profiles

A profile is an **execution envelope**, not a model. Note the absence of a provider, a model name, an endpoint or a credential — those are the gateway's to choose and hold.

```yaml
runtime:
  configuration:
    model-profiles:
      - name: enterprise-chat
        max-output-tokens: 4096        # a caller asking for more gets this
        context-window-tokens: 200000  # retrieval is trimmed to fit
        default-temperature: 0.2
        max-temperature: 1.0
        structured-output-supported: true
        streaming-supported: true

      - name: sovereign-only
        max-output-tokens: 2048
        context-window-tokens: 128000
        allowed-regions: [ australia ]  # enforced before the prompt leaves this service
```

### Prompts

```yaml
      prompts:
        - id: customer-summary
          version: v3.1
          current: true                    # served when a caller pins no version
          model-profile: enterprise-chat
          system-template: >-
            You are a customer service assistant for a retail bank.
            Never speculate about information you were not given.
          user-template: "Summarise the standing of customer {{customerId}}."
          required-variables: [ customerId ]
          allow-caller-system-prompt: false   # refused loudly, not dropped silently
          max-context-tokens: 8000
```

Several versions of one id may be published; `current: true` marks the default. Placeholders are substituted in **one pass**, so a variable whose *value* contains `{{...}}` is inert text rather than a template-injection primitive.

### Policies

Bindings are layered: a null selector field matches anything, and the most specific match wins **per policy type**. That is what lets one high-risk use case tighten its guardrails without restating the budget it is happy with.

```yaml
      policies:
        # Platform-wide defaults
        - guardrail:
            input-checks: [ PROMPT_INJECTION, JAILBREAK, PII ]
            output-checks: [ CONTENT_SAFETY ]
            failure-mode: BLOCK          # BLOCK | REDACT | ANNOTATE
            timeout: 2s
            fail-open: false             # an outage must not be a bypass
          budget:
            enforced: true               # false = observe only, block nothing
            limits:
              - { scope: REQUEST, period: REQUEST, max-tokens: 100000 }
              - { scope: TENANT,  period: MONTHLY, max-cost: 5000.00, currency: USD }
          evaluation:
            synchronous-checks:  [ SCHEMA_VALIDATION ]
            asynchronous-checks: [ QUALITY_SCORE ]
            sample-rate: 0.1
          approval:
            mode: AUTOMATIC              # AUTOMATIC | MANUAL | DEFERRED
          routing:
            request-timeout: 60s
            max-attempts: 2
            streaming-allowed: true
          cache:
            enabled: false

        # One use case overrides only what it needs
        - use-case: policy-qa
          evaluation:
            synchronous-checks:  [ CITATION_VALIDATION, GROUNDEDNESS ]
            asynchronous-checks: [ LLM_AS_JUDGE ]
            sample-rate: 0.25
          cache:
            enabled: true
            ttl: 5m
```

#### Budget scopes and periods

`scope`: `REQUEST` · `APPLICATION` · `TENANT` · `USER`
`period`: `REQUEST` · `HOURLY` · `DAILY` · `MONTHLY`

Counters are keyed `scope:subject:period` (`tenant:acme:2026-08`), so a monthly cap rolls over by addressing a different key — there is no reset job to fail silently at midnight on the first.

**A cap can be overshot by at most one request's cost.** The runtime does not hold the price catalog, so it cannot price a request before it runs; it refuses when a counter is already at its ceiling. Closing that gap would mean duplicating the gateway's catalog here and watching it drift.

#### Rolling out a new cap safely

```yaml
budget:
  enforced: false        # evaluate and record; refuse nothing
```

Watch `budget.would_block` in the logs for a week, then flip it.

#### Guardrail checks

Input: `PROMPT_INJECTION` · `JAILBREAK` · `PII` · `CONTENT_POLICY`
Output: `HALLUCINATION` · `CITATION_VALIDATION` · `SCHEMA_VALIDATION` · `CONTENT_SAFETY`

#### Evaluation checks

Synchronous (local, deterministic, may block): `SCHEMA_VALIDATION` · `CITATION_VALIDATION` · `GROUNDEDNESS`
Asynchronous (needs a model, never blocks): `QUALITY_SCORE` · `LLM_AS_JUDGE` · `BENCHMARK`

Listing a model-graded check as synchronous is a configuration mistake; the runtime logs it and skips it rather than approximating it inline.

`GROUNDEDNESS` inline is a **lexical proxy**, useful as a signal and usually a mistake to configure as blocking.

---

## Environment variables

| Variable | Maps to |
|---|---|
| `RUNTIME_SECURITY_MODE` | `runtime.security.mode` |
| `MODEL_GATEWAY_URL` | `runtime.inference.gateway-url` |
| `GUARDRAIL_SERVICE_URL` | `runtime.guardrails.url` |
| `RUNTIME_CACHE_PROVIDER` | `runtime.cache.provider` |
| `RUNTIME_ENVIRONMENT` | `runtime.configuration.environment` |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | Trace collector |

`runtime.configuration.environment` is checked against every published snapshot. A snapshot scoped to another environment is **refused**, not served — staging policy reaching a production instance is a deployment mistake that otherwise presents as subtly wrong behaviour an auditor finds rather than a monitor.
