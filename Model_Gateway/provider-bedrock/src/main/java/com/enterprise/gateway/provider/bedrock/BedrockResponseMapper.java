package com.enterprise.gateway.provider.bedrock;

import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.TokenUsage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.StopReason;

/** Normalises Bedrock Converse responses into the gateway's model. */
public class BedrockResponseMapper {

    private final String providerId;

    public BedrockResponseMapper(String providerId) {
        this.providerId = providerId;
    }

    /** Maps a completed response. */
    public ChatResponse toChatResponse(ConverseResponse response, String requestedModel, Duration latency) {
        List<ContentPart> content = new ArrayList<>();
        if (response.output() != null && response.output().message() != null) {
            for (ContentBlock block : response.output().message().content()) {
                if (block.text() != null) {
                    content.add(new ContentPart.Text(block.text()));
                } else if (block.toolUse() != null) {
                    content.add(new ContentPart.ToolCall(
                            block.toolUse().toolUseId(),
                            block.toolUse().name(),
                            documentToJson(block.toolUse().input())));
                }
            }
        }

        return new ChatResponse(
                content,
                requestedModel,
                providerId,
                toFinishReason(response.stopReason()),
                toUsage(response.usage()),
                latency,
                response.responseMetadata() == null ? null : response.responseMetadata().requestId(),
                Map.of());
    }

    /**
     * Normalises token usage.
     *
     * <p>Converse reports cache reads and writes only for models and regions that
     * support prompt caching, and reports them as siblings of {@code inputTokens}
     * in the same way Anthropic does — so cache reads are folded into the input
     * total to satisfy the gateway's subset invariant.
     */
    public TokenUsage toUsage(
            @Nullable software.amazon.awssdk.services.bedrockruntime.model.TokenUsage usage) {
        if (usage == null) {
            return TokenUsage.ZERO;
        }
        long uncachedInput = value(usage.inputTokens());
        long cacheRead = value(usage.cacheReadInputTokens());
        long cacheWrite = value(usage.cacheWriteInputTokens());

        return new TokenUsage(
                uncachedInput + cacheRead,
                value(usage.outputTokens()),
                cacheRead,
                cacheWrite,
                0);
    }

    /** Maps the vendor's stop reason. */
    public FinishReason toFinishReason(@Nullable StopReason reason) {
        if (reason == null) {
            return FinishReason.UNKNOWN;
        }
        return switch (reason) {
            case END_TURN, STOP_SEQUENCE -> FinishReason.STOP;
            case MAX_TOKENS -> FinishReason.LENGTH;
            case TOOL_USE -> FinishReason.TOOL_CALLS;
            case CONTENT_FILTERED, GUARDRAIL_INTERVENED -> FinishReason.CONTENT_FILTER;
            default -> FinishReason.UNKNOWN;
        };
    }

    /**
     * Renders an SDK {@link Document} back to JSON text.
     *
     * <p>The neutral model carries tool arguments as the raw string a model
     * emitted, so the SDK's parsed tree has to be re-serialised. Done by hand
     * rather than through Jackson because {@code Document} is not a Jackson type
     * and adding a custom serialiser for one call site would be more code than
     * this walk.
     */
    public String documentToJson(@Nullable Document document) {
        if (document == null || document.isNull()) {
            return "{}";
        }
        StringBuilder out = new StringBuilder();
        write(document, out);
        return out.toString();
    }

    private void write(Document document, StringBuilder out) {
        if (document.isNull()) {
            out.append("null");
        } else if (document.isMap()) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<String, Document> entry : document.asMap().entrySet()) {
                if (!first) {
                    out.append(',');
                }
                first = false;
                quote(entry.getKey(), out);
                out.append(':');
                write(entry.getValue(), out);
            }
            out.append('}');
        } else if (document.isList()) {
            out.append('[');
            List<Document> items = document.asList();
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) {
                    out.append(',');
                }
                write(items.get(i), out);
            }
            out.append(']');
        } else if (document.isBoolean()) {
            out.append(document.asBoolean());
        } else if (document.isNumber()) {
            out.append(document.asNumber().stringValue());
        } else {
            quote(document.asString(), out);
        }
    }

    private void quote(String value, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }

    private static long value(@Nullable Integer boxed) {
        return boxed == null ? 0 : Math.max(boxed, 0);
    }
}
