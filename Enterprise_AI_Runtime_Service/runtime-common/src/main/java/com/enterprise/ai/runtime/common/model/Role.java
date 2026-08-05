package com.enterprise.ai.runtime.common.model;

import java.util.Locale;

/** Who produced a conversation turn. Mirrors the SDK's {@code Role} enum names on the wire. */
public enum Role {

    /** Operator instructions that frame the whole conversation. */
    SYSTEM,

    /** Input from the end user or the calling application. */
    USER,

    /** Output previously produced by the model. */
    ASSISTANT;

    /**
     * Parses a role received on the wire.
     *
     * @param value role name, case-insensitive
     * @return the matching role, defaulting to {@link #USER}
     */
    public static Role parse(String value) {
        if (value == null || value.isBlank()) {
            return USER;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            // An unknown role is safest treated as untrusted user content rather
            // than as operator instruction.
            return USER;
        }
    }
}
