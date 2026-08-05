package com.enterprise.gateway.common.error;

import java.util.List;
import org.springframework.lang.Nullable;

/**
 * No provider capable of serving the request could be reached.
 *
 * <p>Raised after failover has been exhausted, not on the first failure. The
 * {@code attempted} list is the diagnostic that matters: "Anthropic unavailable"
 * and "Anthropic unavailable, OpenAI rate limited, Bedrock has no deployment in
 * this region" are very different incidents, and only the second one tells an
 * operator where to look.
 */
public class ProviderUnavailableException extends GatewayException {

    private final List<String> attempted;

    public ProviderUnavailableException(String message, List<String> attempted) {
        this(message, attempted, null);
    }

    public ProviderUnavailableException(String message, List<String> attempted, @Nullable Throwable cause) {
        super(GatewayErrorCode.PROVIDER_UNAVAILABLE, message, true, cause);
        this.attempted = attempted == null ? List.of() : List.copyOf(attempted);
        detail("attempted", this.attempted);
    }

    /** Every deployment the router tried, in order, as {@code provider/deployment} identifiers. */
    public List<String> attempted() {
        return attempted;
    }
}
