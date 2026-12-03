package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * What a person decided on a request, added to the run's blackboard by their answer, so the admin
 * API shows {@code Producer.human()} as who put it there. Nothing here names the person.
 *
 * @param request the request's id
 * @param step the step the request was on
 * @param outcome {@code approve}, {@code proceed}, {@code needs-info} or {@code reject}
 * @param note the text fields of the answer, which the step's rerun reads as its retry note and the
 *        prompt screen checks; empty when the answer has none
 * @param answer the validated answer as JSON
 * @param idempotencyKey the key the answer was sent with
 * @param fingerprint the SHA-256 of the answer body, so a retry with the same key can be told apart
 *        from a different answer
 */
public record HumanDecision(String request, String step, String outcome, String note, String answer,
        long decidedAtMillis, String idempotencyKey, String fingerprint) {

    public HumanDecision {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(outcome, "outcome");
        note = note == null ? "" : note;
        answer = answer == null ? "{}" : answer;
        idempotencyKey = idempotencyKey == null ? "" : idempotencyKey;
        fingerprint = fingerprint == null ? "" : fingerprint;
        if (decidedAtMillis < 0) {
            throw new IllegalArgumentException("A decision needs a time");
        }
    }

    /** Leaves the note and answer out: they are a person's free text. */
    @Override
    public String toString() {
        return "HumanDecision[request=%s, step=%s, outcome=%s]".formatted(this.request, this.step, this.outcome);
    }
}
