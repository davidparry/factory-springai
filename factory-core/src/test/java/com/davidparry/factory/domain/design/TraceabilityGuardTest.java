package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TraceabilityGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final TraceabilityGuard guard = new TraceabilityGuard(this.codec);

    private final TraceabilityReport covering = new TraceabilityReport(List.of("AC-1"));

    @Test
    void verifyWithoutABoardFails() {
        assertThatThrownBy(() -> this.guard.verify(this.covering)).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "traceability needs the board"));
    }

    @Test
    void aMissingComponentDraftFails() {
        assertThatThrownBy(() -> this.guard.verify(this.covering, board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "the component draft is missing"));
    }

    @Test
    void aReportThatDropsADraftRequirementIdFails() {
        succeeded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("billing", "Billing"));

        assertThatThrownBy(() -> this.guard.verify(new TraceabilityReport(List.of()), board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "AC-1 is absent from the report"));
    }

    @Test
    void aReportIdThatIsNotOnTheDraftFails() {
        succeeded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("billing", "Billing"));

        assertThatThrownBy(() -> this.guard.verify(new TraceabilityReport(List.of("AC-1", "AC-9")), board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "AC-9 is absent from the draft"));
    }

    @Test
    void aTaskWhoseRequirementIdIsNotOnTheDraftFails() {
        succeeded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("billing", "Billing"));
        succeeded(AgentId.DESIGN_TASK_PLAN, new TaskPlan(List.of(new TaskPlan.Task("t1", "MADE-UP", "invented"))));

        assertThatThrownBy(() -> this.guard.verify(this.covering, board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "MADE-UP is absent from the draft"));
    }

    @Test
    void aMatchingReportPasses() {
        succeeded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("billing", "Billing"));
        succeeded(AgentId.DESIGN_TASK_PLAN, new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "charge in EUR"))));

        assertThat(this.guard.verify(this.covering, board())).isEqualTo(this.covering);
    }

    @Test
    void onlyTheDesignAgentsSucceededAttemptsAreRead() {
        succeeded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("billing", "Billing"));
        ComponentDraft elsewhere = new ComponentDraft(
                List.of(new ComponentDraft.Component("search", "Search", "finds", List.of("AC-7"))), "");
        succeeded(AgentId.READINESS, elsewhere);
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(AgentId.DESIGN_COMPONENTS.value()),
                List.of(new NewEntry(MemoryId.ATTEMPTS, this.codec.typeOf(StepAttempt.class), "{not json")));
        StepAttempt failed = StepAttempt.failed(AttemptContext.first(new StepKey("design-components#2")),
                AgentId.DESIGN_COMPONENTS, new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "no components"));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(AgentId.DESIGN_COMPONENTS.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, failed)));

        assertThat(this.guard.verify(this.covering, board())).isEqualTo(this.covering);
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    private void succeeded(AgentId agent, Object output) {
        AttemptContext attempt = AttemptContext.first(new StepKey(agent.value() + "#1"));
        StepAttempt record = StepAttempt.succeeded(attempt, agent, this.codec.typeOf(output.getClass()),
                this.codec.encode(output));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(agent.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, record)));
    }
}
