package com.enterprise.ai.guardrail.input;

import com.enterprise.ai.guardrail.common.text.Fingerprints;
import com.enterprise.ai.guardrail.input.pii.PiiGuardrail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the input detectors.
 *
 * <p>Each is a singleton and each is stateless, which is what makes them safe to
 * share across every concurrent request. The pipeline discovers them by type
 * rather than by name, so adding a detector is adding a bean — no registry to
 * update, no list to keep in step.
 */
@Configuration(proxyBeanMethods = false)
public class GuardrailInputConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GuardrailInputConfiguration.class);

    /**
     * The key used to fingerprint matched values in evidence.
     *
     * <p>A development default exists so that the service starts without a secret
     * store, and it logs a warning, because the consequences of shipping with it
     * are specific: every deployment using the default shares a keyspace, so
     * fingerprints become comparable <em>across</em> organisations, and an attacker
     * who knows the default can brute-force the small-search-space values —
     * card numbers, national identifiers — straight back out of the audit table.
     * The key is what makes the digest a redaction rather than an obfuscation.
     */
    @Bean
    @ConditionalOnMissingBean
    public Fingerprints evidenceFingerprints(
            @Value("${guardrail.evidence.fingerprint-key:}") String key) {
        if (key == null || key.isBlank()) {
            log.warn("guardrail.evidence.fingerprint-key is not set: evidence fingerprints will use "
                    + "a well-known development key, which makes short values such as card numbers "
                    + "recoverable from the evidence store by brute force. Set it from your secret "
                    + "store before handling production traffic.");
            return Fingerprints.withKey("development-only-evidence-fingerprint-key");
        }
        return Fingerprints.withKey(key);
    }

    @Bean
    public PromptSizeGuardrail promptSizeGuardrail() {
        return new PromptSizeGuardrail();
    }

    @Bean
    public PromptInjectionGuardrail promptInjectionGuardrail() {
        return new PromptInjectionGuardrail();
    }

    @Bean
    public JailbreakGuardrail jailbreakGuardrail() {
        return new JailbreakGuardrail();
    }

    @Bean
    public PiiGuardrail piiGuardrail(Fingerprints fingerprints) {
        return new PiiGuardrail(fingerprints);
    }

    @Bean
    public SecretGuardrail secretGuardrail(Fingerprints fingerprints) {
        return new SecretGuardrail(fingerprints);
    }

    @Bean
    public MaliciousContentGuardrail maliciousContentGuardrail() {
        return new MaliciousContentGuardrail();
    }
}
