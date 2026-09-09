package com.enterprise.ai.control.registry;

import com.enterprise.ai.control.common.spec.SpecificationCodec;
import com.enterprise.ai.control.common.spi.AuditRecorder;
import com.enterprise.ai.control.common.spi.ConfigurationCatalog;
import com.enterprise.ai.control.common.spi.ControlPlaneEventPublisher;
import com.enterprise.ai.control.common.spi.LoggingEventPublisher;
import com.enterprise.ai.control.registry.entity.ConfigurationObjectEntity;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Wires the registry engine.
 *
 * <p>The {@link Clock} is a bean rather than a call to {@code Instant.now()}
 * inside the service. Every timestamp this plane writes is evidence — approval
 * times, publication times, the ordering of an audit trail — and a test that
 * cannot control time cannot assert on any of it without sleeping.
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackageClasses = ConfigurationObjectRepository.class)
@EntityScan(basePackageClasses = ConfigurationObjectEntity.class)
public class ControlRegistryConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Clock controlPlaneClock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    public SpecificationCodec specificationCodec() {
        return new SpecificationCodec();
    }

    @Bean
    @ConditionalOnMissingBean
    public ReferenceValidator referenceValidator(ConfigurationObjectRepository objects,
                                                 ConfigurationVersionRepository versions,
                                                 SpecificationCodec codec) {
        return new ReferenceValidator(objects, versions, codec);
    }

    /**
     * The fallback publisher.
     *
     * <p>{@code control-publication} contributes a Kafka-backed one when a broker
     * is configured, and it wins by being registered first. Defining a fallback
     * here rather than requiring the bean keeps this module independently
     * runnable — a registry test needs no broker to exercise an approval.
     */
    @Bean
    @ConditionalOnMissingBean(ControlPlaneEventPublisher.class)
    public ControlPlaneEventPublisher controlPlaneEventPublisher() {
        return new LoggingEventPublisher();
    }

    /**
     * The registry, exposed under both types it plays.
     *
     * <p>It is the write-side service and, through {@link ConfigurationCatalog},
     * the read-side port the snapshot assembler depends on. One bean, two
     * interfaces: the assembler is compiled against a port that cannot mutate
     * anything, without a delegating class existing only to narrow the surface.
     */
    @Bean
    @ConditionalOnMissingBean(ConfigurationCatalog.class)
    public ConfigurationRegistry configurationRegistry(ConfigurationObjectRepository objects,
                                                       ConfigurationVersionRepository versions,
                                                       SpecificationCodec codec,
                                                       ReferenceValidator referenceValidator,
                                                       AuditRecorder audit,
                                                       ControlPlaneEventPublisher events,
                                                       Clock clock) {
        return new ConfigurationRegistry(objects, versions, codec, referenceValidator, audit,
                events, clock);
    }
}
