package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.memory.long-term}: how the propositions a completed run leaves are weighed, when
 * DICE's dream loop consolidates a context, and how much one memory search returns. Where they are
 * kept is {@code factory.memory.long-term.backend}.
 *
 * @param answerImportance the importance of an answer a person gave, in [0, 1]
 * @param decisionImportance the importance of a readiness verdict, in [0, 1]
 * @param decisionDecay how fast a verdict's confidence fades, in [0, 1]
 * @param staleBelow an unpinned proposition whose confidence has faded below this is marked stale
 * @param consolidateAfter active propositions a context gains after a dream-loop cycle before the next one
 * @param searchLimit the most propositions one search with the memory tool returns
 */
@ConfigurationProperties("factory.memory.long-term")
public record LongTermProperties(Double answerImportance, Double decisionImportance, Double decisionDecay,
        Double staleBelow, Integer consolidateAfter, Integer searchLimit) {

    public LongTermProperties {
        answerImportance = unit("answer-importance", answerImportance, 0.8);
        decisionImportance = unit("decision-importance", decisionImportance, 0.5);
        decisionDecay = unit("decision-decay", decisionDecay, 0.05);
        staleBelow = unit("stale-below", staleBelow, 0.2);
        consolidateAfter = positive("consolidate-after", consolidateAfter, 10);
        searchLimit = positive("search-limit", searchLimit, 5);
    }

    private static double unit(String name, Double value, double otherwise) {
        double set = value == null ? otherwise : value;
        if (set < 0 || set > 1) {
            throw new IllegalArgumentException("factory.memory.long-term." + name + " is in [0, 1], not " + set);
        }
        return set;
    }

    private static int positive(String name, Integer value, int otherwise) {
        int set = value == null ? otherwise : value;
        if (set < 1) {
            throw new IllegalArgumentException("factory.memory.long-term." + name + " is at least 1, not " + set);
        }
        return set;
    }
}
