package com.enterprise.gateway.common.model;

import java.time.Duration;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * One provider call the gateway made while serving a request, successful or not.
 *
 * <p>The sequence of these is the answer to "why did this request take four
 * seconds and land on OpenAI when the profile says Anthropic?" — a question
 * that is otherwise answerable only by correlating logs across two services.
 *
 * @param providerId   the provider tried
 * @param deploymentId the deployment tried
 * @param model        the provider-native model tried
 * @param outcome      how the attempt ended
 * @param latency      wall-clock duration of the attempt
 * @param errorCode    the failure classification, null when {@code outcome} is {@link Outcome#SUCCESS}
 * @param detail       short human-readable reason, safe to log
 */
public record RoutingAttempt(
        String providerId,
        String deploymentId,
        String model,
        Outcome outcome,
        Duration latency,
        @Nullable String errorCode,
        @Nullable String detail) {

    public RoutingAttempt {
        Objects.requireNonNull(providerId, "providerId must not be null");
        Objects.requireNonNull(deploymentId, "deploymentId must not be null");
        Objects.requireNonNull(outcome, "outcome must not be null");
        latency = latency == null ? Duration.ZERO : latency;
    }

    public static RoutingAttempt success(String providerId, String deploymentId, String model, Duration latency) {
        return new RoutingAttempt(providerId, deploymentId, model, Outcome.SUCCESS, latency, null, null);
    }

    public static RoutingAttempt failure(String providerId, String deploymentId, String model,
                                         Duration latency, String errorCode, String detail) {
        return new RoutingAttempt(providerId, deploymentId, model, Outcome.FAILED, latency, errorCode, detail);
    }

    /** Why the attempt did not become the answer. */
    public enum Outcome {

        /** The provider returned a response. */
        SUCCESS,

        /** The provider was called and failed. */
        FAILED,

        /** The gateway declined to call this provider — breaker open, unhealthy, or rate limited. */
        SKIPPED
    }
}
