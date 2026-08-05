# Examples

Every example below runs against the local stack:

```bash
docker compose up -d
export HOST=http://localhost:8081
```

A helper for the identity headers the SDK normally sets for you:

```bash
ai() {
  curl -s "$HOST$1" \
    -H 'Content-Type: application/json' \
    -H 'X-Enterprise-AI-Application: retail-dashboard' \
    -H 'X-Enterprise-AI-Use-Case: customer-summary' \
    -H 'X-Enterprise-AI-Environment: local' \
    -H 'X-Enterprise-AI-Region: australia' \
    -H 'X-Enterprise-AI-Tenant: acme' \
    -H 'X-Enterprise-AI-User: alice@example.com' \
    "${@:2}"
}
```

---

## 1. A governed request

The normal shape: a prompt *reference*, runtime variables, and a profile name.

```bash
ai /v1/chat -d '{
  "promptId": "customer-summary",
  "variables": { "customerId": "cust-42" },
  "modelProfile": "enterprise-chat"
}' | jq
```

The response carries the governance metadata that makes the call auditable six months later — `promptVersion` says which approved template ran, `provider` and `model` say what the profile resolved to on the day:

```json
{
  "content": "The account is in good standing...",
  "provider": "anthropic",
  "model": "claude-opus-5",
  "modelProfile": "enterprise-chat",
  "promptVersion": "v3.1",
  "usage": { "inputTokens": 1240, "outputTokens": 180, "cachedInputTokens": 900 },
  "cost": { "inputCost": "0.00170000", "outputCost": "0.00450000", "currency": "USD" },
  "finishReason": "STOP",
  "cached": false
}
```

---

## 2. Streaming

```bash
ai /v1/chat/stream -N \
  -H 'Accept: text/event-stream' \
  -d '{"promptId":"customer-summary","variables":{"customerId":"cust-42"}}'
```

The last event before `[DONE]` carries usage and cost, so a streamed call is metered exactly like a blocking one:

```
data: {"type":"delta","text":"The account "}
data: {"type":"delta","text":"is in good standing."}
data: {"type":"final","finishReason":"STOP","usage":{...},"cost":{...}}
data: [DONE]
```

---

## 3. Retrieval-augmented, with citation validation

`policy-qa` is configured to validate citations inline. A model inventing a plausible source is caught before the answer is returned.

```bash
ai /v1/chat \
  -H 'X-Enterprise-AI-Use-Case: policy-qa' \
  -d '{
    "promptId": "policy-qa",
    "messages": [{ "role": "USER", "content": "How long do refunds take?" }],
    "rag": { "enabled": true, "query": "refund processing time", "topK": 5 }
  }' | jq
```

---

## 4. Structured output

The schema is **sent to the platform**, not described in prose inside the prompt — a schema the gateway can hand to a provider's structured-output mode is enforced during generation. "Please reply with JSON" is a request the model is free to ignore, usually at 3am.

```bash
ai /v1/chat -d '{
  "promptId": "customer-summary",
  "variables": { "customerId": "cust-42" },
  "responseSchema": {
    "type": "object",
    "required": ["summary", "riskScore"],
    "properties": {
      "summary":   { "type": "string" },
      "riskScore": { "type": "integer" }
    }
  }
}' | jq .structured
```

---

## 5. Policy in action

### A profile that forbids streaming

```bash
ai /v1/chat/stream -H 'Accept: text/event-stream' -d '{
  "promptId": "customer-summary",
  "variables": { "customerId": "cust-42" },
  "modelProfile": "cheap-batch"
}' | jq
# → 403 policy_violation
```

### Data residency, enforced before the prompt leaves the service

```bash
curl -s $HOST/v1/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Enterprise-AI-Application: retail-dashboard' \
  -H 'X-Enterprise-AI-Environment: local' \
  -H 'X-Enterprise-AI-Region: us-east' \
  -d '{"promptId":"customer-summary","variables":{"customerId":"c-1"},
       "modelProfile":"sovereign-only"}' | jq
# → 403 policy_violation — nothing was sent anywhere
```

### The caller cannot name a model

Extra fields are ignored rather than rejected, because a newer SDK may send fields this build has not been taught. Fields that would constitute policy evasion simply have nowhere to land:

```bash
ai /v1/chat -d '{
  "promptId": "customer-summary",
  "variables": { "customerId": "cust-42" },
  "model": "gpt-4o",
  "provider": "openai",
  "apiKey": "sk-not-a-real-key"
}' | jq .provider
# → "anthropic"   (the profile decided, not the request body)
```

---

## 6. Human-in-the-loop approval

A caller may always ask for *more* scrutiny than policy requires:

```bash
ai /v1/chat -d '{
  "promptId": "customer-summary",
  "variables": { "customerId": "cust-42" },
  "approval": { "required": true, "reason": "releasing customer data" }
}' | jq
```

```json
{ "error": { "type": "approval_required",
             "details": { "approvalId": "apr-3f2a…", "status": "pending" } } }
```

The reviewer's side:

```bash
curl -s $HOST/v1/approvals | jq

curl -s -X POST $HOST/v1/approvals/apr-3f2a…/decision \
  -H 'Content-Type: application/json' \
  -d '{"approved":true,"approver":"reviewer@example.com"}' | jq
```

---

## 7. Errors an application should handle

| Trigger | Result |
|---|---|
| `{}` | `400 invalid_request` — names the field and what would be valid |
| `{"promptId":"x","prompt":"y"}` | `400 invalid_request` — mutually exclusive |
| `{"promptId":"no-such-prompt"}` | `404 prompt_not_found` |
| `{"promptId":"customer-summary"}` with no variables | `400` naming `customerId` |
| Budget exhausted | `402 budget_exceeded` with the exact counter |
| Injection detected | `422 guardrail_violation` — never echoing the input back |

```bash
ai /v1/chat -d '{"promptId":"customer-summary"}' | jq .error
```

---

## 8. Observability

```bash
curl -s $HOST/v1/ready | jq            # configuration + gateway
curl -s $HOST/v1/metrics | grep runtime_

open http://localhost:16686            # Jaeger — one span per pipeline stage
open http://localhost:9090             # Prometheus
```

The stage breakdown is what makes a latency regression diagnosable: a single end-to-end timer says requests got slower, `runtime_stage_duration_seconds` says it was retrieval.

---

## 9. Calling it from an application

Applications do not write the HTTP above. They depend on the [Enterprise AI SDK](../../Enterprise_AI_SDK):

```java
ChatResponse response = enterpriseAI.chat(
        ChatRequest.builder()
                .promptId("customer-summary")
                .variable("customerId", customerId)
                .addMessage(Message.user(question))
                .tenantId(tenant)
                .build());

response.content();          // the answer
response.cost().totalCost(); // BigDecimal, for chargeback
response.promptVersion();    // which approved version ran
```

The SDK sets the identity headers, propagates `traceparent`, retries only transient failures and maps the error envelope to typed exceptions.
