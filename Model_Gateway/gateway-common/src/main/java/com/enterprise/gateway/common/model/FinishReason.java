package com.enterprise.gateway.common.model;

/**
 * Normalised reason a generation stopped, mapped from provider-specific values.
 *
 * <p>Adapters map their vendor's vocabulary onto this and never pass a raw
 * value through. {@link #UNKNOWN} exists so that a provider inventing a new
 * stop reason degrades to a mapped response rather than an exception.
 */
public enum FinishReason {

    /** The model finished its answer on its own. */
    STOP,

    /** Generation was cut off by the output token limit. */
    LENGTH,

    /** The model stopped in order to call one or more tools. */
    TOOL_CALLS,

    /** The provider's safety systems declined to answer. */
    CONTENT_FILTER,

    /** The provider reported something the adapter does not recognise. */
    UNKNOWN
}
