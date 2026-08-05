package com.enterprise.gateway.ratelimit;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import reactor.core.publisher.Mono;

/**
 * Everything one admitted request took from the limiters, and how to give it back.
 *
 * <p>Exists because admission is not a single decision. A request may take a
 * concurrency slot, a request token from up to two buckets and a few thousand
 * token-budget units from two more, and every one of those has to be unwound if
 * a later check refuses or the request fails. Leaving that to the call site
 * means it will eventually be got wrong on some error path, and the symptom — a
 * limiter that throttles tighter over days until a restart clears it — is
 * unusually hard to attribute back to its cause.
 *
 * <h2>Two kinds of give-back</h2>
 *
 * <ul>
 *   <li><strong>Unwind</strong> returns <em>everything</em> taken, at the cost it
 *       was taken at. Used when a later check refuses, so the doomed attempt
 *       leaves no trace. A deployment sitting at its token ceiling would
 *       otherwise bleed request budget on every rejection and appear to be at
 *       its request ceiling too.
 *   <li><strong>Settle</strong> returns only the <em>difference</em> between the
 *       token estimate and what was really used, and only on the token buckets.
 *       Request tokens are not refunded on settle: a request that ran did use one.
 * </ul>
 *
 * <p>{@link #release()} is idempotent, because reactive pipelines emit
 * completion and cancellation in orders that are difficult to reason about, and
 * a double release would inflate the very ceiling it protects.
 */
public final class RateLimitLease {

    /** The lease for a request that took nothing, because nothing was limited. */
    public static final RateLimitLease NONE = new RateLimitLease(null, List.of(), 0);

    private final ConcurrencyLimiter.Lease concurrencyLease;
    private final List<Taken> tokenReservations;
    private final long reservedTokens;
    private final AtomicBoolean released = new AtomicBoolean();

    RateLimitLease(ConcurrencyLimiter.Lease concurrencyLease,
                   List<Taken> tokenReservations,
                   long reservedTokens) {
        this.concurrencyLease = concurrencyLease;
        this.tokenReservations = List.copyOf(tokenReservations);
        this.reservedTokens = reservedTokens;
    }

    /** Tokens charged up front, against an estimate. */
    public long reservedTokens() {
        return reservedTokens;
    }

    /** Releases the concurrency slot. Safe to call more than once. */
    public void release() {
        if (released.compareAndSet(false, true) && concurrencyLease != null) {
            concurrencyLease.release();
        }
    }

    /**
     * Settles the token reservation against what the provider actually reported,
     * and releases the concurrency slot.
     *
     * <p>Only over-estimates are refunded. An under-estimate is <em>not</em>
     * charged the difference: doing so would let one large request push a bucket
     * negative and stall unrelated traffic for a full window, to correct an
     * accounting error the next request's estimate absorbs anyway.
     *
     * @param actualTokens the provider's own total, or 0 if unknown
     */
    public Mono<Void> settle(long actualTokens) {
        release();
        if (tokenReservations.isEmpty() || actualTokens <= 0 || actualTokens >= reservedTokens) {
            return Mono.empty();
        }
        long overcharge = reservedTokens - actualTokens;
        return Mono.when(tokenReservations.stream()
                        .map(taken -> taken.refund(overcharge))
                        .toList())
                .onErrorResume(error -> Mono.empty());
    }

    /** One acquisition, recorded so it can be given back at the cost it was taken at. */
    record Taken(RateLimiter limiter, String key, long cost, long capacity, Duration window) {

        Mono<Void> refund(long tokens) {
            return limiter.refund(key, tokens, capacity, window);
        }

        Mono<Void> refundAll() {
            return refund(cost);
        }
    }

    /** Accumulates the parts of a lease while admission is still in progress. */
    static final class Builder {

        private ConcurrencyLimiter.Lease concurrencyLease;
        private final List<Taken> everythingTaken = new ArrayList<>();
        private final List<Taken> tokenReservations = new ArrayList<>();
        private long reservedTokens;

        Builder concurrency(ConcurrencyLimiter.Lease lease) {
            this.concurrencyLease = lease;
            return this;
        }

        /** Records a fixed-cost acquisition, such as a request token. */
        Builder took(RateLimiter limiter, String key, long cost, long capacity, Duration window) {
            this.everythingTaken.add(new Taken(limiter, key, cost, capacity, window));
            return this;
        }

        /**
         * Records a token-budget acquisition, which is both unwindable and settleable.
         *
         * <p>{@code reservedTokens} takes the maximum rather than the sum: the
         * deployment's bucket and the application's bucket are each charged the
         * same estimate, so summing them would double-count the reservation and
         * refund twice what was actually over-estimated.
         */
        Builder reserved(RateLimiter limiter, String key, long tokens, long capacity, Duration window) {
            Taken taken = new Taken(limiter, key, tokens, capacity, window);
            this.everythingTaken.add(taken);
            this.tokenReservations.add(taken);
            this.reservedTokens = Math.max(this.reservedTokens, tokens);
            return this;
        }

        RateLimitLease build() {
            return new RateLimitLease(concurrencyLease, tokenReservations, reservedTokens);
        }

        /** Returns everything taken so far, for when a later check refuses. */
        Mono<Void> unwind() {
            if (concurrencyLease != null) {
                concurrencyLease.release();
            }
            if (everythingTaken.isEmpty()) {
                return Mono.empty();
            }
            return Mono.when(everythingTaken.stream().map(Taken::refundAll).toList())
                    .onErrorResume(error -> Mono.empty());
        }
    }
}
