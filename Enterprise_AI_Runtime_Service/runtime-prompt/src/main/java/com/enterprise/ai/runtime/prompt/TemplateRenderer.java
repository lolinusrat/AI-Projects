package com.enterprise.ai.runtime.prompt;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Substitutes {@code {{name}}} placeholders in an operator-authored template.
 *
 * <p>Applied only to templates the control plane published — never to user
 * messages. That asymmetry is the point: the template is trusted text with
 * placeholders, and the values filling them are untrusted data.
 *
 * <p><strong>Single pass, deliberately.</strong> Substituted values are never
 * re-scanned for placeholders. A recursive renderer lets a caller send
 * {@code {"customerId": "{{systemSecret}}"}} and have the template engine
 * resolve it on the next pass — a template-injection primitive that reads any
 * variable in scope. One pass makes a value containing {@code {{...}}} inert
 * text, which is what it is.
 */
public final class TemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.-]+)\\s*}}");

    /**
     * Renders a template.
     *
     * @param template the operator-authored text; null yields null
     * @param values   values to substitute, already merged with the prompt's defaults
     * @return the rendered text, with unknown placeholders left untouched
     */
    public String render(String template, Map<String, Object> values) {
        if (template == null || template.isEmpty()) {
            return template;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder rendered = new StringBuilder(template.length());
        while (matcher.find()) {
            Object value = values == null ? null : values.get(matcher.group(1));
            // An unknown placeholder is left verbatim rather than blanked. Required
            // variables were already validated; anything still missing here is
            // optional, and silently deleting it would hide a template typo behind
            // a subtly shorter prompt that still looks plausible.
            String replacement = value == null ? matcher.group(0) : String.valueOf(value);
            // Quoted so a value containing $ or \ is inserted literally rather than
            // being interpreted as a group reference.
            matcher.appendReplacement(rendered, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(rendered);
        return rendered.toString();
    }
}
