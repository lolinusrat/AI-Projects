package com.enterprise.ai.runtime.api.error;

import com.enterprise.ai.runtime.api.wire.RuntimeProtocol;
import com.enterprise.ai.runtime.common.exception.RateLimitExceededException;
import com.enterprise.ai.runtime.common.exception.RuntimeServiceException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Turns every failure into the error envelope the SDK understands.
 *
 * <p>Log levels are chosen so that the error log means something. A guardrail
 * block, a budget refusal and a missing prompt are the platform working
 * correctly — they are logged at INFO with their identifying fields. Only
 * genuinely unexpected failures are logged at ERROR. The alternative, logging
 * every 4xx as an error, produces a log where nothing stands out and an alert
 * that everyone has learned to ignore.
 */
@RestControllerAdvice
public class RuntimeExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RuntimeExceptionHandler.class);

    private final ErrorStatusMapper statusMapper;

    public RuntimeExceptionHandler(ErrorStatusMapper statusMapper) {
        this.statusMapper = statusMapper;
    }

    /** Every typed runtime failure. */
    @ExceptionHandler(RuntimeServiceException.class)
    public Mono<ResponseEntity<RuntimeProtocol.ErrorEnvelope>> handle(RuntimeServiceException failure,
                                                                      ServerWebExchange exchange) {
        var status = statusMapper.statusFor(failure.errorType());
        log.info("request {} refused: type={} status={} message={}",
                requestId(exchange), failure.errorType(), status.value(), failure.getMessage());

        ResponseEntity.BodyBuilder response = ResponseEntity.status(status);

        // Retry-After is the one piece of guidance a client genuinely cannot
        // derive on its own, so it travels as a header as well as in the body.
        if (failure instanceof RateLimitExceededException rateLimited) {
            response.header(HttpHeaders.RETRY_AFTER, String.valueOf(rateLimited.retryAfter().toSeconds()));
        }

        return Mono.just(response.body(
                new RuntimeProtocol.ErrorEnvelope(statusMapper.toBody(failure))));
    }

    /**
     * Anything not anticipated.
     *
     * <p>The full exception goes to the log with the request id; the caller gets
     * a fixed message and that id. Echoing an arbitrary exception message into a
     * response body is how stack traces, connection strings and prompt fragments
     * end up in somebody else's logs.
     */
    @ExceptionHandler(Throwable.class)
    public Mono<ResponseEntity<RuntimeProtocol.ErrorEnvelope>> handleUnexpected(Throwable failure,
                                                                                ServerWebExchange exchange) {
        String requestId = requestId(exchange);
        log.error("request {} failed unexpectedly", requestId, failure);

        return Mono.just(ResponseEntity.internalServerError().body(
                new RuntimeProtocol.ErrorEnvelope(statusMapper.toUnexpectedBody(requestId))));
    }

    private String requestId(ServerWebExchange exchange) {
        String header = exchange.getRequest().getHeaders()
                .getFirst(com.enterprise.ai.runtime.security.PlatformHeaders.REQUEST_ID);
        return header != null ? header : exchange.getRequest().getId();
    }

    /** Used by the streaming path, which cannot change status once the response has begun. */
    public RuntimeProtocol.ErrorBody toErrorBody(Throwable failure, String requestId) {
        if (failure instanceof RuntimeServiceException typed) {
            return statusMapper.toBody(typed);
        }
        log.error("stream for request {} failed unexpectedly", requestId, failure);
        return statusMapper.toUnexpectedBody(requestId == null ? UUID.randomUUID().toString() : requestId);
    }
}
