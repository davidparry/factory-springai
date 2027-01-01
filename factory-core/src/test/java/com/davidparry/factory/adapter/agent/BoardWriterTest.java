package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class BoardWriterTest {

    @Test
    void anEmptyWriteAndAComputedAgentBothLand() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("REQ-7");
        AgentSpec<String, String> silent = AgentSpec.of(new AgentId("traceability"), String.class, String.class)
                .modelRole(ModelRole.DESIGN).systemPrompt("Trace.").userMessage(input -> input).build();
        new BoardWriter(silent, memory, JsonFixtures.codec()).write("out", work, memory.head(work), null);
        assertThat(memory.head(work)).isZero();

        AgentSpec<String, String> computed = AgentSpec.of(new AgentId("traceability"), String.class, String.class)
                .modelRole(ModelRole.DESIGN).systemPrompt("Trace.").userMessage(input -> input)
                .writeMemories(MemoryId.ATTEMPTS)
                .options(com.davidparry.factory.domain.agent.AgentOptions.computedBy(input -> input + "!"))
                .build();
        ComputedAgent<String, String> agent = new ComputedAgent<>(computed, memory, JsonFixtures.codec());
        AttemptContext attempt = AttemptContext.first(StepKey.of(computed.id(), 1));

        assertThat(agent.run("AC-1", new AgentSession(work, null, attempt, List.of()))).isEqualTo("AC-1!");
        assertThat(agent.id()).isEqualTo(computed.id());
        assertThat(agent.inputType()).isEqualTo(String.class);
        assertThat(agent.outputType()).isEqualTo(String.class);
        assertThat(memory.visible(work, MemoryId.ATTEMPTS)).isNotEmpty();
    }
}
