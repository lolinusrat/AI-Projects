# Operations Guide

## What this service is, from an operator's point of view

It holds **every vendor credential in the organisation**. Anyone who can reach
it can spend the entire AI budget, and can do so while bypassing the prompt
registry, guardrails and budget enforcement the Runtime Service applies.

It should not be routable from outside the mesh. That is the single most
important operational property.

---

## First checks during an incident

```bash
curl -s :8081/internal/health    | jq          # can it serve at all?
curl -s :8081/internal/providers | jq          # which deployments are unwell?
curl -s :8081/actuator/prometheus | grep enterprise_gateway_errors
```

`/internal/health` returns:

| `status` | Meaning | Action |
|---|---|---|
| `up` | Every enabled deployment is routable | — |
| `degraded` | Some are offline, at least one is not | Investigate; the gateway is working as designed |
| `down` | No deployment is routable | Escalate |

**`degraded` is not an outage.** A gateway with two of three providers healthy is
doing exactly what it was built for. Do not configure a load balancer to remove
it for `degraded`.

---

## Reading the metrics

| Metric | Watch for | Usually means |
|---|---|---|
| `enterprise_gateway_errors{code}` | Any sustained rise | Start here — the code names the class of problem |
| `…errors{code="provider_mapping_error"}` | **Any** rise on one provider | The vendor changed something; an adapter needs updating. Earliest available signal |
| `…errors{code="authentication_failed"}` | Any occurrence | A key was rotated without the gateway being updated, or an IAM role lost a permission. **An operator must act** — this never resolves itself |
| `…rate_limited{scope}` | `provider-rpm`/`provider-tpm` rising | Configured budget below what the vendor allows, or genuine saturation |
| `…rate_limited{scope="provider-concurrency"}` | Rising | Per-instance ceiling too low, or generations slower than usual |
| `…failovers` | Rising | The primary is unwell; check `provider_calls{outcome}` |
| `…usage_estimated` | Non-zero | A provider stopped reporting usage. Spend figures for it are estimates |
| `…cost_unpriced` | Non-zero | A model has no catalogue price and is reporting **zero spend** |
| `…provider_latency` p99 | Rising | Vendor degradation; `LOWEST_LATENCY` profiles will shift traffic |

### The two that silently corrupt reporting

`usage_estimated` and `cost_unpriced` do not fail anything. They quietly make
spend figures wrong, and nobody notices until an invoice arrives. Alert on both.

---

## Common situations

### A vendor is down

Nothing to do. The breaker opens after sustained failures and routing moves to
the next deployment in the profile. Confirm with:

```bash
curl -s :8081/internal/providers | jq '.[].deployments[] | select(.health != "HEALTHY")'
```

If a profile has only one route, add a second. That is a catalog edit, not a
release.

### A vendor is misbehaving but not failing

Take it out manually:

```yaml
gateway:
  catalog:
    deployments:
      - id: openai-prod
        enabled: false      # picked up on the next catalog refresh
```

Health-based routing acts on failures. A vendor returning *plausible but wrong*
output is not something the gateway can detect — that is what `enabled: false`
is for.

### Rate limits biting

Check the scope first — it changes the fix entirely.

- **`provider-rpm` / `provider-tpm`** — the gateway's own budget. If the vendor
  would allow more, raise `requests-per-minute` / `tokens-per-minute`. If not,
  the account needs more quota.
- **`provider-concurrency`** — per gateway instance. Raise `max-concurrent`, or
  add replicas (the cluster ceiling is `max-concurrent × replicas`).
- **`application-quota`** — one application is over its own limit. Failover will
  not help it; the limit is the gateway's, not a vendor's.

### 429s from a vendor despite configured limits

Almost always one of:

1. **Redis is unreachable.** The limiter fails **open** by design — a Redis
   outage must not take down every AI feature to protect a quota the vendor
   enforces anyway. Check for `rate limiter unavailable` in the logs.
2. **No Redis configured at all.** Limits are then per-instance and the effective
   ceiling is multiplied by the replica count. The gateway logs a loud warning at
   startup. Do not run this way in production.
3. **The configured budget is above what the account actually has.**

### A credential was rotated

The store caches for at most 10 minutes, so a rotated key is picked up
unattended. To force it sooner, restart the pod.

`authentication_failed` is deliberately **not retryable and not failed over
from**: if a primary provider's credential is dead, that has to reach an
operator rather than being absorbed by silently doubling the secondary's bill.

### The catalog will not load

A failed refresh **keeps the previous catalog** — a control-plane outage never
takes away routes currently serving traffic. Look for:

```
catalog refresh failed; continuing with the previous catalog
skipping deployment 'x': no adapter for provider 'y'
model profile 'z' declares no routes
```

A gateway that started with no catalog at all logs:

```
the gateway started with no usable catalog: every request will fail with
model_not_found until a catalog is published
```

### The service will not start

```
gateway.require-auth is true but no JWT issuer is configured …
```

Deliberate. Either configure
`spring.security.oauth2.resourceserver.jwt.issuer-uri`, or set
`gateway.require-auth: false` to state that mTLS or a mesh is the boundary.
The check exists because an unauthenticated gateway that an operator believes is
authenticated is invisible in every log and dashboard.

---

## Capacity

| Setting | Effect | Note |
|---|---|---|
| `max-concurrent` | In-flight per instance | Cluster ceiling = this × replicas |
| `requests-per-minute` | Shared across replicas via Redis | Set at or just below the vendor's actual limit |
| `tokens-per-minute` | Shared via Redis | Charged on an estimate, settled after |
| `timeout` | Per request | A long generation is not a hung one. 120 s default |
| `connect-timeout` | TCP connect | Short (5 s): a connect that slow will not recover |

Failing over costs a full model latency per attempt, and a timed-out request may
still have been billed. `max-attempts: 3` is the default because a caller
waiting on a fourth has usually exceeded its own timeout — and if three
independent deployments have failed, the problem is not the deployments.

---

## The usage ledger

One row per served request, in PostgreSQL. The **only** source of per-tenant,
per-application spend — metrics deliberately exclude those identifiers because
they are unbounded.

```sql
SELECT tenant_id, application_id, provider_id, model,
       SUM(input_tokens)  AS input_tokens,
       SUM(output_tokens) AS output_tokens,
       SUM(total_cost)    AS spend
FROM gateway_usage_ledger
WHERE occurred_at >= date_trunc('month', now())
GROUP BY 1, 2, 3, 4
ORDER BY spend DESC;
```

Ledger writes never fail a request: the model has answered and the vendor has
charged, so failing the request over a bookkeeping insert would turn a database
blip into a user-visible outage. Gaps are therefore possible — check for
`could not write ledger row` in the logs.

Without `spring.r2dbc.url`, the ledger is a no-op and the gateway logs:

```
no database configured: per-request usage will not be recorded.
Chargeback and audit will have no source of record.
```

---

## Tracing

Every provider invocation is a child span, so a request that failed over twice is
one trace with three provider spans. Span attributes follow OpenTelemetry GenAI
conventions (`gen_ai.system`, `gen_ai.request.model`, `gen_ai.usage.*`) plus
`gateway.*` for deployment, tenant and cost.

Prompt and completion text are **never** attached. That is user content and a
trace is a place many people can read.

Sampling defaults to 100%: a sampled-out request is one nobody can explain the
cost of afterwards.

---

## Alerting

| Alert | Condition | Severity |
|---|---|---|
| Gateway down | `/internal/health` `status == "down"` | page |
| Credential rejected | `errors{code="authentication_failed"} > 0` | page — never self-resolves |
| Vendor drift | `errors{code="provider_mapping_error"}` sustained | page |
| All-provider failure | `errors{code="provider_unavailable"}` sustained | page |
| Unpriced spend | `cost_unpriced > 0` | ticket |
| Estimated usage | `usage_estimated` rising | ticket |
| Failover rate | `failovers` above baseline | ticket |
| Rate limiting | `rate_limited` sustained | ticket |

Do **not** alert on `degraded` health or on individual 429s. Both are the
gateway working as designed, and paging on them trains operators to ignore it.
