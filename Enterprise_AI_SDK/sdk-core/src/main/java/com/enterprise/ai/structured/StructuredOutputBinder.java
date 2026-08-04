package com.enterprise.ai.structured;

import com.enterprise.ai.api.exception.StructuredOutputException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.temporal.Temporal;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.lang.Nullable;

/**
 * Derives a JSON schema from a Java type and binds model output back to it.
 *
 * <p>The schema is sent to the runtime service rather than being described in
 * prose inside the prompt. That matters: a schema the gateway can hand to a
 * provider's structured-output mode is <em>enforced</em> during generation,
 * whereas "please reply with JSON matching this shape" is a request the model is
 * free to ignore — usually at 3am, in production, on the request that mattered.
 *
 * <p>Schemas are generated once per type and cached; reflection on every call
 * would be pure overhead on a hot path.
 */
public class StructuredOutputBinder {

    private static final Set<Class<?>> INTEGER_TYPES = Set.of(
            int.class, Integer.class, long.class, Long.class, short.class, Short.class);

    private static final Set<Class<?>> NUMBER_TYPES = Set.of(
            double.class, Double.class, float.class, Float.class, BigDecimal.class);

    private static final Set<Class<?>> BOOLEAN_TYPES = Set.of(boolean.class, Boolean.class);

    private final ObjectMapper objectMapper;
    private final Map<Class<?>, JsonNode> schemaCache = new ConcurrentHashMap<>();

    public StructuredOutputBinder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Builds (and caches) a JSON schema describing {@code type}.
     *
     * @param type the target type; records and plain beans are both supported
     * @return the schema as a JSON tree
     */
    public JsonNode schemaFor(Class<?> type) {
        return schemaCache.computeIfAbsent(type, t -> buildSchema(t, 0));
    }

    /**
     * Binds a response to {@code type}.
     *
     * @param structured the pre-parsed object from the runtime service, when it supplied one
     * @param content    the raw text, used when {@code structured} is absent
     * @param type       the target type
     * @return the bound instance
     * @throws StructuredOutputException if the output cannot be parsed or bound
     */
    public Object bind(@Nullable JsonNode structured, String content, Class<?> type) {
        JsonNode source = structured;
        if (source == null || source.isNull() || source.isMissingNode()) {
            source = parseLenient(content, type);
        }
        try {
            return objectMapper.treeToValue(source, type);
        } catch (Exception e) {
            throw new StructuredOutputException(type, content,
                    e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), e);
        }
    }

    /**
     * Parses text that should be JSON but may be wrapped in a Markdown fence.
     *
     * <p>Models add {@code ```json} fences even when told not to. Failing the
     * whole request over three backticks would be pedantry, not rigour.
     */
    private JsonNode parseLenient(String content, Class<?> type) {
        String candidate = stripCodeFence(content).trim();
        if (candidate.isEmpty()) {
            throw new StructuredOutputException(type, content, "the response was empty", null);
        }
        try {
            return objectMapper.readTree(candidate);
        } catch (Exception e) {
            throw new StructuredOutputException(type, content, "the response was not valid JSON", e);
        }
    }

    private String stripCodeFence(String content) {
        String trimmed = content.trim();
        if (!trimmed.startsWith("```")) {
            return trimmed;
        }
        int firstNewline = trimmed.indexOf('\n');
        int closingFence = trimmed.lastIndexOf("```");
        if (firstNewline < 0 || closingFence <= firstNewline) {
            return trimmed;
        }
        return trimmed.substring(firstNewline + 1, closingFence);
    }

    private JsonNode buildSchema(Class<?> type, int depth) {
        ObjectNode schema = objectMapper.createObjectNode();

        if (type == String.class || CharSequence.class.isAssignableFrom(type)
                || Temporal.class.isAssignableFrom(type)) {
            return schema.put("type", "string");
        }
        if (INTEGER_TYPES.contains(type)) {
            return schema.put("type", "integer");
        }
        if (NUMBER_TYPES.contains(type)) {
            return schema.put("type", "number");
        }
        if (BOOLEAN_TYPES.contains(type)) {
            return schema.put("type", "boolean");
        }
        if (type.isEnum()) {
            schema.put("type", "string");
            ArrayNode values = schema.putArray("enum");
            for (Object constant : type.getEnumConstants()) {
                values.add(((Enum<?>) constant).name());
            }
            return schema;
        }

        // Guard against self-referential models producing an infinite schema.
        if (depth > 8) {
            return schema.put("type", "object");
        }

        if (type.isRecord()) {
            return buildObjectSchema(schema, type, depth);
        }
        if (Map.class.isAssignableFrom(type)) {
            return schema.put("type", "object");
        }
        return buildObjectSchema(schema, type, depth);
    }

    private JsonNode buildObjectSchema(ObjectNode schema, Class<?> type, int depth) {
        schema.put("type", "object");
        ObjectNode properties = schema.putObject("properties");
        ArrayNode required = schema.putArray("required");

        if (type.isRecord()) {
            for (RecordComponent component : type.getRecordComponents()) {
                properties.set(component.getName(),
                        schemaForMember(component.getType(), component.getGenericType(), depth));
                required.add(component.getName());
            }
        } else {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (field.isSynthetic() || java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                properties.set(field.getName(),
                        schemaForMember(field.getType(), field.getGenericType(), depth));
                required.add(field.getName());
            }
        }

        // Providers that enforce schemas reject additional keys only when told to.
        schema.put("additionalProperties", false);
        return schema;
    }

    private JsonNode schemaForMember(Class<?> rawType, Type genericType, int depth) {
        if (Collection.class.isAssignableFrom(rawType)) {
            ObjectNode array = objectMapper.createObjectNode();
            array.put("type", "array");
            array.set("items", buildSchema(elementType(genericType), depth + 1));
            return array;
        }
        return buildSchema(rawType, depth + 1);
    }

    private Class<?> elementType(Type genericType) {
        if (genericType instanceof ParameterizedType parameterized) {
            Type[] arguments = parameterized.getActualTypeArguments();
            if (arguments.length == 1 && arguments[0] instanceof Class<?> element) {
                return element;
            }
        }
        return String.class;
    }
}
