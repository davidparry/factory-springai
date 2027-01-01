package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.domain.testing.TestingFixtures.rejection;
import static com.davidparry.factory.domain.testing.TestingFixtures.requirement;
import static com.davidparry.factory.domain.testing.TestingFixtures.unit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ScenarioGuardTest {

    private static final String PATH = "src/test/resources/features/pay.feature";

    private static final List<String> STEPS = List.of("Given a cart", "And an item", "When I pay", "Then it is paid",
            "But nothing is shipped");

    private final List<SpecRequirement> written = new ArrayList<>(List.of(requirement("REQ-1", "pay in full",
            "pay in part")));

    private final ScenarioGuard guard = new ScenarioGuard(board -> this.written);

    private static ScenarioDraft.Scenario scenario(String id, int criterion, String name, List<String> steps) {
        return new ScenarioDraft.Scenario(id, criterion, name, steps);
    }

    private static ScenarioDraft draft(String unit, String path, ScenarioDraft.Scenario... scenarios) {
        return new ScenarioDraft(List.of(new ScenarioDraft.Feature("", unit, path, "Pay", List.of(scenarios))));
    }

    private static ScenarioDraft both() {
        return draft(".", PATH, scenario("REQ-1", 1, "Pay in full", STEPS), scenario("REQ-1", 2, "Pay in part", STEPS));
    }

    private static BoardView board(ProjectFacts facts) {
        return new TestingFixtures().record(MemoryId.PROJECT, facts).board();
    }

    @Test
    void aDraftThatCoversEveryCriterionInTheFeaturesDirectoryPasses() {
        ScenarioDraft draft = both();

        assertThat(this.guard.verify(draft, board(TestingFixtures.shop()))).isEqualTo(draft);
        assertThat(this.guard.checks()).containsExactly(ScenarioGuard.CHECK);
        assertThat(ScenarioGuard.CHECK.value()).isEqualTo("scenario-guard");
    }

    @Test
    void requirementsInACheckoutWithNoTestableUnitNeedNoScenario() {
        this.written.add(new SpecRequirement("site", "REQ-9", "t", List.of("c")));

        assertThat(this.guard.verify(both(), board(TestingFixtures.shop()))).isEqualTo(both());
    }

    @Test
    void theShapeOfTheDraftIsCheckedWithoutTheBoard() {
        assertThat(rejection(() -> this.guard.verify(new ScenarioDraft(List.of()))))
            .isEqualTo("the draft needs a feature file with a scenario");
        assertThat(rejection(() -> this.guard.verify(draft(".", "pay.txt", scenario("REQ-1", 1, "Pay", STEPS)))))
            .isEqualTo("the feature file \"pay.txt\" does not end in .feature");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH))))
            .isEqualTo("the feature file " + PATH + " needs a name and a scenario");
        assertThat(rejection(() -> this.guard.verify(new ScenarioDraft(List.of(new ScenarioDraft.Feature("", ".", PATH,
                "", List.of(scenario("REQ-1", 1, "Pay", STEPS))))))))
            .isEqualTo("the feature file " + PATH + " needs a name and a scenario");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay", STEPS),
                scenario("REQ-1", 2, "Pay", STEPS)))))
            .isEqualTo("the feature file " + PATH + " names two scenarios \"Pay\"");
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(null));
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(both(), null));
        assertThatNullPointerException().isThrownBy(() -> new ScenarioGuard(null));
    }

    @Test
    void eachScenarioNeedsANameItsRequirementAndCriterionAndAGivenAWhenAndAThen() {
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "", STEPS)))))
            .isEqualTo("a scenario in " + PATH + " needs a name on one line");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay\nnow", STEPS)))))
            .isEqualTo("a scenario in " + PATH + " needs a name on one line");
        String needs = "the scenario \"Pay\" needs the requirement it covers and the number, from 1, of the criterion";
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("", 1, "Pay", STEPS))))).isEqualTo(needs);
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 0, "Pay", STEPS)))))
            .isEqualTo(needs);
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay",
                List.of("Given a cart", "When I pay\nThen it is paid"))))))
            .isEqualTo("the scenario \"Pay\" has a step that is not one Gherkin line starting with Given, When, Then, "
                    + "And or But");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay",
                List.of("Given a cart", "* I pay"))))))
            .startsWith("the scenario \"Pay\" has a step that is not one Gherkin line");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay",
                List.of("Given a cart", "When I pay", "And it is paid"))))))
            .isEqualTo("the scenario \"Pay\" needs a Given, a When and a Then");
    }

    @Test
    void eachFeatureSitsInTheFeaturesDirectoryOfATestableUnit() {
        ProjectFacts facts = TestingFixtures.facts(unit(".", "com.shop", List.of(), List.of(), true),
                unit("site", "", List.of(), List.of(), false), new ProjectFacts.Unit("bare", "maven", List.of(), null,
                        "", List.of(), List.of(), List.of(), null, List.of(), List.of(), true));

        assertThat(rejection(() -> this.guard.verify(draft("site", PATH, scenario("REQ-1", 1, "Pay", STEPS)),
                board(facts))))
            .isEqualTo("the feature file " + PATH + " names unit site, which is not one the factory tests");
        assertThat(rejection(() -> this.guard.verify(draft(".", "features/pay.feature",
                scenario("REQ-1", 1, "Pay", STEPS)), board(facts))))
            .isEqualTo("the feature file features/pay.feature is not under src/test/resources/features, the features "
                    + "directory of unit .");
        assertThat(rejection(() -> this.guard.verify(draft("bare", PATH, scenario("REQ-1", 1, "Pay", STEPS)),
                board(facts))))
            .isEqualTo("the feature file " + PATH + " is not under , the features directory of unit bare");
    }

    @Test
    void eachScenarioCitesACriterionOfARequirementThisRunWroteAndEveryCriterionIsCovered() {
        BoardView board = board(TestingFixtures.shop());

        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-7", 1, "Pay", STEPS)), board)))
            .isEqualTo("the scenario \"Pay\" cites REQ-7, which this run did not write in shop; cite one of REQ-1");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 3, "Pay", STEPS)), board)))
            .isEqualTo("the scenario \"Pay\" cites criterion 3 of REQ-1, which has 2");
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay", STEPS)), board)))
            .isEqualTo("criterion 2 of REQ-1 has no scenario in shop");

        this.written.set(0, new SpecRequirement("billing", "REQ-1", "t", List.of("c")));
        assertThat(rejection(() -> this.guard.verify(draft(".", PATH, scenario("REQ-1", 1, "Pay", STEPS)), board)))
            .isEqualTo("the scenario \"Pay\" cites REQ-1, which this run did not write in shop; cite one of none");

        this.written.clear();
        assertThat(rejection(() -> this.guard.verify(both(), board)))
            .isEqualTo("this run wrote no requirement for the scenarios to cover");
    }

    @Test
    void aRepairIsToldAboutEveryMissingCriterionAtOnce() {
        this.written.add(requirement("REQ-2", "reject a declined payment"));
        ScenarioDraft incomplete = draft(".", PATH, scenario("REQ-1", 1, "Pay", STEPS));

        assertThat(rejection(() -> this.guard.verify(incomplete, board(TestingFixtures.shop()))))
            .isEqualTo("criterion 2 of REQ-1 has no scenario in shop; criterion 1 of REQ-2 has no scenario in shop");
    }
}
