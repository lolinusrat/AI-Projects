package com.enterprise.ai.client;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.Message;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Turns a {@link ChatRequest} plus ambient configuration into the wire payload.
 *
 * <p>Package-private and shared by the blocking and streaming clients so the two
 * paths cannot drift — a flag honoured on {@code chat} but silently dropped on
 * {@code stream} is the kind of asymmetry that takes a day to find.
 */
final class PayloadFactory {

    private final SDKConfiguration configuration;
    private final StructuredOutputBinder binder;

    PayloadFactory(SDKConfiguration configuration, StructuredOutputBinder binder) {
        this.configuration = configuration;
        this.binder = binder;
    }

    RuntimeProtocol.ChatPayload create(ChatRequest request, RequestContext context) {
        JsonNode schema = request.responseType() == null ? null : binder.schemaFor(request.responseType());

        boolean ragEnabled = request.ragEnabled() || configuration.ragEnabledByDefault();
        RuntimeProtocol.RagOptions rag = ragEnabled
                ? new RuntimeProtocol.RagOptions(true, request.ragQuery(), request.ragTopK())
                : null;

        RuntimeProtocol.ApprovalOptions approval = request.requiresApproval()
                ? new RuntimeProtocol.ApprovalOptions(true, request.approvalReason())
                : null;

        return new RuntimeProtocol.ChatPayload(
                request.prompt(),
                request.promptId(),
                request.promptVersion(),
                request.variables(),
                request.systemPrompt(),
                toWireMessages(request.history()),
                request.modelProfile() != null ? request.modelProfile() : configuration.modelProfile(),
                request.maxOutputTokens(),
                request.temperature(),
                schema,
                rag,
                request.agentId(),
                approval,
                request.cacheable(),
                configuration.evaluationEnabled() ? Boolean.TRUE : null,
                toCallerContext(context));
    }

    private List<RuntimeProtocol.WireMessage> toWireMessages(List<Message> history) {
        return history.stream()
                .map(message -> new RuntimeProtocol.WireMessage(message.role().name(), message.content()))
                .toList();
    }

    private RuntimeProtocol.CallerContext toCallerContext(RequestContext context) {
        return new RuntimeProtocol.CallerContext(
                context.traceId(),
                context.requestId(),
                context.applicationId(),
                context.useCase(),
                context.environment(),
                context.region(),
                context.userId(),
                context.tenantId(),
                context.sessionId(),
                context.tags());
    }
}
