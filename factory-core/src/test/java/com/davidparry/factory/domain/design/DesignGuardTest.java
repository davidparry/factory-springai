package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DesignGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final DesignGuard guard = new DesignGuard();

    @Test
    void aDraftNeedsAComponentAndEachComponentCitesARequirement() {
        refused(() -> this.guard.verify(new ComponentDraft(List.of(), "")), "a draft needs a component");
        refused(() -> this.guard.verify(citing()), "billing cites no requirement");
    }

    @Test
    void withoutRequirementsOnTheBoardAnyCitationPasses() {
        ComponentDraft draft = citing("AC-9");

        assertThat(this.guard.verify(draft, board())).isSameAs(draft);
    }

    @Test
    void aDraftCheckedAloneIsNotComparedWithAnyRequirements() {
        this.memory.append(WORK, 0, Producer.human(),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, "AC-1: invoices are in EUR.")));
        ComponentDraft draft = citing("AC-2");

        assertThat(this.guard.verify(draft)).isSameAs(draft);
    }

    @Test
    void everyCitedIdMustAppearInTheRequirements() {
        this.memory.append(WORK, 0, Producer.human(),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, "AC-1: invoices are in EUR.")));
        ComponentDraft cited = citing("AC-1");

        assertThat(this.guard.verify(cited, board())).isSameAs(cited);
        refused(() -> this.guard.verify(citing("AC-2"), board()), "AC-2 is not in the requirements");
        refused(() -> this.guard.verify(citing(" "), board()), "  is not in the requirements");
    }

    @Test
    void aCatalogThatPostsAc1LetsADesignDraftCiteIt() {
        String paragraph = "The service replaces a name inside a joke.";
        this.memory.append(WORK, 0, Producer.human(),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, paragraph)));
        refused(() -> this.guard.verify(citing("AC-1"), board()), "AC-1 is not in the requirements");

        this.memory.append(WORK, 1, Producer.agent("requirements.catalog"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, paragraph + "\nAC-1: the name in the joke is replaced.")));
        ComponentDraft draft = citing("AC-1");

        assertThat(this.guard.verify(draft, board())).isSameAs(draft);
    }

    @Test
    void everyCriterionTheBoardDefinesIsCitedBySomeComponent() {
        this.memory.append(WORK, 0, Producer.human(), List.of(this.codec.entry(MemoryId.REQUIREMENTS, """
                REQ-1: Tell a joke about a name.
                AC-1: the name in the joke is replaced.
                - AC-2) a failed joke request is answered with an error
                The error names AC-3 in passing, which defines nothing.
                """)));
        ComponentDraft both = new ComponentDraft(List.of(
                new ComponentDraft.Component("jokes", "Jokes", "tells jokes", List.of("AC-1")),
                new ComponentDraft.Component("errors", "Errors", "answers failures", List.of(" AC-2"))), "");

        assertThat(this.guard.verify(both, board())).as("the requirement is covered through its criteria")
                .isSameAs(both);
        refused(() -> this.guard.verify(citing("REQ-1", "AC-1"), board()),
                "AC-2 is cited by no component; every criterion needs a component that covers it");
        refused(() -> this.guard.verify(citing("REQ-1"), board()),
                "AC-1, AC-2 are cited by no component; every criterion needs a component that covers it");
    }

    @Test
    void eachAlternativeNeedsAnIdOfItsOwnAndIsCheckedAsADraft() {
        ComponentDraft.Component billing = new ComponentDraft.Component("billing", "Billing", "charges",
                List.of("AC-1"));
        ComponentDraft valid = new ComponentDraft(List.of(billing), "one",
                List.of(new ComponentDraft.Alternative("ledger", List.of(billing), "two")));
        assertThat(this.guard.verify(valid)).isSameAs(valid);

        refused(() -> this.guard.verify(new ComponentDraft(List.of(billing), "one",
                List.of(new ComponentDraft.Alternative("primary", List.of(billing), "dup")))),
                "each alternative needs an id of its own, not \"primary\"");
        refused(() -> this.guard.verify(new ComponentDraft(List.of(billing), "one",
                List.of(new ComponentDraft.Alternative("empty", List.of(), "none")))),
                "a draft needs a component");
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    private static ComponentDraft citing(String... ids) {
        return new ComponentDraft(List.of(new ComponentDraft.Component("billing", "Billing", "charges", List.of(ids))),
                "");
    }

    private static void refused(ThrowingCallable verify, String detail) {
        assertThatThrownBy(verify).isInstanceOfSatisfying(StepFailureException.class, ex -> assertThat(ex.failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail)));
    }
}
