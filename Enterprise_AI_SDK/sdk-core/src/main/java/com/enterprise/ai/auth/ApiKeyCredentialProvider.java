package com.enterprise.ai.auth;

import java.util.Map;
import java.util.Objects;

/**
 * Static API key credentials.
 *
 * <p>The header name is configurable because vendors disagree:
 * {@code Authorization: Bearer ...} for OpenAI-compatible endpoints,
 * {@code x-api-key} for Anthropic, {@code x-goog-api-key} for Gemini.
 */
public class ApiKeyCredentialProvider implements CredentialProvider {

    private final Map<String, String> headers;

    /**
     * @param headerName  header to set, e.g. {@code x-api-key}
     * @param headerValue full header value, including any {@code Bearer } prefix
     */
    public ApiKeyCredentialProvider(String headerName, String headerValue) {
        Objects.requireNonNull(headerName, "headerName must not be null");
        Objects.requireNonNull(headerValue, "headerValue must not be null");
        this.headers = Map.of(headerName, headerValue);
    }

    /** Credentials for the conventional {@code Authorization: Bearer <key>} scheme. */
    public static ApiKeyCredentialProvider bearer(String apiKey) {
        return new ApiKeyCredentialProvider("Authorization", "Bearer " + apiKey);
    }

    @Override
    public Map<String, String> headers() {
        return headers;
    }
}
