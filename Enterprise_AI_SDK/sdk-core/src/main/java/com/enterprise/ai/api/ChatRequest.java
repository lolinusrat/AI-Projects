package com.enterprise.ai.api;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * An immutable request to the Enterprise AI platform.
 *
 * <p>The only mandatory input is a prompt: either literal text via
 * {@link Builder#prompt(String)} or a registry key via
 * {@link Builder#promptId(String)}. Everything else — provider, model,
 * credentials, tracing, retries, cost capture — is supplied by the platform.
 *
 * <pre>{@code
 * ChatResponse response = ai.chat(ChatRequest.builder()
 *         .promptId("customer-summary")
 *         .variable("accountId", accountId)
 *         .responseType(CustomerSummary.class)
 *         .build());
 * }</pre>
 */
public final class ChatRequest {

    private final String prompt;
    private final String promptId;
    private final String promptVersion;
    private final Map<String, Object> variables;
    private final String systemPrompt;
    private final List<Message> history;
    private final String modelProfile;
    private final Integer maxOutputTokens;
    private final Double temperature;
    private final String useCase;
    private final String userId;
    private final String tenantId;
    private final String sessionId;
    private final Map<String, String> tags;
    private final boolean ragEnabled;
    private final String ragQuery;
    private final Integer ragTopK;
    private final String agentId;
    private final boolean requiresApproval;
    private final String approvalReason;
    private final Class<?> responseType;
    private final Boolean cacheable;
    private final Duration timeout;

    private ChatRequest(Builder b) {
        if (b.prompt == null && b.promptId == null) {
            throw new IllegalArgumentException("either prompt(...) or promptId(...) must be set");
        }
        if (b.prompt != null && b.promptId != null) {
            throw new IllegalArgumentException("prompt(...) and promptId(...) are mutually exclusive");
        }
        this.prompt = b.prompt;
        this.promptId = b.promptId;
        this.promptVersion = b.promptVersion;
        this.variables = Map.copyOf(b.variables);
        this.systemPrompt = b.systemPrompt;
        this.history = List.copyOf(b.history);
        this.modelProfile = b.modelProfile;
        this.maxOutputTokens = b.maxOutputTokens;
        this.temperature = b.temperature;
        this.useCase = b.useCase;
        this.userId = b.userId;
        this.tenantId = b.tenantId;
        this.sessionId = b.sessionId;
        this.tags = Map.copyOf(b.tags);
        this.ragEnabled = b.ragEnabled;
        this.ragQuery = b.ragQuery;
        this.ragTopK = b.ragTopK;
        this.agentId = b.agentId;
        this.requiresApproval = b.requiresApproval;
        this.approvalReason = b.approvalReason;
        this.responseType = b.responseType;
        this.cacheable = b.cacheable;
        this.timeout = b.timeout;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Convenience for the common "one line of text" case. */
    public static ChatRequest of(String prompt) {
        return builder().prompt(prompt).build();
    }

    @Nullable public String prompt() { return prompt; }
    @Nullable public String promptId() { return promptId; }
    @Nullable public String promptVersion() { return promptVersion; }
    public Map<String, Object> variables() { return variables; }
    @Nullable public String systemPrompt() { return systemPrompt; }
    public List<Message> history() { return history; }
    @Nullable public String modelProfile() { return modelProfile; }
    @Nullable public Integer maxOutputTokens() { return maxOutputTokens; }
    @Nullable public Double temperature() { return temperature; }
    @Nullable public String useCase() { return useCase; }
    @Nullable public String userId() { return userId; }
    @Nullable public String tenantId() { return tenantId; }
    @Nullable public String sessionId() { return sessionId; }
    public Map<String, String> tags() { return tags; }
    public boolean ragEnabled() { return ragEnabled; }
    @Nullable public String ragQuery() { return ragQuery; }
    @Nullable public Integer ragTopK() { return ragTopK; }
    @Nullable public String agentId() { return agentId; }
    public boolean requiresApproval() { return requiresApproval; }
    @Nullable public String approvalReason() { return approvalReason; }
    @Nullable public Class<?> responseType() { return responseType; }
    @Nullable public Boolean cacheable() { return cacheable; }
    @Nullable public Duration timeout() { return timeout; }

    /** The retrieval query, defaulting to the literal prompt when not set explicitly. */
    public String effectiveRagQuery() {
        return ragQuery != null ? ragQuery : (prompt != null ? prompt : promptId);
    }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.prompt = prompt;
        b.promptId = promptId;
        b.promptVersion = promptVersion;
        b.variables = new LinkedHashMap<>(variables);
        b.systemPrompt = systemPrompt;
        b.history = new ArrayList<>(history);
        b.modelProfile = modelProfile;
        b.maxOutputTokens = maxOutputTokens;
        b.temperature = temperature;
        b.useCase = useCase;
        b.userId = userId;
        b.tenantId = tenantId;
        b.sessionId = sessionId;
        b.tags = new LinkedHashMap<>(tags);
        b.ragEnabled = ragEnabled;
        b.ragQuery = ragQuery;
        b.ragTopK = ragTopK;
        b.agentId = agentId;
        b.requiresApproval = requiresApproval;
        b.approvalReason = approvalReason;
        b.responseType = responseType;
        b.cacheable = cacheable;
        b.timeout = timeout;
        return b;
    }

    @Override
    public String toString() {
        return "ChatRequest[promptId=" + promptId + ", modelProfile=" + modelProfile
                + ", useCase=" + useCase + ", rag=" + ragEnabled + ", agent=" + agentId + "]";
    }

    /** Fluent builder for {@link ChatRequest}. */
    public static final class Builder {

        private String prompt;
        private String promptId;
        private String promptVersion;
        private Map<String, Object> variables = new LinkedHashMap<>();
        private String systemPrompt;
        private List<Message> history = new ArrayList<>();
        private String modelProfile;
        private Integer maxOutputTokens;
        private Double temperature;
        private String useCase;
        private String userId;
        private String tenantId;
        private String sessionId;
        private Map<String, String> tags = new LinkedHashMap<>();
        private boolean ragEnabled;
        private String ragQuery;
        private Integer ragTopK;
        private String agentId;
        private boolean requiresApproval;
        private String approvalReason;
        private Class<?> responseType;
        private Boolean cacheable;
        private Duration timeout;

        /** Literal prompt text. Mutually exclusive with {@link #promptId(String)}. */
        public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        /**
         * Reference to a prompt owned by the platform's control plane.
         *
         * <p>The SDK sends only this identifier. The runtime service resolves it to
         * the approved active version at request time, so prompt changes ship
         * without any application redeploying. Nothing about the prompt's content,
         * versioning or approval state exists in the SDK.
         */
        public Builder promptId(String promptId) {
            this.promptId = promptId;
            return this;
        }

        /**
         * Pin a specific prompt version instead of taking the approved active one.
         *
         * <p>Intended for reproducing a past result or holding a version steady
         * during an investigation, not as a general practice — a pinned version
         * stops receiving prompt fixes.
         */
        public Builder promptVersion(String promptVersion) {
            this.promptVersion = promptVersion;
            return this;
        }

        public Builder variable(String name, Object value) {
            this.variables.put(name, value);
            return this;
        }

        public Builder variables(Map<String, Object> variables) {
            this.variables.putAll(variables);
            return this;
        }

        public Builder systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public Builder history(List<Message> history) {
            this.history = new ArrayList<>(history);
            return this;
        }

        public Builder addMessage(Message message) {
            this.history.add(message);
            return this;
        }

        /**
         * Business-level routing profile, e.g. {@code enterprise-chat}.
         *
         * <p>A profile is a logical intent, not a model. The control plane defines
         * what it resolves to and the gateway selects the provider, so an operator
         * can change the model behind a profile without any application changing.
         * Falls back to the application's configured default when unset.
         */
        public Builder modelProfile(String modelProfile) {
            this.modelProfile = modelProfile;
            return this;
        }

        public Builder maxOutputTokens(Integer maxOutputTokens) {
            this.maxOutputTokens = maxOutputTokens;
            return this;
        }

        public Builder temperature(Double temperature) {
            this.temperature = temperature;
            return this;
        }

        /** Overrides the application-wide use case for this request only. */
        public Builder useCase(String useCase) {
            this.useCase = useCase;
            return this;
        }

        public Builder userId(String userId) {
            this.userId = userId;
            return this;
        }

        public Builder tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }

        public Builder sessionId(String sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        public Builder tag(String key, String value) {
            this.tags.put(key, value);
            return this;
        }

        /** Enables retrieval augmentation for this request. */
        public Builder enableRag(boolean enabled) {
            this.ragEnabled = enabled;
            return this;
        }

        /** Retrieval query, when it should differ from the prompt itself. */
        public Builder ragQuery(String ragQuery) {
            this.ragEnabled = true;
            this.ragQuery = ragQuery;
            return this;
        }

        public Builder ragTopK(Integer ragTopK) {
            this.ragEnabled = true;
            this.ragTopK = ragTopK;
            return this;
        }

        /** Routes the request to a named agent in the agent runtime instead of a bare model call. */
        public Builder enableAgent(String agentId) {
            this.agentId = agentId;
            return this;
        }

        /** Gates the request behind a human approval decision. */
        public Builder requiresApproval(boolean requiresApproval) {
            this.requiresApproval = requiresApproval;
            return this;
        }

        public Builder approvalReason(String approvalReason) {
            this.requiresApproval = true;
            this.approvalReason = approvalReason;
            return this;
        }

        /** Requests a JSON response bound and validated against the given type. */
        public Builder responseType(Class<?> responseType) {
            this.responseType = Objects.requireNonNull(responseType, "responseType must not be null");
            return this;
        }

        /** Explicitly opts this request in or out of the response cache. */
        public Builder cacheable(Boolean cacheable) {
            this.cacheable = cacheable;
            return this;
        }

        /** Per-request timeout override; the profile's timeout applies when unset. */
        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public ChatRequest build() {
            return new ChatRequest(this);
        }
    }
}
