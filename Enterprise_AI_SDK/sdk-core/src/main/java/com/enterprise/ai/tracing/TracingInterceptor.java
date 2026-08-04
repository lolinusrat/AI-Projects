package com.enterprise.ai.tracing;

import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.context.RequestContextHolder;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/**
 * Propagates request identity to the Runtime Service.
 *
 * <p>Two things travel on every call. The W3C {@code traceparent} header keeps
 * the SDK inside the caller's existing distributed trace, so a slow AI call
 * appears in the same waterfall as the database query next to it. The
 * {@code X-Enterprise-AI-*} headers carry platform identity — application, use
 * case, environment, region, tenant, user — which is what makes a cost report
 * attributable to a team rather than to "the AI budget".
 *
 * <p>This is the piece that is trivially forgotten when teams call vendor SDKs
 * directly, and the reason spend cannot be explained six months later.
 */
public class TracingInterceptor implements ClientHttpRequestInterceptor {

    /** W3C Trace Context header, understood by any OpenTelemetry-instrumented service. */
    public static final String TRACEPARENT = "traceparent";

    public static final String HEADER_REQUEST_ID = "X-Enterprise-AI-Request-Id";
    public static final String HEADER_APPLICATION = "X-Enterprise-AI-Application";
    public static final String HEADER_USE_CASE = "X-Enterprise-AI-Use-Case";
    public static final String HEADER_ENVIRONMENT = "X-Enterprise-AI-Environment";
    public static final String HEADER_REGION = "X-Enterprise-AI-Region";
    public static final String HEADER_TENANT = "X-Enterprise-AI-Tenant";
    public static final String HEADER_USER = "X-Enterprise-AI-User";
    public static final String HEADER_SESSION = "X-Enterprise-AI-Session";

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        RequestContext context = RequestContextHolder.current();
        if (context != null) {
            HttpHeaders headers = request.getHeaders();
            headers.set(HEADER_REQUEST_ID, context.requestId());
            headers.set(HEADER_APPLICATION, context.applicationId());
            headers.set(HEADER_USE_CASE, context.useCase());
            headers.set(HEADER_ENVIRONMENT, context.environment());
            headers.set(HEADER_REGION, context.region());
            setIfPresent(headers, HEADER_TENANT, context.tenantId());
            setIfPresent(headers, HEADER_USER, context.userId());
            setIfPresent(headers, HEADER_SESSION, context.sessionId());

            // Only synthesise a traceparent when nothing upstream already set one:
            // overwriting a real trace context would sever the call from its parent.
            if (!headers.containsKey(TRACEPARENT)) {
                headers.set(TRACEPARENT, toTraceparent(context));
            }
        }
        return execution.execute(request, body);
    }

    /**
     * Renders a W3C {@code traceparent} from the SDK's own identifiers.
     *
     * <p>Used only as a fallback when the application is not itself traced, so
     * runtime-service spans still correlate back to a specific SDK request.
     */
    private String toTraceparent(RequestContext context) {
        String traceId = normalise(context.traceId(), 32);
        String spanId = normalise(context.requestId(), 16);
        return "00-" + traceId + "-" + spanId + "-01";
    }

    /** Coerces an arbitrary identifier into the fixed-width hex a traceparent requires. */
    private String normalise(String value, int length) {
        String hex = value.replaceAll("[^0-9a-fA-F]", "").toLowerCase();
        if (hex.length() >= length) {
            return hex.substring(0, length);
        }
        return hex + "0".repeat(length - hex.length());
    }

    private void setIfPresent(HttpHeaders headers, String name, String value) {
        if (value != null && !value.isBlank()) {
            headers.set(name, value);
        }
    }
}
