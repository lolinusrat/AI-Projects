package com.enterprise.ai.runtime.cache;

import com.enterprise.ai.runtime.cache.config.InMemoryRuntimeConfigurationCache;
import com.enterprise.ai.runtime.cache.config.RuntimeConfigurationProperties;
import com.enterprise.ai.runtime.cache.response.CaffeineResponseCache;
import com.enterprise.ai.runtime.cache.response.RedisResponseCache;
import com.enterprise.ai.runtime.cache.response.ResponseCacheKeyFactory;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

/**
 * Wires the runtime's caches.
 *
 * <p>Beans are declared explicitly rather than discovered by component scanning.
 * The implementations in this module are plain classes with constructor
 * parameters and no Spring annotations, which means they can be constructed in a
 * unit test with two lines and no application context — and it keeps the wiring
 * decisions readable in one file instead of spread across annotations.
 *
 * <p>Every bean is {@link ConditionalOnMissingBean}, so a deployment that needs
 * different behaviour replaces one bean rather than abandoning the module.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({RuntimeCacheProperties.class, RuntimeConfigurationProperties.class})
public class RuntimeCacheConfiguration {

    private static final Logger log = LoggerFactory.getLogger(RuntimeCacheConfiguration.class);

    /**
     * The runtime configuration cache, seeded from local properties when any are
     * present.
     *
     * <p>In a real deployment the seed is empty and the control plane publishes
     * into this cache; the instance reports itself unready until it does.
     */
    @Bean
    @ConditionalOnMissingBean(RuntimeConfigurationCache.class)
    public InMemoryRuntimeConfigurationCache runtimeConfigurationCache(
            RuntimeConfigurationProperties properties) {
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache(properties.environment());
        if (properties.isEmpty()) {
            log.info("no local runtime configuration present; awaiting publication from the control plane");
        } else {
            cache.publish(properties.toSnapshot());
        }
        return cache;
    }

    @Bean
    @ConditionalOnMissingBean
    public ResponseCacheKeyFactory responseCacheKeyFactory() {
        return new ResponseCacheKeyFactory();
    }

    /**
     * The process-local response cache, and the fallback when no other provider
     * is selected.
     */
    @Bean
    @ConditionalOnMissingBean(ResponseCache.class)
    @ConditionalOnProperty(name = "runtime.cache.provider", havingValue = "caffeine",
            matchIfMissing = true)
    public ResponseCache caffeineResponseCache(RuntimeCacheProperties properties,
                                               ResponseCacheKeyFactory keyFactory) {
        return new CaffeineResponseCache(properties.getMaximumEntries(),
                properties.getMaximumTtl(), keyFactory);
    }

    @Bean
    @ConditionalOnMissingBean(ResponseCache.class)
    @ConditionalOnProperty(name = "runtime.cache.provider", havingValue = "none")
    public ResponseCache noOpResponseCache() {
        return new NoOpResponseCache();
    }

    /**
     * The fleet-wide response cache.
     *
     * <p>Nested and {@link ConditionalOnClass} rather than a conditional method on
     * the enclosing class: Spring must be able to decide whether to register this
     * bean without loading its return type, and a Redis-typed return value on an
     * outer method would be loaded during configuration parsing whether the
     * condition matched or not.
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(ReactiveStringRedisTemplate.class)
    @ConditionalOnProperty(name = "runtime.cache.provider", havingValue = "redis")
    static class RedisResponseCacheConfiguration {

        @Bean
        @ConditionalOnMissingBean(ResponseCache.class)
        ResponseCache redisResponseCache(ReactiveStringRedisTemplate redis, ObjectMapper objectMapper,
                                         ResponseCacheKeyFactory keyFactory,
                                         RuntimeCacheProperties properties) {
            return new RedisResponseCache(redis, objectMapper, keyFactory, properties.getRedisTimeout());
        }
    }
}
