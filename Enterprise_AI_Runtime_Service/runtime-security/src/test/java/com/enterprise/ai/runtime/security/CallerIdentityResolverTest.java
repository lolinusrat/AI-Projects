package com.enterprise.ai.runtime.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.model.CallerIdentity;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Pins the precedence between the three places identity arrives from.
 *
 * <p>This is a security boundary, not a convenience. If a header could outrank an
 * authenticated principal, any application could bill its spend to another team's
 * cost centre by setting one header — and the usage ledger, which exists to make
 * spend attributable, would attribute it to the wrong team with complete
 * confidence.
 */
class CallerIdentityResolverTest {

    private final CallerIdentityResolver resolver = new CallerIdentityResolver();

    private static HttpHeaders headers(Map<String, String> values) {
        HttpHeaders headers = new HttpHeaders();
        values.forEach(headers::set);
        return headers;
    }

    private static Jwt jwt(Map<String, Object> claims) {
        Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "RS256");
        claims.forEach(builder::claim);
        if (!claims.containsKey("sub")) {
            builder.subject("subject");
        }
        return builder.build();
    }

    private static Authentication authenticated(Jwt token) {
        return new org.springframework.security.oauth2.server.resource.authentication
                .JwtAuthenticationToken(token, List.of());
    }

    @Test
    @DisplayName("headers supply identity when there is no authenticated principal")
    void readsHeaders() {
        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.APPLICATION, "retail-dashboard",
                PlatformHeaders.USE_CASE, "customer-summary",
                PlatformHeaders.ENVIRONMENT, "production",
                PlatformHeaders.REGION, "australia",
                PlatformHeaders.TENANT, "acme",
                PlatformHeaders.USER, "alice",
                PlatformHeaders.SESSION, "s-1",
                PlatformHeaders.REQUEST_ID, "req-1")), null, null);

        assertThat(identity.applicationId()).isEqualTo("retail-dashboard");
        assertThat(identity.useCase()).isEqualTo("customer-summary");
        assertThat(identity.tenantId()).isEqualTo("acme");
        assertThat(identity.userId()).isEqualTo("alice");
        assertThat(identity.requestId()).isEqualTo("req-1");
    }

    @Test
    @DisplayName("the credential's application outranks the header, so spend cannot be misattributed")
    void authenticatedApplicationWinsOverHeader() {
        Authentication apiKey = new PlatformApiKeyAuthentication(
                "billing-service", "key-1", List.of("ai.invoke"));

        CallerIdentity identity = resolver.resolve(headers(Map.of(
                // A caller claiming to be a different application.
                PlatformHeaders.APPLICATION, "retail-dashboard")), apiKey, null);

        assertThat(identity.applicationId()).isEqualTo("billing-service");
    }

    @Test
    @DisplayName("an OAuth2 client id outranks the header too")
    void jwtClientIdWinsOverHeader() {
        Authentication token = authenticated(jwt(Map.of("azp", "claims-assistant")));

        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.APPLICATION, "pretending-to-be-someone-else")), token, null);

        assertThat(identity.applicationId()).isEqualTo("claims-assistant");
    }

    @Test
    @DisplayName("on an on-behalf-of token the JWT subject is the end user")
    void jwtSubjectIsTheUserOnUserTokens() {
        Authentication token = authenticated(jwt(Map.of(
                "sub", "alice@example.com", "preferred_username", "alice@example.com")));

        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.USER, "someone-else")), token, null);

        assertThat(identity.userId()).isEqualTo("alice@example.com");
    }

    @Test
    @DisplayName("a client-credentials subject is not mistaken for an end user")
    void doesNotTreatClientCredentialsSubjectAsUser() {
        // The subject of a client-credentials token is the application. Copying it
        // into the user column would fill per-user reporting with service names.
        Authentication token = authenticated(jwt(Map.of("azp", "batch-job", "sub", "batch-job")));

        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.USER, "alice")), token, null);

        assertThat(identity.userId()).isEqualTo("alice");
        assertThat(identity.applicationId()).isEqualTo("batch-job");
    }

    @Test
    @DisplayName("the body is honoured only for fields nothing more trusted supplied")
    void bodyFillsGapsOnly() {
        CallerIdentityResolver.BodyIdentity body = new CallerIdentityResolver.BodyIdentity(
                null, null, "body-application", "body-use-case", "body-environment",
                "body-region", "body-user", "body-tenant", "body-session",
                Map.of("cost-centre", "cc-4417"));

        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.APPLICATION, "header-application")), null, body);

        assertThat(identity.applicationId()).isEqualTo("header-application");
        // Nothing more trusted named these.
        assertThat(identity.useCase()).isEqualTo("body-use-case");
        assertThat(identity.tenantId()).isEqualTo("body-tenant");
        assertThat(identity.tags()).containsEntry("cost-centre", "cc-4417");
    }

    @Test
    @DisplayName("the W3C traceparent supplies the trace id, so the call joins the caller's trace")
    void extractsTraceIdFromTraceparent() {
        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.TRACEPARENT,
                "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01")), null, null);

        assertThat(identity.traceId()).isEqualTo("0af7651916cd43dd8448eb211c80319c");
    }

    @Test
    @DisplayName("a malformed traceparent falls back rather than propagating nonsense")
    void ignoresMalformedTraceparent() {
        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.TRACEPARENT, "not-a-traceparent",
                PlatformHeaders.REQUEST_ID, "req-9")), null, null);

        assertThat(identity.traceId()).isEqualTo("req-9");
    }

    @Test
    @DisplayName("a request id is minted when none is supplied, so nothing is unattributable")
    void mintsRequestIdWhenAbsent() {
        CallerIdentity identity = resolver.resolve(new HttpHeaders(), null, null);

        assertThat(identity.requestId()).isNotBlank();
        assertThat(identity.traceId()).isEqualTo(identity.requestId());
    }

    @Test
    @DisplayName("absent identity degrades to 'unknown' rather than null")
    void defaultsMissingFields() {
        CallerIdentity identity = resolver.resolve(new HttpHeaders(), null, null);

        assertThat(identity.applicationId()).isEqualTo("unknown");
        assertThat(identity.useCase()).isEqualTo("unknown");
        assertThat(identity.tenantOrDefault()).isEqualTo(CallerIdentity.DEFAULT_TENANT);
    }

    @Test
    @DisplayName("metric tags exclude the unbounded dimensions")
    void keepsMetricTagsBounded() {
        CallerIdentity identity = resolver.resolve(headers(Map.of(
                PlatformHeaders.APPLICATION, "retail-dashboard",
                PlatformHeaders.TENANT, "acme",
                PlatformHeaders.USER, "alice")), null, null);

        // Tenant and user are unbounded; putting them on a time series is how an
        // observability bill overtakes the AI bill.
        assertThat(identity.asMetricTags()).containsOnlyKeys(
                "application", "use_case", "environment", "region");
        // They still travel on traces and the ledger, where they belong.
        assertThat(identity.asAttributes()).containsKeys("ai.tenant_id", "ai.user_id");
    }
}
