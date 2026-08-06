package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.policy.wire.PublishedGuardrailPolicy;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * Reads published configuration over HTTP from the Control Plane.
 *
 * <p>Points at the Control Plane's <em>publication</em> endpoints —
 * {@code /internal/runtime-config/…} — and nothing else. The registry endpoints
 * are deliberately not reachable from here; see {@link GuardrailPolicyResolver}
 * for why that boundary is the whole point.
 */
public class HttpControlPlaneClient implements ControlPlaneClient {

    private static final Logger log = LoggerFactory.getLogger(HttpControlPlaneClient.class);

    private static final String POLICY_PATH = "/internal/runtime-config/guardrail-policies/{id}";
    private static final String SNAPSHOT_PATH = "/internal/runtime-config/snapshot";

    private final WebClient webClient;
    private final Duration timeout;
    private final int maxAttempts;

    public HttpControlPlaneClient(WebClient webClient, Duration timeout, int maxAttempts) {
        this.webClient = webClient;
        this.timeout = timeout;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public Mono<PublishedGuardrailPolicy> fetchPolicy(String profileId) {
        return webClient.get()
                .uri(POLICY_PATH, profileId)
                .retrieve()
                // A 404 is an answer, not a failure: the Control Plane is telling us
                // this profile is not published. Mapping it to an empty Mono lets
                // the resolver distinguish "definitively absent" from "could not
                // ask", which is the difference between a 404 and a 503 upstream.
                .onStatus(status -> status == HttpStatus.NOT_FOUND,
                        response -> response.releaseBody().then(Mono.empty()))
                .bodyToMono(PublishedGuardrailPolicy.class)
                .timeout(timeout)
                .retryWhen(retrySpec(profileId));
    }

    @Override
    public Mono<String> currentSnapshotId() {
        return webClient.get()
                .uri(SNAPSHOT_PATH)
                .retrieve()
                .bodyToMono(SnapshotResponse.class)
                .map(SnapshotResponse::snapshotId)
                .timeout(timeout)
                .retryWhen(retrySpec("snapshot"));
    }

    /**
     * Retries transient failures only.
     *
     * <p>Deliberately excludes 4xx. A malformed request or an unpublished profile
     * will produce exactly the same answer on the third attempt as on the first,
     * and retrying it turns one client mistake into three times the load on a
     * Control Plane that may already be the thing having a bad day.
     */
    private Retry retrySpec(String what) {
        return Retry.backoff(Math.max(0, maxAttempts - 1), Duration.ofMillis(100))
                .maxBackoff(Duration.ofSeconds(2))
                .jitter(0.5d)
                .filter(this::isTransient)
                .doBeforeRetry(signal -> log.debug("retrying control plane fetch for {} after {}",
                        what, signal.failure().toString()));
    }

    private boolean isTransient(Throwable failure) {
        if (failure instanceof WebClientResponseException http) {
            return http.getStatusCode().is5xxServerError()
                    || http.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value();
        }
        return true;
    }

    /** The publication endpoint's snapshot response. */
    record SnapshotResponse(String snapshotId, String publishedAt) {
    }
}
