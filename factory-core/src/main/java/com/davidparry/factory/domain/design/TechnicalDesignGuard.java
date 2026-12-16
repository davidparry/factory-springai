package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * What makes a technical design usable: it copies the application survey, every change cites a
 * requirement id the component draft cites and has a Given/When/Then scenario for that id, and an
 * open choice is not one the survey already settled.
 */
public final class TechnicalDesignGuard {

    private TechnicalDesignGuard() {
    }

    /**
     * Why {@code design} does not fit {@code survey} and {@code draft}, or empty when it does. A
     * missing survey or draft is a problem of its own.
     */
    public static Optional<String> problem(TechnicalDesign design, ComponentDraft draft, ApplicationSurvey survey) {
        Objects.requireNonNull(design, "design");
        if (survey == null) {
            return Optional.of("the application survey is missing");
        }
        if (draft == null) {
            return Optional.of("the component draft is missing");
        }
        if (!design.applicationName().equals(survey.name())) {
            return Optional.of("applicationName must be " + survey.name());
        }
        if (!design.language().equals(survey.language())) {
            return Optional.of("language must be " + survey.language());
        }
        if (!design.build().equals(survey.build())) {
            return Optional.of("build must be " + survey.build());
        }
        if (!design.present().equals(survey.present())) {
            return Optional.of("present must be " + survey.present());
        }
        Set<String> cited = draft.cited();
        for (TechnicalDesign.Change change : design.changes()) {
            if (!cited.contains(change.requirementId())) {
                return Optional.of(cites(change.id(), change.requirementId(), cited));
            }
        }
        for (TechnicalDesign.Scenario scenario : design.scenarios()) {
            if (!cited.contains(scenario.requirementId())) {
                return Optional.of(cites(scenario.id(), scenario.requirementId(), cited));
            }
            if (scenario.given().isBlank() || scenario.when().isBlank() || scenario.then().isBlank()) {
                return Optional.of(scenario.id() + " needs a given, a when and a then");
            }
        }
        for (TechnicalDesign.Change change : design.changes()) {
            boolean tested = design.scenarios().stream()
                    .anyMatch(scenario -> scenario.requirementId().equals(change.requirementId()));
            if (!tested) {
                return Optional.of(change.id() + " has no given, when and then citing " + change.requirementId());
            }
        }
        for (TechnicalDesign.OpenDecision decision : design.openDecisions()) {
            if (decision.options().size() != 2) {
                return Optional.of(decision.question() + " needs two options");
            }
            for (String option : decision.options()) {
                if (survey.settled(option)) {
                    return Optional.of(decision.question() + " leaves open " + option
                            + ", which the survey already settled");
                }
            }
        }
        return Optional.empty();
    }

    private static String cites(String id, String requirementId, Set<String> cited) {
        return id + " cites " + requirementId + ", which no component cites; cite one of "
                + String.join(", ", new TreeSet<>(cited));
    }
}
