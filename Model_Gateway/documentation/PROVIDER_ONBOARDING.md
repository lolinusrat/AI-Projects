# Onboarding a Provider

Two different tasks share this name, and they cost very different amounts.

| Task | Effort | Requires a release |
|---|---|---|
| **Adding a deployment** of a provider the gateway already speaks | A catalog edit | No |
| **Adding a provider** whose wire format is new to the gateway | One module | Yes |

Almost everything an operator wants is the first. Standing up a second Anthropic
account in another region, shifting a profile to a different vendor, disabling a
misbehaving endpoint — all configuration.

---

## Part 1 — A new deployment (no code)

Add it to the catalog. The gateway picks it up on the next refresh.

```yaml
gateway:
  catalog:
    deployments:
      - id: anthropic-apse2              # unique
        provider: anthropic              # must match an adapter's providerId
        base-url: https://api.anthropic.com
        region: australia                # used by region-pinned profiles
        credential:
          type: api-key
          ref: env:ANTHROPIC_APSE2_KEY   # a reference, never a secret
          header-name: x-api-key
        timeout: 120s
        connect-timeout: 5s
        requests-per-minute: 400         # 0 = unlimited
        tokens-per-minute: 600000
        max-concurrent: 64               # per gateway instance — see DESIGN.md §8.3
        priority: 10                     # lower wins
        enabled: true                    # the kill switch
```

Then point a profile at it:

```yaml
    profiles:
      - name: enterprise-chat
        strategy: PRIORITY               # PRIORITY | LOWEST_LATENCY | LOWEST_COST | WEIGHTED
        failover: true
        max-attempts: 3
        pin-region: false
        routes:
          - deployment: anthropic-apse2
            model: claude-sonnet-5       # the vendor's name; applications never see it
            priority: 10
            weight: 1                    # used by WEIGHTED
            capabilities: [chat, streaming, tool_calling, vision, prompt_caching,
                           system_prompt, stop_sequences]
            context-window: 200000
            max-output-tokens: 64000
            max-images: 20
            max-image-bytes: 5242880
            image-types: [image/png, image/jpeg, image/gif, image/webp]
```

And price it, per million tokens:

```yaml
    prices:
      - provider: anthropic
        model: claude-sonnet-5
        input: 3.00
        output: 15.00
        cached-input: 0.30
        cache-write: 3.75
```

### Declaring capabilities

Declare what the **model** can do. The gateway intersects that with what the
**adapter** has implemented, so over-declaring is safe — the intersection
removes anything unsupported and the route is simply not offered for requests
needing it.

Under-declaring is the one to avoid: it silently withdraws a route from requests
it could have served.

An unknown capability name is skipped with a warning rather than failing the
load, so a catalog published by a newer control plane does not take the gateway
down.

### Verifying

```bash
curl localhost:8081/internal/providers | jq '.[] | select(.provider=="anthropic")'
curl localhost:8081/internal/models    | jq '.[] | select(.modelProfile=="enterprise-chat")'
```

A deployment that does not appear was rejected at load — check the logs for
`skipping deployment`.

---

## Part 2 — A new provider (one module)

### 1. Create the module

```xml
<artifactId>provider-acme</artifactId>
<dependencies>
  <dependency>
    <groupId>com.enterprise.ai</groupId>
    <artifactId>gateway-provider</artifactId>
  </dependency>
</dependencies>
```

Register it in the parent's `<modules>` and `<dependencyManagement>`.

### 2. Write the wire types

One file, `AcmeWire.java`, holding every request and response record. Keeping it
in one file is deliberate: this is a contract with an external system, and a
reviewer checking it against the vendor's published schema should be able to
read all of it at once.

Annotate response types `@JsonIgnoreProperties(ignoreUnknown = true)`. The vendor
adds fields on their schedule, not yours; a strict reader turns every one of
their feature launches into an outage here.

Keep the vendor's field names, snake_case and all. Renaming them to Java
conventions needs an annotation per field, and every missing annotation is a
silent mapping bug rather than a compile error.

### 3. Write the mappers

`AcmeRequestMapper` and `AcmeResponseMapper`. Two things need care.

**Token usage.** Map onto `TokenUsage`'s invariants, not the vendor's field
names:

- `cachedInputTokens` must be a **subset** of `inputTokens`
- `reasoningTokens` must be a **subset** of `outputTokens`

If the vendor reports cache reads *alongside* input tokens rather than within
them — Anthropic and Bedrock both do — add them in. Getting this wrong
under-reports spend by exactly the amount caching saved.

**Finish reasons.** Map onto `FinishReason` and never pass a raw value through.
Return `UNKNOWN` for anything unrecognised so a vendor inventing a new reason
degrades to a mapped response rather than an exception.

### 4. Implement the adapter

```java
public class AcmeProvider extends HttpModelProvider {

    public static final String PROVIDER_ID = "acme";

    public AcmeProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
    }

    @Override public String providerId() { return PROVIDER_ID; }

    @Override
    public ProviderCapabilities capabilities() {
        // What THIS ADAPTER implements — not what the vendor offers.
        return new ProviderCapabilities(PROVIDER_ID,
                EnumSet.of(Capability.CHAT, Capability.STREAMING, Capability.SYSTEM_PROMPT),
                "acme-v1");
    }

    @Override
    public Mono<ChatResponse> chat(ProviderCall call) {
        long startedAt = System.nanoTime();
        return postJson(call.deployment(), call.credential(), AcmeWire.CHAT_PATH,
                        requestMapper.toChatRequest(call, false), AcmeWire.ChatResponse.class)
                .map(response -> responseMapper.toChatResponse(response, call.model(),
                        Duration.ofNanos(System.nanoTime() - startedAt)));
    }

    @Override
    public Flux<StreamChunk> stream(ProviderCall call) { … }
}
```

If the vendor is not plain HTTP — Bedrock is not, because SigV4 signs over the
request body — implement `ModelProvider` directly and do your own error
translation. `BedrockProvider` is the worked example.

### 5. Register the bean

```java
@Bean
public ModelProvider acmeProvider(ProviderWebClients clients, ObjectMapper mapper) {
    return new AcmeProvider(clients, mapper);
}
```

Add the module as a dependency of `gateway-api`. Nothing else changes: routing,
admission, rate limiting, accounting, health and observability all operate on
`ModelProvider` and have no knowledge of which vendor is behind it.

### 6. Write a contract test

Against a `MockWebServer`, not against mocked collaborators. What is worth
testing is the wire format — the JSON actually sent, the JSON actually parsed,
and what a real HTTP status becomes. A test that mocks the `WebClient` passes
while the adapter sends a malformed body.

Cover at minimum:

- a successful round trip, asserting on the **request body** as well as the response
- streaming, including where usage arrives
- `429` → `ProviderRateLimitedException`, retryable, with `Retry-After`
- `401` → `AuthenticationException`, **not** retryable
- `503` → retryable
- an over-long prompt → `ContextWindowExceededException`

`OpenAIProviderContractTest` is the template.

---

## The rules an adapter must not break

1. **No vendor exception, status code or error body escapes.** Everything becomes
   a `GatewayException` subtype via `ProviderErrorTranslator`. This is the
   adapter's most important job: it is where vendor knowledge stops.
2. **Emit the documented stream shape** — one `MESSAGE_START`, deltas, exactly
   one terminal event. A mid-stream failure is an `ERROR` chunk, never an error
   signal: by then the caller already has text, and an error signal discards it.
3. **Stay stateless.** One instance serves every deployment of its provider
   concurrently. Per-call state belongs in `ProviderCall`.
4. **Price nothing.** Cost comes from the catalog, applied downstream. Seven
   adapters with pricing opinions is seven ways to disagree about a bill.
5. **Declare honestly.** `ProviderCapabilities` is what you implemented. Claiming
   a vendor feature you have not mapped produces a mapping failure at dispatch
   instead of a clean capability rejection.

---

## Reference: what each existing adapter had to solve

| Adapter | The interesting part |
|---|---|
| OpenAI | `stream_options.include_usage` — without it, streamed calls report no usage and cost zero |
| Anthropic | No system role; cache reads sit *outside* `input_tokens`; JSON schema emulated as a forced tool call |
| Gemini | Assistant is `model`; function calls have no ids, so the function name is used as one |
| Bedrock | Not HTTP — SigV4 signs the body, so the AWS SDK owns the call and translation is bespoke |
| Azure OpenAI | Model lives in the path, not the body; mandatory API version per deployment |
| vLLM | OpenAI format, but no prompt caching and guided decoding is server-dependent |
| Ollama | NDJSON, not SSE; lines must be reassembled because reads do not align with line boundaries |
