package com.enterprise.ai.control.common.wire;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * An approved agent, as the Runtime Service will receive it.
 *
 * <p>The one section of the snapshot with no counterpart in the Runtime Service
 * today. It is published anyway: the runtime's mapper ignores unknown
 * properties, so a governed agent registry can be stood up, reviewed and
 * published before the orchestrator that consumes it ships. Publishing late
 * would be the harmful order — an orchestrator that starts asking for agent
 * definitions before any exist has no configuration to run on.
 *
 * <p>Carries permissions and ceilings, not behaviour. The workflow is a
 * declaration of what the agent is approved to do; executing it is the
 * orchestrator's job, exactly as executing a guardrail is the guardrail
 * service's.
 *
 * @param agentId          stable identifier
 * @param version          the approved version
 * @param executionProfile model profile its reasoning runs under
 * @param steps            the approved workflow
 * @param tools            tools it may invoke, and under what conditions
 * @param memory           what it retains between turns
 * @param maxIterations    ceiling on reasoning loops
 * @param maxRunDuration   wall-clock ceiling on one run
 */
public record RuntimeAgentDefinition(
        String agentId,
        String version,
        String executionProfile,
        List<Step> steps,
        List<ToolGrant> tools,
        String memory,
        int maxIterations,
        Duration maxRunDuration) {

    public RuntimeAgentDefinition {
        steps = steps == null ? List.of() : List.copyOf(steps);
        tools = tools == null ? List.of() : List.copyOf(tools);
    }

    /**
     * One approved workflow step.
     *
     * @param name     identifier, unique within the workflow
     * @param type     what the step does
     * @param promptId prompt this step runs, for reasoning steps
     * @param tools    tools this step may call
     * @param optional whether the run continues when this step fails
     */
    public record Step(String name, String type, String promptId, Set<String> tools, boolean optional) {

        public Step {
            tools = tools == null ? Set.of() : Set.copyOf(tools);
        }
    }

    /**
     * Permission to invoke one tool.
     *
     * @param tool             tool identifier as the runtime knows it
     * @param requiresApproval whether a human must authorise each invocation
     * @param maxInvocations   ceiling per run; null means bounded only by maxIterations
     */
    public record ToolGrant(String tool, boolean requiresApproval, Integer maxInvocations) {
    }
}
