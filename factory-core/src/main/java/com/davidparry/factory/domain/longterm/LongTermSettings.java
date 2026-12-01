package com.davidparry.factory.domain.longterm;

/**
 * How propositions are admitted, weighted, searched, retired and folded together.
 *
 * @param admissionFloor proposals less confident than this are not stored
 * @param staleBelow the sweep marks active, unpinned propositions STALE once their effective
 *        confidence falls below this
 * @param decisionDecay per-day decay of a verdict; at 0.05 its confidence halves in about a week
 * @param answerImportance importance of an answer a person gave
 * @param decisionImportance importance of a verdict
 * @param searchLimit most propositions one memory search returns
 * @param similarQuestion Jaccard of question words at which two qa statements are treated as the
 *        same question even if their subjects differ; 0 disables that comparison
 * @param consolidateAfter active level-0 propositions of one type that become a level-1 summary
 */
public record LongTermSettings(double admissionFloor, double staleBelow, double decisionDecay,
        double answerImportance, double decisionImportance, int searchLimit, double similarQuestion,
        int consolidateAfter) {

    public LongTermSettings {
        requireUnit(admissionFloor, "admission-floor");
        requireUnit(staleBelow, "stale-below");
        requireUnit(answerImportance, "answer-importance");
        requireUnit(decisionImportance, "decision-importance");
        requireUnit(similarQuestion, "similar-question");
        if (!(decisionDecay >= 0)) {
            throw new IllegalArgumentException("decision-decay cannot be negative");
        }
        if (searchLimit < 1) {
            throw new IllegalArgumentException("A memory search returns at least one proposition");
        }
        if (consolidateAfter < 1) {
            throw new IllegalArgumentException("Consolidation needs at least one proposition");
        }
    }

    /** The value of each setting that {@code factory.memory.long-term} leaves out. */
    public static LongTermSettings defaults() {
        return new LongTermSettings(0.3, 0.2, 0.05, 0.8, 0.5, 5, 0.6, 3);
    }

    private static void requireUnit(double value, String name) {
        if (!(value >= 0 && value <= 1)) {
            throw new IllegalArgumentException(name + " lies in [0, 1], not " + value);
        }
    }
}
