package com.enterprise.ai.runtime.common.model;

import java.util.List;
import java.util.Map;

/**
 * A validated request, in the runtime's own vocabulary.
 *
 * <p>Deliberately not the wire DTO. The edge translates the SDK protocol into
 * this type once, so the pipeline never parses JSON, and a protocol revision
 * touches one adapter rather than eleven stages.
 *
 * <p>Every field is a <em>reference</em> or a preference, never a resolved
 * decision: a prompt id rather than prompt text, a model profile rather than a
 * model. The caller cannot route around policy by naming a model or supplying
 * its own prompt version, because there is nowhere on this type to say either.
 *
 * @param promptText     literal prompt text, for ad hoc and low-risk calls; null when {@code promptId} is used
 * @param promptId       reference to an approved prompt in the control plane; null when {@code promptText} is used
 * @param promptVersion  a specific approved version to pin; null resolves to the current approved version
 * @param variables      values substituted into the resolved template
 * @param systemPrompt   caller-supplied system framing, honoured only where policy permits it
 * @param history        prior conversation turns, oldest first
 * @param modelProfile   the operator-owned routing policy to execute, e.g. {@code enterprise-chat}
 * @param maxOutputTokens caller's ceiling; the resolved profile's ceiling still wins if lower
 * @param temperature    caller's sampling preference, subject to the same clamping
 * @param responseSchema opaque JSON Schema, forwarded to the gateway for constrained decoding
 *                       and parsed only by the evaluation stage
 * @param retrieval      retrieval options
 * @param approval       approval options
 * @param agentId        reference to a registered agent definition, when the call is agentic
 * @param cacheable      caller's opt-in or opt-out of the response cache; policy may still refuse
 * @param evaluate       caller's request for evaluation; policy decides what actually runs
 */
public record ChatInvocation(
        String promptText,
        String promptId,
        String promptVersion,
        Map<String, Object> variables,
        String systemPrompt,
        List<Message> history,
        String modelProfile,
        Integer maxOutputTokens,
        Double temperature,
        String responseSchema,
        RetrievalOptions retrieval,
        ApprovalOptions approval,
        String agentId,
        Boolean cacheable,
        Boolean evaluate) {

    public ChatInvocation {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
        history = history == null ? List.of() : List.copyOf(history);
        retrieval = retrieval == null ? RetrievalOptions.DISABLED : retrieval;
        approval = approval == null ? ApprovalOptions.NOT_REQUIRED : approval;
    }

    /** Whether the instruction comes from the prompt registry rather than the caller. */
    public boolean isPromptReference() {
        return promptId != null && !promptId.isBlank();
    }

    /** Whether the caller opted out of the response cache explicitly. */
    public boolean cacheOptOut() {
        return Boolean.FALSE.equals(cacheable);
    }

    /** Whether the caller asked for evaluation. Policy still decides what runs. */
    public boolean evaluationRequested() {
        return Boolean.TRUE.equals(evaluate);
    }

    /**
     * @param enabled whether to augment the prompt with retrieved context
     * @param query   retrieval query when it differs from the composed prompt
     * @param topK    number of documents to retrieve; the policy's ceiling still applies
     */
    public record RetrievalOptions(boolean enabled, String query, Integer topK) {

        public static final RetrievalOptions DISABLED = new RetrievalOptions(false, null, null);
    }

    /**
     * @param required whether the caller has declared this call needs human approval
     * @param reason   justification shown to the reviewer
     */
    public record ApprovalOptions(boolean required, String reason) {

        public static final ApprovalOptions NOT_REQUIRED = new ApprovalOptions(false, null);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Fluent builder; used by the edge adapter and extensively by tests. */
    public static final class Builder {

        private String promptText;
        private String promptId;
        private String promptVersion;
        private Map<String, Object> variables = Map.of();
        private String systemPrompt;
        private List<Message> history = List.of();
        private String modelProfile;
        private Integer maxOutputTokens;
        private Double temperature;
        private String responseSchema;
        private RetrievalOptions retrieval = RetrievalOptions.DISABLED;
        private ApprovalOptions approval = ApprovalOptions.NOT_REQUIRED;
        private String agentId;
        private Boolean cacheable;
        private Boolean evaluate;

        public Builder promptText(String promptText) { this.promptText = promptText; return this; }
        public Builder promptId(String promptId) { this.promptId = promptId; return this; }
        public Builder promptVersion(String promptVersion) { this.promptVersion = promptVersion; return this; }
        public Builder variables(Map<String, Object> variables) { this.variables = variables; return this; }
        public Builder systemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; return this; }
        public Builder history(List<Message> history) { this.history = history; return this; }
        public Builder modelProfile(String modelProfile) { this.modelProfile = modelProfile; return this; }
        public Builder maxOutputTokens(Integer maxOutputTokens) { this.maxOutputTokens = maxOutputTokens; return this; }
        public Builder temperature(Double temperature) { this.temperature = temperature; return this; }
        public Builder responseSchema(String responseSchema) { this.responseSchema = responseSchema; return this; }
        public Builder retrieval(RetrievalOptions retrieval) { this.retrieval = retrieval; return this; }
        public Builder approval(ApprovalOptions approval) { this.approval = approval; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder cacheable(Boolean cacheable) { this.cacheable = cacheable; return this; }
        public Builder evaluate(Boolean evaluate) { this.evaluate = evaluate; return this; }

        public ChatInvocation build() {
            return new ChatInvocation(promptText, promptId, promptVersion, variables, systemPrompt,
                    history, modelProfile, maxOutputTokens, temperature, responseSchema,
                    retrieval, approval, agentId, cacheable, evaluate);
        }
    }
}
