package com.enterprise.ai.guardrail.common.decision;

/** Which side of inference an evaluation covers. */
public enum Phase {

    /** Before the model is called: what the caller submitted. */
    INPUT,

    /** After the model has answered: what it generated. */
    OUTPUT;

    /** The lower-case wire form used by the Runtime Service protocol. */
    public String wireName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
