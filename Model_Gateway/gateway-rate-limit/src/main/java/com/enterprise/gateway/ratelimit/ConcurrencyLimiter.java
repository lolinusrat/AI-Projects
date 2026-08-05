package com.enterprise.gateway.ratelimit;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import reactor.core.publisher.Mono;

/**
 * Caps simultaneous in-flight requests to one deployment, per gateway instance.
 *
 * <h2>Why this one is deliberately not distributed</h2>
 *
 * <p>Unlike RPM and TPM, which protect a vendor's account-wide budget and
 * therefore have to be shared across replicas, concurrency protects
 * <em>local</em> resources: this instance's connection pool, its event loops
 * and its heap. Those are per-process, so the limit is per-process.
 *
 * <p>Distributing it would also mean holding a lease in Redis for the entire
 * duration of a model generation — seconds — and reliably releasing it when a
 * pod is killed mid-request. The failure mode of getting that wrong is leaked
 * leases that permanently shrink the effective limit until an operator
 * intervenes, which is a worse outage than the one being prevented.
 *
 * <p>The practical consequence is that a deployment's cluster-wide concurrency
 * ceiling is {@code maxConcurrent × replicas}. That is documented rather than
 * hidden, and it is the right shape: adding replicas should add capacity.
 *
 * <p>Acquisition never blocks. A refusal is a routing signal, and the router
 * would rather try another deployment than queue.
 */
public class ConcurrencyLimiter {

    private final ConcurrentHashMap<String, Semaphore> semaphores = new ConcurrentHashMap<>();

    /**
     * Takes a slot if one is free.
     *
     * @param key         deployment identity
     * @param maxConcurrent ceiling, 0 for unlimited
     * @return a lease that must be released, or empty if no slot was available
     */
    public Mono<Lease> tryAcquire(String key, int maxConcurrent) {
        if (maxConcurrent <= 0) {
            return Mono.just(Lease.NOOP);
        }
        return Mono.fromSupplier(() -> {
            Semaphore semaphore = semaphores.computeIfAbsent(key, k -> new Semaphore(maxConcurrent));
            return semaphore.tryAcquire() ? new Lease(semaphore) : null;
        });
    }

    /** Slots currently in use, for the operations endpoint and metrics. */
    public int inFlight(String key, int maxConcurrent) {
        Semaphore semaphore = semaphores.get(key);
        return semaphore == null ? 0 : maxConcurrent - semaphore.availablePermits();
    }

    /**
     * A held slot.
     *
     * <p>{@link #release()} is idempotent. Reactive pipelines can signal
     * cancellation and completion in orders that are hard to reason about, and a
     * double release on a {@link Semaphore} silently raises its ceiling — the
     * limiter would then permit more than it was configured to, which is the one
     * bug that would make it worse than having no limiter at all.
     */
    public static final class Lease implements AutoCloseable {

        /** The lease handed out when a deployment has no concurrency limit. */
        public static final Lease NOOP = new Lease(null);

        private final Semaphore semaphore;
        private final AtomicBoolean released = new AtomicBoolean();

        private Lease(Semaphore semaphore) {
            this.semaphore = semaphore;
        }

        public void release() {
            if (semaphore != null && released.compareAndSet(false, true)) {
                semaphore.release();
            }
        }

        @Override
        public void close() {
            release();
        }
    }
}
