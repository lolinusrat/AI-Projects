# Deployment Guide

## Dependencies

| Dependency | Required? | Without it |
|---|---|---|
| **Redis** | Strongly recommended | Rate limits become per-instance; the effective ceiling is multiplied by the replica count |
| **PostgreSQL** | Strongly recommended | The usage ledger is a no-op; no per-tenant chargeback or audit record exists |
| **OTLP collector** | Optional | No traces; metrics still available on `/actuator/prometheus` |
| **Vendor credentials** | Per deployment | That deployment's routes fail with `authentication_failed` |

The gateway starts and serves traffic without any of them, which is deliberate —
a developer needs no infrastructure. Neither omission is acceptable in
production, and both are logged loudly at startup.

---

## Build

```bash
mvn clean install                 # no Docker required
mvn -Pintegration-tests verify    # Testcontainers: PostgreSQL, Redis, WireMock
```

Produces `gateway-api/target/gateway-api-1.0.0-SNAPSHOT-exec.jar`.

The executable jar takes the `exec` classifier so the plain library jar stays the
main artifact — `integration-tests` depends on it as a library, and classes
under `BOOT-INF` are invisible to a normal classpath.

---

## Container

```bash
docker build -t enterprise-model-gateway:1.0.0 .
```

The image runs as an unprivileged user on a JRE base. Vendor credentials arrive
as environment variables referenced from the catalog (`ref: env:OPENAI_API_KEY`),
never baked in.

## Local stack

```bash
export OPENAI_API_KEY=… ANTHROPIC_API_KEY=…
docker compose up --build

curl localhost:8081/internal/health
curl localhost:8081/internal/models
```

Brings up the gateway with PostgreSQL and Redis, with the ledger and distributed
rate limiting both active.

---

## Configuration

Everything binds from Spring configuration, so environment variables,
ConfigMaps, Vault-injected files and a control-plane feed all work unchanged.

### Minimum production configuration

```yaml
spring:
  data:
    redis:
      host: redis.internal
  r2dbc:
    url: r2dbc:postgresql://postgres.internal:5432/gateway
    username: gateway
    password: ${DB_PASSWORD}
  flyway:
    url: jdbc:postgresql://postgres.internal:5432/gateway
    user: gateway
    password: ${DB_PASSWORD}
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://idp.internal/realms/platform

gateway:
  require-auth: true
```

Flyway runs over JDBC while the request path uses R2DBC — the same database
through two drivers. Migrations are a startup concern where blocking is fine;
the request path is where it is not.

### Authentication

Either configure a JWT issuer, or set `gateway.require-auth: false` to declare
that mTLS or a service mesh is the boundary. The application **refuses to start**
if `require-auth` is true and no issuer is configured — an unauthenticated
gateway that an operator believes is authenticated is invisible otherwise.

### mTLS to a provider

Composes with any credential type:

```yaml
spring:
  ssl:
    bundle:
      jks:
        vllm-client:
          keystore: {location: classpath:vllm-client.p12, password: ${KS_PASSWORD}}

gateway:
  catalog:
    deployments:
      - id: vllm-internal
        provider: vllm
        base-url: https://vllm.internal:8000/v1
        credential:
          type: none
          ssl-bundle: vllm-client
```

---

## Kubernetes

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: model-gateway
spec:
  replicas: 3
  template:
    metadata:
      annotations:
        # IRSA, so Bedrock needs no static key. There is deliberately no way to
        # configure one — making the insecure path unavailable beats documenting it.
        eks.amazonaws.com/role-arn: arn:aws:iam::123456789012:role/model-gateway
    spec:
      serviceAccountName: model-gateway
      containers:
        - name: gateway
          image: enterprise-model-gateway:1.0.0
          ports: [{containerPort: 8081}]
          env:
            - name: OPENAI_API_KEY
              valueFrom: {secretKeyRef: {name: ai-vendor-keys, key: openai}}
            - name: ANTHROPIC_API_KEY
              valueFrom: {secretKeyRef: {name: ai-vendor-keys, key: anthropic}}
            - name: DB_PASSWORD
              valueFrom: {secretKeyRef: {name: gateway-db, key: password}}
          readinessProbe:
            httpGet: {path: /actuator/health/readiness, port: 8081}
          livenessProbe:
            httpGet: {path: /actuator/health/liveness, port: 8081}
            initialDelaySeconds: 20
          # A generation in flight can take a minute. Killing the pod before it
          # finishes wastes a call the vendor has already charged for.
          terminationGracePeriodSeconds: 160
          resources:
            requests: {cpu: "1", memory: 1Gi}
            limits:   {memory: 2Gi}
```

### Network policy

The gateway must be reachable **only** from the Runtime Service. This matters
more than any application-layer control: anyone who can call it can spend the
whole AI budget while bypassing prompt, guardrail and budget enforcement.

```yaml
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: model-gateway-ingress
spec:
  podSelector: {matchLabels: {app: model-gateway}}
  policyTypes: [Ingress]
  ingress:
    - from:
        - podSelector: {matchLabels: {app: ai-runtime-service}}
      ports: [{port: 8081}]
```

### Sizing

The service is IO-bound: it waits on model providers. CPU is spent on JSON
mapping, and memory on in-flight payloads (a vision request carries base64
images, and the codec limit is 32 MB).

Start at 1 CPU / 1 Gi and scale on concurrency rather than CPU — CPU stays low
while every event loop waits on a vendor.

Remember that `max-concurrent` is **per instance**, so the cluster-wide ceiling
for a deployment is `max-concurrent × replicas`. Adding replicas adds vendor
concurrency; it does not add RPM or TPM, which are shared through Redis.

### Graceful shutdown

`server.shutdown: graceful` with a 150 s phase timeout, and a matching
`terminationGracePeriodSeconds`. A generation in flight can legitimately take a
minute; cutting it off wastes a billed call and drops a response someone is
waiting on.

---

## Upgrading

The gateway is **stateless**. All authoritative state is in the Control Plane or
in enterprise data stores, so any instance can be replaced without loss of
configuration. Rolling a deployment is a capacity event, not a data-recovery one.

Flyway migrations run at startup and are additive. During a rolling upgrade both
versions run against the same schema, so a migration must not remove or narrow a
column the previous version still writes.

---

## Verifying a deployment

```bash
curl -s :8081/internal/health | jq          # expect "up"
curl -s :8081/internal/providers | jq       # every expected deployment present and HEALTHY
curl -s :8081/internal/models | jq          # every expected profile, available: true
curl -s :8081/actuator/prometheus | grep enterprise_gateway   # metrics registered
```

Then send one real request per profile and confirm a ledger row lands:

```sql
SELECT model_profile, provider_id, model, total_cost
FROM gateway_usage_ledger ORDER BY id DESC LIMIT 5;
```

A row with `total_cost = 0` and non-zero tokens means the model is missing from
the published price catalogue — spend for it is being reported as zero. The fix
is a catalogue entry in the Control Plane, not a gateway change.
