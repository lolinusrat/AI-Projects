package com.enterprise.ai.runtime.common.policy;

import java.time.Duration;
import java.util.Objects;

/**
 * Every policy that applies to one request, resolved once and then frozen.
 *
 * <p>Resolved as a set, in a single stage, rather than looked up piecemeal by
 * whichever stage happens to need one. That matters more than it looks: if the
 * guardrail stage re-read policy at the moment it ran, a control-plane
 * publication landing mid-request could apply the old budget and the new
 * guardrails to the same call. Reading once gives every stage a consistent view,
 * and gives an audit record a single answer to "which policy version ran".
 *
 * @param modelProfile the execution envelope
 * @param routing      how to execute it
 * @param budget       spend ceilings
 * @param guardrail    safety checks
 * @param evaluation   what gets measured
 * @param approval     when a human is required
 * @param cache        response caching
 * @param version      the control-plane configuration version these came from
 */
public record RuntimePolicies(
        ModelProfile modelProfile,
        RoutingPolicy routing,
        BudgetPolicy budget,
        GuardrailPolicy guardrail,
        EvaluationPolicy evaluation,
        ApprovalPolicy approval,
        CachePolicy cache,
        String version) {

    public RuntimePolicies {
        Objects.requireNonNull(modelProfile, "modelProfile");
        routing = routing == null ? RoutingPolicy.defaultFor(modelProfile.name()) : routing;
        budget = budget == null ? BudgetPolicy.UNLIMITED : budget;
        guardrail = guardrail == null ? GuardrailPolicy.DISABLED : guardrail;
        evaluation = evaluation == null ? EvaluationPolicy.DISABLED : evaluation;
        approval = approval == null ? ApprovalPolicy.AUTOMATIC : approval;
        cache = cache == null ? CachePolicy.DISABLED : cache;
        version = version == null ? "unversioned" : version;
    }

    /**
     * Response caching.
     *
     * @param enabled whether responses for this profile may be cached at all
     * @param ttl     how long an entry stays valid
     * @param cacheStreamedResponses whether streamed responses are also cached
     */
    public record CachePolicy(boolean enabled, Duration ttl, boolean cacheStreamedResponses) {

        public static final CachePolicy DISABLED = new CachePolicy(false, Duration.ZERO, false);

        public CachePolicy {
            ttl = ttl == null ? Duration.ZERO : ttl;
            if (enabled && ttl.isZero()) {
                throw new IllegalArgumentException("an enabled cache policy needs a non-zero ttl");
            }
        }
    }
}
