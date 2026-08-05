package com.enterprise.ai.runtime.common.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Who is asking, on whose behalf, from where.
 *
 * <p>This is what turns an anonymous model call into an auditable one. The same
 * fields land in the log MDC, the OpenTelemetry span, the Micrometer tags and
 * the usage ledger row, so a spend spike can be traced back to an application, a
 * use case and a tenant without correlating by timestamp.
 *
 * <p>Identity arrives twice — in the {@code X-Enterprise-AI-*} headers and in the
 * request body — and the edge reconciles the two. Headers win, because they are
 * the copy an authenticating proxy can see and rewrite; a body field is caller
 * assertion, and a caller must not be able to bill another tenant by editing
 * JSON.
 *
 * @param traceId       distributed trace identifier, shared with upstream callers
 * @param requestId     identifier unique to this single invocation
 * @param applicationId the calling application
 * @param useCase       what the call is for, e.g. {@code customer-summary}
 * @param environment   deployment environment, e.g. {@code production}
 * @param region        deployment region, e.g. {@code australia}
 * @param userId        end user on whose behalf the call is made; may be null
 * @param tenantId      tenant the cost and quota are charged to; may be null
 * @param sessionId     conversation this call belongs to; may be null
 * @param tags          free-form dimensions supplied by the caller
 */
public record CallerIdentity(
        String traceId,
        String requestId,
        String applicationId,
        String useCase,
        String environment,
        String region,
        String userId,
        String tenantId,
        String sessionId,
        Map<String, String> tags) {

    /** Used for budget and quota keys when the caller supplies no tenant. */
    public static final String DEFAULT_TENANT = "default";

    public CallerIdentity {
        Objects.requireNonNull(traceId, "traceId");
        Objects.requireNonNull(requestId, "requestId");
        applicationId = blankToUnknown(applicationId);
        useCase = blankToUnknown(useCase);
        environment = blankToUnknown(environment);
        region = blankToUnknown(region);
        tags = tags == null ? Map.of() : Map.copyOf(tags);
    }

    /** Tenant when known, otherwise a stable fallback so budget keys are never null. */
    public String tenantOrDefault() {
        return tenantId == null || tenantId.isBlank() ? DEFAULT_TENANT : tenantId;
    }

    /**
     * The attributes exported to logging MDC and to span attributes.
     *
     * <p>Note what is <em>not</em> safe to copy onto metric tags from here: user,
     * session and tenant are unbounded, and putting them on a time series is how
     * an observability bill overtakes the AI bill. Traces and the usage ledger
     * are where high-cardinality identity belongs.
     */
    public Map<String, String> asAttributes() {
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("ai.trace_id", traceId);
        attributes.put("ai.request_id", requestId);
        attributes.put("ai.application", applicationId);
        attributes.put("ai.use_case", useCase);
        attributes.put("ai.environment", environment);
        attributes.put("ai.region", region);
        putIfPresent(attributes, "ai.user_id", userId);
        putIfPresent(attributes, "ai.tenant_id", tenantId);
        putIfPresent(attributes, "ai.session_id", sessionId);
        attributes.putAll(tags);
        return Map.copyOf(attributes);
    }

    /** The bounded subset that is safe to use as metric tags. */
    public Map<String, String> asMetricTags() {
        return Map.of(
                "application", applicationId,
                "use_case", useCase,
                "environment", environment,
                "region", region);
    }

    private static void putIfPresent(Map<String, String> target, String key, String value) {
        if (value != null && !value.isBlank()) {
            target.put(key, value);
        }
    }

    private static String blankToUnknown(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
