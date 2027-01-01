package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;

/**
 * Checks the scenario draft. Every feature file ends in {@code .feature} and holds at least one
 * scenario, each named once, with a Given, a When and a Then, every step one Gherkin line. Against
 * the board, each feature is in the features directory of a unit the factory tests, each scenario
 * cites a requirement this run wrote and one of its criteria by number, and every criterion of those
 * requirements has a scenario. All missing criteria are reported together so one repair can address
 * them. A draft that breaks a rule fails the attempt as {@code schema-invalid}.
 */
public final class ScenarioGuard implements OutputGuard<ScenarioDraft> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("scenario-guard");

    private static final Pattern STEP = Pattern.compile("(Given|When|Then|And|But) \\S[^\\r\\n]*");

    private final Function<BoardView, List<SpecRequirement>> written;

    /** A guard that reads the requirements this run wrote through {@code written}. */
    public ScenarioGuard(Function<BoardView, List<SpecRequirement>> written) {
        this.written = Objects.requireNonNull(written, "written");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public ScenarioDraft verify(ScenarioDraft output) {
        Objects.requireNonNull(output, "draft");
        if (output.features().isEmpty()) {
            throw rejected("the draft needs a feature file with a scenario");
        }
        for (ScenarioDraft.Feature feature : output.features()) {
            if (!feature.path().endsWith(".feature")) {
                throw rejected("the feature file \"" + feature.path() + "\" does not end in .feature");
            }
            if (feature.name().isEmpty() || feature.scenarios().isEmpty()) {
                throw rejected("the feature file " + feature.path() + " needs a name and a scenario");
            }
            Set<String> names = new HashSet<>();
            for (ScenarioDraft.Scenario scenario : feature.scenarios()) {
                verify(feature, scenario);
                if (!names.add(scenario.name())) {
                    throw rejected("the feature file " + feature.path() + " names two scenarios \"" + scenario.name()
                            + "\"");
                }
            }
        }
        return output;
    }

    private static void verify(ScenarioDraft.Feature feature, ScenarioDraft.Scenario scenario) {
        if (scenario.name().isEmpty() || scenario.name().contains("\n")) {
            throw rejected("a scenario in " + feature.path() + " needs a name on one line");
        }
        if (scenario.requirementId().isEmpty() || scenario.criterion() < 1) {
            throw rejected("the scenario \"" + scenario.name() + "\" needs the requirement it covers and the number, "
                    + "from 1, of the criterion");
        }
        for (String step : scenario.steps()) {
            if (!STEP.matcher(step).matches()) {
                throw rejected("the scenario \"" + scenario.name() + "\" has a step that is not one Gherkin line "
                        + "starting with Given, When, Then, And or But");
            }
        }
        for (String keyword : List.of("Given ", "When ", "Then ")) {
            if (scenario.steps().stream().noneMatch(step -> step.startsWith(keyword))) {
                throw rejected("the scenario \"" + scenario.name() + "\" needs a Given, a When and a Then");
            }
        }
    }

    @Override
    public ScenarioDraft verify(ScenarioDraft output, BoardView board) {
        ScenarioDraft checked = verify(output);
        Objects.requireNonNull(board, "board");
        ProjectFacts facts = ProjectFacts.newest(board);
        List<SpecRequirement> requirements = this.written.apply(board);
        if (requirements.isEmpty()) {
            throw rejected("this run wrote no requirement for the scenarios to cover");
        }
        Set<String> covered = new HashSet<>();
        for (ScenarioDraft.Feature feature : checked.features()) {
            ProjectFacts.Target target = TestTargets.testable(facts, feature.repository(), feature.unit())
                .orElseThrow(() -> rejected("the feature file " + feature.path() + " names unit " + feature.unit()
                        + ", which is not one the factory tests"));
            String features = target.unit().layout().features();
            if (features.isEmpty() || !feature.path().startsWith(features + "/")) {
                throw rejected("the feature file " + feature.path() + " is not under " + features + ", the features "
                        + "directory of unit " + target.unit().id());
            }
            for (ScenarioDraft.Scenario scenario : feature.scenarios()) {
                SpecRequirement requirement = TestTargets.find(requirements, target.repository(),
                        scenario.requirementId())
                    .orElseThrow(() -> rejected("the scenario \"" + scenario.name() + "\" cites "
                            + scenario.requirementId() + ", which this run did not write in " + target.repository()
                            + "; cite one of " + TestTargets.ids(requirements, target.repository())));
                if (scenario.criterion() > requirement.criteria().size()) {
                    throw rejected("the scenario \"" + scenario.name() + "\" cites criterion " + scenario.criterion()
                            + " of " + requirement.id() + ", which has " + requirement.criteria().size());
                }
                covered.add(requirement.repository() + " " + requirement.id() + " " + scenario.criterion());
            }
        }
        List<String> missing = new ArrayList<>();
        for (SpecRequirement requirement : TestTargets.tested(facts, requirements)) {
            for (int criterion = 1; criterion <= requirement.criteria().size(); criterion++) {
                if (!covered.contains(requirement.repository() + " " + requirement.id() + " " + criterion)) {
                    missing.add("criterion " + criterion + " of " + requirement.id() + " has no scenario in "
                            + requirement.repository());
                }
            }
        }
        if (!missing.isEmpty()) {
            throw rejected(String.join("; ", missing));
        }
        return checked;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
