package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * How free the model is to decide whether to call a tool.
 *
 * @param mode the constraint applied
 * @param name the tool to force, set only when {@code mode} is {@link Mode#REQUIRED_TOOL}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ToolChoice(Mode mode, @Nullable String name) {

    public static final ToolChoice AUTO = new ToolChoice(Mode.AUTO, null);
    public static final ToolChoice NONE = new ToolChoice(Mode.NONE, null);
    public static final ToolChoice REQUIRED = new ToolChoice(Mode.REQUIRED, null);

    public ToolChoice {
        Objects.requireNonNull(mode, "mode must not be null");
        if (mode == Mode.REQUIRED_TOOL && name == null) {
            throw new IllegalArgumentException("REQUIRED_TOOL needs the tool name");
        }
    }

    public static ToolChoice require(String toolName) {
        return new ToolChoice(Mode.REQUIRED_TOOL, toolName);
    }

    /** Tool-selection constraints, normalised across providers. */
    public enum Mode {

        /** The model decides whether to call a tool. */
        AUTO,

        /** The model must not call a tool. */
        NONE,

        /** The model must call some tool, but chooses which. */
        REQUIRED,

        /** The model must call one specific tool. */
        REQUIRED_TOOL
    }
}
