package com.davidparry.factory.domain.assurance;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The alternative code chose. An alternative with a critical security finding, or one either
 * reviewer left unscored, is dropped; the highest sum of the two scores wins, and a tie keeps the
 * earlier one.
 *
 * @param chosen the chosen option's id; empty when none is left
 * @param confirm whether a person confirms the choice
 */
public record Selection(String chosen, List<Ranked> ranked, @JsonProperty("confirm") boolean confirm) {

    public Selection {
        ranked = List.copyOf(ranked);
    }

    public static Selection of(List<String> options, OptionScores architecture, SecurityReview security,
            boolean confirm) {
        List<Ranked> ranked = options.stream().map(option -> {
            Optional<Integer> design = score(architecture.scores(), option);
            Optional<Integer> safe = score(security.options(), option);
            boolean open = design.isPresent() && safe.isPresent()
                    && security.about(option).stream().noneMatch(SecurityFinding::critical);
            return new Ranked(option, design.orElse(0), safe.orElse(0), open);
        }).toList();
        String chosen = ranked.stream().filter(Ranked::eligible)
                .max(Comparator.comparingInt(Ranked::total)).map(Ranked::option).orElse("");
        return new Selection(chosen, ranked, confirm);
    }

    private static Optional<Integer> score(List<OptionScore> scores, String option) {
        return scores.stream().filter(score -> score.option().equals(option)).map(OptionScore::score).findFirst();
    }

    public boolean none() {
        return this.chosen.isEmpty();
    }

    public record Ranked(String option, int architecture, int security, boolean eligible) {

        int total() {
            return this.architecture + this.security;
        }
    }
}
