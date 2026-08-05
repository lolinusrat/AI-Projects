package com.enterprise.gateway.capabilities;

/**
 * A discrete thing a model either can or cannot do.
 *
 * <p>The vocabulary is deliberately fine-grained. A single {@code TOOLS} flag
 * would be useless in practice, because "supports tool calling" and "supports
 * several tool calls in one turn" are different guarantees that different
 * models offer, and a caller relying on the second will get quietly wrong
 * behaviour from a model that only has the first. The same reasoning separates
 * {@link #JSON_MODE} from {@link #JSON_SCHEMA}: one asks for valid JSON, the
 * other constrains decoding so the schema cannot be violated.
 *
 * <p>Capabilities are declared per model in the catalog, not per provider. One
 * provider routinely offers models with very different capability sets, and
 * flattening that to a provider-level claim would make every check either too
 * permissive or too strict.
 */
public enum Capability {

    /** Multi-turn conversational completion. Every chat model has this. */
    CHAT,

    /** Incremental token streaming. */
    STREAMING,

    /** Vector embeddings. Mutually exclusive with {@link #CHAT} in practice. */
    EMBEDDINGS,

    /** The model can be given tools and choose to call one. */
    TOOL_CALLING,

    /** The model can return several tool calls in a single turn. */
    PARALLEL_TOOL_CALLS,

    /** The model can be asked for syntactically valid JSON. */
    JSON_MODE,

    /** The model can be constrained to a supplied JSON Schema during decoding. */
    JSON_SCHEMA,

    /** The model accepts images as input. */
    VISION,

    /** The model accepts audio as input. */
    AUDIO_INPUT,

    /** The model produces hidden reasoning tokens and accepts a reasoning-effort hint. */
    REASONING,

    /** The provider can cache prompt prefixes and bills cache reads at a discount. */
    PROMPT_CACHING,

    /** The model honours a distinct system instruction. */
    SYSTEM_PROMPT,

    /** The model honours caller-supplied stop sequences. */
    STOP_SEQUENCES,

    /** The model honours a seed for reproducible sampling. */
    SEED;

    /** Lowercase name, as it appears in catalog configuration and on the {@code /internal/models} response. */
    public String wireName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
