package com.enterprise.ai.guardrail.common.context;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.policy.GuardrailProfile;
import com.enterprise.ai.guardrail.common.policy.PolicyCoordinates;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Everything one guardrail evaluation may read, and nothing it may change.
 *
 * <p>Immutable, and deliberately so. The same instance is handed to every
 * detector in a pipeline, and several of them run at once. If a detector could
 * write to it, the pipeline's result would depend on the order the scheduler
 * happened to run things in — which is the class of bug that reproduces once a
 * fortnight in production and never in a test.
 *
 * <p>Accumulation still has to happen, and it happens in {@link ExecutionLedger},
 * which this context holds a reference to but does not expose to detectors. The
 * split is explained there. From a detector's point of view this object is a
 * read-only view of the request and the policy governing it; the accessors that
 * reach the ledger ({@link #evidence()}, {@link #violations()},
 * {@link #timings()}) are reporting views for the orchestrator and the audit
 * writer, and every one of them returns an immutable copy.
 *
 * <p>The {@code with*} methods return new instances. The phase transition in
 * particular is a new context rather than a mutation, because an input decision
 * and an output decision are separately auditable events that happen to share a
 * request id.
 */
public final class GuardrailExecutionContext {

    private final RequestIdentity identity;
    private final Phase phase;
    private final EvaluationPayload payload;
    private final GuardrailProfile profile;
    private final ExecutionLedger ledger;

    private GuardrailExecutionContext(RequestIdentity identity, Phase phase,
                                      EvaluationPayload payload, GuardrailProfile profile,
                                      ExecutionLedger ledger) {
        this.identity = Objects.requireNonNull(identity, "identity");
        this.phase = Objects.requireNonNull(phase, "phase");
        this.payload = Objects.requireNonNull(payload, "payload");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
    }

    /** Creates a context with a fresh ledger. */
    public static GuardrailExecutionContext create(RequestIdentity identity, Phase phase,
                                                   EvaluationPayload payload,
                                                   GuardrailProfile profile) {
        return new GuardrailExecutionContext(identity, phase, payload, profile, new ExecutionLedger());
    }

    // ---- Identity ----

    public RequestIdentity identity() {
        return identity;
    }

    public String requestId() {
        return identity.requestId();
    }

    public String traceId() {
        return identity.traceId();
    }

    public String tenant() {
        return identity.tenant();
    }

    public String application() {
        return identity.application();
    }

    public String useCase() {
        return identity.useCase();
    }

    public String user() {
        return identity.user();
    }

    // ---- Policy ----

    public Phase phase() {
        return phase;
    }

    public GuardrailProfile profile() {
        return profile;
    }

    public PolicyCoordinates coordinates() {
        return profile.coordinates();
    }

    public String guardrailProfileId() {
        return profile.coordinates().profileId();
    }

    public String policyVersion() {
        return profile.coordinates().policyVersion();
    }

    public String promptVersion() {
        return profile.coordinates().promptVersion();
    }

    public String modelProfile() {
        return profile.coordinates().modelProfile();
    }

    public String routingPolicy() {
        return profile.coordinates().routingPolicy();
    }

    /** The configuration governing {@code check} in this profile. */
    public CheckSetting settingFor(GuardrailCheck check) {
        return profile.settingFor(check);
    }

    // ---- Payload ----

    public EvaluationPayload payload() {
        return payload;
    }

    public String systemText() {
        return payload.systemText();
    }

    public String userText() {
        return payload.userText();
    }

    public String outputText() {
        return payload.outputText();
    }

    public List<String> contextTexts() {
        return payload.contextTexts();
    }

    /**
     * The text this phase primarily governs: user input on the way in, generated
     * output on the way back.
     *
     * <p>Most detectors want exactly this and nothing else, and the ones that want
     * more — an injection detector also reading retrieved documents, a leakage
     * detector comparing output against system text — reach for the specific
     * fields deliberately. Making the common case a single call keeps the phase
     * branch out of a dozen detectors.
     */
    public String primaryText() {
        return phase == Phase.INPUT ? payload.userText() : payload.outputText();
    }

    /** The span field name {@link #primaryText()} corresponds to. */
    public String primaryField() {
        return phase == Phase.INPUT ? EvaluationPayload.FIELD_USER : EvaluationPayload.FIELD_OUTPUT;
    }

    /** Whether there is any text to evaluate in this phase. */
    public boolean hasPrimaryText() {
        String text = primaryText();
        return text != null && !text.isBlank();
    }

    // ---- Budget ----

    /** The whole request's remaining guardrail time. */
    public Duration remainingBudget() {
        return ledger.remaining(profile.totalBudget());
    }

    /** Whether the request has already spent its guardrail budget. */
    public boolean budgetExhausted() {
        return ledger.hasExceeded(profile.totalBudget());
    }

    /**
     * The time budget for one check: its own timeout, capped by what is left.
     *
     * <p>Capping matters. Per-check timeouts are authored independently and sum to
     * more than the request budget more often than not; without the cap, a profile
     * with eight 500ms checks could spend four seconds inside a two-second budget
     * and the Runtime Service's own timeout would fire first — turning a
     * guardrail's slowness into an unexplained upstream failure.
     */
    public Duration budgetFor(GuardrailCheck check) {
        Duration configured = profile.settingFor(check).timeout();
        Duration remaining = remainingBudget();
        return configured.compareTo(remaining) <= 0 ? configured : remaining;
    }

    // ---- Reporting views over the ledger ----

    /** The ledger. For the executor and the audit writer; detectors must not call this. */
    public ExecutionLedger ledger() {
        return ledger;
    }

    public List<com.enterprise.ai.guardrail.common.evidence.Evidence> evidence() {
        return ledger.evidence();
    }

    public List<com.enterprise.ai.guardrail.common.result.GuardrailResult> violations() {
        return ledger.violations();
    }

    public java.util.Map<String, Duration> timings() {
        return ledger.timings();
    }

    // ---- Derivation ----

    /**
     * The same request, moved to the output phase with the generated text attached.
     *
     * <p>A fresh ledger, because the output decision is its own auditable event.
     * Carrying the input phase's results forward would make an output-phase audit
     * row claim findings that were made about text the model never saw, and would
     * let an input warning silently escalate an output decision.
     */
    public GuardrailExecutionContext forOutput(String generatedText, GuardrailProfile outputProfile) {
        EvaluationPayload outputPayload = new EvaluationPayload(
                payload.systemText(), payload.userText(), generatedText, payload.contextTexts());
        return new GuardrailExecutionContext(identity, Phase.OUTPUT, outputPayload,
                outputProfile == null ? profile : outputProfile, new ExecutionLedger());
    }

    /** The same execution against a different payload, for redaction re-evaluation. */
    public GuardrailExecutionContext withPayload(EvaluationPayload replacement) {
        return new GuardrailExecutionContext(identity, phase, replacement, profile, ledger);
    }

    /** The same execution under a different profile, for policy hot-reload mid-flight. */
    public GuardrailExecutionContext withProfile(GuardrailProfile replacement) {
        return new GuardrailExecutionContext(identity, phase, payload, replacement, ledger);
    }

    /** The text a span refers to, for evidence assembly and redaction. */
    public Optional<String> textOf(String field) {
        return payload.textOf(field);
    }

    @Override
    public String toString() {
        // Identity and policy only. The payload is the one thing in this object
        // that must never reach a log line, and toString() is how it would.
        return "GuardrailExecutionContext[requestId=" + identity.requestId()
                + ", phase=" + phase
                + ", profile=" + profile.coordinates().shortForm() + "]";
    }
}
