package com.enterprise.ai.runtime.guardrails;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Executes guardrail checks against the external Guardrail Service.
 *
 * <p>This class holds no detector logic and should never acquire any. Injection
 * classifiers, PII models and content-policy engines are retrained on their own
 * cadence; embedding one here would mean redeploying the service that serves
 * live traffic every time a detector improves, which is how a guardrail ends up
 * a year out of date.
 */
public class RemoteGuardrailExecutor implements GuardrailExecutor {

    private static final Logger log = LoggerFactory.getLogger(RemoteGuardrailExecutor.class);

    private static final String INPUT_PATH = "/v1/guardrails/evaluate";

    private final WebClient webClient;

    public RemoteGuardrailExecutor(WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public Mono<GuardrailDecision> evaluateInput(ExecutionContext context) {
        GuardrailPolicy policy = context.requirePolicies().guardrail();
        if (!policy.hasInputChecks()) {
            return Mono.just(GuardrailDecision.allow(GuardrailDecision.Phase.INPUT));
        }
        ComposedPrompt prompt = context.requireComposedPrompt();

        return evaluate(context, policy, new GuardrailProtocol.EvaluationRequest(
                "input",
                names(policy.inputChecks()),
                prompt.system(),
                prompt.userText(),
                null,
                contextTexts(context.retrievedContext()),
                context.asAttributes()), GuardrailDecision.Phase.INPUT);
    }

    @Override
    public Mono<GuardrailDecision> evaluateOutput(ExecutionContext context, String output) {
        GuardrailPolicy policy = context.requirePolicies().guardrail();
        if (!policy.hasOutputChecks()) {
            return Mono.just(GuardrailDecision.allow(GuardrailDecision.Phase.OUTPUT));
        }
        ComposedPrompt prompt = context.requireComposedPrompt();

        return evaluate(context, policy, new GuardrailProtocol.EvaluationRequest(
                "output",
                names(policy.outputChecks()),
                prompt.system(),
                prompt.userText(),
                output,
                contextTexts(context.retrievedContext()),
                context.asAttributes()), GuardrailDecision.Phase.OUTPUT);
    }

    private Mono<GuardrailDecision> evaluate(ExecutionContext context, GuardrailPolicy policy,
                                             GuardrailProtocol.EvaluationRequest request,
                                             GuardrailDecision.Phase phase) {
        return webClient.post()
                .uri(INPUT_PATH)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(GuardrailProtocol.EvaluationResponse.class)
                .timeout(policy.timeout())
                .map(response -> toDecision(response, phase))
                .onErrorResume(failure -> unavailable(context, policy, phase, failure));
    }

    /**
     * Decides what an unreachable guardrail service means.
     *
     * <p>Fail-closed by default. A control that stops being enforced the moment
     * its service is unhealthy is not a control — an outage becomes the cheapest
     * way around it, and the audit trail shows an unbroken run of allowed
     * requests. Fail-open exists because some low-risk use cases genuinely prefer
     * availability, but it is an explicit per-policy decision made in the control
     * plane, not something this service falls back to under load.
     */
    private Mono<GuardrailDecision> unavailable(ExecutionContext context, GuardrailPolicy policy,
                                                GuardrailDecision.Phase phase, Throwable failure) {
        if (policy.allowsTrafficWhenUnavailable()) {
            log.warn("guardrail service unavailable for request {}; policy fails open, allowing: {}",
                    context.requestId(), failure.toString());
            context.putMetadata("guardrail." + phase.name().toLowerCase(Locale.ROOT), "not_evaluated");
            return Mono.just(GuardrailDecision.notEvaluated(phase));
        }
        log.error("guardrail service unavailable for request {}; policy fails closed, blocking: {}",
                context.requestId(), failure.toString());
        return Mono.just(GuardrailDecision.block(phase, List.of(new GuardrailDecision.Finding(
                GuardrailPolicy.Check.CONTENT_POLICY,
                GuardrailDecision.Severity.CRITICAL,
                "guardrail checks could not be completed",
                "guardrail-service",
                1.0d))));
    }

    private GuardrailDecision toDecision(GuardrailProtocol.EvaluationResponse response,
                                         GuardrailDecision.Phase phase) {
        List<GuardrailDecision.Finding> findings = response.findings() == null ? List.of()
                : response.findings().stream().map(this::toFinding).filter(java.util.Objects::nonNull).toList();

        if (!response.allowed()) {
            return GuardrailDecision.block(phase, findings);
        }
        if (response.redacted() != null) {
            return GuardrailDecision.redact(phase, findings, response.redacted());
        }
        return findings.isEmpty()
                ? GuardrailDecision.allow(phase)
                : new GuardrailDecision(true, findings, null, phase, true);
    }

    /**
     * Maps a reported finding, dropping ones this version does not recognise.
     *
     * <p>Dropping rather than failing: the guardrail service ships new detectors
     * far more often than this service is released, and a finding from an unknown
     * detector on an <em>allowed</em> response must not turn into a 500. When the
     * service blocks, {@code allowed=false} already carries the decision — the
     * findings are explanation, not verdict.
     */
    private GuardrailDecision.Finding toFinding(GuardrailProtocol.Finding reported) {
        GuardrailPolicy.Check check;
        try {
            check = GuardrailPolicy.Check.valueOf(reported.check().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            log.debug("ignoring finding from unrecognised check '{}'", reported.check());
            return null;
        }
        GuardrailDecision.Severity severity;
        try {
            severity = GuardrailDecision.Severity.valueOf(
                    String.valueOf(reported.severity()).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            severity = GuardrailDecision.Severity.HIGH;
        }
        return new GuardrailDecision.Finding(check, severity, reported.message(),
                reported.detector(), reported.confidence());
    }

    private List<String> names(List<GuardrailPolicy.Check> checks) {
        return checks.stream().map(Enum::name).toList();
    }

    private List<String> contextTexts(RetrievedContext retrieved) {
        return retrieved.documents().stream()
                .map(RetrievedContext.RetrievedDocument::content)
                .toList();
    }
}
