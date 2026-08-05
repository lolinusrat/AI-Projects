package com.enterprise.ai.runtime.security;

import com.enterprise.ai.runtime.common.model.CallerIdentity;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;

/**
 * Establishes who a request is from, reconciling three sources that can disagree.
 *
 * <h2>Precedence, and why</h2>
 *
 * <p>Identity arrives three times: in the authenticated principal, in the
 * {@code X-Enterprise-AI-*} headers, and in the request body. They are trusted in
 * that order, and the order is a security boundary rather than a convention.
 *
 * <ol>
 *   <li><strong>The authenticated principal</strong> is the only source the
 *       caller cannot choose. If a credential is issued to
 *       {@code retail-dashboard}, that is the application, whatever the headers
 *       say. Without this rule any application could bill its spend to another
 *       team's cost centre by editing one header.</li>
 *   <li><strong>Headers</strong> come next. They are what an authenticating proxy
 *       or service mesh can see and rewrite, and what the SDK sets.</li>
 *   <li><strong>The body</strong> is last, and is caller assertion. It is honoured
 *       only for fields nothing above supplied, and it exists mainly so identity
 *       survives body-only logging and replay.</li>
 * </ol>
 *
 * <p>The end user is the exception that proves the rule: on an on-behalf-of flow
 * the JWT subject <em>is</em> the user, so it outranks the header. On a
 * service-credential flow there is no user in the token, and the header — set by
 * an application that does know who its user is — is the best available answer.
 */
public class CallerIdentityResolver {

    /**
     * Builds the identity for a request.
     *
     * @param headers        inbound HTTP headers
     * @param authentication the authenticated principal, or null when unauthenticated
     * @param fromBody       identity asserted in the request body, may be null
     * @return the reconciled identity
     */
    public CallerIdentity resolve(HttpHeaders headers, Authentication authentication,
                                  BodyIdentity fromBody) {
        BodyIdentity body = fromBody == null ? BodyIdentity.EMPTY : fromBody;

        String requestId = firstPresent(
                headers.getFirst(PlatformHeaders.REQUEST_ID),
                body.requestId(),
                UUID.randomUUID().toString());

        return new CallerIdentity(
                resolveTraceId(headers, body, requestId),
                requestId,
                // The principal wins: an application must not be able to attribute
                // its spend to a different application by setting a header.
                firstPresent(
                        authenticatedApplication(authentication),
                        headers.getFirst(PlatformHeaders.APPLICATION),
                        body.applicationId()),
                firstPresent(headers.getFirst(PlatformHeaders.USE_CASE), body.useCase()),
                firstPresent(headers.getFirst(PlatformHeaders.ENVIRONMENT), body.environment()),
                firstPresent(headers.getFirst(PlatformHeaders.REGION), body.region()),
                firstPresent(
                        authenticatedUser(authentication),
                        headers.getFirst(PlatformHeaders.USER),
                        body.userId()),
                firstPresent(headers.getFirst(PlatformHeaders.TENANT), body.tenantId()),
                firstPresent(headers.getFirst(PlatformHeaders.SESSION), body.sessionId()),
                body.tags());
    }

    /**
     * Extracts the trace id, preferring the W3C {@code traceparent}.
     *
     * <p>Joining the caller's existing trace is the point: a slow AI call should
     * appear in the same waterfall as the database query beside it, not in a
     * disconnected trace of its own that nobody thinks to look for.
     */
    private String resolveTraceId(HttpHeaders headers, BodyIdentity body, String requestId) {
        String traceparent = headers.getFirst(PlatformHeaders.TRACEPARENT);
        if (traceparent != null) {
            // 00-<32 hex trace id>-<16 hex span id>-<flags>
            String[] parts = traceparent.split("-");
            if (parts.length >= 3 && parts[1].length() == 32) {
                return parts[1];
            }
        }
        return firstPresent(body.traceId(), requestId);
    }

    /**
     * The application a credential was issued to.
     *
     * <p>Read from the {@code azp} or {@code client_id} claim for an OAuth2 token,
     * or the principal name for an API key, which is minted per application.
     */
    private String authenticatedApplication(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        if (authentication instanceof PlatformApiKeyAuthentication apiKey) {
            return apiKey.application();
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof org.springframework.security.oauth2.jwt.Jwt jwt) {
            String azp = jwt.getClaimAsString("azp");
            return azp != null ? azp : jwt.getClaimAsString("client_id");
        }
        return null;
    }

    /**
     * The end user, when the token represents one.
     *
     * <p>A client-credentials token has a subject equal to the client, which is
     * the application rather than a person. Treating that as a user id would
     * populate the ledger's user column with an application name and make
     * per-user reporting quietly meaningless, so it is only read when the token
     * carries a user-shaped claim.
     */
    private String authenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof org.springframework.security.oauth2.jwt.Jwt jwt) {
            String preferred = jwt.getClaimAsString("preferred_username");
            if (preferred != null) {
                return preferred;
            }
            // Only when the token is not a pure client-credentials grant.
            return jwt.getClaimAsString("azp") == null ? jwt.getSubject() : null;
        }
        return null;
    }

    private String firstPresent(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Identity as asserted in the request body.
     *
     * <p>Mirrors the SDK's {@code CallerContext}, and is the least trusted of the
     * three sources.
     */
    public record BodyIdentity(
            String traceId,
            String requestId,
            String applicationId,
            String useCase,
            String environment,
            String region,
            String userId,
            String tenantId,
            String sessionId,
            Map<String, String> tags) {

        public static final BodyIdentity EMPTY =
                new BodyIdentity(null, null, null, null, null, null, null, null, null, Map.of());

        public BodyIdentity {
            tags = tags == null ? Map.of() : Map.copyOf(tags);
        }
    }
}
