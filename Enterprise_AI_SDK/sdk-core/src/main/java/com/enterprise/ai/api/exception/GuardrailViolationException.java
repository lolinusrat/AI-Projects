package com.enterprise.ai.api.exception;

import java.util.List;

/**
 * A guardrail blocked the request or response outright.
 *
 * <p>Guardrails that only redact content do not throw; this is raised for
 * violations the platform refuses to let through at all.
 *
 * <p>This class is the SDK's entire involvement with guardrails: an error
 * contract. Policy definition lives in the control plane and enforcement runs in
 * the guardrail service behind the runtime service, because a guardrail an
 * application could bypass — or forget to upgrade — is not a control.
 */
public class GuardrailViolationException extends EnterpriseAIException {

    private final String guardrailId;
    private final List<String> reasons;

    public GuardrailViolationException(String guardrailId, List<String> reasons) {
        super("guardrail '" + guardrailId + "' blocked the request: " + String.join("; ", reasons));
        this.guardrailId = guardrailId;
        this.reasons = List.copyOf(reasons);
    }

    public String guardrailId() {
        return guardrailId;
    }

    public List<String> reasons() {
        return reasons;
    }
}
