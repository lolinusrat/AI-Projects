package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import java.util.Optional;

/**
 * Read-only access to the approved configuration the control plane has published.
 *
 * <p><strong>Every method is synchronous and returns an {@link Optional}, not a
 * {@code Mono}.</strong> That is a deliberate statement about what this is: an
 * in-process read of already-published data, with no network hop and no failure
 * mode worth a timeout or a circuit breaker. Making it reactive would imply
 * latency it does not have, and would invite someone to wrap it in a retry.
 *
 * <p>The runtime never writes here, and never reaches past this interface to a
 * prompt registry or a policy service. Those live in the control plane, behind
 * their own approval and audit, and are published to this cache. Keeping the
 * request path a cache read is what lets the runtime keep serving while the
 * management plane is being deployed to.
 */
public interface RuntimeConfigurationCache {

    /**
     * Whether configuration has ever arrived.
     *
     * <p>Drives the readiness probe. An instance with an empty cache is alive but
     * must not receive traffic — it could only refuse every request.
     */
    boolean isPopulated();

    /** The control-plane configuration version currently held, for audit. */
    String version();

    /**
     * Resolves an approved prompt.
     *
     * @param promptId    the reference the caller supplied
     * @param version     a specific version to pin, or null for the current approved one
     * @param environment the environment approval is scoped to
     * @return the definition, or empty if there is no approved version to run
     */
    Optional<PromptDefinition> prompt(String promptId, String version, String environment);

    /**
     * Resolves a model profile.
     *
     * @param name        the profile the caller named
     * @param environment the environment it must be published to
     */
    Optional<ModelProfile> modelProfile(String name, String environment);

    Optional<RoutingPolicy> routingPolicy(PolicySelector selector);

    Optional<BudgetPolicy> budgetPolicy(PolicySelector selector);

    Optional<GuardrailPolicy> guardrailPolicy(PolicySelector selector);

    Optional<EvaluationPolicy> evaluationPolicy(PolicySelector selector);

    Optional<ApprovalPolicy> approvalPolicy(PolicySelector selector);

    Optional<RuntimePolicies.CachePolicy> cachePolicy(PolicySelector selector);

    /**
     * What a policy lookup is resolved against.
     *
     * <p>Policy is rarely global. The same guardrail policy is stricter for one
     * use case than another, and a budget belongs to an application within a
     * tenant. Passing the whole selector lets an implementation resolve from most
     * specific to least specific without the caller knowing the precedence rules,
     * which are the control plane's to define.
     *
     * @param application  calling application
     * @param useCase      what the call is for
     * @param environment  deployment environment
     * @param region       deployment region, for data-residency rules
     * @param tenant       tenant the call is attributed to
     * @param modelProfile the profile being executed
     * @param promptId     the prompt being run, when there is one
     */
    record PolicySelector(
            String application,
            String useCase,
            String environment,
            String region,
            String tenant,
            String modelProfile,
            String promptId) {
    }
}
