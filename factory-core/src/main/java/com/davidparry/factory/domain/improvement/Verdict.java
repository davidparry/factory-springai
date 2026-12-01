package com.davidparry.factory.domain.improvement;

/**
 * How an agent did against the pack that was in force for the pass.
 */
public enum Verdict {

    /** The agent did what its pack required. */
    MET,

    /** The agent did part of what its pack required. */
    PARTIAL,

    /** The agent missed what its pack required. */
    MISSED;

    /** The name the model is asked to reply with. */
    public String code() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** {@code met}, {@code partial} or {@code missed}. Anything else is refused. */
    public static Verdict parse(String code) {
        if (code == null) {
            throw new IllegalArgumentException("A verdict is required");
        }
        return switch (code.strip().toLowerCase(java.util.Locale.ROOT)) {
            case "met" -> MET;
            case "partial" -> PARTIAL;
            case "missed" -> MISSED;
            default -> throw new IllegalArgumentException("Unknown verdict '" + code + "'");
        };
    }
}
