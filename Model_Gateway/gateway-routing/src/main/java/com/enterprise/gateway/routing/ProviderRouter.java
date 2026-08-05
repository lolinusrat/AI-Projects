package com.enterprise.gateway.routing;

import com.enterprise.gateway.common.error.ProviderUnavailableException;
import com.enterprise.gateway.common.model.ProviderHealth;
import com.enterprise.gateway.health.ProviderHealthMonitor;
import com.enterprise.gateway.token.CostCalculator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Orders resolved candidates into the sequence the gateway will actually try.
 *
 * <p>Ordering is health-first, then strategy — always in that order, and the
 * reason is worth being explicit about. Applying the strategy first and then
 * filtering health would send a cost-optimised profile to its cheapest
 * deployment even while that deployment's breaker is open, and only fail over
 * after wasting an attempt. Grouping by health first means the strategy chooses
 * among deployments that can actually answer.
 *
 * <p>Degraded deployments are kept, ranked below every healthy one. During a
 * partial vendor incident a degraded endpoint answering slowly is worth far
 * more than a clean failure, and this is the difference between the two.
 */
public class ProviderRouter {

    private static final Logger log = LoggerFactory.getLogger(ProviderRouter.class);

    private final ProviderHealthMonitor healthMonitor;
    private final CostCalculator costCalculator;

    public ProviderRouter(ProviderHealthMonitor healthMonitor, CostCalculator costCalculator) {
        this.healthMonitor = Objects.requireNonNull(healthMonitor, "healthMonitor must not be null");
        this.costCalculator = Objects.requireNonNull(costCalculator, "costCalculator must not be null");
    }

    /**
     * Produces the ordered attempt sequence.
     *
     * @param candidates            everything resolution found, in catalog order
     * @param policy                the profile's routing policy
     * @param estimatedInputTokens  used only by {@link RoutingPolicy.Strategy#LOWEST_COST}
     * @param estimatedOutputTokens used only by {@link RoutingPolicy.Strategy#LOWEST_COST}
     * @return candidates in the order they should be tried, longest-first preference
     * @throws ProviderUnavailableException if every candidate is offline
     */
    public List<ResolvedTarget> route(List<ResolvedTarget> candidates, RoutingPolicy policy,
                                      long estimatedInputTokens, long estimatedOutputTokens) {
        List<ResolvedTarget> healthy = new ArrayList<>();
        List<ResolvedTarget> degraded = new ArrayList<>();
        List<String> offline = new ArrayList<>();

        for (ResolvedTarget candidate : candidates) {
            ProviderHealth health = healthMonitor.healthOf(candidate.providerId(), candidate.deploymentId());
            switch (health.state()) {
                case HEALTHY -> healthy.add(candidate);
                case DEGRADED -> degraded.add(candidate);
                case OFFLINE -> offline.add(candidate.qualifiedId() + " (" + health.circuitState() + ")");
            }
        }

        if (healthy.isEmpty() && degraded.isEmpty()) {
            throw new ProviderUnavailableException(
                    "every deployment of profile '" + candidates.get(0).modelProfile() + "' is offline",
                    offline);
        }

        List<ResolvedTarget> ordered = new ArrayList<>();
        ordered.addAll(applyStrategy(healthy, policy, estimatedInputTokens, estimatedOutputTokens));
        ordered.addAll(applyStrategy(degraded, policy, estimatedInputTokens, estimatedOutputTokens));

        if (!offline.isEmpty() && log.isDebugEnabled()) {
            log.debug("routing '{}': {} usable, skipping offline {}",
                    candidates.get(0).modelProfile(), ordered.size(), offline);
        }
        return ordered;
    }

    private List<ResolvedTarget> applyStrategy(List<ResolvedTarget> targets, RoutingPolicy policy,
                                               long inputTokens, long outputTokens) {
        if (targets.size() <= 1) {
            return targets;
        }
        return switch (policy.strategy()) {
            case PRIORITY -> targets.stream()
                    .sorted(Comparator.comparingInt(ResolvedTarget::priority))
                    .toList();

            case LOWEST_LATENCY -> targets.stream()
                    .sorted(Comparator.comparingLong(this::observedLatencyMillis)
                            // A deployment with no observations yet reads as zero latency and
                            // would otherwise always win. Priority breaks the tie so a cold
                            // start does not stampede onto an unproven endpoint.
                            .thenComparingInt(ResolvedTarget::priority))
                    .toList();

            case LOWEST_COST -> targets.stream()
                    .sorted(Comparator.comparing((ResolvedTarget t) -> estimatedCost(t, inputTokens, outputTokens))
                            .thenComparingInt(ResolvedTarget::priority))
                    .toList();

            case WEIGHTED -> weightedShuffle(targets);
        };
    }

    private long observedLatencyMillis(ResolvedTarget target) {
        return healthMonitor.healthOf(target.providerId(), target.deploymentId())
                .averageLatency().toMillis();
    }

    /**
     * The cost of serving this request on a candidate.
     *
     * <p>An unpriced model sorts last rather than first. Zero would otherwise make
     * "we have no price for this" indistinguishable from "this is free", and a
     * cost-optimised policy would then route every request to whichever model the
     * catalog had most recently forgotten.
     */
    private BigDecimal estimatedCost(ResolvedTarget target, long inputTokens, long outputTokens) {
        return costCalculator.estimateFor(target.providerId(), target.model(), inputTokens, outputTokens)
                .orElse(new BigDecimal(Long.MAX_VALUE));
    }

    /**
     * Orders candidates by a weighted random draw without replacement.
     *
     * <p>Drawing the whole order, rather than only the winner, is what makes
     * weighted routing compose with failover: the runner-up is already decided,
     * and it was decided by the same weights. Picking one at random and then
     * falling back to catalog order would send every failover to the same
     * deployment regardless of its share.
     */
    private List<ResolvedTarget> weightedShuffle(List<ResolvedTarget> targets) {
        List<ResolvedTarget> remaining = new ArrayList<>(targets);
        List<ResolvedTarget> ordered = new ArrayList<>(targets.size());

        while (!remaining.isEmpty()) {
            int totalWeight = remaining.stream().mapToInt(t -> Math.max(t.weight(), 0)).sum();
            if (totalWeight <= 0) {
                // Every remaining candidate has zero weight: nothing to distribute by.
                ordered.addAll(remaining);
                break;
            }
            int draw = ThreadLocalRandom.current().nextInt(totalWeight);
            int cumulative = 0;
            for (int i = 0; i < remaining.size(); i++) {
                cumulative += Math.max(remaining.get(i).weight(), 0);
                if (draw < cumulative) {
                    ordered.add(remaining.remove(i));
                    break;
                }
            }
        }
        return ordered;
    }
}
