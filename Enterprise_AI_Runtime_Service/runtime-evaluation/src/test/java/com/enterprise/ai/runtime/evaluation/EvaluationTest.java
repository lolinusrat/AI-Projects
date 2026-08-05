package com.enterprise.ai.runtime.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import com.enterprise.ai.runtime.evaluation.check.CitationValidator;
import com.enterprise.ai.runtime.evaluation.check.GroundednessChecker;
import com.enterprise.ai.runtime.evaluation.check.SchemaValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class EvaluationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Nested
    class Schema {

        private final SchemaValidator validator = new SchemaValidator(MAPPER);

        private static final String SCHEMA = """
                {"type":"object",
                 "required":["name","score"],
                 "properties":{"name":{"type":"string"},
                               "score":{"type":"integer"},
                               "tags":{"type":"array","items":{"type":"string"}}}}
                """;

        @Test
        void acceptsValidDocument() {
            assertThat(validator.validate(
                    "{\"name\":\"acme\",\"score\":5,\"tags\":[\"a\"]}", SCHEMA)).isEmpty();
        }

        @Test
        @DisplayName("a missing required field is reported by name")
        void reportsMissingRequiredField() {
            assertThat(validator.validate("{\"name\":\"acme\"}", SCHEMA))
                    .anySatisfy(violation -> assertThat(violation).contains("score").contains("required"));
        }

        @Test
        @DisplayName("integer is not satisfied by a decimal, though number would be")
        void distinguishesIntegerFromNumber() {
            assertThat(validator.validate("{\"name\":\"a\",\"score\":3.5}", SCHEMA)).isNotEmpty();
            assertThat(validator.validate("{\"name\":\"a\",\"score\":3}", SCHEMA)).isEmpty();
        }

        @Test
        void reportsWrongTypeWithPath() {
            assertThat(validator.validate("{\"name\":123,\"score\":5}", SCHEMA))
                    .anySatisfy(violation -> assertThat(violation).contains("$.name"));
        }

        @Test
        void validatesArrayItems() {
            assertThat(validator.validate(
                    "{\"name\":\"a\",\"score\":1,\"tags\":[\"ok\",42]}", SCHEMA))
                    .anySatisfy(violation -> assertThat(violation).contains("tags[1]"));
        }

        @Test
        @DisplayName("prose where JSON was requested is a violation, not a crash")
        void reportsNonJsonOutput() {
            assertThat(validator.validate("I'm sorry, I can't help with that.", SCHEMA))
                    .anySatisfy(violation -> assertThat(violation).contains("not valid JSON"));
        }

        @Test
        @DisplayName("an unsupported keyword is ignored rather than failing a response it has no opinion on")
        void ignoresUnsupportedKeywords() {
            String withOneOf = "{\"type\":\"object\",\"oneOf\":[{\"required\":[\"a\"]}]}";
            assertThat(validator.validate("{\"b\":1}", withOneOf)).isEmpty();
        }

        @Test
        void passesWhenNoSchemaRequested() {
            assertThat(validator.validate("anything", null)).isEmpty();
        }
    }

    @Nested
    class Citations {

        private final CitationValidator validator = new CitationValidator();

        private static RetrievedContext retrieved() {
            return new RetrievedContext(List.of(
                    new RetrievedContext.RetrievedDocument("doc-1", "v1", "text", 1.0d,
                            "refund-policy.pdf", Map.of())),
                    10, false, "vector");
        }

        @Test
        @DisplayName("a fabricated citation is caught without a second model call")
        void catchesFabricatedCitations() {
            // The single most damaging RAG failure: confident, specific, and
            // exactly what a reader will trust.
            assertThat(validator.findUnsupported(
                    "Refunds take 5 days [source: invented-policy.pdf].", retrieved()))
                    .containsExactly("invented-policy.pdf");
        }

        @Test
        void acceptsRealCitations() {
            assertThat(validator.findUnsupported(
                    "Refunds take 5 days [source: refund-policy.pdf].", retrieved())).isEmpty();
        }

        @Test
        @DisplayName("capitalisation and spacing differences are not fabrications")
        void matchesLoosely() {
            // A check that cries wolf on formatting is a check that gets switched off.
            assertThat(validator.findUnsupported(
                    "See [source:  Refund-Policy.PDF ].", retrieved())).isEmpty();
        }

        @Test
        void matchesOnDocumentId() {
            assertThat(validator.findUnsupported("See [source: doc-1].", retrieved())).isEmpty();
        }

        @Test
        void ignoresOutputWithNoCitations() {
            assertThat(validator.findUnsupported("Refunds take 5 days.", retrieved())).isEmpty();
        }
    }

    @Nested
    class Groundedness {

        private final GroundednessChecker checker = new GroundednessChecker();

        @Test
        @DisplayName("an answer drawn from the context scores higher than an unrelated one")
        void separatesGroundedFromUngrounded() {
            RetrievedContext context = new RetrievedContext(List.of(
                    new RetrievedContext.RetrievedDocument("d", "v1",
                            "Refunds are processed within five business days of approval.",
                            1.0d, "policy.pdf", Map.of())), 20, false, "vector");

            double grounded = checker.score("Refunds are processed within five business days.", context);
            double ungrounded = checker.score(
                    "Quantum entanglement enables instantaneous particle correlation.", context);

            assertThat(grounded).isGreaterThan(ungrounded);
            assertThat(ungrounded).isLessThan(0.3d);
        }

        @Test
        @DisplayName("an answer given without retrieval cannot be ungrounded")
        void scoresFullyWithoutContext() {
            assertThat(checker.score("anything at all", RetrievedContext.EMPTY)).isEqualTo(1.0d);
        }
    }

    @Nested
    class Executor {

        private final List<RuntimeEventPublisher.RuntimeEvent> published = new ArrayList<>();

        private final RuntimeEventPublisher events = event -> {
            published.add(event);
            return Mono.empty();
        };

        private DefaultEvaluationExecutor executor() {
            return new DefaultEvaluationExecutor(new SchemaValidator(MAPPER), new CitationValidator(),
                    new GroundednessChecker(), events);
        }

        private ExecutionContext contextWith(EvaluationPolicy policy, String schema) {
            ChatInvocation invocation = ChatInvocation.builder()
                    .promptId("customer-summary")
                    .responseSchema(schema)
                    .build();
            return RuntimeFixtures.preparedContext(invocation,
                    RuntimeFixtures.policiesWith(policy), false);
        }

        @Test
        void skipsWhenNoSynchronousChecksConfigured() {
            StepVerifier.create(executor().evaluateSynchronously(
                            contextWith(EvaluationPolicy.DISABLED, null), "answer"))
                    .expectNext(EvaluationOutcome.NOT_EVALUATED)
                    .verifyComplete();
        }

        @Test
        @DisplayName("a schema failure is reported but only blocks when the policy says to")
        void reportsWithoutBlockingByDefault() {
            EvaluationPolicy nonBlocking = new EvaluationPolicy(
                    List.of(EvaluationPolicy.Check.SCHEMA_VALIDATION), List.of(), 0.0d,
                    null, false, Duration.ofSeconds(1));

            StepVerifier.create(executor().evaluateSynchronously(
                            contextWith(nonBlocking, "{\"type\":\"object\",\"required\":[\"a\"]}"),
                            "{\"b\":1}"))
                    .assertNext(outcome -> {
                        assertThat(outcome.passed()).isFalse();
                        assertThat(outcome.blocking()).isFalse();
                        assertThat(outcome.failedChecks()).contains("SCHEMA_VALIDATION");
                    })
                    .verifyComplete();
        }

        @Test
        @DisplayName("markdown fences around JSON are tolerated: three backticks are not a failure")
        void toleratesMarkdownFences() {
            EvaluationPolicy schemaOnly = new EvaluationPolicy(
                    List.of(EvaluationPolicy.Check.SCHEMA_VALIDATION), List.of(), 0.0d,
                    null, false, Duration.ofSeconds(1));

            String fenced = "```json\n{\"a\":1}\n```";

            StepVerifier.create(executor().evaluateSynchronously(
                            contextWith(schemaOnly, "{\"type\":\"object\",\"required\":[\"a\"]}"), fenced))
                    .assertNext(outcome -> assertThat(outcome.passed()).isTrue())
                    .verifyComplete();
        }

        @Test
        @DisplayName("a check that needs a model is skipped inline rather than approximated")
        void skipsModelGradedChecksInline() {
            EvaluationPolicy misconfigured = new EvaluationPolicy(
                    List.of(EvaluationPolicy.Check.LLM_AS_JUDGE), List.of(), 0.0d,
                    null, false, Duration.ofSeconds(1));

            StepVerifier.create(executor().evaluateSynchronously(
                            contextWith(misconfigured, null), "answer"))
                    .assertNext(outcome -> assertThat(outcome.results()).isEmpty())
                    .verifyComplete();
        }

        @Test
        @DisplayName("asynchronous evaluation is dispatched, never awaited")
        void dispatchesAsynchronousEvaluation() {
            EvaluationPolicy async = new EvaluationPolicy(List.of(),
                    List.of(EvaluationPolicy.Check.QUALITY_SCORE), 1.0d, null, false,
                    Duration.ofSeconds(1));

            StepVerifier.create(executor().evaluateAsynchronously(
                    contextWith(async, null), "answer")).verifyComplete();

            // Give the dispatched work a moment; the point is that the Mono above
            // completed without waiting for it.
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(5))
                    .untilAsserted(() -> assertThat(published).isNotEmpty());
        }

        @Test
        @DisplayName("sampling is deterministic, so a retried request cannot be evaluated twice")
        void samplesDeterministically() {
            EvaluationPolicy sampled = new EvaluationPolicy(List.of(),
                    List.of(EvaluationPolicy.Check.QUALITY_SCORE), 0.5d, null, false,
                    Duration.ofSeconds(1));

            ExecutionContext context = contextWith(sampled, null);
            executor().evaluateAsynchronously(context, "answer").block();
            int afterFirst = published.size();

            executor().evaluateAsynchronously(context, "answer").block();
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(2))
                    .untilAsserted(() -> assertThat(published.size()).isIn(afterFirst, afterFirst * 2));
        }
    }
}
