package com.enterprise.ai.runtime.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The referenced prompt has no approved version this caller may run.
 *
 * <p>Covers three situations that are one situation from the caller's side: the
 * id does not exist, the pinned version does not exist, and the version exists
 * but is not approved. The distinction is recorded in {@code details.reason} for
 * operators without being spelled out in a way that lets a caller enumerate the
 * prompt registry by probing ids.
 */
public class PromptNotFoundException extends RuntimeServiceException {

    public PromptNotFoundException(String promptId, String version, String reason) {
        super(ErrorType.PROMPT_NOT_FOUND,
                "no approved prompt for id '" + promptId + "'"
                        + (version == null ? "" : " at version '" + version + "'"),
                details(promptId, version, reason));
    }

    /** The id is unknown to the runtime configuration cache. */
    public static PromptNotFoundException unknownId(String promptId) {
        return new PromptNotFoundException(promptId, null, "unknown_prompt_id");
    }

    /** The id is known but the requested version is not published. */
    public static PromptNotFoundException unknownVersion(String promptId, String version) {
        return new PromptNotFoundException(promptId, version, "unknown_version");
    }

    /** The version exists but has not been approved for this environment. */
    public static PromptNotFoundException notApproved(String promptId, String version) {
        return new PromptNotFoundException(promptId, version, "not_approved");
    }

    private static Map<String, Object> details(String promptId, String version, String reason) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("promptId", promptId);
        if (version != null) {
            details.put("promptVersion", version);
        }
        details.put("reason", reason);
        return details;
    }
}
