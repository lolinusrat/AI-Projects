package com.enterprise.ai.runtime.api.wire;

import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.model.Role;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.security.CallerIdentityResolver;
import java.util.List;
import java.util.Map;

/**
 * Translates between the SDK's wire types and the runtime's domain model.
 *
 * <p>One adapter, at the edge, so the pipeline never sees a DTO. A protocol
 * revision touches this class and nothing else — the alternative, letting wire
 * records flow inward, is how a JSON field rename ends up as a change to eleven
 * stages.
 */
public class InvocationMapper {

    /**
     * Maps a payload to the runtime's request model.
     *
     * <p>Nothing is validated here; that is {@link RequestValidator}'s job.
     * Mapping and validation are separated so that a validation rule can be
     * tested without constructing a valid payload, and so this stays a pure
     * translation.
     */
    public ChatInvocation toInvocation(RuntimeProtocol.ChatPayload payload) {
        return ChatInvocation.builder()
                .promptText(payload.prompt())
                .promptId(payload.promptId())
                .promptVersion(payload.promptVersion())
                .variables(payload.variables())
                .systemPrompt(payload.systemPrompt())
                .history(toMessages(payload.messages()))
                .modelProfile(payload.modelProfile())
                .maxOutputTokens(payload.maxOutputTokens())
                .temperature(payload.temperature())
                // Rendered straight back to text: the runtime forwards a schema to
                // the gateway without interpreting it, so it is carried as opaque
                // JSON rather than as a parsed tree.
                .responseSchema(payload.responseSchema() == null ? null
                        : payload.responseSchema().toString())
                .retrieval(toRetrieval(payload.rag()))
                .approval(toApproval(payload.approval()))
                .agentId(payload.agentId())
                .cacheable(payload.cacheable())
                .evaluate(payload.evaluate())
                .build();
    }

    /** Extracts the identity the caller asserted in the body, for the resolver to reconcile. */
    public CallerIdentityResolver.BodyIdentity toBodyIdentity(RuntimeProtocol.ChatPayload payload) {
        RuntimeProtocol.CallerContext context = payload.context();
        if (context == null) {
            return CallerIdentityResolver.BodyIdentity.EMPTY;
        }
        return new CallerIdentityResolver.BodyIdentity(
                context.traceId(), context.requestId(), context.applicationId(), context.useCase(),
                context.environment(), context.region(), context.userId(), context.tenantId(),
                context.sessionId(), context.tags());
    }

    private List<Message> toMessages(List<RuntimeProtocol.WireMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return List.of();
        }
        return messages.stream()
                .filter(message -> message.content() != null)
                .map(message -> new Message(Role.parse(message.role()), message.content()))
                .toList();
    }

    private ChatInvocation.RetrievalOptions toRetrieval(RuntimeProtocol.RagOptions rag) {
        if (rag == null || !rag.enabled()) {
            return ChatInvocation.RetrievalOptions.DISABLED;
        }
        return new ChatInvocation.RetrievalOptions(true, rag.query(), rag.topK());
    }

    private ChatInvocation.ApprovalOptions toApproval(RuntimeProtocol.ApprovalOptions approval) {
        if (approval == null || !approval.required()) {
            return ChatInvocation.ApprovalOptions.NOT_REQUIRED;
        }
        return new ChatInvocation.ApprovalOptions(true, approval.reason());
    }

    // --------------------------------------------------------------- outbound

    /** Maps a completed outcome to the wire response. */
    public RuntimeProtocol.ChatResult toResult(ChatOutcome outcome) {
        return new RuntimeProtocol.ChatResult(
                outcome.content(),
                outcome.structuredJson(),
                outcome.provider(),
                outcome.model(),
                outcome.modelProfile(),
                outcome.promptVersion(),
                toWireUsage(outcome.usage()),
                toWireCost(outcome.cost()),
                outcome.finishReason().name(),
                outcome.cached(),
                outcome.evaluationScore(),
                outcome.metadata().isEmpty() ? null : outcome.metadata());
    }

    /** Maps a domain chunk to a server-sent event. */
    public RuntimeProtocol.StreamEvent toStreamEvent(StreamChunk chunk) {
        return switch (chunk) {
            case StreamChunk.Delta delta -> RuntimeProtocol.StreamEvent.delta(delta.text());
            case StreamChunk.Terminal terminal -> new RuntimeProtocol.StreamEvent(
                    RuntimeProtocol.StreamEvent.TYPE_FINAL,
                    null,
                    toWireUsage(terminal.usage()),
                    toWireCost(terminal.cost()),
                    terminal.finishReason().name(),
                    terminal.provider(),
                    terminal.model(),
                    null);
        };
    }

    public RuntimeProtocol.WireUsage toWireUsage(TokenUsage usage) {
        return new RuntimeProtocol.WireUsage(usage.inputTokens(), usage.outputTokens(),
                usage.cachedInputTokens());
    }

    public RuntimeProtocol.WireCost toWireCost(Cost cost) {
        // toPlainString, not toString: BigDecimal renders small values in
        // scientific notation, and "1.7E-4" in a cost field is a support ticket.
        return new RuntimeProtocol.WireCost(
                cost.inputCost().toPlainString(),
                cost.outputCost().toPlainString(),
                cost.currency());
    }

    /** An empty payload, so a request with no body still produces a typed validation failure. */
    public RuntimeProtocol.ChatPayload emptyPayload() {
        return new RuntimeProtocol.ChatPayload(null, null, null, Map.of(), null, List.of(),
                null, null, null, null, null, null, null, null, null, null);
    }
}
