package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache.PolicySelector;
import java.util.Optional;

/**
 * One immutable version of the approved configuration.
 *
 * <p>Separated from {@link RuntimeConfigurationCache} because they answer
 * different questions. The cache is a <em>live view</em> — "what is approved
 * right now" — which is the right thing for a health probe or a one-shot lookup.
 * A snapshot is a <em>pinned version</em> — "what was approved when this request
 * started" — which is the only correct thing for a request to read.
 *
 * <p>Every method on a snapshot answers from the same configuration version, so
 * a caller holding one cannot observe a mixture no matter how many publications
 * land while it works. {@link #version()} identifies which version answered,
 * and it is recorded on the response and in the usage ledger so an audit has a
 * single answer to "which configuration governed this request".
 */
public interface ConfigurationSnapshot {

    /**
     * Whether configuration has ever arrived.
     *
     * <p>Drives the readiness probe. An instance with an empty cache is alive but
     * must not receive traffic — it could only refuse every request.
     */
    boolean isPopulated();

    /** The control-plane configuration version this snapshot holds, for audit. */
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
}
