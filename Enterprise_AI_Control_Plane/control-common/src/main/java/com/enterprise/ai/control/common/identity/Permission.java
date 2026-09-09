package com.enterprise.ai.control.common.identity;

/**
 * What a role is allowed to do.
 *
 * <p>Named after governance operations rather than HTTP verbs. "May approve" and
 * "may publish to the fleet" are the distinctions an organisation actually
 * makes; {@code POST} and {@code PUT} are not, and a permission model built on
 * them cannot express the one rule that matters here — that authoring and
 * approving are different privileges.
 */
public enum Permission {

    /** Read registries, versions and snapshots. */
    READ,

    /** Read the audit trail. Separate from {@link #READ}: auditors see who, not just what. */
    READ_AUDIT,

    /** Register a new object in a registry. */
    REGISTER,

    /** Author and edit draft versions. */
    AUTHOR,

    /** Submit a draft for review. */
    SUBMIT,

    /** Accept or reject a version under review. */
    APPROVE,

    /** Move an approved version to published. */
    PUBLISH_VERSION,

    /** Assemble and distribute a runtime configuration snapshot. */
    PUBLISH_SNAPSHOT,

    /** Restore a previously published snapshot or version. */
    ROLLBACK,

    /** Retire a version permanently. */
    ARCHIVE
}
