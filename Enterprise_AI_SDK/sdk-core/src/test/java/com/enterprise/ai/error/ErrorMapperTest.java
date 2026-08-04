package com.enterprise.ai.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.api.exception.ApprovalRequiredException;
import com.enterprise.ai.api.exception.BudgetExceededException;
import com.enterprise.ai.api.exception.EnterpriseAIException;
import com.enterprise.ai.api.exception.GuardrailViolationException;
import com.enterprise.ai.api.exception.ProviderException;
import com.enterprise.ai.api.exception.RateLimitExceededException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ErrorMapperTest {

    private final ErrorMapper mapper = new ErrorMapper(new ObjectMapper());

    @Test
    @DisplayName("maps a budget rejection to a typed exception carrying the numbers")
    void mapsBudgetExceeded() {
        String body = """
                {"error":{"type":"budget_exceeded","message":"monthly cap reached",
                "details":{"scope":"tenant:acme:2026-08","spent":"412.50","limit":"400.00"}}}""";

        EnterpriseAIException mapped = mapper.map(402, body);

        assertThat(mapped).isInstanceOf(BudgetExceededException.class);
        BudgetExceededException budget = (BudgetExceededException) mapped;
        assertThat(budget.scope()).isEqualTo("tenant:acme:2026-08");
        assertThat(budget.spent()).isEqualByComparingTo(new BigDecimal("412.50"));
        assertThat(budget.limit()).isEqualByComparingTo(new BigDecimal("400.00"));
    }

    @Test
    @DisplayName("maps a guardrail block and keeps every reason")
    void mapsGuardrailViolation() {
        String body = """
                {"error":{"type":"guardrail_violation","message":"blocked",
                "details":{"guardrail":"pii-redaction","reasons":["credit card detected","tax id detected"]}}}""";

        EnterpriseAIException mapped = mapper.map(422, body);

        assertThat(mapped).isInstanceOf(GuardrailViolationException.class);
        GuardrailViolationException guardrail = (GuardrailViolationException) mapped;
        assertThat(guardrail.guardrailId()).isEqualTo("pii-redaction");
        assertThat(guardrail.reasons()).containsExactly("credit card detected", "tax id detected");
    }

    @Test
    @DisplayName("distinguishes a pending approval from a rejected one")
    void mapsApprovalStates() {
        String pendingBody = """
                {"error":{"type":"approval_required","message":"awaiting review",
                "details":{"approvalId":"apr-1"}}}""";
        String rejectedBody = """
                {"error":{"type":"approval_rejected","message":"declined by reviewer",
                "details":{"approvalId":"apr-2"}}}""";

        ApprovalRequiredException pending = (ApprovalRequiredException) mapper.map(202, pendingBody);
        ApprovalRequiredException rejected = (ApprovalRequiredException) mapper.map(403, rejectedBody);

        assertThat(pending.rejected()).isFalse();
        assertThat(pending.approvalId()).isEqualTo("apr-1");
        assertThat(rejected.rejected()).isTrue();
        assertThat(rejected.approvalId()).isEqualTo("apr-2");
    }

    @Test
    @DisplayName("carries the provider's own retryable verdict through")
    void mapsProviderError() {
        String body = """
                {"error":{"type":"provider_error","message":"upstream overloaded",
                "details":{"provider":"anthropic","providerStatus":529,"retryable":true}}}""";

        ProviderException provider = (ProviderException) mapper.map(502, body);

        assertThat(provider.providerId()).isEqualTo("anthropic");
        assertThat(provider.statusCode()).isEqualTo(529);
        assertThat(provider.retryable()).isTrue();
    }

    @Test
    @DisplayName("falls back to the status code when the body is not JSON")
    void handlesNonJsonBody() {
        EnterpriseAIException mapped = mapper.map(504, "<html>gateway timeout</html>");

        assertThat(mapped).isInstanceOf(ErrorMapper.RuntimeServiceException.class);
        ErrorMapper.RuntimeServiceException runtime = (ErrorMapper.RuntimeServiceException) mapped;
        assertThat(runtime.status()).isEqualTo(504);
        assertThat(runtime.retryable()).isTrue();
    }

    @Test
    @DisplayName("policy failures are never retried; transport failures are")
    void classifiesRetryability() {
        // Retrying a refused budget or a blocked guardrail cannot succeed — it only
        // multiplies load during the incident that caused the refusal.
        assertThat(ErrorMapper.isRetryable(
                new BudgetExceededException("t", BigDecimal.ONE, BigDecimal.ONE))).isFalse();
        assertThat(ErrorMapper.isRetryable(
                new GuardrailViolationException("g", java.util.List.of("r")))).isFalse();
        assertThat(ErrorMapper.isRetryable(
                new ApprovalRequiredException("a", false, "pending"))).isFalse();
        assertThat(ErrorMapper.isRetryable(
                new RateLimitExceededException("t", java.time.Duration.ofSeconds(1)))).isFalse();

        assertThat(ErrorMapper.isRetryable(
                new ProviderException("openai", 503, true, "overloaded"))).isTrue();
        assertThat(ErrorMapper.isRetryable(
                new ErrorMapper.RuntimeServiceException(503, true, "unreachable"))).isTrue();
        assertThat(ErrorMapper.isRetryable(new java.io.IOException("connection reset"))).isTrue();
    }

    @Test
    @DisplayName("a 429 with no body still becomes a rate limit error")
    void mapsBareRateLimit() {
        assertThatThrownBy(() -> {
            throw mapper.map(429, null);
        }).isInstanceOf(RateLimitExceededException.class);
    }
}
