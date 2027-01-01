package com.davidparry.factory.domain.assurance;

import java.util.Arrays;
import java.util.Locale;

/** How much a finding matters, and the points it takes off a security rating. */
public enum Severity {

    CRITICAL(40), HIGH(20), MEDIUM(8), LOW(3), INFO(0);

    private final int weight;

    Severity(int weight) {
        this.weight = weight;
    }

    /** The points one open finding of this severity takes off a rating. */
    public int weight() {
        return this.weight;
    }

    /** The severity {@code text} names in any case; one that names none is medium, so it is never dropped. */
    public static Severity of(String text) {
        String named = Texts.of(text).toUpperCase(Locale.ROOT);
        return Arrays.stream(values()).filter(severity -> severity.name().equals(named)).findFirst().orElse(MEDIUM);
    }

    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }
}
