package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * One entry of the {@code human-decisions} slice, written as {@code Producer.human()}: what a person
 * decided on a request, and who it came through.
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
 * @param by who the decision came through: {@code person:<name>} for an answer the admin page sent
 *        with that person's token, or through a link it showed them; {@code inbox:<name>} for the
 *        link sent to that inbox, which names the inbox and not whoever read it there. Empty for a
 *        link sent to no inbox of its own, and on a decision from before decisions named anyone.
 */
public record HumanDecision(String request, String step, String outcome, String note, String answer,
        long decidedAtMillis, String idempotencyKey, String fingerprint, String by) {

    public HumanDecision {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(outcome, "outcome");
        note = note == null ? "" : note;
        answer = answer == null ? "{}" : answer;
        idempotencyKey = idempotencyKey == null ? "" : idempotencyKey;
        fingerprint = fingerprint == null ? "" : fingerprint;
        by = by == null ? "" : by;
        if (decidedAtMillis < 0) {
            throw new IllegalArgumentException("A decision needs a time");
        }
    }

    /** Leaves the note and answer out: they are a person's free text. */
    @Override
    public String toString() {
        return "HumanDecision[request=%s, step=%s, outcome=%s, by=%s]".formatted(this.request, this.step,
                this.outcome, this.by);
    }
}
