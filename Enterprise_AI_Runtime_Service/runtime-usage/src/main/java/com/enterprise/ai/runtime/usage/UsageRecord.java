package com.enterprise.ai.runtime.usage;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/**
 * One row of the usage ledger.
 *
 * <p>The record chargeback settles against, and the answer to "who spent this,
 * on what, and was it any good". Every field exists because some question needs
 * it later:
 *
 * <ul>
 *   <li>{@code application}, {@code useCase}, {@code tenant} — attribution, which
 *       is the entire reason this service exists rather than teams calling vendors
 *       directly</li>
 *   <li>{@code promptVersion} — why an answer from three months ago looked the way
 *       it did, after the prompt has been revised twice</li>
 *   <li>{@code provider}, {@code model} — what a profile actually resolved to on
 *       the day, after the profile has since been repointed</li>
 *   <li>{@code cached} — the saving, which is invisible if cache hits are simply
 *       not recorded</li>
 *   <li>{@code outcome} — so failures are counted, not silently missing</li>
 * </ul>
 *
 * @param requestId       unique to this invocation
 * @param traceId         ties the row to the distributed trace
 * @param occurredAt      when the request completed
 * @param application     calling application
 * @param useCase         what the call was for
 * @param environment     deployment environment
 * @param region          deployment region
 * @param tenant          who is charged
 * @param userId          end user, when known
 * @param promptId        prompt reference, or {@code inline}
 * @param promptVersion   the approved version that ran
 * @param modelProfile    the profile that was executed
 * @param provider        provider the gateway selected
 * @param model           model the gateway selected
 * @param inputTokens     prompt tokens as the gateway reported them
 * @param outputTokens    generated tokens
 * @param cachedTokens    prompt tokens served from the provider's cache
 * @param cost            total cost
 * @param currency        ISO 4217 code
 * @param latency         end-to-end duration measured by this service
 * @param cached          whether the response came from the runtime's cache
 * @param streamed        whether it was served on the streaming endpoint
 * @param evaluationScore synchronous evaluation score, when one was produced
 * @param outcome         {@code success} or the error type that ended it
 */
public record UsageRecord(
        String requestId,
        String traceId,
        Instant occurredAt,
        String application,
        String useCase,
        String environment,
        String region,
        String tenant,
        String userId,
        String promptId,
        String promptVersion,
        String modelProfile,
        String provider,
        String model,
        long inputTokens,
        long outputTokens,
        long cachedTokens,
        BigDecimal cost,
        String currency,
        Duration latency,
        boolean cached,
        boolean streamed,
        Double evaluationScore,
        String outcome) {

    /** The outcome recorded for a request that completed normally. */
    public static final String OUTCOME_SUCCESS = "success";

    public long totalTokens() {
        return inputTokens + outputTokens;
    }

    public boolean isFailure() {
        return !OUTCOME_SUCCESS.equals(outcome);
    }
}
