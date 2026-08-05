package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import java.time.Duration;

/**
 * Receives one callback per execution stage, per request.
 *
 * <p>Exists so the orchestrator can be instrumented without knowing that
 * Micrometer or OpenTelemetry exist. The orchestrator's job is to run stages in
 * order; if it also opened spans and incremented counters it would need both
 * libraries on its classpath, and every test of the pipeline would need a meter
 * registry to construct one.
 *
 * <p>Implementations must not throw. An observer that fails would fail the
 * request it was only supposed to describe.
 */
public interface StageObserver {

    /** An observer that records nothing, for tests and for deployments with telemetry disabled. */
    StageObserver NO_OP = new StageObserver() {
    };

    /**
     * A stage is about to run.
     *
     * @return a token passed back to {@link #onStageCompleted} and
     *         {@link #onStageFailed}, for observers that need to hold a span
     */
    default Object onStageStarted(ExecutionContext context, String stage) {
        return null;
    }

    /** A stage finished normally. */
    default void onStageCompleted(ExecutionContext context, String stage, Duration duration, Object token) {
    }

    /** A stage failed. */
    default void onStageFailed(ExecutionContext context, String stage, Duration duration,
                               Throwable failure, Object token) {
    }

    /** A stage was skipped, e.g. retrieval on a request that did not ask for it. */
    default void onStageSkipped(ExecutionContext context, String stage, String reason) {
    }

    /** The whole request finished, successfully or not. */
    default void onRequestCompleted(ExecutionContext context, Duration duration, String outcome) {
    }
}
