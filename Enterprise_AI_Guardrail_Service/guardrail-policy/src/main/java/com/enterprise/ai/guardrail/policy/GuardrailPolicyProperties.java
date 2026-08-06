package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.policy.wire.PublishedGuardrailPolicy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** How this service reaches the Control Plane, and how long it trusts what it gets. */
@ConfigurationProperties(prefix = "guardrail.control-plane")
public class GuardrailPolicyProperties {

    /**
     * Base URL of the Control Plane.
     *
     * <p>Absent means policy is served from {@link #profiles}, which is a
     * development fixture. A production deployment sets this.
     */
    private String url;

    private Duration connectTimeout = Duration.ofSeconds(2);

    private Duration requestTimeout = Duration.ofSeconds(5);

    private int maxAttempts = 3;

    /**
     * How long a cached profile is served without checking for a newer version.
     *
     * <p>Sixty seconds is a deliberate compromise. Shorter means a Control Plane
     * round-trip in the background for every profile every few seconds, which at
     * a few hundred profiles is real load on a service sized for administration.
     * Longer means a revoked rule stays enforced noticeably after it was pulled.
     * A publication event invalidates immediately, so this is the fallback path,
     * not the normal one.
     */
    private Duration refreshAfter = Duration.ofSeconds(60);

    /**
     * How long a profile may be served after it stops being refreshable.
     *
     * <p>The bound on unsupervised enforcement. Within it, a Control Plane outage
     * is invisible to callers; beyond it, requests wait for a fetch and fail if it
     * fails. Four hours assumes a management-plane outage is noticed and fixed
     * within a working day, and that enforcing a four-hour-old approved policy is
     * preferable to enforcing none.
     */
    private Duration staleCeiling = Duration.ofHours(4);

    /** How long a "no such profile" answer is remembered, to stop a misconfigured
     *  caller from turning every request into a Control Plane round-trip. */
    private Duration negativeTtl = Duration.ofSeconds(30);

    /**
     * Profiles served when no Control Plane URL is configured.
     *
     * @see StaticControlPlaneClient
     */
    private List<PublishedGuardrailPolicy> profiles = new ArrayList<>();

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

    public Duration getRequestTimeout() {
        return requestTimeout;
    }

    public void setRequestTimeout(Duration requestTimeout) {
        this.requestTimeout = requestTimeout;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public Duration getRefreshAfter() {
        return refreshAfter;
    }

    public void setRefreshAfter(Duration refreshAfter) {
        this.refreshAfter = refreshAfter;
    }

    public Duration getStaleCeiling() {
        return staleCeiling;
    }

    public void setStaleCeiling(Duration staleCeiling) {
        this.staleCeiling = staleCeiling;
    }

    public Duration getNegativeTtl() {
        return negativeTtl;
    }

    public void setNegativeTtl(Duration negativeTtl) {
        this.negativeTtl = negativeTtl;
    }

    public List<PublishedGuardrailPolicy> getProfiles() {
        return profiles;
    }

    public void setProfiles(List<PublishedGuardrailPolicy> profiles) {
        this.profiles = profiles;
    }

    /** Whether a Control Plane is genuinely configured. */
    public boolean hasControlPlane() {
        return url != null && !url.isBlank();
    }
}
