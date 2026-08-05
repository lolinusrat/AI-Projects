package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.exception.ControlPlaneException;
import com.enterprise.ai.control.common.exception.ErrorCode;
import com.enterprise.ai.control.common.json.ControlPlaneJson;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Turns specifications into stored documents and back, and fingerprints them.
 *
 * <p>The checksum is the load-bearing part. It answers "did this edit change
 * anything" without a field-by-field comparison that would need updating every
 * time a spec gains a field — and it answers "is the snapshot we are about to
 * publish the one already live", which is what stops an idle publish pipeline
 * from cycling the whole fleet's configuration every few minutes for no reason.
 *
 * <p>Uses the canonical mapper, so the fingerprint depends on content and not on
 * the order Jackson happened to walk the fields in.
 */
public class SpecificationCodec {

    private final ObjectMapper canonical;

    public SpecificationCodec() {
        this(ControlPlaneJson.canonical());
    }

    public SpecificationCodec(ObjectMapper canonical) {
        this.canonical = canonical;
    }

    /** Serializes a specification for storage, tagged with its kind. */
    public String toJson(ConfigurationSpec spec) {
        try {
            return canonical.writeValueAsString(spec);
        } catch (JsonProcessingException e) {
            throw new SerializationException("cannot serialize a " + spec.kind() + " specification", e);
        }
    }

    /** Reads a stored specification back, resolving its concrete type from the {@code kind} tag. */
    public ConfigurationSpec fromJson(String json) {
        try {
            return canonical.readValue(json, ConfigurationSpec.class);
        } catch (JsonProcessingException e) {
            throw new SerializationException("cannot read a stored specification", e);
        }
    }

    /** SHA-256 of the canonical serialization, hex-encoded. */
    public String checksum(ConfigurationSpec spec) {
        return checksumOf(toJson(spec));
    }

    /** SHA-256 of an already-serialized document, hex-encoded. */
    public static String checksumOf(String document) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(document.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is required of every JVM. If it is genuinely absent the
            // platform has larger problems than a checksum.
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /** A specification that cannot be written to, or read from, storage. */
    public static class SerializationException extends ControlPlaneException {

        SerializationException(String message, Throwable cause) {
            super(ErrorCode.VALIDATION_FAILED, message, cause);
        }
    }
}
