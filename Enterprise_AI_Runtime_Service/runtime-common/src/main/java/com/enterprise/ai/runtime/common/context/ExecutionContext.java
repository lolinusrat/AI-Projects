package com.enterprise.ai.runtime.common.context;

import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import com.enterprise.ai.runtime.common.exception.ConfigurationException;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.model.CallerIdentity;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.spi.ConfigurationSnapshot;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The state of one request as it moves through the pipeline.
 *
 * <p>One instance per request, threaded through every stage. Identity and the
 * validated invocation are immutable; everything a stage produces is written
 * into a thread-safe slot.
 *
 * <p><strong>Why mutable at all.</strong> The obvious alternative is for each
 * stage to return a new immutable context, which reads better in isolation. It
 * does not survive contact with streaming: post-inference stages run after the
 * caller's subscription has already begun consuming deltas, and asynchronous
 * evaluation completes after the response has been returned entirely. Both need
 * to write into the same context a completed stage is still reading. A shared
 * mutable accumulator with atomic slots is the honest model of that, and
 * pretending otherwise would mean threading a context back out of a
 * {@code Flux} that has already terminated.
 *
 * <p><strong>Why thread-safe.</strong> Nothing guarantees two stages run on the
 * same thread. A reactive pipeline hops schedulers at every I/O boundary — the
 * gateway call, the guardrail call, the retrieval call — so a plain {@code HashMap}
 * of timings would be a data race that shows up as a corrupted map under load and
 * never in a test.
 *
 * <p>Accessors for stage output come in two forms: {@code X()} returns an
 * {@link Optional}, and {@code requireX()} throws if the producing stage has not
 * run. The second exists so an ordering mistake fails immediately, naming the
 * stage that should have run, rather than surfacing as a
 * {@code NullPointerException} three stages later.
 */
public final class ExecutionContext {

    private final CallerIdentity caller;
    private final ChatInvocation invocation;
    private final boolean streaming;
    private final Instant startedAt;
    private final long startedNanos;
    private final Clock clock;

    private final AtomicReference<ConfigurationSnapshot> configuration = new AtomicReference<>();
    private final AtomicReference<PromptDefinition> prompt = new AtomicReference<>();
    private final AtomicReference<RuntimePolicies> policies = new AtomicReference<>();
    private final AtomicReference<ComposedPrompt> composedPrompt = new AtomicReference<>();
    private final AtomicReference<RetrievedContext> retrievedContext = new AtomicReference<>();
    private final AtomicReference<EvaluationOutcome> evaluationOutcome = new AtomicReference<>();
    private final AtomicReference<ChatOutcome> shortCircuit = new AtomicReference<>();
    private final AtomicReference<String> approvalId = new AtomicReference<>();
    private final AtomicReference<BigDecimal> preflightCostEstimate = new AtomicReference<>();

    private final AtomicReference<TokenUsage> tokenUsage = new AtomicReference<>(TokenUsage.ZERO);
    private final AtomicReference<Cost> cost = new AtomicReference<>(Cost.ZERO_USD);

    private final Map<String, Duration> timings = new ConcurrentHashMap<>();
    private final Map<String, String> metadata = new ConcurrentHashMap<>();
    private final List<GuardrailDecision.Finding> findings = new CopyOnWriteArrayList<>();

    public ExecutionContext(CallerIdentity caller, ChatInvocation invocation, boolean streaming) {
        this(caller, invocation, streaming, Clock.systemUTC());
    }

    public ExecutionContext(CallerIdentity caller, ChatInvocation invocation, boolean streaming, Clock clock) {
        this.caller = java.util.Objects.requireNonNull(caller, "caller");
        this.invocation = java.util.Objects.requireNonNull(invocation, "invocation");
        this.streaming = streaming;
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.startedAt = this.clock.instant();
        this.startedNanos = System.nanoTime();
    }

    // ------------------------------------------------------------- identity

    public CallerIdentity caller() {
        return caller;
    }

    public ChatInvocation invocation() {
        return invocation;
    }

    public String requestId() {
        return caller.requestId();
    }

    public String traceId() {
        return caller.traceId();
    }

    public String application() {
        return caller.applicationId();
    }

    public String environment() {
        return caller.environment();
    }

    public String region() {
        return caller.region();
    }

    public String tenant() {
        return caller.tenantOrDefault();
    }

    public String user() {
        return caller.userId();
    }

    public String session() {
        return caller.sessionId();
    }

    public String useCase() {
        return caller.useCase();
    }

    /** Whether this request is being served on the streaming endpoint. */
    public boolean isStreaming() {
        return streaming;
    }

    public Instant startedAt() {
        return startedAt;
    }

    /** Wall time since the context was created, measured monotonically. */
    public Duration elapsed() {
        return Duration.ofNanos(System.nanoTime() - startedNanos);
    }

    public Clock clock() {
        return clock;
    }

    // -------------------------------------------------------- stage output

    /**
     * The configuration version this request executes against.
     *
     * <p>Pinned once, at the start of the pipeline, and read by every stage that
     * needs configuration. That is what makes "one request, one configuration
     * version" true: without it, prompt resolution and policy resolution each
     * read the live cache and a publication landing between them would be
     * observed as a mixture.
     */
    public Optional<ConfigurationSnapshot> configuration() {
        return Optional.ofNullable(configuration.get());
    }

    public ConfigurationSnapshot requireConfiguration() {
        return require(configuration.get(), "configuration snapshot", "ConfigurationPinStage");
    }

    /** Pins the configuration. Called once; later calls are ignored. */
    public void configuration(ConfigurationSnapshot pinned) {
        configuration.compareAndSet(null, pinned);
    }

    public Optional<PromptDefinition> prompt() {
        return Optional.ofNullable(prompt.get());
    }

    public PromptDefinition requirePrompt() {
        return require(prompt.get(), "prompt", "PromptResolutionStage");
    }

    public void prompt(PromptDefinition resolved) {
        prompt.set(resolved);
    }

    public Optional<RuntimePolicies> policies() {
        return Optional.ofNullable(policies.get());
    }

    public RuntimePolicies requirePolicies() {
        return require(policies.get(), "policies", "PolicyResolutionStage");
    }

    public void policies(RuntimePolicies resolved) {
        policies.set(resolved);
    }

    public Optional<ComposedPrompt> composedPrompt() {
        return Optional.ofNullable(composedPrompt.get());
    }

    public ComposedPrompt requireComposedPrompt() {
        return require(composedPrompt.get(), "composed prompt", "PromptCompositionStage");
    }

    public void composedPrompt(ComposedPrompt composed) {
        composedPrompt.set(composed);
    }

    /** Retrieved context, or {@link RetrievedContext#EMPTY} when retrieval did not run. */
    public RetrievedContext retrievedContext() {
        RetrievedContext current = retrievedContext.get();
        return current == null ? RetrievedContext.EMPTY : current;
    }

    public void retrievedContext(RetrievedContext retrieved) {
        retrievedContext.set(retrieved);
    }

    public Optional<EvaluationOutcome> evaluationOutcome() {
        return Optional.ofNullable(evaluationOutcome.get());
    }

    public void evaluationOutcome(EvaluationOutcome outcome) {
        evaluationOutcome.set(outcome);
    }

    public Optional<String> approvalId() {
        return Optional.ofNullable(approvalId.get());
    }

    public void approvalId(String id) {
        approvalId.set(id);
    }

    public Optional<BigDecimal> preflightCostEstimate() {
        return Optional.ofNullable(preflightCostEstimate.get());
    }

    public void preflightCostEstimate(BigDecimal estimate) {
        preflightCostEstimate.set(estimate);
    }

    // ------------------------------------------------------- short circuit

    /**
     * Marks this request as already answered, by the response cache.
     *
     * <p>Remaining pre-inference stages and inference itself are skipped, but the
     * post-inference stages still run: a cache hit is still a request that has to
     * be metered and attributed, or the cache would quietly erase traffic from
     * every usage report.
     */
    public void shortCircuit(ChatOutcome outcome) {
        shortCircuit.set(outcome);
    }

    public boolean isShortCircuited() {
        return shortCircuit.get() != null;
    }

    public Optional<ChatOutcome> shortCircuitOutcome() {
        return Optional.ofNullable(shortCircuit.get());
    }

    // ----------------------------------------------------------- accounting

    public TokenUsage tokenUsage() {
        return tokenUsage.get();
    }

    /** Accumulates usage; safe against concurrent writers by construction. */
    public void addTokenUsage(TokenUsage additional) {
        if (additional != null) {
            tokenUsage.accumulateAndGet(additional, TokenUsage::plus);
        }
    }

    public Cost cost() {
        return cost.get();
    }

    public void addCost(Cost additional) {
        if (additional != null) {
            cost.accumulateAndGet(additional, Cost::plus);
        }
    }

    // -------------------------------------------------- timings & metadata

    /** Records how long a stage took. Last write wins; stages run once. */
    public void recordTiming(String stage, Duration duration) {
        if (stage != null && duration != null) {
            timings.put(stage, duration);
        }
    }

    /** Stage timings, in insertion-independent name order for stable rendering. */
    public Map<String, Duration> timings() {
        Map<String, Duration> snapshot = new LinkedHashMap<>();
        timings.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> snapshot.put(entry.getKey(), entry.getValue()));
        return Map.copyOf(snapshot);
    }

    /**
     * Annotates the request with a small diagnostic fact.
     *
     * <p>Bounded on purpose: this map is echoed on the response and copied onto
     * spans. It is not a place to put retrieved documents or prompt text.
     */
    public void putMetadata(String key, String value) {
        if (key != null && value != null) {
            metadata.put(key, value);
        }
    }

    public Map<String, String> metadata() {
        return Map.copyOf(metadata);
    }

    /** Records guardrail findings, including non-blocking ones under ANNOTATE mode. */
    public void addFindings(List<GuardrailDecision.Finding> additional) {
        if (additional != null && !additional.isEmpty()) {
            findings.addAll(additional);
        }
    }

    public List<GuardrailDecision.Finding> findings() {
        return List.copyOf(findings);
    }

    /** Identity plus resolved decisions, for span attributes and the log MDC. */
    public Map<String, String> asAttributes() {
        Map<String, String> attributes = new LinkedHashMap<>(caller.asAttributes());
        prompt().ifPresent(definition -> {
            attributes.put("ai.prompt_id", definition.promptId());
            attributes.put("ai.prompt_version", definition.version());
        });
        policies().ifPresent(resolved -> {
            attributes.put("ai.model_profile", resolved.modelProfile().name());
            attributes.put("ai.policy_version", resolved.version());
        });
        configuration().ifPresent(pinned ->
                attributes.put("ai.configuration_version", pinned.version()));
        attributes.put("ai.streaming", Boolean.toString(streaming));
        return Map.copyOf(attributes);
    }

    private static <T> T require(T value, String what, String producingStage) {
        if (value == null) {
            throw new IllegalStateException(
                    "no " + what + " on the execution context: " + producingStage
                            + " must run before the stage that asked for it");
        }
        return value;
    }

    /** Convenience for stages that need policies but tolerate their absence in tests. */
    public RuntimePolicies policiesOrThrow() {
        RuntimePolicies resolved = policies.get();
        if (resolved == null) {
            throw ConfigurationException.notPopulated();
        }
        return resolved;
    }

    @Override
    public String toString() {
        return "ExecutionContext[requestId=" + caller.requestId()
                + ", application=" + caller.applicationId()
                + ", useCase=" + caller.useCase()
                + ", streaming=" + streaming + "]";
    }
}
