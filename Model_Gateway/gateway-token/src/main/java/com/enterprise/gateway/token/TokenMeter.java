package com.enterprise.gateway.token;

import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.TokenUsage;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reconciles what a provider reported against what the request actually needed.
 *
 * <p>Adapters normalise each vendor's usage fields into {@link TokenUsage}. What
 * they cannot do is fill in a number the vendor never sent, and vendors omit
 * usage more often than is comfortable:
 *
 * <ul>
 *   <li>OpenAI's streaming API reports no usage at all unless
 *       {@code stream_options.include_usage} was set on the request.
 *   <li>Some OpenAI-compatible servers, including older vLLM builds, accept that
 *       option and ignore it.
 *   <li>Providers occasionally return usage on a failed generation with every
 *       field zeroed, even though tokens were consumed.
 * </ul>
 *
 * <p>Untreated, each of those makes a request cost exactly zero. That is not a
 * missing metric — it is a silent, systematic under-report of spend that grows
 * with whichever feature happens to hit the gap. The meter substitutes an
 * estimate and marks the result as estimated, so the number is present and its
 * provenance is honest.
 */
public class TokenMeter {

    /** Metadata key set on a response whose usage was estimated rather than reported. */
    public static final String ESTIMATED_FLAG = "gateway.usage.estimated";

    private static final Logger log = LoggerFactory.getLogger(TokenMeter.class);

    private final TokenEstimator estimator;

    public TokenMeter(TokenEstimator estimator) {
        this.estimator = Objects.requireNonNull(estimator, "estimator must not be null");
    }

    /**
     * Returns usable usage for a completed call.
     *
     * @param request  the request that was sent, for estimating the prompt side
     * @param response what the adapter produced
     * @return the provider's own figures when they are present, an estimate when they are not
     */
    public MeteredUsage meter(InferenceRequest request, ChatResponse response) {
        TokenUsage reported = response.usage();
        if (reported.totalTokens() > 0) {
            return new MeteredUsage(reported, false);
        }

        long promptTokens = estimator.estimatePromptTokens(request);
        long completionTokens = estimator.estimateText(response.text());
        log.debug("provider {} reported no usage for model {}; estimating {} in / {} out",
                response.providerId(), response.model(), promptTokens, completionTokens);

        return new MeteredUsage(TokenUsage.of(promptTokens, completionTokens), true);
    }

    /**
     * Returns usable usage for a completed stream.
     *
     * @param request        the request that was sent
     * @param reported       whatever usage arrived on the terminal chunk, possibly zero
     * @param accumulatedText the text actually delivered, for estimating the completion side
     */
    public MeteredUsage meterStream(InferenceRequest request, TokenUsage reported, String accumulatedText) {
        if (reported != null && reported.totalTokens() > 0) {
            return new MeteredUsage(reported, false);
        }
        return new MeteredUsage(
                TokenUsage.of(estimator.estimatePromptTokens(request), estimator.estimateText(accumulatedText)),
                true);
    }

    /**
     * The token budget to charge before a call is made.
     *
     * <p>Charged up front because a TPM limiter that only counted completed
     * requests would let an unbounded number start at once — which is precisely
     * the burst the limit exists to prevent. The reservation is an estimate; the
     * limiter reconciles it against the real figure afterwards.
     */
    public long reservationFor(InferenceRequest request, int maxOutputTokens) {
        return estimator.estimateContextTokens(request, maxOutputTokens);
    }

    /**
     * Usage together with whether it was measured or inferred.
     *
     * @param usage     the token counts
     * @param estimated whether they came from the gateway rather than the provider
     */
    public record MeteredUsage(TokenUsage usage, boolean estimated) {
    }
}
