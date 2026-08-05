package com.enterprise.ai.runtime.common.policy;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;

/**
 * When a human has to say yes before the platform spends money on a request.
 *
 * @param mode           how approval is obtained
 * @param costThreshold  estimated cost above which approval is required even in {@link Mode#AUTOMATIC}
 * @param waitTimeout    how long a {@link Mode#MANUAL} request waits before giving up
 * @param triggerUseCases use cases that always require approval regardless of cost
 */
public record ApprovalPolicy(
        Mode mode,
        BigDecimal costThreshold,
        Duration waitTimeout,
        Set<String> triggerUseCases) {

    public static final ApprovalPolicy AUTOMATIC =
            new ApprovalPolicy(Mode.AUTOMATIC, null, Duration.ofSeconds(30), Set.of());

    public ApprovalPolicy {
        mode = mode == null ? Mode.AUTOMATIC : mode;
        waitTimeout = waitTimeout == null ? Duration.ofSeconds(30) : waitTimeout;
        triggerUseCases = triggerUseCases == null ? Set.of() : Set.copyOf(triggerUseCases);
    }

    /**
     * Whether this request needs a human decision.
     *
     * @param useCase          the caller's use case
     * @param estimatedCost    the pre-flight cost estimate, may be null
     * @param callerRequested  whether the caller itself declared approval necessary
     */
    public boolean requiresApproval(String useCase, BigDecimal estimatedCost, boolean callerRequested) {
        // A caller may always ask for more scrutiny than policy demands. It may
        // never ask for less, which is why there is no inverse of this flag.
        if (callerRequested || mode != Mode.AUTOMATIC) {
            return true;
        }
        if (triggerUseCases.contains(useCase)) {
            return true;
        }
        return costThreshold != null && estimatedCost != null && estimatedCost.compareTo(costThreshold) > 0;
    }

    /** How approval is obtained. */
    public enum Mode {

        /** Approved by policy without a human, unless a threshold or trigger fires. */
        AUTOMATIC,

        /** A reviewer must approve while the caller waits, up to {@code waitTimeout}. */
        MANUAL,

        /**
         * A reviewer must approve, but the caller is not held open. The request is
         * registered and the caller receives an approval id to resume with, which
         * is the only workable shape once review takes minutes rather than seconds.
         */
        DEFERRED
    }
}
