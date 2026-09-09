package com.enterprise.ai.control.audit;

import com.enterprise.ai.control.common.json.ControlPlaneJson;
import com.enterprise.ai.control.common.spi.AuditRecorder;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Wires the audit trail.
 *
 * <p>Beans are declared explicitly rather than component-scanned. The classes in
 * this module are plain types with constructor parameters and no Spring
 * annotations, so a unit test constructs one in a line without an application
 * context — and the wiring decisions stay readable in one file instead of spread
 * across annotations in ten.
 *
 * <p>{@link AuditRecorder} is {@link ConditionalOnMissingBean} so a deployment
 * can route audit somewhere else — an append-only store, a SIEM — by defining
 * one bean, without abandoning the query side or the schema.
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackageClasses = AuditEventRepository.class)
@EntityScan(basePackageClasses = com.enterprise.ai.control.audit.entity.AuditEventEntity.class)
public class ControlAuditConfiguration {

    /**
     * The mapper used for the attribute column only.
     *
     * <p>Deliberately not the application's shared {@code ObjectMapper}. Audit
     * documents are stored for years and must be read back by whatever version of
     * this service exists then; letting them inherit a mapper that some other
     * part of the application reconfigured is how a column becomes unreadable
     * without anyone changing this module.
     */
    @Bean("auditObjectMapper")
    @ConditionalOnMissingBean(name = "auditObjectMapper")
    public ObjectMapper auditObjectMapper() {
        return ControlPlaneJson.canonical();
    }

    @Bean
    @ConditionalOnMissingBean(AuditRecorder.class)
    public JpaAuditRecorder auditRecorder(AuditEventRepository repository,
                                          @Qualifier("auditObjectMapper") ObjectMapper mapper) {
        return new JpaAuditRecorder(repository, mapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditQueryService auditQueryService(AuditEventRepository repository,
                                               JpaAuditRecorder recorder) {
        return new AuditQueryService(repository, recorder);
    }
}
