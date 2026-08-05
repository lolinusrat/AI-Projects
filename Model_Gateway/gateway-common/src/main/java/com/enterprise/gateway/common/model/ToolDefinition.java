package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Objects;

/**
 * A tool the model may call, described in provider-neutral terms.
 *
 * <p>The gateway declares tools to the provider and returns whichever the model
 * chose. It never executes one — tool execution is the Runtime Service's
 * concern, and a gateway that ran tools would be making business calls with
 * vendor credentials in scope.
 *
 * @param name        identifier the model uses to select this tool
 * @param description what the tool does; this is prompt material and materially affects selection
 * @param parameters  JSON Schema for the tool's arguments
 */
public record ToolDefinition(String name, String description, JsonNode parameters) {

    public ToolDefinition {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(parameters, "parameters schema must not be null");
        description = description == null ? "" : description;
    }
}
