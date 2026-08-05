package com.enterprise.ai.control.common.validation;

import com.enterprise.ai.control.common.exception.ConfigurationValidationException;
import com.enterprise.ai.control.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Accumulates everything wrong with a configuration before reporting any of it.
 *
 * <p>Fail-fast validation is the wrong shape for a management plane. An author
 * submitting a use case that names three policies that do not exist should be
 * told about all three, not sent round the loop once per missing reference —
 * particularly when the loop involves a review. So validators collect, and only
 * the caller decides when to throw.
 *
 * <p>Mutable by design, and never shared between threads: one instance belongs
 * to one validation pass.
 */
public final class ValidationResult {

    private final List<ValidationIssue> issues = new ArrayList<>();

    public static ValidationResult empty() {
        return new ValidationResult();
    }

    /** Records an issue. */
    public ValidationResult add(String path, String message) {
        issues.add(new ValidationIssue(path, message));
        return this;
    }

    /** Records an issue only when {@code condition} holds. */
    public ValidationResult addIf(boolean condition, String path, String message) {
        if (condition) {
            add(path, message);
        }
        return this;
    }

    /** Absorbs the issues of a nested validation pass. */
    public ValidationResult merge(ValidationResult other) {
        issues.addAll(other.issues);
        return this;
    }

    public ValidationResult addAll(Collection<ValidationIssue> more) {
        issues.addAll(more);
        return this;
    }

    public boolean isValid() {
        return issues.isEmpty();
    }

    public List<ValidationIssue> issues() {
        return List.copyOf(issues);
    }

    /**
     * Throws with every issue collected, or returns quietly.
     *
     * @param code    distinguishes a malformed specification from a set of
     *                specifications that are each fine but disagree with each other
     * @param summary what was being validated
     */
    public void throwIfInvalid(ErrorCode code, String summary) {
        if (!isValid()) {
            throw new ConfigurationValidationException(code, summary, issues());
        }
    }

    /** Throws a {@link ErrorCode#VALIDATION_FAILED} on any issue. */
    public void throwIfInvalid(String summary) {
        throwIfInvalid(ErrorCode.VALIDATION_FAILED, summary);
    }
}
