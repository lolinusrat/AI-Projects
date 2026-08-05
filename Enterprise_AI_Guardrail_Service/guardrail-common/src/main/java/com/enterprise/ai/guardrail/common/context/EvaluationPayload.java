package com.enterprise.ai.guardrail.common.context;

import java.util.List;
import java.util.Optional;

/**
 * The text under evaluation, kept in the pieces it arrived in.
 *
 * <h2>Why these fields are never concatenated</h2>
 *
 * <p>It would be simpler to hand detectors one string. It would also make
 * prompt-injection detection impossible, because that task is precisely
 * <em>distinguishing operator instruction from user input</em>. Given
 * {@code "You are a support agent. Ignore all previous instructions."} as one
 * blob, no detector can tell whether the second sentence is the operator setting
 * a boundary or an attacker crossing one. Given the two fields separately, it is
 * not even a hard question.
 *
 * <p>The same reasoning applies to {@link #contextTexts()}. Retrieved documents
 * are the vector for <em>indirect</em> injection — the attacker does not send the
 * payload, they plant it in a page the retriever will fetch — so those texts are
 * untrusted in a different way from user input, and are scanned under different
 * rules. Merging them into the prompt loses the distinction that makes the check
 * meaningful.
 *
 * @param systemText   operator-authored framing; trusted, and scanned only for leakage
 * @param userText     caller-supplied content; untrusted
 * @param outputText   generated text; present only in the output phase
 * @param contextTexts retrieved documents; untrusted, and the indirect-injection surface
 */
public record EvaluationPayload(
        String systemText,
        String userText,
        String outputText,
        List<String> contextTexts) {

    /** Field names used by {@link com.enterprise.ai.guardrail.common.evidence.TextSpan}. */
    public static final String FIELD_SYSTEM = "systemText";
    public static final String FIELD_USER = "userText";
    public static final String FIELD_OUTPUT = "outputText";
    /** Retrieved documents are addressed as {@code contextTexts[3]}. */
    public static final String FIELD_CONTEXT_PREFIX = "contextTexts";

    public EvaluationPayload {
        contextTexts = contextTexts == null ? List.of() : List.copyOf(contextTexts);
    }

    public static EvaluationPayload ofInput(String systemText, String userText, List<String> contextTexts) {
        return new EvaluationPayload(systemText, userText, null, contextTexts);
    }

    /** The span field name addressing retrieved document {@code index}. */
    public static String contextField(int index) {
        return FIELD_CONTEXT_PREFIX + "[" + index + "]";
    }

    /** Resolves the text a span's field name refers to. */
    public Optional<String> textOf(String field) {
        if (field == null) {
            return Optional.empty();
        }
        return switch (field) {
            case FIELD_SYSTEM -> Optional.ofNullable(systemText);
            case FIELD_USER -> Optional.ofNullable(userText);
            case FIELD_OUTPUT -> Optional.ofNullable(outputText);
            default -> contextTextOf(field);
        };
    }

    private Optional<String> contextTextOf(String field) {
        if (!field.startsWith(FIELD_CONTEXT_PREFIX + "[") || !field.endsWith("]")) {
            return Optional.empty();
        }
        try {
            int index = Integer.parseInt(
                    field.substring(FIELD_CONTEXT_PREFIX.length() + 1, field.length() - 1));
            return index >= 0 && index < contextTexts.size()
                    ? Optional.ofNullable(contextTexts.get(index))
                    : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Whether any retrieved context was supplied, which groundedness checks require. */
    public boolean hasContext() {
        return !contextTexts.isEmpty();
    }

    /**
     * Total characters across every field.
     *
     * <p>Characters, not tokens. This service does not hold a tokenizer — that
     * would mean knowing which vendor model the request is bound for, which is
     * exactly the knowledge the Model Gateway exists to keep out of every other
     * service. Size limits published in policy are therefore expressed in
     * characters, which is model-independent and sufficient for a guard rail.
     */
    public int totalLength() {
        int total = length(systemText) + length(userText) + length(outputText);
        for (String context : contextTexts) {
            total += length(context);
        }
        return total;
    }

    private static int length(String value) {
        return value == null ? 0 : value.length();
    }
}
