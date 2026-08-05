package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * What shape the caller needs the response in.
 *
 * <p>{@link Kind#JSON_SCHEMA} is a materially different guarantee from
 * {@link Kind#JSON_OBJECT}: schema mode constrains decoding, so the model
 * <em>cannot</em> emit a non-conforming document, while object mode only asks
 * for valid JSON of any shape. The gateway keeps them distinct and refuses to
 * quietly downgrade one to the other — a caller that asked for a schema and got
 * best-effort JSON has an unenforced contract it believes is enforced.
 *
 * @param kind   which of the three modes was requested
 * @param schema JSON Schema, required for {@link Kind#JSON_SCHEMA} and null otherwise
 * @param name   schema name, which some providers require alongside the schema
 * @param strict whether the provider should reject any deviation rather than coerce
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseFormat(Kind kind, @Nullable JsonNode schema, @Nullable String name, boolean strict) {

    public static final ResponseFormat TEXT = new ResponseFormat(Kind.TEXT, null, null, false);
    public static final ResponseFormat JSON_OBJECT = new ResponseFormat(Kind.JSON_OBJECT, null, null, false);

    public ResponseFormat {
        Objects.requireNonNull(kind, "kind must not be null");
        if (kind == Kind.JSON_SCHEMA && schema == null) {
            throw new IllegalArgumentException("a JSON_SCHEMA response format requires a schema");
        }
    }

    public static ResponseFormat jsonSchema(String name, JsonNode schema) {
        return new ResponseFormat(Kind.JSON_SCHEMA, schema, name, true);
    }

    /** The three output modes the gateway distinguishes. */
    public enum Kind {

        /** Free-form text. */
        TEXT,

        /** Any syntactically valid JSON document. */
        JSON_OBJECT,

        /** JSON constrained to a supplied schema during decoding. */
        JSON_SCHEMA
    }
}
