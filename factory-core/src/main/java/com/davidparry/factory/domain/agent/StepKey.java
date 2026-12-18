package com.davidparry.factory.domain.agent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Names one step of a run, such as {@code readiness#2} for the second readiness round. Attempts are
 * counted per key, and a resumed run skips every key that already succeeded.
 */
public record StepKey(String value) {

    private static final Pattern ROUND = Pattern.compile(".*#(\\d{1,9})");

    public StepKey {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A step needs a key");
        }
        value = value.trim();
        if (value.length() > 120) {
            throw new IllegalArgumentException("A step key is at most 120 characters");
        }
    }

    public static StepKey of(AgentId agent, int round) {
        if (round < 1) {
            throw new IllegalArgumentException("Rounds start at 1, not " + round);
        }
        return new StepKey(agent.value() + "#" + round);
    }

    /** The round the key names, such as 2 for {@code readiness#2}; 1 for a key that names none. */
    public int round() {
        Matcher named = ROUND.matcher(this.value);
        return named.matches() ? Math.max(1, Integer.parseInt(named.group(1))) : 1;
    }

    @Override
    public String toString() {
        return this.value;
    }
}
