package com.enterprise.gateway.common.error;

import java.time.Duration;
import org.springframework.lang.Nullable;

/**
 * The calling application exhausted the quota the gateway holds for it.
 *
 * <p>Distinct from {@link ProviderRateLimitedException}: no vendor pushed back,
 * and no other provider will help, because the limit is the gateway's own and
 * applies to the application regardless of where its traffic is routed. The
 * router does not fail over on this.
 *
 * <p>This is not a budget decision. Budgets — spend against a financial limit —
 * belong to the Runtime Service and are enforced before the gateway is called.
 * This is a throughput guard that stops one application starving every other
 * one of a shared vendor account.
 */
public class QuotaExceededException extends GatewayException {

    private final String scope;
    private final long limit;
    private final Duration retryAfter;

    public QuotaExceededException(String scope, long limit, @Nullable Duration retryAfter) {
        super(GatewayErrorCode.QUOTA_EXCEEDED,
                "application quota exhausted for scope '" + scope + "' (limit " + limit + ")",
                true);
        this.scope = scope;
        this.limit = limit;
        this.retryAfter = retryAfter == null ? Duration.ofSeconds(1) : retryAfter;
        detail("scope", scope);
        detail("limit", limit);
        detail("retryAfterSeconds", this.retryAfter.toSeconds());
    }

    /** The quota scope that was exhausted, usually {@code tenant:application}. */
    public String scope() {
        return scope;
    }

    public long limit() {
        return limit;
    }

    @Override
    public Duration retryAfter() {
        return retryAfter;
    }
}
