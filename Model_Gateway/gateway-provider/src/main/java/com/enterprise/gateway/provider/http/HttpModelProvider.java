package com.enterprise.gateway.provider.http;

import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.common.error.GatewayException;
import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Objects;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Base for adapters that speak HTTP, which is all of them except Bedrock.
 *
 * <p>Holds the parts that are identical whatever the wire format — credential
 * application, status handling, transport error translation, SSE and NDJSON
 * plumbing — so that a concrete adapter contains only the thing that actually
 * differs between vendors: the request and response mapping.
 *
 * <p>Everything here funnels failures through {@link ProviderErrorTranslator},
 * which is the invariant that matters. A subclass that bypassed these helpers
 * could leak a {@code WebClientResponseException} to the router, and the router
 * has no basis on which to decide whether that is worth failing over.
 */
public abstract class HttpModelProvider implements ModelProvider {

    protected final ProviderWebClients webClients;
    protected final ObjectMapper objectMapper;

    protected HttpModelProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        this.webClients = Objects.requireNonNull(webClients, "webClients must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    // -------------------------------------------------------------- requests

    /** POSTs JSON and decodes a JSON response. */
    protected <T> Mono<T> postJson(ProviderDeployment deployment, VendorCredential credential,
                                   String path, Object body, Class<T> responseType) {
        return client(deployment).post()
                .uri(path)
                .headers(headers -> applyCredential(headers, credential))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchangeToMono(response -> {
                    if (response.statusCode().isError()) {
                        return errorFrom(response, deployment).flatMap(Mono::error);
                    }
                    return response.bodyToMono(responseType);
                })
                .onErrorMap(this::notAlreadyTranslated,
                        t -> ProviderErrorTranslator.fromTransport(providerId(), deployment, t));
    }

    /** POSTs JSON and consumes a server-sent-event response. */
    protected Flux<ServerSentEvent<String>> postSse(ProviderDeployment deployment, VendorCredential credential,
                                                    String path, Object body) {
        return postStreaming(deployment, credential, path, body, MediaType.TEXT_EVENT_STREAM,
                response -> response.bodyToFlux(StreamDecoders.serverSentEvents()));
    }

    /** POSTs JSON and consumes a newline-delimited JSON response, one emission per line. */
    protected Flux<String> postNdjson(ProviderDeployment deployment, VendorCredential credential,
                                      String path, Object body) {
        return postStreaming(deployment, credential, path, body, MediaType.APPLICATION_NDJSON,
                response -> StreamDecoders.ndjsonLines(response.bodyToFlux(String.class)));
    }

    /**
     * Shared streaming exchange: status handling and error translation, with the
     * body decoded by whichever framing the caller passed in.
     */
    private <T> Flux<T> postStreaming(ProviderDeployment deployment, VendorCredential credential,
                                      String path, Object body, MediaType accept,
                                      java.util.function.Function<ClientResponse, Flux<T>> decoder) {
        return client(deployment).post()
                .uri(path)
                .headers(headers -> applyCredential(headers, credential))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(accept)
                .bodyValue(body)
                .exchangeToFlux(response -> {
                    if (response.statusCode().isError()) {
                        // The whole error body is read before failing. Streaming responses
                        // fail with a normal JSON body, and discarding it would leave the
                        // router deciding retryability from a bare status code.
                        return errorFrom(response, deployment).flatMapMany(Flux::error);
                    }
                    return decoder.apply(response);
                })
                .onErrorMap(this::notAlreadyTranslated,
                        t -> ProviderErrorTranslator.fromTransport(providerId(), deployment, t));
    }

    /** GETs and decodes JSON. Used by liveness probes and model listings. */
    protected <T> Mono<T> getJson(ProviderDeployment deployment, VendorCredential credential,
                                  String path, ParameterizedTypeReference<T> responseType) {
        return client(deployment).get()
                .uri(path)
                .headers(headers -> applyCredential(headers, credential))
                .exchangeToMono(response -> {
                    if (response.statusCode().isError()) {
                        return errorFrom(response, deployment).flatMap(Mono::error);
                    }
                    return response.bodyToMono(responseType);
                })
                .onErrorMap(this::notAlreadyTranslated,
                        t -> ProviderErrorTranslator.fromTransport(providerId(), deployment, t));
    }

    // --------------------------------------------------------------- helpers

    protected WebClient client(ProviderDeployment deployment) {
        return webClients.forDeployment(deployment);
    }

    /**
     * Attaches the credential's headers.
     *
     * <p>An {@link VendorCredential.AwsIdentityCredential} reaching this method
     * is a wiring error, not a runtime condition: SigV4 signs over the body and
     * cannot be expressed as a precomputed header, so a deployment configured
     * with an AWS identity must be served by the Bedrock adapter. Failing here
     * says that plainly rather than sending an unsigned request that returns an
     * opaque 403.
     */
    protected void applyCredential(HttpHeaders headers, VendorCredential credential) {
        switch (credential) {
            case VendorCredential.HeaderCredential header -> header.headers().forEach(headers::set);
            case VendorCredential.NoCredential ignored -> { }
            case VendorCredential.AwsIdentityCredential ignored -> throw new IllegalStateException(
                    "provider '" + providerId() + "' speaks HTTP and cannot use an AWS identity credential; "
                            + "route this deployment to the Bedrock adapter");
        }
    }

    private Mono<GatewayException> errorFrom(ClientResponse response, ProviderDeployment deployment) {
        int status = response.statusCode().value();
        HttpHeaders headers = response.headers().asHttpHeaders();
        return response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(body -> ProviderErrorTranslator.fromStatus(providerId(), status, body, headers));
    }

    private boolean notAlreadyTranslated(Throwable t) {
        return !(t instanceof GatewayException);
    }

    /** Parses a JSON string into a node, reporting a failure as a mapping error rather than a raw Jackson one. */
    protected com.fasterxml.jackson.databind.JsonNode parse(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw ProviderMappingException.response(providerId(), "response was not valid JSON", e);
        }
    }

    /** Converts a node into a typed value, reporting a failure as a mapping error. */
    protected <T> T convert(com.fasterxml.jackson.databind.JsonNode node, Class<T> type) {
        try {
            return objectMapper.treeToValue(node, type);
        } catch (Exception e) {
            throw ProviderMappingException.response(providerId(),
                    "could not read a " + type.getSimpleName() + " from the response", e);
        }
    }
}
