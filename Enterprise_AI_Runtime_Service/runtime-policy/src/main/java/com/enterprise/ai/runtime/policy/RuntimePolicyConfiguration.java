package com.enterprise.ai.runtime.policy;

import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import com.enterprise.ai.runtime.common.spi.BudgetEnforcer;
import com.enterprise.ai.runtime.common.spi.PolicyResolver;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import com.enterprise.ai.runtime.policy.approval.ApprovalGateway;
import com.enterprise.ai.runtime.policy.approval.DefaultApprovalCoordinator;
import com.enterprise.ai.runtime.policy.approval.InMemoryApprovalGateway;
import com.enterprise.ai.runtime.policy.budget.BudgetLedger;
import com.enterprise.ai.runtime.policy.budget.DefaultBudgetEnforcer;
import com.enterprise.ai.runtime.policy.budget.InMemoryBudgetLedger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires policy resolution, budget enforcement and approval coordination.
 *
 * <p>The two in-memory defaults here — the budget ledger and the approval
 * gateway — are correct for a single instance and wrong for a fleet, and both
 * say so in their own Javadoc. They are the default anyway because the
 * alternative is a service that will not start without Redis and a workflow
 * engine, which makes the first ten minutes with the codebase an infrastructure
 * exercise. Production overrides each with one bean.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RuntimePolicyProperties.class)
public class RuntimePolicyConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TokenEstimator tokenEstimator() {
        return new TokenEstimator();
    }

    @Bean
    @ConditionalOnMissingBean
    public PolicyResolver policyResolver(RuntimeConfigurationCache configuration,
                                         RuntimePolicyProperties properties) {
        return new DefaultPolicyResolver(configuration, properties.getDefaultModelProfile());
    }

    @Bean
    @ConditionalOnMissingBean
    public BudgetLedger budgetLedger() {
        return new InMemoryBudgetLedger();
    }

    @Bean
    @ConditionalOnMissingBean
    public BudgetEnforcer budgetEnforcer(BudgetLedger ledger, TokenEstimator tokenEstimator) {
        return new DefaultBudgetEnforcer(ledger, tokenEstimator);
    }

    @Bean
    @ConditionalOnMissingBean
    public ApprovalGateway approvalGateway() {
        return new InMemoryApprovalGateway();
    }

    @Bean
    @ConditionalOnMissingBean
    public ApprovalCoordinator approvalCoordinator(ApprovalGateway gateway) {
        return new DefaultApprovalCoordinator(gateway);
    }
}
