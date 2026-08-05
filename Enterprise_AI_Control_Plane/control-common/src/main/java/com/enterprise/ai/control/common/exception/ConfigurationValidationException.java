package com.enterprise.ai.control.common.exception;

import com.enterprise.ai.control.common.validation.ValidationIssue;
import java.util.List;

/**
 * A specification, or a set of them, that the plane refuses to accept.
 *
 * <p>Carries every issue found rather than the first, so the edge can return
 * them as a list and an author can fix them in one pass.
 */
public class ConfigurationValidationException extends ControlPlaneException {

    private final transient List<ValidationIssue> issues;

    public ConfigurationValidationException(ErrorCode code, String summary, List<ValidationIssue> issues) {
        super(code, summary + ": " + issues.size() + " issue(s) — " + issues);
        this.issues = List.copyOf(issues);
    }

    public List<ValidationIssue> issues() {
        return issues;
    }
}
