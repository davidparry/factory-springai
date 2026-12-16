package com.davidparry.factory.domain.design;

import java.util.List;

/**
 * Structured output of the design-technical agent: what the surveyed application is, the changes
 * the task plan calls for on that stack, a Given/When/Then scenario for each change, and the
 * choices the survey does not settle. Each change and scenario cites a requirement id the
 * component draft cites. {@link TechnicalDesignGuard} refuses a design that invents the
 * application's identity, cites an id the draft lacks, leaves a change without its scenario, or
 * leaves open a choice the survey already settled.
 */
@FitsApplication
public record TechnicalDesign(String applicationName, String language, String build, String present,
        List<Change> changes, List<OpenDecision> openDecisions, List<Scenario> scenarios) {

    public TechnicalDesign {
        applicationName = applicationName == null ? "" : applicationName;
        language = language == null ? "" : language;
        build = build == null ? "" : build;
        present = present == null ? "" : present;
        changes = changes == null ? List.of() : List.copyOf(changes);
        openDecisions = openDecisions == null ? List.of() : List.copyOf(openDecisions);
        scenarios = scenarios == null ? List.of() : List.copyOf(scenarios);
    }

    /** One change: its id, the requirement id it cites, the work, and whether the survey lacks it. */
    public record Change(String id, String requirementId, String summary, boolean addition) {

        public Change {
            id = id == null ? "" : id;
            requirementId = requirementId == null ? "" : requirementId;
            summary = summary == null ? "" : summary;
        }
    }

    /**
     * The technical test of one change. {@code given}, {@code when} and {@code then} name the state,
     * the action and the outcome, and {@code requirementId} is the requirement the test answers.
     */
    public record Scenario(String id, String requirementId, String given, String when, String then) {

        public Scenario {
            id = id == null ? "" : id;
            requirementId = requirementId == null ? "" : requirementId;
            given = given == null ? "" : given;
            when = when == null ? "" : when;
            then = then == null ? "" : then;
        }
    }

    /** A choice the survey does not settle, with the two options it leaves open. */
    public record OpenDecision(String question, List<String> options) {

        public OpenDecision {
            question = question == null ? "" : question;
            options = options == null ? List.of() : List.copyOf(options);
        }
    }
}
