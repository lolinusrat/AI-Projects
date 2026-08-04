package com.enterprise.ai.auth;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/**
 * Attaches platform credentials to every outbound call to the Runtime Service.
 *
 * <p>Application code never handles a token. Whether the deployment uses a
 * service API key, an OAuth2 client-credentials grant, or relays the end user's
 * JWT for on-behalf-of authorisation, that choice is a
 * {@link CredentialProvider} bean and nothing above this interceptor changes.
 *
 * <p>mTLS is deliberately not handled here — client certificates belong on the
 * HTTP client's SSL bundle, one layer down, and compose with any of the header
 * schemes above rather than replacing them.
 */
public class AuthenticationInterceptor implements ClientHttpRequestInterceptor {

    private final CredentialProvider credentialProvider;

    public AuthenticationInterceptor(CredentialProvider credentialProvider) {
        this.credentialProvider = credentialProvider;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        credentialProvider.headers().forEach((name, value) -> request.getHeaders().set(name, value));
        return execution.execute(request, body);
    }
}
