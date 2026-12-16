package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * One entry of the {@code overrides} slice, written as {@code Producer.human()}: a person overruled
 * the screen on the work.
 *
 * @param by who overruled it, as {@code person:<name>}
 * @param texts how many texts the screen refused that it allowed
 */
public record ScreenAllowance(String by, int texts, long allowedAtMillis) {

    public ScreenAllowance {
        Objects.requireNonNull(by, "by");
        if (texts < 0 || allowedAtMillis < 0) {
            throw new IllegalArgumentException("An allowance needs a count and a time");
        }
    }
}
