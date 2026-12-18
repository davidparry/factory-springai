package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.domain.testing.TestingFixtures.rejection;
import static com.davidparry.factory.domain.testing.TestingFixtures.requirement;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ArchitectureReviewGuardTest {

    private static final String FEATURE = "src/test/resources/features/pay.feature";

    private static final String TEST = "src/test/java/com/shop/CheckoutTest.java";

    private static final String SCENARIO = FEATURE + "#Pay in full";

    private final List<SpecRequirement> written = new ArrayList<>(List.of(requirement("REQ-1", "pay in full")));

    private final Set<String> sources = new HashSet<>(Set.of("com.shop.Basket"));

    private final List<String> asked = new ArrayList<>();

    private final ArchitectureReviewGuard guard = new ArchitectureReviewGuard(new ProjectSessions() {

        @Override
        public List<SpecRequirement> written(BoardView board) {
            ArchitectureReviewGuardTest.this.asked.add("written");
            return ArchitectureReviewGuardTest.this.written;
        }

        @Override
        public boolean typeExists(BoardView board, ProjectFacts.Target target, String type) {
            ArchitectureReviewGuardTest.this.asked.add(target.repository() + " " + target.unit().id() + " " + type);
            return ArchitectureReviewGuardTest.this.sources.contains(type);
        }
    });

    private static ArchitectureReview.Finding finding(String target, String ref, String kind, String home) {
        return new ArchitectureReview.Finding(target, ref, "REQ-1", kind, "The rule reads otherwise.",
                "Say it as the requirement does.", home);
    }

    private static ArchitectureReview revise(ArchitectureReview.Finding... findings) {
        return new ArchitectureReview(ArchitectureReview.REVISE, List.of(findings), false);
    }

    private static ScenarioDraft draft(String name) {
        return new ScenarioDraft(List.of(new ScenarioDraft.Feature("", ".", FEATURE, "Pay", List.of(
                new ScenarioDraft.Scenario("REQ-1", 1, name, List.of("Given a cart", "When I pay", "Then it is paid"))))));
    }

    private static RedTests tests() {
        return new RedTests(List.of(new RedTests.TestFile("", ".", TEST, "@Tag(\"REQ-1\") class CheckoutTest {}",
                List.of("REQ-1"))), List.of(new RedTests.Stub("", ".", "com.shop.Checkout", "class", List.of(), List.of(),
                        List.of(new RedTests.Method("pay", "void", List.of(), false)))),
                List.of(new RedTests.Members("", ".", "com.shop.Cart", List.of(), List.of(new RedTests.Method("total",
                        "long", List.of(), false)))), null);
    }

    /**
     * The shop's facts and the testing steps' outputs as a run records them: an older draft, the newest
     * one, the unit step's success and a failed attempt after it.
     */
    private static BoardView board() {
        return new TestingFixtures().record(MemoryId.PROJECT, TestingFixtures.shop())
            .succeeded(AgentId.TESTS_SCENARIOS, 1, draft("Pay it all"))
            .succeeded(AgentId.TESTS_SCENARIOS, 2, draft("Pay in full"))
            .succeeded(AgentId.TESTS_UNIT, 1, tests())
            .failed(AgentId.TESTS_UNIT, 2)
            .board();
    }

    @Test
    void anApprovalOrFindingsOnWhatThisRunWroteKeepTheVerdictAndDropTheAgentsFinalMark() {
        ArchitectureReview approved = new ArchitectureReview(" approved ", null, true);
        ArchitectureReview revised = revise(finding("scenario", SCENARIO, "misstated-rule", ""),
                finding("stub", "com.shop.Checkout", "belongs-on-existing-type", "com.shop.Cart"),
                finding("member", "com.shop.Cart#total", "duplicates-existing", "com.shop.Basket"),
                finding("test", TEST, "test-not-tied", ""));

        assertThat(this.guard.verify(approved, board())).isEqualTo(new ArchitectureReview("approved", List.of(), false));
        assertThat(this.asked).as("an approval cites no requirement and names no home").isEmpty();
        assertThat(this.guard.verify(revised.marked(true), board())).isEqualTo(revised);
        assertThat(this.asked).containsExactly("written", "shop . com.shop.Basket");
        assertThat(this.guard.checks()).containsExactly(ArchitectureReviewGuard.CHECK);
        assertThat(ArchitectureReviewGuard.CHECK.value()).isEqualTo("architecture-review-guard");
        assertThatNullPointerException().isThrownBy(() -> new ArchitectureReviewGuard(null));
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(approved, null));
    }

    @Test
    void theShapeOfTheReviewIsCheckedWithoutTheBoard() {
        assertThat(rejection(() -> this.guard.verify(new ArchitectureReview("maybe", List.of(), false))))
            .isEqualTo("the verdict is approved or revise, not \"maybe\"");
        assertThat(rejection(() -> this.guard.verify(new ArchitectureReview("approved", List.of(finding("test", TEST,
                "test-not-tied", "")), false))))
            .isEqualTo("an approved review has no findings; give revise with them, or approve with none");
        assertThat(rejection(() -> this.guard.verify(revise())))
            .isEqualTo("a review that asks for changes names at least one finding");
        assertThat(rejection(() -> this.guard.verify(revise(finding("design", "x", "wrong-place", "")))))
            .isEqualTo("a finding is about one of scenario, stub, member, test, not \"design\"");
        assertThat(rejection(() -> this.guard.verify(revise(finding("scenario", SCENARIO, "wrong-place", "")))))
            .isEqualTo("a finding about a scenario is one of misstated-rule, missing-rule, extra-behavior, not"
                    + " \"wrong-place\"");
        assertThat(rejection(() -> this.guard.verify(revise(finding("stub", "com.shop.Checkout", "missing-rule", "")))))
            .startsWith("a finding about a stub is one of belongs-on-existing-type, duplicates-existing,");
        for (ArchitectureReview.Finding blank : List.of(finding("test", "", "test-not-tied", ""),
                new ArchitectureReview.Finding("test", TEST, " ", "test-not-tied", "p", "c", null),
                new ArchitectureReview.Finding("test", TEST, "REQ-1", "test-not-tied", "", "c", null),
                new ArchitectureReview.Finding("test", TEST, "REQ-1", "test-not-tied", "p", null, null))) {
            assertThat(rejection(() -> this.guard.verify(revise(blank)))).endsWith("needs what it points at, the"
                    + " requirement it concerns, the problem and the change");
        }
        assertThat(rejection(() -> this.guard.verify(revise(finding("member", "com.shop.Cart#total",
                "belongs-on-existing-type", "")))))
            .isEqualTo("the belongs-on-existing-type finding on com.shop.Cart#total names, as its home, the existing"
                    + " type the code belongs on");
        assertThat(rejection(() -> this.guard.verify(revise(finding("stub", "com.shop.Checkout", "wrong-place",
                "Cart")))))
            .isEqualTo("the home \"Cart\" is not a fully qualified Java type name");
        assertThat(rejection(() -> this.guard.verify(revise(finding("test", TEST, "test-not-tied", ""),
                finding("test", TEST, "test-not-tied", "")))))
            .isEqualTo("the test-not-tied finding on " + TEST + " is given twice");
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(null));
    }

    @Test
    void aFindingPointsAtWhatThisRunWroteCitesARequirementItWroteAndNamesAHomeTheUnitHas() {
        assertThat(rejection(() -> this.guard.verify(revise(finding("scenario", FEATURE + "#Pay it all",
                "misstated-rule", "")), board())))
            .as("the draft a later round replaced is not the one reviewed")
            .isEqualTo("the finding points at the scenario \"" + FEATURE + "#Pay it all\", which this run did not"
                    + " write; a scenario is its feature file's path, # and its name, as the draft gives them");
        assertThat(rejection(() -> this.guard.verify(revise(finding("stub", "com.shop.Refund", "wrong-place", "")),
                board())))
            .endsWith("which this run did not write; a stub is its fully qualified type");
        assertThat(rejection(() -> this.guard.verify(revise(finding("member", "com.shop.Cart#count", "wrong-place",
                "")), board())))
            .endsWith("a method is the fully qualified type it was added to, # and its name");
        assertThat(rejection(() -> this.guard.verify(revise(finding("test", "src/test/java/Other.java",
                "test-not-tied", "")), board())))
            .endsWith("a test is its file's path");
        assertThat(rejection(() -> this.guard.verify(revise(new ArchitectureReview.Finding("test", TEST, "REQ-9",
                "test-not-tied", "p", "c", "")), board())))
            .isEqualTo("the finding on " + TEST + " cites REQ-9, which this run did not write in shop; cite one of REQ-1");
        assertThat(rejection(() -> this.guard.verify(revise(finding("stub", "com.shop.Checkout",
                "belongs-on-existing-type", "com.shop.Ledger")), board())))
            .isEqualTo("the home com.shop.Ledger is not a production type of unit .; name a type the unit has, as the"
                    + " facts or the outline give it");
    }

    @Test
    void aBoardWithoutTheTestingStepsOutputsHasNothingAFindingCouldPointAt() {
        BoardView empty = new TestingFixtures().record(MemoryId.PROJECT, TestingFixtures.shop()).board();

        assertThat(rejection(() -> this.guard.verify(revise(finding("scenario", SCENARIO, "missing-rule", "")), empty)))
            .startsWith("the finding points at the scenario");
        assertThat(rejection(() -> this.guard.verify(revise(finding("test", TEST, "test-not-tied", "")), empty)))
            .startsWith("the finding points at the test");
    }
}
