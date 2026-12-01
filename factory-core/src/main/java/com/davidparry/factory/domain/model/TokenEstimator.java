package com.davidparry.factory.domain.model;

/**
 * Counts tokens close enough to the model's own tokenizer to budget a prompt before it is sent.
 */
@FunctionalInterface
public interface TokenEstimator {

    /** About how many tokens {@code text} takes in a prompt. */
    int estimate(String text);
}
