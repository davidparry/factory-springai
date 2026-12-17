package com.davidparry.factory.domain.agent;

import java.util.regex.Pattern;

/**
 * Names a check code enforces on an agent's step, such as {@code readiness-guard}. A pack's
 * {@code required-checks} and a profile rule name checks by id, so a rule is bound to the code that
 * enforces it instead of being restated as prompt text.
 */
public record CheckId(String value) {

    private static final Pattern ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    public CheckId {
        if (value == null || !ID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "A check id is lowercase words joined by dashes, such as readiness-guard, not '" + value + "'");
        }
    }

    @Override
    public String toString() {
        return this.value;
    }
}
