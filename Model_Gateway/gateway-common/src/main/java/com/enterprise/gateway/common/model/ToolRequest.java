package com.enterprise.gateway.common.model;

import java.util.List;
import java.util.Objects;

/**
 * A request whose purpose is to decide which tool to call.
 *
 * <p>This is a constrained view over {@link InferenceRequest}, not a second
 * execution path: it converts to one, and the same routing, admission and
 * accounting run over it. Having it as a distinct type is what lets the
 * capability check demand tool-calling support up front, so a request that
 * needs tools can never be routed to a deployment that would silently return
 * prose instead.
 *
 * @param requestId    caller's request id
 * @param modelProfile logical model to use
 * @param messages     conversation so far
 * @param tools        the tools available; must not be empty
 * @param toolChoice   how constrained the choice is; defaults to {@link ToolChoice#REQUIRED}
 * @param parameters   sampling controls
 * @param attribution  who the request is for
 */
public record ToolRequest(
        String requestId,
        String modelProfile,
        List<Message> messages,
        List<ToolDefinition> tools,
        ToolChoice toolChoice,
        InferenceParameters parameters,
        RequestAttribution attribution) {

    public ToolRequest {
        Objects.requireNonNull(modelProfile, "modelProfile must not be null");
        Objects.requireNonNull(attribution, "attribution must not be null");
        requestId = requestId == null ? java.util.UUID.randomUUID().toString() : requestId;
        messages = List.copyOf(Objects.requireNonNull(messages, "messages must not be null"));
        tools = List.copyOf(Objects.requireNonNull(tools, "tools must not be null"));
        toolChoice = toolChoice == null ? ToolChoice.REQUIRED : toolChoice;
        parameters = parameters == null ? InferenceParameters.DEFAULTS : parameters;
        if (tools.isEmpty()) {
            throw new IllegalArgumentException("a tool request needs at least one tool definition");
        }
        if (messages.isEmpty()) {
            throw new IllegalArgumentException("a tool request needs at least one message");
        }
    }

    /** Converts to the general request shape the rest of the gateway executes. */
    public InferenceRequest toInferenceRequest() {
        return InferenceRequest.builder()
                .requestId(requestId)
                .modelProfile(modelProfile)
                .messages(messages)
                .tools(tools)
                .toolChoice(toolChoice)
                .parameters(parameters)
                .attribution(attribution)
                .build();
    }
}
