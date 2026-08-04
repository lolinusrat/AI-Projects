package com.enterprise.ai.context;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.lang.Nullable;

/**
 * Binds the active {@link RequestContext} to the calling thread and mirrors it
 * into the SLF4J MDC so application log lines carry the same identifiers as the
 * SDK's own telemetry.
 *
 * <p>Uses a plain {@link ThreadLocal} rather than an inheritable one: silently
 * leaking a tenant identity into an unrelated pooled thread is a worse failure
 * than losing context on a hand-rolled thread. Code that hands work to another
 * thread should pass the context explicitly.
 */
public final class RequestContextHolder {

    private static final ThreadLocal<RequestContext> CURRENT = new ThreadLocal<>();

    private RequestContextHolder() {
    }

    /**
     * Binds {@code context} for the current thread.
     *
     * @return a handle that restores the previous context; use it in try-with-resources
     */
    public static Scope open(RequestContext context) {
        RequestContext previous = CURRENT.get();
        Map<String, String> previousMdc = MDC.getCopyOfContextMap();
        CURRENT.set(context);
        context.asAttributes().forEach(MDC::put);
        return () -> {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
            if (previousMdc == null) {
                MDC.clear();
            } else {
                MDC.setContextMap(previousMdc);
            }
        };
    }

    /** The context bound to this thread, or {@code null} outside a platform call. */
    @Nullable
    public static RequestContext current() {
        return CURRENT.get();
    }

    /** Handle returned by {@link #open(RequestContext)}; closing restores the prior context. */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
