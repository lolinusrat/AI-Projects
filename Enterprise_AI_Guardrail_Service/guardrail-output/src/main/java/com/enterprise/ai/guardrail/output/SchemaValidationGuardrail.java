package com.enterprise.ai.guardrail.output;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.OutputGuardrail;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SchemaValidatorsConfig;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Validates structured output against the schema the use case declared.
 *
 * <h2>Why a schema check belongs in a guardrail service</h2>
 *
 * <p>It reads as a correctness concern rather than a safety one, and it is both.
 * The applications that ask a model for JSON generally feed that JSON straight
 * into something — a workflow engine, a database write, a downstream API call, a
 * tool invocation. A response that is <em>almost</em> the right shape is the
 * dangerous case: it parses, it passes a null check, and the wrong field ends up
 * in a customer record. Catching it here means the calling application never has
 * to be defensive about a contract it was told would hold.
 *
 * <p>For agentic use cases this is a genuine security control, because the
 * "structured output" is a tool call. A malformed or unexpected tool argument is
 * how an agent gets talked into calling the right function with the wrong target.
 *
 * <h2>Compiled schemas are cached</h2>
 *
 * <p>Schema compilation is expensive and the schema changes only when the policy
 * version does, so compiled schemas are cached by content. Without it, a
 * high-traffic profile recompiles the same schema thousands of times a second and
 * this becomes the most expensive check in the pipeline by an order of magnitude.
 */
public class SchemaValidationGuardrail implements OutputGuardrail {

    private static final Logger log = LoggerFactory.getLogger(SchemaValidationGuardrail.class);

    private static final String ID = "schema-validation";

    /** Option carrying the JSON Schema, as published in the policy. */
    public static final String OPTION_SCHEMA = "schema";

    /** Option controlling whether a fenced code block is unwrapped before parsing. */
    public static final String OPTION_UNWRAP_MARKDOWN = "unwrapMarkdown";

    /** Models wrap JSON in a fence far more often than not, whatever they were asked. */
    private static final Pattern FENCED_BLOCK = Pattern.compile(
            "```(?:json|JSON)?\\s*\\n?(.*?)\\n?\\s*```", Pattern.DOTALL);

    private final ObjectMapper objectMapper;
    private final JsonSchemaFactory schemaFactory;
    private final Map<String, JsonSchema> compiledSchemas = new ConcurrentHashMap<>();

    public SchemaValidationGuardrail(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.SCHEMA_VALIDATION;
    }

    @Override
    public int order() {
        // First in the output phase. It is cheap, and a response that is not the
        // agreed shape is a finding regardless of what the other checks think of
        // its content.
        return 0;
    }

    @Override
    public String description() {
        return "Validates structured output against the JSON Schema published for the use case, "
                + "unwrapping markdown fences first.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        CheckSetting setting = context.settingFor(check());

        String schemaText = setting.option(OPTION_SCHEMA).orElse(null);
        if (schemaText == null || schemaText.isBlank()) {
            // Enabled without a schema is a policy mistake, not a violation. Skipped
            // rather than clean, so the audit trail records that nothing was checked
            // instead of implying the output conformed to something.
            return GuardrailResult.skipped(ID, check(),
                    "the profile enabled schema validation without publishing a schema");
        }

        String output = context.outputText();
        if (output == null || output.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        JsonSchema schema;
        try {
            schema = compiledSchemas.computeIfAbsent(schemaText, this::compile);
        } catch (RuntimeException e) {
            log.error("schema published for profile '{}' does not compile: {}",
                    context.guardrailProfileId(), e.getMessage());
            return GuardrailResult.failed(ID, check(),
                    Duration.ofNanos(System.nanoTime() - started),
                    "the published schema does not compile");
        }

        String candidate = setting.booleanOption(OPTION_UNWRAP_MARKDOWN, true)
                ? unwrap(output)
                : output;

        Duration elapsed;
        JsonNode parsed;
        try {
            parsed = objectMapper.readTree(candidate);
        } catch (Exception e) {
            elapsed = Duration.ofNanos(System.nanoTime() - started);
            return violation(context, setting, elapsed, List.of(
                    "the response is not valid JSON"), Severity.HIGH);
        }

        Set<ValidationMessage> problems = schema.validate(parsed);
        elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (problems.isEmpty()) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        List<String> reasons = new ArrayList<>();
        for (ValidationMessage problem : problems.stream().limit(20).toList()) {
            // The message names the failing path and the constraint. It does not
            // include the offending value: this reaches the caller, and a schema
            // violation on a field holding a customer's data would otherwise echo
            // that data into an error body.
            reasons.add("at " + problem.getInstanceLocation() + ": " + problem.getMessage());
        }
        return violation(context, setting, elapsed, reasons, Severity.MEDIUM);
    }

    private GuardrailResult violation(GuardrailExecutionContext context, CheckSetting setting,
                                      Duration elapsed, List<String> reasons, Severity severity) {
        GuardrailResult.Builder result = GuardrailResult.builder(ID, check())
                .severity(severity)
                .confidence(1.0d)
                .duration(elapsed);

        for (String reason : reasons) {
            result.evidence(Evidence.builder(ID, check())
                    .ruleId("SCHEMA_VIOLATION")
                    .severity(severity)
                    .confidence(1.0d)
                    .reason(reason)
                    .retention(context.profile().evidenceRetention())
                    .build());
        }
        return result
                .decision(setting.isViolation(severity, 1.0d)
                        ? setting.proposedDecision()
                        : Decision.WARN)
                .message("the response does not conform to the schema for this use case")
                .build();
    }

    /**
     * Strips a markdown code fence, if there is one.
     *
     * <p>Models emit fenced JSON constantly, including when the prompt asked for
     * raw JSON and the API was called in a JSON-only mode. Treating that as a
     * schema violation would fail a response that is, in every way that matters,
     * correct — so the fence is removed rather than punished. A profile that
     * genuinely requires raw output can turn this off.
     */
    private String unwrap(String output) {
        Matcher matcher = FENCED_BLOCK.matcher(output.trim());
        return matcher.find() ? matcher.group(1).trim() : output.trim();
    }

    private JsonSchema compile(String schemaText) {
        SchemaValidatorsConfig config = SchemaValidatorsConfig.builder().build();
        try {
            return schemaFactory.getSchema(objectMapper.readTree(schemaText), config);
        } catch (Exception e) {
            throw new IllegalArgumentException("schema is not valid JSON Schema: " + e.getMessage(), e);
        }
    }
}
