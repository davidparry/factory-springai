package com.davidparry.factory.domain.testing;

import java.util.List;

/**
 * Structured output of the {@code tests.scenarios} agent: the feature files to write, each in a unit's
 * features directory, and in each the scenarios that cover the acceptance criteria of the requirements
 * this run wrote. Every scenario names its requirement and the criterion it covers by number, from 1,
 * and the factory tags it with the requirement's id. The factory writes them through the spec server's
 * {@code feature_create} and {@code scenario_add}, then validates the catalog.
 */
public record ScenarioDraft(List<Feature> features) {

    public ScenarioDraft {
        features = features == null ? List.of() : List.copyOf(features);
    }

    /** Every scenario of the draft, with the feature it is in. */
    public List<Placed> scenarios() {
        return this.features.stream()
            .flatMap(feature -> feature.scenarios().stream().map(scenario -> new Placed(feature, scenario)))
            .toList();
    }

    /** A feature file: the checkout, the unit, its path from the checkout's root, and its name. */
    public record Feature(String repository, String unit, String path, String name, List<Scenario> scenarios) {

        public Feature {
            repository = repository == null ? "" : repository.strip();
            unit = unit == null ? "" : unit.strip();
            path = path == null ? "" : path.strip();
            name = name == null ? "" : name.strip();
            scenarios = scenarios == null ? List.of() : List.copyOf(scenarios);
        }
    }

    /** One scenario: the requirement and the number of the criterion it covers, its name, and its Gherkin steps. */
    public record Scenario(String requirementId, int criterion, String name, List<String> steps) {

        public Scenario {
            requirementId = requirementId == null ? "" : requirementId.strip();
            name = name == null ? "" : name.strip();
            steps = steps == null ? List.of() : steps.stream().map(step -> step == null ? "" : step.strip()).toList();
        }
    }

    /** A scenario and the feature it is in. */
    public record Placed(Feature feature, Scenario scenario) {
    }
}
