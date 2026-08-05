package com.enterprise.ai.runtime.events;

import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires event publication.
 *
 * <p>Replacing this with a Kafka producer is one bean. Nothing that emits an
 * event knows which implementation is installed, which is the only reason that
 * substitution is cheap.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RuntimeEventsProperties.class)
public class RuntimeEventsConfiguration {

    @Bean
    @ConditionalOnMissingBean(RuntimeEventPublisher.class)
    public InProcessRuntimeEventPublisher runtimeEventPublisher(RuntimeEventsProperties properties) {
        return new InProcessRuntimeEventPublisher(properties.getBufferSize());
    }
}
