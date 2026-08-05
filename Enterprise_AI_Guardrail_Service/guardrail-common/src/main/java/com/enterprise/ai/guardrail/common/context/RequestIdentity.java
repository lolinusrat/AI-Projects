package com.enterprise.ai.guardrail.common.context;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Who is asking, on whose behalf, and under which trace.
 *
 * <p>Everything here is attribution. None of it is content, and that separation
 * is load-bearing: identity is safe to log, index, emit as metric tags and keep
 * for years, while {@link EvaluationPayload} is none of those things. Keeping
 * them in one object would make it impossible to say "log the context" and mean
 * something safe.
 *
 * @param requestId   the Runtime Service's request identifier; the join key across the platform
 * @param traceId     the W3C trace identifier, when one was propagated
 * @param tenant      the customer this request belongs to
 * @param application the deployed application that originated it
 * @param useCase     the AI use case within that application; the binding point for policy
 * @param user        the end user, already pseudonymised by the Runtime Service
 * @param sessionId   the conversation, when the use case is conversational
 * @param receivedAt  when this service accepted the request
 * @param attributes  additional attribution the Runtime Service supplied
 */
public record RequestIdentity(
        String requestId,
        String traceId,
        String tenant,
        String application,
        String useCase,
        String user,
        String sessionId,
        Instant receivedAt,
        Map<String, String> attributes) {

    /** Attribute keys the Runtime Service is known to send. */
    public static final String ATTR_TENANT = "tenantId";
    public static final String ATTR_APPLICATION = "applicationId";
    public static final String ATTR_USE_CASE = "useCaseId";
    public static final String ATTR_USER = "userId";
    public static final String ATTR_SESSION = "sessionId";
    public static final String ATTR_REQUEST = "requestId";
    public static final String ATTR_TRACE = "traceId";

    public RequestIdentity {
        Objects.requireNonNull(requestId, "requestId");
        receivedAt = receivedAt == null ? Instant.now() : receivedAt;
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    /**
     * Rebuilds an identity from the flat attribute map the wire protocol carries.
     *
     * <p>The Runtime Service sends attribution as {@code Map<String,String>}
     * rather than a typed object, so that adding an attribution dimension there
     * does not require a release here. The cost is this method, which is the one
     * place that knows the key names.
     */
    public static RequestIdentity fromAttributes(Map<String, String> attributes) {
        Map<String, String> source = attributes == null ? Map.of() : attributes;
        Map<String, String> extra = new LinkedHashMap<>(source);
        extra.keySet().removeAll(java.util.Set.of(ATTR_TENANT, ATTR_APPLICATION, ATTR_USE_CASE,
                ATTR_USER, ATTR_SESSION, ATTR_REQUEST, ATTR_TRACE));

        return new RequestIdentity(
                source.getOrDefault(ATTR_REQUEST, "unattributed-" + java.util.UUID.randomUUID()),
                source.get(ATTR_TRACE),
                source.get(ATTR_TENANT),
                source.get(ATTR_APPLICATION),
                source.get(ATTR_USE_CASE),
                source.get(ATTR_USER),
                source.get(ATTR_SESSION),
                Instant.now(),
                extra);
    }

    public Optional<String> attribute(String key) {
        return Optional.ofNullable(attributes.get(key));
    }

    /**
     * The dimensions safe to attach to a metric.
     *
     * <p>Tenant, application and use case only. User and session are deliberately
     * absent: they are unbounded, and a per-user label on a counter is how a
     * metrics backend acquires a million-series cardinality explosion and stops
     * being queryable. Those dimensions belong in the audit trail, which is
     * indexed for exactly that lookup.
     */
    public Map<String, String> metricDimensions() {
        Map<String, String> dimensions = new LinkedHashMap<>();
        dimensions.put("tenant", orUnknown(tenant));
        dimensions.put("application", orUnknown(application));
        dimensions.put("useCase", orUnknown(useCase));
        return Map.copyOf(dimensions);
    }

    private static String orUnknown(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
