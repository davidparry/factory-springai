package com.davidparry.factory.adapter.human;

/**
 * One way an answer breaks its request's schema.
 *
 * @param pointer where, as a JSON Pointer; empty for the whole answer
 * @param keyword the schema keyword it breaks, such as {@code required}
 */
public record AnswerProblem(String pointer, String keyword, String message) {
}
