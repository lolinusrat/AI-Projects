package com.enterprise.ai.control.common.exception;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.Permission;

/**
 * The caller is authenticated but holds no role permitting this operation.
 *
 * <p>The message names the operation and the registry, not the roles that would
 * have worked. Enumerating the roles that could approve a guardrail policy tells
 * an unauthorised caller exactly whose account to go after; the person who
 * legitimately needs it can ask, and the refusal is in the audit trail either
 * way.
 */
public class AuthorizationException extends ControlPlaneException {

    public AuthorizationException(String subject, Permission permission, ConfigurationKind kind) {
        super(ErrorCode.FORBIDDEN,
                "'" + subject + "' may not " + permission.name().toLowerCase(java.util.Locale.ROOT)
                        + (kind == null ? "" : " in the " + kind.path() + " registry"));
    }

    public AuthorizationException(String message) {
        super(ErrorCode.FORBIDDEN, message);
    }
}
