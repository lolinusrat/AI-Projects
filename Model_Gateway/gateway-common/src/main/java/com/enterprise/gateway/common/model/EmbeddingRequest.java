package com.enterprise.gateway.common.model;

import java.util.List;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * A provider-neutral embedding request.
 *
 * @param requestId    caller's request id
 * @param modelProfile logical embedding model, e.g. {@code enterprise-embed}
 * @param inputs       texts to embed, in order; the response preserves this order
 * @param dimensions   requested vector width, honoured only by models that support truncation
 * @param attribution  who the request is for
 */
public record EmbeddingRequest(
        String requestId,
        String modelProfile,
        List<String> inputs,
        @Nullable Integer dimensions,
        RequestAttribution attribution) {

    public EmbeddingRequest {
        Objects.requireNonNull(modelProfile, "modelProfile must not be null");
        Objects.requireNonNull(attribution, "attribution must not be null");
        requestId = requestId == null ? java.util.UUID.randomUUID().toString() : requestId;
        inputs = List.copyOf(Objects.requireNonNull(inputs, "inputs must not be null"));
        if (inputs.isEmpty()) {
            throw new IllegalArgumentException("an embedding request needs at least one input");
        }
        if (dimensions != null && dimensions <= 0) {
            throw new IllegalArgumentException("dimensions must be positive, got " + dimensions);
        }
    }
}
