package com.enterprise.ai.control.common.lifecycle;

import com.enterprise.ai.control.common.exception.ControlPlaneException;
import com.enterprise.ai.control.common.exception.ErrorCode;

/**
 * Raised when a caller asks for a lifecycle move the workflow does not permit.
 *
 * <p>The message names the states reachable from the current one. The common
 * cause of this exception is a pipeline publishing something that was never
 * submitted for review, and "APPROVED is not reachable from DRAFT; submit for
 * review first" is the difference between a fixed pipeline and a support ticket.
 */
public class IllegalLifecycleTransitionException extends ControlPlaneException {

    private final transient LifecycleState from;
    private final transient LifecycleState to;

    public IllegalLifecycleTransitionException(LifecycleState from, LifecycleState to) {
        super(ErrorCode.ILLEGAL_TRANSITION,
                "cannot move from " + from + " to " + to
                        + "; allowed from " + from + ": " + from.allowedTransitions());
        this.from = from;
        this.to = to;
    }

    public LifecycleState from() {
        return from;
    }

    public LifecycleState to() {
        return to;
    }
}
