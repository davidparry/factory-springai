package com.davidparry.factory.domain.testing;

import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * Structured output of the {@code tests.setup} agent: for each unit with a gap, the recipe that closes
 * it, as {@code project_inspect} offered, with the options the recipe takes. The factory applies each
 * choice through the spec server's {@code test_setup_apply}, inspects the unit again and rebuilds it.
 * A unit that already runs JUnit and Cucumber needs no choice; when none has a gap, the factory records
 * an empty plan without calling a model.
 */
public record TestSetupPlan(List<Choice> choices) {

    public TestSetupPlan {
        choices = choices == null ? List.of() : List.copyOf(choices);
    }

    /** Nothing to set up. */
    public static TestSetupPlan none() {
        return new TestSetupPlan(List.of());
    }

    /**
     * One recipe for one unit. The repository is the checkout's name, and may be left blank when the
     * run has one checkout. {@code spring} wires Cucumber's Spring support, and defaults to whether the
     * unit is a Spring Boot application; {@code glue} is the package its step definitions go in, and
     * defaults to the base package's {@code cucumber} package. Both are left out to take the default.
     */
    public record Choice(String repository, String unit, String recipe, @Nullable Boolean spring,
            @Nullable String glue, String reason) {

        public Choice {
            repository = repository == null ? "" : repository.strip();
            unit = unit == null ? "" : unit.strip();
            recipe = recipe == null ? "" : recipe.strip();
            glue = glue == null || glue.isBlank() ? null : glue.strip();
            reason = reason == null ? "" : reason;
        }
    }
}
