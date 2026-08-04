package com.enterprise.ai.api;

import com.enterprise.ai.context.RequestContext;
import java.time.Duration;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * The result of a platform invocation, carrying both the model output and the
 * governance metadata the platform captured on the way.
 *
 * <p>Everything except {@link #content()} is populated automatically; callers
 * that only want text can ignore the rest, while cost dashboards, evaluation
 * pipelines and audit tooling read the same object.
 */
public final class ChatResponse {

    private final String content;
    private final Object structured;
    private final String provider;
    private final String model;
    private final String modelProfile;
    private final TokenUsage usage;
    private final CostEstimate cost;
    private final FinishReason finishReason;
    private final RequestContext context;
    private final Duration latency;
    private final int attempts;
    private final boolean fromCache;
    private final String promptVersion;
    private final Double evaluationScore;
    private final Map<String, String> metadata;

    private ChatResponse(Builder b) {
        this.content = b.content == null ? "" : b.content;
        this.structured = b.structured;
        this.provider = b.provider;
        this.model = b.model;
        this.modelProfile = b.modelProfile;
        this.usage = b.usage == null ? TokenUsage.ZERO : b.usage;
        this.cost = b.cost == null ? CostEstimate.ZERO_USD : b.cost;
        this.finishReason = b.finishReason == null ? FinishReason.UNKNOWN : b.finishReason;
        this.context = b.context;
        this.latency = b.latency == null ? Duration.ZERO : b.latency;
        this.attempts = b.attempts;
        this.fromCache = b.fromCache;
        this.promptVersion = b.promptVersion;
        this.evaluationScore = b.evaluationScore;
        this.metadata = b.metadata == null ? Map.of() : Map.copyOf(b.metadata);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** The model's text output. */
    public String content() { return content; }

    /**
     * The parsed and validated object when
     * {@link ChatRequest.Builder#responseType(Class)} was set, otherwise {@code null}.
     */
    @Nullable public Object structured() { return structured; }

    /**
     * Typed accessor for {@link #structured()}.
     *
     * @throws IllegalStateException if no structured output was produced or the type does not match
     */
    public <T> T structuredAs(Class<T> type) {
        if (structured == null) {
            throw new IllegalStateException(
                    "no structured output on this response; set responseType(...) on the request");
        }
        if (!type.isInstance(structured)) {
            throw new IllegalStateException(
                    "structured output is a " + structured.getClass().getName() + ", not a " + type.getName());
        }
        return type.cast(structured);
    }

    @Nullable public String provider() { return provider; }
    @Nullable public String model() { return model; }
    @Nullable public String modelProfile() { return modelProfile; }
    public TokenUsage usage() { return usage; }
    public CostEstimate cost() { return cost; }
    public FinishReason finishReason() { return finishReason; }
    @Nullable public RequestContext context() { return context; }
    public Duration latency() { return latency; }

    /** How many provider calls it took, including retries. */
    public int attempts() { return attempts; }

    public boolean fromCache() { return fromCache; }
    @Nullable public String promptVersion() { return promptVersion; }

    /**
     * Quality score, present only when policy ran evaluation on the response path.
     *
     * <p>{@code null} is the normal case, not an error: expensive quality scoring
     * typically runs asynchronously or on a sample, while safety-critical checks —
     * schema and citation validation, groundedness gates on high-risk use cases —
     * run inline and can block a response before it ever reaches this object.
     * Callers must not treat a missing score as "unevaluated".
     */
    @Nullable public Double evaluationScore() { return evaluationScore; }

    public Map<String, String> metadata() { return metadata; }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.content = content;
        b.structured = structured;
        b.provider = provider;
        b.model = model;
        b.modelProfile = modelProfile;
        b.usage = usage;
        b.cost = cost;
        b.finishReason = finishReason;
        b.context = context;
        b.latency = latency;
        b.attempts = attempts;
        b.fromCache = fromCache;
        b.promptVersion = promptVersion;
        b.evaluationScore = evaluationScore;
        b.metadata = metadata;
        return b;
    }

    @Override
    public String toString() {
        return "ChatResponse[provider=" + provider + ", model=" + model
                + ", tokens=" + usage.totalTokens() + ", cost=" + cost.totalCost()
                + ", latencyMs=" + latency.toMillis() + ", cached=" + fromCache + "]";
    }

    /** Fluent builder for {@link ChatResponse}. */
    public static final class Builder {

        private String content;
        private Object structured;
        private String provider;
        private String model;
        private String modelProfile;
        private TokenUsage usage;
        private CostEstimate cost;
        private FinishReason finishReason;
        private RequestContext context;
        private Duration latency;
        private int attempts = 1;
        private boolean fromCache;
        private String promptVersion;
        private Double evaluationScore;
        private Map<String, String> metadata;

        public Builder content(String content) { this.content = content; return this; }
        public Builder structured(Object structured) { this.structured = structured; return this; }
        public Builder provider(String provider) { this.provider = provider; return this; }
        public Builder model(String model) { this.model = model; return this; }
        public Builder modelProfile(String modelProfile) { this.modelProfile = modelProfile; return this; }
        public Builder usage(TokenUsage usage) { this.usage = usage; return this; }
        public Builder cost(CostEstimate cost) { this.cost = cost; return this; }
        public Builder finishReason(FinishReason finishReason) { this.finishReason = finishReason; return this; }
        public Builder context(RequestContext context) { this.context = context; return this; }
        public Builder latency(Duration latency) { this.latency = latency; return this; }
        public Builder attempts(int attempts) { this.attempts = attempts; return this; }
        public Builder fromCache(boolean fromCache) { this.fromCache = fromCache; return this; }
        public Builder promptVersion(String promptVersion) { this.promptVersion = promptVersion; return this; }
        public Builder evaluationScore(Double score) { this.evaluationScore = score; return this; }
        public Builder metadata(Map<String, String> metadata) { this.metadata = metadata; return this; }

        public ChatResponse build() {
            return new ChatResponse(this);
        }
    }
}
