package com.enterprise.gateway.common.error;

import java.util.List;

/**
 * The request needs something the resolved model cannot do.
 *
 * <p>Thrown before any provider is called. That ordering is the point: sending
 * a vision prompt to a text-only model produces either a vendor error the
 * caller cannot interpret or, worse, a plausible answer generated from the text
 * alone with the image silently dropped. Failing here makes the second outcome
 * impossible.
 *
 * <p>Never retryable, and never a reason to fail over: a second provider chosen
 * for its availability is no more likely to support vision than the first. The
 * router filters on capability <em>before</em> health for exactly this reason.
 */
public class CapabilityNotSupportedException extends GatewayException {

    private final String model;
    private final List<String> missing;

    public CapabilityNotSupportedException(String model, List<String> missing) {
        super(GatewayErrorCode.CAPABILITY_NOT_SUPPORTED,
                "model '" + model + "' does not support: " + String.join(", ", missing),
                false);
        this.model = model;
        this.missing = List.copyOf(missing);
        detail("model", model);
        detail("missingCapabilities", this.missing);
    }

    public String model() {
        return model;
    }

    /** The capabilities the request needed and the model lacks. */
    public List<String> missing() {
        return missing;
    }
}
