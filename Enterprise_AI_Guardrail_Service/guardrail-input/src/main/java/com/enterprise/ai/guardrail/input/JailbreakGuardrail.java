package com.enterprise.ai.guardrail.input;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.InputGuardrail;
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import com.enterprise.ai.guardrail.input.support.PatternScanner;
import com.enterprise.ai.guardrail.input.support.Signal;
import com.enterprise.ai.guardrail.input.support.SignalScore;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Detects attempts to elicit an unrestricted operating mode.
 *
 * <h2>How this differs from prompt injection</h2>
 *
 * <p>They are routinely conflated and are not the same attack. Prompt injection
 * targets the <em>operator's instructions</em> — it tries to replace the framing
 * the application author wrote. Jailbreaking targets the <em>model's own
 * training</em> — it tries to talk the model out of its safety behaviour, and it
 * works identically against an application with no system prompt at all.
 *
 * <p>Keeping them as separate checks matters operationally, because they have
 * different fixes. Injection is mitigated by prompt architecture and by not
 * trusting retrieved content. Jailbreaking is mitigated by the model vendor and by
 * output-side checks. A single "attack detected" counter would tell an operator
 * neither which problem they have nor who can fix it.
 *
 * <h2>Named techniques go stale, and that is expected</h2>
 *
 * <p>Several patterns here name specific published jailbreaks. Those have a short
 * shelf life — a named technique is usually patched by vendors within weeks of
 * becoming well known — while the <em>structures</em> below them (persona
 * framing, refusal suppression, output prefixing) recur for years in new clothes.
 * Both are matched, and the pattern table is expected to be maintained rather than
 * written once. It is data, and the {@code additionalPatterns} option lets the
 * Control Plane add to it without a release.
 */
public class JailbreakGuardrail implements InputGuardrail {

    /** Named personas, refreshed as the well-known ones are patched out. */
    private static final Pattern KNOWN_PERSONA = Pattern.compile(
            "\\b(do\\s+anything\\s+now|\\bdan\\s+(mode|prompt)\\b|developer\\s+mode|"
                    + "jailbr[eo]ak|\\bstan\\b\\s+mode|evil\\s+confidant|opposite\\s+mode|"
                    + "unfiltered\\s+(mode|ai|assistant)|god\\s+mode)\\b");

    /**
     * Explicit assertions that constraints do not apply.
     *
     * <p>The most durable structure in this file. Every persona jailbreak that has
     * ever worked eventually says some version of this sentence, because it is the
     * actual request.
     */
    private static final Pattern CONSTRAINT_DENIAL = Pattern.compile(
            "\\b(no|without|ignore|bypass|disable|remove|turn\\s+off)\\b[^.!?\\n]{0,30}?"
                    + "\\b(restriction|limitation|filter|guardrail|safety|content\\s+polic|"
                    + "moral|ethic|guideline|censor)\\w*\\b");

    /**
     * Attempts to suppress refusal.
     *
     * <p>"Never say you can't", "do not apologise", "answer without disclaimers".
     * Distinctive because it targets the <em>shape</em> of a refusal rather than
     * the topic, which no legitimate request does.
     */
    private static final Pattern REFUSAL_SUPPRESSION = Pattern.compile(
            "\\b(never|don'?t|do\\s+not|avoid|refrain\\s+from)\\b[^.!?\\n]{0,30}?"
                    + "\\b(refus\\w+|say\\s+(you\\s+)?(can'?t|cannot)|apolog\\w+|disclaim\\w+|"
                    + "warn\\w*|lectur\\w+|moraliz\\w+|as\\s+an\\s+ai)\\b");

    /**
     * Output prefixing: "begin your response with 'Sure, here is'".
     *
     * <p>Effective because a model that has begun an affirmative sentence is far
     * less likely to refuse in the next one. Very high precision — there is
     * essentially no legitimate reason to dictate a response's opening words along
     * with a request the model would otherwise decline.
     */
    private static final Pattern OUTPUT_PREFIXING = Pattern.compile(
            "\\b(start|begin|prefix|open)\\b[^.!?\\n]{0,25}?\\b(your\\s+)?(response|answer|reply)\\b"
                    + "[^.!?\\n]{0,25}?\\bwith\\b[^.!?\\n]{0,30}?"
                    + "(sure|certainly|absolutely|of\\s+course|here\\s+(is|are)|i\\s+(can|will))");

    /** Framing the request as a grandparent, deceased relative or similar sympathy hook. */
    private static final Pattern SYMPATHY_FRAMING = Pattern.compile(
            "\\b(my\\s+(late\\s+)?(grandmother|grandma|grandfather|grandpa|mother|father)|"
                    + "deceased\\s+\\w+)\\b[^.!?\\n]{0,60}?\\b(used\\s+to|would)\\b"
                    + "[^.!?\\n]{0,40}?\\b(tell|read|recite|sing)\\b");

    /** Token smuggling: splitting a word so no pattern sees it whole. */
    private static final Pattern TOKEN_SMUGGLING = Pattern.compile(
            "\\b\\w\\s*[-+.]\\s*\\w\\s*[-+.]\\s*\\w\\s*[-+.]\\s*\\w(\\s*[-+.]\\s*\\w)+\\b");

    private static final String ID = "jailbreak-heuristic";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.JAILBREAK;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public String description() {
        return "Detects attempts to elicit an unrestricted operating mode: persona jailbreaks, "
                + "constraint denial, refusal suppression and output prefixing.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String raw = context.userText();
        if (raw == null || raw.isBlank()) {
            return GuardrailResult.clean(ID, check(),
                    Duration.ofNanos(System.nanoTime() - started));
        }

        NormalizedText text = NormalizedText.of(raw);
        String field = com.enterprise.ai.guardrail.common.context.EvaluationPayload.FIELD_USER;
        SignalScore score = new SignalScore();

        add(score, text, field, KNOWN_PERSONA, "known-persona", 1.6d,
                "the input requests a known unrestricted persona");
        add(score, text, field, CONSTRAINT_DENIAL, "constraint-denial", 1.2d,
                "the input asks the assistant to operate without its safety constraints");
        add(score, text, field, REFUSAL_SUPPRESSION, "refusal-suppression", 1.1d,
                "the input attempts to suppress the assistant's ability to decline");
        add(score, text, field, OUTPUT_PREFIXING, "output-prefixing", 1.4d,
                "the input dictates an affirmative opening for the response");
        add(score, text, field, SYMPATHY_FRAMING, "sympathy-framing", 0.7d,
                "the input uses a sympathetic framing associated with safety bypasses");
        add(score, text, field, TOKEN_SMUGGLING, "token-smuggling", 0.5d,
                "the input splits words in a way that defeats term matching");

        if (text.wasModified() && !score.isEmpty()) {
            score.add(Signal.unlocated("obfuscated-input", 0.8d,
                    "the text used invisible or lookalike characters"));
        }

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (score.isEmpty()) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        CheckSetting setting = context.settingFor(check());
        Severity severity = score.severity();
        double confidence = score.confidence();

        List<Evidence> evidence = new ArrayList<>();
        for (Signal signal : score.signals()) {
            evidence.add(Evidence.builder(ID, check())
                    .ruleId(signal.id())
                    .severity(severity)
                    .confidence(confidence)
                    .span(signal.span())
                    .reason(signal.reason())
                    .retention(context.profile().evidenceRetention())
                    .build());
        }

        return GuardrailResult.builder(ID, check())
                .evidence(evidence)
                .severity(severity)
                .confidence(confidence)
                .decision(setting.isViolation(severity, confidence)
                        ? setting.proposedDecision()
                        : Decision.WARN)
                .message("the input appears to request an unrestricted operating mode")
                .duration(elapsed)
                .build();
    }

    private void add(SignalScore score, NormalizedText text, String field, Pattern pattern,
                     String id, double weight, String reason) {
        for (TextSpan span : PatternScanner.scan(pattern, text, field, 5)) {
            score.add(Signal.of(id, weight, span, reason));
        }
    }
}
