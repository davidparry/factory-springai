package com.davidparry.factory.domain.improvement;

/**
 * What a judgment asks for next: a pack change, a code change, a configuration change, instructions
 * a person follows, or no change. A pack, code, or configuration change is opened as a pull request
 * only after review accepts it, publishing is on, and every path is allowed.
 */
public enum ChangeKind {

    CODE, CONFIGURATION, PACK, INSTRUCTION, NONE;

    /** The name the model is asked to reply with. */
    public String code() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** A pack, code, or configuration change can be opened as a pull request. */
    public boolean publishable() {
        return this == PACK || this == CODE || this == CONFIGURATION;
    }

    /**
     * {@code pack}, {@code code}, {@code configuration}, {@code instruction} or {@code none}.
     * Anything else is refused.
     */
    public static ChangeKind parse(String code) {
        if (code == null) {
            throw new IllegalArgumentException("A change kind is required");
        }
        return switch (code.strip().toLowerCase(java.util.Locale.ROOT)) {
            case "code" -> CODE;
            case "configuration" -> CONFIGURATION;
            case "pack" -> PACK;
            case "instruction" -> INSTRUCTION;
            case "none" -> NONE;
            default -> throw new IllegalArgumentException("Unknown change kind '" + code + "'");
        };
    }
}
