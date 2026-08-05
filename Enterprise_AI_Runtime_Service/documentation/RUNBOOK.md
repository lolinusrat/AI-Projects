# Operational Runbook

---

## Fast triage

```bash
curl -s $HOST/v1/ready | jq                 # configuration + gateway
curl -s $HOST/v1/metrics | grep runtime_    # spend, stage latency, errors
```

`/v1/ready` distinguishes the two things that stop this service working:

```json
{ "status": "DOWN",
  "checks": { "configuration": "UP", "configurationVersion": "config-7",
              "modelGateway": "DOWN" } }
```

**Read the stage breakdown before anything else.** A single end-to-end timer tells you requests got slower; `runtime_stage_duration_seconds` tells you it was retrieval and that the gateway is fine.

```promql
topk(5, histogram_quantile(0.99,
  sum by (stage, le) (rate(runtime_stage_duration_seconds_bucket[5m]))))
```

---

## Alerts

| Alert | Expression | Meaning |
|---|---|---|
| Service not ready | `up{job="ai-runtime"} == 0` or readiness failing > 2m | Control plane has not published, or gateway unreachable |
| Error rate | `rate(runtime_errors_total[5m]) > 0.05 * rate(runtime_request_duration_seconds_count[5m])` | See breakdown by `type` below |
| Latency | `histogram_quantile(0.99, ...runtime_request_duration_seconds_bucket) > 30` | Check the stage breakdown first |
| Spend spike | `rate(runtime_cost_total[1h]) > 2 * rate(runtime_cost_total[1h] offset 1d)` | New use case, prompt regression, or a loop |
| Guardrails not evaluating | `guardrail.input="not_evaluated"` appearing in logs | Guardrail service down **and policy fails open** |
| Cache collapse | `rate(runtime_cache_lookups_total{result="hit"}[15m])` drops to ~0 | Cache-key change, policy change, or a re-index |

**Break the error rate down by type before escalating.** Most `runtime_errors_total` values are the platform working correctly:

```promql
sum by (type) (rate(runtime_errors_total[5m]))
```

| Type | Escalate? |
|---|---|
| `budget_exceeded`, `guardrail_violation`, `policy_violation`, `approval_required` | **No.** Policy is being enforced. Tell the owning team. |
| `provider_error` | Yes — check the gateway |
| `configuration_error` | Yes — the control plane has not published |
| `internal_error` | Yes — a genuine defect |

---

## Symptoms

### Every request returns 503 `configuration_error`

The runtime configuration cache is empty. The control plane has not published to this instance.

```bash
curl -s $HOST/v1/ready | jq .checks.configurationVersion   # "unpopulated"?
```

Instances report themselves unready in this state, so this should present as *pods not becoming ready*, not as customer-facing errors. If customers are seeing it, check that the readiness probe is wired to `/v1/ready`.

### Every request returns 422 `guardrail_violation`

Almost always **not** a wave of attacks. Check whether the guardrail service is reachable:

```bash
kubectl logs deploy/ai-runtime | grep "guardrail service unavailable"
```

The policy fails closed by design, so a guardrail outage blocks traffic. That is intentional — an outage must not become the cheapest way around a control — but it means a guardrail-service incident presents as a runtime incident.

> Also verify `runtime.guardrails.url` is actually set. An empty string once counted as "configured", wiring the remote executor against an empty base URL and blocking 100% of traffic. Regression-tested, but worth a glance at the config.

**To restore traffic** while the guardrail service is fixed, the correct lever is a control-plane policy change (`fail-open: true` for low-risk use cases), not a runtime redeploy. Making it a policy decision is the point.

### One tenant gets 402 `budget_exceeded`

Working as configured. The error names the exact counter:

```json
{ "scope": "tenant:acme:2026-08", "spent": "412.50", "limit": "400.00", "unit": "cost" }
```

Raise the cap in the control plane, or let the period roll over — counters are period-stamped, so `2026-09` starts at zero with no reset job.

If the cap was *just* introduced, check whether it should have been rolled out with `enforced: false` first.

### Spend is up and nobody knows why

The ledger has the answer; metrics do not (tenant is deliberately not a metric tag).

```sql
SELECT application, use_case, prompt_version, COUNT(*), SUM(cost)
FROM usage_ledger
WHERE occurred_at > now() - interval '24 hours'
GROUP BY 1,2,3 ORDER BY 5 DESC LIMIT 20;
```

Usual causes, in order of likelihood: a new use case; a prompt revision that lengthened outputs (`prompt_version` will show it); retrieval `topK` raised, inflating input tokens; the response cache no longer hitting.

### Latency up, gateway healthy

```promql
histogram_quantile(0.99, sum by (stage, le) (rate(runtime_stage_duration_seconds_bucket[5m])))
```

| Slow stage | Likely cause |
|---|---|
| `retrieval` | Corpus re-indexing, or `topK` raised |
| `input_guardrails` / `output_guardrails` | Guardrail service degraded — it has its own policy timeout |
| `approval` | `MANUAL` mode with no reviewer watching the queue. Consider `DEFERRED`. |
| `inference` | The gateway is slow even though it reports healthy |
| `cache_lookup` | Redis latency — `redis-timeout` should keep this under 50 ms |

### Streams truncate mid-answer

Check, in order:

1. `server.netty.idle-timeout` — the only backstop, since streaming applies no read timeout
2. A proxy or ingress with its own read timeout in front of the service
3. `runtime_errors_total{type="guardrail_violation"}` — output guardrails withhold the terminal event on a violation, which presents to the caller as a stream that stopped

For (3): deltas already sent are not retracted, and no design can retract them. A use case that cannot tolerate a partial unsafe response should have `streaming-allowed: false` on its routing policy.

### Cache hit rate collapsed

The key includes prompt version, model profile, variables, tenant and a retrieval fingerprint. Any of these changing invalidates everything:

- a prompt was revised — expected, and it resolves as traffic warms
- a profile was repointed — same
- **the corpus was re-indexed** — the fingerprint changed for every document
- the cache policy was disabled for that use case

### A request is stuck awaiting approval

```bash
curl -s $HOST/v1/approvals -H "Authorization: Bearer $TOKEN" | jq
curl -s -X POST $HOST/v1/approvals/apr-.../decision \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"approved":true,"approver":"you@example.com"}'
```

With the default in-memory gateway, pending approvals are **per instance** and lost on restart. If a decision appears not to take, it was probably recorded on a different pod — the reason production must configure a shared `ApprovalGateway`.

---

## Deployments

### Rolling out a stricter guardrail policy

The response cache holds entries that were checked under the *old* policy. Drain it, or wait out the TTL.

### Rolling out a new budget cap

Publish with `enforced: false`, watch `budget.would_block` in the logs for a week, then enable. A cap rolled straight to enforcing takes down a team's feature on a Friday.

### Rolling back

The runtime holds no state, so a rollback is a normal deployment. If the *policy* is the problem, republish the previous configuration version from the control plane instead — no runtime deployment needed, which is the whole point of the split.

---

## What this service cannot cause

Useful for ruling things out quickly:

- **It holds no provider credentials.** A vendor key rotation or leak is a Model Gateway event.
- **It chooses no provider or model.** "Why did this go to OpenAI" is a gateway question.
- **It owns no prompt or policy.** "Who approved this prompt" is a control-plane question.
- **It stores nothing authoritative.** Losing every instance loses a cache warm-up.
