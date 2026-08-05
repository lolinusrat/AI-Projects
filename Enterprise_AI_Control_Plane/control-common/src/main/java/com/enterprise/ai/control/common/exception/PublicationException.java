package com.enterprise.ai.control.common.exception;

/** Assembly, validation or distribution of a runtime snapshot failed. */
public class PublicationException extends ControlPlaneException {

    public PublicationException(String message) {
        super(ErrorCode.PUBLICATION_FAILED, message);
    }

    public PublicationException(String message, Throwable cause) {
        super(ErrorCode.PUBLICATION_FAILED, message, cause);
    }
}
