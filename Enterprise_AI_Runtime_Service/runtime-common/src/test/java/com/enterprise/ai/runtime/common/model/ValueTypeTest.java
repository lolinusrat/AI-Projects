package com.enterprise.ai.runtime.common.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.runtime.common.policy.ModelProfile;
import java.math.BigDecimal;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ValueTypeTest {

    @Nested
    class Usage {

        @Test
        @DisplayName("clamps cached tokens rather than failing a request that already succeeded")
        void clampsCachedTokens() {
            TokenUsage usage = new TokenUsage(100, 50, 500);
            assertThat(usage.cachedInputTokens()).isEqualTo(100);
        }

        @Test
        void rejectsNegativeCounts() {
            assertThatThrownBy(() -> new TokenUsage(-1, 0, 0))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void sums() {
            assertThat(new TokenUsage(10, 5, 2).plus(new TokenUsage(1, 1, 1)))
                    .isEqualTo(new TokenUsage(11, 6, 3));
        }
    }

    @Nested
    class Money {

        @Test
        @DisplayName("refuses to add different currencies rather than corrupting a chargeback total")
        void rejectsMixedCurrencies() {
            Cost usd = new Cost(new BigDecimal("1.00"), new BigDecimal("1.00"), "USD");
            Cost eur = new Cost(new BigDecimal("1.00"), new BigDecimal("1.00"), "EUR");

            assertThatThrownBy(() -> usd.plus(eur))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("USD")
                    .hasMessageContaining("EUR");
        }

        @Test
        @DisplayName("zero is currency-agnostic so an empty accumulator adopts the first real cost")
        void zeroAdoptsCurrency() {
            Cost eur = new Cost(new BigDecimal("2.00"), new BigDecimal("3.00"), "EUR");
            assertThat(Cost.ZERO_USD.plus(eur)).isEqualTo(eur);
            assertThat(eur.plus(Cost.ZERO_USD)).isEqualTo(eur);
        }

        @Test
        @DisplayName("keeps full decimal precision, because these figures reach a finance team")
        void keepsPrecision() {
            Cost cost = new Cost(new BigDecimal("0.00000017"), new BigDecimal("0.00000045"), "USD");
            assertThat(cost.totalCost().toPlainString()).isEqualTo("0.00000062");
        }
    }

    @Nested
    class Profile {

        private final ModelProfile profile = new ModelProfile("enterprise-chat", 4096, 200_000,
                0.2d, 1.0d, true, true, Set.of("australia"));

        @Test
        @DisplayName("a caller cannot exceed the profile's output ceiling")
        void clampsOutputTokens() {
            assertThat(profile.effectiveMaxOutputTokens(100_000)).isEqualTo(4096);
            assertThat(profile.effectiveMaxOutputTokens(512)).isEqualTo(512);
            assertThat(profile.effectiveMaxOutputTokens(null)).isEqualTo(4096);
        }

        @Test
        @DisplayName("a caller cannot exceed the profile's temperature ceiling")
        void clampsTemperature() {
            assertThat(profile.effectiveTemperature(1.9d)).isEqualTo(1.0d);
            assertThat(profile.effectiveTemperature(0.5d)).isEqualTo(0.5d);
            assertThat(profile.effectiveTemperature(null)).isEqualTo(0.2d);
        }

        @Test
        @DisplayName("data residency is a property of the profile, not of the caller's request")
        void enforcesRegion() {
            assertThat(profile.permitsRegion("australia")).isTrue();
            assertThat(profile.permitsRegion("us-east")).isFalse();
        }

        @Test
        void treatsEmptyRegionsAsUnrestricted() {
            ModelProfile unrestricted = new ModelProfile("any", 100, 100, null, null,
                    true, true, Set.of());
            assertThat(unrestricted.permitsRegion("anywhere")).isTrue();
        }
    }

    @Nested
    class Prompts {

        @Test
        @DisplayName("inline prompts are stamped so ungoverned traffic stays distinguishable in a report")
        void marksInlinePrompts() {
            var inline = com.enterprise.ai.runtime.common.prompt.PromptDefinition
                    .inline("summarise this", "enterprise-chat");

            assertThat(inline.isInline()).isTrue();
            assertThat(inline.version()).isEqualTo("inline");
        }

        @Test
        @DisplayName("declared defaults satisfy a required variable the caller omitted")
        void countsDefaultsAsSupplied() {
            var definition = new com.enterprise.ai.runtime.common.prompt.PromptDefinition(
                    "p", "v1", "system", "user", Set.of("a", "b"),
                    java.util.Map.of("b", "fallback"), "enterprise-chat", true, null);

            assertThat(definition.missingVariables(java.util.Map.of())).containsExactly("a");
            assertThat(definition.missingVariables(java.util.Map.of("a", 1))).isEmpty();
        }
    }
}
