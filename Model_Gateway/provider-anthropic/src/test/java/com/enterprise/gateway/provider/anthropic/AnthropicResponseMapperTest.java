package com.enterprise.gateway.provider.anthropic;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.TokenUsage;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnthropicResponseMapperTest {

    private final AnthropicResponseMapper mapper = new AnthropicResponseMapper("anthropic");
    private final ObjectMapper json = new ObjectMapper();

    @Test
    @DisplayName("cache reads are folded into the input total, not left alongside it")
    void foldsCacheReadsIntoInput() {
        // Anthropic reports input_tokens EXCLUDING cache reads — the opposite
        // nesting to OpenAI's. Passing them straight through would under-report
        // input tokens by exactly the amount the cache saved, so the error grows
        // with how well caching is working.
        AnthropicWire.Usage wire = new AnthropicWire.Usage(200, 100, 50, 800);

        TokenUsage usage = mapper.toUsage(wire);

        assertThat(usage.inputTokens()).isEqualTo(1000);
        assertThat(usage.cachedInputTokens()).isEqualTo(800);
        assertThat(usage.billableInputTokens()).isEqualTo(200);
        assertThat(usage.cacheWriteTokens()).isEqualTo(50);
        assertThat(usage.outputTokens()).isEqualTo(100);
    }

    @Test
    @DisplayName("usage with no caching maps straight across")
    void mapsUncachedUsage() {
        TokenUsage usage = mapper.toUsage(new AnthropicWire.Usage(500, 250, null, null));

        assertThat(usage.inputTokens()).isEqualTo(500);
        assertThat(usage.outputTokens()).isEqualTo(250);
        assertThat(usage.cachedInputTokens()).isZero();
    }

    @Test
    @DisplayName("missing usage becomes zero rather than a mapping failure")
    void toleratesMissingUsage() {
        assertThat(mapper.toUsage(null)).isEqualTo(TokenUsage.ZERO);
    }

    @Test
    @DisplayName("maps stop reasons onto the neutral vocabulary")
    void mapsStopReasons() {
        assertThat(mapper.toFinishReason("end_turn")).isEqualTo(FinishReason.STOP);
        assertThat(mapper.toFinishReason("stop_sequence")).isEqualTo(FinishReason.STOP);
        assertThat(mapper.toFinishReason("max_tokens")).isEqualTo(FinishReason.LENGTH);
        assertThat(mapper.toFinishReason("tool_use")).isEqualTo(FinishReason.TOOL_CALLS);
        // A vendor inventing a new reason must degrade, not throw.
        assertThat(mapper.toFinishReason("something_new")).isEqualTo(FinishReason.UNKNOWN);
    }

    @Test
    @DisplayName("extracts text and tool calls from content blocks")
    void mapsContentBlocks() {
        AnthropicWire.MessageResponse wire = new AnthropicWire.MessageResponse(
                "msg_1", "message", "assistant",
                List.of(AnthropicWire.ContentBlock.text("Let me look that up."),
                        AnthropicWire.ContentBlock.toolUse("tu_1", "search",
                                json.createObjectNode().put("q", "weather"))),
                "claude-sonnet-5", "tool_use", null,
                new AnthropicWire.Usage(100, 20, null, null));

        ChatResponse response = mapper.toChatResponse(wire, "claude-sonnet-5", Duration.ofMillis(50), false);

        assertThat(response.text()).isEqualTo("Let me look that up.");
        assertThat(response.toolCalls()).hasSize(1);
        assertThat(response.toolCalls().get(0).name()).isEqualTo("search");
        assertThat(response.toolCalls().get(0).argumentsJson()).contains("weather");
        assertThat(response.finishReason()).isEqualTo(FinishReason.TOOL_CALLS);
    }

    @Test
    @DisplayName("the structured-output emulation is unwrapped into plain text")
    void unwrapsStructuredOutputEmulation() {
        // Anthropic has no response_format, so a schema is expressed as a forced
        // tool call. The caller asked for JSON and must receive JSON — not a tool
        // call for a tool that only exists inside this adapter.
        AnthropicWire.MessageResponse wire = new AnthropicWire.MessageResponse(
                "msg_1", "message", "assistant",
                List.of(AnthropicWire.ContentBlock.toolUse("tu_1",
                        AnthropicResponseMapper.STRUCTURED_OUTPUT_TOOL,
                        json.createObjectNode().put("sentiment", "positive"))),
                "claude-sonnet-5", "tool_use", null,
                new AnthropicWire.Usage(100, 20, null, null));

        ChatResponse response = mapper.toChatResponse(wire, "claude-sonnet-5", Duration.ofMillis(50), true);

        assertThat(response.toolCalls()).isEmpty();
        assertThat(response.text()).contains("sentiment").contains("positive");
        // The generation really did stop normally; reporting TOOL_CALLS would tell
        // the caller to go execute a tool that does not exist.
        assertThat(response.finishReason()).isEqualTo(FinishReason.STOP);
    }

    @Test
    @DisplayName("an unrecognised content block is skipped, not fatal")
    void skipsUnknownBlocks() {
        AnthropicWire.ContentBlock thinking = new AnthropicWire.ContentBlock(
                "thinking", null, null, null, null, null, null, null, null);

        AnthropicWire.MessageResponse wire = new AnthropicWire.MessageResponse(
                "msg_1", "message", "assistant",
                List.of(thinking, AnthropicWire.ContentBlock.text("the answer")),
                "claude-sonnet-5", "end_turn", null, new AnthropicWire.Usage(10, 5, null, null));

        // An unknown block is not a reason to discard a generation already paid for.
        ChatResponse response = mapper.toChatResponse(wire, "claude-sonnet-5", Duration.ZERO, false);
        assertThat(response.text()).isEqualTo("the answer");
    }
}
