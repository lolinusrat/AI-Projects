package com.enterprise.gateway.auth;

import com.enterprise.gateway.common.error.AuthenticationException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Acquires an access token by the OAuth2 client-credentials grant.
 *
 * <p>Used where a vendor or an internal broker issues short-lived tokens rather
 * than static keys — which is the direction most enterprise deployments are
 * moving, because a leaked token that expires in an hour is a different
 * incident from a leaked key that never does.
 *
 * <p>Token caching lives in {@link VendorCredentialStore} rather than here, so
 * that every credential type gets the same refresh behaviour and this class
 * stays a plain client-credentials exchange.
 */
public class OAuth2CredentialProvider implements CredentialProvider {

    /** Descriptor property naming the token endpoint. */
    public static final String PROP_TOKEN_URI = "tokenUri";

    /** Descriptor property naming the client id. */
    public static final String PROP_CLIENT_ID = "clientId";

    /** Descriptor property carrying the scope, optional. */
    public static final String PROP_SCOPE = "scope";

    private final WebClient webClient;
    private final SecretStore secretStore;

    public OAuth2CredentialProvider(WebClient.Builder webClientBuilder, SecretStore secretStore) {
        this.webClient = webClientBuilder.build();
        this.secretStore = Objects.requireNonNull(secretStore, "secretStore must not be null");
    }

    @Override
    public String type() {
        return "oauth2";
    }

    @Override
    public Mono<VendorCredential> resolve(CredentialDescriptor descriptor, String providerId) {
        String tokenUri = descriptor.property(PROP_TOKEN_URI);
        String clientId = descriptor.property(PROP_CLIENT_ID);
        if (tokenUri == null || clientId == null) {
            return Mono.error(new AuthenticationException(providerId,
                    "an oauth2 credential needs both '" + PROP_TOKEN_URI + "' and '" + PROP_CLIENT_ID + "'"));
        }

        return secretStore.resolve(descriptor.ref())
                .flatMap(clientSecret -> requestToken(tokenUri, clientId, clientSecret,
                        descriptor.property(PROP_SCOPE), providerId));
    }

    private Mono<VendorCredential> requestToken(String tokenUri, String clientId,
                                                String clientSecret, String scope, String providerId) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        if (scope != null && !scope.isBlank()) {
            form.add("scope", scope);
        }

        return webClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .onStatus(status -> status.isError(), response -> response.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(body -> new AuthenticationException(providerId,
                                "token endpoint returned " + response.statusCode().value()
                                        + (body.isBlank() ? "" : ": " + truncate(body)))))
                .bodyToMono(TokenResponse.class)
                .map(token -> toCredential(token, providerId))
                .onErrorMap(e -> !(e instanceof AuthenticationException),
                        e -> new AuthenticationException(providerId, "token acquisition failed: " + e.getMessage(), e));
    }

    private VendorCredential toCredential(TokenResponse token, String providerId) {
        if (token == null || token.access_token() == null || token.access_token().isBlank()) {
            throw new AuthenticationException(providerId, "token endpoint returned no access_token");
        }
        Instant expiresAt = token.expires_in() == null
                ? null
                : Instant.now().plus(Duration.ofSeconds(token.expires_in()));
        return VendorCredential.HeaderCredential.bearer(token.access_token(), expiresAt);
    }

    /**
     * Error bodies from token endpoints occasionally contain the submitted
     * credential echoed back. Truncating bounds the damage of logging one.
     */
    private static String truncate(String body) {
        return body.length() <= 200 ? body : body.substring(0, 200) + "…";
    }

    /** The subset of RFC 6749's token response the gateway uses. */
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(String access_token, String token_type, Long expires_in, Map<String, Object> extra) {
    }
}
