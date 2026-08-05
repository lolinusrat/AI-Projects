package com.enterprise.ai.runtime.common.model;

import java.util.Locale;

/**
 * Why generation stopped.
 *
 * <p>Names match the SDK enum so the wire value round-trips without a
 * translation table on either side.
 */
public enum FinishReason {

    /** The model finished its answer on its own. */
    STOP,

    /** Generation was cut off by the output token limit. */
    LENGTH,

    /** The provider's safety systems declined to answer. */
    CONTENT_FILTER,

    /** The model asked to invoke a tool. */
    TOOL_CALLS,

    /** Served from the runtime's response cache without calling a provider. */
    CACHED,

    /** The gateway reported something this service does not recognise. */
    UNKNOWN;

    /**
     * Parses a finish reason reported by the gateway.
     *
     * @param value the reported name, case-insensitive
     * @return the matching value, or {@link #UNKNOWN} — a finish reason this
     *         service has not been taught is not worth failing a request over
     */
    public static FinishReason parse(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return UNKNOWN;
        }
    }
}
