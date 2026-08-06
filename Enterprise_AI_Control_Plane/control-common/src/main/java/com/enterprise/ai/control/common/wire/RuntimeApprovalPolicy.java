package com.enterprise.ai.control.common.wire;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;

/**
 * Request-time approval, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.ApprovalPolicy}.
 *
 * <p>Not to be confused with the approval workflow this plane runs. That
 * workflow governs <em>configuration changes</em> and completes before anything
 * is published. This policy governs <em>requests</em>, and is evaluated per call
 * by the runtime — a use case where a single expensive generation needs a human
 * to authorise the spend. They share a word and nothing else.
 *
 * @param mode            how approval is obtained
 * @param costThreshold   estimated cost above which approval is required
 * @param waitTimeout     how long a MANUAL request waits
 * @param triggerUseCases use cases that always require approval
 */
public record RuntimeApprovalPolicy(
        Mode mode,
        BigDecimal costThreshold,
        Duration waitTimeout,
        Set<String> triggerUseCases) {

    public RuntimeApprovalPolicy {
        triggerUseCases = triggerUseCases == null ? Set.of() : Set.copyOf(triggerUseCases);
    }

    /** How approval is obtained. Constant names are wire values. */
    public enum Mode {
        AUTOMATIC,
        MANUAL,
        DEFERRED
    }
}
