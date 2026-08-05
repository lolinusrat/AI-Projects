package com.enterprise.gateway.provider.gemini;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * The Google Gemini {@code generateContent} wire format.
 *
 * <p>Two peculiarities drive the mapper:
 *
 * <ul>
 *   <li><strong>The assistant is called {@code model}</strong>, and there is no
 *       system role — system instructions go in a top-level
 *       {@code systemInstruction}, as with Anthropic.
 *   <li><strong>Function calls carry no identifiers.</strong> A call and its
 *       result are matched by function <em>name</em>. The neutral model assumes
 *       ids, so this adapter uses the name as the id — see
 *       {@link GeminiResponseMapper} for why that round-trips correctly.
 * </ul>
 */
public final class GeminiWire {

    /** Header carrying the API key. */
    public static final String API_KEY_HEADER = "x-goog-api-key";

    /** Model-scoped path template for a blocking generation. */
    public static final String GENERATE_PATH = "/v1beta/models/%s:generateContent";

    /**
     * Model-scoped path template for a streamed generation.
     *
     * <p>{@code alt=sse} matters: without it Gemini streams a JSON <em>array</em>
     * that only parses once complete, which is not streaming in any useful sense.
     */
    public static final String STREAM_PATH = "/v1beta/models/%s:streamGenerateContent?alt=sse";

    /** Model-scoped path for embeddings. */
    public static final String EMBED_PATH = "/v1beta/models/%s:batchEmbedContents";

    private GeminiWire() {
    }

    // ---------------------------------------------------------------- request

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GenerateRequest(
            List<Content> contents,
            @Nullable Content systemInstruction,
            @Nullable List<Tool> tools,
            @Nullable ToolConfig toolConfig,
            @Nullable GenerationConfig generationConfig) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Content(@Nullable String role, List<Part> parts) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Part(
            @Nullable String text,
            @Nullable Blob inlineData,
            @Nullable FileData fileData,
            @Nullable FunctionCall functionCall,
            @Nullable FunctionResponse functionResponse) {

        public static Part text(String text) {
            return new Part(text, null, null, null, null);
        }

        public static Part inline(String mimeType, String base64) {
            return new Part(null, new Blob(mimeType, base64), null, null, null);
        }

        public static Part file(String mimeType, String uri) {
            return new Part(null, null, new FileData(mimeType, uri), null, null);
        }
    }

    public record Blob(String mimeType, String data) {
    }

    public record FileData(String mimeType, String fileUri) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FunctionCall(String name, @Nullable JsonNode args) {
    }

    public record FunctionResponse(String name, Map<String, Object> response) {
    }

    public record Tool(List<FunctionDeclaration> functionDeclarations) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FunctionDeclaration(String name, @Nullable String description, @Nullable JsonNode parameters) {
    }

    public record ToolConfig(FunctionCallingConfig functionCallingConfig) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FunctionCallingConfig(String mode, @Nullable List<String> allowedFunctionNames) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GenerationConfig(
            @Nullable Double temperature,
            @Nullable Double topP,
            @Nullable Integer topK,
            @Nullable Integer maxOutputTokens,
            @Nullable List<String> stopSequences,
            @Nullable Integer seed,
            @Nullable String responseMimeType,
            @Nullable JsonNode responseSchema) {
    }

    // --------------------------------------------------------------- response

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GenerateResponse(
            @Nullable List<Candidate> candidates,
            @Nullable UsageMetadata usageMetadata,
            @Nullable String modelVersion,
            @Nullable String responseId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidate(
            @Nullable Content content,
            @Nullable String finishReason,
            @Nullable Integer index) {
    }

    /**
     * Token accounting.
     *
     * <p>{@code promptTokenCount} includes {@code cachedContentTokenCount}, and
     * {@code candidatesTokenCount} excludes {@code thoughtsTokenCount} — the
     * opposite nesting to OpenAI's, so reasoning tokens have to be added into
     * the output total rather than merely recorded.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UsageMetadata(
            @Nullable Integer promptTokenCount,
            @Nullable Integer candidatesTokenCount,
            @Nullable Integer totalTokenCount,
            @Nullable Integer cachedContentTokenCount,
            @Nullable Integer thoughtsTokenCount) {
    }

    // ------------------------------------------------------------- embeddings

    public record BatchEmbedRequest(List<EmbedRequest> requests) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EmbedRequest(String model, Content content, @Nullable Integer outputDimensionality) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BatchEmbedResponse(@Nullable List<Embedding> embeddings) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Embedding(@Nullable float[] values) {
    }
}
