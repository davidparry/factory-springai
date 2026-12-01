package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.Optional;

/**
 * Turns whatever an attempt threw into a {@link StepFailure}. Adapters know the provider SDKs'
 * exceptions; the domain only sees the class.
 */
@FunctionalInterface
public interface FailureClassifier {

    /** Classifies what an attempt threw as a transient, conflict, semantic or fatal failure. */
    StepFailure classify(Throwable error);

    /** How long whoever failed the attempt asked callers to wait before trying again; empty when it did not say. */
    default Optional<Duration> retryAfter(Throwable error) {
        return Optional.empty();
    }
}
