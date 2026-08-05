package com.enterprise.gateway.token;

import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * What one model costs, per million tokens.
 *
 * <p>Per million rather than per token because that is the unit every vendor
 * publishes, and a catalog an operator cannot check against a pricing page by
 * eye is a catalog that will silently drift from reality.
 *
 * <p>Cache rates are separate entries rather than a multiplier because vendors
 * price caching differently and inconsistently: reads are typically a tenth of
 * the input rate, while writes are typically a premium <em>above</em> it. A
 * single "cache discount" figure cannot express both, and getting it wrong
 * misprices exactly the high-volume traffic that made caching worth enabling.
 *
 * @param providerId       the provider these rates apply to
 * @param model            the provider-native model name
 * @param inputPerMillion  rate for input tokens not served from cache
 * @param outputPerMillion rate for generated tokens, reasoning included
 * @param cachedInputPerMillion rate for input tokens served from cache; falls back to the input rate
 * @param cacheWritePerMillion  rate for writing to the cache; zero where the vendor does not charge
 * @param currency         ISO-4217 code
 */
public record ModelPrice(
        String providerId,
        String model,
        BigDecimal inputPerMillion,
        BigDecimal outputPerMillion,
        @Nullable BigDecimal cachedInputPerMillion,
        @Nullable BigDecimal cacheWritePerMillion,
        String currency) {

    /** Tokens per pricing unit. */
    public static final BigDecimal MILLION = new BigDecimal("1000000");

    public ModelPrice {
        Objects.requireNonNull(providerId, "providerId must not be null");
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(inputPerMillion, "inputPerMillion must not be null");
        Objects.requireNonNull(outputPerMillion, "outputPerMillion must not be null");
        currency = currency == null ? "USD" : currency;
        if (inputPerMillion.signum() < 0 || outputPerMillion.signum() < 0) {
            throw new IllegalArgumentException("prices must not be negative");
        }
    }

    public static ModelPrice usd(String providerId, String model, String inputPerMillion, String outputPerMillion) {
        return new ModelPrice(providerId, model,
                new BigDecimal(inputPerMillion), new BigDecimal(outputPerMillion), null, null, "USD");
    }

    /**
     * The rate for cache reads.
     *
     * <p>Defaults to the full input rate when unset. Deliberately the
     * pessimistic default: over-reporting cost prompts someone to fix the
     * catalog, while under-reporting it quietly understates a bill nobody
     * checks until the invoice arrives.
     */
    public BigDecimal effectiveCachedInputPerMillion() {
        return cachedInputPerMillion == null ? inputPerMillion : cachedInputPerMillion;
    }

    public BigDecimal effectiveCacheWritePerMillion() {
        return cacheWritePerMillion == null ? BigDecimal.ZERO : cacheWritePerMillion;
    }

    /** Catalog key: a model name alone is not unique across providers, and Bedrock proves it. */
    public String key() {
        return providerId + "/" + model;
    }
}
