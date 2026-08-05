package com.enterprise.ai.runtime.usage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings for the usage ledger. */
@ConfigurationProperties(prefix = "runtime.usage")
public class RuntimeUsageProperties {

    /**
     * Rows retained by the in-memory store before the oldest are dropped.
     *
     * <p>Only relevant while the non-durable default store is in use. Bounded so
     * that a deployment which forgot to configure a real store shows up as
     * missing history rather than as a slow memory leak.
     */
    private int inMemoryCapacity = 10_000;

    public int getInMemoryCapacity() {
        return inMemoryCapacity;
    }

    public void setInMemoryCapacity(int inMemoryCapacity) {
        this.inMemoryCapacity = inMemoryCapacity;
    }
}
