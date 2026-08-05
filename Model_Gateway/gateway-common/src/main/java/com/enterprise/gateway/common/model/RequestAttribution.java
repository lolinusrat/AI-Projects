package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * Who a request is being executed on behalf of.
 *
 * <p>The gateway does not authenticate any of this — the Runtime Service has
 * already done that, and the gateway trusts its caller. What the gateway does
 * with it is decide quota scope, attribute spend, and tag telemetry.
 *
 * <p>{@code tenantId} and {@code principalId} are carried for the usage ledger
 * and for traces, and are deliberately <em>never</em> used as metric tags: they
 * are unbounded, and putting an unbounded dimension on a time series is how a
 * monitoring bill overtakes the AI bill it was meant to watch.
 *
 * @param tenantId      the customer or business unit spend is charged to
 * @param applicationId the calling application, the usual quota scope
 * @param useCase       the feature within the application
 * @param environment   deployment environment, e.g. {@code production}
 * @param region        data-residency region the request must stay within
 * @param principalId   the end user or service account, for audit only
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RequestAttribution(
        @Nullable String tenantId,
        String applicationId,
        @Nullable String useCase,
        @Nullable String environment,
        @Nullable String region,
        @Nullable String principalId) {

    public RequestAttribution {
        Objects.requireNonNull(applicationId, "applicationId must not be null");
    }

    public static RequestAttribution ofApplication(String applicationId) {
        return new RequestAttribution(null, applicationId, null, null, null, null);
    }

    /** The scope a per-application quota is counted against. */
    public String quotaScope() {
        return tenantId == null ? applicationId : tenantId + ":" + applicationId;
    }
}
