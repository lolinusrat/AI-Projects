package com.enterprise.ai.control.common.exception;

import com.enterprise.ai.control.common.identity.ConfigurationKind;

/** No such object, or no such version of it. */
public class ConfigurationNotFoundException extends ControlPlaneException {

    public ConfigurationNotFoundException(ConfigurationKind kind, String objectId) {
        super(ErrorCode.NOT_FOUND, "no " + kind + " registered as '" + objectId + "'");
    }

    public ConfigurationNotFoundException(ConfigurationKind kind, String objectId, String version) {
        super(ErrorCode.NOT_FOUND, "no version " + version + " of " + kind + " '" + objectId + "'");
    }

    public ConfigurationNotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }
}
