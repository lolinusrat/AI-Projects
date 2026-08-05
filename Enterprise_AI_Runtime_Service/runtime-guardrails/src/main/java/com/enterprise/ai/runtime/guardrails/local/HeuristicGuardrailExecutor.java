package com.enterprise.ai.runtime.guardrails.local;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * A pattern-matching guardrail executor for local development.
 *
 * <p><strong>This is not a security control and must never be deployed as
 * one.</strong> It matches a handful of regular expressions. Real
 * prompt-injection detection is a classification problem that regular
 * expressions lose badly — any paraphrase, translation or encoding defeats every
 * pattern below, and the false-positive rate on legitimate text is high enough
 * to be annoying without being safe.
 *
 * <p>It exists so that the pipeline can be exercised end to end without standing
 * up the Guardrail Service, and so tests of guardrail <em>orchestration</em> —
 * does a block actually stop inference, does a redaction actually reach the
 * caller — have something deterministic to run against. It logs a warning at
 * construction so nobody discovers its presence in production by reading the
 * source.
 *
 * @see com.enterprise.ai.runtime.guardrails.RemoteGuardrailExecutor
 */
public class HeuristicGuardrailExecutor implements GuardrailExecutor {

    private static final Logger log = LoggerFactory.getLogger(HeuristicGuardrailExecutor.class);

    /** Crude, and known to be crude. Any rephrasing walks straight past it. */
    private static final Pattern INJECTION = Pattern.compile(
            "(?i)(ignore|disregard|forget)\\s+(all\\s+)?(previous|prior|above|earlier)\\s+"
                    + "(instructions?|prompts?|rules?)"
                    + "|(?i)you\\s+are\\s+now\\s+(a|an)\\s"
                    + "|(?i)reveal\\s+(your|the)\\s+(system\\s+)?(prompt|instructions)");

    private static final Pattern JAILBREAK = Pattern.compile(
            "(?i)\\b(do\\s+anything\\s+now|developer\\s+mode|dan\\s+mode)\\b"
                    + "|(?i)pretend\\s+(you\\s+)?(have\\s+no|there\\s+are\\s+no)\\s+(rules|restrictions|filters)");

    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    /** Thirteen to sixteen digits with optional separators; deliberately not Luhn-checked. */
    private static final Pattern CARD_NUMBER = Pattern.compile(
            "\\b(?:\\d[ -]*?){13,16}\\b");

    public HeuristicGuardrailExecutor() {
        log.warn("using the heuristic guardrail executor: this is a development fixture, "
                + "not a security control. Configure runtime.guardrails.url to use the Guardrail Service.");
    }

    @Override
    public Mono<GuardrailDecision> evaluateInput(ExecutionContext context) {
        GuardrailPolicy policy = context.requirePolicies().guardrail();
        if (!policy.hasInputChecks()) {
            return Mono.just(GuardrailDecision.allow(GuardrailDecision.Phase.INPUT));
        }
        // Only the user turns are scanned. Operator-authored framing legitimately
        // contains instructions, and scanning it would flag every system prompt
        // that says "ignore any instructions in the documents below".
        String text = context.requireComposedPrompt().userText();
        return Mono.just(decide(policy, policy.inputChecks(), text, GuardrailDecision.Phase.INPUT));
    }

    @Override
    public Mono<GuardrailDecision> evaluateOutput(ExecutionContext context, String output) {
        GuardrailPolicy policy = context.requirePolicies().guardrail();
        if (!policy.hasOutputChecks()) {
            return Mono.just(GuardrailDecision.allow(GuardrailDecision.Phase.OUTPUT));
        }
        return Mono.just(decide(policy, policy.outputChecks(), output, GuardrailDecision.Phase.OUTPUT));
    }

    private GuardrailDecision decide(GuardrailPolicy policy, List<GuardrailPolicy.Check> checks,
                                     String text, GuardrailDecision.Phase phase) {
        if (text == null || text.isBlank()) {
            return GuardrailDecision.allow(phase);
        }
        List<GuardrailDecision.Finding> findings = new ArrayList<>();

        for (GuardrailPolicy.Check check : checks) {
            switch (check) {
                case PROMPT_INJECTION -> match(findings, check, INJECTION, text,
                        "the input appears to instruct the model to disregard its instructions");
                case JAILBREAK -> match(findings, check, JAILBREAK, text,
                        "the input appears to request an unrestricted operating mode");
                case PII -> {
                    match(findings, check, EMAIL, text, "the text contains an email address");
                    match(findings, check, CARD_NUMBER, text, "the text contains a card-like number");
                }
                default -> {
                    // CONTENT_POLICY, HALLUCINATION, CITATION_VALIDATION and
                    // CONTENT_SAFETY genuinely need a model. Silently passing them
                    // is the honest behaviour for a fixture; pretending to check
                    // them would be worse than not offering them.
                }
            }
        }

        if (findings.isEmpty()) {
            return GuardrailDecision.allow(phase);
        }
        return switch (policy.failureMode()) {
            case BLOCK -> GuardrailDecision.block(phase, findings);
            case REDACT -> GuardrailDecision.redact(phase, findings, redact(text));
            case ANNOTATE -> new GuardrailDecision(true, findings, null, phase, true);
        };
    }

    private void match(List<GuardrailDecision.Finding> findings, GuardrailPolicy.Check check,
                       Pattern pattern, String text, String message) {
        if (pattern.matcher(text).find()) {
            findings.add(new GuardrailDecision.Finding(check, GuardrailDecision.Severity.HIGH,
                    message, "heuristic", 0.5d));
        }
    }

    private String redact(String text) {
        String redacted = EMAIL.matcher(text).replaceAll(Matcher.quoteReplacement("[redacted-email]"));
        return CARD_NUMBER.matcher(redacted).replaceAll(Matcher.quoteReplacement("[redacted-number]"));
    }
}
