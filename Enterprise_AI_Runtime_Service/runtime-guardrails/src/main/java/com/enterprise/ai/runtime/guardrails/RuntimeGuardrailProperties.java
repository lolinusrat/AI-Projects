package com.enterprise.ai.runtime.guardrails;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Connection settings for the Guardrail Service. */
@ConfigurationProperties(prefix = "runtime.guardrails")
public class RuntimeGuardrailProperties {

    /**
     * Base URL of the Guardrail Service.
     *
     * <p>Absent means guardrails fall back to the development heuristic, which is
     * not a security control. A production deployment sets this.
     */
    private String url;

    private Duration connectTimeout = Duration.ofSeconds(2);

    /** Transport-level backstop; the governing ceiling comes from the guardrail policy. */
    private Duration responseTimeout = Duration.ofSeconds(5);

    /**
     * Connection pool size.
     *
     * <p>Every request makes up to two guardrail calls, so this pool sizes with
     * throughput rather than with the number of instances. Too small and the
     * pending-acquire queue becomes the service's real latency limit.
     */
    private int maxConnections = 100;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getResponseTimeout() {
        return responseTimeout;
    }

    public void setResponseTimeout(Duration responseTimeout) {
        this.responseTimeout = responseTimeout;
    }

    public int getMaxConnections() {
        return maxConnections;
    }

    public void setMaxConnections(int maxConnections) {
        this.maxConnections = maxConnections;
    }
}
