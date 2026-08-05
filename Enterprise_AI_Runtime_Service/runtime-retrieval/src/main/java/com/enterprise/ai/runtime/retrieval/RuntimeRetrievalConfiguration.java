package com.enterprise.ai.runtime.retrieval;

import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.spi.ContextBuilder;
import com.enterprise.ai.runtime.common.spi.Retriever;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires context building.
 *
 * <p>{@link Retriever} beans are collected rather than named. A deployment adds
 * vector search, graph traversal or a keyword index by contributing a bean; none
 * of them requires editing this class, and contributing two automatically makes
 * retrieval hybrid.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RuntimeRetrievalProperties.class)
public class RuntimeRetrievalConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ReciprocalRankFusion reciprocalRankFusion() {
        return new ReciprocalRankFusion();
    }

    @Bean
    @ConditionalOnMissingBean
    public ContextBuilder contextBuilder(List<Retriever> retrievers, ReciprocalRankFusion fusion,
                                         TokenEstimator tokenEstimator,
                                         RuntimeRetrievalProperties properties) {
        return new DefaultContextBuilder(retrievers, fusion, tokenEstimator, properties);
    }
}
