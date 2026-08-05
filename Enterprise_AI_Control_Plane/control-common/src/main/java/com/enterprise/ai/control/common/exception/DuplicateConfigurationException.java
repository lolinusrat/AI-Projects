package com.enterprise.ai.control.common.exception;

import com.enterprise.ai.control.common.identity.ConfigurationKind;

/**
 * An identifier or a version that already exists.
 *
 * <p>The version case is the one that matters. Re-submitting {@code 2.1.0} of a
 * published prompt is an attempt to change what {@code 2.1.0} means, and every
 * usage record already written against that string would silently start
 * referring to different text. Immutability of published versions is enforced
 * here and by a unique constraint in the schema, because a check that exists
 * only in application code stops applying the moment a second writer appears.
 */
public class DuplicateConfigurationException extends ControlPlaneException {

    public DuplicateConfigurationException(ConfigurationKind kind, String objectId) {
        super(ErrorCode.CONFLICT, kind + " '" + objectId + "' is already registered");
    }

    public DuplicateConfigurationException(ConfigurationKind kind, String objectId, String version) {
        super(ErrorCode.CONFLICT,
                "version " + version + " of " + kind + " '" + objectId
                        + "' already exists and published versions are immutable");
    }

    public DuplicateConfigurationException(String message) {
        super(ErrorCode.CONFLICT, message);
    }
}
