package com.enterprise.ai.runtime.prompt;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.PolicyViolationException;
import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.model.Role;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.spi.PromptComposer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import reactor.core.publisher.Mono;

/**
 * Builds the final prompt from the approved template, variables, retrieved
 * context and conversation history.
 *
 * <p><strong>User messages are copied, never edited.</strong> Every piece of
 * operator-authored framing goes into the system section; retrieved documents go
 * into the system section; the caller's turns are appended verbatim. Two things
 * depend on that: a guardrail decision about user text stays valid for the text
 * the model actually received, and an audit record of "what was sent" remains
 * literally true.
 *
 * <p>Retrieved context is rendered with explicit source labels rather than
 * concatenated as bare prose. Citation validation downstream can only check
 * whether a cited source exists if the sources were named on the way in.
 */
public class DefaultPromptComposer implements PromptComposer {

    private static final String CONTEXT_HEADER =
            "Use the following retrieved context to answer. "
                    + "Cite sources by their [source] label. "
                    + "If the context does not contain the answer, say so rather than inferring one.";

    private final TemplateRenderer renderer;

    public DefaultPromptComposer(TemplateRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public Mono<ComposedPrompt> compose(ExecutionContext context) {
        return Mono.fromCallable(() -> composeBlocking(context));
    }

    private ComposedPrompt composeBlocking(ExecutionContext context) {
        PromptDefinition definition = context.requirePrompt();
        Map<String, Object> values = mergeDefaults(definition, context.invocation().variables());

        StringBuilder system = new StringBuilder();
        appendIfPresent(system, renderer.render(definition.systemTemplate(), values));
        appendRetrievedContext(system, context.retrievedContext());
        appendCallerSystemPrompt(system, context, definition);

        List<Message> messages = new ArrayList<>(context.invocation().history());

        // The rendered user template is the operator's framing of the caller's
        // input, so it follows the history rather than replacing it.
        String userTurn = renderer.render(definition.userTemplate(), values);
        if (userTurn != null && !userTurn.isBlank()) {
            messages.add(new Message(Role.USER, userTurn));
        }

        context.putMetadata("prompt.version", definition.version());
        return new ComposedPrompt(system.isEmpty() ? null : system.toString().trim(), messages);
    }

    /** Caller-supplied values win over the prompt's declared defaults. */
    private Map<String, Object> mergeDefaults(PromptDefinition definition, Map<String, Object> supplied) {
        Map<String, Object> merged = new HashMap<>(definition.defaults());
        merged.putAll(supplied);
        return merged;
    }

    private void appendCallerSystemPrompt(StringBuilder system, ExecutionContext context,
                                          PromptDefinition definition) {
        String callerSystem = context.invocation().systemPrompt();
        if (callerSystem == null || callerSystem.isBlank()) {
            return;
        }
        // Refusing loudly beats dropping it silently: an application that thinks
        // its framing is being applied when it is not will ship behaviour nobody
        // can explain from either side.
        if (!definition.allowCallerSystemPrompt()) {
            throw PolicyViolationException.callerSystemPromptNotPermitted(definition.promptId());
        }
        appendIfPresent(system, callerSystem);
    }

    private void appendRetrievedContext(StringBuilder system, RetrievedContext retrieved) {
        if (retrieved == null || retrieved.isEmpty()) {
            return;
        }
        appendIfPresent(system, CONTEXT_HEADER);
        for (RetrievedContext.RetrievedDocument document : retrieved.documents()) {
            system.append("[source: ").append(document.source() == null ? document.id() : document.source())
                    .append("]\n").append(document.content()).append("\n\n");
        }
    }

    private void appendIfPresent(StringBuilder target, String text) {
        if (text != null && !text.isBlank()) {
            if (!target.isEmpty()) {
                target.append("\n\n");
            }
            target.append(text);
        }
    }
}
