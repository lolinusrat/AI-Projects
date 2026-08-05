# API Reference

The wire contract between the Enterprise AI SDK and the Runtime Service.

**Who is the tolerant reader.** Requests here ignore unknown properties, because a newer SDK may send a field this build has not been taught and a 400 would break every application that upgraded its client library first. Responses may gain fields, because the SDK's response types are the tolerant ones. In short: whoever lags must tolerate.

---

## `POST /v1/chat`

### Request

```json
{
  "promptId": "customer-summary",
  "promptVersion": "v3.1",
  "variables": { "customerId": "cust-42" },
  "systemPrompt": "Answer in British English.",
  "messages": [ { "role": "USER", "content": "and the balance?" } ],
  "modelProfile": "enterprise-chat",
  "maxOutputTokens": 512,
  "temperature": 0.2,
  "responseSchema": { "type": "object", "required": ["summary"] },
  "rag":      { "enabled": true, "query": "refund policy", "topK": 5 },
  "approval": { "required": true, "reason": "releasing customer data" },
  "agentId": "claims-agent",
  "cacheable": true,
  "evaluate": true,
  "context": { "traceId": "...", "requestId": "...", "applicationId": "..." }
}
```

| Field | Notes |
|---|---|
| `promptId` | Reference to an approved prompt. **Mutually exclusive with `prompt`.** |
| `prompt` | Literal text, for ad hoc and migration traffic. Stamped `inline` in the ledger so ungoverned calls stay identifiable. |
| `promptVersion` | Pins a version. Meaningless without `promptId`, and refused if sent with literal text. |
| `variables` | Substituted into the operator-authored template only — never into user messages. |
| `systemPrompt` | Honoured only where the prompt permits it; otherwise refused, not silently dropped. |
| `messages` | Conversation turns, oldest first. Passed to the model verbatim. |
| `modelProfile` | An operator-owned policy name, e.g. `enterprise-chat`. |
| `maxOutputTokens`, `temperature` | Preferences. The profile's ceiling wins if lower. |
| `responseSchema` | JSON Schema, forwarded to the gateway for constrained decoding. |
| `cacheable` | A caller may opt **out**. Policy is what enables caching in the first place. |
| `context` | Mirrors the headers; the least trusted identity source. |

**There is no field for a model, a provider, an endpoint or a credential.** That absence is what makes the governance story hold: an application cannot route around policy through this API because the API has nowhere to express it.

### Headers

| Header | Purpose |
|---|---|
| `Authorization: Bearer …` or `X-API-Key` | Platform credential |
| `traceparent` | W3C trace context — the AI call joins the caller's existing trace |
| `X-Enterprise-AI-Application` | **Overridden by the authenticated principal**, so spend cannot be misattributed |
| `X-Enterprise-AI-Use-Case` | |
| `X-Enterprise-AI-Environment` | |
| `X-Enterprise-AI-Region` | Enforced against the profile's data-residency rules |
| `X-Enterprise-AI-Tenant` | What chargeback settles against |
| `X-Enterprise-AI-User` | Superseded by the JWT subject on an on-behalf-of token |
| `X-Enterprise-AI-Session` | |
| `X-Enterprise-AI-Request-Id` | Echoed on errors and used as the ledger key |

### Response — `200 OK`

```json
{
  "content": "The account is in good standing.",
  "structured": { "summary": "..." },
  "provider": "anthropic",
  "model": "claude-opus-5",
  "modelProfile": "enterprise-chat",
  "promptVersion": "v3.1",
  "usage":  { "inputTokens": 1240, "outputTokens": 180, "cachedInputTokens": 900 },
  "cost":   { "inputCost": "0.00170000", "outputCost": "0.00450000", "currency": "USD" },
  "finishReason": "STOP",
  "cached": false,
  "evaluationScore": 0.93,
  "metadata": { "policy.version": "config-7" }
}
```

Notes:

- **Cost is a string.** These figures aggregate into per-tenant chargeback and JSON's number type is a double; serialising a decimal as a number loses precision immediately before it reaches the ledger. Rendered in plain notation, never scientific.
- `promptVersion` is the governance field: it answers *why did this answer look like that*, six months and two prompt revisions later.
- `cached: true` sets `finishReason: CACHED` and **zeroes cost** while retaining usage — replaying the original cost would inflate chargeback by exactly the amount the cache saved.
- `evaluationScore` is nullable by design. Its absence means nothing: safety-critical checks block a failing response before it reaches you, and expensive scoring is asynchronous or sampled.

---

## `POST /v1/chat/stream`

Same request body. Responds `text/event-stream`.

```
data: {"type":"delta","text":"The account "}

data: {"type":"delta","text":"is in good standing."}

data: {"type":"final","finishReason":"STOP","provider":"anthropic","model":"claude-opus-5",
       "usage":{"inputTokens":1240,"outputTokens":180,"cachedInputTokens":900},
       "cost":{"inputCost":"0.00170000","outputCost":"0.00450000","currency":"USD"}}

data: [DONE]
```

| Event | Meaning |
|---|---|
| `delta` | Incremental text |
| `final` | Exactly one per successful stream, carrying usage and cost |
| `error` | A failure after the response was committed |

**The stream never ends in silence.** A stream that simply stops leaves a caller unable to tell a finished answer from a dropped connection, and leaves the call unmetered.

**Errors before the first byte** are returned as a normal HTTP status (403, 402, 404 …). Only errors *after* the 200 has been committed travel as an `error` event — an SSE error inside a 200 would tell the SDK the request succeeded and then contradict itself in the body.

**No read timeout.** A stream may legitimately pause between tokens while a model reasons.

**Cancellation propagates** to the gateway, and still writes a usage row: a caller who navigates away has spent tokens, and without that row the spend arrives on an invoice with nothing to attribute it to.

---

## Errors

Every failure returns the same envelope. The SDK switches on `error.type`, falling back to HTTP status when the body is missing or unparseable.

```json
{
  "error": {
    "type": "budget_exceeded",
    "message": "budget exceeded for tenant:acme:2026-08: 412.50 of 400.00 cost",
    "details": { "scope": "tenant:acme:2026-08", "spent": "412.50", "limit": "400.00", "unit": "cost" }
  }
}
```

| `error.type` | Status | Details | Retryable |
|---|---|---|---|
| `invalid_request` | 400 | `reasons[]` | No |
| `prompt_not_found` | 404 | `promptId`, `promptVersion`, `reason` | No |
| `policy_violation` | 403 | `policy`, `reasons[]` | No |
| `guardrail_violation` | 422 | `guardrail`, `checks[]`, `reasons[]`, `phase` | No |
| `budget_exceeded` | 402 | `scope`, `spent`, `limit`, `unit` | No |
| `rate_limited` | 429 | `scope`, `retryAfterSeconds` | After the delay |
| `approval_required` | 428 | `approvalId`, `status` | With the same id |
| `approval_rejected` | 403 | `approvalId`, `reason` | No |
| `configuration_error` | 503 | `reasons[]` | Yes |
| `provider_error` | 502 | `provider`, `providerStatus`, `retryable` | Per the gateway |
| `retrieval_error` | 502 | `strategy`, `retryable` | Sometimes |
| `evaluation_error` | 502 | `failedChecks`, `score` | No |
| `internal_error` | 500 | `requestId` | Yes |

**Policy refusals are 4xx, not 5xx.** They are not server errors, and returning 5xx would put every guardrail block and budget cap on the error-rate dashboard and page somebody for the platform working exactly as configured.

**402 Payment Required** for a budget refusal is deliberate: the request is well-formed and permitted, and the money has run out.

Guardrail errors **never echo the offending text**. Returning the input that tripped an injection detector hands an attacker a free oracle for tuning the next attempt; returning the output that tripped a PII detector re-emits the PII through the error path meant to contain it.

Unexpected failures return a fixed message and the request id — an arbitrary exception message can carry a connection string, a file path or a fragment of a prompt.

---

## Operational endpoints

### `GET /v1/health` — liveness, unauthenticated

```json
{ "status": "UP" }
```

Dependency-free by design. If it checked the Model Gateway, a gateway outage would restart every runtime instance simultaneously, adding a fleet-wide cold start to an incident the restarts cannot fix.

### `GET /v1/ready` — readiness, unauthenticated

```json
{
  "status": "UP",
  "checks": {
    "configuration": "UP",
    "configurationVersion": "config-7",
    "modelGateway": "UP"
  }
}
```

`503` until the control plane has published configuration **and** the gateway answers. A freshly started instance with an empty cache is alive but can only refuse requests; reporting it ready produces a burst of 503s during every deployment.

### `GET /v1/metrics` — Prometheus, **authenticated**

Not open, unlike the probes: it exposes per-application and per-use-case spend, which is commercially sensitive inside a large organisation — and unlike a Kubernetes probe, Prometheus can present a credential.

### Approvals — requires scope `ai.approve`

```
GET  /v1/approvals                       # everything awaiting review
GET  /v1/approvals/{approvalId}          # one decision's status
POST /v1/approvals/{approvalId}/decision # { "approved": true, "approver": "...", "reason": "..." }
```

A second decision on the same approval returns `409` rather than silently overwriting the first.
