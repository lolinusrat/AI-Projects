package com.enterprise.ai.runtime.cache.response;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.CallerIdentity;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pins exactly which inputs change the cache key.
 *
 * <p>Cache-key bugs never announce themselves. Every one of them returns a
 * plausible answer to a question nobody asked, no health check notices, and the
 * first symptom is a customer seeing another customer's summary. These tests are
 * the only thing standing between that and a refactor.
 */
class ResponseCacheKeyFactoryTest {

    private final ResponseCacheKeyFactory factory = new ResponseCacheKeyFactory();

    private ExecutionContext contextFor(ChatInvocation invocation, String tenant) {
        CallerIdentity caller = new CallerIdentity("trace", "req", RuntimeFixtures.APPLICATION,
                RuntimeFixtures.USE_CASE, RuntimeFixtures.ENVIRONMENT, RuntimeFixtures.REGION,
                "user-1", tenant, "session-1", Map.of());
        ExecutionContext context = new ExecutionContext(caller, invocation, false);
        context.prompt(RuntimeFixtures.prompt());
        context.policies(RuntimeFixtures.policies());
        context.composedPrompt(RuntimeFixtures.composedPrompt());
        return context;
    }

    @Test
    @DisplayName("identical requests share a key")
    void isStable() {
        assertThat(factory.key(contextFor(RuntimeFixtures.invocation(), "acme")))
                .isEqualTo(factory.key(contextFor(RuntimeFixtures.invocation(), "acme")));
    }

    @Test
    @DisplayName("a different tenant gets a different key — this one is a data breach, not a cache miss")
    void isolatesTenants() {
        assertThat(factory.key(contextFor(RuntimeFixtures.invocation(), "acme")))
                .isNotEqualTo(factory.key(contextFor(RuntimeFixtures.invocation(), "globex")));
    }

    @Test
    @DisplayName("different variables get different keys")
    void separatesVariables() {
        ChatInvocation first = ChatInvocation.builder().promptId("customer-summary")
                .variables(Map.of("customerId", "cust-1")).build();
        ChatInvocation second = ChatInvocation.builder().promptId("customer-summary")
                .variables(Map.of("customerId", "cust-2")).build();

        assertThat(factory.key(contextFor(first, "acme")))
                .isNotEqualTo(factory.key(contextFor(second, "acme")));
    }

    @Test
    @DisplayName("variable iteration order does not change the key")
    void canonicalisesVariableOrder() {
        // Without canonicalisation the cache silently never hits: the service is
        // still correct, just quietly slower and more expensive than the dashboard
        // claims it should be.
        Map<String, Object> insertionOrder = new LinkedHashMap<>();
        insertionOrder.put("z", 1);
        insertionOrder.put("a", 2);

        Map<String, Object> sorted = new TreeMap<>(insertionOrder);

        String first = factory.key(contextFor(ChatInvocation.builder()
                .promptId("customer-summary").variables(insertionOrder).build(), "acme"));
        String second = factory.key(contextFor(ChatInvocation.builder()
                .promptId("customer-summary").variables(sorted).build(), "acme"));

        assertThat(first).isEqualTo(second);
    }

    @Test
    @DisplayName("re-indexing the corpus changes the key — the classic RAG cache bug")
    void respondsToRetrievalFingerprint() {
        ExecutionContext before = contextFor(RuntimeFixtures.invocation(), "acme");
        before.retrievedContext(new RetrievedContext(List.of(
                new RetrievedContext.RetrievedDocument("doc-1", "v1", "text", 1.0d, "policy.pdf", Map.of())),
                10, false, "vector"));

        ExecutionContext after = contextFor(RuntimeFixtures.invocation(), "acme");
        after.retrievedContext(new RetrievedContext(List.of(
                new RetrievedContext.RetrievedDocument("doc-1", "v2", "text", 1.0d, "policy.pdf", Map.of())),
                10, false, "vector"));

        assertThat(factory.key(before)).isNotEqualTo(factory.key(after));
    }

    @Test
    @DisplayName("a revised prompt version changes the key")
    void respondsToPromptVersion() {
        ExecutionContext old = contextFor(RuntimeFixtures.invocation(), "acme");

        ExecutionContext revised = contextFor(RuntimeFixtures.invocation(), "acme");
        revised.prompt(new com.enterprise.ai.runtime.common.prompt.PromptDefinition(
                "customer-summary", "v3.2", "system", "user", java.util.Set.of(), Map.of(),
                "enterprise-chat", false, null));

        assertThat(factory.key(old)).isNotEqualTo(factory.key(revised));
    }

    @Test
    @DisplayName("a structured caller must not be served an unstructured cached answer")
    void respondsToResponseSchema() {
        ChatInvocation plain = ChatInvocation.builder().promptId("customer-summary").build();
        ChatInvocation structured = ChatInvocation.builder().promptId("customer-summary")
                .responseSchema("{\"type\":\"object\"}").build();

        assertThat(factory.key(contextFor(plain, "acme")))
                .isNotEqualTo(factory.key(contextFor(structured, "acme")));
    }

    @Test
    @DisplayName("generation parameters change the key")
    void respondsToGenerationParameters() {
        ChatInvocation cold = ChatInvocation.builder().promptId("customer-summary")
                .temperature(0.0d).build();
        ChatInvocation warm = ChatInvocation.builder().promptId("customer-summary")
                .temperature(0.9d).build();

        assertThat(factory.key(contextFor(cold, "acme")))
                .isNotEqualTo(factory.key(contextFor(warm, "acme")));
    }

    @Test
    @DisplayName("components are delimited so different splits cannot collide")
    void delimitsComponents() {
        // Without delimiters, ("ab","c") and ("a","bc") hash identically and two
        // genuinely different requests share one entry.
        ChatInvocation first = ChatInvocation.builder().promptId("customer-summary")
                .variables(Map.of("a", "bc")).build();
        ChatInvocation second = ChatInvocation.builder().promptId("customer-summary")
                .variables(Map.of("ab", "c")).build();

        assertThat(factory.key(contextFor(first, "acme")))
                .isNotEqualTo(factory.key(contextFor(second, "acme")));
    }

    @Test
    @DisplayName("keys are namespaced and hashed, so nothing sensitive reaches the cache server")
    void hashesTheKey() {
        String key = factory.key(contextFor(RuntimeFixtures.invocation(), "acme"));

        assertThat(key).startsWith("eair:v1:");
        assertThat(key).doesNotContain("acme").doesNotContain("cust-42");
        assertThat(key.substring("eair:v1:".length())).hasSize(64).matches("[0-9a-f]+");
    }
}
