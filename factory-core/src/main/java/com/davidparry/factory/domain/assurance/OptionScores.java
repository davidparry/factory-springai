package com.davidparry.factory.domain.assurance;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The architecture reviewer's scores for every proposed alternative, in one reply. */
public record OptionScores(List<OptionScore> scores) {

    public OptionScores {
        scores = Texts.of(scores);
    }

    /**
     * Refuses a reply that left an option unscored. {@code compared} is the text the reviewer read.
     */
    public static void requireEvery(String compared, List<OptionScore> scores) {
        List<String> named = OptionBrief.idsIn(compared);
        if (named.isEmpty()) {
            return;
        }
        Set<String> scored = new LinkedHashSet<>();
        for (OptionScore score : Texts.of(scores)) {
            scored.add(score.option());
        }
        List<String> missing = named.stream().filter(id -> !scored.contains(id)).toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("score every option: " + String.join(", ", missing));
        }
    }
}
