package com.enterprise.ai.control.common.exception;

/**
 * The machine-readable reason a control-plane operation was refused.
 *
 * <p>Deliberately small. Callers of a management plane are scripts and pipelines
 * as often as they are people, and a pipeline can only branch on a code it can
 * enumerate. Each value maps to exactly one HTTP status at the edge.
 */
public enum ErrorCode {

    /** No object, version, or snapshot exists under the identifier given. */
    NOT_FOUND,

    /** The identifier or version already exists, or the object changed underneath the caller. */
    CONFLICT,

    /** The submitted specification is not internally valid. */
    VALIDATION_FAILED,

    /** The requested lifecycle move is not one the workflow permits from the current state. */
    ILLEGAL_TRANSITION,

    /** The configuration set is individually valid but inconsistent as a whole. */
    INCONSISTENT_CONFIGURATION,

    /** Assembly or distribution of a snapshot failed. */
    PUBLICATION_FAILED,

    /** The caller is authenticated but holds no role permitting this operation. */
    FORBIDDEN
}
