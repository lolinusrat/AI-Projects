package com.enterprise.ai.runtime.orchestration;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import reactor.core.publisher.Mono;

/**
 * One step of the pre-inference pipeline.
 *
 * <p>Every stage has the same shape — take the context, do one thing, write the
 * result back — which is what lets the orchestrator time, trace and sequence all
 * of them without knowing what any of them does.
 *
 * <p>Only pre-inference work is modelled this way. Post-inference steps take the
 * generated output as an argument and are handled by
 * {@link PostInferenceProcessor}; forcing them into this interface would mean
 * smuggling the output through the context and pretending the two phases are
 * symmetric when they are not.
 *
 * <h2>Ordering</h2>
 *
 * <p>Order is declared as a number on the stage rather than through annotations
 * or bean declaration order. The sequence is a correctness property — resolving
 * policy before the prompt would mean resolving it against a profile that is not
 * yet known, and checking the budget before composition would price a prompt
 * that does not exist yet — so it is stated explicitly, in one place, and
 * asserted by a test.
 */
public interface ExecutionStage {

    /**
     * Pin the configuration version. First, so every later stage resolves against
     * one version and a mid-request publication cannot be observed as a mixture.
     */
    int ORDER_CONFIGURATION_PIN = 50;

    /** Resolve the approved prompt version. Nothing can be decided before this. */
    int ORDER_PROMPT_RESOLUTION = 100;

    /** Resolve every policy, as one consistent set, now that the profile is known. */
    int ORDER_POLICY_RESOLUTION = 200;

    /** Retrieve context. Before composition, because composition merges it in. */
    int ORDER_RETRIEVAL = 300;

    /** Compose the final prompt. */
    int ORDER_COMPOSITION = 400;

    /**
     * Look up the response cache.
     *
     * <p>After composition, not before: the cache key includes the retrieved-set
     * fingerprint and the resolved prompt version, neither of which exists
     * earlier. A cache checked before resolution is a cache that cannot tell two
     * different prompts apart.
     */
    int ORDER_CACHE_LOOKUP = 500;

    /** Check the prompt before it costs anything. */
    int ORDER_INPUT_GUARDRAILS = 600;

    /** Enforce spend ceilings. After guardrails: a blocked prompt should not consume budget checks. */
    int ORDER_BUDGET = 700;

    /** Obtain human approval. Last, so a reviewer is only asked about requests that would otherwise run. */
    int ORDER_APPROVAL = 800;

    /** The name used in metrics, spans and timings. Stable; dashboards key on it. */
    String name();

    /** Position in the pipeline. */
    int order();

    /**
     * Runs the stage.
     *
     * @param context the request in flight
     * @return completes when the stage has written its result to the context
     */
    Mono<Void> execute(ExecutionContext context);

    /**
     * Whether this stage applies to this request.
     *
     * <p>A stage that does not apply is recorded as skipped rather than silently
     * omitted — a stage that stops appearing in telemetry looks identical to one
     * that was never configured.
     */
    default boolean appliesTo(ExecutionContext context) {
        return true;
    }
}
