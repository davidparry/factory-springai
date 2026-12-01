package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Locale;

/**
 * Which side of a step a rule asks on: a review of a successful try, or a decision on a failure that
 * would otherwise retry or end the run. Each side has its own outcomes.
 */
public enum AskKind {

    /** After a successful try: approve, needs-info or reject. */
    REVIEW(List.of(HumanOutcome.APPROVE, HumanOutcome.NEEDS_INFO, HumanOutcome.REJECT)),

    /** After a failure: proceed, needs-info or reject. */
    FAILURE(List.of(HumanOutcome.PROCEED, HumanOutcome.NEEDS_INFO, HumanOutcome.REJECT));

    private final List<HumanOutcome> outcomes;

    AskKind(List<HumanOutcome> outcomes) {
        this.outcomes = outcomes;
    }

    /** The outcomes a request on this side may offer, which are also its default. */
    public List<HumanOutcome> outcomes() {
        return this.outcomes;
    }

    /** {@code review} or {@code failure}. */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The reason a waiting run records while a request on this side is open. */
    public String waitingReason() {
        return this == REVIEW ? "awaiting-approval" : "awaiting-decision";
    }
}
