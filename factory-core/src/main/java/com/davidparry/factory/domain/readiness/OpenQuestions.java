package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * What a run waiting for answers asks: its newest verdict's missing items that no earlier round
 * asked, in the verdict's order, at most a round's limit. The earlier rounds are replayed the same
 * way, so an item a round left out at the limit is asked when a later verdict lists it again, and
 * an item a round asked is never asked again. Two items are the same whatever their case and
 * spacing, and a blank item is no question.
 */
public final class OpenQuestions {

    private OpenQuestions() {
    }

    /**
     * The questions the newest of {@code rounds} asks.
     *
     * @param rounds each round's verdict, in the order the rounds ran
     * @param perRound the most questions one round asks
     */
    public static List<String> of(List<ReadinessVerdict> rounds, int perRound) {
        if (perRound < 1) {
            throw new IllegalArgumentException("A round asks at least one question");
        }
        Set<String> asked = new HashSet<>();
        List<String> newest = List.of();
        for (ReadinessVerdict verdict : rounds) {
            newest = ask(verdict.missing(), asked, perRound);
        }
        return newest;
    }

    private static List<String> ask(List<String> missing, Set<String> asked, int perRound) {
        List<String> questions = new ArrayList<>();
        for (String item : missing) {
            if (questions.size() == perRound) {
                break;
            }
            if (!item.isBlank() && asked.add(key(item))) {
                questions.add(item.strip());
            }
        }
        return List.copyOf(questions);
    }

    private static String key(String item) {
        return item.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
