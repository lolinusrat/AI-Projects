package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.AsyncGuardrailRule;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Runs one detector safely.
 *
 * <p>Every detector in the service goes through here, and it exists so that the
 * three ways a detector can misbehave are handled once, correctly, rather than
 * eleven times with subtle differences.
 *
 * <h2>A detector must not be able to break the pipeline</h2>
 *
 * <ul>
 *   <li><strong>Throwing.</strong> Caught and converted to a failed result. One
 *       detector with a bug must not deny a tenant the eleven checks that work.
 *   <li><strong>Hanging.</strong> Bounded by the check's budget. Without it, a
 *       detector waiting on a slow dependency holds the request until the Runtime
 *       Service's own timeout fires, turning a guardrail's problem into an
 *       unexplained upstream failure.
 *   <li><strong>Blocking.</strong> Synchronous detectors are lifted onto a
 *       bounded-elastic scheduler rather than run on the event loop. Cheap regex
 *       work would be fine inline, but this is an SPI — a plug-in someone else
 *       wrote may read a file or call a service, and one blocking call on an
 *       event-loop thread degrades every concurrent request on that thread.
 * </ul>
 *
 * <h2>Failure is recorded, never swallowed</h2>
 *
 * <p>A failed or timed-out detector produces a result carrying that status, not an
 * absence and not a clean pass. The distinction is the whole point: the aggregator
 * reads it and applies the profile's failure mode, so a fail-closed profile blocks
 * on a detector that did not run. Returning "clean" here would convert every crash
 * into a silent allow — the single most dangerous bug this service could have,
 * because it fails safe-looking.
 */
public class RuleExecutor {

    private static final Logger log = LoggerFactory.getLogger(RuleExecutor.class);

    private final Scheduler scheduler;

    public RuleExecutor() {
        this(Schedulers.boundedElastic());
    }

    public RuleExecutor(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** Runs {@code rule}, never erroring. */
    public Mono<GuardrailResult> execute(GuardrailRule rule, GuardrailExecutionContext context) {
        Duration budget = context.budgetFor(rule.check());

        if (budget.isZero() || budget.isNegative()) {
            // The request spent its budget before this detector started. Reported
            // as a timeout rather than skipped: the profile asked for this check
            // and it did not run, which a fail-closed profile must treat as a
            // failure rather than as a check it never wanted.
            return Mono.just(GuardrailResult.timedOut(rule.id(), rule.check(), budget));
        }

        return invoke(rule, context)
                .timeout(budget, Mono.fromSupplier(() -> {
                    log.warn("guardrail '{}' exceeded its {}ms budget on request {}",
                            rule.id(), budget.toMillis(), context.requestId());
                    return GuardrailResult.timedOut(rule.id(), rule.check(), budget);
                }))
                .onErrorResume(failure -> {
                    log.error("guardrail '{}' failed on request {}: {}",
                            rule.id(), context.requestId(), failure.toString());
                    return Mono.just(GuardrailResult.failed(rule.id(), rule.check(), budget,
                            "the detector failed to complete"));
                });
    }

    private Mono<GuardrailResult> invoke(GuardrailRule rule, GuardrailExecutionContext context) {
        if (rule instanceof AsyncGuardrailRule async) {
            // Already non-blocking by contract, and deferred so that an exception
            // thrown while *assembling* the Mono is caught by the error handler
            // above rather than propagating out of this method synchronously.
            return Mono.defer(() -> async.evaluateAsync(context));
        }
        return Mono.fromCallable(() -> rule.execute(context)).subscribeOn(scheduler);
    }
}
