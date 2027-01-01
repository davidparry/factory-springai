package com.davidparry.factory.domain.assurance;

/** One reviewer's score, from 0 to 100, for one proposed alternative. */
public record OptionScore(String option, int score, String reason) {

    public OptionScore {
        option = Texts.of(option);
        score = Math.clamp(score, 0, 100);
        reason = Texts.of(reason);
    }
}
