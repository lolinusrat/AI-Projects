package com.enterprise.gateway.capabilities;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * What one concrete model can do, and its hard limits.
 *
 * <p>Populated from the catalog the control plane publishes. The gateway treats
 * this as authoritative and does not probe providers to discover it: a probe
 * costs a request per model per restart, races with deployments, and still
 * cannot tell you a context window.
 *
 * @param capabilities        the features this model supports
 * @param contextWindow       total tokens the model accepts across input and output
 * @param maxOutputTokens     ceiling on generated tokens, usually well below the context window
 * @param maxImages           images permitted per request, zero when {@link Capability#VISION} is absent
 * @param maxImageBytes       size ceiling per image, before base64 expansion
 * @param supportedImageTypes IANA media types the model accepts
 */
public record ModelCapabilities(
        Set<Capability> capabilities,
        int contextWindow,
        int maxOutputTokens,
        int maxImages,
        long maxImageBytes,
        List<String> supportedImageTypes) {

    /**
     * A conservative default for a model the catalog describes only partially.
     *
     * <p>Chat and streaming only, with a small window. Deliberately pessimistic:
     * an under-claimed capability produces a clear rejection the operator can
     * fix in the catalog, while an over-claimed one produces a vendor error at
     * request time that looks like an outage.
     */
    public static final ModelCapabilities MINIMAL = new ModelCapabilities(
            EnumSet.of(Capability.CHAT, Capability.STREAMING, Capability.SYSTEM_PROMPT),
            8_192, 4_096, 0, 0, List.of());

    public ModelCapabilities {
        capabilities = capabilities == null || capabilities.isEmpty()
                ? EnumSet.noneOf(Capability.class)
                : EnumSet.copyOf(capabilities);
        supportedImageTypes = supportedImageTypes == null ? List.of() : List.copyOf(supportedImageTypes);
        if (contextWindow <= 0) {
            throw new IllegalArgumentException("contextWindow must be positive, got " + contextWindow);
        }
        if (maxOutputTokens <= 0) {
            throw new IllegalArgumentException("maxOutputTokens must be positive, got " + maxOutputTokens);
        }
        if (maxOutputTokens > contextWindow) {
            throw new IllegalArgumentException(
                    "maxOutputTokens (" + maxOutputTokens + ") cannot exceed contextWindow (" + contextWindow + ")");
        }
    }

    public boolean supports(Capability capability) {
        return capabilities.contains(capability);
    }

    public boolean supportsAll(Set<Capability> required) {
        return capabilities.containsAll(required);
    }

    /** The subset of {@code required} this model does not have. */
    public Set<Capability> missing(Set<Capability> required) {
        EnumSet<Capability> missing = EnumSet.noneOf(Capability.class);
        for (Capability c : required) {
            if (!capabilities.contains(c)) {
                missing.add(c);
            }
        }
        return missing;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Fluent builder for {@link ModelCapabilities}. */
    public static final class Builder {

        private final EnumSet<Capability> capabilities = EnumSet.noneOf(Capability.class);
        private int contextWindow = 8_192;
        private int maxOutputTokens = 4_096;
        private int maxImages;
        private long maxImageBytes;
        private List<String> supportedImageTypes = List.of();

        public Builder supports(Capability... values) {
            capabilities.addAll(List.of(values));
            return this;
        }

        public Builder contextWindow(int v) { this.contextWindow = v; return this; }
        public Builder maxOutputTokens(int v) { this.maxOutputTokens = v; return this; }
        public Builder maxImages(int v) { this.maxImages = v; return this; }
        public Builder maxImageBytes(long v) { this.maxImageBytes = v; return this; }
        public Builder supportedImageTypes(List<String> v) { this.supportedImageTypes = v; return this; }

        public ModelCapabilities build() {
            return new ModelCapabilities(capabilities, contextWindow, maxOutputTokens,
                    maxImages, maxImageBytes, supportedImageTypes);
        }
    }
}
