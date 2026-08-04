package com.enterprise.ai.autoconfigure;

import com.enterprise.ai.auth.CachingTokenCredentialProvider;
import com.enterprise.ai.auth.CredentialProvider;
import java.time.Instant;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.util.StringUtils;

/**
 * Machine-to-machine authentication to the Runtime Service via OAuth2.
 *
 * <p>Kept in its own auto-configuration so Spring Security stays optional: an
 * application using a static key never pulls in the OAuth2 client libraries, and
 * one using OAuth2 gets token acquisition and refresh without writing any of it.
 *
 * <p>Activated by setting {@code enterprise-ai.auth.type=oauth2} and pointing
 * {@code enterprise-ai.auth.client-registration-id} at a registration under
 * {@code spring.security.oauth2.client.registration.*}.
 */
@AutoConfiguration(before = EnterpriseAIAutoConfiguration.class)
@ConditionalOnClass(OAuth2AuthorizedClientManager.class)
@ConditionalOnProperty(prefix = "enterprise-ai.auth", name = "type", havingValue = "oauth2")
@EnableConfigurationProperties(EnterpriseAIProperties.class)
public class OAuth2CredentialsConfiguration {

    /**
     * Wraps the authorized client manager in a caching credential provider.
     *
     * <p>The manager already handles refresh, but is consulted on every call;
     * the cache keeps that lookup off the hot path and collapses concurrent
     * refreshes into one.
     */
    @Bean
    @ConditionalOnMissingBean(CredentialProvider.class)
    public CredentialProvider enterpriseAIOAuth2CredentialProvider(
            OAuth2AuthorizedClientManager authorizedClientManager, EnterpriseAIProperties properties) {

        String registrationId = properties.getAuth().getClientRegistrationId();
        if (!StringUtils.hasText(registrationId)) {
            throw new IllegalStateException("enterprise-ai.auth.type is oauth2 but "
                    + "enterprise-ai.auth.client-registration-id is not set");
        }

        String principal = "enterprise-ai-sdk:" + properties.getApplication().getId();

        return CachingTokenCredentialProvider.bearer(() -> {
            OAuth2AuthorizedClient client = authorizedClientManager.authorize(
                    OAuth2AuthorizeRequest.withClientRegistrationId(registrationId)
                            .principal(principal)
                            .build());
            if (client == null) {
                throw new IllegalStateException(
                        "could not obtain an access token for client registration '" + registrationId + "'");
            }
            Instant expiresAt = client.getAccessToken().getExpiresAt();
            return new CachingTokenCredentialProvider.Token(
                    client.getAccessToken().getTokenValue(),
                    // Treat a token with no stated expiry as short-lived rather than
                    // eternal: re-fetching costs a call, caching a dead token costs an outage.
                    expiresAt != null ? expiresAt : Instant.now().plusSeconds(60));
        });
    }
}
