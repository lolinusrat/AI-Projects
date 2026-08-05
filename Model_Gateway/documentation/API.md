# API Reference

The wire contract between the Enterprise AI Runtime Service and the Model
Gateway. Everything is under `/internal`, and this API is not routable from
outside the mesh.

Content type is `application/json` throughout, except `/internal/chat/stream`
which returns `text/event-stream`.

---

## `POST /internal/chat`

### Request

```json
{
  "requestId": "optional; generated when absent",
  "modelProfile": "enterprise-chat",
  "messages": [
    {"role": "system", "content": [{"type": "text", "text": "Be concise."}]},
    {"role": "user",   "content": [{"type": "text", "text": "Summarise this."}]}
  ],
  "parameters": {
    "temperature": 0.2,
    "maxOutputTokens": 1024,
    "stopSequences": ["END"],
    "reasoningEffort": "medium"
  },
  "tools": [
    {"name": "lookup_order", "description": "Fetch an order",
     "parameters": {"type": "object", "properties": {"id": {"type": "string"}}}}
  ],
  "toolChoice": {"mode": "auto"},
  "responseFormat": {"kind": "json_schema", "name": "summary",
                     "schema": {"type": "object"}, "strict": true},
  "attribution": {
    "tenantId": "acme",
    "applicationId": "retail-customer-service",
    "useCase": "customer-summary",
    "environment": "production",
    "region": "australia",
    "principalId": "user-4821"
  },
  "metadata": {}
}
```

`modelProfile` is a **logical** name. There is no field in which a caller can
name a provider or a vendor model — see [DESIGN.md §4](DESIGN.md#4-the-public-api).

### Content parts

| `type` | Fields | Notes |
|---|---|---|
| `text` | `text` | |
| `image` | `mediaType`, and exactly one of `data` (base64) or `uri` | Requires `vision` |
| `audio` | `mediaType`, `data` | Requires `audio_input` |
| `tool_call` | `id`, `name`, `arguments` | Assistant turns replaying prior tool use |
| `tool_result` | `toolCallId`, `text`, `error` | The result of executing a tool |

### `toolChoice.mode`

`auto` · `none` · `required` (some tool) · `required_tool` (with `name`)

### `responseFormat.kind`

`text` · `json_object` (valid JSON) · `json_schema` (constrained decoding —
a materially stronger guarantee, never silently downgraded)

### Response `200`

```json
{
  "requestId": "…",
  "content": [{"type": "text", "text": "…"}],
  "text": "…",
  "modelProfile": "enterprise-chat",
  "provider": "anthropic",
  "deployment": "anthropic-prod",
  "model": "claude-sonnet-5",
  "finishReason": "STOP",
  "usage": {
    "inputTokens": 812, "outputTokens": 96,
    "cachedInputTokens": 640, "cacheWriteTokens": 0,
    "reasoningTokens": 0, "totalTokens": 908
  },
  "cost": {
    "provider": "anthropic", "model": "claude-sonnet-5",
    "inputCost": 0.0007080000, "outputCost": 0.0014400000,
    "cacheCost": 0E-10, "totalCost": 0.0021480000, "currency": "USD"
  },
  "latencyMillis": 1840,
  "attempts": 1,
  "routingTrail": [
    {"provider": "anthropic", "deployment": "anthropic-prod",
     "model": "claude-sonnet-5", "outcome": "SUCCESS", "latencyMillis": 1830}
  ],
  "metadata": {}
}
```

`finishReason` — `STOP` · `LENGTH` · `TOOL_CALLS` · `CONTENT_FILTER` · `UNKNOWN`

`routingTrail` is every attempt in order. It answers "why did this take four
seconds and land on OpenAI when the profile says Anthropic?" — otherwise
answerable only by correlating logs across two services.

`metadata` may carry `gateway.usage.estimated: "true"`, meaning the provider
reported no usage and the figures are the gateway's estimate.

---

## `POST /internal/chat/stream`

Same request body. Returns `text/event-stream`.

```
data: {"type":"MESSAGE_START","provider":"anthropic","model":"claude-sonnet-5"}

data: {"type":"TEXT_DELTA","text":"The order "}

data: {"type":"TEXT_DELTA","text":"was shipped."}

data: {"type":"MESSAGE_COMPLETE","finishReason":"STOP",
       "usage":{"inputTokens":812,"outputTokens":96,"totalTokens":908},
       "cost":{"totalCost":0.0021480000,"currency":"USD"}}
```

**Guaranteed sequence**, whichever provider served it:

1. exactly one `MESSAGE_START`
2. zero or more `TEXT_DELTA` / `TOOL_CALL_DELTA`
3. exactly one terminal event — `MESSAGE_COMPLETE` (with usage **and** cost) or
   `ERROR`

`TOOL_CALL_DELTA` carries `{index, id, name, argumentsDelta}`. Arguments arrive
as partial JSON and are only valid once the stream ends.

A failure **before** the first chunk is failed over transparently. A failure
**after** arrives as an `ERROR` event rather than a broken connection —
restarting would duplicate the delivered prefix.

---

## `POST /internal/embeddings`

```json
{"modelProfile": "enterprise-embed",
 "inputs": ["first", "second"],
 "dimensions": 1024,
 "attribution": {"applicationId": "search-indexer"}}
```

```json
{"requestId": "…", "vectors": [[0.01, …], [0.02, …]], "dimensions": 1024,
 "provider": "openai", "model": "text-embedding-3-large",
 "usage": {"inputTokens": 12, "outputTokens": 0}, "cost": {…}}
```

`vectors` is in **input order**, whatever order the vendor returned them in.

---

## `POST /internal/tools`

A chat request constrained to tool selection. `tools` is required and
`toolChoice` defaults to `required`.

```json
{"requestId": "…",
 "toolCalls": [{"id": "call_1", "name": "lookup_order", "arguments": "{\"id\":\"A-1\"}"}],
 "text": "", "finishReason": "TOOL_CALLS", "usage": {…}, "cost": {…}}
```

`toolCalls` may be **empty**: a model asked to pick a tool can decline and answer
in prose, and providers differ on whether they enforce `required` strictly. The
gateway reports what happened rather than manufacturing a call.

---

## `GET /internal/models`

```json
[{"modelProfile": "enterprise-chat",
  "description": "General-purpose conversational model",
  "capabilities": ["chat", "streaming", "tool_calling", "vision"],
  "contextWindow": 200000, "maxOutputTokens": 32768,
  "routeCount": 2, "available": true}]
```

Capabilities are the **union** across routes; the context window is the
**minimum**. A request needing vision can be served if some route has it, but a
prompt only fits if it fits wherever failover might send it.

Vendor model names are never reported.

---

## `GET /internal/providers`

An operations view. The Runtime Service has no reason to call it.

```json
[{"provider": "anthropic", "wireProtocol": "anthropic-messages",
  "capabilities": ["chat", "streaming", "tool_calling", "vision"],
  "deployments": [
    {"deployment": "anthropic-prod", "region": "global", "enabled": true,
     "health": "HEALTHY", "circuitState": "CLOSED",
     "successRate": 0.998, "averageLatencyMillis": 1420}]}]
```

---

## `GET /internal/health`

```json
{"status": "up", "providers": 3, "deployments": 4, "profiles": 3, "unhealthy": []}
```

`up` · `degraded` (some deployments offline) · `down` (none routable)

A gateway with two of three providers healthy reports `degraded` and keeps
serving — it is doing exactly what it was built for, and a load balancer must
not remove it for that.

---

## Errors

Every failure uses one envelope:

```json
{"error": {"type": "rate_limited",
           "message": "deployment 'openai/openai-prod' is at its request ceiling of 500/min",
           "details": {"scope": "provider-rpm", "retryAfterSeconds": 3, "retryable": true}}}
```

| `type` | Status | Retryable | Meaning |
|---|---|---|---|
| `invalid_request` | 400 | no | Malformed or self-contradictory |
| `model_not_found` | 404 | no | Profile does not resolve to a reachable deployment |
| `capability_not_supported` | 422 | no | The model cannot do what the request needs |
| `context_window_exceeded` | 422 | no | Prompt plus reserved output does not fit |
| `rate_limited` | 429 | yes | Vendor or gateway budget hit; honour `Retry-After` |
| `quota_exceeded` | 429 | yes | The application's own quota; failover will not help |
| `authentication_failed` | 502 | no | **The gateway's** vendor credential was rejected |
| `provider_unavailable` | 503 | yes | Failover exhausted |
| `provider_timeout` | 504 | yes | No response within the deployment's timeout |
| `provider_error` | 502 | varies | Unresolvable vendor error |
| `provider_mapping_error` | 502 | no | The payload did not match its documented shape |

**Branch on `details.retryable`, not on the status.** The gateway is the only
component that knows whether a given vendor's 500 was a transient blip or a
permanently malformed request, so it decides once.

`authentication_failed` is **502, not 401**: the caller's credential was fine;
ours was rejected. A 401 would tell the caller to re-authenticate and retry into
the same wall.

`Retry-After` is set as a header as well as in the body, so a proxy that honours
it need not parse our JSON.

No vendor status code, error body or exception class name ever appears in a
response.
