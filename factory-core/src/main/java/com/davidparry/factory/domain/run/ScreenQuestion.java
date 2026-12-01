package com.davidparry.factory.domain.run;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One closed question a {@link ScreenModel} answers about a text: the question, the labels it may
 * answer with, in order, and what some or all of them mean.
 */
public record ScreenQuestion(String question, List<String> labels, Map<String, String> criteria) {

    public ScreenQuestion {
        Objects.requireNonNull(question, "question");
        if (question.isBlank()) {
            throw new IllegalArgumentException("A screen question needs its question");
        }
        labels = List.copyOf(labels);
        if (labels.size() < 2 || new HashSet<>(labels).size() != labels.size()) {
            throw new IllegalArgumentException("A screen question needs two or more distinct labels, not " + labels);
        }
        criteria = Map.copyOf(criteria);
        if (!labels.containsAll(criteria.keySet())) {
            throw new IllegalArgumentException("Criteria " + criteria.keySet() + " name labels outside " + labels);
        }
    }

    /** A question answered yes or no, with nothing more said about either. */
    public static ScreenQuestion yesOrNo(String question) {
        return new ScreenQuestion(question, List.of(ScreenModel.YES, ScreenModel.NO), Map.of());
    }
}
