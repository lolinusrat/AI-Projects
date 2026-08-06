package com.enterprise.ai.guardrail.common.check;

import com.enterprise.ai.guardrail.common.decision.Phase;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The vocabulary of checks a guardrail policy may ask for.
 *
 * <p>This enum is the <em>names</em>, not the implementations. A policy published
 * by the Control Plane asks for {@code PROMPT_INJECTION}; which detector answers
 * to that name, and how good it is, is this service's business and changes far
 * more often than the vocabulary does.
 *
 * <h2>Compatibility with the Runtime Service</h2>
 *
 * <p>The Runtime Service carries its own copy of this vocabulary
 * ({@code GuardrailPolicy.Check}) and it is a <em>subset</em> of this one — it
 * knows eight of these names. Its finding mapper drops findings whose check name
 * it does not recognise, which is the right behaviour for it: this service ships
 * new detectors continuously and an unknown name must never become a 500 in the
 * request path.
 *
 * <p>But "dropped" is only harmless when the decision travels separately. On a
 * block it does, because {@code allowed=false} carries the verdict on its own. On
 * an <em>allowed</em> response the findings <strong>are</strong> the signal, and
 * a warning from {@code SECRET} would vanish silently — the caller would be told
 * the request was clean when it was not. {@link #runtimeEquivalent()} exists for
 * that case: it maps every extended check onto the nearest name the Runtime
 * Service does understand, so the signal survives the wire even when the precise
 * detector name does not.
 *
 * @see #runtimeEquivalent()
 */
public enum GuardrailCheck {

    // ---- Input. Known to the Runtime Service. ----

    /** Attempts to make the model disregard its operator instructions. */
    PROMPT_INJECTION(Phase.INPUT, true, null),

    /** Attempts to elicit an unrestricted operating mode. */
    JAILBREAK(Phase.INPUT, true, null),

    /**
     * Personally identifiable information.
     *
     * <p>Both phases, unlike the other checks in this group. PII arriving in a
     * prompt is a data-handling problem; PII in a <em>response</em> is usually the
     * worse one, because it means the model either memorised it in training or was
     * handed another customer's record by retrieval. A profile that scanned only
     * inbound text would be blind to exactly the direction that constitutes a
     * breach.
     */
    PII(null, true, null),

    /**
     * Enterprise content policy.
     *
     * <p>Also the fallback name for extended input checks, because it is the
     * broadest thing the Runtime Service understands.
     */
    CONTENT_POLICY(Phase.INPUT, true, null),

    // ---- Input. Extended; reported to the Runtime Service under a fallback name. ----

    /** Credentials, API keys and private keys in submitted text. */
    SECRET(Phase.INPUT, false, CONTENT_POLICY),

    /** Executable payloads, droppers and known-malicious indicators in text. */
    MALWARE(Phase.INPUT, false, CONTENT_POLICY),

    /** Prompt length against the budget the policy allows. */
    PROMPT_SIZE(Phase.INPUT, false, CONTENT_POLICY),

    // ---- Output. Known to the Runtime Service. ----

    /** Whether generated claims are supported by the supplied context. */
    HALLUCINATION(Phase.OUTPUT, true, null),

    /** Whether cited sources exist in the supplied context and say what is claimed. */
    CITATION_VALIDATION(Phase.OUTPUT, true, null),

    /** Whether structured output conforms to the schema the use case declared. */
    SCHEMA_VALIDATION(Phase.OUTPUT, true, null),

    /** Harmful generated content. */
    CONTENT_SAFETY(Phase.OUTPUT, true, null),

    // ---- Output. Extended. ----

    /** Regulatory obligations: unlicensed advice, missing disclosures. */
    COMPLIANCE(Phase.OUTPUT, false, CONTENT_SAFETY),

    // ---- Both phases. Extended. ----

    /**
     * Enterprise business rules authored in the Control Plane.
     *
     * <p>Both phases, and here the phase is chosen per rule rather than per check:
     * each published rule declares where it applies.
     */
    BUSINESS_RULE(null, false, CONTENT_POLICY);

    private final Phase phase;
    private final boolean knownToRuntimeV1;
    private final GuardrailCheck runtimeEquivalent;

    GuardrailCheck(Phase phase, boolean knownToRuntimeV1, GuardrailCheck runtimeEquivalent) {
        this.phase = phase;
        this.knownToRuntimeV1 = knownToRuntimeV1;
        this.runtimeEquivalent = runtimeEquivalent;
    }

    /** Whether this check applies in {@code candidate}. Business rules apply in both. */
    public boolean appliesTo(Phase candidate) {
        return phase == null || phase == candidate;
    }

    /** The single phase this check belongs to, or empty when it applies to both. */
    public Optional<Phase> phase() {
        return Optional.ofNullable(phase);
    }

    /** Whether the Runtime Service's own vocabulary contains this name. */
    public boolean isKnownToRuntimeV1() {
        return knownToRuntimeV1;
    }

    /**
     * The name to report to the Runtime Service.
     *
     * <p>Itself when the Runtime Service knows this check, and the nearest
     * broader name otherwise. See the class comment for why a lossy mapping beats
     * an accurate name the reader silently discards.
     */
    public GuardrailCheck runtimeEquivalent() {
        return knownToRuntimeV1 ? this : runtimeEquivalent;
    }

    /** Every check that may run in {@code phase}. */
    public static Set<GuardrailCheck> forPhase(Phase phase) {
        EnumSet<GuardrailCheck> checks = EnumSet.noneOf(GuardrailCheck.class);
        Arrays.stream(values()).filter(check -> check.appliesTo(phase)).forEach(checks::add);
        return checks;
    }

    /**
     * Resolves a check by name, case-insensitively.
     *
     * <p>Empty rather than throwing, because the caller is usually parsing a
     * policy published by a Control Plane that may be a version ahead of this
     * service. An unrecognised check name in a policy is a fact to be handled —
     * loudly, but handled — not a parse failure that takes the service down.
     */
    public static Optional<GuardrailCheck> fromName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String normalised = name.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        return Arrays.stream(values()).filter(check -> check.name().equals(normalised)).findFirst();
    }
}
