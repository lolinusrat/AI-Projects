package com.enterprise.ai.client;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.CostEstimate;
import com.enterprise.ai.api.FinishReason;
import com.enterprise.ai.api.StreamChunk;
import com.enterprise.ai.api.TokenUsage;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;
import reactor.core.scheduler.Schedulers;

/**
 * Transport for streamed calls to the Enterprise AI Runtime Service.
 *
 * <p>Streaming is where naive SDKs quietly lose their governance story: the
 * tokens are already spent by the time the last chunk arrives, so cost is easy
 * to drop on the floor. Here the runtime service sends a terminal
 * {@code final} event carrying usage and cost, and this client surfaces it as
 * the flux's last {@link StreamChunk} — so a streamed call is metered exactly
 * like a blocking one.
 *
 * <p>The returned flux is cold and reads the socket on a bounded-elastic worker,
 * so a slow model never blocks a request thread. Cancelling the subscription
 * stops reading and releases the connection.
 */
public class StreamingClient {

    private static final String SSE_DONE = "[DONE]";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ErrorMapper errorMapper;
    private final PayloadFactory payloadFactory;

    public StreamingClient(RestClient restClient, ObjectMapper objectMapper, ErrorMapper errorMapper,
                           StructuredOutputBinder binder, SDKConfiguration configuration) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.errorMapper = errorMapper;
        this.payloadFactory = new PayloadFactory(configuration, binder);
    }

    /**
     * Streams a response.
     *
     * @param request     the caller's intent
     * @param context     identity for this invocation
     * @param onCompleted invoked with the terminal chunk once the stream finishes
     *                    normally, so callers can record usage and cost
     * @return cold flux of chunks, ending with a terminal chunk carrying usage
     */
    public Flux<StreamChunk> stream(ChatRequest request, RequestContext context,
                                    Consumer<StreamChunk> onCompleted) {
        RuntimeProtocol.ChatPayload payload = payloadFactory.create(request, context);

        return Flux.<StreamChunk>create(sink -> {
                    try {
                        restClient.post()
                                .uri(RuntimeProtocol.STREAM_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .accept(MediaType.TEXT_EVENT_STREAM)
                                .body(payload)
                                .exchange((httpRequest, response) -> {
                                    if (response.getStatusCode().isError()) {
                                        throw errorMapper.map(response.getStatusCode().value(),
                                                readAll(response.getBody()));
                                    }
                                    consume(response.getBody(), sink, onCompleted);
                                    return null;
                                });
                        sink.complete();
                    } catch (ResourceAccessException e) {
                        sink.error(new ErrorMapper.RuntimeServiceException(503, true,
                                "the stream to the runtime service failed: " + e.getMessage()));
                    } catch (RuntimeException e) {
                        sink.error(e);
                    }
                }, FluxSink.OverflowStrategy.BUFFER)
                .subscribeOn(Schedulers.boundedElastic());
    }

    private void consume(InputStream stream, FluxSink<StreamChunk> sink, Consumer<StreamChunk> onCompleted)
            throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (sink.isCancelled()) {
                    return;
                }
                // `event:` names, comments and the blank separators between events
                // carry no payload; only `data:` lines matter.
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring("data:".length()).trim();
                if (data.isEmpty() || SSE_DONE.equals(data)) {
                    continue;
                }

                RuntimeProtocol.StreamEvent event = objectMapper.readValue(data, RuntimeProtocol.StreamEvent.class);
                switch (event.type()) {
                    case RuntimeProtocol.StreamEvent.TYPE_DELTA -> {
                        String text = event.text();
                        if (text != null && !text.isEmpty()) {
                            sink.next(StreamChunk.delta(text));
                        }
                    }
                    case RuntimeProtocol.StreamEvent.TYPE_FINAL -> {
                        StreamChunk terminal = StreamChunk.terminal(
                                RuntimeServiceClient.toUsage(event.usage()),
                                RuntimeServiceClient.toCost(event.cost()),
                                RuntimeServiceClient.toFinishReason(event.finishReason(), false));
                        onCompleted.accept(terminal);
                        sink.next(terminal);
                        return;
                    }
                    case RuntimeProtocol.StreamEvent.TYPE_ERROR -> {
                        // A mid-stream failure is still a platform error and must map
                        // to the same exception type a blocking call would have thrown.
                        String errorBody = event.error() == null
                                ? null
                                : objectMapper.writeValueAsString(java.util.Map.of("error", event.error()));
                        throw errorMapper.map(502, errorBody);
                    }
                    default -> {
                        // Unknown event types are ignored so the runtime service can
                        // add new ones without breaking older SDK versions.
                    }
                }
            }
            // The stream ended without a `final` event: emit an empty terminal chunk
            // so subscribers still see a well-formed end rather than silence.
            sink.next(StreamChunk.terminal(TokenUsage.ZERO, CostEstimate.ZERO_USD, FinishReason.UNKNOWN));
        }
    }

    private String readAll(InputStream stream) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            return body.toString();
        } catch (IOException e) {
            return "";
        }
    }
}
