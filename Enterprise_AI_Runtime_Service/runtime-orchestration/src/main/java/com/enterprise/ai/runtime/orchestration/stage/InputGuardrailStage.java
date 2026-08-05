package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.GuardrailViolationException;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.model.Role;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import java.util.List;
import java.util.Map;
import reactor.core.publisher.Mono;

/**
 * Checks the composed prompt before it costs anything.
 *
 * <p>This stage owns what a violation <em>means</em>, which is why the executor
 * returns a decision rather than throwing. Under {@code BLOCK} the request is
 * refused; under {@code REDACT} the offending spans are removed and execution
 * continues; under {@code ANNOTATE} the finding is recorded and nothing changes.
 * The same finding, three outcomes, one policy field.
 */
public class InputGuardrailStage implements ExecutionStage {

    private final GuardrailExecutor guardrails;
    private final RuntimeEventPublisher events;

    public InputGuardrailStage(GuardrailExecutor guardrails, RuntimeEventPublisher events) {
        this.guardrails = guardrails;
        this.events = events;
    }

    @Override
    public String name() {
        return "input_guardrails";
    }

    @Override
    public int order() {
        return ORDER_INPUT_GUARDRAILS;
    }

    @Override
    public boolean appliesTo(ExecutionContext context) {
        // Never re-check a cached answer's prompt: the pipeline is already
        // short-circuited and there is nothing left to protect.
        return !context.isShortCircuited() && context.requirePolicies().guardrail().hasInputChecks();
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return guardrails.evaluateInput(context)
                .flatMap(decision -> apply(context, decision));
    }

    private Mono<Void> apply(ExecutionContext context, GuardrailDecision decision) {
        context.addFindings(decision.findings());

        if (!decision.evaluated()) {
            context.putMetadata("guardrail.input", "not_evaluated");
            return Mono.empty();
        }
        if (!decision.allowed()) {
            return publishViolation(context, decision)
                    .then(Mono.error(new GuardrailViolationException(decision)));
        }
        if (decision.redacted() != null) {
            context.composedPrompt(redact(context.requireComposedPrompt(), decision.redacted()));
            context.putMetadata("guardrail.input", "redacted");
            return Mono.empty();
        }
        if (decision.hasFindings()) {
            context.putMetadata("guardrail.input", "annotated");
        }
        return Mono.empty();
    }

    /**
     * Replaces the user turns with their redacted form.
     *
     * <p>System framing is left alone. It was authored by an operator and
     * approved through the control plane; redacting it would silently alter the
     * instruction the model was meant to follow, and the resulting behaviour
     * would be impossible to explain from either the prompt registry or the
     * request.
     */
    private ComposedPrompt redact(ComposedPrompt original, String redactedUserText) {
        List<Message> messages = original.messages().stream()
                .map(message -> message.role() == Role.USER
                        ? new Message(Role.USER, redactedUserText)
                        : message)
                .toList();
        return new ComposedPrompt(original.system(), messages);
    }

    private Mono<Void> publishViolation(ExecutionContext context, GuardrailDecision decision) {
        return events.publish(new RuntimeEventPublisher.RuntimeEvent(
                RuntimeEventPublisher.RuntimeEvent.GUARDRAIL_VIOLATED,
                context.requestId(), context.tenant(), context.clock().instant(),
                Map.of(
                        "phase", "input",
                        "application", context.application(),
                        "useCase", context.useCase(),
                        // The checks that fired, never the text that fired them:
                        // an event stream is not the place to re-emit the content a
                        // guardrail just refused to let through.
                        "checks", decision.violatedChecks())));
    }
}
