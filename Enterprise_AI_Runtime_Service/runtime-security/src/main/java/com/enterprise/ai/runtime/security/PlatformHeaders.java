package com.enterprise.ai.runtime.security;

/**
 * The headers the Enterprise AI SDK sends on every call.
 *
 * <p>These names are a published contract with a client library that is deployed
 * independently and upgrades slowly. Renaming one silently drops the identity it
 * carried — the request still succeeds, and the spend simply stops being
 * attributable — so they are collected here rather than spelled out at each use
 * site where a typo would look like a working change.
 */
public final class PlatformHeaders {

    /** W3C Trace Context, so an AI call joins the caller's existing trace. */
    public static final String TRACEPARENT = "traceparent";

    public static final String REQUEST_ID = "X-Enterprise-AI-Request-Id";
    public static final String APPLICATION = "X-Enterprise-AI-Application";
    public static final String USE_CASE = "X-Enterprise-AI-Use-Case";
    public static final String ENVIRONMENT = "X-Enterprise-AI-Environment";
    public static final String REGION = "X-Enterprise-AI-Region";
    public static final String TENANT = "X-Enterprise-AI-Tenant";
    public static final String USER = "X-Enterprise-AI-User";
    public static final String SESSION = "X-Enterprise-AI-Session";

    /** Alternative to {@code Authorization: Bearer} for platform API keys. */
    public static final String API_KEY = "X-API-Key";

    private PlatformHeaders() {
    }
}
