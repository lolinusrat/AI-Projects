package com.enterprise.ai.autoconfigure;

import com.enterprise.ai.api.EnterpriseAIClient;
import com.enterprise.ai.auth.ApiKeyCredentialProvider;
import com.enterprise.ai.auth.AuthenticationInterceptor;
import com.enterprise.ai.auth.CredentialProvider;
import com.enterprise.ai.client.DefaultEnterpriseAIClient;
import com.enterprise.ai.client.RuntimeServiceClient;
import com.enterprise.ai.client.StreamingClient;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.observability.AIMetrics;
import com.enterprise.ai.resilience.RetryPolicy;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.enterprise.ai.tracing.TracingInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.http.HttpClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * Auto-configuration for the Enterprise AI SDK.
 *
 * <p>Adding the starter is the whole integration: this class assembles the
 * client, its transport, credentials, resilience and instrumentation from
 * {@code enterprise-ai.*} properties. Every bean is
 * {@link ConditionalOnMissingBean}, so a deployment that needs different
 * behaviour replaces one bean rather than abandoning the starter.
 */
@AutoConfiguration(after = JacksonAutoConfiguration.class)
@ConditionalOnClass(EnterpriseAIClient.class)
@ConditionalOnProperty(prefix = "enterprise-ai", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(EnterpriseAIProperties.class)
public class EnterpriseAIAutoConfiguration {

    /** Bean name of the client used for blocking calls. */
    public static final String REST_CLIENT_BEAN = "enterpriseAIRestClient";

    /** Bean name of the client used for streamed calls. */
    public static final String STREAMING_REST_CLIENT_BEAN = "enterpriseAIStreamingRestClient";

    @Bean
    @ConditionalOnMissingBean
    public SDKConfiguration enterpriseAISDKConfiguration(EnterpriseAIProperties properties) {
        EnterpriseAIProperties.RuntimeService runtime = properties.getRuntimeService();
        EnterpriseAIProperties.Resilience resilience = properties.getResilience();

        return SDKConfiguration.builder()
                .runtimeServiceUrl(runtime.getUrl())
                .applicationId(properties.getApplication().getId())
                .useCase(properties.getUseCase())
                .environment(properties.getEnvironment())
                .region(properties.getRegion())
                .modelProfile(properties.getModelProfile())
                .connectTimeout(runtime.getConnectTimeout())
                .requestTimeout(runtime.getRequestTimeout())
                .maxAttempts(resilience.getMaxAttempts())
                .initialBackoff(resilience.getInitialBackoff())
                .backoffMultiplier(resilience.getBackoffMultiplier())
                .circuitBreakerEnabled(resilience.getCircuitBreaker().isEnabled())
                .failureRateThreshold(resilience.getCircuitBreaker().getFailureRateThreshold())
                .circuitBreakerWaitDuration(resilience.getCircuitBreaker().getWaitDuration())
                .ragEnabledByDefault(properties.getRag().isEnabled())
                .evaluationEnabled(properties.getEvaluation().isEnabled())
                .observabilityEnabled(properties.getObservability().isEnabled())
                .defaultTags(properties.getTags())
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper enterpriseAIObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorMapper enterpriseAIErrorMapper(ObjectMapper objectMapper) {
        return new ErrorMapper(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public StructuredOutputBinder enterpriseAIStructuredOutputBinder(ObjectMapper objectMapper) {
        return new StructuredOutputBinder(objectMapper);
    }

    /**
     * Credentials for the runtime service.
     *
     * <p>Only the static schemes are handled here; OAuth2 lives in
     * {@link OAuth2CredentialsConfiguration} so this class does not require Spring
     * Security to be on the classpath.
     */
    @Bean
    @ConditionalOnMissingBean(CredentialProvider.class)
    public CredentialProvider enterpriseAICredentialProvider(EnterpriseAIProperties properties) {
        EnterpriseAIProperties.Auth auth = properties.getAuth();
        if (auth.getType() == EnterpriseAIProperties.Auth.Type.API_KEY) {
            if (!StringUtils.hasText(auth.getApiKey())) {
                throw new IllegalStateException(
                        "enterprise-ai.auth.type is api-key but enterprise-ai.auth.api-key is not set");
            }
            return new ApiKeyCredentialProvider(auth.getHeaderName(), auth.getHeaderPrefix() + auth.getApiKey());
        }
        // NONE covers local development and deployments that authenticate purely
        // with mTLS, where the client certificate is the credential.
        return CredentialProvider.none();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthenticationInterceptor enterpriseAIAuthenticationInterceptor(CredentialProvider credentialProvider) {
        return new AuthenticationInterceptor(credentialProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public TracingInterceptor enterpriseAITracingInterceptor() {
        return new TracingInterceptor();
    }

    /**
     * HTTP client for blocking calls, with a read timeout applied.
     */
    @Bean(REST_CLIENT_BEAN)
    @ConditionalOnMissingBean(name = REST_CLIENT_BEAN)
    public RestClient enterpriseAIRestClient(EnterpriseAIProperties properties,
                                             AuthenticationInterceptor authenticationInterceptor,
                                             TracingInterceptor tracingInterceptor,
                                             ObjectProvider<SslBundles> sslBundles) {
        JdkClientHttpRequestFactory factory =
                new JdkClientHttpRequestFactory(httpClient(properties, sslBundles));
        factory.setReadTimeout(properties.getRuntimeService().getRequestTimeout());
        return buildRestClient(properties, factory, authenticationInterceptor, tracingInterceptor);
    }

    /**
     * HTTP client for streamed calls.
     *
     * <p>Deliberately has <em>no</em> read timeout. A stream is long-lived by
     * definition and may legitimately pause between tokens while the model
     * thinks; a read timeout here would sever healthy streams mid-answer. The
     * subscriber controls the lifetime by cancelling instead.
     */
    @Bean(STREAMING_REST_CLIENT_BEAN)
    @ConditionalOnMissingBean(name = STREAMING_REST_CLIENT_BEAN)
    public RestClient enterpriseAIStreamingRestClient(EnterpriseAIProperties properties,
                                                      AuthenticationInterceptor authenticationInterceptor,
                                                      TracingInterceptor tracingInterceptor,
                                                      ObjectProvider<SslBundles> sslBundles) {
        return buildRestClient(properties,
                new JdkClientHttpRequestFactory(httpClient(properties, sslBundles)),
                authenticationInterceptor, tracingInterceptor);
    }

    @Bean
    @ConditionalOnMissingBean
    public RetryPolicy enterpriseAIRetryPolicy(SDKConfiguration configuration) {
        return new RetryPolicy(configuration);
    }

    @Bean
    @ConditionalOnMissingBean
    public RuntimeServiceClient enterpriseAIRuntimeServiceClient(
            @org.springframework.beans.factory.annotation.Qualifier(REST_CLIENT_BEAN) RestClient restClient,
            ObjectMapper objectMapper, ErrorMapper errorMapper,
            StructuredOutputBinder binder, SDKConfiguration configuration) {
        return new RuntimeServiceClient(restClient, objectMapper, errorMapper, binder, configuration);
    }

    @Bean
    @ConditionalOnMissingBean
    public StreamingClient enterpriseAIStreamingClient(
            @org.springframework.beans.factory.annotation.Qualifier(STREAMING_REST_CLIENT_BEAN) RestClient restClient,
            ObjectMapper objectMapper, ErrorMapper errorMapper,
            StructuredOutputBinder binder, SDKConfiguration configuration) {
        return new StreamingClient(restClient, objectMapper, errorMapper, binder, configuration);
    }

    @Bean
    @ConditionalOnMissingBean
    public EnterpriseAIClient enterpriseAIClient(RuntimeServiceClient runtimeServiceClient,
                                                 StreamingClient streamingClient,
                                                 RetryPolicy retryPolicy,
                                                 SDKConfiguration configuration,
                                                 ObjectProvider<AIMetrics> metrics) {
        return new DefaultEnterpriseAIClient(runtimeServiceClient, streamingClient, retryPolicy,
                configuration, metrics.getIfAvailable());
    }

    private HttpClient httpClient(EnterpriseAIProperties properties, ObjectProvider<SslBundles> sslBundles) {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(properties.getRuntimeService().getConnectTimeout());

        String bundleName = properties.getRuntimeService().getSslBundle();
        if (StringUtils.hasText(bundleName)) {
            SslBundles bundles = sslBundles.getIfAvailable();
            if (bundles == null) {
                throw new IllegalStateException("enterprise-ai.runtime-service.ssl-bundle is set to '" + bundleName
                        + "' but no SslBundles bean is available");
            }
            // A bundle whose keystore carries a client certificate is what makes
            // this connection mutually authenticated.
            builder.sslContext(bundles.getBundle(bundleName).createSslContext());
        }
        return builder.build();
    }

    private RestClient buildRestClient(EnterpriseAIProperties properties, JdkClientHttpRequestFactory factory,
                                       AuthenticationInterceptor authenticationInterceptor,
                                       TracingInterceptor tracingInterceptor) {
        String baseUrl = properties.getRuntimeService().getUrl();
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalStateException("enterprise-ai.runtime-service.url must be configured");
        }
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor(tracingInterceptor)
                .requestInterceptor(authenticationInterceptor)
                .build();
    }

    /**
     * Micrometer instrumentation, registered only when a registry exists and
     * observability has not been switched off.
     *
     * <p>The registry is looked up through an {@link ObjectProvider} rather than
     * matched with {@code @ConditionalOnBean}: metrics auto-configuration may be
     * processed after this one, and a condition evaluated too early would
     * silently leave the platform uninstrumented.
     */
    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(MeterRegistry.class)
    @ConditionalOnProperty(prefix = "enterprise-ai.observability", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public static class MetricsConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public AIMetrics enterpriseAIMetrics(ObjectProvider<MeterRegistry> meterRegistry) {
            MeterRegistry registry = meterRegistry.getIfAvailable();
            return registry == null ? null : new AIMetrics(registry);
        }
    }
}
