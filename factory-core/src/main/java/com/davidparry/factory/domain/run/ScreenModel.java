package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Map;

/**
 * A model that answers closed questions about a text, for the {@link PromptScreen}. It reads the
 * text once for all of the questions and can only answer with the labels each question declares,
 * so nothing it returns needs parsing or repair.
 */
public interface ScreenModel {

    /** The label of a yes-or-no question that means yes. */
    String YES = "yes";

    /** The label of a yes-or-no question that means no. */
    String NO = "no";

    /**
     * Answers every question about {@code text}.
     *
     * @return one answer per question, in the questions' order: each of its labels with its
     *         probability
     */
    List<Map<String, Double>> decide(String text, List<ScreenQuestion> questions);
}
