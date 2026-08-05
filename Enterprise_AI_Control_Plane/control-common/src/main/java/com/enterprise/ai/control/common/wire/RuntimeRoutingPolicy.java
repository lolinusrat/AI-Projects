package com.enterprise.ai.control.common.wire;

import java.time.Duration;

/**
 * Routing, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.RoutingPolicy}.
 *
 * <p>A strict subset of {@link com.enterprise.ai.control.common.spec.RoutingPolicySpec}.
 * The strategy, the candidate weights, the preferred regions and the sovereignty
 * constraint are all governed here but are inputs to <em>provider</em>
 * selection, which is the Model Gateway's decision. What the runtime gets is
 * what the runtime enforces: how long one attempt may take, how many attempts
 * there are, and which profile to fall back to when they are exhausted.
 *
 * @param modelProfile     the profile to execute
 * @param fallbackProfile  profile to retry against when the primary fails outright
 * @param requestTimeout   ceiling on a single attempt
 * @param maxAttempts      total attempts against the primary, including the first
 * @param streamingAllowed whether this policy may execute on the streaming endpoint
 */
public record RuntimeRoutingPolicy(
        String modelProfile,
        String fallbackProfile,
        Duration requestTimeout,
        int maxAttempts,
        boolean streamingAllowed) {
}
