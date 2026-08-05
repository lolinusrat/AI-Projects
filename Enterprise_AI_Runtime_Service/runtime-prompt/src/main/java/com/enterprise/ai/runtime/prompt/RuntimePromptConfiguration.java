package com.enterprise.ai.runtime.prompt;

import com.enterprise.ai.runtime.common.spi.PromptComposer;
import com.enterprise.ai.runtime.common.spi.PromptResolver;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires prompt resolution and composition. */
@Configuration(proxyBeanMethods = false)
public class RuntimePromptConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TemplateRenderer templateRenderer() {
        return new TemplateRenderer();
    }

    @Bean
    @ConditionalOnMissingBean
    public PromptResolver promptResolver(RuntimeConfigurationCache configuration) {
        return new DefaultPromptResolver(configuration);
    }

    @Bean
    @ConditionalOnMissingBean
    public PromptComposer promptComposer(TemplateRenderer renderer) {
        return new DefaultPromptComposer(renderer);
    }
}
