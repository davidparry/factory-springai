package com.davidparry.factory.domain.testing;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;

/**
 * Checks the setup plan against the newest project facts: every choice names a testable unit and a
 * recipe {@code project_inspect} offered it, chosen once; a glue package is a Java package under the
 * unit's base package; and every testable unit with a gap gets a recipe. A plan that breaks a rule
 * fails the attempt as {@code schema-invalid}.
 */
public final class TestSetupGuard implements OutputGuard<TestSetupPlan> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("test-setup-guard");

    static final Pattern PACKAGE = Pattern.compile("[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)*");

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public TestSetupPlan verify(TestSetupPlan output) {
        Objects.requireNonNull(output, "plan");
        Set<String> seen = new HashSet<>();
        for (TestSetupPlan.Choice choice : output.choices()) {
            if (choice.unit().isEmpty() || choice.recipe().isEmpty()) {
                throw rejected("every choice names a unit and a recipe");
            }
            if (choice.glue() != null && !PACKAGE.matcher(choice.glue()).matches()) {
                throw rejected("the glue \"" + choice.glue() + "\" of unit " + choice.unit()
                        + " is not a Java package name");
            }
            if (!seen.add(choice.repository() + " " + choice.unit() + " " + choice.recipe())) {
                throw rejected("unit " + choice.unit() + " is given " + choice.recipe() + " twice");
            }
        }
        return output;
    }

    @Override
    public TestSetupPlan verify(TestSetupPlan output, BoardView board) {
        TestSetupPlan checked = verify(output);
        Objects.requireNonNull(board, "board");
        ProjectFacts facts = ProjectFacts.newest(board);
        Set<String> chosen = new HashSet<>();
        for (TestSetupPlan.Choice choice : checked.choices()) {
            ProjectFacts.Target target = TestTargets.testable(facts, choice.repository(), choice.unit())
                .orElseThrow(() -> rejected("unit " + choice.unit() + " is not one the factory sets up tests for; "
                        + "choose from " + named(facts.testable())));
            ProjectFacts.Unit unit = target.unit();
            if (!unit.recipes().contains(choice.recipe())) {
                throw rejected("unit " + unit.id() + " is not offered " + choice.recipe() + "; "
                        + (unit.recipes().isEmpty() ? "it has no gap" : "choose from " + String.join(", ", unit.recipes())));
            }
            String base = unit.basePackage();
            String glue = choice.glue();
            if (glue != null && !base.isEmpty() && !glue.equals(base) && !glue.startsWith(base + ".")) {
                throw rejected("the glue package " + glue + " is not under the base package " + base + " of unit "
                        + unit.id());
            }
            chosen.add(target.repository() + " " + unit.id());
        }
        for (ProjectFacts.Target gap : facts.gaps()) {
            if (!chosen.contains(gap.repository() + " " + gap.unit().id())) {
                throw rejected("unit " + gap.unit().id() + " has the gaps " + String.join(", ", gap.unit().gaps())
                        + " and no recipe; choose from " + String.join(", ", gap.unit().recipes()));
            }
        }
        return checked;
    }

    private static String named(List<ProjectFacts.Target> targets) {
        return targets.isEmpty() ? "none" : String.join(", ", targets.stream()
            .map(target -> target.repository() + " " + target.unit().id()).toList());
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
