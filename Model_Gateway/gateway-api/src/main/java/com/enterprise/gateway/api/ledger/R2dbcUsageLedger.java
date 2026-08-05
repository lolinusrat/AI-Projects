package com.enterprise.gateway.api.ledger;

import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.InferenceResponse;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

/**
 * Persists the usage ledger to PostgreSQL over R2DBC.
 *
 * <p>Reactive rather than JDBC because this runs on the request path of a
 * WebFlux service, and a blocking insert would park an event loop for the
 * duration of a database round trip on every single request.
 *
 * <p>The insert is fire-and-forget in effect: errors are logged and swallowed,
 * and the caller's Mono completes either way. That is a deliberate trade of
 * completeness for availability — a ledger gap is recoverable from the trace
 * and the vendor's own billing, whereas failing served requests because the
 * ledger is down is not.
 */
public class R2dbcUsageLedger implements UsageLedger {

    private static final Logger log = LoggerFactory.getLogger(R2dbcUsageLedger.class);

    private static final String INSERT = """
            INSERT INTO gateway_usage_ledger (
                request_id, occurred_at, tenant_id, application_id, use_case, environment, region,
                principal_id, model_profile, provider_id, deployment_id, model,
                input_tokens, output_tokens, cached_input_tokens, cache_write_tokens, reasoning_tokens,
                total_cost, currency, latency_millis, attempts, failed_over, finish_reason
            ) VALUES (
                :requestId, :occurredAt, :tenantId, :applicationId, :useCase, :environment, :region,
                :principalId, :modelProfile, :providerId, :deploymentId, :model,
                :inputTokens, :outputTokens, :cachedInputTokens, :cacheWriteTokens, :reasoningTokens,
                :totalCost, :currency, :latencyMillis, :attempts, :failedOver, :finishReason
            )
            """;

    private final DatabaseClient client;

    public R2dbcUsageLedger(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Void> record(InferenceRequest request, InferenceResponse response) {
        return client.sql(INSERT)
                .bind("requestId", response.requestId())
                .bind("occurredAt", Instant.now())
                .bind("tenantId", nullable(request.attribution().tenantId()))
                .bind("applicationId", request.attribution().applicationId())
                .bind("useCase", nullable(request.attribution().useCase()))
                .bind("environment", nullable(request.attribution().environment()))
                .bind("region", nullable(request.attribution().region()))
                .bind("principalId", nullable(request.attribution().principalId()))
                .bind("modelProfile", response.modelProfile())
                .bind("providerId", response.providerId())
                .bind("deploymentId", response.deploymentId())
                .bind("model", response.model())
                .bind("inputTokens", response.usage().inputTokens())
                .bind("outputTokens", response.usage().outputTokens())
                .bind("cachedInputTokens", response.usage().cachedInputTokens())
                .bind("cacheWriteTokens", response.usage().cacheWriteTokens())
                .bind("reasoningTokens", response.usage().reasoningTokens())
                .bind("totalCost", response.cost().totalCost())
                .bind("currency", response.cost().currency())
                .bind("latencyMillis", response.latency().toMillis())
                .bind("attempts", response.attempts())
                .bind("failedOver", response.failedOver())
                .bind("finishReason", response.finishReason().name())
                .fetch()
                .rowsUpdated()
                .doOnError(error -> log.warn("could not write ledger row for request {}: {}",
                        response.requestId(), error.toString()))
                .onErrorResume(error -> Mono.empty())
                .then();
    }

    /**
     * R2DBC rejects a Java {@code null} in {@code bind}, so absent values are
     * bound as a typed null instead. A parameter object rather than a string
     * "null", which would be written literally.
     */
    private Object nullable(String value) {
        return value == null ? org.springframework.r2dbc.core.Parameter.empty(String.class) : value;
    }
}
