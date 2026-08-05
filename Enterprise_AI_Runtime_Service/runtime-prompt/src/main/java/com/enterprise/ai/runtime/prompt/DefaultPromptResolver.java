package com.enterprise.ai.runtime.prompt;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.ConfigurationException;
import com.enterprise.ai.runtime.common.exception.InvalidRequestException;
import com.enterprise.ai.runtime.common.exception.PromptNotFoundException;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.PromptResolver;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import java.util.List;
import reactor.core.publisher.Mono;

/**
 * Resolves a prompt reference against approved control-plane configuration.
 *
 * <p>Two paths, and the difference between them is governance rather than
 * mechanics. A {@code promptId} resolves to a version somebody approved, which
 * is recorded on the response and in the usage ledger. Literal {@code prompt}
 * text is accepted for ad hoc and migration traffic but is stamped
 * {@code inline}, so a report can separate governed from ungoverned calls by
 * reading one column rather than by inference.
 */
public class DefaultPromptResolver implements PromptResolver {

    private final RuntimeConfigurationCache configuration;

    public DefaultPromptResolver(RuntimeConfigurationCache configuration) {
        this.configuration = configuration;
    }

    @Override
    public Mono<PromptDefinition> resolve(ExecutionContext context) {
        return Mono.fromCallable(() -> resolveBlocking(context));
    }

    private PromptDefinition resolveBlocking(ExecutionContext context) {
        ChatInvocation invocation = context.invocation();

        if (!invocation.isPromptReference()) {
            if (invocation.promptText() == null || invocation.promptText().isBlank()) {
                throw InvalidRequestException.noInstruction();
            }
            return PromptDefinition.inline(invocation.promptText(), invocation.modelProfile());
        }

        // An unpopulated cache must not be reported as a missing prompt. The first
        // is "come back shortly", the second is "fix your code", and telling an
        // integrating team the wrong one costs them an afternoon.
        if (!configuration.isPopulated()) {
            throw ConfigurationException.notPopulated();
        }

        PromptDefinition definition = configuration
                .prompt(invocation.promptId(), invocation.promptVersion(), context.environment())
                .orElseThrow(() -> notFound(invocation, context.environment()));

        List<String> missing = definition.missingVariables(invocation.variables());
        if (!missing.isEmpty()) {
            throw InvalidRequestException.missingVariables(definition.promptId(), missing);
        }
        return definition;
    }

    /**
     * Distinguishes an unknown id from an unknown version.
     *
     * <p>Worth the extra lookup: "no such prompt" and "that version was never
     * approved for production" send an integrator to completely different places.
     */
    private PromptNotFoundException notFound(ChatInvocation invocation, String environment) {
        if (invocation.promptVersion() == null || invocation.promptVersion().isBlank()) {
            return PromptNotFoundException.unknownId(invocation.promptId());
        }
        boolean idExists = configuration.prompt(invocation.promptId(), null, environment).isPresent();
        return idExists
                ? PromptNotFoundException.unknownVersion(invocation.promptId(), invocation.promptVersion())
                : PromptNotFoundException.unknownId(invocation.promptId());
    }
}
