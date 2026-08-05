package com.enterprise.gateway.common.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * A provider-neutral inference request: the only request shape that crosses the
 * Runtime Service to Model Gateway boundary.
 *
 * <p>The caller names a {@code modelProfile} — a logical model such as
 * {@code enterprise-chat} — and never a provider or a vendor model name. The
 * gateway resolves that to a concrete deployment. This is the single most
 * important property of the whole component: as long as callers cannot name
 * {@code claude-sonnet-5}, migrating off it is a catalog edit rather than a
 * coordinated release across every consuming team.
 *
 * <p>Instances are deeply immutable and safe to share across the retry and
 * failover attempts that may execute concurrently on different event loops.
 */
public final class InferenceRequest {

    private final String requestId;
    private final String modelProfile;
    private final List<Message> messages;
    private final InferenceParameters parameters;
    private final List<ToolDefinition> tools;
    private final ToolChoice toolChoice;
    private final ResponseFormat responseFormat;
    private final RequestAttribution attribution;
    private final boolean stream;
    private final Map<String, String> metadata;

    private InferenceRequest(Builder b) {
        this.requestId = b.requestId == null ? java.util.UUID.randomUUID().toString() : b.requestId;
        this.modelProfile = Objects.requireNonNull(b.modelProfile, "modelProfile must not be null");
        this.messages = List.copyOf(Objects.requireNonNull(b.messages, "messages must not be null"));
        this.parameters = b.parameters == null ? InferenceParameters.DEFAULTS : b.parameters;
        this.tools = b.tools == null ? List.of() : List.copyOf(b.tools);
        this.toolChoice = b.toolChoice == null ? ToolChoice.AUTO : b.toolChoice;
        this.responseFormat = b.responseFormat == null ? ResponseFormat.TEXT : b.responseFormat;
        this.attribution = Objects.requireNonNull(b.attribution, "attribution must not be null");
        this.stream = b.stream;
        this.metadata = b.metadata == null ? Map.of() : Map.copyOf(b.metadata);

        if (this.messages.isEmpty()) {
            throw new IllegalArgumentException("an inference request needs at least one message");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public String requestId() { return requestId; }
    public String modelProfile() { return modelProfile; }
    public List<Message> messages() { return messages; }
    public InferenceParameters parameters() { return parameters; }
    public List<ToolDefinition> tools() { return tools; }
    public ToolChoice toolChoice() { return toolChoice; }
    public ResponseFormat responseFormat() { return responseFormat; }
    public RequestAttribution attribution() { return attribution; }
    public boolean stream() { return stream; }
    public Map<String, String> metadata() { return metadata; }

    /** The system messages, which several providers require hoisted out of the message list. */
    public List<Message> systemMessages() {
        return messages.stream().filter(m -> m.role() == Role.SYSTEM).toList();
    }

    /** Every message that is not a system message, in order. */
    public List<Message> conversationMessages() {
        return messages.stream().filter(m -> m.role() != Role.SYSTEM).toList();
    }

    public boolean hasTools() {
        return !tools.isEmpty();
    }

    public boolean isMultimodal() {
        return messages.stream().anyMatch(Message::isMultimodal);
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    @Override
    public String toString() {
        return "InferenceRequest[id=" + requestId + ", profile=" + modelProfile
                + ", messages=" + messages.size() + ", tools=" + tools.size()
                + ", stream=" + stream + ", app=" + attribution.applicationId() + "]";
    }

    /** Fluent builder for {@link InferenceRequest}. */
    public static final class Builder {

        private String requestId;
        private String modelProfile;
        private List<Message> messages = new ArrayList<>();
        private InferenceParameters parameters;
        private List<ToolDefinition> tools;
        private ToolChoice toolChoice;
        private ResponseFormat responseFormat;
        private RequestAttribution attribution;
        private boolean stream;
        private Map<String, String> metadata;

        private Builder() {
        }

        private Builder(InferenceRequest from) {
            this.requestId = from.requestId;
            this.modelProfile = from.modelProfile;
            this.messages = new ArrayList<>(from.messages);
            this.parameters = from.parameters;
            this.tools = from.tools;
            this.toolChoice = from.toolChoice;
            this.responseFormat = from.responseFormat;
            this.attribution = from.attribution;
            this.stream = from.stream;
            this.metadata = from.metadata;
        }

        public Builder requestId(@Nullable String v) { this.requestId = v; return this; }
        public Builder modelProfile(String v) { this.modelProfile = v; return this; }
        public Builder messages(List<Message> v) { this.messages = new ArrayList<>(v); return this; }
        public Builder message(Message v) { this.messages.add(v); return this; }
        public Builder parameters(InferenceParameters v) { this.parameters = v; return this; }
        public Builder tools(List<ToolDefinition> v) { this.tools = v; return this; }
        public Builder toolChoice(ToolChoice v) { this.toolChoice = v; return this; }
        public Builder responseFormat(ResponseFormat v) { this.responseFormat = v; return this; }
        public Builder attribution(RequestAttribution v) { this.attribution = v; return this; }
        public Builder stream(boolean v) { this.stream = v; return this; }
        public Builder metadata(Map<String, String> v) { this.metadata = v; return this; }

        public InferenceRequest build() {
            return new InferenceRequest(this);
        }
    }
}
