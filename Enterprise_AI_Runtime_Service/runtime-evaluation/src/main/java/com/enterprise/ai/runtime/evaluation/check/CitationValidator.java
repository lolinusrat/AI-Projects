package com.enterprise.ai.runtime.evaluation.check;

import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks that every source the model cited was actually retrieved.
 *
 * <p>The most valuable inline check there is, and the cheapest. A model
 * inventing a plausible-looking citation is the single most damaging RAG failure
 * — it is confident, it is specific, and it is exactly what a reader will trust
 * — and catching it needs no second model call. The set of documents that went
 * into the prompt is already known, so a cited source either appears in it or
 * does not.
 *
 * <p>This complements groundedness rather than duplicating it. Groundedness asks
 * whether a claim is <em>supported</em> by the context, which requires
 * understanding. This asks whether the cited document <em>exists</em>, which is
 * set membership.
 */
public class CitationValidator {

    /** Matches the {@code [source: label]} form the composer renders context with. */
    private static final Pattern CITATION = Pattern.compile("\\[source:\\s*([^\\]]+)]");

    /**
     * Finds citations that do not correspond to any retrieved document.
     *
     * @param output    generated text
     * @param retrieved the documents that were placed in the prompt
     * @return the fabricated citations, in the order they appeared
     */
    public List<String> findUnsupported(String output, RetrievedContext retrieved) {
        if (output == null || output.isBlank() || retrieved == null || retrieved.isEmpty()) {
            return List.of();
        }

        Set<String> available = new LinkedHashSet<>();
        for (RetrievedContext.RetrievedDocument document : retrieved.documents()) {
            available.add(normalise(document.id()));
            if (document.source() != null) {
                available.add(normalise(document.source()));
            }
        }

        Set<String> unsupported = new LinkedHashSet<>();
        Matcher matcher = CITATION.matcher(output);
        while (matcher.find()) {
            String cited = matcher.group(1).trim();
            if (!available.contains(normalise(cited))) {
                unsupported.add(cited);
            }
        }
        return List.copyOf(unsupported);
    }

    /**
     * Compares loosely.
     *
     * <p>Models reproduce a label with different capitalisation and spacing far
     * more often than they invent one outright. Matching exactly would report
     * those as fabrications, and a check that cries wolf on formatting is a check
     * that gets switched off.
     */
    private String normalise(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
