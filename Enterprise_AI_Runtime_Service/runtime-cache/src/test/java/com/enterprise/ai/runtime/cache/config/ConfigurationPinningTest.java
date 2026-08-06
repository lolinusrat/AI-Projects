package com.enterprise.ai.runtime.cache.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.ConfigurationSnapshot;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache.PolicySelector;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Proves the guarantee the design claims: one request, one configuration version.
 *
 * <p>Publishing whole immutable snapshots prevents a torn read <em>within</em> a
 * single lookup. It does not, on its own, prevent a torn read <em>across</em> a
 * request — and a request performs about a dozen lookups. Without pinning, a
 * publication landing between two of them is observed as a mixture: the prompt
 * from one version, the budget from the next, and an audit record that cannot
 * say which configuration governed the call.
 *
 * <p>These tests hold a pin, publish underneath it, and assert the pin does not
 * move.
 */
class ConfigurationPinningTest {

    private static final PolicySelector SELECTOR = new PolicySelector(
            "retail-dashboard", "customer-summary", "production", "australia",
            "acme", "enterprise-chat", "customer-summary");

    private static final GuardrailPolicy LENIENT = new GuardrailPolicy(
            List.of(GuardrailPolicy.Check.PII), List.of(),
            GuardrailPolicy.FailureMode.ANNOTATE, Duration.ofSeconds(2), false);

    private static final GuardrailPolicy STRICT = new GuardrailPolicy(
            List.of(GuardrailPolicy.Check.PROMPT_INJECTION, GuardrailPolicy.Check.PII),
            List.of(GuardrailPolicy.Check.CONTENT_SAFETY),
            GuardrailPolicy.FailureMode.BLOCK, Duration.ofSeconds(2), false);

    private static RuntimeConfigurationSnapshot snapshot(String version, String promptVersion,
                                                         GuardrailPolicy guardrail) {
        return new RuntimeConfigurationSnapshot(version, "production", Instant.now(),
                Map.of("customer-summary", List.of(
                        new PromptDefinition("customer-summary", promptVersion, "framing", null,
                                Set.of(), Map.of(), "enterprise-chat", false, null))),
                Map.of("customer-summary", promptVersion),
                Map.of("enterprise-chat", new ModelProfile("enterprise-chat", 4096, 200_000,
                        0.2d, 1.0d, true, true, Set.of())),
                List.of(new RuntimeConfigurationSnapshot.PolicyBinding(
                        null, null, null, null, null, guardrail, null, null, null)));
    }

    private static InMemoryRuntimeConfigurationCache populatedCache() {
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        cache.publish(snapshot("config-1", "v3.1", LENIENT));
        return cache;
    }

    @Test
    @DisplayName("a publication landing mid-request is invisible to the request already running")
    void pinIsolatesAnInFlightRequest() {
        InMemoryRuntimeConfigurationCache cache = populatedCache();

        // A request begins and pins.
        ConfigurationSnapshot pinned = cache.pin();
        assertThat(pinned.version()).isEqualTo("config-1");
        assertThat(pinned.prompt("customer-summary", null, "production"))
                .hasValueSatisfying(prompt -> assertThat(prompt.version()).isEqualTo("v3.1"));

        // The control plane publishes while that request is still executing.
        cache.publish(snapshot("config-2", "v4.0", STRICT));

        // The in-flight request continues to see exactly what it started with —
        // prompt AND policy, not a mixture of the two versions.
        assertThat(pinned.version()).isEqualTo("config-1");
        assertThat(pinned.prompt("customer-summary", null, "production"))
                .hasValueSatisfying(prompt -> assertThat(prompt.version()).isEqualTo("v3.1"));
        assertThat(pinned.guardrailPolicy(SELECTOR)).hasValue(LENIENT);
    }

    @Test
    @DisplayName("a request starting after the publication sees the new version")
    void subsequentRequestsSeeThePublication() {
        InMemoryRuntimeConfigurationCache cache = populatedCache();
        ConfigurationSnapshot before = cache.pin();

        cache.publish(snapshot("config-2", "v4.0", STRICT));

        ConfigurationSnapshot after = cache.pin();

        assertThat(before.version()).isEqualTo("config-1");
        assertThat(after.version()).isEqualTo("config-2");
        assertThat(after.guardrailPolicy(SELECTOR)).hasValue(STRICT);
        assertThat(after.prompt("customer-summary", null, "production"))
                .hasValueSatisfying(prompt -> assertThat(prompt.version()).isEqualTo("v4.0"));
    }

    @Test
    @DisplayName("no pin ever observes a mixture, under continuous publication")
    void neverObservesAMixtureUnderLoad() throws Exception {
        // The failure this guards against is a race, so it needs a race to catch.
        // A publisher churns versions while readers repeatedly pin and check that
        // every field they read came from the same version.
        InMemoryRuntimeConfigurationCache cache = populatedCache();

        AtomicBoolean mixed = new AtomicBoolean(false);
        AtomicBoolean running = new AtomicBoolean(true);
        int readers = 8;

        ExecutorService pool = Executors.newFixedThreadPool(readers + 1);
        CountDownLatch done = new CountDownLatch(readers);

        pool.submit(() -> {
            int version = 2;
            while (running.get()) {
                boolean strict = version % 2 == 0;
                cache.publish(snapshot("config-" + version,
                        strict ? "v4.0" : "v3.1", strict ? STRICT : LENIENT));
                version++;
            }
        });

        for (int i = 0; i < readers; i++) {
            pool.submit(() -> {
                try {
                    for (int attempt = 0; attempt < 5_000; attempt++) {
                        ConfigurationSnapshot pinned = cache.pin();

                        // Read several fields, exactly as a request would across
                        // prompt resolution and policy resolution.
                        String promptVersion = pinned.prompt("customer-summary", null, "production")
                                .map(PromptDefinition::version).orElse("missing");
                        GuardrailPolicy guardrail = pinned.guardrailPolicy(SELECTOR).orElse(null);

                        // v4.0 was published together with STRICT, v3.1 with
                        // LENIENT. Any other pairing is a torn read.
                        boolean consistent = ("v4.0".equals(promptVersion) && STRICT.equals(guardrail))
                                || ("v3.1".equals(promptVersion) && LENIENT.equals(guardrail));
                        if (!consistent) {
                            mixed.set(true);
                            return;
                        }
                    }
                } finally {
                    done.countDown();
                }
            });
        }

        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        running.set(false);
        pool.shutdownNow();

        assertThat(mixed).as("a pinned snapshot returned fields from two configuration versions")
                .isFalse();
    }

    @Test
    @DisplayName("the live cache still reflects the newest publication, for probes and diagnostics")
    void liveViewTracksPublications() {
        InMemoryRuntimeConfigurationCache cache = populatedCache();
        assertThat(cache.version()).isEqualTo("config-1");

        cache.publish(snapshot("config-2", "v4.0", STRICT));

        // Readiness and operator tooling want "what is approved right now".
        assertThat(cache.version()).isEqualTo("config-2");
        assertThat(cache.isPopulated()).isTrue();
    }

    @Test
    @DisplayName("pinning an unpopulated cache reports unpopulated rather than failing")
    void pinsAnEmptyCache() {
        ConfigurationSnapshot pinned =
                new InMemoryRuntimeConfigurationCache("production").pin();

        assertThat(pinned.isPopulated()).isFalse();
        assertThat(pinned.version()).isEqualTo("unpopulated");
        assertThat(pinned.prompt("customer-summary", null, "production")).isEmpty();
    }

    @Test
    @DisplayName("a pin respects the environment guard, like the live view")
    void pinEnforcesEnvironment() {
        ConfigurationSnapshot pinned = populatedCache().pin();

        assertThat(pinned.prompt("customer-summary", null, "production")).isPresent();
        assertThat(pinned.prompt("customer-summary", null, "staging")).isEmpty();
        assertThat(pinned.modelProfile("enterprise-chat", "staging")).isEmpty();
    }
}
