package com.enterprise.ai.guardrail.common.spi;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;

/**
 * The plug-in contract every detector implements.
 *
 * <h2>What an implementation may assume</h2>
 *
 * <ul>
 *   <li>It is called only when the profile enabled its {@link #check()}.
 *   <li>The context is immutable and safe to read from any thread.
 *   <li>It may be called concurrently, on many requests, on the same instance.
 *       <strong>Implementations must be stateless or internally thread-safe.</strong>
 *       Detectors are singletons; a {@code Matcher} field is a race, not an
 *       optimisation.
 *   <li>Its result will be weighed against other detectors' and against policy.
 *       It proposes; it does not decide.
 * </ul>
 *
 * <h2>What an implementation must not do</h2>
 *
 * <ul>
 *   <li>Block. The pipeline runs on Reactor's schedulers; a detector that makes a
 *       blocking network call starves the event loop for every concurrent request.
 *       A detector needing remote inference implements
 *       {@link AsyncGuardrailRule} instead.
 *   <li>Throw to signal a finding. An exception means <em>the detector failed</em>,
 *       which the profile's failure mode handles; a finding is a returned result.
 *   <li>Put matched text in {@link GuardrailResult#message()}. The message reaches
 *       the caller, and echoing the offending span back is how a PII detector
 *       leaks the PII it just found into an error body and a log aggregator.
 * </ul>
 *
 * @see InputGuardrail
 * @see OutputGuardrail
 * @see AsyncGuardrailRule
 */
public interface GuardrailRule {

    /**
     * A stable identifier for this detector.
     *
     * <p>Appears in evidence, metrics and audit rows, so it outlives the class
     * name and must not be derived from it. Renaming a class should not orphan
     * three months of dashboards, and it will if this returns
     * {@code getClass().getSimpleName()}.
     */
    String id();

    /** Which check this detector answers. */
    GuardrailCheck check();

    /** Runs the detector. Must not block; must not throw to signal a finding. */
    GuardrailResult execute(GuardrailExecutionContext context);

    /** Whether this detector runs in {@code phase}. Defaults to what its check declares. */
    default boolean supports(Phase phase) {
        return check().appliesTo(phase);
    }

    /**
     * Execution order within a phase, ascending.
     *
     * <p>A hint, not a guarantee: the pipeline runs independent detectors
     * concurrently and only honours this where it must sequence. Cheap,
     * high-yield detectors go first so that a definite block is reached before
     * expensive checks are started — see {@code shortCircuit} in the pipeline.
     */
    default int order() {
        return 100;
    }

    /**
     * A human-readable description, surfaced by the capabilities endpoint.
     *
     * <p>Operators use that endpoint to work out which detectors a profile could
     * turn on, so the text should say what the detector catches, not how.
     */
    default String description() {
        return check().name() + " detector " + id();
    }
}
