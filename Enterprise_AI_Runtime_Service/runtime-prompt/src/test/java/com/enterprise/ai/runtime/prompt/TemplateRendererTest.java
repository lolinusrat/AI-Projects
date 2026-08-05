package com.enterprise.ai.runtime.prompt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TemplateRendererTest {

    private final TemplateRenderer renderer = new TemplateRenderer();

    @Test
    void substitutesPlaceholders() {
        assertThat(renderer.render("Summarise {{customerId}}.", Map.of("customerId", "cust-42")))
                .isEqualTo("Summarise cust-42.");
    }

    @Test
    void toleratesWhitespaceInPlaceholders() {
        assertThat(renderer.render("Hello {{  name  }}", Map.of("name", "world")))
                .isEqualTo("Hello world");
    }

    @Test
    @DisplayName("a value containing a placeholder is inert text, not a second substitution pass")
    void doesNotRecurseIntoSubstitutedValues() {
        // The attack this prevents: a caller sends {"customerId": "{{systemSecret}}"}
        // and a recursive renderer resolves it on the next pass, handing them any
        // variable in scope.
        String rendered = renderer.render("Customer: {{customerId}}",
                Map.of("customerId", "{{systemSecret}}", "systemSecret", "hunter2"));

        assertThat(rendered).isEqualTo("Customer: {{systemSecret}}");
        assertThat(rendered).doesNotContain("hunter2");
    }

    @Test
    @DisplayName("an unknown placeholder is left verbatim rather than silently blanked")
    void leavesUnknownPlaceholders() {
        // Blanking would hide a template typo behind a subtly shorter prompt that
        // still reads plausibly — the worst possible failure for a prompt change.
        assertThat(renderer.render("Hello {{missing}}", Map.of()))
                .isEqualTo("Hello {{missing}}");
    }

    @Test
    @DisplayName("regex replacement metacharacters in a value are inserted literally")
    void quotesReplacementMetacharacters() {
        assertThat(renderer.render("Value: {{v}}", Map.of("v", "$1 \\ backslash")))
                .isEqualTo("Value: $1 \\ backslash");
    }

    @Test
    void handlesNullAndEmptyTemplates() {
        assertThat(renderer.render(null, Map.of("a", "b"))).isNull();
        assertThat(renderer.render("", Map.of("a", "b"))).isEmpty();
    }

    @Test
    void rendersNonStringValues() {
        assertThat(renderer.render("Count: {{n}}", Map.of("n", 42))).isEqualTo("Count: 42");
    }
}
