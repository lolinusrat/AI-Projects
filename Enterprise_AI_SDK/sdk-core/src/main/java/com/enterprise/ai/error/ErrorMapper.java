package com.enterprise.ai.error;

import com.enterprise.ai.api.exception.ApprovalRequiredException;
import com.enterprise.ai.api.exception.BudgetExceededException;
import com.enterprise.ai.api.exception.EnterpriseAIException;
import com.enterprise.ai.api.exception.GuardrailViolationException;
import com.enterprise.ai.api.exception.ProviderException;
import com.enterprise.ai.api.exception.RateLimitExceededException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.lang.Nullable;

/**
 * Translates runtime service failures into the SDK's exception hierarchy.
 *
 * <p>Without this, every application would re-implement the same status-code and
 * error-body parsing, and would do it inconsistently. With it, a caller writes
 * one {@code catch (BudgetExceededException)} and gets the same behaviour
 * whether the budget was enforced by the runtime service, the gateway, or a
 * vendor's own quota.
 *
 * <p>The mapping is driven by the {@code error.type} discriminator in the
 * response body, falling back to HTTP status when the body is missing or
 * unparseable — a gateway 502 with an HTML error page still has to produce a
 * sensible, retryable exception.
 */
public class ErrorMapper {

    private final ObjectMapper objectMapper;

    public ErrorMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Maps an error response to an exception.
     *
     * @param status HTTP status returned by the runtime service
     * @param body   raw response body, possibly empty or non-JSON
     * @return the exception to throw; never {@code null}
     */
    public EnterpriseAIException map(int status, @Nullable String body) {
        JsonNode error = parseError(body);
        if (error == null) {
            return fromStatusOnly(status, body);
        }

        String type = error.path("type").asText("");
        String message = error.path("message").asText("the runtime service reported an error");
        JsonNode details = error.path("details");

        return switch (type) {
            case "guardrail_violation" -> new GuardrailViolationException(
                    details.path("guardrail").asText("unknown"), readReasons(details, message));

            case "budget_exceeded" -> new BudgetExceededException(
                    details.path("scope").asText("unknown"),
                    readDecimal(details, "spent"),
                    readDecimal(details, "limit"));

            case "approval_required" -> new ApprovalRequiredException(
                    details.path("approvalId").asText("unknown"), false, message);

            case "approval_rejected" -> new ApprovalRequiredException(
                    details.path("approvalId").asText("unknown"), true, message);

            case "rate_limited" -> new RateLimitExceededException(
                    details.path("scope").asText("unknown"),
                    Duration.ofSeconds(details.path("retryAfterSeconds").asLong(1)));

            case "provider_error" -> new ProviderException(
                    details.path("provider").asText("unknown"),
                    details.has("providerStatus") ? details.path("providerStatus").asInt() : null,
                    details.path("retryable").asBoolean(isRetryableStatus(status)),
                    message);

            // An unrecognised type is still a real failure; preserve the message
            // and let the status decide whether a retry is worth attempting.
            default -> fromStatusOnly(status, message);
        };
    }

    /**
     * Whether an exception is worth retrying.
     *
     * <p>Policy errors — budget, guardrail, approval, malformed request — will
     * fail identically on every attempt, and retrying them only multiplies load
     * during an incident.
     *
     * @param throwable the failure to classify
     * @return {@code true} if another attempt could plausibly succeed
     */
    public static boolean isRetryable(Throwable throwable) {
        if (throwable instanceof ProviderException providerException) {
            return providerException.retryable();
        }
        if (throwable instanceof BudgetExceededException
                || throwable instanceof GuardrailViolationException
                || throwable instanceof ApprovalRequiredException
                || throwable instanceof RateLimitExceededException) {
            return false;
        }
        if (throwable instanceof RuntimeServiceException runtimeServiceException) {
            return runtimeServiceException.retryable();
        }
        // Transport-level failures reach here as IOException and friends.
        return throwable instanceof java.io.IOException
                || throwable instanceof org.springframework.web.client.ResourceAccessException;
    }

    private EnterpriseAIException fromStatusOnly(int status, @Nullable String message) {
        String detail = (message == null || message.isBlank()) ? "no error body" : truncate(message);
        if (status == 429) {
            return new RateLimitExceededException("runtime-service", Duration.ofSeconds(1));
        }
        return new RuntimeServiceException(status, isRetryableStatus(status),
                "runtime service returned " + status + ": " + detail);
    }

    @Nullable
    private JsonNode parseError(@Nullable String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode error = root.path("error");
            return error.isObject() ? error : null;
        } catch (Exception e) {
            // A non-JSON body (proxy error page, truncated response) is not itself
            // an error worth reporting — the status code still tells us what to do.
            return null;
        }
    }

    private List<String> readReasons(JsonNode details, String fallback) {
        List<String> reasons = new ArrayList<>();
        for (JsonNode reason : details.path("reasons")) {
            reasons.add(reason.asText());
        }
        if (reasons.isEmpty()) {
            reasons.add(fallback);
        }
        return reasons;
    }

    private BigDecimal readDecimal(JsonNode details, String field) {
        JsonNode value = details.path(field);
        return value.isMissingNode() ? BigDecimal.ZERO : new BigDecimal(value.asText("0"));
    }

    private static boolean isRetryableStatus(int status) {
        return status == 408 || status == 429 || status == 502 || status == 503 || status == 504 || status >= 500;
    }

    private static String truncate(String text) {
        return text.length() <= 500 ? text : text.substring(0, 500) + "...";
    }

    /** A runtime service failure with no more specific classification. */
    public static class RuntimeServiceException extends EnterpriseAIException {

        private final int status;
        private final boolean retryable;

        public RuntimeServiceException(int status, boolean retryable, String message) {
            super(message);
            this.status = status;
            this.retryable = retryable;
        }

        public int status() {
            return status;
        }

        public boolean retryable() {
            return retryable;
        }
    }
}
