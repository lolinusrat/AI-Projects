package com.enterprise.ai.runtime.policy;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.ConfigurationException;
import com.enterprise.ai.runtime.common.exception.PolicyViolationException;
import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.ConfigurationSnapshot;
import com.enterprise.ai.runtime.common.spi.PolicyResolver;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import reactor.core.publisher.Mono;

/**
 * Resolves the whole policy set for a request, in one pass, from the runtime
 * configuration cache.
 *
 * <p>Profile selection follows a fixed precedence: what the caller asked for,
 * then what the prompt was approved against, then the platform default. Note
 * that the caller wins — but only over the choice of an <em>operator-defined
 * profile</em>. There is no rung on this ladder where an application can express
 * a model, a provider or a limit of its own, so caller precedence buys
 * flexibility without giving anything away.
 */
public class DefaultPolicyResolver implements PolicyResolver {

    private final RuntimeConfigurationCache configuration;
    private final String defaultModelProfile;

    public DefaultPolicyResolver(RuntimeConfigurationCache configuration, String defaultModelProfile) {
        this.configuration = configuration;
        this.defaultModelProfile = defaultModelProfile;
    }

    @Override
    public Mono<RuntimePolicies> resolve(ExecutionContext context) {
        return Mono.fromCallable(() -> resolveBlocking(context));
    }

    private RuntimePolicies resolveBlocking(ExecutionContext context) {
        // One pinned version answers all nine lookups below. Reading the live
        // cache for each would let a publication landing between them apply the
        // old budget with the new guardrails to the same request.
        ConfigurationSnapshot pinned = context.configuration().orElse(configuration);

        if (!pinned.isPopulated()) {
            throw ConfigurationException.notPopulated();
        }

        String profileName = selectProfileName(context);
        ModelProfile profile = pinned.modelProfile(profileName, context.environment())
                .orElseThrow(() -> PolicyViolationException.unknownModelProfile(profileName));

        // Data residency is checked here, before anything is spent and before the
        // prompt is sent anywhere — not at the gateway, which would already have
        // the payload in a region that may not be allowed to hold it.
        if (!profile.permitsRegion(context.region())) {
            throw PolicyViolationException.regionNotPermitted(profileName, context.region());
        }

        RuntimeConfigurationCache.PolicySelector selector = new RuntimeConfigurationCache.PolicySelector(
                context.application(), context.useCase(), context.environment(), context.region(),
                context.tenant(), profileName,
                context.prompt().map(PromptDefinition::promptId).orElse(null));

        RoutingPolicy routing = pinned.routingPolicy(selector)
                .orElseGet(() -> RoutingPolicy.defaultFor(profileName));

        if (context.isStreaming() && !(routing.streamingAllowed() && profile.streamingSupported())) {
            throw PolicyViolationException.streamingNotPermitted(profileName);
        }

        return new RuntimePolicies(
                profile,
                routing,
                pinned.budgetPolicy(selector).orElse(BudgetPolicy.UNLIMITED),
                pinned.guardrailPolicy(selector).orElse(GuardrailPolicy.DISABLED),
                pinned.evaluationPolicy(selector).orElse(EvaluationPolicy.DISABLED),
                pinned.approvalPolicy(selector).orElse(ApprovalPolicy.AUTOMATIC),
                pinned.cachePolicy(selector).orElse(RuntimePolicies.CachePolicy.DISABLED),
                pinned.version());
    }

    private String selectProfileName(ExecutionContext context) {
        String requested = context.invocation().modelProfile();
        if (requested != null && !requested.isBlank()) {
            return requested;
        }
        String fromPrompt = context.prompt().map(PromptDefinition::modelProfile).orElse(null);
        if (fromPrompt != null && !fromPrompt.isBlank()) {
            return fromPrompt;
        }
        return defaultModelProfile;
    }
}
