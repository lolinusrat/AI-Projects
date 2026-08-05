package com.enterprise.gateway.provider.http;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;

/**
 * Decoding helpers shared by every streaming adapter.
 *
 * <p>The vendors stream in three transport shapes and it is not worth
 * re-solving each of them per adapter:
 *
 * <ul>
 *   <li><strong>SSE</strong> — OpenAI, Anthropic, Azure OpenAI, vLLM, and Gemini
 *       when asked with {@code alt=sse}. Spring parses the framing; the adapter
 *       reads {@code event} and {@code data}.
 *   <li><strong>NDJSON</strong> — Ollama. One JSON object per line, and lines do
 *       not align with network buffers, so they must be reassembled.
 *   <li><strong>Vendor event streams</strong> — Bedrock, framed by the AWS SDK.
 * </ul>
 */
public final class StreamDecoders {

    /** OpenAI and its compatible implementations terminate an SSE stream with this sentinel. */
    public static final String SSE_DONE = "[DONE]";

    private static final ParameterizedTypeReference<ServerSentEvent<String>> SSE_TYPE =
            new ParameterizedTypeReference<>() { };

    private StreamDecoders() {
    }

    /** The type token for consuming a response body as server-sent events with string payloads. */
    public static ParameterizedTypeReference<ServerSentEvent<String>> serverSentEvents() {
        return SSE_TYPE;
    }

    /** Whether an SSE payload is OpenAI's end-of-stream sentinel rather than a JSON frame. */
    public static boolean isDone(String data) {
        return data == null || SSE_DONE.equals(data.trim());
    }

    /**
     * Reassembles newline-delimited JSON from arbitrarily chunked strings.
     *
     * <p>Necessary because a network read boundary has no relationship to a line
     * boundary: one buffer can carry two and a half JSON objects, and the next
     * carries the other half. Parsing per buffer therefore fails intermittently
     * and only under load, which is the worst possible way for it to fail.
     *
     * <p>Blank lines are dropped, and a trailing fragment with no terminating
     * newline is emitted when the source completes — some servers do not
     * newline-terminate their final object.
     */
    public static Flux<String> ndjsonLines(Flux<String> chunks) {
        AtomicReference<StringBuilder> buffer = new AtomicReference<>(new StringBuilder());

        Flux<String> lines = chunks.concatMap(chunk -> {
            StringBuilder pending = buffer.get();
            pending.append(chunk);

            List<String> complete = new ArrayList<>();
            int start = 0;
            for (int i = 0; i < pending.length(); i++) {
                if (pending.charAt(i) == '\n') {
                    complete.add(pending.substring(start, i));
                    start = i + 1;
                }
            }
            buffer.set(new StringBuilder(pending.substring(start)));
            return Flux.fromIterable(complete);
        });

        Flux<String> remainder = Flux.defer(() -> {
            String tail = buffer.get().toString();
            return tail.isBlank() ? Flux.empty() : Flux.just(tail);
        });

        return Flux.concat(lines, remainder)
                .map(String::trim)
                .filter(line -> !line.isEmpty());
    }
}
