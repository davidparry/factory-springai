package com.davidparry.factory.domain.agent;

/** Whether a step's output, as the JSON stored with its attempt, matches an {@code output} rule. */
@FunctionalInterface
public interface OutputCheck {

    boolean matches(String output);
}
