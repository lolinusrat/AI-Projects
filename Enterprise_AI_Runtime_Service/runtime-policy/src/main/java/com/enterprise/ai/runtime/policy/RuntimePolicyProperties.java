package com.enterprise.ai.runtime.policy;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Operator settings for policy resolution. */
@ConfigurationProperties(prefix = "runtime.policy")
public class RuntimePolicyProperties {

    /**
     * The profile executed when neither the caller nor the resolved prompt names
     * one.
     *
     * <p>A name, never a model. If this property ever needs to change because a
     * vendor deprecated something, the boundary between this service and the
     * gateway has failed.
     */
    private String defaultModelProfile = "enterprise-chat";

    public String getDefaultModelProfile() {
        return defaultModelProfile;
    }

    public void setDefaultModelProfile(String defaultModelProfile) {
        this.defaultModelProfile = defaultModelProfile;
    }
}
