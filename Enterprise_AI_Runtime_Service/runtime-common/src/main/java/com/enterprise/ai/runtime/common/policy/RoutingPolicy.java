package com.enterprise.ai.runtime.common.policy;

import java.time.Duration;
import java.util.Objects;

/**
 * How to execute a profile: timeouts, attempts and where to fall back.
 *
 * <p>The boundary here is easy to get wrong. Choosing a <em>provider</em> for a
 * profile is the gateway's job — it holds the credentials and knows which
 * vendors are healthy. Choosing to give up on {@code enterprise-chat} and re-run
 * the request against {@code cheap-batch} is a policy decision about the
 * business value of the call, which the gateway has no way to make. So routing
 * <em>execution</em> lives here and provider selection does not.
 *
 * @param modelProfile     the profile to execute
 * @param fallbackProfile  profile to retry against when the primary fails outright; null disables fallback
 * @param requestTimeout   ceiling on a single blocking attempt
 * @param maxAttempts      total attempts against the primary profile, including the first
 * @param streamingAllowed whether this policy may be executed on the streaming endpoint
 */
public record RoutingPolicy(
        String modelProfile,
        String fallbackProfile,
        Duration requestTimeout,
        int maxAttempts,
        boolean streamingAllowed) {

    public RoutingPolicy {
        Objects.requireNonNull(modelProfile, "modelProfile");
        requestTimeout = requestTimeout == null ? Duration.ofSeconds(60) : requestTimeout;
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1, was " + maxAttempts);
        }
    }

    /** A single-attempt policy with default timeouts, for profiles with no explicit routing. */
    public static RoutingPolicy defaultFor(String modelProfile) {
        return new RoutingPolicy(modelProfile, null, Duration.ofSeconds(60), 2, true);
    }

    public boolean hasFallback() {
        return fallbackProfile != null && !fallbackProfile.isBlank();
    }
}
