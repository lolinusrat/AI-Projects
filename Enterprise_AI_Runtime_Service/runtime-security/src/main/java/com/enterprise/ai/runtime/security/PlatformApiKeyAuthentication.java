package com.enterprise.ai.runtime.security;

import java.util.Collection;
import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * An authenticated platform API key.
 *
 * <p>The key itself is <strong>never</strong> retained on this token. Once it has
 * been verified there is no reason to keep it, and every reason not to: an
 * authentication object ends up in thread-local state, in debug logs and in heap
 * dumps, and a credential that is present in any of those is a credential that
 * will eventually be found in one of them.
 */
public class PlatformApiKeyAuthentication extends AbstractAuthenticationToken {

    private final String application;
    private final String keyId;

    public PlatformApiKeyAuthentication(String application, String keyId, List<String> scopes) {
        super(toAuthorities(scopes));
        this.application = application;
        this.keyId = keyId;
        setAuthenticated(true);
    }

    /** The application this key was issued to; authoritative over any header. */
    public String application() {
        return application;
    }

    /** The key's identifier, for audit and revocation — not the key. */
    public String keyId() {
        return keyId;
    }

    @Override
    public Object getCredentials() {
        // Deliberately null: see the class documentation.
        return null;
    }

    @Override
    public Object getPrincipal() {
        return application;
    }

    @Override
    public String getName() {
        return application;
    }

    private static Collection<GrantedAuthority> toAuthorities(List<String> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return List.of(new SimpleGrantedAuthority("SCOPE_ai.invoke"));
        }
        return scopes.stream()
                .map(scope -> (GrantedAuthority) new SimpleGrantedAuthority("SCOPE_" + scope))
                .toList();
    }
}
