package com.enterprise.ai.runtime.evaluation.check;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks generated JSON against the caller's response schema.
 *
 * <h2>Scope, stated plainly</h2>
 *
 * <p>This validates the subset of JSON Schema that structured-output callers
 * actually use: {@code type}, {@code required}, {@code properties},
 * {@code items} and {@code enum}. It does not implement {@code $ref},
 * {@code allOf}/{@code anyOf}/{@code oneOf}, conditional schemas or format
 * assertions.
 *
 * <p>That is a deliberate scope rather than an unfinished one. Full JSON Schema
 * validation belongs in the Evaluation Service, which can run a complete
 * implementation asynchronously without adding a validator's dependency tree and
 * its CPU cost to every synchronous request. What runs inline is the cheap,
 * deterministic check that catches the failure worth blocking on: a model that
 * returned prose, or returned an object missing the field the caller is about to
 * dereference.
 *
 * <p>Unsupported keywords are ignored rather than failed. Failing a response
 * because its schema used {@code oneOf} would block a request this validator
 * simply has no opinion about.
 */
public class SchemaValidator {

    private final ObjectMapper objectMapper;

    public SchemaValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Validates a document against a schema.
     *
     * @param documentJson the generated JSON, or null if the model returned none
     * @param schemaJson   the caller's schema
     * @return the violations found; empty means valid
     */
    public List<String> validate(String documentJson, String schemaJson) {
        if (schemaJson == null || schemaJson.isBlank()) {
            return List.of();
        }
        if (documentJson == null || documentJson.isBlank()) {
            return List.of("the response contained no structured output, but a schema was requested");
        }

        JsonNode document;
        JsonNode schema;
        try {
            document = objectMapper.readTree(documentJson);
            schema = objectMapper.readTree(schemaJson);
        } catch (Exception e) {
            return List.of("the response was not valid JSON: " + e.getMessage());
        }

        List<String> violations = new ArrayList<>();
        validateNode(document, schema, "$", violations);
        return List.copyOf(violations);
    }

    private void validateNode(JsonNode node, JsonNode schema, String path, List<String> violations) {
        String type = schema.path("type").asText(null);
        if (type != null && !matchesType(node, type)) {
            violations.add(path + " should be " + type + " but was " + describe(node));
            // No point descending into a node whose shape is already wrong; every
            // child would report a second, derivative violation.
            return;
        }

        JsonNode allowed = schema.path("enum");
        if (allowed.isArray() && !contains(allowed, node)) {
            violations.add(path + " is not one of the permitted values");
        }

        for (JsonNode required : schema.path("required")) {
            String name = required.asText();
            if (!node.has(name)) {
                violations.add(path + "." + name + " is required but was not present");
            }
        }

        JsonNode properties = schema.path("properties");
        if (properties.isObject()) {
            properties.fields().forEachRemaining(entry -> {
                JsonNode child = node.get(entry.getKey());
                if (child != null) {
                    validateNode(child, entry.getValue(), path + "." + entry.getKey(), violations);
                }
            });
        }

        JsonNode items = schema.path("items");
        if (items.isObject() && node.isArray()) {
            for (int index = 0; index < node.size(); index++) {
                validateNode(node.get(index), items, path + "[" + index + "]", violations);
            }
        }
    }

    private boolean matchesType(JsonNode node, String type) {
        return switch (type) {
            case "object" -> node.isObject();
            case "array" -> node.isArray();
            case "string" -> node.isTextual();
            // JSON has one number type; a schema asking for an integer is satisfied
            // by 3 but not by 3.5.
            case "number" -> node.isNumber();
            case "integer" -> node.isIntegralNumber();
            case "boolean" -> node.isBoolean();
            case "null" -> node.isNull();
            default -> true;
        };
    }

    private boolean contains(JsonNode allowed, JsonNode value) {
        for (JsonNode candidate : allowed) {
            if (candidate.equals(value)) {
                return true;
            }
        }
        return false;
    }

    private String describe(JsonNode node) {
        if (node.isObject()) {
            return "object";
        }
        if (node.isArray()) {
            return "array";
        }
        if (node.isTextual()) {
            return "string";
        }
        if (node.isNumber()) {
            return "number";
        }
        if (node.isBoolean()) {
            return "boolean";
        }
        return "null";
    }
}
