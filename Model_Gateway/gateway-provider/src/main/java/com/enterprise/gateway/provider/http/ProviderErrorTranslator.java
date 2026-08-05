package com.enterprise.gateway.provider.http;

import com.enterprise.gateway.common.error.AuthenticationException;
import com.enterprise.gateway.common.error.ContextWindowExceededException;
import com.enterprise.gateway.common.error.GatewayException;
import com.enterprise.gateway.common.error.ProviderErrorException;
import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.error.ProviderTimeoutException;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import io.netty.handler.timeout.ReadTimeoutException;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.Nullable;
import org.springframework.web.reactive.function.client.WebClientRequestException;

/**
 * Turns anything a provider does into the gateway's error taxonomy.
 *
 * <p>This is where vendor knowledge stops. Every adapter routes its failures
 * through here, so the retry verdict for "OpenAI 429" and "Anthropic 529" is
 * decided once, in one readable place, instead of seven times across seven
 * adapters that will inevitably disagree.
 *
 * <p>The single most consequential output is {@link GatewayException#retryable()}.
 * Get it wrong in the safe direction and a transient blip becomes a user-visible
 * error; get it wrong in the other and the gateway hammers a provider that is
 * telling it to stop, or bills a customer twice for a request that had already
 * succeeded.
 */
public final class ProviderErrorTranslator {

    /**
     * Anthropic's "overloaded" status. Not in any RFC, and a plain 5xx classifier
     * would treat it as a server fault; it is really a capacity signal and the
     * right response is to fail over immediately.
     */
    public static final int STATUS_OVERLOADED = 529;

    private ProviderErrorTranslator() {
    }

    /**
     * Maps an error response to a typed exception.
     *
     * @param providerId who failed
     * @param status     the vendor's HTTP status
     * @param body       the vendor's error body, possibly empty or not JSON
     * @param headers    response headers, read for {@code Retry-After} and request ids
     */
    public static GatewayException fromStatus(String providerId, int status,
                                              @Nullable String body, @Nullable HttpHeaders headers) {
        String message = summarise(body);
        String requestId = providerRequestId(headers);

        // Checked before the status switch: providers report an over-long prompt as
        // 400, and a plain 400 is not retryable but also gives the caller nothing
        // actionable. Recognising it produces an error that names the actual limit.
        if (isContextLengthError(status, body)) {
            return new ContextWindowExceededException(providerId, 0, 0);
        }

        return switch (status) {
            case 401, 403 -> new AuthenticationException(providerId, message);

            case 408 -> new ProviderTimeoutException(providerId, Duration.ZERO, null);

            case 429 -> new ProviderRateLimitedException("provider",
                    "provider '" + providerId + "' rate limited the request: " + message,
                    retryAfter(headers));

            // 5xx and 529 are transient by default. 500 specifically is not always —
            // some providers return it for a malformed tool schema — but retrying a
            // genuinely bad request costs one wasted call, while not retrying a real
            // blip costs a user-visible failure. The cheaper mistake wins.
            case 500, 502, 503, 504, STATUS_OVERLOADED ->
                    new ProviderErrorException(providerId, status, requestId, message, true, null);

            default -> new ProviderErrorException(providerId, status, requestId, message,
                    status >= 500, null);
        };
    }

    /**
     * Maps a transport failure — no HTTP response was received at all.
     *
     * <p>All retryable: nothing was returned, so nothing was necessarily charged,
     * and a different deployment may well be reachable.
     */
    public static GatewayException fromTransport(String providerId, ProviderDeployment deployment, Throwable cause) {
        if (cause instanceof GatewayException gatewayException) {
            return gatewayException;
        }
        if (cause instanceof TimeoutException
                || cause instanceof ReadTimeoutException
                || hasCause(cause, ReadTimeoutException.class)) {
            return new ProviderTimeoutException(providerId, deployment.timeout(), cause);
        }
        if (cause instanceof WebClientRequestException || cause instanceof IOException) {
            return new ProviderErrorException(providerId, null, null,
                    "could not reach the provider: " + rootMessage(cause), true, cause);
        }
        return new ProviderErrorException(providerId, null, null, rootMessage(cause), true, cause);
    }

    /**
     * Recognises an over-long prompt across vendors.
     *
     * <p>String matching, because none of them use a machine-readable code for
     * it. Brittle by nature, which is why it only ever <em>upgrades</em> the
     * quality of an error that is already a failure — a missed match yields a
     * plain provider error rather than a wrong outcome.
     */
    private static boolean isContextLengthError(int status, @Nullable String body) {
        if (status != 400 && status != 413 && status != 422) {
            return false;
        }
        if (body == null) {
            return false;
        }
        String lower = body.toLowerCase(Locale.ROOT);
        return lower.contains("context_length_exceeded")
                || lower.contains("context length")
                || lower.contains("maximum context")
                || lower.contains("too many tokens")
                || lower.contains("prompt is too long")
                || lower.contains("input is too long");
    }

    /** Reads {@code Retry-After}, which vendors send as either seconds or an HTTP date. */
    @Nullable
    public static Duration retryAfter(@Nullable HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        String value = headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Duration.ofSeconds(Long.parseLong(value.trim()));
        } catch (NumberFormatException notSeconds) {
            try {
                java.time.ZonedDateTime when =
                        java.time.ZonedDateTime.parse(value, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME);
                Duration until = Duration.between(java.time.Instant.now(), when.toInstant());
                return until.isNegative() ? Duration.ZERO : until;
            } catch (RuntimeException notADate) {
                return null;
            }
        }
    }

    /** The vendor's own request id, under whichever header that vendor uses for it. */
    @Nullable
    public static String providerRequestId(@Nullable HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        for (String name : new String[]{"x-request-id", "request-id", "apim-request-id", "x-amzn-requestid"}) {
            String value = headers.getFirst(name);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    /**
     * Bounds an error body before it reaches a log or an exception message.
     *
     * <p>Vendor error bodies sometimes echo the offending request, which for this
     * gateway means the prompt. Truncating keeps user content out of logs and
     * keeps one bad request from writing a megabyte of them.
     */
    private static String summarise(@Nullable String body) {
        if (body == null || body.isBlank()) {
            return "no error body";
        }
        String collapsed = body.replaceAll("\\s+", " ").trim();
        return collapsed.length() <= 300 ? collapsed : collapsed.substring(0, 300) + "…";
    }

    private static String rootMessage(Throwable t) {
        Throwable current = t;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    private static boolean hasCause(Throwable t, Class<? extends Throwable> type) {
        Throwable current = t;
        while (current != null) {
            if (type.isInstance(current)) {
                return true;
            }
            if (current.getCause() == current) {
                return false;
            }
            current = current.getCause();
        }
        return false;
    }
}
