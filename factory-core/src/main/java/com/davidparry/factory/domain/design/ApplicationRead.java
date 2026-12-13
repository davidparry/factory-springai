package com.davidparry.factory.domain.design;

/**
 * What a technical-design step learned about the application. {@code survey} is set when a
 * recognized build file was read. {@code waiting} is why the model must not run.
 */
public record ApplicationRead(ApplicationSurvey survey, String waiting) {

    public ApplicationRead {
        waiting = waiting == null ? "" : waiting;
    }

    public boolean ready() {
        return this.survey != null && this.survey.recognized();
    }

    /** A tree that was not read. The model is not called when the pack asks on failure. */
    public static ApplicationRead waiting(String reason) {
        return new ApplicationRead(null, reason);
    }
}
