package com.davidparry.factory.domain.run;

/**
 * Where a run's technical design reads the application. A local directory is read in place. A
 * public https URL is cloned without a token. Anything else is not opened. Fixed at the first
 * start, the way the run's contexts are. Blank when the start named none.
 */
public record ApplicationLocator(String value) {

    public ApplicationLocator {
        value = value == null ? "" : value.strip();
    }

    /** A start that named no application. */
    public static ApplicationLocator none() {
        return new ApplicationLocator("");
    }

    /** {@code text} as a locator: a public https URL, or the text itself when it is not a URL. */
    public static ApplicationLocator parse(String text) {
        if (text == null || text.isBlank()) {
            return none();
        }
        String value = text.strip();
        int https = value.indexOf("https://");
        if (https >= 0) {
            String url = value.substring(https).split("\\s")[0];
            return new ApplicationLocator(url);
        }
        return new ApplicationLocator(value);
    }

    public boolean missing() {
        return this.value.isEmpty();
    }

    /** A public https URL with no user or password in it. */
    public boolean publicRemote() {
        if (!this.value.startsWith("https://")) {
            return false;
        }
        String rest = this.value.substring("https://".length());
        return !rest.isEmpty() && !rest.contains("@");
    }

    /** A remote that would need a credential, or a scheme this step does not clone. */
    public boolean restricted() {
        if (this.value.isEmpty() || publicRemote()) {
            return false;
        }
        return this.value.startsWith("ssh://") || this.value.startsWith("git@") || this.value.startsWith("http://")
                || this.value.startsWith("file:") || this.value.contains("@");
    }
}
