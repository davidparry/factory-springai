package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class DesignOutputsTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    @Test
    void anAnswerOfAnotherTypeFromTheSameAgentIsPassedOver() {
        ComponentDraft draft = ComponentDraft.named("first pass", "Ledger");
        write(AgentId.DESIGN_COMPONENTS, draft);
        write(AgentId.DESIGN_COMPONENTS, new RiskList(List.of("drift")));
        BoardView board = new BoardView(this.memory, this.codec, WORK);

        assertThat(DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS, ComponentDraft.class))
                .isEqualTo(draft);
        assertThat(DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS, TaskPlan.class)).isNull();
    }

    @Test
    void theGuardsReadTheOptionCodeSelectedAfterTheDraft() {
        ComponentDraft.Component billing = new ComponentDraft.Component("billing", "Billing", "charges",
                List.of("AC-1"));
        ComponentDraft.Component ledger = new ComponentDraft.Component("ledger", "Ledger", "records", List.of("AC-1"));
        ComponentDraft draft = new ComponentDraft(List.of(billing), "one",
                List.of(new ComponentDraft.Alternative("ledger", List.of(ledger), "two")));
        write(AgentId.DESIGN_COMPONENTS, draft);
        write(AgentId.ARCHITECTURE_SELECT, new com.davidparry.factory.domain.assurance.Selection("ledger", List.of(),
                false));
        BoardView board = new BoardView(this.memory, this.codec, WORK);

        assertThat(DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS, ComponentDraft.class)
                .components()).containsExactly(ledger);
    }

    private void write(AgentId agent, Object output) {
        StepAttempt record = StepAttempt.succeeded(AttemptContext.first(StepKey.of(agent, 1)), agent,
                this.codec.typeOf(output.getClass()), this.codec.encode(output));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(agent.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, record)));
    }
}
