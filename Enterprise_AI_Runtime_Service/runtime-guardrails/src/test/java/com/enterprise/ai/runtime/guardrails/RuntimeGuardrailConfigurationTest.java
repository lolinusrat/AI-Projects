package com.enterprise.ai.runtime.guardrails;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import com.enterprise.ai.runtime.guardrails.local.HeuristicGuardrailExecutor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.reactive.function.client.WebClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * Pins how the guardrail executor is selected.
 *
 * <p>This exists because of a bug that was easy to make and hard to see. The
 * executor was originally chosen with {@code @ConditionalOnProperty}, which
 * treats a property set to the empty string as <em>present</em>. A container with
 * {@code GUARDRAIL_SERVICE_URL} unset resolves {@code ${GUARDRAIL_SERVICE_URL:}}
 * to exactly that, so the remote executor was wired against an empty base URL,
 * every guardrail call failed, and the fail-closed policy correctly blocked
 * 100% of traffic. Everything behaved exactly as designed and the service
 * refused every request.
 */
class RuntimeGuardrailConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(WebClientAutoConfiguration.class))
            .withUserConfiguration(RuntimeGuardrailConfiguration.class);

    @Test
    @DisplayName("no URL configured falls back to the development heuristic")
    void usesHeuristicWhenNoUrlConfigured() {
        runner.run(context -> assertThat(context.getBean(GuardrailExecutor.class))
                .isInstanceOf(HeuristicGuardrailExecutor.class));
    }

    @Test
    @DisplayName("an empty URL is treated as absent, not as a configured endpoint")
    void treatsEmptyUrlAsAbsent() {
        runner.withPropertyValues("runtime.guardrails.url=")
                .run(context -> assertThat(context.getBean(GuardrailExecutor.class))
                        .isInstanceOf(HeuristicGuardrailExecutor.class));
    }

    @Test
    @DisplayName("a blank URL is treated as absent too")
    void treatsBlankUrlAsAbsent() {
        runner.withPropertyValues("runtime.guardrails.url=   ")
                .run(context -> assertThat(context.getBean(GuardrailExecutor.class))
                        .isInstanceOf(HeuristicGuardrailExecutor.class));
    }

    @Test
    @DisplayName("a real URL selects the remote executor")
    void usesRemoteWhenUrlConfigured() {
        runner.withPropertyValues("runtime.guardrails.url=http://guardrails.internal:8080")
                .run(context -> assertThat(context.getBean(GuardrailExecutor.class))
                        .isInstanceOf(RemoteGuardrailExecutor.class));
    }

    @Test
    @DisplayName("a deployment can replace the executor entirely with one bean")
    void backsOffForAUserSuppliedBean() {
        runner.withBean(GuardrailExecutor.class, () -> new HeuristicGuardrailExecutor())
                .withPropertyValues("runtime.guardrails.url=http://guardrails.internal:8080")
                .run(context -> assertThat(context).hasSingleBean(GuardrailExecutor.class));
    }
}
