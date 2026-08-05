package com.enterprise.gateway.routing;

/**
 * How to choose among the deployments behind a model profile.
 *
 * <p>Policies are authored and approved in the control plane and published to
 * the gateway. The gateway <em>executes</em> them and owns none of them — which
 * is what lets an operator shift traffic between vendors, or pin a profile to a
 * region for a compliance review, without a gateway release.
 *
 * @param strategy        how candidates are ordered
 * @param failoverEnabled whether a failed attempt may be retried on another deployment
 * @param maxAttempts     ceiling on total provider calls, failover included
 * @param pinRegion       whether a request may only be served from its own region
 */
public record RoutingPolicy(Strategy strategy, boolean failoverEnabled, int maxAttempts, boolean pinRegion) {

    /**
     * The default: try deployments in catalog order, fail over, and stop after three.
     *
     * <p>Three is a considered number rather than a round one. Each attempt costs
     * a full model latency, so a caller waiting on the fourth has usually
     * exceeded its own timeout already — and if three independent deployments
     * have failed, the problem is not the deployments.
     */
    public static final RoutingPolicy DEFAULT = new RoutingPolicy(Strategy.PRIORITY, true, 3, false);

    /** For profiles where a second attempt would be worse than a clean failure. */
    public static final RoutingPolicy NO_FAILOVER = new RoutingPolicy(Strategy.PRIORITY, false, 1, false);

    public RoutingPolicy {
        strategy = strategy == null ? Strategy.PRIORITY : strategy;
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1, got " + maxAttempts);
        }
    }

    /** The effective attempt ceiling, which is 1 when failover is off whatever {@code maxAttempts} says. */
    public int effectiveMaxAttempts() {
        return failoverEnabled ? maxAttempts : 1;
    }

    /** Candidate ordering strategies. */
    public enum Strategy {

        /**
         * Catalog order, by each deployment's declared priority.
         *
         * <p>The right default because it is predictable. An operator who put
         * Anthropic first expects Anthropic to serve the traffic, and a policy
         * that silently reorders on a latency measurement makes every "why did
         * this go to OpenAI?" question start from scratch.
         */
        PRIORITY,

        /**
         * Prefer the deployment with the lowest observed latency.
         *
         * <p>For interactive profiles. Beware that it concentrates traffic on
         * whichever deployment is currently fastest, which is also how a fast
         * deployment becomes a saturated one — the rate limiter, not this
         * strategy, is what stops that.
         */
        LOWEST_LATENCY,

        /**
         * Prefer the cheapest capable deployment.
         *
         * <p>For batch and background profiles, where a second of latency is
         * worth less than the price difference between two model tiers.
         */
        LOWEST_COST,

        /**
         * Distribute by declared weight.
         *
         * <p>The strategy that makes a migration survivable: send 5% to a new
         * vendor, watch the metrics, and raise the weight — rather than
         * discovering a wire-format incompatibility with 100% of production
         * traffic on it.
         */
        WEIGHTED
    }
}
