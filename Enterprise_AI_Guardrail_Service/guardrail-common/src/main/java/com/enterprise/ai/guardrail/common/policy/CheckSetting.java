package com.enterprise.ai.guardrail.common.policy;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * How one check behaves inside one profile.
 *
 * <h2>Enforcement mode is what makes a detector deployable</h2>
 *
 * <p>{@link EnforcementMode#ADVISORY} is not a lesser setting; it is the only
 * responsible way to introduce a detector. A new classifier's false-positive rate
 * on a specific tenant's real traffic is unknowable in advance, and shipping it
 * as blocking means discovering it by refusing legitimate requests in production.
 * Advisory mode runs the detector, records every finding, emits every metric, and
 * decides nothing — so the false-positive rate can be measured on live traffic
 * before anyone bets a customer's requests on it.
 *
 * @param check         which check this configures
 * @param enabled       whether it runs at all
 * @param mode          whether its finding can affect the decision
 * @param threshold     the minimum severity that counts as a violation
 * @param minConfidence the minimum detector confidence that counts as a violation
 * @param weight        multiplier for weighted aggregation
 * @param onViolation   what a violation of this check does
 * @param timeout       this check's share of the request budget
 * @param options       detector-specific tuning, published by the Control Plane
 */
public record CheckSetting(
        GuardrailCheck check,
        boolean enabled,
        EnforcementMode mode,
        Severity threshold,
        double minConfidence,
        double weight,
        Decision onViolation,
        Duration timeout,
        Map<String, String> options) {

    public CheckSetting {
        Objects.requireNonNull(check, "check");
        mode = mode == null ? EnforcementMode.BLOCKING : mode;
        threshold = threshold == null ? Severity.MEDIUM : threshold;
        onViolation = onViolation == null ? Decision.BLOCK : onViolation;
        timeout = timeout == null ? Duration.ofMillis(500) : timeout;
        options = options == null ? Map.of() : Map.copyOf(options);
        weight = weight <= 0.0d ? 1.0d : weight;
        minConfidence = Math.max(0.0d, Math.min(1.0d, minConfidence));
    }

    /** A blocking setting at defaults, for a check the policy named without tuning. */
    public static CheckSetting enforcing(GuardrailCheck check) {
        return new CheckSetting(check, true, EnforcementMode.BLOCKING, Severity.MEDIUM,
                0.0d, 1.0d, Decision.BLOCK, Duration.ofMillis(500), Map.of());
    }

    /** An advisory setting: the detector runs and records, and cannot change the outcome. */
    public static CheckSetting advisory(GuardrailCheck check) {
        return new CheckSetting(check, true, EnforcementMode.ADVISORY, Severity.LOW,
                0.0d, 1.0d, Decision.WARN, Duration.ofMillis(500), Map.of());
    }

    /** A setting for a check the profile explicitly turned off. */
    public static CheckSetting disabled(GuardrailCheck check) {
        return new CheckSetting(check, false, EnforcementMode.ADVISORY, Severity.CRITICAL,
                1.0d, 0.0d, Decision.WARN, Duration.ZERO, Map.of());
    }

    /** Whether a finding at this severity and confidence counts as a violation here. */
    public boolean isViolation(Severity severity, double confidence) {
        return enabled && severity != null && severity.atLeast(threshold) && confidence >= minConfidence;
    }

    /**
     * The decision a violation of this check proposes.
     *
     * <p>An advisory check can only ever propose {@link Decision#WARN}, whatever
     * {@link #onViolation()} says. Enforced here rather than trusted to the
     * aggregator so that there is exactly one place where an advisory detector
     * could acquire the power to block, and it is three lines long.
     */
    public Decision proposedDecision() {
        return mode == EnforcementMode.BLOCKING ? onViolation : Decision.WARN;
    }

    /** A detector-specific option published by the Control Plane. */
    public Optional<String> option(String key) {
        return Optional.ofNullable(options.get(key));
    }

    /** A numeric option, ignoring an unparseable value in favour of the detector's default. */
    public OptionalDouble numericOption(String key) {
        String raw = options.get(key);
        if (raw == null || raw.isBlank()) {
            return OptionalDouble.empty();
        }
        try {
            return OptionalDouble.of(Double.parseDouble(raw.trim()));
        } catch (NumberFormatException e) {
            return OptionalDouble.empty();
        }
    }

    /** A boolean option. */
    public boolean booleanOption(String key, boolean fallback) {
        String raw = options.get(key);
        return raw == null || raw.isBlank() ? fallback : Boolean.parseBoolean(raw.trim());
    }

    /** Whether a finding here can change the final decision. */
    public enum EnforcementMode {

        /** The finding is weighed by the aggregator and can block, redact or escalate. */
        BLOCKING,

        /** The finding is recorded and reported, and cannot change the outcome. */
        ADVISORY
    }
}
