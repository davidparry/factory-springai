package com.davidparry.factory.specmcp.catalog;

/**
 * The acceptance a derived requirement carries: who gave it, and the fingerprint of the wording they
 * accepted. A wording that changes in meaning no longer matches it.
 */
public record Acceptance(By by, String wording) {

    /** Who accepted a proposal. */
    public enum By implements Wire {

        /** The rules passed it and no one was asked. */
        AUTOMATIC,

        /** A person approved it. */
        USER;

        /**
         * The two words the tools take, and nothing else, so a typo is never read as either party's
         * decision. {@code text} is trimmed first.
         */
        public static By parse(String text) {
            String word = Words.trim(text);
            return switch (word) {
                case "user" -> USER;
                case "automatic" -> AUTOMATIC;
                default -> throw new SpecException("by must be \"user\" or \"automatic\", not " + Words.debug(word) + ".");
            };
        }
    }
}
