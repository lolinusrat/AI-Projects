package com.enterprise.ai.context;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.lang.Nullable;

/**
 * Identity attached to every platform invocation.
 *
 * <p>This is what turns an anonymous model call into an auditable one: the same
 * fields land in the log MDC, the OpenTelemetry span, the Micrometer tags and
 * the usage ledger row, so a spend spike can be traced back to an application,
 * a use case and a user without correlating by timestamp.
 *
 * @param traceId       distributed trace identifier, shared with upstream callers
 * @param requestId     identifier unique to this single invocation
 * @param applicationId the calling application, from configuration
 * @param useCase       what the call is for, e.g. {@code customer-summary}
 * @param environment   deployment environment, e.g. {@code production}
 * @param region        deployment region, e.g. {@code australia}
 * @param userId        end user on whose behalf the call is made
 * @param tenantId      tenant the cost and quota are charged to
 * @param sessionId     conversation this call belongs to
 * @param startedAt     when the platform accepted the request
 * @param tags          free-form dimensions supplied by the caller
 */
public record RequestContext(
        String traceId,
        String requestId,
        String applicationId,
        String useCase,
        String environment,
        String region,
        @Nullable String userId,
        @Nullable String tenantId,
        @Nullable String sessionId,
        Instant startedAt,
        Map<String, String> tags) {

    public RequestContext {
        tags = tags == null ? Map.of() : Map.copyOf(tags);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Tenant when known, otherwise a stable fallback so budget keys are never null. */
    public String tenantOrDefault() {
        return tenantId != null ? tenantId : "default";
    }

    /** The fields exported to logging MDC and metric tags. */
    public Map<String, String> asAttributes() {
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("ai.trace_id", traceId);
        attributes.put("ai.request_id", requestId);
        attributes.put("ai.application", applicationId);
        attributes.put("ai.use_case", useCase);
        attributes.put("ai.environment", environment);
        attributes.put("ai.region", region);
        if (userId != null) {
            attributes.put("ai.user_id", userId);
        }
        if (tenantId != null) {
            attributes.put("ai.tenant_id", tenantId);
        }
        if (sessionId != null) {
            attributes.put("ai.session_id", sessionId);
        }
        attributes.putAll(tags);
        return Map.copyOf(attributes);
    }

    /** Fluent builder for {@link RequestContext}. */
    public static final class Builder {

        private String traceId;
        private String requestId = UUID.randomUUID().toString();
        private String applicationId = "unknown";
        private String useCase = "unknown";
        private String environment = "unknown";
        private String region = "unknown";
        private String userId;
        private String tenantId;
        private String sessionId;
        private Instant startedAt = Instant.now();
        private Map<String, String> tags = Map.of();

        public Builder traceId(String traceId) { this.traceId = traceId; return this; }
        public Builder requestId(String requestId) { this.requestId = requestId; return this; }
        public Builder applicationId(String applicationId) { this.applicationId = applicationId; return this; }
        public Builder useCase(String useCase) { this.useCase = useCase; return this; }
        public Builder environment(String environment) { this.environment = environment; return this; }
        public Builder region(String region) { this.region = region; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder sessionId(String sessionId) { this.sessionId = sessionId; return this; }
        public Builder startedAt(Instant startedAt) { this.startedAt = startedAt; return this; }
        public Builder tags(Map<String, String> tags) { this.tags = tags; return this; }

        public RequestContext build() {
            if (traceId == null) {
                traceId = requestId;
            }
            return new RequestContext(traceId, requestId, applicationId, useCase, environment,
                    region, userId, tenantId, sessionId, startedAt, tags);
        }
    }
}
