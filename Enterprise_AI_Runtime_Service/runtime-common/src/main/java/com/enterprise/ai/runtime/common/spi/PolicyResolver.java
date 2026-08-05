package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import reactor.core.publisher.Mono;

/**
 * Resolves every policy that applies to a request, as one consistent set.
 *
 * <p>All of them at once, in one stage. Resolving piecemeal — each stage reading
 * the policy it needs at the moment it needs it — lets a control-plane
 * publication land mid-request and apply the old budget with the new guardrails
 * to the same call. It also leaves an audit record with no single answer to
 * "which configuration version ran".
 */
@FunctionalInterface
public interface PolicyResolver {

    /**
     * @param context a request whose prompt has been resolved
     * @return the frozen policy set
     * @throws com.enterprise.ai.runtime.common.exception.PolicyViolationException
     *         signalled through the {@code Mono} when the caller named a profile
     *         that is not published, or one it may not use from this region
     */
    Mono<RuntimePolicies> resolve(ExecutionContext context);
}
