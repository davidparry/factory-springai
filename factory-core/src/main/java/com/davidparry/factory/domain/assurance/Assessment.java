package com.davidparry.factory.domain.assurance;

import java.util.List;

/**
 * A judge's scored reading of one output. The judge gives the scores, the confidence, the
 * deficiencies and how to remedy them; the factory sets the threshold and decides acceptance, so no
 * reply can accept itself.
 *
 * @param scores one score per criterion, from 0 to 100
 * @param threshold the mean score acceptance needs; the factory replaces whatever a reply put here
 * @param confidence how sure the judge is, from 0 to 1
 */
public record Assessment(List<Score> scores, int threshold, double confidence, List<String> deficiencies,
        List<String> remediation) {

    /** The threshold a review is held to when its pack names none. */
    public static final int DEFAULT_THRESHOLD = 70;

    /** No single criterion may fall further than this below the threshold. */
    public static final int SPREAD = 20;

    /** Below this confidence an assessment does not accept. */
    public static final double MIN_CONFIDENCE = 0.5;

    public Assessment {
        scores = Texts.of(scores);
        confidence = Math.clamp(confidence, 0.0, 1.0);
        deficiencies = Texts.of(deficiencies);
        remediation = Texts.of(remediation);
    }

    /** The same reading held to {@code required}. */
    public Assessment heldTo(int required) {
        return new Assessment(this.scores, required, this.confidence, this.deficiencies, this.remediation);
    }

    /** The mean of the scores; 0 with none. */
    public int overall() {
        return (int) Math.round(this.scores.stream().mapToInt(Score::score).average().orElse(0));
    }

    /** Whether the scores, each criterion and the confidence all clear their floors. */
    public boolean accepted() {
        return !this.scores.isEmpty() && overall() >= this.threshold && this.confidence >= MIN_CONFIDENCE
                && this.scores.stream().allMatch(score -> score.score() >= this.threshold - SPREAD);
    }

    /** Refuses an approval these scores do not support. */
    public void requireConsistent(boolean approved) {
        if (approved && !accepted()) {
            throw new IllegalArgumentException("the review approves but its assessment " + advice());
        }
    }

    /** What to fix, as one line for the next attempt. */
    public String advice() {
        List<String> said = this.remediation.isEmpty() ? this.deficiencies : this.remediation;
        return "scored " + overall() + " of the " + this.threshold + " needed: " + String.join("; ", said);
    }

    /** One criterion's score and the evidence it rests on. */
    public record Score(String criterion, int score, String evidence) {

        public Score {
            criterion = Texts.of(criterion);
            score = Math.clamp(score, 0, 100);
            evidence = Texts.of(evidence);
        }
    }
}
