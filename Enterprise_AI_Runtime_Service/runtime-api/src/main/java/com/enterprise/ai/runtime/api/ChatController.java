package com.enterprise.ai.runtime.api;

import com.enterprise.ai.runtime.api.error.RuntimeExceptionHandler;
import com.enterprise.ai.runtime.api.wire.InvocationMapper;
import com.enterprise.ai.runtime.api.wire.RequestValidator;
import com.enterprise.ai.runtime.api.wire.RuntimeProtocol;
import com.enterprise.ai.runtime.common.model.CallerIdentity;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.orchestration.RequestOrchestrator;
import com.enterprise.ai.runtime.security.CallerIdentityResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The two endpoints applications actually call.
 *
 * <p>Thin by design. It authenticates, validates, maps and delegates; every
 * decision belongs to the orchestrator and the stages behind it. A controller
 * that grew a policy check would put that check on one endpoint and not the
 * other, which is exactly how blocking and streaming paths drift apart.
 */
@RestController
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private static final String SSE_DONE = "[DONE]";

    private final RequestOrchestrator orchestrator;
    private final InvocationMapper mapper;
    private final RequestValidator validator;
    private final CallerIdentityResolver identityResolver;
    private final RuntimeExceptionHandler exceptionHandler;
    private final ObjectMapper objectMapper;

    public ChatController(RequestOrchestrator orchestrator, InvocationMapper mapper,
                          RequestValidator validator, CallerIdentityResolver identityResolver,
                          RuntimeExceptionHandler exceptionHandler, ObjectMapper objectMapper) {
        this.orchestrator = orchestrator;
        this.mapper = mapper;
        this.validator = validator;
        this.identityResolver = identityResolver;
        this.exceptionHandler = exceptionHandler;
        this.objectMapper = objectMapper;
    }

    /**
     * Executes a request and returns the completed response.
     *
     * @param payload the caller's intent
     * @param headers inbound headers, carrying identity and trace context
     * @return the answer, with usage, cost and the governance metadata
     */
    @PostMapping(path = RuntimeProtocol.CHAT_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<RuntimeProtocol.ChatResult> chat(@RequestBody RuntimeProtocol.ChatPayload payload,
                                                 @RequestHeader HttpHeaders headers) {
        return identity(payload, headers).flatMap(caller -> {
            validator.validate(payload);
            ChatInvocation invocation = mapper.toInvocation(payload);
            return orchestrator.execute(invocation, caller).map(mapper::toResult);
        });
    }

    /**
     * Streams a response as server-sent events.
     *
     * <p>The stream always ends in one of two ways: a {@code final} event carrying
     * usage and cost, or an {@code error} event. Never silence. A stream that
     * simply stops leaves the caller unable to tell a finished answer from a
     * dropped connection, and leaves a streamed call unmetered.
     *
     * <p>Errors after the response has begun cannot change the HTTP status — the
     * 200 was committed with the first byte — so they travel as an {@code error}
     * event, which the SDK maps to the same typed exception a blocking call would
     * have raised.
     */
    @PostMapping(path = RuntimeProtocol.STREAM_PATH,
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestBody RuntimeProtocol.ChatPayload payload,
                               @RequestHeader HttpHeaders headers) {
        return identity(payload, headers).flatMapMany(caller -> {
            validator.validate(payload);
            ChatInvocation invocation = mapper.toInvocation(payload);

            // Tracks whether the response has been committed. Until the first
            // event is written, the status line is still ours to choose.
            AtomicBoolean started = new AtomicBoolean(false);

            return orchestrator.stream(invocation, caller)
                    .map(chunk -> {
                        started.set(true);
                        return serialise(mapper.toStreamEvent(chunk));
                    })
                    .onErrorResume(failure -> {
                        // A failure before the first byte — a refused policy, a
                        // missing prompt, an exhausted budget — is propagated so
                        // the exception handler can answer with a real 4xx. An SSE
                        // error event inside a 200 would tell the SDK the request
                        // succeeded and then contradict itself in the body.
                        if (!started.get()) {
                            return Flux.error(failure);
                        }
                        // Past that point the 200 is already committed, so the
                        // failure travels as an error event instead. The SDK maps
                        // it to the same typed exception either way.
                        return Flux.just(serialiseError(failure, caller.requestId()));
                    })
                    // The SDK ignores this marker, but proxies and browser
                    // EventSource clients use it to recognise a clean end.
                    .concatWith(Flux.just(SSE_DONE));
        });
    }

    /**
     * Establishes who is calling.
     *
     * <p>The security context is read reactively — there is no thread-local to
     * consult under WebFlux — and defaults to unauthenticated so that a
     * deployment running with {@code runtime.security.mode=NONE} still resolves an
     * identity from headers rather than failing.
     */
    private Mono<CallerIdentity> identity(RuntimeProtocol.ChatPayload payload, HttpHeaders headers) {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .defaultIfEmpty(new AnonymousPlatformAuthentication())
                .map(authentication -> resolve(payload, headers, authentication));
    }

    private CallerIdentity resolve(RuntimeProtocol.ChatPayload payload, HttpHeaders headers,
                                   Authentication authentication) {
        CallerIdentity caller = identityResolver.resolve(headers, authentication,
                mapper.toBodyIdentity(payload));
        log.debug("accepted request {} from {}/{} (tenant {})",
                caller.requestId(), caller.applicationId(), caller.useCase(), caller.tenantOrDefault());
        return caller;
    }

    private String serialise(RuntimeProtocol.StreamEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            // Cannot happen for these records, and if it somehow did, an
            // unserialisable delta must not take down the whole stream.
            log.error("could not serialise a stream event", e);
            return "{\"type\":\"delta\",\"text\":\"\"}";
        }
    }

    private String serialiseError(Throwable failure, String requestId) {
        RuntimeProtocol.ErrorBody body = exceptionHandler.toErrorBody(failure, requestId);
        return serialise(new RuntimeProtocol.StreamEvent(
                RuntimeProtocol.StreamEvent.TYPE_ERROR, null, null, null, null, null, null, body));
    }

    /** Stands in for an absent security context so identity resolution has something to read. */
    private static final class AnonymousPlatformAuthentication
            extends org.springframework.security.authentication.AbstractAuthenticationToken {

        private AnonymousPlatformAuthentication() {
            super(java.util.List.of());
            setAuthenticated(false);
        }

        @Override
        public Object getCredentials() {
            return null;
        }

        @Override
        public Object getPrincipal() {
            return "anonymous";
        }
    }
}
