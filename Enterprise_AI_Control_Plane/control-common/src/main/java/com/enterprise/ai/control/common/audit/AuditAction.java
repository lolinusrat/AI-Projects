package com.enterprise.ai.control.common.audit;

/**
 * What an audited operation did.
 *
 * <p>Coarser than the lifecycle actions, and deliberately so. An auditor asks
 * "who approved this" and "who published to production", not "who moved it from
 * UNDER_REVIEW to APPROVED" — the state machine's vocabulary is an
 * implementation detail that would date the records the first time the workflow
 * gains a state.
 */
public enum AuditAction {

    /** A new object was registered in a registry. */
    OBJECT_REGISTERED,

    /** Descriptive metadata on an object changed. Not versioned, but recorded. */
    OBJECT_METADATA_CHANGED,

    /** A new immutable version was authored. */
    VERSION_CREATED,

    /** A draft's specification was edited before submission. */
    VERSION_EDITED,

    /** A draft was submitted for review. */
    VERSION_SUBMITTED,

    /** A reviewer accepted a version. */
    VERSION_APPROVED,

    /** A reviewer sent a version back. */
    VERSION_REJECTED,

    /** A version became live. */
    VERSION_PUBLISHED,

    /** A version was superseded. */
    VERSION_DEPRECATED,

    /** A previously published version was made current again. */
    VERSION_ROLLED_BACK,

    /** A version was retired permanently. */
    VERSION_ARCHIVED,

    /** A runtime configuration snapshot was assembled and distributed. */
    SNAPSHOT_PUBLISHED,

    /** An earlier snapshot was restored. */
    SNAPSHOT_ROLLED_BACK,

    /**
     * An operation was refused because the caller lacked the role for it.
     *
     * <p>Recorded, and not only logged. A pattern of refused approvals is the
     * signal that someone is trying to push a change through, and it exists in
     * no other record if the only trace is a 403 in an access log that rotates
     * out in a fortnight.
     */
    ACCESS_DENIED
}
