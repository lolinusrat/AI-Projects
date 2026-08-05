package com.enterprise.ai.control.common.identity;

import java.util.Objects;

/**
 * A pointer from one configuration object to another.
 *
 * <p>References are declared, not inferred from a string field somewhere in a
 * specification. That is what lets the plane answer two questions it must be
 * able to answer before it publishes anything: does everything this object names
 * actually exist, and do the references form a cycle. Both are graph questions,
 * and a graph you have to discover by reflection over specification fields is a
 * graph that will miss an edge the day someone adds a field.
 *
 * <p>Deliberately untyped as to version. A use case references
 * {@code model-profile:enterprise-chat}, not a version of it, so publishing a new
 * approved version of the profile does not require re-approving every use case
 * that names it. Pinning would move the whole platform to a lockstep release.
 *
 * @param kind     what is being referenced
 * @param objectId the referenced object's stable identifier
 */
public record ConfigurationRef(ConfigurationKind kind, String objectId) {

    public ConfigurationRef {
        Objects.requireNonNull(kind, "kind");
        if (objectId == null || objectId.isBlank()) {
            throw new IllegalArgumentException("a " + kind + " reference needs an objectId");
        }
        objectId = objectId.trim();
    }

    /** Builds a reference, or null when {@code objectId} is absent — optional references are common. */
    public static ConfigurationRef of(ConfigurationKind kind, String objectId) {
        return objectId == null || objectId.isBlank() ? null : new ConfigurationRef(kind, objectId);
    }

    @Override
    public String toString() {
        return kind.path() + ":" + objectId;
    }
}
