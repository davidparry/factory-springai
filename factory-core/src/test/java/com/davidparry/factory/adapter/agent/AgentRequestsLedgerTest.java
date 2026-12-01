package com.davidparry.factory.adapter.agent;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;

class AgentRequestsLedgerTest {

    /**
     * {@link AgentRequests} puts one {@link ToolCallLedger} on both the advisor context and the
     * tool context, and names the running agent on the tool context.
     */
    @Test
    void theAdvisorContextAndTheToolContextShareOneLedger() {
        AgentSpec<String, String> spec = AgentSpec.of(AgentId.DESIGN_COMPONENTS, String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("Extract the components.")
                .tools(BoardTools.ID)
                .userMessage(input -> input)
                .build();
        AgentRequests<String> requests = new AgentRequests<>(spec, new InMemoryMemoryStore(Clock.systemUTC()),
                TestAgents.longTerm(), null, AgentObserver.none());

        AgentRequests.PreparedCall prepared = requests.prepare(new AgentSession(new WorkId("work-1")), null);

        assertThat(prepared.toolContext().get(ToolCallLedger.KEY)).isSameAs(prepared.ledger());
        assertThat(prepared.advisorContext().get(ToolCallLedger.KEY)).isSameAs(prepared.ledger());
        assertThat(prepared.toolContext().get(FactoryMcpMetaConverter.AGENT)).isEqualTo("design.components");
    }
}
