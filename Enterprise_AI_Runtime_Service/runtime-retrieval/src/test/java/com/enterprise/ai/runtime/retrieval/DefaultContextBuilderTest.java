package com.enterprise.ai.runtime.retrieval;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.RetrievalException;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.spi.Retriever;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

class DefaultContextBuilderTest {

    private final RuntimeRetrievalProperties properties = new RuntimeRetrievalProperties();
    private final ReciprocalRankFusion fusion = new ReciprocalRankFusion();
    private final TokenEstimator estimator = new TokenEstimator();

    private static ExecutionContext ragContext() {
        return ragContext(RuntimeFixtures.policies());
    }

    private static ExecutionContext ragContext(RuntimePolicies policies) {
        ChatInvocation invocation = ChatInvocation.builder()
                .promptId("policy-qa")
                .retrieval(new ChatInvocation.RetrievalOptions(true, "refund policy", 5))
                .build();
        ExecutionContext context =
                new ExecutionContext(RuntimeFixtures.caller(), invocation, false);
        context.prompt(RuntimeFixtures.prompt());
        context.policies(policies);
        return context;
    }

    private static Retriever retrieverOf(String strategy, String... documentIds) {
        return new Retriever() {
            @Override
            public String strategy() {
                return strategy;
            }

            @Override
            public Flux<RetrievedContext.RetrievedDocument> retrieve(ExecutionContext context, int topK) {
                AtomicInteger rank = new AtomicInteger();
                return Flux.fromArray(documentIds).take(topK).map(id ->
                        new RetrievedContext.RetrievedDocument(id, "v1", "content of " + id,
                                1.0d / (rank.incrementAndGet()), id + ".pdf", Map.of()));
            }
        };
    }

    @Test
    @DisplayName("retrieval is skipped entirely when the caller did not ask for it")
    void skipsWhenDisabled() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        DefaultContextBuilder builder = new DefaultContextBuilder(
                List.of(retrieverOf("vector", "a")), fusion, estimator, properties);

        StepVerifier.create(builder.build(context))
                .expectNext(RetrievedContext.EMPTY)
                .verifyComplete();
    }

    @Test
    @DisplayName("asking for retrieval with nothing configured degrades rather than failing")
    void degradesWhenNoRetrieverConfigured() {
        DefaultContextBuilder builder =
                new DefaultContextBuilder(List.of(), fusion, estimator, properties);
        ExecutionContext context = ragContext();

        StepVerifier.create(builder.build(context))
                .assertNext(result -> assertThat(result.isEmpty()).isTrue())
                .verifyComplete();
        assertThat(context.metadata()).containsEntry("retrieval", "unavailable");
    }

    @Test
    @DisplayName("two retrievers make retrieval hybrid, and the strategy name says so")
    void fusesMultipleRetrievers() {
        DefaultContextBuilder builder = new DefaultContextBuilder(
                List.of(retrieverOf("vector", "a", "b"), retrieverOf("graph", "b", "c")),
                fusion, estimator, properties);

        StepVerifier.create(builder.build(ragContext()))
                .assertNext(result -> {
                    assertThat(result.strategy()).contains("hybrid");
                    // b appears in both lists, so fusion should rank it first.
                    assertThat(result.documents().get(0).id()).isEqualTo("b");
                    assertThat(result.documents()).extracting(
                            RetrievedContext.RetrievedDocument::id).containsExactlyInAnyOrder("a", "b", "c");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("documents are dropped in relevance order once the context window is full")
    void trimsToContextWindow() {
        // A window barely larger than the reserved output allowance, so almost
        // nothing fits.
        ModelProfile tiny = new ModelProfile("tiny", 100, 400, null, null, true, true, Set.of());
        RuntimePolicies policies = new RuntimePolicies(tiny,
                RuntimeFixtures.policies().routing(), RuntimeFixtures.policies().budget(),
                RuntimeFixtures.policies().guardrail(), RuntimeFixtures.policies().evaluation(),
                RuntimeFixtures.policies().approval(), RuntimeFixtures.policies().cache(), "v");

        Retriever verbose = new Retriever() {
            @Override
            public String strategy() {
                return "vector";
            }

            @Override
            public Flux<RetrievedContext.RetrievedDocument> retrieve(ExecutionContext context, int topK) {
                return Flux.range(1, 10).map(index -> new RetrievedContext.RetrievedDocument(
                        "doc-" + index, "v1", "x".repeat(600), 1.0d / index, "doc.pdf", Map.of()));
            }
        };

        DefaultContextBuilder builder =
                new DefaultContextBuilder(List.of(verbose), fusion, estimator, properties);
        ExecutionContext context = ragContext(policies);

        StepVerifier.create(builder.build(context))
                .assertNext(result -> {
                    assertThat(result.truncated()).isTrue();
                    assertThat(result.documents()).hasSizeLessThan(10);
                })
                .verifyComplete();
        assertThat(context.metadata()).containsKey("retrieval.truncated");
    }

    @Test
    @DisplayName("topK is capped, so an unbounded request cannot exhaust the retrieval store")
    void capsTopK() {
        AtomicInteger requestedTopK = new AtomicInteger();
        Retriever recording = new Retriever() {
            @Override
            public String strategy() {
                return "vector";
            }

            @Override
            public Flux<RetrievedContext.RetrievedDocument> retrieve(ExecutionContext context, int topK) {
                requestedTopK.set(topK);
                return Flux.empty();
            }
        };

        ChatInvocation greedy = ChatInvocation.builder().promptId("policy-qa")
                .retrieval(new ChatInvocation.RetrievalOptions(true, null, 10_000)).build();
        ExecutionContext context =
                new ExecutionContext(RuntimeFixtures.caller(), greedy, false);
        context.prompt(RuntimeFixtures.prompt());
        context.policies(RuntimeFixtures.policies());

        new DefaultContextBuilder(List.of(recording), fusion, estimator, properties)
                .build(context).block();

        assertThat(requestedTopK.get()).isEqualTo(properties.getMaximumTopK());
    }

    @Test
    @DisplayName("by default a failing retriever degrades the answer instead of losing it")
    void degradesOnRetrieverFailure() {
        Retriever broken = new Retriever() {
            @Override
            public String strategy() {
                return "vector";
            }

            @Override
            public Flux<RetrievedContext.RetrievedDocument> retrieve(ExecutionContext context, int topK) {
                return Flux.error(new IllegalStateException("corpus unavailable"));
            }
        };

        ExecutionContext context = ragContext();
        StepVerifier.create(new DefaultContextBuilder(List.of(broken, retrieverOf("graph", "a")),
                        fusion, estimator, properties).build(context))
                .assertNext(result -> assertThat(result.documents()).hasSize(1))
                .verifyComplete();

        assertThat(context.metadata()).containsEntry("retrieval.degraded", "vector");
    }

    @Test
    @DisplayName("a citation-required use case can configure retrieval failures as fatal")
    void failsWhenConfiguredTo() {
        RuntimeRetrievalProperties strict = new RuntimeRetrievalProperties();
        strict.setFailOnError(true);

        Retriever broken = new Retriever() {
            @Override
            public String strategy() {
                return "vector";
            }

            @Override
            public Flux<RetrievedContext.RetrievedDocument> retrieve(ExecutionContext context, int topK) {
                return Flux.error(new IllegalStateException("corpus unavailable"));
            }
        };

        StepVerifier.create(new DefaultContextBuilder(List.of(broken), fusion, estimator, strict)
                        .build(ragContext()))
                .verifyError(RetrievalException.class);
    }
}
