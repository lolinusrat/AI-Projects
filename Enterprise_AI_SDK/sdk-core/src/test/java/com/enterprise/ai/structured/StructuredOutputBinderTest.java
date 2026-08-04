package com.enterprise.ai.structured;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.api.exception.StructuredOutputException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StructuredOutputBinderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final StructuredOutputBinder binder = new StructuredOutputBinder(objectMapper);

    record Address(String city, String country) {
    }

    record Profile(String name, int age, boolean active, Status status, List<String> tags, Address address) {
    }

    enum Status {
        ACTIVE,
        CHURNED
    }

    @Test
    @DisplayName("derives a schema covering every component type of a record")
    void generatesSchema() {
        JsonNode schema = binder.schemaFor(Profile.class);

        assertThat(schema.path("type").asText()).isEqualTo("object");
        assertThat(schema.path("additionalProperties").asBoolean()).isFalse();

        JsonNode properties = schema.path("properties");
        assertThat(properties.path("name").path("type").asText()).isEqualTo("string");
        assertThat(properties.path("age").path("type").asText()).isEqualTo("integer");
        assertThat(properties.path("active").path("type").asText()).isEqualTo("boolean");

        JsonNode status = properties.path("status");
        assertThat(status.path("type").asText()).isEqualTo("string");
        assertThat(status.path("enum")).hasSize(2);

        JsonNode tags = properties.path("tags");
        assertThat(tags.path("type").asText()).isEqualTo("array");
        assertThat(tags.path("items").path("type").asText()).isEqualTo("string");

        // Nested records must be described recursively, or the provider cannot
        // enforce the inner shape and binding fails at runtime instead.
        assertThat(properties.path("address").path("properties").path("city").path("type").asText())
                .isEqualTo("string");

        assertThat(schema.path("required")).hasSize(6);
    }

    @Test
    @DisplayName("prefers the pre-parsed object the platform supplied")
    void bindsFromStructuredNode() throws Exception {
        JsonNode structured = objectMapper.readTree("""
                {"name":"Ada","age":36,"active":true,"status":"ACTIVE",
                 "tags":["vip"],"address":{"city":"Sydney","country":"AU"}}""");

        Profile profile = (Profile) binder.bind(structured, "ignored", Profile.class);

        assertThat(profile.name()).isEqualTo("Ada");
        assertThat(profile.status()).isEqualTo(Status.ACTIVE);
        assertThat(profile.address().city()).isEqualTo("Sydney");
    }

    @Test
    @DisplayName("falls back to parsing the text when no structured object was returned")
    void bindsFromRawText() {
        String json = """
                {"city":"Melbourne","country":"AU"}""";

        Address address = (Address) binder.bind(null, json, Address.class);

        assertThat(address.city()).isEqualTo("Melbourne");
    }

    @Test
    @DisplayName("tolerates a markdown code fence around the JSON")
    void stripsCodeFence() {
        // Models emit fences even when told not to; failing the request over three
        // backticks would be pedantry rather than rigour.
        String fenced = "```json\n{\"city\":\"Perth\",\"country\":\"AU\"}\n```";

        Address address = (Address) binder.bind(null, fenced, Address.class);

        assertThat(address.city()).isEqualTo("Perth");
    }

    @Test
    @DisplayName("reports the raw content when the output cannot be bound")
    void failsWithRawContent() {
        assertThatThrownBy(() -> binder.bind(null, "this is not json at all", Address.class))
                .isInstanceOf(StructuredOutputException.class)
                .satisfies(thrown -> assertThat(((StructuredOutputException) thrown).rawContent())
                        .isEqualTo("this is not json at all"));
    }

    @Test
    @DisplayName("caches schemas so reflection stays off the hot path")
    void cachesSchemas() {
        assertThat(binder.schemaFor(Address.class)).isSameAs(binder.schemaFor(Address.class));
    }
}
