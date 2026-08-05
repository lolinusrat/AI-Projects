package com.enterprise.ai.runtime.common.testing;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.CallerIdentity;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ready-made objects for tests, shared across modules through this module's
 * test-jar.
 *
 * <p>Published rather than copied because a fixture duplicated into eight
 * modules drifts: each copy is adjusted for a local test, and eventually two
 * modules are testing against different ideas of what a valid request looks
 * like. One definition also means a change to a domain type breaks compilation
 * everywhere at once, which is the point.
 */
public final class RuntimeFixtures {

    public static final String APPLICATION = "retail-dashboard";
    public static final String USE_CASE = "customer-summary";
    public static final String ENVIRONMENT = "test";
    public static final String REGION = "australia";
    public static final String TENANT = "acme";

    private RuntimeFixtures() {
    }

    public static CallerIdentity caller() {
        return new CallerIdentity("0af7651916cd43dd8448eb211c80319c", "req-1", APPLICATION,
                USE_CASE, ENVIRONMENT, REGION, "user-1", TENANT, "session-1", Map.of());
    }

    public static ChatInvocation invocation() {
        return ChatInvocation.builder()
                .promptId("customer-summary")
                .variables(Map.of("customerId", "cust-42"))
                .modelProfile("enterprise-chat")
                .build();
    }

    public static PromptDefinition prompt() {
        return new PromptDefinition("customer-summary", "v3.1",
                "You are a careful assistant.", "Summarise customer {{customerId}}.",
                Set.of("customerId"), Map.of(), "enterprise-chat", false, 8000);
    }

    public static ModelProfile profile() {
        return new ModelProfile("enterprise-chat", 4096, 200_000, 0.2d, 1.0d, true, true, Set.of());
    }

    /** Policies with everything switched off, so a test enables only what it is about. */
    public static RuntimePolicies policies() {
        return new RuntimePolicies(profile(), RoutingPolicy.defaultFor("enterprise-chat"),
                BudgetPolicy.UNLIMITED, GuardrailPolicy.DISABLED, EvaluationPolicy.DISABLED,
                ApprovalPolicy.AUTOMATIC, RuntimePolicies.CachePolicy.DISABLED, "test-config-1");
    }

    public static RuntimePolicies policiesWith(GuardrailPolicy guardrail) {
        RuntimePolicies base = policies();
        return new RuntimePolicies(base.modelProfile(), base.routing(), base.budget(), guardrail,
                base.evaluation(), base.approval(), base.cache(), base.version());
    }

    public static RuntimePolicies policiesWith(BudgetPolicy budget) {
        RuntimePolicies base = policies();
        return new RuntimePolicies(base.modelProfile(), base.routing(), budget, base.guardrail(),
                base.evaluation(), base.approval(), base.cache(), base.version());
    }

    public static RuntimePolicies policiesWith(EvaluationPolicy evaluation) {
        RuntimePolicies base = policies();
        return new RuntimePolicies(base.modelProfile(), base.routing(), base.budget(),
                base.guardrail(), evaluation, base.approval(), base.cache(), base.version());
    }

    public static RuntimePolicies policiesWith(ApprovalPolicy approval) {
        RuntimePolicies base = policies();
        return new RuntimePolicies(base.modelProfile(), base.routing(), base.budget(),
                base.guardrail(), base.evaluation(), approval, base.cache(), base.version());
    }

    public static RuntimePolicies policiesWith(RoutingPolicy routing) {
        RuntimePolicies base = policies();
        return new RuntimePolicies(base.modelProfile(), routing, base.budget(), base.guardrail(),
                base.evaluation(), base.approval(), base.cache(), base.version());
    }

    public static RuntimePolicies policiesWithCache(Duration ttl) {
        RuntimePolicies base = policies();
        return new RuntimePolicies(base.modelProfile(), base.routing(), base.budget(),
                base.guardrail(), base.evaluation(), base.approval(),
                new RuntimePolicies.CachePolicy(true, ttl, false), base.version());
    }

    public static ComposedPrompt composedPrompt() {
        return new ComposedPrompt("You are a careful assistant.",
                List.of(Message.user("Summarise customer cust-42.")));
    }

    /** A context that has already been through prompt resolution, policy resolution and composition. */
    public static ExecutionContext preparedContext() {
        return preparedContext(invocation(), policies(), false);
    }

    public static ExecutionContext preparedContext(ChatInvocation invocation,
                                                   RuntimePolicies policies, boolean streaming) {
        ExecutionContext context =
                new ExecutionContext(caller(), invocation, streaming, Clock.systemUTC());
        context.prompt(prompt());
        context.policies(policies);
        context.composedPrompt(composedPrompt());
        return context;
    }

    /** A context before any stage has run, for testing the stages themselves. */
    public static ExecutionContext freshContext() {
        return new ExecutionContext(caller(), invocation(), false, Clock.systemUTC());
    }
}
