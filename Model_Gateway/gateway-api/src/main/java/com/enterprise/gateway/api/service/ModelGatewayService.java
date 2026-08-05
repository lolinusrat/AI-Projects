package com.enterprise.gateway.api.service;

import com.enterprise.gateway.api.config.GatewayProperties;
import com.enterprise.gateway.api.ledger.UsageLedger;
import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.auth.VendorCredentialStore;
import com.enterprise.gateway.common.error.GatewayException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.CostEstimate;
import com.enterprise.gateway.common.model.EmbeddingRequest;
import com.enterprise.gateway.common.model.EmbeddingResponse;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.InferenceResponse;
import com.enterprise.gateway.common.model.RoutingAttempt;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import com.enterprise.gateway.common.model.ToolRequest;
import com.enterprise.gateway.common.model.ToolResponse;
import com.enterprise.gateway.observability.GatewayMetrics;
import com.enterprise.gateway.provider.spi.EmbeddingCall;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.enterprise.gateway.ratelimit.LimitSpec;
import com.enterprise.gateway.ratelimit.RateLimitLease;
import com.enterprise.gateway.ratelimit.RateLimitManager;
import com.enterprise.gateway.routing.ModelFailoverService;
import com.enterprise.gateway.routing.ModelResolver;
import com.enterprise.gateway.routing.ProviderRouter;
import com.enterprise.gateway.routing.ResolvedTarget;
import com.enterprise.gateway.routing.RoutingPolicy;
import com.enterprise.gateway.token.CostCalculator;
import com.enterprise.gateway.token.TokenMeter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The request pipeline. Everything the gateway does to a request, in order.
 *
 * <p>Validate, resolve, route, admit, rate limit, dispatch, meter, price,
 * record. Each of those is a collaborator with its own module; this class owns
 * only the sequence and the wiring between them. Keeping it that way is what
 * makes the ordering reviewable — the interesting decisions are all about what
 * happens before what, and that is visible here in one place rather than
 * distributed across the components that implement each step.
 *
 * <p>Two orderings carry most of the design:
 *
 * <ul>
 *   <li><strong>Capability and context-window checks run per candidate</strong>,
 *       inside the failover loop rather than before it. A prompt too long for
 *       the first model may fit the second, and hoisting the check out would
 *       reject a request that a valid route could have served.
 *   <li><strong>Rate limits are taken after the target is chosen</strong>, since
 *       they belong to a deployment. Taking them earlier would charge the wrong
 *       deployment's budget when failover moved the request.
 * </ul>
 */
public class ModelGatewayService {

    private static final Logger log = LoggerFactory.getLogger(ModelGatewayService.class);

    private final ModelResolver modelResolver;
    private final ProviderRouter router;
    private final ModelFailoverService failover;
    private final AdmissionController admission;
    private final VendorCredentialStore credentialStore;
    private final RateLimitManager rateLimits;
    private final TokenMeter tokenMeter;
    private final CostCalculator costCalculator;
    private final GatewayMetrics metrics;
    private final UsageLedger ledger;
    private final GatewayProperties properties;

    public ModelGatewayService(ModelResolver modelResolver,
                               ProviderRouter router,
                               ModelFailoverService failover,
                               AdmissionController admission,
                               VendorCredentialStore credentialStore,
                               RateLimitManager rateLimits,
                               TokenMeter tokenMeter,
                               CostCalculator costCalculator,
                               GatewayMetrics metrics,
                               UsageLedger ledger,
                               GatewayProperties properties) {
        this.modelResolver = modelResolver;
        this.router = router;
        this.failover = failover;
        this.admission = admission;
        this.credentialStore = credentialStore;
        this.rateLimits = rateLimits;
        this.tokenMeter = tokenMeter;
        this.costCalculator = costCalculator;
        this.metrics = metrics;
        this.ledger = ledger;
        this.properties = properties;
    }

    // ------------------------------------------------------------------ chat

    /** Executes a blocking completion. */
    public Mono<InferenceResponse> chat(InferenceRequest request) {
        long startedAt = System.nanoTime();

        return Mono.fromCallable(() -> plan(request))
                .flatMap(plan -> failover.execute(plan.ordered(), plan.policy(),
                        target -> executeChat(request, target)))
                .map(outcome -> assemble(request, outcome, startedAt))
                .flatMap(response -> ledger.record(request, response).thenReturn(response))
                .doOnSuccess(response -> recordSuccess(request, response))
                .doOnError(error -> recordFailure(request, error, startedAt));
    }

    private Mono<ChatResponse> executeChat(InferenceRequest request, ResolvedTarget target) {
        return admit(request, target)
                .flatMap(admitted -> target.provider()
                        .chat(new ProviderCall(request, target.deployment(), target.model(),
                                admitted.credential(), target.capabilities()))
                        .flatMap(response -> admitted.lease()
                                .settle(response.usage().totalTokens())
                                .thenReturn(response))
                        .doOnError(error -> admitted.lease().release())
                        .doOnCancel(() -> admitted.lease().release()));
    }

    // ---------------------------------------------------------------- stream

    /**
     * Executes a streamed completion.
     *
     * <p>Cost is attached to the terminal chunk here rather than in the adapter,
     * for the same reason it is attached to a blocking response here: an adapter
     * has no access to the price catalog, and giving seven of them one would be
     * seven opportunities to price a token differently.
     */
    public Flux<StreamChunk> stream(InferenceRequest request) {
        long startedAt = System.nanoTime();
        List<RoutingAttempt> trail = new ArrayList<>();
        AtomicReference<ResolvedTarget> served = new AtomicReference<>();
        StringBuilder delivered = new StringBuilder();

        return Mono.fromCallable(() -> plan(request))
                .flatMapMany(plan -> failover.executeStream(plan.ordered(), plan.policy(),
                        target -> {
                            served.set(target);
                            return executeStream(request, target);
                        }, trail))
                .map(chunk -> priceTerminalChunk(request, chunk, served.get(), delivered))
                .doOnNext(chunk -> {
                    if (chunk.type() == StreamChunk.Type.TEXT_DELTA && chunk.textDelta() != null) {
                        delivered.append(chunk.textDelta());
                    }
                })
                .doOnComplete(() -> {
                    ResolvedTarget target = served.get();
                    if (target != null) {
                        metrics.recordStream(target.providerId(), target.model(), elapsed(startedAt));
                    }
                })
                .doOnError(error -> recordFailure(request, error, startedAt));
    }

    private Flux<StreamChunk> executeStream(InferenceRequest request, ResolvedTarget target) {
        return admit(request, target)
                .flatMapMany(admitted -> target.provider()
                        .stream(new ProviderCall(request, target.deployment(), target.model(),
                                admitted.credential(), target.capabilities()))
                        .doFinally(signal -> admitted.lease().release()));
    }

    /**
     * Attaches usage and cost to the terminal chunk.
     *
     * <p>Also the point at which a provider that reported no usage gets an
     * estimate substituted, using the text actually delivered. Without it, every
     * stream from such a provider costs zero — a silent under-report that grows
     * with however much traffic streams.
     */
    private StreamChunk priceTerminalChunk(InferenceRequest request, StreamChunk chunk,
                                           ResolvedTarget target, StringBuilder delivered) {
        if (chunk.type() != StreamChunk.Type.MESSAGE_COMPLETE || target == null) {
            return chunk;
        }
        TokenMeter.MeteredUsage metered =
                tokenMeter.meterStream(request, chunk.usage(), delivered.toString());

        if (metered.estimated()) {
            metrics.recordEstimatedUsage(target.providerId(), target.model());
        }
        CostEstimate cost = costCalculator.calculate(target.providerId(), target.model(), metered.usage());

        metrics.recordTokens(target.providerId(), target.model(), metered.usage());
        metrics.recordCost(cost);

        return StreamChunk.complete(metered.usage(), cost, chunk.finishReason());
    }

    // ------------------------------------------------------------ embeddings

    /** Produces embeddings. */
    public Mono<EmbeddingResponse> embeddings(EmbeddingRequest request) {
        long startedAt = System.nanoTime();

        return Mono.fromCallable(() -> modelResolver.resolveEmbedding(
                        request.modelProfile(), request.attribution().region()))
                .flatMap(candidates -> {
                    RoutingPolicy policy = modelResolver.policyFor(request.modelProfile());
                    List<ResolvedTarget> ordered = router.route(candidates, policy, 0, 0);
                    return failover.execute(ordered, policy, target -> executeEmbedding(request, target));
                })
                .map(outcome -> priceEmbedding(outcome.result(), outcome.target(), startedAt));
    }

    private Mono<EmbeddingResponse> executeEmbedding(EmbeddingRequest request, ResolvedTarget target) {
        return credentialStore.credentialFor(target.deployment().credential(),
                        target.providerId(), target.deploymentId())
                .flatMap(credential -> target.provider().embeddings(new EmbeddingCall(
                        request, target.deployment(), target.model(), credential, target.capabilities())));
    }

    private EmbeddingResponse priceEmbedding(EmbeddingResponse response, ResolvedTarget target, long startedAt) {
        CostEstimate cost = costCalculator.calculate(target.providerId(), target.model(), response.usage());
        metrics.recordTokens(target.providerId(), target.model(), response.usage());
        metrics.recordCost(cost);

        return new EmbeddingResponse(response.requestId(), response.vectors(), response.modelProfile(),
                response.providerId(), response.model(), response.usage(), cost, elapsed(startedAt));
    }

    // ----------------------------------------------------------------- tools

    /**
     * Runs a tool-selection request.
     *
     * <p>Delegates to {@link #chat} rather than taking its own path through the
     * provider, so tool requests get the same routing, admission, accounting and
     * failover as everything else. A parallel path would be a second, less
     * exercised implementation of all of that.
     */
    public Mono<ToolResponse> tools(ToolRequest request) {
        return chat(request.toInferenceRequest()).map(ToolResponse::from);
    }

    // ------------------------------------------------------------- internals

    /**
     * Validates, resolves and orders — everything decided before the first
     * provider call. Synchronous and cheap: it touches only in-memory catalogs.
     */
    private Plan plan(InferenceRequest request) {
        admission.validate(request);

        List<ResolvedTarget> candidates = modelResolver.resolve(request);
        RoutingPolicy policy = modelResolver.policyFor(request.modelProfile());

        long estimatedInput = tokenMeter.reservationFor(request, 0);
        long estimatedOutput = request.parameters().maxOutputTokens() == null
                ? 512 : request.parameters().maxOutputTokens();

        List<ResolvedTarget> ordered = router.route(candidates, policy, estimatedInput, estimatedOutput);
        return new Plan(ordered, policy);
    }

    /**
     * Runs the per-target checks and takes the budget.
     *
     * <p>Order matters: capability and context-window checks come first because
     * they are free and a failure means this candidate is unusable, and taking a
     * rate-limit token before discovering that would spend budget on a call that
     * was never going to happen.
     */
    private Mono<Admitted> admit(InferenceRequest request, ResolvedTarget target) {
        return Mono.fromRunnable(() -> admission.validateAgainstTarget(request, target))
                .then(credentialStore.credentialFor(target.deployment().credential(),
                        target.providerId(), target.deploymentId()))
                .flatMap(credential -> {
                    long reservation = admission.tokenReservation(request, target);
                    return rateLimits.acquire(limitSpecFor(target), quotaFor(request), reservation)
                            .doOnError(error -> {
                                if (error instanceof GatewayException gatewayError) {
                                    metrics.recordRateLimited(gatewayError.errorCode().wireType(),
                                            target.deploymentId());
                                }
                            })
                            .map(lease -> new Admitted(credential, lease));
                });
    }

    private LimitSpec limitSpecFor(ResolvedTarget target) {
        var limits = target.deployment().rateLimits();
        return new LimitSpec(target.deployment().qualifiedId(),
                limits.requestsPerMinute(), limits.tokensPerMinute(), limits.maxConcurrent());
    }

    private LimitSpec quotaFor(InferenceRequest request) {
        String scope = request.attribution().quotaScope();
        GatewayProperties.Quota quota = properties.quotaFor(scope);
        return new LimitSpec(scope, quota.requestsPerMinute(), quota.tokensPerMinute(), 0);
    }

    /** Turns an adapter response into the gateway response, adding usage reconciliation and cost. */
    private InferenceResponse assemble(InferenceRequest request,
                                       ModelFailoverService.Outcome<ChatResponse> outcome,
                                       long startedAt) {
        ChatResponse response = outcome.result();
        ResolvedTarget target = outcome.target();

        TokenMeter.MeteredUsage metered = tokenMeter.meter(request, response);
        CostEstimate cost = costCalculator.calculate(target.providerId(), target.model(), metered.usage());

        Map<String, String> metadata = new HashMap<>(response.metadata());
        if (metered.estimated()) {
            metadata.put(TokenMeter.ESTIMATED_FLAG, "true");
            metrics.recordEstimatedUsage(target.providerId(), target.model());
        }
        if (cost.totalCost().signum() == 0 && metered.usage().totalTokens() > 0) {
            metrics.recordUnpriced(target.providerId(), target.model());
        }

        return InferenceResponse.from(response)
                .requestId(request.requestId())
                .modelProfile(request.modelProfile())
                .deploymentId(target.deploymentId())
                .usage(metered.usage())
                .cost(cost)
                .latency(elapsed(startedAt))
                .attempts(outcome.attempts())
                .routingTrail(outcome.trail())
                .metadata(metadata)
                .build();
    }

    private void recordSuccess(InferenceRequest request, InferenceResponse response) {
        metrics.recordRequest(request.modelProfile(), response.providerId(), response.model(),
                "success", response.latency());
        metrics.recordTokens(response.providerId(), response.model(), response.usage());
        metrics.recordCost(response.cost());

        for (RoutingAttempt attempt : response.routingTrail()) {
            metrics.recordProviderCall(attempt.providerId(), attempt.deploymentId(), attempt.model(),
                    attempt.outcome().name().toLowerCase(java.util.Locale.ROOT), attempt.latency());
        }
        if (response.failedOver()) {
            RoutingAttempt first = response.routingTrail().get(0);
            metrics.recordFailover(request.modelProfile(),
                    first.providerId() + "/" + first.deploymentId(),
                    response.providerId() + "/" + response.deploymentId());
            log.info("request {} for profile '{}' failed over to {} after {} attempts",
                    request.requestId(), request.modelProfile(),
                    response.providerId() + "/" + response.deploymentId(), response.attempts());
        }
    }

    private void recordFailure(InferenceRequest request, Throwable error, long startedAt) {
        String code = error instanceof GatewayException gatewayError
                ? gatewayError.errorCode().wireType()
                : "provider_error";
        metrics.recordRequest(request.modelProfile(), "none", "none", code, elapsed(startedAt));
        metrics.recordError("none", code);
    }

    private static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }

    /** Everything decided before the first provider call. */
    private record Plan(List<ResolvedTarget> ordered, RoutingPolicy policy) {
    }

    /** A credential and the budget taken for one attempt. */
    private record Admitted(VendorCredential credential, RateLimitLease lease) {
    }
}
