package com.enterprise.ai.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.api.EnterpriseAIClient;
import com.enterprise.ai.auth.CredentialProvider;
import com.enterprise.ai.client.RuntimeServiceClient;
import com.enterprise.ai.client.StreamingClient;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.observability.AIMetrics;
import com.enterprise.ai.resilience.RetryPolicy;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class EnterpriseAIAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(EnterpriseAIAutoConfiguration.class));

    @Test
    @DisplayName("adding the starter and two properties is the whole integration")
    void wiresEverythingFromMinimalConfiguration() {
        runner.withPropertyValues(
                        "enterprise-ai.application.id=retail-customer-service",
                        "enterprise-ai.runtime-service.url=http://localhost:8081")
                .run(context -> {
                    assertThat(context).hasSingleBean(EnterpriseAIClient.class);
                    assertThat(context).hasSingleBean(RuntimeServiceClient.class);
                    assertThat(context).hasSingleBean(StreamingClient.class);
                    assertThat(context).hasSingleBean(RetryPolicy.class);
                    assertThat(context).hasSingleBean(SDKConfiguration.class);

                    SDKConfiguration configuration = context.getBean(SDKConfiguration.class);
                    assertThat(configuration.applicationId()).isEqualTo("retail-customer-service");
                    assertThat(configuration.modelProfile()).isEqualTo("enterprise-chat");
                    assertThat(configuration.maxAttempts()).isEqualTo(3);
                });
    }

    @Test
    @DisplayName("binds resilience and platform identity from properties")
    void bindsProperties() {
        runner.withPropertyValues(
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime",
                        "enterprise-ai.runtime-service.request-timeout=90s",
                        "enterprise-ai.use-case=fraud-review",
                        "enterprise-ai.environment=production",
                        "enterprise-ai.region=australia",
                        "enterprise-ai.model-profile=cheap-batch",
                        "enterprise-ai.resilience.max-attempts=5",
                        "enterprise-ai.resilience.circuit-breaker.failure-rate-threshold=25",
                        "enterprise-ai.tags.business-unit=retail")
                .run(context -> {
                    SDKConfiguration configuration = context.getBean(SDKConfiguration.class);
                    assertThat(configuration.useCase()).isEqualTo("fraud-review");
                    assertThat(configuration.environment()).isEqualTo("production");
                    assertThat(configuration.region()).isEqualTo("australia");
                    assertThat(configuration.modelProfile()).isEqualTo("cheap-batch");
                    assertThat(configuration.requestTimeout()).isEqualTo(Duration.ofSeconds(90));
                    assertThat(configuration.maxAttempts()).isEqualTo(5);
                    assertThat(configuration.failureRateThreshold()).isEqualTo(25.0f);
                    assertThat(configuration.defaultTags()).containsEntry("business-unit", "retail");
                });
    }

    @Test
    @DisplayName("an api-key configuration produces the corresponding auth header")
    void configuresApiKeyCredentials() {
        runner.withPropertyValues(
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime",
                        "enterprise-ai.auth.type=api-key",
                        "enterprise-ai.auth.api-key=secret-value")
                .run(context -> assertThat(context.getBean(CredentialProvider.class).headers())
                        .containsEntry("Authorization", "Bearer secret-value"));
    }

    @Test
    @DisplayName("fails fast when api-key auth is selected without a key")
    void failsFastOnMissingApiKey() {
        runner.withPropertyValues(
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime",
                        "enterprise-ai.auth.type=api-key")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    @DisplayName("fails fast when the runtime service url is missing")
    void failsFastOnMissingRuntimeUrl() {
        // Better to refuse to start than to discover at 3am that every AI call
        // has been going nowhere.
        runner.withPropertyValues("enterprise-ai.application.id=app")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    @DisplayName("instrumentation is registered when a meter registry is present")
    void registersMetricsWithRegistry() {
        runner.withUserConfiguration(MeterRegistryConfiguration.class)
                .withPropertyValues(
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime")
                .run(context -> assertThat(context).hasSingleBean(AIMetrics.class));
    }

    @Test
    @DisplayName("observability can be switched off without removing the dependency")
    void observabilityCanBeDisabled() {
        runner.withUserConfiguration(MeterRegistryConfiguration.class)
                .withPropertyValues(
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime",
                        "enterprise-ai.observability.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(AIMetrics.class));
    }

    @Test
    @DisplayName("the whole SDK can be disabled with one property")
    void sdkCanBeDisabled() {
        runner.withPropertyValues(
                        "enterprise-ai.enabled=false",
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime")
                .run(context -> assertThat(context).doesNotHaveBean(EnterpriseAIClient.class));
    }

    @Test
    @DisplayName("an application-supplied bean replaces the default rather than conflicting")
    void backsOffForUserBeans() {
        runner.withUserConfiguration(CustomCredentialsConfiguration.class)
                .withPropertyValues(
                        "enterprise-ai.application.id=app",
                        "enterprise-ai.runtime-service.url=http://runtime",
                        "enterprise-ai.auth.type=api-key",
                        "enterprise-ai.auth.api-key=ignored")
                .run(context -> assertThat(context.getBean(CredentialProvider.class).headers())
                        .containsEntry("X-Custom-Auth", "from-application"));
    }

    @Configuration(proxyBeanMethods = false)
    static class MeterRegistryConfiguration {

        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomCredentialsConfiguration {

        @Bean
        CredentialProvider credentialProvider() {
            return () -> java.util.Map.of("X-Custom-Auth", "from-application");
        }
    }
}
