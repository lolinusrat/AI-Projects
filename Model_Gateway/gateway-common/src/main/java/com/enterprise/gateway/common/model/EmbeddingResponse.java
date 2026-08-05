package com.enterprise.gateway.common.model;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * A provider-neutral embedding response.
 *
 * <p>{@code vectors} is in the same order as the request's inputs. Providers
 * that return results out of order — OpenAI indexes them explicitly — are
 * re-sorted by their adapter, because a caller that has to re-sort defeats the
 * point of a neutral response.
 *
 * @param requestId    the caller's request id, echoed back
 * @param vectors      one vector per input, in input order
 * @param modelProfile the logical model requested
 * @param providerId   the provider that served the request
 * @param model        the provider-native model that served it
 * @param usage        token accounting; embeddings consume input tokens only
 * @param cost         priced spend
 * @param latency      gateway-observed duration
 */
public record EmbeddingResponse(
        String requestId,
        List<float[]> vectors,
        String modelProfile,
        String providerId,
        String model,
        TokenUsage usage,
        @Nullable CostEstimate cost,
        Duration latency) {

    public EmbeddingResponse {
        Objects.requireNonNull(requestId, "requestId must not be null");
        vectors = List.copyOf(Objects.requireNonNull(vectors, "vectors must not be null"));
        usage = usage == null ? TokenUsage.ZERO : usage;
        latency = latency == null ? Duration.ZERO : latency;
    }

    /** Width of the returned vectors, or zero when nothing was embedded. */
    public int dimensions() {
        return vectors.isEmpty() ? 0 : vectors.get(0).length;
    }
}
