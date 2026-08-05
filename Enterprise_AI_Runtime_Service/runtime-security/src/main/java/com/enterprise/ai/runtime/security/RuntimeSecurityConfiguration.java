package com.enterprise.ai.runtime.security;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * The service's security filter chain.
 *
 * <h2>What is deliberately open</h2>
 *
 * <p>{@code /v1/health} and {@code /v1/ready} are unauthenticated. Kubernetes
 * probes cannot carry a credential, and a readiness probe that fails on a 401
 * takes the whole deployment down in a way that looks exactly like the
 * application being broken. Neither endpoint reveals anything beyond up/down and
 * whether configuration has been published.
 *
 * <p>{@code /v1/metrics} is <em>not</em> open. A scrape endpoint exposes per
 * application and per use case spend, which is commercially sensitive inside a
 * large organisation, and Prometheus can present a credential.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebFluxSecurity
@EnableConfigurationProperties(RuntimeSecurityProperties.class)
public class RuntimeSecurityConfiguration {

    private static final Logger log = LoggerFactory.getLogger(RuntimeSecurityConfiguration.class);

    private static final String[] PUBLIC_PATHS = {"/v1/health", "/v1/ready", "/actuator/health/**"};

    @Bean
    @ConditionalOnMissingBean
    public CallerIdentityResolver callerIdentityResolver() {
        return new CallerIdentityResolver();
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
                                                         RuntimeSecurityProperties properties) {
        http
                // No browser is ever a client of this service: it is called by
                // server-side applications with a bearer credential. CSRF protects
                // against a browser being tricked into sending ambient cookies,
                // and there are no cookies here to send.
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(exchanges -> {
                    exchanges.pathMatchers(PUBLIC_PATHS).permitAll();
                    if (properties.getMode() == RuntimeSecurityProperties.Mode.NONE) {
                        exchanges.anyExchange().permitAll();
                    } else {
                        exchanges.anyExchange().authenticated();
                    }
                });

        switch (properties.getMode()) {
            case NONE -> log.warn("runtime.security.mode is NONE: this service accepts unauthenticated "
                    + "requests and must sit behind something that establishes identity");
            case API_KEY -> http.addFilterAt(apiKeyFilter(properties),
                    org.springframework.security.config.web.server.SecurityWebFiltersOrder.AUTHENTICATION);
            case OAUTH2 -> http.oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        }

        return http.build();
    }

    private AuthenticationWebFilter apiKeyFilter(RuntimeSecurityProperties properties) {
        Map<String, RuntimeSecurityProperties.ApiKey> byDigest = new LinkedHashMap<>();
        for (RuntimeSecurityProperties.ApiKey key : properties.getApiKeys()) {
            if (key.digest() == null || key.digest().isBlank()) {
                throw new IllegalStateException(
                        "API key '" + key.id() + "' has no digest configured. Configuration holds the "
                                + "SHA-256 hex of a key, never the key itself.");
            }
            byDigest.put(key.digest().toLowerCase(java.util.Locale.ROOT), key);
        }
        if (byDigest.isEmpty()) {
            throw new IllegalStateException(
                    "runtime.security.mode is API_KEY but no keys are configured; the service would "
                            + "reject every request");
        }

        ReactiveAuthenticationManager manager = new ApiKeyAuthenticationManager(byDigest);
        AuthenticationWebFilter filter = new AuthenticationWebFilter(manager);
        filter.setServerAuthenticationConverter(apiKeyConverter());
        return filter;
    }

    /**
     * Reads a key from {@code Authorization: Bearer} or {@code X-API-Key}.
     *
     * <p>Both, because the SDK's API-key credential provider sends a bearer header
     * while proxies and curl-based tooling in most organisations send
     * {@code X-API-Key}. Accepting one and silently ignoring the other produces a
     * 401 that nobody can explain from either side.
     */
    private ServerAuthenticationConverter apiKeyConverter() {
        return (ServerWebExchange exchange) -> {
            HttpHeaders headers = exchange.getRequest().getHeaders();
            String key = headers.getFirst(PlatformHeaders.API_KEY);
            if (key == null) {
                String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
                if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
                    key = authorization.substring(7).trim();
                }
            }
            if (key == null || key.isBlank()) {
                return Mono.empty();
            }
            Authentication unauthenticated =
                    new UsernamePasswordAuthenticationToken("api-key", key);
            return Mono.just(unauthenticated);
        };
    }
}
