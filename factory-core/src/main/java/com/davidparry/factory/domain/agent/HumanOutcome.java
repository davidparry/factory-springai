package com.davidparry.factory.domain.agent;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * What a person decided on a request: let the output stand, run the step again with fresh counts,
 * run it again with their note, or end the run.
 */
public enum HumanOutcome {

    /** The output stands and the run moves on. Review requests only. */
    APPROVE,

    /** The failed step runs again with fresh counts. Failure requests only. */
    PROCEED,

    /** The step runs again with the person's text as its retry note. */
    NEEDS_INFO,

    /** The run ends failed with {@code rejected-by-person}. */
    REJECT;

    /** The code a pack, the page and the board use, such as {@code needs-info}. */
    public String code() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Whether this outcome runs the step again. */
    public boolean reruns() {
        return this == PROCEED || this == NEEDS_INFO;
    }

    /** The outcome {@code code} spells, in any case; empty when it spells none. */
    public static Optional<HumanOutcome> of(String code) {
        if (code == null) {
            return Optional.empty();
        }
        String wanted = code.strip().toLowerCase(Locale.ROOT).replace('_', '-');
        return Arrays.stream(values()).filter(outcome -> outcome.code().equals(wanted)).findFirst();
    }
}
