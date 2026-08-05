package com.enterprise.gateway.token;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The enterprise price list, published by the control plane and read here.
 *
 * <p>Prices live in the gateway and nowhere else. If pricing were duplicated
 * into the Runtime Service or an analytics job, a vendor's price change would
 * have to land in several places at once, and the near-certain outcome is two
 * systems reporting two different numbers for the same month — which is worse
 * than either being wrong, because it destroys confidence in both.
 *
 * <p>An unknown model is not an error. It is counted, logged once, and priced
 * at zero. Failing a request that a provider already served, and already
 * charged for, because the gateway's own catalog is incomplete would be a
 * self-inflicted outage over a bookkeeping gap.
 */
public class PriceCatalog {

    private static final Logger log = LoggerFactory.getLogger(PriceCatalog.class);

    private final ConcurrentHashMap<String, ModelPrice> prices = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> reportedMisses = new ConcurrentHashMap<>();
    private final AtomicLong misses = new AtomicLong();

    public PriceCatalog() {
    }

    public PriceCatalog(Collection<ModelPrice> initial) {
        replaceAll(initial);
    }

    /** Adds or replaces one entry. */
    public void put(ModelPrice price) {
        prices.put(price.key(), price);
        reportedMisses.remove(price.key());
    }

    /** Replaces the whole catalog atomically, as a control-plane publication does. */
    public void replaceAll(Collection<ModelPrice> incoming) {
        ConcurrentHashMap<String, ModelPrice> staged = new ConcurrentHashMap<>();
        for (ModelPrice price : incoming) {
            staged.put(price.key(), price);
        }
        prices.keySet().retainAll(staged.keySet());
        prices.putAll(staged);
        reportedMisses.clear();
        log.info("price catalog refreshed: {} models priced", prices.size());
    }

    /**
     * Looks up a price.
     *
     * <p>Records a miss and logs it once per model, rather than on every request:
     * an unpriced model on a hot path would otherwise produce a log line per
     * call, which buries the very signal it was meant to raise.
     */
    public Optional<ModelPrice> find(String providerId, String model) {
        ModelPrice price = prices.get(providerId + "/" + model);
        if (price == null) {
            misses.incrementAndGet();
            if (reportedMisses.putIfAbsent(providerId + "/" + model, Boolean.TRUE) == null) {
                log.warn("no price catalogued for {}/{}; its spend will be reported as zero "
                        + "until the catalog is updated", providerId, model);
            }
        }
        return Optional.ofNullable(price);
    }

    /** How many lookups have missed, exported as {@code enterprise.gateway.cost.unpriced}. */
    public long missCount() {
        return misses.get();
    }

    /** Models with no catalogued price, for the operations endpoint. */
    public List<String> unpricedModels() {
        return List.copyOf(reportedMisses.keySet());
    }

    public Collection<ModelPrice> all() {
        return List.copyOf(prices.values());
    }

    public int size() {
        return prices.size();
    }
}
