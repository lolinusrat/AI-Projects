package com.enterprise.gateway.common.error;

/**
 * The request was malformed or self-contradictory, and no provider will fix it.
 *
 * <p>Raised by admission control for things that are wrong independently of
 * which model serves them: an empty message list, an attachment over the
 * gateway's size ceiling, a tool choice naming a tool that was not declared.
 */
public class InvalidRequestException extends GatewayException {

    public InvalidRequestException(String message) {
        super(GatewayErrorCode.INVALID_REQUEST, message, false);
    }

    public InvalidRequestException(String field, String message) {
        super(GatewayErrorCode.INVALID_REQUEST, message, false);
        detail("field", field);
    }
}
