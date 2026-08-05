package com.enterprise.gateway.capabilities;

import java.util.EnumSet;
import java.util.Set;

/**
 * What an <em>adapter</em> has implemented, as opposed to what a model can do.
 *
 * <p>The distinction is not pedantic. A vendor may offer tool calling on a
 * model while this gateway's adapter for that vendor has not yet mapped it. In
 * that situation the catalog is right to say the model supports tool calling
 * and the gateway is still unable to use it. Capability checks intersect the
 * two, so an unimplemented adapter feature produces the same clean rejection as
 * an incapable model rather than a confusing mapping failure at dispatch.
 *
 * @param supported    features this adapter has implemented
 * @param providerId   the provider this describes
 * @param wireProtocol short identifier of the wire format, e.g. {@code openai-chat-completions}
 */
public record ProviderCapabilities(String providerId, Set<Capability> supported, String wireProtocol) {

    public ProviderCapabilities {
        supported = supported == null || supported.isEmpty()
                ? EnumSet.noneOf(Capability.class)
                : EnumSet.copyOf(supported);
    }

    public boolean supports(Capability capability) {
        return supported.contains(capability);
    }

    /**
     * What is usable in practice: the intersection of what the model can do and
     * what this adapter has implemented.
     */
    public ModelCapabilities intersect(ModelCapabilities model) {
        EnumSet<Capability> usable = EnumSet.noneOf(Capability.class);
        for (Capability c : model.capabilities()) {
            if (supported.contains(c)) {
                usable.add(c);
            }
        }
        return new ModelCapabilities(usable, model.contextWindow(), model.maxOutputTokens(),
                model.maxImages(), model.maxImageBytes(), model.supportedImageTypes());
    }
}
