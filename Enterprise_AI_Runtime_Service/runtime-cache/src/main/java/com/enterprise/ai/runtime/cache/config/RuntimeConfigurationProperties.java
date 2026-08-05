package com.enterprise.ai.runtime.cache.config;

import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * A locally configured stand-in for the control plane.
 *
 * <p>In a real deployment the AI Control Plane publishes approved configuration
 * to this service and these properties stay empty. They exist so the service is
 * runnable — and testable — without standing up a control plane, and so the
 * shape of what the control plane publishes is written down somewhere
 * executable rather than only in a document.
 *
 * <p>The distinction is enforced by {@link #version()}: configuration loaded
 * from here is stamped with a version that says where it came from, so nothing
 * that reads a usage record can mistake a developer's laptop configuration for
 * an approved publication.
 *
 * @param version       version stamp for this configuration
 * @param environment   the environment this instance serves
 * @param prompts       approved prompt versions
 * @param modelProfiles published model profiles
 * @param policies      layered policy bindings, most specific winning
 */
@ConfigurationProperties(prefix = "runtime.configuration")
public record RuntimeConfigurationProperties(
        String version,
        String environment,
        List<PromptProperties> prompts,
        List<ProfileProperties> modelProfiles,
        List<BindingProperties> policies) {

    public RuntimeConfigurationProperties {
        version = version == null ? "local-configuration" : version;
        environment = environment == null ? "local" : environment;
        prompts = prompts == null ? List.of() : List.copyOf(prompts);
        modelProfiles = modelProfiles == null ? List.of() : List.copyOf(modelProfiles);
        policies = policies == null ? List.of() : List.copyOf(policies);
    }

    /** Whether anything at all was configured; an empty set leaves the cache unpopulated. */
    public boolean isEmpty() {
        return prompts.isEmpty() && modelProfiles.isEmpty() && policies.isEmpty();
    }

    /** Converts these properties into the snapshot the cache serves. */
    public RuntimeConfigurationSnapshot toSnapshot() {
        Map<String, List<PromptDefinition>> byId = new LinkedHashMap<>();
        Map<String, String> currentVersions = new LinkedHashMap<>();
        for (PromptProperties prompt : prompts) {
            byId.computeIfAbsent(prompt.id(), key -> new ArrayList<>()).add(prompt.toDefinition());
            // Last-declared wins when several are marked current, and the first
            // declared version is the fallback when none is.
            if (prompt.isCurrent() || !currentVersions.containsKey(prompt.id())) {
                currentVersions.put(prompt.id(), prompt.version());
            }
        }

        Map<String, ModelProfile> profiles = new LinkedHashMap<>();
        for (ProfileProperties profile : modelProfiles) {
            profiles.put(profile.name(), profile.toModelProfile());
        }

        return new RuntimeConfigurationSnapshot(version, environment, Instant.now(),
                byId, currentVersions, profiles,
                policies.stream().map(BindingProperties::toBinding).toList());
    }

    /**
     * @param id            the reference callers use
     * @param version       this version's identifier
     * @param current       whether this is the version served when no version is pinned
     * @param systemTemplate operator-authored framing
     * @param userTemplate  optional user-turn template
     * @param requiredVariables variables composition will refuse to proceed without
     * @param defaults      fallbacks for omitted variables
     * @param modelProfile  the profile this prompt was approved against
     * @param allowCallerSystemPrompt whether callers may add their own framing
     * @param maxContextTokens ceiling on the composed prompt
     */
    public record PromptProperties(
            String id,
            String version,
            Boolean current,
            String systemTemplate,
            String userTemplate,
            Set<String> requiredVariables,
            Map<String, Object> defaults,
            String modelProfile,
            Boolean allowCallerSystemPrompt,
            Integer maxContextTokens) {

        public boolean isCurrent() {
            return Boolean.TRUE.equals(current);
        }

        PromptDefinition toDefinition() {
            return new PromptDefinition(id, version, systemTemplate, userTemplate,
                    requiredVariables, defaults, modelProfile,
                    !Boolean.FALSE.equals(allowCallerSystemPrompt), maxContextTokens);
        }
    }

    /** @see ModelProfile */
    public record ProfileProperties(
            String name,
            Integer maxOutputTokens,
            Integer contextWindowTokens,
            Double defaultTemperature,
            Double maxTemperature,
            Boolean structuredOutputSupported,
            Boolean streamingSupported,
            Set<String> allowedRegions) {

        ModelProfile toModelProfile() {
            return new ModelProfile(name,
                    maxOutputTokens == null ? 4096 : maxOutputTokens,
                    contextWindowTokens == null ? 128_000 : contextWindowTokens,
                    defaultTemperature, maxTemperature,
                    !Boolean.FALSE.equals(structuredOutputSupported),
                    !Boolean.FALSE.equals(streamingSupported),
                    allowedRegions);
        }
    }

    /**
     * One layered policy rule. Null selector fields match anything; null policy
     * fields defer to a less specific binding.
     */
    public record BindingProperties(
            String application,
            String useCase,
            String modelProfile,
            RoutingProperties routing,
            BudgetProperties budget,
            GuardrailProperties guardrail,
            EvaluationProperties evaluation,
            ApprovalProperties approval,
            CacheProperties cache) {

        RuntimeConfigurationSnapshot.PolicyBinding toBinding() {
            return new RuntimeConfigurationSnapshot.PolicyBinding(
                    application, useCase, modelProfile,
                    routing == null ? null : routing.toPolicy(modelProfile),
                    budget == null ? null : budget.toPolicy(),
                    guardrail == null ? null : guardrail.toPolicy(),
                    evaluation == null ? null : evaluation.toPolicy(),
                    approval == null ? null : approval.toPolicy(),
                    cache == null ? null : cache.toPolicy());
        }
    }

    /** @see RoutingPolicy */
    public record RoutingProperties(
            String fallbackProfile,
            Duration requestTimeout,
            Integer maxAttempts,
            Boolean streamingAllowed) {

        RoutingPolicy toPolicy(String modelProfile) {
            return new RoutingPolicy(
                    modelProfile == null ? "default" : modelProfile,
                    fallbackProfile,
                    requestTimeout,
                    maxAttempts == null ? 2 : maxAttempts,
                    !Boolean.FALSE.equals(streamingAllowed));
        }
    }

    /** @see BudgetPolicy */
    public record BudgetProperties(Boolean enforced, List<LimitProperties> limits) {

        BudgetPolicy toPolicy() {
            return new BudgetPolicy(
                    limits == null ? List.of() : limits.stream().map(LimitProperties::toLimit).toList(),
                    !Boolean.FALSE.equals(enforced));
        }
    }

    /** @see BudgetPolicy.BudgetLimit */
    public record LimitProperties(
            BudgetPolicy.BudgetScope scope,
            BudgetPolicy.BudgetPeriod period,
            BigDecimal maxCost,
            Long maxTokens,
            String currency) {

        BudgetPolicy.BudgetLimit toLimit() {
            return new BudgetPolicy.BudgetLimit(scope, period, maxCost, maxTokens, currency);
        }
    }

    /** @see GuardrailPolicy */
    public record GuardrailProperties(
            List<GuardrailPolicy.Check> inputChecks,
            List<GuardrailPolicy.Check> outputChecks,
            GuardrailPolicy.FailureMode failureMode,
            Duration timeout,
            Boolean failOpen) {

        GuardrailPolicy toPolicy() {
            return new GuardrailPolicy(inputChecks, outputChecks, failureMode, timeout,
                    Boolean.TRUE.equals(failOpen));
        }
    }

    /** @see EvaluationPolicy */
    public record EvaluationProperties(
            List<EvaluationPolicy.Check> synchronousChecks,
            List<EvaluationPolicy.Check> asynchronousChecks,
            Double sampleRate,
            Double minimumScore,
            Boolean blockBelowMinimum,
            Duration timeout) {

        EvaluationPolicy toPolicy() {
            return new EvaluationPolicy(synchronousChecks, asynchronousChecks,
                    sampleRate == null ? 0.0d : sampleRate, minimumScore,
                    Boolean.TRUE.equals(blockBelowMinimum), timeout);
        }
    }

    /** @see ApprovalPolicy */
    public record ApprovalProperties(
            ApprovalPolicy.Mode mode,
            BigDecimal costThreshold,
            Duration waitTimeout,
            Set<String> triggerUseCases) {

        ApprovalPolicy toPolicy() {
            return new ApprovalPolicy(mode, costThreshold, waitTimeout, triggerUseCases);
        }
    }

    /** @see RuntimePolicies.CachePolicy */
    public record CacheProperties(Boolean enabled, Duration ttl, Boolean cacheStreamedResponses) {

        RuntimePolicies.CachePolicy toPolicy() {
            boolean on = Boolean.TRUE.equals(enabled);
            return new RuntimePolicies.CachePolicy(on,
                    ttl == null ? Duration.ofMinutes(5) : ttl,
                    Boolean.TRUE.equals(cacheStreamedResponses));
        }
    }
}
