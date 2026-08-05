package com.enterprise.ai.control.common.exception;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.lifecycle.LifecycleState;

/**
 * An attempt to edit a version that has left {@code DRAFT}.
 *
 * <p>Separate from {@link com.enterprise.ai.control.common.lifecycle.IllegalLifecycleTransitionException}
 * because the remedy is different and the message should say so. An illegal
 * transition means "you asked for the wrong move"; this means "the move is
 * fine, but this object is frozen — make a new version". Callers that conflate
 * them retry the same edit and fail identically.
 */
public class ImmutableVersionException extends ControlPlaneException {

    public ImmutableVersionException(ConfigurationKind kind, String objectId, String version,
                                     LifecycleState state) {
        super(ErrorCode.ILLEGAL_TRANSITION,
                "version " + version + " of " + kind + " '" + objectId + "' is " + state
                        + " and is immutable; create a new version instead");
    }
}
