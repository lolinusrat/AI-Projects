package com.enterprise.ai.runtime.cache.config;

import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.ConfigurationSnapshot;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Holds the current configuration snapshot in memory and swaps it atomically.
 *
 * <p>The whole cache is one {@link AtomicReference}. Readers never lock, and a
 * publication is a single reference write, so a request either sees the whole
 * old snapshot or the whole new one — never a mixture. A {@code ConcurrentHashMap}
 * per configuration type would have been the obvious alternative and would allow
 * exactly the torn read this design exists to prevent.
 *
 * <p>Losing this cache costs nothing but a warm-up. It is a projection of state
 * the control plane owns, which is what makes an instance of this service
 * disposable: rebuilding one is a capacity event, not a data-recovery event.
 */
public class InMemoryRuntimeConfigurationCache implements RuntimeConfigurationCache {

    private static final Logger log = LoggerFactory.getLogger(InMemoryRuntimeConfigurationCache.class);

    private final AtomicReference<RuntimeConfigurationSnapshot> snapshot;
    private final String environment;

    public InMemoryRuntimeConfigurationCache(String environment) {
        this.environment = environment;
        this.snapshot = new AtomicReference<>(RuntimeConfigurationSnapshot.empty(environment));
    }

    /**
     * Installs a new snapshot.
     *
     * <p>Rejects a snapshot for a different environment rather than serving it.
     * A staging configuration reaching a production instance is a deployment
     * mistake that would otherwise present as subtly wrong policy — the kind that
     * is discovered by an auditor rather than by a monitor.
     *
     * @param published the snapshot the control plane published
     * @throws IllegalArgumentException if it is scoped to another environment
     */
    public void publish(RuntimeConfigurationSnapshot published) {
        if (!environment.equals(published.environment())) {
            throw new IllegalArgumentException(
                    "refusing configuration for environment '" + published.environment()
                            + "': this instance serves '" + environment + "'");
        }
        RuntimeConfigurationSnapshot previous = snapshot.getAndSet(published);
        log.info("runtime configuration published: version={} previousVersion={} prompts={} profiles={} bindings={}",
                published.version(), previous.version(), published.prompts().size(),
                published.modelProfiles().size(), published.policyBindings().size());
    }

    /** The snapshot currently being served, for diagnostics and the readiness probe. */
    public RuntimeConfigurationSnapshot current() {
        return snapshot.get();
    }

    /**
     * Pins the current configuration for one request.
     *
     * <p>A single volatile read, and then the returned view answers every
     * question from that one version. Publications arriving afterwards are
     * invisible to whoever holds this pin.
     */
    @Override
    public ConfigurationSnapshot pin() {
        return new PinnedSnapshot(snapshot.get(), environment);
    }

    @Override
    public boolean isPopulated() {
        return snapshot.get().isPopulated();
    }

    @Override
    public String version() {
        return snapshot.get().version();
    }

    @Override
    public Optional<PromptDefinition> prompt(String promptId, String version, String environment) {
        if (!matchesEnvironment(environment)) {
            return Optional.empty();
        }
        return snapshot.get().prompt(promptId, version);
    }

    @Override
    public Optional<ModelProfile> modelProfile(String name, String environment) {
        if (!matchesEnvironment(environment)) {
            return Optional.empty();
        }
        return snapshot.get().modelProfile(name);
    }

    @Override
    public Optional<RoutingPolicy> routingPolicy(PolicySelector selector) {
        return snapshot.get().resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::routing);
    }

    @Override
    public Optional<BudgetPolicy> budgetPolicy(PolicySelector selector) {
        return snapshot.get().resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::budget);
    }

    @Override
    public Optional<GuardrailPolicy> guardrailPolicy(PolicySelector selector) {
        return snapshot.get().resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::guardrail);
    }

    @Override
    public Optional<EvaluationPolicy> evaluationPolicy(PolicySelector selector) {
        return snapshot.get().resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::evaluation);
    }

    @Override
    public Optional<ApprovalPolicy> approvalPolicy(PolicySelector selector) {
        return snapshot.get().resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::approval);
    }

    @Override
    public Optional<RuntimePolicies.CachePolicy> cachePolicy(PolicySelector selector) {
        return snapshot.get().resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::cache);
    }

    /**
     * Guards against a caller asserting an environment this instance does not serve.
     *
     * <p>{@code null} is accepted as "whatever this instance serves", because most
     * call sites have no reason to name it.
     */
    private boolean matchesEnvironment(String requested) {
        return requested == null || requested.isBlank() || environment.equals(requested);
    }

    /**
     * An immutable view of one configuration version.
     *
     * <p>Holds a direct reference to the snapshot rather than re-reading the
     * {@link AtomicReference}, which is the entire point: a request that pins
     * cannot observe a publication that lands while it executes.
     */
    private record PinnedSnapshot(RuntimeConfigurationSnapshot snapshot, String environment)
            implements ConfigurationSnapshot {

        @Override
        public boolean isPopulated() {
            return snapshot.isPopulated();
        }

        @Override
        public String version() {
            return snapshot.version();
        }

        @Override
        public Optional<PromptDefinition> prompt(String promptId, String version, String requested) {
            return matchesEnvironment(requested) ? snapshot.prompt(promptId, version) : Optional.empty();
        }

        @Override
        public Optional<ModelProfile> modelProfile(String name, String requested) {
            return matchesEnvironment(requested) ? snapshot.modelProfile(name) : Optional.empty();
        }

        @Override
        public Optional<RoutingPolicy> routingPolicy(PolicySelector selector) {
            return snapshot.resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::routing);
        }

        @Override
        public Optional<BudgetPolicy> budgetPolicy(PolicySelector selector) {
            return snapshot.resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::budget);
        }

        @Override
        public Optional<GuardrailPolicy> guardrailPolicy(PolicySelector selector) {
            return snapshot.resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::guardrail);
        }

        @Override
        public Optional<EvaluationPolicy> evaluationPolicy(PolicySelector selector) {
            return snapshot.resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::evaluation);
        }

        @Override
        public Optional<ApprovalPolicy> approvalPolicy(PolicySelector selector) {
            return snapshot.resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::approval);
        }

        @Override
        public Optional<RuntimePolicies.CachePolicy> cachePolicy(PolicySelector selector) {
            return snapshot.resolvePolicy(selector, RuntimeConfigurationSnapshot.PolicyBinding::cache);
        }

        private boolean matchesEnvironment(String requested) {
            return requested == null || requested.isBlank() || environment.equals(requested);
        }
    }
}
