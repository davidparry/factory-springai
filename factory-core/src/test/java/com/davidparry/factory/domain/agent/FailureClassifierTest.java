package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FailureClassifierTest {

    @Test
    void aClassifierThatDoesNotSayAsksForNoParticularWait() {
        FailureClassifier classifier = error -> new StepFailure.Fatal(ReasonCode.UNEXPECTED, "boom");

        assertThat(classifier.retryAfter(new IllegalStateException("slow down"))).isEmpty();
    }
}
