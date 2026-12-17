package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;

class AgentRequestsLedgerTest {

    private static final SessionView BOARD = new SessionView(new InMemoryMemoryStore(Clock.systemUTC()),
            JsonFixtures.codec());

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
        AgentRequests<String> requests = new AgentRequests<>(spec, BOARD,
                TestAgents.composer(), null, AgentObserver.none());

        AgentRequests.PreparedCall prepared = requests.prepare(new AgentSession(new WorkId("work-1")), null);

        assertThat(prepared.toolContext().get(ToolCallLedger.KEY)).isSameAs(prepared.ledger());
        assertThat(prepared.advisorContext().get(ToolCallLedger.KEY)).isSameAs(prepared.ledger());
        assertThat(prepared.toolContext().get(FactoryMcpMetaConverter.AGENT)).isEqualTo("design.components");
        assertThat(prepared.toolContext().get(BoardTools.WORK_KEY)).isEqualTo("work-1");
    }

    @Test
    void anAgentWithNoToolsStillCarriesItsSession() {
        AgentSpec<String, String> spec = AgentSpec.of(AgentId.DESIGN_TECHNICAL, String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("Write the technical design.")
                .userMessage(input -> input)
                .build();
        AgentRequests<String> requests = new AgentRequests<>(spec, BOARD,
                TestAgents.composer(), null, AgentObserver.none());

        AgentRequests.PreparedCall prepared = requests.prepare(new AgentSession(new WorkId("session-a")), null);

        assertThat(spec.tools()).isEmpty();
        assertThat(prepared.toolContext().get(BoardTools.WORK_KEY)).isEqualTo("session-a");
    }

    @Test
    void onlyAPackWithTheSearchToolPutsItsLongTermScopeOnTheToolContext() {
        LongTermReference eager = new LongTermReference("conventions", EnumSet.of(KnowledgeType.PROCEDURAL), 0.5,
                PropositionQuery.Order.IMPORTANCE, 5, false);
        LongTermReference searched = new LongTermReference("conventions", EnumSet.of(KnowledgeType.PROCEDURAL), 0.5,
                PropositionQuery.Order.IMPORTANCE, 5, true);
        AgentSession session = new AgentSession(new WorkId("work-1"))
                .withContexts(List.of(new ContextId("product:billing")));

        assertThat(requests(eager).prepare(session, null).toolContext()).doesNotContainKey(MemorySearchTools.SCOPE_KEY);
        assertThat(requests(searched).prepare(session, null).toolContext()).containsKey(MemorySearchTools.SCOPE_KEY);
    }

    private static AgentRequests<String> requests(LongTermReference reference) {
        AgentSpec<String, String> spec = AgentSpec.of(AgentId.DESIGN_COMPONENTS, String.class, String.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("Extract the components.")
                .tools(BoardTools.ID)
                .userMessage(input -> input)
                .longTerm(reference)
                .build();
        return new AgentRequests<>(spec, BOARD, TestAgents.composer(), null,
                AgentObserver.none());
    }
}
