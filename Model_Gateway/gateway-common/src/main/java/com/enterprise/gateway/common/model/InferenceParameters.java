package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import org.springframework.lang.Nullable;

/**
 * Sampling and generation controls, all optional.
 *
 * <p>Every field is nullable and means "the deployment's default" when unset.
 * That is deliberate: a gateway that substitutes its own default temperature
 * silently changes the behaviour of every caller that did not set one, and
 * makes a provider migration a behavioural change rather than a routing change.
 *
 * @param temperature     randomness, normalised to the 0.0–2.0 range OpenAI uses; adapters rescale
 * @param topP            nucleus sampling cutoff
 * @param topK            top-k sampling cutoff, ignored by providers that do not support it
 * @param maxOutputTokens ceiling on generated tokens
 * @param stopSequences   strings that end generation when produced
 * @param seed            determinism hint, honoured only by providers that support it
 * @param presencePenalty penalty for repeating any token already present
 * @param frequencyPenalty penalty proportional to a token's existing frequency
 * @param reasoningEffort  budget hint for reasoning models: {@code low}, {@code medium} or {@code high}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InferenceParameters(
        @Nullable Double temperature,
        @Nullable Double topP,
        @Nullable Integer topK,
        @Nullable Integer maxOutputTokens,
        List<String> stopSequences,
        @Nullable Long seed,
        @Nullable Double presencePenalty,
        @Nullable Double frequencyPenalty,
        @Nullable String reasoningEffort) {

    public static final InferenceParameters DEFAULTS =
            new InferenceParameters(null, null, null, null, List.of(), null, null, null, null);

    public InferenceParameters {
        stopSequences = stopSequences == null ? List.of() : List.copyOf(stopSequences);
        if (temperature != null && (temperature < 0.0 || temperature > 2.0)) {
            throw new IllegalArgumentException("temperature must be between 0.0 and 2.0, got " + temperature);
        }
        if (topP != null && (topP < 0.0 || topP > 1.0)) {
            throw new IllegalArgumentException("topP must be between 0.0 and 1.0, got " + topP);
        }
        if (maxOutputTokens != null && maxOutputTokens <= 0) {
            throw new IllegalArgumentException("maxOutputTokens must be positive, got " + maxOutputTokens);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public InferenceParameters withMaxOutputTokens(int max) {
        return new Builder(this).maxOutputTokens(max).build();
    }

    /** Fluent builder for {@link InferenceParameters}. */
    public static final class Builder {

        private Double temperature;
        private Double topP;
        private Integer topK;
        private Integer maxOutputTokens;
        private List<String> stopSequences = List.of();
        private Long seed;
        private Double presencePenalty;
        private Double frequencyPenalty;
        private String reasoningEffort;

        public Builder() {
        }

        public Builder(InferenceParameters from) {
            this.temperature = from.temperature;
            this.topP = from.topP;
            this.topK = from.topK;
            this.maxOutputTokens = from.maxOutputTokens;
            this.stopSequences = from.stopSequences;
            this.seed = from.seed;
            this.presencePenalty = from.presencePenalty;
            this.frequencyPenalty = from.frequencyPenalty;
            this.reasoningEffort = from.reasoningEffort;
        }

        public Builder temperature(Double v) { this.temperature = v; return this; }
        public Builder topP(Double v) { this.topP = v; return this; }
        public Builder topK(Integer v) { this.topK = v; return this; }
        public Builder maxOutputTokens(Integer v) { this.maxOutputTokens = v; return this; }
        public Builder stopSequences(List<String> v) { this.stopSequences = v; return this; }
        public Builder seed(Long v) { this.seed = v; return this; }
        public Builder presencePenalty(Double v) { this.presencePenalty = v; return this; }
        public Builder frequencyPenalty(Double v) { this.frequencyPenalty = v; return this; }
        public Builder reasoningEffort(String v) { this.reasoningEffort = v; return this; }

        public InferenceParameters build() {
            return new InferenceParameters(temperature, topP, topK, maxOutputTokens,
                    stopSequences, seed, presencePenalty, frequencyPenalty, reasoningEffort);
        }
    }
}
