package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A question about how to build a request, rather than what the product does. The readiness step
 * writes the business requirements and leaves these for a later phase.
 */
final class DesignQuestions {

    private static final Pattern HTTP_STATUS = Pattern.compile("(?i)\\bhttp\\s+\\d{3}\\b");

    private static final List<String> PHRASES = List.of(
            "endpoint", "http method", "http path", "input format", "validation rule", "whitespace", "trimming",
            "case sensitiv", "regex", "replacement semantic", "json field", "status code", "timeout", "retry",
            "rate limit", "sanitiz", "web server", "dependency", "50x");

    private DesignQuestions() {
    }

    /** Whether {@code text} asks for a design choice this phase does not settle. */
    static boolean asks(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("does not belong")) {
            return false;
        }
        if (HTTP_STATUS.matcher(text).find()) {
            return true;
        }
        for (String phrase : PHRASES) {
            if (lower.contains(phrase)) {
                return true;
            }
        }
        return false;
    }
}
