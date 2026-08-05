package com.enterprise.ai.runtime.common.prompt;

import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.model.Role;
import java.util.List;
import java.util.Objects;

/**
 * The final prompt, ready to be handed to the gateway.
 *
 * <p>System framing is kept separate from the turns rather than folded in as a
 * first message. Two reasons: providers model it separately, and — more
 * importantly here — the guardrail stage needs to know which text an operator
 * authored and which text a user supplied. Once they are concatenated, that
 * distinction is unrecoverable, and prompt-injection detection degrades to
 * guesswork.
 *
 * @param system   operator-authored framing, after variable substitution
 * @param messages conversation turns, oldest first, ending with the current user turn
 */
public record ComposedPrompt(String system, List<Message> messages) {

    public ComposedPrompt {
        messages = messages == null ? List.of() : List.copyOf(messages);
    }

    /** The concatenated user-supplied text, which is what input guardrails inspect. */
    public String userText() {
        return messages.stream()
                .filter(message -> message.role() == Role.USER)
                .map(Message::content)
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");
    }

    /** Every turn's text plus system framing, for cache keying and token estimation. */
    public String fullText() {
        StringBuilder text = new StringBuilder();
        if (system != null) {
            text.append(system).append('\n');
        }
        for (Message message : messages) {
            text.append(message.role().name()).append(':').append(message.content()).append('\n');
        }
        return text.toString();
    }

    /** Returns a copy with an extra turn appended. */
    public ComposedPrompt withMessage(Message message) {
        Objects.requireNonNull(message, "message");
        List<Message> extended = new java.util.ArrayList<>(messages);
        extended.add(message);
        return new ComposedPrompt(system, extended);
    }

    /** Returns a copy whose system framing has been replaced. */
    public ComposedPrompt withSystem(String replacement) {
        return new ComposedPrompt(replacement, messages);
    }
}
