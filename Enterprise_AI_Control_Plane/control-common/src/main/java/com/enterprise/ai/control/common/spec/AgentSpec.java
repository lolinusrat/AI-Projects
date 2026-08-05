package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A registered agent: what it may do, with which tools, remembering what.
 *
 * <p>Governed here, orchestrated by the Runtime Service. This registry does not
 * run a workflow, call a tool, or hold a conversation — it holds the approved
 * statement of what an agent is permitted to do, so that "which agents can issue
 * a refund" is a question with a queryable, versioned, audited answer rather
 * than one answered by reading application code.
 *
 * <p>The two fields that actually contain the blast radius are
 * {@link #maxIterations} and {@link ToolPermission#requiresApproval}. An agent
 * loop with no iteration ceiling is an unbounded spend authorisation, and a
 * write-capable tool with no approval gate is an unbounded action authorisation.
 * Both are validated rather than defaulted.
 *
 * @param name             human-readable name
 * @param description      what the agent does
 * @param workflow         ordered steps the agent performs
 * @param toolPermissions  tools it may invoke, and under what conditions
 * @param memory           what it retains between turns
 * @param executionProfile model profile its reasoning runs under
 * @param maxIterations    ceiling on reasoning loops before the run is abandoned
 * @param maxRunDuration   wall-clock ceiling on one agent run
 */
public record AgentSpec(
        String name,
        String description,
        List<Step> workflow,
        List<ToolPermission> toolPermissions,
        MemoryPolicy memory,
        String executionProfile,
        int maxIterations,
        Duration maxRunDuration) implements ConfigurationSpec {

    public AgentSpec {
        workflow = workflow == null ? List.of() : List.copyOf(workflow);
        toolPermissions = toolPermissions == null ? List.of() : List.copyOf(toolPermissions);
        memory = memory == null ? MemoryPolicy.NONE : memory;
        maxRunDuration = maxRunDuration == null ? Duration.ofMinutes(5) : maxRunDuration;
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.AGENT;
    }

    @Override
    public Set<ConfigurationRef> references() {
        Set<ConfigurationRef> refs = new LinkedHashSet<>();
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.MODEL_PROFILE, executionProfile);
        workflow.forEach(step -> ApplicationSpec.addIfPresent(refs, ConfigurationKind.PROMPT, step.promptId()));
        return refs;
    }

    /** Tools this agent may invoke that change state somewhere. */
    public List<ToolPermission> mutatingTools() {
        return toolPermissions.stream().filter(ToolPermission::mutating).toList();
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(ApplicationSpec.isBlank(name), "spec.name", "an agent needs a name")
                .addIf(workflow.isEmpty(), "spec.workflow", "an agent needs at least one step")
                .addIf(ApplicationSpec.isBlank(executionProfile), "spec.executionProfile",
                        "an agent needs a model profile to reason under")
                .addIf(maxIterations < 1, "spec.maxIterations", "maxIterations must be at least 1")
                // The ceiling that turns an agent bug from an incident into a
                // bounded cost. Fifty loops of a reasoning model is already a
                // four-figure day if a use case is busy.
                .addIf(maxIterations > 50, "spec.maxIterations",
                        "maxIterations above 50 leaves no meaningful ceiling on a runaway loop")
                .addIf(maxRunDuration.isNegative() || maxRunDuration.isZero(), "spec.maxRunDuration",
                        "maxRunDuration must be positive")
                .addIf(maxRunDuration.toMinutes() > 30, "spec.maxRunDuration",
                        "a run longer than 30 minutes should be a scheduled job, not an agent run");

        Set<String> stepNames = new HashSet<>();
        for (int index = 0; index < workflow.size(); index++) {
            Step step = workflow.get(index);
            step.validate(result, "spec.workflow[" + index + "]");
            if (!stepNames.add(step.name())) {
                result.add("spec.workflow[" + index + "].name",
                        "duplicate step name '" + step.name() + "'");
            }
        }

        Set<String> toolNames = new HashSet<>();
        for (int index = 0; index < toolPermissions.size(); index++) {
            ToolPermission permission = toolPermissions.get(index);
            permission.validate(result, "spec.toolPermissions[" + index + "]");
            if (!toolNames.add(permission.tool())) {
                result.add("spec.toolPermissions[" + index + "].tool",
                        "duplicate permission for tool '" + permission.tool() + "'");
            }
        }

        // Steps that reach for a tool the agent was never granted fail at run
        // time, mid-conversation, after the caller has been billed for the
        // reasoning that got there.
        for (int index = 0; index < workflow.size(); index++) {
            Step step = workflow.get(index);
            for (String tool : step.tools()) {
                result.addIf(!toolNames.contains(tool), "spec.workflow[" + index + "].tools",
                        "step '" + step.name() + "' uses tool '" + tool
                                + "' which the agent has no permission for");
            }
        }
    }

    /**
     * One step in an agent's workflow.
     *
     * @param name      identifier, unique within the workflow
     * @param type      what the step does
     * @param promptId  prompt this step runs, for reasoning steps
     * @param tools     tools this step may call
     * @param optional  whether the run continues when this step fails
     */
    public record Step(String name, StepType type, String promptId, Set<String> tools, boolean optional) {

        public Step {
            tools = tools == null ? Set.of() : Set.copyOf(tools);
            type = type == null ? StepType.REASON : type;
        }

        void validate(ValidationResult result, String path) {
            result.addIf(ApplicationSpec.isBlank(name), path + ".name", "a step needs a name")
                    .addIf(type == StepType.REASON && ApplicationSpec.isBlank(promptId),
                            path + ".promptId", "a REASON step needs a prompt")
                    .addIf(type == StepType.TOOL_CALL && tools.isEmpty(),
                            path + ".tools", "a TOOL_CALL step needs at least one tool")
                    .addIf(type == StepType.HUMAN_APPROVAL && !tools.isEmpty(),
                            path + ".tools", "a HUMAN_APPROVAL step calls no tools");
        }
    }

    /** What a workflow step does. */
    public enum StepType {

        /** A model call against a governed prompt. */
        REASON,

        /** One or more tool invocations. */
        TOOL_CALL,

        /** Retrieval against an approved corpus. */
        RETRIEVE,

        /** A hold for a human decision before the run continues. */
        HUMAN_APPROVAL
    }

    /**
     * Permission to invoke one tool.
     *
     * @param tool             tool identifier as the runtime knows it
     * @param mutating         whether invoking it changes state outside the platform
     * @param requiresApproval whether a human must authorise each invocation
     * @param maxInvocations   ceiling per run; null means bounded only by maxIterations
     */
    public record ToolPermission(String tool, boolean mutating, boolean requiresApproval,
                                 Integer maxInvocations) {

        void validate(ValidationResult result, String path) {
            result.addIf(ApplicationSpec.isBlank(tool), path + ".tool", "a permission needs a tool")
                    .addIf(maxInvocations != null && maxInvocations < 1, path + ".maxInvocations",
                            "maxInvocations must be positive when set")
                    // The rule this registry exists for. An agent that can take an
                    // irreversible external action without a human in the loop is a
                    // decision that must be made explicitly and reviewed, not one
                    // that arrives as a default in a spec nobody read closely.
                    .addIf(mutating && !requiresApproval, path + ".requiresApproval",
                            "tool '" + tool + "' mutates external state; it must require approval");
        }
    }

    /** What an agent retains between turns. */
    public enum MemoryPolicy {

        /** Nothing. Each turn starts clean. */
        NONE,

        /** The current conversation only, discarded when it ends. */
        CONVERSATION,

        /** Retained across conversations for the same end user. */
        USER_SCOPED,

        /** Retained across users within one tenant. */
        TENANT_SCOPED
    }
}
