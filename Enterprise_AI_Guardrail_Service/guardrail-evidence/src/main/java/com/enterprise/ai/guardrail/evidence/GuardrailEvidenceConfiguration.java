package com.enterprise.ai.guardrail.evidence;

import io.r2dbc.spi.ConnectionFactory;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires evidence capture and its store. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GuardrailEvidenceConfiguration.EvidenceProperties.class)
public class GuardrailEvidenceConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GuardrailEvidenceConfiguration.class);

    /**
     * The evidence store.
     *
     * <p>Refuses to start when no database is configured and {@code required} is
     * true, which it is by default. This is the one dependency the service will not
     * degrade around: a guardrail that runs without an audit trail produces
     * decisions nobody can defend, and it does so while every health check stays
     * green. Failing at startup makes the misconfiguration impossible to miss;
     * the alternative discovers it during an incident review months later.
     */
    @Bean
    @ConditionalOnMissingBean
    public EvidenceStore evidenceStore(ObjectProvider<ConnectionFactory> connectionFactory,
                                       EvidenceProperties properties) {
        ConnectionFactory factory = connectionFactory.getIfAvailable();
        if (factory != null) {
            return new R2dbcEvidenceStore(factory);
        }
        if (properties.isRequired()) {
            throw new IllegalStateException(
                    "no datasource is configured for the guardrail evidence store. Audit cannot be "
                            + "disabled: decisions this service cannot record are decisions it must "
                            + "not make. Configure spring.r2dbc.url, or set "
                            + "guardrail.evidence.required=false for a test deployment that keeps "
                            + "no audit trail.");
        }
        log.warn("guardrail.evidence.required=false and no datasource is configured: evidence will "
                + "be discarded and no decision made by this instance will be auditable.");
        return new EvidenceStore.Discarding();
    }

    @Bean(initMethod = "start", destroyMethod = "stop")
    @ConditionalOnMissingBean
    public EvidenceCollector evidenceCollector(EvidenceStore store, EvidenceProperties properties) {
        return new EvidenceCollector(store, properties.getBufferCapacity(),
                properties.getBatchSize(), properties.getFlushInterval());
    }

    /** How evidence is captured and retained. */
    @ConfigurationProperties(prefix = "guardrail.evidence")
    public static class EvidenceProperties {

        /** Whether the service refuses to start without a working evidence store. */
        private boolean required = true;

        /**
         * Clean-evaluation records held in memory before writing.
         *
         * <p>Bounded on purpose; see {@link EvidenceCollector} for what happens
         * when it fills and why growing instead would be worse.
         */
        private int bufferCapacity = 10_000;

        /** Records per batch insert. */
        private int batchSize = 200;

        /** How often a partial batch is written even if it has not filled. */
        private Duration flushInterval = Duration.ofSeconds(2);

        public boolean isRequired() {
            return required;
        }

        public void setRequired(boolean required) {
            this.required = required;
        }

        public int getBufferCapacity() {
            return bufferCapacity;
        }

        public void setBufferCapacity(int bufferCapacity) {
            this.bufferCapacity = bufferCapacity;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public Duration getFlushInterval() {
            return flushInterval;
        }

        public void setFlushInterval(Duration flushInterval) {
            this.flushInterval = flushInterval;
        }
    }
}
