package com.enterprise.ai.runtime.events;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings for runtime event publication. */
@ConfigurationProperties(prefix = "runtime.events")
public class RuntimeEventsProperties {

    /**
     * Events buffered for slow subscribers before the oldest are dropped.
     *
     * <p>Bounded deliberately. An unbounded buffer converts a slow consumer into
     * an out-of-memory error in the service handling customer traffic.
     */
    private int bufferSize = 1024;

    public int getBufferSize() {
        return bufferSize;
    }

    public void setBufferSize(int bufferSize) {
        this.bufferSize = bufferSize;
    }
}
