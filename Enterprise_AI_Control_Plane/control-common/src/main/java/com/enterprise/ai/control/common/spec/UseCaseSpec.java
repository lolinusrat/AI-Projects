package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One AI use case inside an application, and the place every policy is bound.
 *
 * <p>This is the join in the whole model. An application is a billing and
 * ownership record; a policy is a reusable rule; a use case is the statement
 * that <em>this</em> application, doing <em>this</em> thing, runs under
 * <em>these</em> rules. It is the object that becomes a policy binding in a
 * runtime snapshot, and the reason the runtime can resolve seven policies from
 * two strings on an inbound request.
 *
 * <p>Every policy reference is optional, and an absent one means "inherit from
 * the application". Requiring all of them would force each use case to restate
 * defaults, and a restated default is one that quietly stops tracking the
 * platform-wide value it was copied from.
 *
 * <p>Approval and response-cache settings are inline rather than referenced
 * registry objects. Both are a handful of scalars with no reuse across use cases
 * and no independent review cycle; giving them their own registry would add two
 * approval workflows to maintain in exchange for nothing.
 *
 * @param name             human-readable name
 * @param description      what the use case does
 * @param applicationId    owning application
 * @param promptId         prompt this use case runs; null when callers supply text
 * @param modelProfile     execution envelope; null inherits the application default
 * @param routingPolicy    routing rules; null inherits
 * @param guardrailPolicy  guardrail rules; null inherits
 * @param budgetPolicy     spend ceilings; null inherits
 * @param evaluationPolicy what is measured; null inherits
 * @param agentId          agent that orchestrates this use case, when it is agentic
 * @param approval         when a human must authorise a request
 * @param cache            response caching for this use case
 */
public record UseCaseSpec(
        String name,
        String description,
        String applicationId,
        String promptId,
        String modelProfile,
        String routingPolicy,
        String guardrailPolicy,
        String budgetPolicy,
        String evaluationPolicy,
        String agentId,
        ApprovalSettings approval,
        CacheSettings cache) implements ConfigurationSpec {

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.USE_CASE;
    }

    @Override
    public Set<ConfigurationRef> references() {
        Set<ConfigurationRef> refs = new LinkedHashSet<>();
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.APPLICATION, applicationId);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.PROMPT, promptId);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.MODEL_PROFILE, modelProfile);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.ROUTING_POLICY, routingPolicy);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.GUARDRAIL_POLICY, guardrailPolicy);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.BUDGET_POLICY, budgetPolicy);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.EVALUATION_POLICY, evaluationPolicy);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.AGENT, agentId);
        return refs;
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(ApplicationSpec.isBlank(name), "spec.name", "a use case needs a name")
                .addIf(ApplicationSpec.isBlank(applicationId), "spec.applicationId",
                        "a use case must belong to an application");
        if (approval != null) {
            approval.validate(result);
        }
        if (cache != null) {
            cache.validate(result);
        }
    }

    /**
     * When a request under this use case needs a human decision.
     *
     * @param mode          how approval is obtained
     * @param costThreshold estimated cost above which approval is required even in AUTOMATIC
     * @param waitTimeout   how long a MANUAL request waits before giving up
     * @param alwaysRequire approval on every request, regardless of cost
     */
    public record ApprovalSettings(
            ApprovalMode mode,
            BigDecimal costThreshold,
            Duration waitTimeout,
            boolean alwaysRequire) {

        public static final ApprovalSettings AUTOMATIC =
                new ApprovalSettings(ApprovalMode.AUTOMATIC, null, Duration.ofSeconds(30), false);

        public ApprovalSettings {
            mode = mode == null ? ApprovalMode.AUTOMATIC : mode;
            waitTimeout = waitTimeout == null ? Duration.ofSeconds(30) : waitTimeout;
        }

        void validate(ValidationResult result) {
            result.addIf(costThreshold != null && costThreshold.signum() < 0,
                            "spec.approval.costThreshold", "a cost threshold must not be negative")
                    .addIf(waitTimeout.isNegative(), "spec.approval.waitTimeout",
                            "a wait timeout must not be negative")
                    // A MANUAL request holds the caller's connection open. Beyond a
                    // couple of minutes the caller has almost certainly timed out
                    // first, and the reviewer is approving something nobody is
                    // waiting for — DEFERRED is the mode that actually works there.
                    .addIf(mode == ApprovalMode.MANUAL && waitTimeout.toMinutes() > 2,
                            "spec.approval.waitTimeout",
                            "a MANUAL wait beyond 2 minutes outlives the caller; use DEFERRED");
        }
    }

    /** How approval is obtained. Mirrors the runtime's approval modes exactly. */
    public enum ApprovalMode {

        /** No human, unless the cost threshold fires. */
        AUTOMATIC,

        /** A reviewer decides while the caller waits. */
        MANUAL,

        /** A reviewer decides; the caller is handed an id and resumes later. */
        DEFERRED
    }

    /**
     * Response caching for this use case.
     *
     * @param enabled                whether responses may be cached at all
     * @param ttl                    how long an entry stays valid
     * @param cacheStreamedResponses whether streamed responses are cached too
     */
    public record CacheSettings(boolean enabled, Duration ttl, boolean cacheStreamedResponses) {

        public static final CacheSettings DISABLED = new CacheSettings(false, Duration.ZERO, false);

        public CacheSettings {
            ttl = ttl == null ? Duration.ZERO : ttl;
        }

        void validate(ValidationResult result) {
            result.addIf(enabled && (ttl.isZero() || ttl.isNegative()), "spec.cache.ttl",
                    "an enabled cache needs a positive ttl");
        }
    }
}
