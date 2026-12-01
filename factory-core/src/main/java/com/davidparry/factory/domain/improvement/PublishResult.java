package com.davidparry.factory.domain.improvement;

/**
 * What happened when a judgment was offered to GitHub. {@code url} is set when a pull request was
 * opened or an open one was linked. {@code note} is set when it was not, and says why.
 */
public record PublishResult(String url, String note) {

    public PublishResult {
        url = blank(url);
        note = blank(note);
        if (url == null && note == null) {
            throw new IllegalArgumentException("A publish result needs a pull request url or a note");
        }
    }

    /** A pull request was opened or already existed. */
    public static PublishResult opened(String url) {
        return new PublishResult(url, null);
    }

    /** No pull request was opened. {@code note} is shown with the judgment. */
    public static PublishResult skipped(String note) {
        return new PublishResult(null, note);
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
