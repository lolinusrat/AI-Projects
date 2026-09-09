package com.enterprise.ai.control.approval;

import com.enterprise.ai.control.approval.entity.ApprovalEntity;
import com.enterprise.ai.control.registry.ConfigurationRegistry;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** Wires the approval workflow. */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackageClasses = ApprovalRepository.class)
@EntityScan(basePackageClasses = ApprovalEntity.class)
public class ControlApprovalConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ApprovalWorkflow approvalWorkflow(ConfigurationRegistry registry,
                                             ApprovalRepository approvals,
                                             Clock clock) {
        return new ApprovalWorkflow(registry, approvals, clock);
    }
}
