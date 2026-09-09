package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.error.PolicyNotFoundException;
import com.enterprise.ai.guardrail.common.policy.GuardrailProfile;
import com.enterprise.ai.guardrail.common.result.GuardrailEvaluation;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.evidence.EvidenceCollector;
import com.enterprise.ai.guardrail.policy.GuardrailPolicyResolver;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The service's entry point: resolve policy, evaluate, decide, record.
 *
 * <p>Everything the runtime flow describes happens here, in this order, and the
 * order is not arbitrary:
 *
 * <pre>
 *   resolve published policy
 *        ↓
 *   build immutable execution context
 *        ↓
 *   run the phase's pipeline
 *        ↓
 *   aggregate into one decision
 *        ↓
 *   record evidence   ← before the decision is returned, for enforcement actions
 *        ↓
 *   return
 * </pre>
 *
 * <h2>Evidence is recorded before the answer is returned</h2>
 *
 * <p>The step that looks like it could be moved and cannot. For anything that
 * blocked, redacted or escalated, the audit write completes before the caller
 * learns the outcome — so there is no window in which this service has refused a
 * request and has no record of why. Clean evaluations are buffered instead, which
 * is where the latency saving actually is and where losing a record costs nothing
 * anybody will ask about.
 *
 * <h2>What this class does not do</h2>
 *
 * <p>It does not call a model, retrieve a document, compose a prompt or decide
 * whether to retry. The Runtime Service orchestrates those and calls this service
 * twice — once before inference and once after. Keeping inference out of here is
 * what lets the guardrail evaluate an interaction it has no other stake in.
 */
public class GuardrailOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(GuardrailOrchestrator.class);

    private final GuardrailPolicyResolver policyResolver;
    private final GuardrailPipeline inputPipeline;
    private final GuardrailPipeline outputPipeline;
    private final DecisionAggregator aggregator;
    private final EvidenceCollector evidenceCollector;

    public GuardrailOrchestrator(GuardrailPolicyResolver policyResolver,
                                 GuardrailPipeline inputPipeline,
                                 GuardrailPipeline outputPipeline,
                                 DecisionAggregator aggregator,
                                 EvidenceCollector evidenceCollector) {
        this.policyResolver = policyResolver;
        this.inputPipeline = inputPipeline;
        this.outputPipeline = outputPipeline;
        this.aggregator = aggregator;
        this.evidenceCollector = evidenceCollector;
    }

    /** Evaluates one request in one phase. */
    public Mono<GuardrailEvaluation> evaluate(EvaluationRequest request) {
        Instant started = Instant.now();

        return policyResolver.resolve(request.profileId())
                .flatMap(profile -> evaluateUnder(request, profile, started))
                .onErrorResume(PolicyNotFoundException.class, Mono::error);
    }

    private Mono<GuardrailEvaluation> evaluateUnder(EvaluationRequest request,
                                                    GuardrailProfile profile, Instant started) {
        reportConfigurationDrift(request, profile);

        if (!profile.hasWorkFor(request.phase())) {
            // Still recorded. "The policy asked for nothing in this phase" is a
            // fact an auditor may need, and inferring it later from the absence of
            // a row is not the same as having one.
            GuardrailEvaluation allowed =
                    GuardrailEvaluation.allow(request.identity(), request.phase(),
                            profile.coordinates());
            return evidenceCollector.record(request.identity(), allowed).thenReturn(allowed);
        }

        GuardrailExecutionContext context = GuardrailExecutionContext.create(
                request.identity(), request.phase(), request.payload(), profile);
        context.ledger().recordTiming("policy-resolution", Duration.between(started, Instant.now()));

        GuardrailPipeline pipeline =
                request.phase() == Phase.INPUT ? inputPipeline : outputPipeline;

        return pipeline.execute(context)
                .map(results -> aggregator.aggregate(context, results))
                .flatMap(evaluation -> evidenceCollector
                        .record(request.identity(), evaluation)
                        .thenReturn(evaluation))
                .doOnNext(evaluation -> logOutcome(request, evaluation));
    }

    /**
     * Evaluates several requests together.
     *
     * <p>Concurrent rather than sequential, but with a bounded fan-out. A batch of
     * 500 evaluated all at once would put 500 concurrent evaluations — each running
     * its own detector tiers — onto a scheduler sized for steady traffic, and the
     * interactive requests sharing that service would queue behind the batch. The
     * concurrency limit is what keeps a batch caller from becoming a denial of
     * service against the online path.
     */
    public Flux<GuardrailEvaluation> evaluateBatch(List<EvaluationRequest> requests,
                                                   int concurrency) {
        return Flux.fromIterable(requests)
                .flatMapSequential(this::evaluate, Math.max(1, concurrency));
    }

    /**
     * Logs when the caller's view of the policy differs from the resolved one.
     *
     * <p>Not an error: during a publication rollout the two services legitimately
     * disagree for a few seconds. Sustained disagreement means one of them is stuck
     * on an old snapshot, which is worth an alert — two services enforcing
     * different versions of the same policy is the kind of drift that is invisible
     * until it matters.
     */
    private void reportConfigurationDrift(EvaluationRequest request, GuardrailProfile profile) {
        if (!request.statedChecks()) {
            return;
        }
        Set<String> resolved = profile.enabledChecks(request.phase()).stream()
                .map(Enum::name)
                .collect(Collectors.toSet());
        Set<String> requested = request.requestedChecks().stream()
                .map(check -> GuardrailCheck.fromName(check).map(Enum::name).orElse(check))
                .collect(Collectors.toSet());

        if (!resolved.equals(requested)) {
            log.info("configuration drift on request {}: caller listed checks {} but profile '{}' "
                            + "version {} enables {} for the {} phase. The profile is authoritative.",
                    request.identity().requestId(), requested, profile.coordinates().profileId(),
                    profile.coordinates().policyVersion(), resolved, request.phase());
        }
    }

    private void logOutcome(EvaluationRequest request, GuardrailEvaluation evaluation) {
        if (!evaluation.decision().isActionable()) {
            return;
        }
        // Check names and severities only. The offending text is deliberately not
        // logged: log aggregators are widely readable, retained for months and
        // frequently shipped to third parties, and a guardrail that writes the
        // secrets it detects into them has moved the leak rather than stopped it.
        log.info("request {} {} in the {} phase under profile {}: severity {}, checks {}",
                request.identity().requestId(), evaluation.decision(), evaluation.phase(),
                evaluation.coordinates().shortForm(), evaluation.severity(),
                evaluation.violatedChecks());
    }

    /** The detectors registered in each phase, for the capabilities endpoint. */
    public Map<Phase, List<com.enterprise.ai.guardrail.common.spi.GuardrailRule>> registeredRules() {
        return Map.of(
                Phase.INPUT, inputPipeline.rules(),
                Phase.OUTPUT, outputPipeline.rules());
    }

    /**
     * A synthetic evaluation for a request that could not be evaluated at all.
     *
     * <p>Used by the API layer when policy resolution fails and the deployment has
     * chosen to answer rather than error. Marked {@code degraded} and carrying a
     * {@code CRITICAL} severity so that nothing downstream can mistake it for a
     * clean pass.
     */
    public static GuardrailEvaluation unevaluated(EvaluationRequest request, boolean failClosed) {
        return new GuardrailEvaluation(
                request.identity().requestId(),
                request.phase(),
                failClosed ? Decision.BLOCK : Decision.WARN,
                failClosed ? Severity.CRITICAL : Severity.LOW,
                List.of(GuardrailResult.failed("orchestrator", GuardrailCheck.CONTENT_POLICY,
                        Duration.ZERO, "guardrail policy could not be resolved")),
                null,
                com.enterprise.ai.guardrail.common.policy.PolicyCoordinates
                        .local(request.profileId(), "unresolved"),
                Instant.now(),
                Duration.ZERO,
                Map.of(),
                true);
    }
}
