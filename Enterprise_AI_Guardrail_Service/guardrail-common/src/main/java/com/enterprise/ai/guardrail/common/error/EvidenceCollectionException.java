package com.enterprise.ai.guardrail.common.error;

import java.util.Map;

/**
 * Evidence could not be captured or persisted.
 *
 * <p>A 500, and not negotiable. This service's output is a decision that somebody
 * will have to defend — to a regulator, to a customer, to an incident review — and
 * a decision with no record is not defensible. Degrading to "serve the decision,
 * drop the audit" trades a visible outage for an invisible compliance gap, which
 * is the wrong trade in a system whose entire purpose is producing evidence.
 *
 * <p>The audit writer is built so that this is rare rather than routine: writes
 * are buffered and retried, and only exhaustion of that path raises this.
 */
public class EvidenceCollectionException extends GuardrailException {

    private static final long serialVersionUID = 1L;

    public EvidenceCollectionException(String requestId, String reason, Throwable cause) {
        super(GuardrailErrorCode.EVIDENCE_PERSISTENCE_FAILED,
                "could not record guardrail evidence for request '" + requestId + "': " + reason,
                Map.of("requestId", String.valueOf(requestId)), cause);
    }
}
