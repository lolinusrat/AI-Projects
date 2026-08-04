package com.enterprise.ai.api;

/**
 * Normalised reason a generation stopped, mapped from provider-specific values.
 */
public enum FinishReason {

    /** The model finished its answer on its own. */
    STOP,

    /** Generation was cut off by the output token limit. */
    LENGTH,

    /** The provider's safety systems declined to answer. */
    CONTENT_FILTER,

    /** The response was served from the SDK's response cache. */
    CACHED,

    /** Provider reported something the SDK does not recognise. */
    UNKNOWN
}
