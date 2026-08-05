# Enterprise AI Model Gateway

The single abstraction layer between the **Enterprise AI Runtime Service** and
every AI model provider. It is the only component in the platform that holds
vendor credentials, speaks a vendor wire format, or knows which concrete model a
logical profile resolves to.

```http
POST /internal/chat
{
  "modelProfile": "enterprise-chat",
  "messages": [{"role": "user", "content": [{"type": "text", "text": "Summarise this."}]}],
  "attribution": {"tenantId": "acme", "applicationId": "retail-customer-service"}
}
```

```json
{
  "text": "…",
  "provider": "anthropic",
  "model": "claude-sonnet-5",
  "usage": {"inputTokens": 812, "outputTokens": 96, "cachedInputTokens": 640},
  "cost": {"totalCost": 0.0018440000, "currency": "USD"},
  "attempts": 1
}
```

The caller named a **profile**. The gateway chose the provider, the deployment
and the model; authenticated to the vendor; enforced the account's rate limits;
normalised the token counts; priced the call; and recorded it. None of that is
visible to the caller, and none of it is repeated in any other service.

---

## Why it exists

| Event | Adapters in every application | This gateway |
|---|---|---|
| A vendor changes its wire format | Every application upgrades and redeploys | One service releases |
| An API key is rotated or leaked | The key is in every application's secret store | One rotation, one blast radius |
| The organisation adds a provider | Every application needs a new library version | A catalog edit |
| A model is deprecated | Migration coordinated across every team | A catalog edit |

Applications never see a vendor model name, so migrating off one is a
configuration change rather than a coordinated release.

## What it deliberately does not own

Prompt registry, guardrails, retrieval, budgets, approval workflow, evaluation
and agent orchestration all belong to the **Runtime Service** and the **Control
Plane**. The gateway executes routing policy; it owns none of it.

---

## Providers

| Provider | Wire format | Auth | Streaming |
|---|---|---|---|
| OpenAI | chat completions | API key | SSE |
| Anthropic | Messages | API key (`x-api-key`) | SSE, named events |
| Google Gemini | `generateContent` | API key (`x-goog-api-key`) | SSE (`alt=sse`) |
| Amazon Bedrock | Converse (AWS SDK) | IAM | AWS event stream |
| Azure OpenAI | chat completions, Azure addressing | API key or Entra ID | SSE |
| vLLM | OpenAI-compatible | none / mTLS | SSE |
| Ollama | native `/api/chat` | none / mTLS | NDJSON |

Adding one means implementing `ModelProvider` and registering a bean. Everything
after that is catalog configuration.

## Modules

```
gateway-common · gateway-capabilities · gateway-auth · gateway-provider
gateway-token · gateway-rate-limit · gateway-health · gateway-routing
gateway-observability · provider-{openai,anthropic,gemini,bedrock,
azure-openai,vllm,ollama} · gateway-api · integration-tests
```

Modules below `gateway-api` carry no Spring stereotypes — all wiring is
constructor injection declared in one configuration class.

---

## Running it

```bash
mvn clean install          # no Docker needed
mvn -Pintegration-tests verify   # Testcontainers: PostgreSQL + Redis + WireMock
```

Java 21 and Maven 3.9. If you would rather not install them:

```bash
docker run --rm -v "$PWD":/w -v "$HOME/.m2":/root/.m2 -w /w \
  maven:3.9-eclipse-temurin-21 mvn verify
```

Locally with its infrastructure:

```bash
export OPENAI_API_KEY=…  ANTHROPIC_API_KEY=…
docker compose up --build
curl localhost:8081/internal/models
```

## Configuration

Operational settings live under `gateway`; the catalog — deployments, model
profiles, prices — under `gateway.catalog`. The catalog contains **references**
to secrets, never secrets:

```yaml
gateway:
  catalog:
    deployments:
      - id: anthropic-prod
        provider: anthropic
        base-url: https://api.anthropic.com
        credential:
          type: api-key
          ref: env:ANTHROPIC_API_KEY      # a pointer, resolved at request time
          header-name: x-api-key
        requests-per-minute: 400
        tokens-per-minute: 600000

    profiles:
      - name: enterprise-chat
        strategy: PRIORITY
        failover: true
        routes:
          - deployment: anthropic-prod
            model: claude-sonnet-5
            capabilities: [chat, streaming, tool_calling, vision, prompt_caching]
            context-window: 200000
            max-output-tokens: 64000
```

In a full deployment this is published by the AI Control Plane;
`CatalogSource` is the seam. See [`documentation/DESIGN.md`](documentation/DESIGN.md) §16.

## Observability

`enterprise.gateway.{request.duration, provider.latency, provider.calls, errors,
tokens, cost, failovers, rate.limited, stream.duration, usage.estimated,
cost.unpriced}`, plus a child span per provider invocation and a durable usage
ledger row per request.

Tenant, user and request identifiers are **excluded from metric tags** — they
are unbounded, and that is how a monitoring bill overtakes the AI bill. They
travel on traces and in the ledger.

## Documentation

- [`documentation/DESIGN.md`](documentation/DESIGN.md) — architecture, request
  lifecycle, and the reasoning behind each decision
- [`documentation/API.md`](documentation/API.md) — the wire contract
- [`documentation/PROVIDER_ONBOARDING.md`](documentation/PROVIDER_ONBOARDING.md) — adding a provider
- [`documentation/OPERATIONS.md`](documentation/OPERATIONS.md) — runbook
- [`documentation/DEPLOYMENT.md`](documentation/DEPLOYMENT.md) — deploying it
