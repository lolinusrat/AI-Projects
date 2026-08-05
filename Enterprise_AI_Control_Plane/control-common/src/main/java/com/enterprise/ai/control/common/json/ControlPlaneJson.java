package com.enterprise.ai.control.common.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * The two JSON configurations this plane needs, and the reason there are two.
 *
 * <p>Both write {@code Instant} and {@code Duration} as ISO-8601 strings rather
 * than numeric timestamps, because the documents they produce are read by
 * operators and stored for years. {@code PT30S} survives being looked at;
 * {@code 30.000000000} does not.
 */
public final class ControlPlaneJson {

    private ControlPlaneJson() {
    }

    /**
     * For payloads that travel: snapshots, events, API bodies.
     *
     * <p>Unknown properties are ignored on the way in. A management plane
     * outlives its consumers, and a snapshot gaining a field must not break a
     * Runtime Service that has not been redeployed yet — which is the same
     * tolerance the runtime extends to us.
     */
    public static ObjectMapper standard() {
        return base();
    }

    /**
     * For anything that gets hashed.
     *
     * <p>Adds deterministic ordering of both object properties and map keys. The
     * checksum of a specification is what decides whether an edit is a real
     * change, and whether a snapshot is identical to the one already published.
     * Without stable ordering, the same specification serialized twice can hash
     * differently — and the failure mode is not an error but a spurious
     * publication, which is far harder to notice.
     */
    public static ObjectMapper canonical() {
        return base()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY.mappedFeature());
    }

    private static ObjectMapper base() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                // Absent means absent. A snapshot full of explicit nulls is larger,
                // noisier to diff, and invites a consumer to distinguish "null" from
                // "missing" — a distinction this model never makes.
                .setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }
}
