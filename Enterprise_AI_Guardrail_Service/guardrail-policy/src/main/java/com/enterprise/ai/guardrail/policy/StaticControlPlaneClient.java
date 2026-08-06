package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.policy.wire.PublishedGuardrailPolicy;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * Serves guardrail profiles from local configuration instead of the Control Plane.
 *
 * <p><strong>Not governed configuration.</strong> Profiles served from here have
 * no approval record, no version history and no publication audit trail — the
 * three things that make a guardrail policy defensible. Coordinates produced from
 * them report {@code snapshotId = null}, and
 * {@link com.enterprise.ai.guardrail.common.policy.PolicyCoordinates#isGoverned()}
 * returns false, so an audit reader can tell at a glance which decisions were made
 * under real governance and which were not.
 *
 * <p>It exists for two legitimate cases: local development and integration tests,
 * where standing up a Control Plane to check that a detector fires is
 * disproportionate; and bootstrap, where a deployment needs a defined answer
 * before the Control Plane has ever been reachable. A warning is logged at
 * construction so that its presence in a production deployment is discovered by
 * reading the logs rather than by reading the source after an incident.
 *
 * <p>Selection is by <em>absence of a Control Plane URL</em>, not by an
 * {@code enabled} flag — the same reasoning the Runtime Service uses for its own
 * guardrail executor. Making the production path follow from having the
 * infrastructure, rather than from remembering to set a second property, removes
 * a class of configuration mistake where the service looks correctly configured
 * and is quietly running on fixtures.
 */
public class StaticControlPlaneClient implements ControlPlaneClient {

    private static final Logger log = LoggerFactory.getLogger(StaticControlPlaneClient.class);

    private final Map<String, PublishedGuardrailPolicy> profiles;

    public StaticControlPlaneClient(List<PublishedGuardrailPolicy> profiles) {
        this.profiles = profiles == null ? Map.of() : profiles.stream()
                .filter(profile -> profile != null && profile.profileId() != null)
                .collect(Collectors.toUnmodifiableMap(
                        PublishedGuardrailPolicy::profileId, Function.identity(),
                        (first, second) -> second));

        log.warn("resolving guardrail policy from local configuration: {} profile(s), none of them "
                        + "governed. This is a development and bootstrap fixture. Set "
                        + "guardrail.control-plane.url to consume published policy.",
                this.profiles.size());
    }

    @Override
    public Mono<PublishedGuardrailPolicy> fetchPolicy(String profileId) {
        PublishedGuardrailPolicy profile = profiles.get(profileId);
        return profile == null ? Mono.empty() : Mono.just(profile);
    }

    @Override
    public Mono<String> currentSnapshotId() {
        // No snapshot: these profiles were never published. Reporting a fabricated
        // identifier would put a value in the audit trail that traces back to
        // nothing, which is worse than an honest absence.
        return Mono.empty();
    }

    /** The profile names available locally, for the capabilities endpoint. */
    public java.util.Set<String> profileIds() {
        return profiles.keySet();
    }
}
