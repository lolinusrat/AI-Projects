package com.enterprise.ai.runtime.retrieval;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.RetrievalException;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext.RetrievedDocument;
import com.enterprise.ai.runtime.common.spi.ContextBuilder;
import com.enterprise.ai.runtime.common.spi.Retriever;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Runs retrieval, merges what comes back, and trims it to fit the context window.
 *
 * <p>Retrieval strategy is a matter of which {@link Retriever} beans exist: none
 * means no retrieval, one means single-strategy, several means hybrid — and the
 * hybrid case is handled by {@link ReciprocalRankFusion} rather than by
 * concatenating lists and hoping the scores are comparable. Adding GraphRAG to a
 * deployment is a new bean, not a change to this class.
 *
 * <p>The token budget is the part that is easy to skip and expensive to omit.
 * Handing the gateway more context than the profile's window buys a provider-side
 * rejection at the very end of the pipeline — after every guardrail, policy check
 * and approval has already been paid for.
 */
public class DefaultContextBuilder implements ContextBuilder {

    private static final Logger log = LoggerFactory.getLogger(DefaultContextBuilder.class);

    /**
     * Slack left in the context window.
     *
     * <p>Token estimation is approximate and provider chat formats add framing
     * this service cannot see. Filling the window to the last estimated token is
     * how a request that "fits" gets rejected for being 40 tokens too long.
     */
    private static final double WINDOW_RESERVE = 0.10d;

    private final List<Retriever> retrievers;
    private final ReciprocalRankFusion fusion;
    private final TokenEstimator tokenEstimator;
    private final RuntimeRetrievalProperties properties;

    public DefaultContextBuilder(List<Retriever> retrievers, ReciprocalRankFusion fusion,
                                 TokenEstimator tokenEstimator, RuntimeRetrievalProperties properties) {
        this.retrievers = List.copyOf(retrievers);
        this.fusion = fusion;
        this.tokenEstimator = tokenEstimator;
        this.properties = properties;
    }

    @Override
    public Mono<RetrievedContext> build(ExecutionContext context) {
        ChatInvocation.RetrievalOptions options = context.invocation().retrieval();
        if (!options.enabled()) {
            return Mono.just(RetrievedContext.EMPTY);
        }

        List<Retriever> applicable = retrievers.stream()
                .filter(retriever -> retriever.supports(context))
                .toList();
        if (applicable.isEmpty()) {
            // Asked for retrieval, and there is nothing configured to retrieve
            // from. Loud enough to find in a log, quiet enough not to fail a
            // request that may well be answerable without context.
            log.warn("retrieval requested for request {} but no retriever is configured",
                    context.requestId());
            context.putMetadata("retrieval", "unavailable");
            return Mono.just(RetrievedContext.EMPTY);
        }

        int topK = effectiveTopK(options);

        return Flux.fromIterable(applicable)
                // Concurrent rather than sequential: with two corpora, sequential
                // retrieval makes every RAG request as slow as the sum of them.
                .flatMap(retriever -> retriever.retrieve(context, topK)
                        .collectList()
                        .onErrorResume(failure -> handleRetrieverFailure(context, retriever, failure)))
                .collectList()
                .map(rankings -> assemble(context, rankings, applicable));
    }

    private Mono<List<RetrievedDocument>> handleRetrieverFailure(ExecutionContext context,
                                                                 Retriever retriever, Throwable failure) {
        if (properties.isFailOnError()) {
            return Mono.error(new RetrievalException(retriever.strategy(), failure.toString(), true, failure));
        }
        // Degrading to a partial context is right for a best-effort assistant and
        // wrong for a citation-required use case. That is a policy call, which is
        // why it is a setting rather than a decision made here.
        log.warn("retriever {} failed for request {}, continuing without it: {}",
                retriever.strategy(), context.requestId(), failure.toString());
        context.putMetadata("retrieval.degraded", retriever.strategy());
        return Mono.just(List.of());
    }

    private RetrievedContext assemble(ExecutionContext context, List<List<RetrievedDocument>> rankings,
                                      List<Retriever> applicable) {
        List<RetrievedDocument> merged = rankings.size() == 1
                ? rankings.get(0)
                : fusion.fuse(rankings);

        if (merged.isEmpty()) {
            return new RetrievedContext(List.of(), 0, false, strategyName(applicable));
        }

        int budget = contextBudget(context);
        List<RetrievedDocument> kept = new ArrayList<>();
        int used = 0;
        boolean truncated = false;

        for (RetrievedDocument document : merged) {
            int cost = tokenEstimator.estimate(document.content());
            if (used + cost > budget) {
                // Stop at the first document that does not fit rather than skipping
                // it and trying the next. Relevance is ordered; packing the window
                // with whatever happens to be small reorders it by size.
                truncated = true;
                break;
            }
            kept.add(document);
            used += cost;
        }

        if (truncated) {
            context.putMetadata("retrieval.truncated", String.valueOf(merged.size() - kept.size()));
        }
        return new RetrievedContext(kept, used, truncated, strategyName(applicable));
    }

    /**
     * How many context tokens are available after the prompt and the reserved
     * output allowance.
     */
    private int contextBudget(ExecutionContext context) {
        ModelProfile profile = context.requirePolicies().modelProfile();
        int window = profile.contextWindowTokens();
        int output = profile.effectiveMaxOutputTokens(context.invocation().maxOutputTokens());

        // Composition has not run yet — it needs this result — so the prompt is
        // estimated from the template and history rather than from the composed text.
        int promptTokens = context.prompt()
                .map(definition -> tokenEstimator.estimate(definition.systemTemplate())
                        + tokenEstimator.estimate(definition.userTemplate()))
                .orElse(0)
                + tokenEstimator.estimatePrompt(null, context.invocation().history());

        int available = (int) ((window - output - promptTokens) * (1.0d - WINDOW_RESERVE));

        Integer promptCeiling = context.prompt().map(definition -> definition.maxContextTokens()).orElse(null);
        if (promptCeiling != null) {
            available = Math.min(available, promptCeiling);
        }
        return Math.max(available, 0);
    }

    private int effectiveTopK(ChatInvocation.RetrievalOptions options) {
        int requested = options.topK() == null ? properties.getDefaultTopK() : options.topK();
        return Math.max(1, Math.min(requested, properties.getMaximumTopK()));
    }

    private String strategyName(List<Retriever> applicable) {
        return applicable.size() == 1
                ? applicable.get(0).strategy()
                : "hybrid(" + String.join("+", applicable.stream().map(Retriever::strategy).toList()) + ")";
    }
}
