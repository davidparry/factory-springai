package com.davidparry.factory.domain.assurance;

import java.util.List;

/**
 * What a pack declares about how its output is judged.
 *
 * @param by the agent that judges it: the shared judge, or the reviewer that reads it later
 * @param threshold the mean score acceptance needs
 * @param criteria what the judge scores
 */
public record Rubric(String by, int threshold, List<String> criteria) {

    /** A pack that declares nothing. */
    public static final Rubric NONE = new Rubric("", Assessment.DEFAULT_THRESHOLD, List.of());

    public Rubric {
        by = Texts.of(by);
        threshold = Math.clamp(threshold, 1, 100);
        criteria = Texts.of(criteria);
    }
}
