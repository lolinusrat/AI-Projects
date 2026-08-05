package com.enterprise.ai.runtime.usage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.RuntimeServiceException;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.common.spi.UsageReporter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * Writes the usage ledger row and publishes the corresponding event.
 *
 * <p>Records <em>every</em> request that got as far as having an outcome —
 * successes, cache hits, guardrail blocks, budget refusals and gateway failures
 * alike. A ledger that only holds successes systematically understates what the
 * platform did, and the missing rows are precisely the traffic worth
 * investigating: nobody asks why the successful requests succeeded.
 *
 * <p>Never fails a request. The caller already has their answer by the time this
 * runs; refusing to return it because a ledger write failed would convert an
 * accounting problem into an availability one.
 */
public class DefaultUsageReporter implements UsageReporter {

    private static final Logger log = LoggerFactory.getLogger(DefaultUsageReporter.class);

    private final UsageLedgerStore store;
    private final RuntimeEventPublisher events;

    public DefaultUsageReporter(UsageLedgerStore store, RuntimeEventPublisher events) {
        this.store = store;
        this.events = events;
    }

    @Override
    public Mono<Void> record(ExecutionContext context, ChatOutcome outcome) {
        UsageRecord record = toRecord(context, outcome, UsageRecord.OUTCOME_SUCCESS);
        return store.append(record)
                .then(events.publish(toEvent(record, RuntimeEventPublisher.RuntimeEvent.REQUEST_COMPLETED)))
                .onErrorResume(failure -> swallow(context, failure));
    }

    @Override
    public Mono<Void> recordFailure(ExecutionContext context, String errorType, Throwable failure) {
        // The outcome is the error type rather than the exception's class name, so
        // the ledger uses the same vocabulary as the API. Grouping failures in a
        // report should not require knowing this service's Java package layout.
        String outcome = errorType != null ? errorType
                : (failure instanceof RuntimeServiceException typed ? typed.errorType() : "internal_error");

        // Usage and cost are whatever accumulated before the failure. A request
        // that failed output guardrails still consumed tokens, and dropping them
        // here is how a "free" failure mode appears in the spend report.
        UsageRecord record = toRecord(context, null, outcome);
        return store.append(record)
                .then(events.publish(toEvent(record, RuntimeEventPublisher.RuntimeEvent.REQUEST_FAILED)))
                .onErrorResume(problem -> swallow(context, problem));
    }

    private Mono<Void> swallow(ExecutionContext context, Throwable failure) {
        log.error("could not record usage for request {}: {}", context.requestId(), failure.toString());
        return Mono.empty();
    }

    private UsageRecord toRecord(ExecutionContext context, ChatOutcome outcome, String result) {
        PromptDefinition prompt = context.prompt().orElse(null);

        return new UsageRecord(
                context.requestId(),
                context.traceId(),
                context.clock().instant(),
                context.application(),
                context.useCase(),
                context.environment(),
                context.region(),
                context.tenant(),
                context.user(),
                prompt == null ? null : prompt.promptId(),
                prompt == null ? null : prompt.version(),
                context.policies().map(policies -> policies.modelProfile().name()).orElse(null),
                context.metadata().get("provider"),
                context.metadata().get("model"),
                context.tokenUsage().inputTokens(),
                context.tokenUsage().outputTokens(),
                context.tokenUsage().cachedInputTokens(),
                context.cost().totalCost(),
                context.cost().currency(),
                context.elapsed(),
                outcome != null && outcome.cached(),
                context.isStreaming(),
                outcome == null ? null : outcome.evaluationScore(),
                result);
    }

    private RuntimeEventPublisher.RuntimeEvent toEvent(UsageRecord record, String type) {
        Map<String, Object> attributes = new LinkedHashMap<>();
        // Null values are omitted rather than inserted. RuntimeEvent defensively
        // copies with Map.copyOf, which rejects nulls — and the fields most likely
        // to be null (provider, model, promptVersion) are exactly the ones absent
        // on the failure path, so inserting them would turn every early failure
        // into a NullPointerException while trying to record the failure.
        putIfPresent(attributes, "application", record.application());
        putIfPresent(attributes, "useCase", record.useCase());
        putIfPresent(attributes, "environment", record.environment());
        putIfPresent(attributes, "modelProfile", record.modelProfile());
        putIfPresent(attributes, "provider", record.provider());
        putIfPresent(attributes, "model", record.model());
        putIfPresent(attributes, "promptVersion", record.promptVersion());
        attributes.put("inputTokens", record.inputTokens());
        attributes.put("outputTokens", record.outputTokens());
        // A string, not a double: this figure feeds chargeback and JSON numbers
        // are doubles.
        attributes.put("cost", record.cost().toPlainString());
        attributes.put("currency", record.currency());
        attributes.put("latencyMillis", record.latency().toMillis());
        attributes.put("cached", record.cached());
        attributes.put("streamed", record.streamed());
        putIfPresent(attributes, "outcome", record.outcome());
        putIfPresent(attributes, "evaluationScore", record.evaluationScore());

        return new RuntimeEventPublisher.RuntimeEvent(type, record.requestId(), record.tenant(),
                record.occurredAt(), attributes);
    }

    private void putIfPresent(Map<String, Object> attributes, String key, Object value) {
        if (value != null) {
            attributes.put(key, value);
        }
    }
}
