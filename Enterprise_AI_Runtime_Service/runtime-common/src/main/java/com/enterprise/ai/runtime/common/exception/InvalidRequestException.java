package com.enterprise.ai.runtime.common.exception;

import java.util.List;
import java.util.Map;

/**
 * The request could not be understood, or contradicted itself.
 *
 * <p>Raised at the edge, before any policy is resolved and before anything is
 * spent. Every message here should name the field and say what would be valid —
 * these are read by an application developer during integration, not by an
 * operator during an incident.
 */
public class InvalidRequestException extends RuntimeServiceException {

    public InvalidRequestException(String message) {
        this(List.of(message));
    }

    public InvalidRequestException(List<String> reasons) {
        super(ErrorType.INVALID_REQUEST,
                reasons.isEmpty() ? "the request is not valid" : String.join("; ", reasons),
                Map.of("reasons", List.copyOf(reasons)));
    }

    /** Neither a prompt reference nor literal prompt text was supplied. */
    public static InvalidRequestException noInstruction() {
        return new InvalidRequestException(
                "supply either 'promptId' (an approved prompt reference) or 'prompt' (literal text)");
    }

    /** Both were supplied; they are two ways of saying where the instruction comes from. */
    public static InvalidRequestException conflictingInstruction() {
        return new InvalidRequestException(
                "'promptId' and 'prompt' are mutually exclusive: supply one, not both");
    }

    /** The prompt template needs variables the caller did not send. */
    public static InvalidRequestException missingVariables(String promptId, List<String> missing) {
        return new InvalidRequestException(List.of(
                "prompt '" + promptId + "' requires variables that were not supplied: "
                        + String.join(", ", missing)));
    }
}
