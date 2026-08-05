package com.enterprise.ai.runtime.usage;

import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.common.spi.UsageReporter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires usage reporting.
 *
 * <p>The default store is in-memory and not durable. That is a development
 * default that a production deployment must replace — see
 * {@link InMemoryUsageLedgerStore}, which says so in its own documentation, and
 * the deployment guide, which makes it a checklist item rather than something to
 * be discovered.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RuntimeUsageProperties.class)
public class RuntimeUsageConfiguration {

    @Bean
    @ConditionalOnMissingBean(UsageLedgerStore.class)
    public UsageLedgerStore usageLedgerStore(RuntimeUsageProperties properties) {
        return new InMemoryUsageLedgerStore(properties.getInMemoryCapacity());
    }

    @Bean
    @ConditionalOnMissingBean
    public UsageReporter usageReporter(UsageLedgerStore store, RuntimeEventPublisher events) {
        return new DefaultUsageReporter(store, events);
    }
}
