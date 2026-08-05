package com.enterprise.gateway.api.web;

import com.enterprise.gateway.common.error.GatewayErrorCode;
import com.enterprise.gateway.common.error.GatewayException;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

/**
 * Turns every failure into the one error envelope the Runtime Service parses.
 *
 * <p>The envelope is shaped to match what the Enterprise AI SDK's error mapper
 * already understands, so a gateway failure can be passed straight through by
 * the Runtime Service and still surface in an application as a typed exception
 * — {@code ProviderException}, {@code RateLimitExceededException} — rather than
 * as a generic 502 the application has to interpret from a status code.
 *
 * <p>Nothing vendor-specific escapes here. No provider status code, no vendor
 * error body, no exception class name. A caller that could see those would
 * eventually branch on them, and vendor knowledge would be back in the Runtime
 * Service.
 */
@RestControllerAdvice
public class GatewayExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);

    /** Maps the gateway's own taxonomy. */
    @ExceptionHandler(GatewayException.class)
    public Mono<ResponseEntity<GatewayProtocol.ErrorEnvelope>> handle(GatewayException error) {
        GatewayErrorCode code = error.errorCode();

        // Client-caused failures are noise at warn level: a caller sending an
        // over-long prompt in a loop would otherwise fill the gateway's logs with
        // its own bug. Provider and credential failures are ours, and are warned.
        if (code.httpStatus() >= 500 || code == GatewayErrorCode.AUTHENTICATION_FAILED) {
            log.warn("{} -> {}: {}", code.wireType(), code.httpStatus(), error.getMessage());
        } else {
            log.debug("{} -> {}: {}", code.wireType(), code.httpStatus(), error.getMessage());
        }

        ResponseEntity.BodyBuilder response = ResponseEntity.status(code.httpStatus());
        Duration retryAfter = error.retryAfter();
        if (retryAfter != null) {
            // Standard header as well as the body field: a proxy or client library
            // that honours Retry-After should not have to parse our JSON to do so.
            response.header(HttpHeaders.RETRY_AFTER, Long.toString(Math.max(retryAfter.toSeconds(), 1)));
        }

        Map<String, Object> details = new java.util.LinkedHashMap<>(error.details());
        details.put("retryable", error.retryable());

        return Mono.just(response.body(
                GatewayProtocol.ErrorEnvelope.of(code.wireType(), error.getMessage(), details)));
    }

    /** Maps bean-validation failures on a request body. */
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<GatewayProtocol.ErrorEnvelope>> handle(WebExchangeBindException error) {
        String fields = error.getFieldErrors().stream()
                .map(field -> field.getField() + " " + field.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("request failed validation");

        return Mono.just(ResponseEntity.badRequest().body(GatewayProtocol.ErrorEnvelope.of(
                GatewayErrorCode.INVALID_REQUEST.wireType(), fields, Map.of("retryable", false))));
    }

    /** Maps a body that could not be deserialised at all. */
    @ExceptionHandler(ServerWebInputException.class)
    public Mono<ResponseEntity<GatewayProtocol.ErrorEnvelope>> handle(ServerWebInputException error) {
        return Mono.just(ResponseEntity.badRequest().body(GatewayProtocol.ErrorEnvelope.of(
                GatewayErrorCode.INVALID_REQUEST.wireType(),
                "the request body could not be read: " + error.getReason(),
                Map.of("retryable", false))));
    }

    /**
     * The catch-all.
     *
     * <p>Reaching here is a defect: every expected failure has a typed exception,
     * so an untyped one means a code path that failed to translate. It is logged
     * at error with the stack trace for exactly that reason, and reported to the
     * caller without any internal detail — a stack trace or class name crossing
     * a service boundary is an information leak, not a diagnostic.
     */
    @ExceptionHandler(Throwable.class)
    public Mono<ResponseEntity<GatewayProtocol.ErrorEnvelope>> handle(Throwable error) {
        log.error("unhandled failure on the gateway request path", error);

        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(GatewayProtocol.ErrorEnvelope.of(
                        GatewayErrorCode.PROVIDER_ERROR.wireType(),
                        "the gateway failed to process the request",
                        Map.of("retryable", true))));
    }
}
