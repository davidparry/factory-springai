package com.davidparry.factory.domain.run;

/**
 * Hears each decision the prompt screen makes. The screen itself does not store it.
 */
@FunctionalInterface
public interface ScreenListener {

    /** The screen decided {@code decision}. */
    void heard(ScreenDecision decision);

    /** A listener that keeps nothing. */
    static ScreenListener none() {
        return decision -> {
        };
    }
}
