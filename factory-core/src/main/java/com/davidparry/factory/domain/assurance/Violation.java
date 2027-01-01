package com.davidparry.factory.domain.assurance;

/**
 * A runtime check that failed.
 *
 * @param kind {@code precondition}, {@code postcondition}, {@code transition}, {@code tool-result} or
 *        {@code side-effect}
 * @param step the step it happened at
 */
public record Violation(String kind, String severity, String step, String detail) {

    public static final String PRECONDITION = "precondition";
    public static final String POSTCONDITION = "postcondition";
    public static final String TRANSITION = "transition";
    public static final String TOOL_RESULT = "tool-result";
    public static final String SIDE_EFFECT = "side-effect";
}
