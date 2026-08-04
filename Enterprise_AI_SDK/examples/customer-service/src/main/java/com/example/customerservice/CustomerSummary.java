package com.example.customerservice;

import java.util.List;

/**
 * Structured result the model is constrained to produce.
 *
 * <p>Declaring the shape as a record is the whole contract: the SDK derives a
 * JSON schema from it, the platform enforces that schema during generation, and
 * the response arrives as a typed object. No prompt engineering about "reply
 * only with JSON", and no defensive parsing in the controller.
 *
 * @param sentiment    overall customer sentiment
 * @param summary      short natural-language summary of the account's state
 * @param riskScore    churn risk between 0 and 1
 * @param actionItems  concrete follow-ups for the account team
 */
public record CustomerSummary(
        Sentiment sentiment,
        String summary,
        double riskScore,
        List<String> actionItems) {

    /** Coarse sentiment classification. */
    public enum Sentiment {
        POSITIVE,
        NEUTRAL,
        NEGATIVE
    }
}
