package com.enterprise.ai.guardrail.common.text;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Turns a matched value into something recordable.
 *
 * <p>Evidence needs to answer "is this the same secret we saw yesterday?" and "how
 * many requests carried this card number?" without the audit store holding the
 * secret or the card number. A keyed digest answers both.
 *
 * <h2>Why the digest is keyed, and truncated</h2>
 *
 * <p>A plain {@code SHA-256} of a matched value is <em>not</em> a redaction. The
 * interesting values here have tiny search spaces: a 16-digit card number is 10^16
 * candidates, a US social security number is 10^9, and both are exhaustible on a
 * laptop. Anyone with the audit table and an unkeyed hash recovers the plaintext
 * by brute force in minutes. HMAC with a deployment-held key removes that — the
 * digest is only reproducible by someone who already holds the key, which makes
 * cross-request correlation work for this service and useless to an attacker who
 * exfiltrates the table alone.
 *
 * <p>The output is truncated to 128 bits because the property needed is collision
 * resistance across one enterprise's evidence rows, not cryptographic strength,
 * and a shorter column is a cheaper index.
 */
public final class Fingerprints {

    private static final HexFormat HEX = HexFormat.of();
    private static final int FINGERPRINT_BYTES = 16;
    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] key;

    /**
     * @param key the deployment's evidence key, from the secret store; never a literal
     */
    public Fingerprints(byte[] key) {
        Objects.requireNonNull(key, "key");
        if (key.length < 16) {
            throw new IllegalArgumentException(
                    "evidence fingerprint key must be at least 16 bytes; a short key makes the "
                            + "digest brute-forceable, which is the whole thing it exists to prevent");
        }
        this.key = key.clone();
    }

    public static Fingerprints withKey(String key) {
        return new Fingerprints(key.getBytes(StandardCharsets.UTF_8));
    }

    /** A stable, keyed fingerprint of {@code value}. */
    public String of(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance(ALGORITHM);
            mac.init(new javax.crypto.spec.SecretKeySpec(key, ALGORITHM));
            byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] truncated = new byte[FINGERPRINT_BYTES];
            System.arraycopy(digest, 0, truncated, 0, FINGERPRINT_BYTES);
            return HEX.formatHex(truncated);
        } catch (NoSuchAlgorithmException | java.security.InvalidKeyException e) {
            // HmacSHA256 is mandatory in every conformant JRE. Reaching here means
            // the security provider set is broken, which is not a condition this
            // service can sensibly continue under.
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }

    /**
     * A masked preview: the first and last few characters, the middle replaced.
     *
     * <p>Enough for an engineer reading an audit row to recognise <em>which</em>
     * key leaked without the row containing it. The retained prefix is what makes
     * it recognisable — {@code AKIA} identifies an AWS access key, {@code ghp_} a
     * GitHub token — and four characters at each end of a high-entropy secret does
     * not meaningfully narrow a brute-force search.
     *
     * <p>Short values are masked completely. A four-character value with two
     * characters shown either side is not masked at all.
     */
    public static String mask(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        int visible = 4;
        if (value.length() <= visible * 2 + 2) {
            return "*".repeat(value.length());
        }
        return value.substring(0, visible)
                + "*".repeat(Math.min(8, value.length() - visible * 2))
                + value.substring(value.length() - visible);
    }
}
