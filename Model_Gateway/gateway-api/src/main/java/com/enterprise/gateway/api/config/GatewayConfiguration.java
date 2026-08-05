package com.enterprise.gateway.api.config;

import com.enterprise.gateway.api.catalog.CatalogProperties;
import com.enterprise.gateway.api.catalog.CatalogRefresher;
import com.enterprise.gateway.api.catalog.CatalogSource;
import com.enterprise.gateway.api.catalog.ConfigCatalogSource;
import com.enterprise.gateway.api.ledger.R2dbcUsageLedger;
import com.enterprise.gateway.api.ledger.UsageLedger;
import com.enterprise.gateway.api.service.AdmissionController;
import com.enterprise.gateway.api.service.ModelGatewayService;
import com.enterprise.gateway.auth.ApiKeyCredentialProvider;
import com.enterprise.gateway.auth.AwsIamCredentialProvider;
import com.enterprise.gateway.auth.AzureIdentityCredentialProvider;
import com.enterprise.gateway.auth.CredentialProvider;
import com.enterprise.gateway.auth.NoCredentialProvider;
import com.enterprise.gateway.auth.OAuth2CredentialProvider;
import com.enterprise.gateway.auth.SecretResolver;
import com.enterprise.gateway.auth.SecretStore;
import com.enterprise.gateway.auth.VendorCredentialStore;
import com.enterprise.gateway.capabilities.CapabilityResolver;
import com.enterprise.gateway.health.ProviderHealthMonitor;
import com.enterprise.gateway.observability.GatewayMetrics;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.provider.anthropic.AnthropicProvider;
import com.enterprise.gateway.provider.azureopenai.AzureOpenAIProvider;
import com.enterprise.gateway.provider.bedrock.BedrockClients;
import com.enterprise.gateway.provider.bedrock.BedrockProvider;
import com.enterprise.gateway.provider.gemini.GeminiProvider;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.ollama.OllamaProvider;
import com.enterprise.gateway.provider.openai.OpenAIProvider;
import com.enterprise.gateway.provider.spi.ModelProvider;
import com.enterprise.gateway.provider.vllm.VLLMProvider;
import com.enterprise.gateway.ratelimit.ConcurrencyLimiter;
import com.enterprise.gateway.ratelimit.InMemoryTokenBucketLimiter;
import com.enterprise.gateway.ratelimit.RateLimitManager;
import com.enterprise.gateway.ratelimit.RateLimiter;
import com.enterprise.gateway.ratelimit.RedisTokenBucketLimiter;
import com.enterprise.gateway.routing.ModelCatalog;
import com.enterprise.gateway.routing.ModelFailoverService;
import com.enterprise.gateway.routing.ModelResolver;
import com.enterprise.gateway.routing.ProviderRouter;
import com.enterprise.gateway.token.CostCalculator;
import com.enterprise.gateway.token.PriceCatalog;
import com.enterprise.gateway.token.TokenEstimator;
import com.enterprise.gateway.token.TokenMeter;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.lang.Nullable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Wires the gateway.
 *
 * <p>Constructor injection throughout, with every collaborator declared as a
 * bean here rather than annotated in its own module. The modules below
 * {@code gateway-api} carry no Spring stereotypes at all, which is what keeps
 * them usable — and unit-testable — without a container, and keeps the wiring
 * of the whole system readable in one file.
 *
 * <p>Adapters are registered unconditionally. Having a bean for a provider is
 * not the same as using it: an adapter with no deployment in the catalog is
 * inert, so onboarding a provider stays a catalog change.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({GatewayProperties.class, CatalogProperties.class})
@EnableScheduling
public class GatewayConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GatewayConfiguration.class);

    // ------------------------------------------------------------------ auth

    @Bean
    @ConditionalOnMissingBean(SecretResolver.class)
    public SecretResolver environmentSecretResolver() {
        return new SecretResolver.EnvironmentSecretResolver();
    }

    @Bean
    public SecretStore secretStore(List<SecretResolver> resolvers) {
        return new SecretStore(resolvers);
    }

    @Bean
    public CredentialProvider apiKeyCredentialProvider(SecretStore secretStore) {
        return new ApiKeyCredentialProvider(secretStore);
    }

    @Bean
    public CredentialProvider noCredentialProvider() {
        return new NoCredentialProvider();
    }

    @Bean
    public CredentialProvider oauth2CredentialProvider(WebClient.Builder builder, SecretStore secretStore) {
        return new OAuth2CredentialProvider(builder, secretStore);
    }

    /**
     * AWS identity for Bedrock.
     *
     * <p>Constructed unconditionally because the SDK's default credential chain
     * resolves lazily — building this touches no metadata endpoint and fails
     * nowhere. A deployment that never routes to Bedrock simply never asks it
     * for anything.
     */
    @Bean
    public CredentialProvider awsIamCredentialProvider() {
        return new AwsIamCredentialProvider();
    }

    /**
     * Entra ID for Azure OpenAI.
     *
     * <p>Behind a flag, unlike the AWS one: {@code DefaultAzureCredential} probes
     * several sources when first used, and on a host with none configured that
     * costs a multi-second timeout on the first request that needs it. Opt-in
     * keeps that off the path of deployments that do not use Azure.
     */
    @Bean
    @ConditionalOnProperty(name = "gateway.credentials.azure-identity.enabled", havingValue = "true")
    public CredentialProvider azureIdentityCredentialProvider() {
        return new AzureIdentityCredentialProvider();
    }

    @Bean
    public VendorCredentialStore vendorCredentialStore(List<CredentialProvider> providers) {
        log.info("credential types available: {}",
                providers.stream().map(CredentialProvider::type).sorted().toList());
        return new VendorCredentialStore(providers);
    }

    // -------------------------------------------------------------- adapters

    @Bean
    public ProviderWebClients providerWebClients(WebClient.Builder builder,
                                                 @Nullable SslBundles sslBundles) {
        return new ProviderWebClients(builder, sslBundles);
    }

    @Bean
    public BedrockClients bedrockClients() {
        return new BedrockClients();
    }

    @Bean
    public ModelProvider openAIProvider(ProviderWebClients clients, ObjectMapper mapper) {
        return new OpenAIProvider(clients, mapper);
    }

    @Bean
    public ModelProvider anthropicProvider(ProviderWebClients clients, ObjectMapper mapper) {
        return new AnthropicProvider(clients, mapper);
    }

    @Bean
    public ModelProvider geminiProvider(ProviderWebClients clients, ObjectMapper mapper) {
        return new GeminiProvider(clients, mapper);
    }

    @Bean
    public ModelProvider azureOpenAIProvider(ProviderWebClients clients, ObjectMapper mapper) {
        return new AzureOpenAIProvider(clients, mapper);
    }

    @Bean
    public ModelProvider vllmProvider(ProviderWebClients clients, ObjectMapper mapper) {
        return new VLLMProvider(clients, mapper);
    }

    @Bean
    public ModelProvider ollamaProvider(ProviderWebClients clients, ObjectMapper mapper) {
        return new OllamaProvider(clients, mapper);
    }

    @Bean
    public ModelProvider bedrockProvider(BedrockClients clients, ObjectMapper mapper) {
        return new BedrockProvider(clients, mapper);
    }

    @Bean
    public ProviderRegistry providerRegistry(List<ModelProvider> adapters) {
        return new ProviderRegistry(adapters);
    }

    // --------------------------------------------------------------- catalog

    @Bean
    @ConditionalOnMissingBean(CatalogSource.class)
    public CatalogSource catalogSource(CatalogProperties properties) {
        return new ConfigCatalogSource(properties);
    }

    @Bean
    public ModelCatalog modelCatalog() {
        return new ModelCatalog();
    }

    @Bean
    public PriceCatalog priceCatalog() {
        return new PriceCatalog();
    }

    @Bean
    public CatalogRefresher catalogRefresher(CatalogSource source, ProviderRegistry registry,
                                             ModelCatalog modelCatalog, PriceCatalog priceCatalog) {
        return new CatalogRefresher(source, registry, modelCatalog, priceCatalog);
    }

    // ---------------------------------------------------- accounting, health

    @Bean
    public CapabilityResolver capabilityResolver() {
        return new CapabilityResolver();
    }

    @Bean
    public TokenEstimator tokenEstimator() {
        return new TokenEstimator();
    }

    @Bean
    public TokenMeter tokenMeter(TokenEstimator estimator) {
        return new TokenMeter(estimator);
    }

    @Bean
    public CostCalculator costCalculator(PriceCatalog catalog) {
        return new CostCalculator(catalog);
    }

    @Bean
    public ProviderHealthMonitor providerHealthMonitor() {
        return new ProviderHealthMonitor();
    }

    @Bean
    public GatewayMetrics gatewayMetrics(MeterRegistry registry) {
        return new GatewayMetrics(registry);
    }

    // --------------------------------------------------------------- routing

    @Bean
    public ModelResolver modelResolver(ModelCatalog catalog, ProviderRegistry registry,
                                       CapabilityResolver capabilityResolver) {
        return new ModelResolver(catalog, registry, capabilityResolver);
    }

    @Bean
    public ProviderRouter providerRouter(ProviderHealthMonitor monitor, CostCalculator costCalculator) {
        return new ProviderRouter(monitor, costCalculator);
    }

    @Bean
    public ModelFailoverService modelFailoverService(ProviderHealthMonitor monitor) {
        return new ModelFailoverService(monitor);
    }

    // ----------------------------------------------------------- rate limits

    /**
     * The distributed limiter, active whenever Redis is configured.
     *
     * <p>This is the correct one in production: the budget being protected
     * belongs to a vendor account shared by every replica.
     */
    @Bean
    @ConditionalOnProperty(name = "spring.data.redis.host")
    public RateLimiter redisRateLimiter(ReactiveStringRedisTemplate redis) {
        log.info("rate limiting is distributed through Redis");
        return new RedisTokenBucketLimiter(redis);
    }

    /**
     * The fallback when Redis is not configured.
     *
     * <p>Warned loudly, because with <em>n</em> replicas the effective ceiling is
     * <em>n</em> times the configured one — which is exactly the failure the
     * distributed limiter exists to prevent, and is invisible until a vendor
     * starts returning 429s.
     */
    @Bean
    @ConditionalOnMissingBean(RateLimiter.class)
    public RateLimiter inMemoryRateLimiter() {
        log.warn("no Redis configured: rate limits are per-instance only. With multiple replicas "
                + "the effective limit is multiplied by the replica count. Do not run this way in production.");
        return new InMemoryTokenBucketLimiter();
    }

    @Bean
    public ConcurrencyLimiter concurrencyLimiter() {
        return new ConcurrencyLimiter();
    }

    @Bean
    public RateLimitManager rateLimitManager(RateLimiter limiter, ConcurrencyLimiter concurrencyLimiter) {
        return new RateLimitManager(limiter, concurrencyLimiter);
    }

    // ---------------------------------------------------------------- ledger

    @Bean
    @ConditionalOnProperty(name = "spring.r2dbc.url")
    public UsageLedger r2dbcUsageLedger(DatabaseClient client, GatewayProperties properties) {
        if (!properties.ledgerEnabled()) {
            log.warn("a database is configured but gateway.ledger-enabled is false: no usage will be recorded");
            return new UsageLedger.NoOp();
        }
        log.info("usage ledger writing to the configured database");
        return new R2dbcUsageLedger(client);
    }

    @Bean
    @ConditionalOnMissingBean(UsageLedger.class)
    public UsageLedger noOpUsageLedger() {
        log.warn("no database configured: per-request usage will not be recorded. "
                + "Chargeback and audit will have no source of record.");
        return new UsageLedger.NoOp();
    }

    // --------------------------------------------------------------- service

    @Bean
    public AdmissionController admissionController(CapabilityResolver capabilityResolver,
                                                   TokenEstimator tokenEstimator,
                                                   GatewayProperties properties) {
        return new AdmissionController(capabilityResolver, tokenEstimator, properties);
    }

    @Bean
    public com.enterprise.gateway.api.service.ProviderHealthProbe providerHealthProbe(
            ProviderRegistry registry, ProviderHealthMonitor monitor, GatewayProperties properties) {
        return new com.enterprise.gateway.api.service.ProviderHealthProbe(registry, monitor, properties);
    }

    @Bean
    public ModelGatewayService modelGatewayService(ModelResolver modelResolver,
                                                   ProviderRouter router,
                                                   ModelFailoverService failover,
                                                   AdmissionController admission,
                                                   VendorCredentialStore credentialStore,
                                                   RateLimitManager rateLimits,
                                                   TokenMeter tokenMeter,
                                                   CostCalculator costCalculator,
                                                   GatewayMetrics metrics,
                                                   UsageLedger ledger,
                                                   GatewayProperties properties) {
        return new ModelGatewayService(modelResolver, router, failover, admission, credentialStore,
                rateLimits, tokenMeter, costCalculator, metrics, ledger, properties);
    }
}
