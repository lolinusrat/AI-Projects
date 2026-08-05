package com.enterprise.gateway.api.config;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Operational settings for the gateway itself, under {@code gateway}.
 *
 * <p>Everything here is about how this process behaves. What models exist,
 * which providers serve them and what they cost is <em>not</em> here — that is
 * catalog state published by the control plane, and putting it in application
 * configuration would mean a redeploy to change a route.
 *
 * @param limits          request ceilings enforced by admission control
 * @param health          health probing and refresh cadence
 * @param quotas          per-application throughput quotas, keyed by quota scope
 * @param requireAuth     whether callers must present a credential
 * @param ledgerEnabled   whether to persist a usage ledger row per request
 */
@ConfigurationProperties(prefix = "gateway")
public record GatewayProperties(
        @DefaultValue Limits limits,
        @DefaultValue Health health,
        @DefaultValue Map<String, Quota> quotas,
        @DefaultValue("true") boolean requireAuth,
        @DefaultValue("true") boolean ledgerEnabled) {

    public GatewayProperties {
        limits = limits == null ? new Limits(500, 64, 20, 32L * 1024 * 1024) : limits;
        health = health == null ? new Health(Duration.ofSeconds(60), Duration.ofSeconds(300), true) : health;
        quotas = quotas == null ? Map.of() : Map.copyOf(quotas);
    }

    /** The quota for an application, or an unlimited one if none is configured. */
    public Quota quotaFor(String scope) {
        return quotas.getOrDefault(scope, Quota.UNLIMITED);
    }

    /**
     * Ceilings applied to every request regardless of model.
     *
     * @param maxMessages        conversation turns accepted
     * @param maxTools           tool definitions accepted
     * @param maxAttachments     images and audio clips accepted
     * @param maxAttachmentBytes total decoded attachment size accepted
     */
    public record Limits(
            @DefaultValue("500") int maxMessages,
            @DefaultValue("64") int maxTools,
            @DefaultValue("20") int maxAttachments,
            @DefaultValue("33554432") long maxAttachmentBytes) {
    }

    /**
     * Background maintenance cadence.
     *
     * @param probeInterval   how often idle deployments are actively probed
     * @param catalogInterval how often the catalog is re-read from its source
     * @param probeEnabled    whether active probing runs at all
     */
    public record Health(
            @DefaultValue("60s") Duration probeInterval,
            @DefaultValue("300s") Duration catalogInterval,
            @DefaultValue("true") boolean probeEnabled) {
    }

    /**
     * One application's throughput quota.
     *
     * <p>A throughput guard, not a budget. Spend against a financial limit is the
     * Runtime Service's concern and is enforced before the gateway is reached.
     * This exists so one application cannot starve every other one of a shared
     * vendor account.
     *
     * @param requestsPerMinute RPM ceiling, 0 for unlimited
     * @param tokensPerMinute   TPM ceiling, 0 for unlimited
     */
    public record Quota(
            @DefaultValue("0") int requestsPerMinute,
            @DefaultValue("0") int tokensPerMinute) {

        public static final Quota UNLIMITED = new Quota(0, 0);
    }
}
