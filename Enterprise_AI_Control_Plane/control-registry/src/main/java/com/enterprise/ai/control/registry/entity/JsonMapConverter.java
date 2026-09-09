package com.enterprise.ai.control.registry.entity;

import com.enterprise.ai.control.common.json.ControlPlaneJson;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stores a small string map as a JSON column.
 *
 * <p>Used for labels, which are free-form and searched rarely. A join table
 * would be the textbook answer and would buy an index nothing queries, at the
 * cost of a second write on every metadata change.
 *
 * <p>Holds its own mapper as a constant because JPA instantiates converters
 * itself, outside the Spring context — there is nowhere to inject one. The
 * canonical mapper is used so a map that has not changed serializes to the same
 * bytes, and an unchanged row does not look dirty to Hibernate.
 */
@Converter
public class JsonMapConverter implements AttributeConverter<Map<String, String>, String> {

    private static final ObjectMapper MAPPER = ControlPlaneJson.canonical();

    private static final TypeReference<Map<String, String>> TYPE = new TypeReference<>() {
    };

    @Override
    public String convertToDatabaseColumn(Map<String, String> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return null;
        }
        try {
            // Sorted, so the column's bytes depend on content and not on the
            // iteration order of whatever map the caller happened to build.
            return MAPPER.writeValueAsString(new TreeMap<>(attribute));
        } catch (Exception e) {
            throw new IllegalStateException("cannot serialize labels", e);
        }
    }

    @Override
    public Map<String, String> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(dbData, TYPE);
        } catch (Exception e) {
            throw new IllegalStateException("cannot read labels", e);
        }
    }
}
