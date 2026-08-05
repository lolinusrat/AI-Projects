package com.enterprise.ai.runtime.api;

import com.enterprise.ai.runtime.api.error.ErrorStatusMapper;
import com.enterprise.ai.runtime.api.wire.InvocationMapper;
import com.enterprise.ai.runtime.api.wire.RequestValidator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/** Wires the HTTP edge. */
@Configuration(proxyBeanMethods = false)
public class RuntimeApiConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public InvocationMapper invocationMapper() {
        return new InvocationMapper();
    }

    @Bean
    @ConditionalOnMissingBean
    public RequestValidator requestValidator() {
        return new RequestValidator();
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorStatusMapper errorStatusMapper() {
        return new ErrorStatusMapper();
    }

    /**
     * The shared builder outbound clients are cloned from.
     *
     * <p>Declared here rather than relying on auto-configuration so that anything
     * Spring Boot registers on it — trace propagation in particular — applies to
     * both the gateway and guardrail clients. A hand-rolled {@code WebClient}
     * would silently lose the {@code traceparent} header, and the resulting gap in
     * the trace is the kind of thing nobody notices until they need it.
     */
    @Bean
    @ConditionalOnMissingBean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
