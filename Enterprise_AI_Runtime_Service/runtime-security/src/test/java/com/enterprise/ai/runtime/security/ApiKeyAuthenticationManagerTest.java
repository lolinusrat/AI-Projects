package com.enterprise.ai.runtime.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import reactor.test.StepVerifier;

class ApiKeyAuthenticationManagerTest {

    private static final String KEY = "platform-key-abc123";

    private static ApiKeyAuthenticationManager manager() {
        RuntimeSecurityProperties.ApiKey key = new RuntimeSecurityProperties.ApiKey();
        key.setId("key-1");
        key.setApplication("retail-dashboard");
        key.setDigest(ApiKeyAuthenticationManager.sha256(KEY));
        key.setScopes(List.of("ai.invoke"));

        return new ApiKeyAuthenticationManager(Map.of(key.digest(), key));
    }

    @Test
    @DisplayName("a valid key authenticates as the application it was issued to")
    void authenticatesValidKey() {
        StepVerifier.create(manager().authenticate(
                        new UsernamePasswordAuthenticationToken("api-key", KEY)))
                .assertNext(authentication -> {
                    assertThat(authentication).isInstanceOf(PlatformApiKeyAuthentication.class);
                    PlatformApiKeyAuthentication apiKey = (PlatformApiKeyAuthentication) authentication;
                    assertThat(apiKey.application()).isEqualTo("retail-dashboard");
                    assertThat(apiKey.keyId()).isEqualTo("key-1");
                    assertThat(apiKey.getAuthorities()).extracting(Object::toString)
                            .containsExactly("SCOPE_ai.invoke");
                })
                .verifyComplete();
    }

    @Test
    void rejectsUnknownKey() {
        StepVerifier.create(manager().authenticate(
                        new UsernamePasswordAuthenticationToken("api-key", "not-a-real-key")))
                .verifyError(BadCredentialsException.class);
    }

    @Test
    @DisplayName("the verified key is never retained on the authentication object")
    void doesNotRetainTheCredential() {
        // An authentication object ends up in thread-local state, in debug logs
        // and in heap dumps. A credential present in any of those will eventually
        // be found in one of them.
        PlatformApiKeyAuthentication authentication =
                (PlatformApiKeyAuthentication) manager().authenticate(
                        new UsernamePasswordAuthenticationToken("api-key", KEY)).block();

        assertThat(authentication).isNotNull();
        assertThat(authentication.getCredentials()).isNull();
        assertThat(authentication.toString()).doesNotContain(KEY);
    }

    @Test
    @DisplayName("configuration holds a digest, so a leaked config file is not a working key")
    void storesDigestsNotKeys() {
        String digest = ApiKeyAuthenticationManager.sha256(KEY);

        assertThat(digest).hasSize(64).matches("[0-9a-f]+");
        assertThat(digest).isNotEqualTo(KEY);
        // Stable, so an operator can compute it once and paste it into config.
        assertThat(ApiKeyAuthenticationManager.sha256(KEY)).isEqualTo(digest);
    }

    @Test
    @DisplayName("a key with no explicit scopes still gets the invoke scope")
    void defaultsScopes() {
        RuntimeSecurityProperties.ApiKey key = new RuntimeSecurityProperties.ApiKey();
        key.setId("key-2");
        key.setApplication("batch-job");
        key.setDigest(ApiKeyAuthenticationManager.sha256("another-key"));

        StepVerifier.create(new ApiKeyAuthenticationManager(Map.of(key.digest(), key))
                        .authenticate(new UsernamePasswordAuthenticationToken("api-key", "another-key")))
                .assertNext(authentication -> assertThat(authentication.getAuthorities())
                        .extracting(Object::toString).containsExactly("SCOPE_ai.invoke"))
                .verifyComplete();
    }
}
