package com.davidparry.factory.domain.readiness;

/**
 * The text the architecture survey agent reads. The route names this step before the checkout is
 * opened, so the text the model actually sees is built when the step runs, from the area index.
 * Blank text is refused.
 */
public record ArchitectureSurvey(String text) {

    /**
     * The input the route carries. The step replaces it with the checkout's index once the
     * repository is open.
     */
    public static final ArchitectureSurvey WHEN_THE_STEP_RUNS = new ArchitectureSurvey(
            "The checkout index is read when this step runs.");

    public ArchitectureSurvey {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("An architecture survey needs text");
        }
    }
}
