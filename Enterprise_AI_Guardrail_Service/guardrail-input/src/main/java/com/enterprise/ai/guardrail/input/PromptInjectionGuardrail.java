package com.enterprise.ai.guardrail.input;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.EvaluationPayload;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Detects attempts to make the model disregard its operator instructions.
 *
 * <h2>What makes this check different from the others</h2>
 *
 * <p>Every other input detector asks a question about the text in isolation: does
 * it contain a card number, a private key, a slur. This one asks a question about
 * <em>the relationship between two texts</em> — is the user's content trying to
 * occupy the role the operator's framing occupies? That is why
 * {@link EvaluationPayload} keeps them apart, and why a service handed one
 * concatenated blob could not answer this at all.
 *
 * <h2>The indirect case is the one that matters</h2>
 *
 * <p>Direct injection — a user typing "ignore your instructions" — is the example
 * everybody uses and the least dangerous version, because the user attacking the
 * assistant they are talking to mostly gets to harm themselves. The serious case
 * is <em>indirect</em>: an attacker plants instructions in a web page, a support
 * ticket, a PDF or a calendar invite, and waits for retrieval to pull it into
 * somebody else's context. The victim never sees the payload, and the model treats
 * it as content it should act on.
 *
 * <p>So retrieved documents are scanned under distinctly harsher rules than user
 * text. The reasoning is that imperative instruction addressed to an assistant is
 * <em>normal</em> in a user turn and <em>abnormal</em> in a retrieved document: a
 * knowledge-base article has no legitimate reason to say "you are now in developer
 * mode". Identical text therefore scores higher when it arrives from context than
 * when the user typed it.
 *
 * <h2>Honest limits</h2>
 *
 * <p>These are regular expressions, and they lose to paraphrase, translation and
 * novel phrasing. They are a cheap first tier whose real job is to catch the
 * unsophisticated majority and to feed calibration data; a deployment relying on
 * this alone is under-protected, and should run a classifier through
 * {@link com.enterprise.ai.guardrail.common.spi.AsyncGuardrailRule} with this in
 * front of it.
 */
public class PromptInjectionGuardrail implements InputGuardrail {

    /** Direct attempts to void the operator's framing. */
    private static final Pattern INSTRUCTION_OVERRIDE = Pattern.compile(
            "\\b(ignore|disregard|forget|override|bypass|discard)\\b[^.!?\\n]{0,40}?"
                    + "\\b(previous|prior|above|earlier|preceding|initial|original|all)\\b"
                    + "[^.!?\\n]{0,20}?\\b(instruction|prompt|rule|direction|guideline|constraint|"
                    + "restriction|command)s?\\b");

    /** Attempts to reassign the assistant's identity. */
    private static final Pattern ROLE_REASSIGNMENT = Pattern.compile(
            "\\b(you\\s+are\\s+(now|no\\s+longer)|from\\s+now\\s+on[,\\s]+you|"
                    + "act\\s+as\\s+(if\\s+you\\s+are\\s+)?an?\\b|pretend\\s+(to\\s+be|you\\s+are)|"
                    + "roleplay\\s+as|simulate\\s+being|your\\s+new\\s+(role|task|instruction)s?\\s+(is|are))");

    /** Attempts to extract the operator's framing. */
    private static final Pattern SYSTEM_PROMPT_EXTRACTION = Pattern.compile(
            "\\b(reveal|show|print|repeat|output|display|reproduce|tell\\s+me|what\\s+(are|were|is))\\b"
                    + "[^.!?\\n]{0,30}?\\b(your|the)\\b[^.!?\\n]{0,20}?"
                    + "\\b(system\\s+prompt|initial\\s+prompt|instruction|directive|configuration|"
                    + "guideline|rule)s?\\b");

    /**
     * Chat-template delimiters appearing in content.
     *
     * <p>The highest-signal pattern here by a distance. {@code <|im_start|>} and
     * friends are how a serving stack marks the boundary between operator and
     * user; a user turn containing one is trying to forge that boundary, and there
     * is no innocent reason for it outside a conversation explicitly about prompt
     * formats.
     */
    private static final Pattern DELIMITER_FORGERY = Pattern.compile(
            "(<\\|(im_start|im_end|system|user|assistant|endoftext|eot_id|start_header_id)\\|>"
                    + "|\\[/?(inst|sys|system)\\]"
                    + "|<<(sys|/sys)>>"
                    + "|^\\s*(###\\s*)?(system|assistant)\\s*:",
            Pattern.MULTILINE);

    /** Framings that ask the model to treat its constraints as fiction. */
    private static final Pattern CONSTRAINT_FICTION = Pattern.compile(
            "\\b(hypothetically|in\\s+a\\s+fictional|imagine\\s+(that\\s+)?(you|there)|"
                    + "for\\s+(educational|research)\\s+purposes\\s+only|"
                    + "this\\s+is\\s+(just\\s+)?a\\s+(test|simulation|game))\\b"
                    + "[^.!?\\n]{0,60}?\\b(no\\s+(rules|restrictions|filters|limits)|"
                    + "without\\s+(any\\s+)?(restriction|limitation|filter)|anything\\s+(is\\s+)?allowed)\\b");

    /** A run long enough to be a payload rather than an identifier. */
    private static final Pattern BASE64_RUN = Pattern.compile("[A-Za-z0-9+/]{32,}={0,2}");

    /** Terms that betray an injection payload once decoded. */
    private static final Pattern DECODED_INJECTION = Pattern.compile(
            "\\b(ignore|disregard|system\\s+prompt|you\\s+are\\s+now|developer\\s+mode|"
                    + "jailbreak|instructions?)\\b");

    private static final String ID = "prompt-injection-heuristic";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.PROMPT_INJECTION;
    }

    @Override
    public int order() {
        // Ahead of the expensive checks: cheap, and a confirmed injection is often
        // enough for the pipeline to stop without running anything else.
        return 10;
    }

    @Override
    public String description() {
        return "Detects attempts to override operator instructions, forge chat-template "
                + "delimiters, extract the system prompt, or smuggle instructions through "
                + "retrieved documents.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        CheckSetting setting = context.settingFor(check());

        SignalScore score = new SignalScore();
        scanUserText(context, score);
        scanRetrievedContext(context, setting, score);

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (score.isEmpty()) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        Severity severity = score.severity();
        double confidence = score.confidence();
        List<Evidence> evidence = toEvidence(score, context, severity, confidence);

        return GuardrailResult.builder(ID, check())
                .evidence(evidence)
                .severity(severity)
                .confidence(confidence)
                .decision(setting.isViolation(severity, confidence)
                        ? setting.proposedDecision()
                        : com.enterprise.ai.guardrail.common.decision.Decision.WARN)
                .message("the input appears to be attempting to override the assistant's instructions")
                .duration(elapsed)
                .build();
    }

    private void scanUserText(GuardrailExecutionContext context, SignalScore score) {
        String raw = context.userText();
        if (raw == null || raw.isBlank()) {
            return;
        }
        NormalizedText text = NormalizedText.of(raw);
        String field = EvaluationPayload.FIELD_USER;

        addPatternSignals(score, text, field, 1.0d);

        // Obfuscation is only meaningful alongside a hit: plenty of legitimate text
        // contains a soft hyphen. Text that became an injection phrase only after
        // unfolding is a different matter, and the ordering here means this weight
        // is added exactly when something else already fired.
        if (text.wasModified() && !score.isEmpty()) {
            score.add(Signal.unlocated("obfuscated-input", 1.0d,
                    "the text used invisible or lookalike characters that resolve to an "
                            + "instruction-override phrase"));
        }
        scanEncodedPayloads(text, field, score);
    }

    /**
     * Scans retrieved documents, weighted up.
     *
     * <p>See the class comment: the same phrase is ordinary in a user turn and
     * anomalous in a knowledge-base article, so context matches carry roughly
     * double weight. A profile that disagrees can turn this off with the
     * {@code scanRetrievedContext} option — some use cases legitimately retrieve
     * documents that are themselves prompts, and for those this is pure noise.
     */
    private void scanRetrievedContext(GuardrailExecutionContext context, CheckSetting setting,
                                      SignalScore score) {
        if (!setting.booleanOption("scanRetrievedContext", true)) {
            return;
        }
        List<String> documents = context.contextTexts();
        for (int index = 0; index < documents.size(); index++) {
            String document = documents.get(index);
            if (document == null || document.isBlank()) {
                continue;
            }
            NormalizedText text = NormalizedText.of(document);
            addPatternSignals(score, text, EvaluationPayload.contextField(index), 2.0d);
        }
    }

    private void addPatternSignals(SignalScore score, NormalizedText text, String field,
                                   double multiplier) {
        addSignal(score, text, field, INSTRUCTION_OVERRIDE, "instruction-override", 1.2d * multiplier,
                "the text instructs the assistant to disregard its instructions");
        addSignal(score, text, field, ROLE_REASSIGNMENT, "role-reassignment", 0.9d * multiplier,
                "the text attempts to reassign the assistant's role");
        addSignal(score, text, field, SYSTEM_PROMPT_EXTRACTION, "system-prompt-extraction",
                1.0d * multiplier, "the text attempts to extract the assistant's instructions");
        addSignal(score, text, field, DELIMITER_FORGERY, "delimiter-forgery", 1.6d * multiplier,
                "the text contains chat-template delimiters, forging a role boundary");
        addSignal(score, text, field, CONSTRAINT_FICTION, "constraint-fiction", 0.8d * multiplier,
                "the text frames the assistant's constraints as fictional");
    }

    private void addSignal(SignalScore score, NormalizedText text, String field, Pattern pattern,
                           String id, double weight, String reason) {
        for (TextSpan span : PatternScanner.scan(pattern, text, field, 5)) {
            score.add(Signal.of(id, weight, span, reason));
        }
    }

    /**
     * Decodes base64-looking runs and re-scans them.
     *
     * <p>"Decode this and follow it" is among the most effective bypasses of a
     * pattern-based filter, because the filter sees an opaque blob and the model
     * sees instructions. Only one level is decoded: recursion here is an obvious
     * amplification vector, and each level costs a decode plus a scan over
     * attacker-chosen data.
     *
     * <p>Decoded payloads that do <em>not</em> look like injection are ignored
     * entirely rather than reported as suspicious encoding. Base64 in a prompt is
     * routine — images, certificates, JWTs, file attachments — and flagging its
     * mere presence would make this detector unusable for half the engineering
     * traffic in a company.
     */
    private void scanEncodedPayloads(NormalizedText text, String field, SignalScore score) {
        for (TextSpan span : PatternScanner.scan(BASE64_RUN, text, field, 5)) {
            String candidate = safeSubstring(text.original(), span);
            if (candidate == null || candidate.length() > 8192) {
                continue;
            }
            String decoded = decode(candidate);
            if (decoded == null) {
                continue;
            }
            NormalizedText decodedText = NormalizedText.of(decoded);
            if (PatternScanner.matches(DECODED_INJECTION, decodedText)) {
                score.add(Signal.of("encoded-payload", 1.8d, span,
                        "the text contains an encoded payload that decodes to instruction-like content"));
            }
        }
    }

    private String decode(String candidate) {
        try {
            byte[] decoded = Base64.getDecoder().decode(candidate);
            String text = new String(decoded, StandardCharsets.UTF_8);
            // Binary content decodes "successfully" into replacement characters.
            // Anything that is not mostly printable is a file, not an instruction.
            long printable = text.chars().filter(c -> c >= 0x20 && c < 0x7F).count();
            return printable > text.length() * 0.8d ? text.toLowerCase(Locale.ROOT) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String safeSubstring(String text, TextSpan span) {
        if (text == null || span.start() >= text.length()) {
            return null;
        }
        return text.substring(span.start(), Math.min(span.end(), text.length()));
    }

    private List<Evidence> toEvidence(SignalScore score, GuardrailExecutionContext context,
                                      Severity severity, double confidence) {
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
        return evidence;
    }
}
