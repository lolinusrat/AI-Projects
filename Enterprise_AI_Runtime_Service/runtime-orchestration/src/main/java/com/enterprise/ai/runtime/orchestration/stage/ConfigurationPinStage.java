package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.ConfigurationException;
import com.enterprise.ai.runtime.common.spi.ConfigurationSnapshot;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import reactor.core.publisher.Mono;

/**
 * Pins the configuration version this request will execute against.
 *
 * <p>First in the pipeline, before anything reads a prompt or a policy. Every
 * later stage resolves against the pinned snapshot rather than the live cache,
 * which is what makes the consistency guarantee real rather than nearly true:
 *
 * <ul>
 *   <li>a request performs a dozen configuration lookups</li>
 *   <li>the cache is a live view, so each lookup would otherwise see whatever
 *       was current at that instant</li>
 *   <li>a publication landing between two of them would be observed as a
 *       <em>mixture</em> — the prompt from one version, the budget from the next</li>
 * </ul>
 *
 * <p>Publishing whole immutable snapshots prevents a torn read <em>within</em> a
 * lookup. Pinning is what prevents a torn read <em>across</em> a request. Both
 * are needed, and only one of them is visible in the cache's implementation.
 */
public class ConfigurationPinStage implements ExecutionStage {

    private final RuntimeConfigurationCache cache;

    public ConfigurationPinStage(RuntimeConfigurationCache cache) {
        this.cache = cache;
    }

    @Override
    public String name() {
        return "configuration_pin";
    }

    @Override
    public int order() {
        return ORDER_CONFIGURATION_PIN;
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return Mono.fromRunnable(() -> {
            ConfigurationSnapshot pinned = cache.pin();
            // Refused here, once, rather than by each resolver separately: an
            // instance with no configuration can only refuse, and saying so at
            // the top of the pipeline keeps the reason unambiguous.
            if (!pinned.isPopulated()) {
                throw ConfigurationException.notPopulated();
            }
            context.configuration(pinned);
            context.putMetadata("configuration.version", pinned.version());
        });
    }
}
