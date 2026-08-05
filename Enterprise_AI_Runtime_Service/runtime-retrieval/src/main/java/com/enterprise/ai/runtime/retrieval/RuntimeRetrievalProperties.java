package com.enterprise.ai.runtime.retrieval;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Operator settings for retrieval. */
@ConfigurationProperties(prefix = "runtime.retrieval")
public class RuntimeRetrievalProperties {

    /** Documents retrieved when the caller names no {@code topK}. */
    private int defaultTopK = 5;

    /**
     * Ceiling on {@code topK}, whatever the caller asks for.
     *
     * <p>An unbounded {@code topK} is a denial-of-service vector against the
     * retrieval store and a way to burn the whole context window on one request.
     */
    private int maximumTopK = 20;

    /**
     * Whether a retriever failure fails the request.
     *
     * <p>Default false, which suits a best-effort assistant: an answer without
     * retrieved context is usually better than no answer. Set true for
     * citation-required use cases, where a confident answer with no grounding is
     * precisely the failure retrieval exists to prevent.
     */
    private boolean failOnError = false;

    public int getDefaultTopK() {
        return defaultTopK;
    }

    public void setDefaultTopK(int defaultTopK) {
        this.defaultTopK = defaultTopK;
    }

    public int getMaximumTopK() {
        return maximumTopK;
    }

    public void setMaximumTopK(int maximumTopK) {
        this.maximumTopK = maximumTopK;
    }

    public boolean isFailOnError() {
        return failOnError;
    }

    public void setFailOnError(boolean failOnError) {
        this.failOnError = failOnError;
    }
}
