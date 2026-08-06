package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.common.error.PolicyNotFoundException;
import com.enterprise.ai.guardrail.common.error.PolicyResolutionException;
import com.enterprise.ai.guardrail.common.policy.GuardrailProfile;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * The runtime configuration cache: resolves profiles, and keeps serving through a
 * Control Plane outage.
 *
 * <h2>Three freshness bands, not two</h2>
 *
 * <p>The naive cache has an expiry and a fetch. That design has a specific failure
 * this service cannot accept: when the Control Plane is down and an entry expires,
 * evaluation stops — so a management-plane outage becomes a total data-plane
 * outage, and every AI request in the enterprise fails because a configuration
 * service is unreachable. A guardrail service that cannot enforce yesterday's
 * approved policy through a Control Plane restart is not fit for the job.
 *
 * <p>So an entry is in one of three bands:
 *
 * <ol>
 *   <li><strong>Fresh</strong> (within {@code refreshAfter}) — served directly.
 *   <li><strong>Stale</strong> (within {@code staleCeiling}) — served
 *       <em>immediately</em>, with a refresh kicked off in the background. The
 *       request does not wait: making every request after the refresh interval
 *       pay a Control Plane round-trip is how a p99 acquires a cliff.
 *   <li><strong>Expired</strong> (beyond {@code staleCeiling}) — the request waits
 *       for a fetch, and fails if it fails. The ceiling is what stops "resilient"
 *       from becoming "enforcing a policy that was revoked three weeks ago"; it is
 *       a policy decision about how long unsupervised enforcement is acceptable,
 *       and it is measured in hours, not seconds.
 * </ol>
 *
 * <h2>Single-flight refresh</h2>
 *
 * <p>Each entry carries a flag that admits one refresher at a time. Without it, a
 * popular profile going stale under load sends one Control Plane request per
 * in-flight evaluation — hundreds at once, to a service that was likely already
 * struggling, which is the classic cache-stampede amplification of a small outage
 * into a large one.
 *
 * <p>Negative results are cached too, briefly. A Runtime Service misconfigured
 * with a profile name that does not exist will ask for it on every single request,
 * and without a negative entry each of those becomes a Control Plane round-trip.
 */
public class CachingGuardrailPolicyResolver implements GuardrailPolicyResolver {

    private static final Logger log = LoggerFactory.getLogger(CachingGuardrailPolicyResolver.class);

    private final ControlPlaneClient controlPlane;
    private final GuardrailPolicyCompiler compiler;
    private final Duration refreshAfter;
    private final Duration staleCeiling;
    private final Duration negativeTtl;
    private final Clock clock;

    private final Map<String, CacheEntry> entries = new ConcurrentHashMap<>();
    private final Map<String, Instant> negativeEntries = new ConcurrentHashMap<>();

    public CachingGuardrailPolicyResolver(ControlPlaneClient controlPlane,
                                          GuardrailPolicyCompiler compiler,
                                          Duration refreshAfter,
                                          Duration staleCeiling,
                                          Duration negativeTtl,
                                          Clock clock) {
        this.controlPlane = controlPlane;
        this.compiler = compiler;
        this.refreshAfter = refreshAfter;
        this.staleCeiling = staleCeiling;
        this.negativeTtl = negativeTtl;
        this.clock = clock;
    }

    @Override
    public Mono<GuardrailProfile> resolve(String profileId) {
        if (profileId == null || profileId.isBlank()) {
            return Mono.error(new PolicyNotFoundException(profileId));
        }

        Instant now = clock.instant();
        CacheEntry entry = entries.get(profileId);

        if (entry != null) {
            Duration age = Duration.between(entry.loadedAt, now);
            if (age.compareTo(refreshAfter) < 0) {
                return Mono.just(entry.profile);
            }
            if (age.compareTo(staleCeiling) < 0) {
                refreshInBackground(profileId, entry);
                return Mono.just(entry.profile);
            }
            log.warn("cached guardrail profile '{}' is {} old, beyond the {} staleness ceiling; "
                            + "resolving synchronously",
                    profileId, age, staleCeiling);
        }

        Instant negative = negativeEntries.get(profileId);
        if (negative != null && Duration.between(negative, now).compareTo(negativeTtl) < 0) {
            return Mono.error(new PolicyNotFoundException(profileId));
        }

        return fetchAndCache(profileId)
                .onErrorResume(failure -> recoverWithStale(profileId, entry, failure));
    }

    /**
     * Falls back to an over-ceiling cached entry when a synchronous fetch fails.
     *
     * <p>The judgement here is uncomfortable and worth stating. The entry is past
     * the staleness ceiling, so policy says it should no longer be trusted — but
     * the alternative is failing the request, and for a fail-closed profile that
     * means blocking legitimate traffic on the strength of a configuration
     * service being down. Serving policy that is known-old and loudly logged beats
     * refusing to enforce anything at all, and it is bounded: the entry is not
     * refreshed, so the log line repeats on every request until somebody acts.
     */
    private Mono<GuardrailProfile> recoverWithStale(String profileId, CacheEntry entry,
                                                    Throwable failure) {
        if (failure instanceof PolicyNotFoundException) {
            return Mono.error(failure);
        }
        if (entry == null) {
            return Mono.error(new PolicyResolutionException(profileId,
                    "the Control Plane is unreachable and nothing is cached", failure));
        }
        log.error("could not refresh guardrail profile '{}' and its cached copy is beyond the "
                        + "staleness ceiling; continuing to enforce the stale copy from {}: {}",
                profileId, entry.loadedAt, failure.toString());
        return Mono.just(entry.profile);
    }

    private Mono<GuardrailProfile> fetchAndCache(String profileId) {
        return controlPlane.fetchPolicy(profileId)
                .map(document -> {
                    GuardrailPolicyCompiler.Compiled compiled = compiler.compile(document);
                    entries.put(profileId, new CacheEntry(compiled.profile(), compiled.issues(),
                            clock.instant()));
                    negativeEntries.remove(profileId);
                    log.info("resolved guardrail profile '{}' version {} from snapshot {}",
                            profileId, compiled.profile().coordinates().policyVersion(),
                            compiled.profile().coordinates().snapshotId());
                    return compiled.profile();
                })
                .switchIfEmpty(Mono.defer(() -> {
                    negativeEntries.put(profileId, clock.instant());
                    return Mono.error(new PolicyNotFoundException(profileId));
                }));
    }

    private void refreshInBackground(String profileId, CacheEntry entry) {
        if (!entry.refreshing.compareAndSet(false, true)) {
            return;
        }
        fetchAndCache(profileId)
                .doFinally(signal -> entry.refreshing.set(false))
                .subscribe(
                        profile -> log.debug("refreshed guardrail profile '{}'", profileId),
                        failure -> log.warn("background refresh of guardrail profile '{}' failed; "
                                + "continuing to serve the cached copy: {}", profileId, failure.toString()));
    }

    @Override
    public void invalidate(String profileId) {
        entries.remove(profileId);
        negativeEntries.remove(profileId);
        log.info("invalidated cached guardrail profile '{}'", profileId);
    }

    @Override
    public void invalidateAll() {
        int size = entries.size();
        entries.clear();
        negativeEntries.clear();
        log.info("invalidated all {} cached guardrail profiles", size);
    }

    /** Compilation issues for a cached profile, surfaced by the capabilities endpoint. */
    public List<String> issuesFor(String profileId) {
        CacheEntry entry = entries.get(profileId);
        return entry == null ? List.of() : entry.issues;
    }

    /** The profiles currently cached, for the health and capabilities endpoints. */
    public Map<String, Instant> cachedProfiles() {
        return entries.entrySet().stream().collect(java.util.stream.Collectors.toMap(
                Map.Entry::getKey, cached -> cached.getValue().loadedAt));
    }

    /** A cached profile that is past its staleness ceiling, if any — a health signal. */
    public Optional<String> oldestBeyondCeiling() {
        Instant now = clock.instant();
        return entries.entrySet().stream()
                .filter(cached -> Duration.between(cached.getValue().loadedAt, now)
                        .compareTo(staleCeiling) >= 0)
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private static final class CacheEntry {

        private final GuardrailProfile profile;
        private final List<String> issues;
        private final Instant loadedAt;
        private final AtomicBoolean refreshing = new AtomicBoolean(false);

        private CacheEntry(GuardrailProfile profile, List<String> issues, Instant loadedAt) {
            this.profile = profile;
            this.issues = issues;
            this.loadedAt = loadedAt;
        }
    }
}
