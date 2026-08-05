package com.enterprise.gateway.common.error;

/**
 * A model profile does not resolve to any deployment this gateway can reach.
 *
 * <p>Either the profile is not in the catalog at all, or every deployment
 * behind it was filtered out — by region, by capability, or by being
 * administratively disabled. The message says which, because "enterprise-chat
 * not found" and "enterprise-chat has no deployment in region australia" send
 * an operator to two different places.
 */
public class ModelNotFoundException extends GatewayException {

    private final String modelProfile;

    public ModelNotFoundException(String modelProfile, String reason) {
        super(GatewayErrorCode.MODEL_NOT_FOUND,
                "model profile '" + modelProfile + "' could not be resolved: " + reason,
                false);
        this.modelProfile = modelProfile;
        detail("modelProfile", modelProfile);
        detail("reason", reason);
    }

    public static ModelNotFoundException unknownProfile(String modelProfile) {
        return new ModelNotFoundException(modelProfile, "no such profile in the model catalog");
    }

    public String modelProfile() {
        return modelProfile;
    }
}
