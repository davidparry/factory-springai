package com.davidparry.factory.domain.testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.domain.testing.TestingFixtures.rejection;
import static com.davidparry.factory.domain.testing.TestingFixtures.unit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class TestSetupGuardTest {

    private final TestSetupGuard guard = new TestSetupGuard();

    private static TestSetupPlan plan(TestSetupPlan.Choice... choices) {
        return new TestSetupPlan(List.of(choices));
    }

    private static TestSetupPlan.Choice choice(String unit, String recipe, String glue) {
        return new TestSetupPlan.Choice("", unit, recipe, null, glue, "the unit has no Cucumber");
    }

    private static BoardView board(ProjectFacts facts) {
        return new TestingFixtures().record(MemoryId.PROJECT, facts).board();
    }

    @Test
    void aPlanThatClosesEveryGapWithAnOfferedRecipePasses() {
        TestSetupPlan plan = plan(choice(".", "maven-cucumber", "com.shop.cucumber"));

        assertThat(this.guard.verify(plan, board(TestingFixtures.shop()))).isEqualTo(plan);
        assertThat(this.guard.checks()).containsExactly(TestSetupGuard.CHECK);
        assertThat(TestSetupGuard.CHECK.value()).isEqualTo("test-setup-guard");
    }

    @Test
    void aGluePackageMayBeTheBasePackageOrUnderItAndAnyPackageWhenThereIsNoBase() {
        ProjectFacts facts = TestingFixtures.facts(unit(".", "com.shop", List.of("bdd-missing"), List.of("maven-cucumber"),
                true), unit("api", "", List.of("bdd-missing"), List.of("maven-cucumber"), true));

        assertThat(this.guard.verify(plan(choice(".", "maven-cucumber", "com.shop"), choice("api", "maven-cucumber",
                "org.other.steps")), board(facts)).choices()).hasSize(2);
        assertThat(this.guard.verify(plan(choice(".", "maven-cucumber", null), choice("api", "maven-cucumber", null)),
                board(facts)).choices()).hasSize(2);
    }

    @Test
    void theShapeOfEachChoiceIsCheckedWithoutTheBoard() {
        assertThat(rejection(() -> this.guard.verify(plan(choice("", "maven-cucumber", null)))))
            .isEqualTo("every choice names a unit and a recipe");
        assertThat(rejection(() -> this.guard.verify(plan(choice(".", "", null)))))
            .isEqualTo("every choice names a unit and a recipe");
        assertThat(rejection(() -> this.guard.verify(plan(choice(".", "maven-cucumber", "com.shop.1steps")))))
            .isEqualTo("the glue \"com.shop.1steps\" of unit . is not a Java package name");
        assertThat(rejection(() -> this.guard.verify(plan(choice(".", "maven-cucumber", null),
                choice(".", "maven-cucumber", "com.shop")))))
            .isEqualTo("unit . is given maven-cucumber twice");
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(null));
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(plan(), null));
    }

    @Test
    void aChoiceMustNameATestableUnitAndARecipeItWasOffered() {
        ProjectFacts facts = TestingFixtures.facts(unit(".", "com.shop", List.of("bdd-missing"), List.of("maven-cucumber"),
                true), unit("site", "", List.of(), List.of(), false), unit("core", "com.shop", List.of(), List.of(), true));

        assertThat(rejection(() -> this.guard.verify(plan(choice("site", "maven-cucumber", null)), board(facts))))
            .isEqualTo("unit site is not one the factory sets up tests for; choose from shop ., shop core");
        assertThat(rejection(() -> this.guard.verify(plan(choice("web", "maven-cucumber", null)),
                board(TestingFixtures.facts()))))
            .isEqualTo("unit web is not one the factory sets up tests for; choose from none");
        assertThat(rejection(() -> this.guard.verify(plan(choice(".", "gradle-cucumber", null)), board(facts))))
            .isEqualTo("unit . is not offered gradle-cucumber; choose from maven-cucumber");
        assertThat(rejection(() -> this.guard.verify(plan(choice("core", "maven-cucumber", null)), board(facts))))
            .isEqualTo("unit core is not offered maven-cucumber; it has no gap");
    }

    @Test
    void aGlueOutsideTheBasePackageOrAGapLeftOpenFails() {
        assertThat(rejection(() -> this.guard.verify(plan(choice(".", "maven-cucumber", "com.shopping.steps")),
                board(TestingFixtures.shop()))))
            .isEqualTo("the glue package com.shopping.steps is not under the base package com.shop of unit .");
        assertThat(rejection(() -> this.guard.verify(plan(), board(TestingFixtures.shop()))))
            .isEqualTo("unit . has the gaps bdd-missing and no recipe; choose from maven-cucumber");
    }
}
