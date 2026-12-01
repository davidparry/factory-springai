package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ContextCandidate;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelectionRequest;
import com.davidparry.factory.domain.memory.ReadPriority;

import static org.assertj.core.api.Assertions.assertThat;

class AgentMemorySelectorTest {

    private static final AgentId JUDGE = AgentId.READINESS;

    private final List<ContextCandidate> candidates = List.of(
            new ContextCandidate("e1", "prior-qa", "Q: scope? A: billing only", ReadPriority.PREFERRED, 1, 40),
            new ContextCandidate("e2", "prior-qa", "Q: currency? A: EUR", ReadPriority.PREFERRED, 2, 40));

    @Test
    void anAcceptableChoiceIsReturnedAndTheSelectorSawTheCandidates() {
        AtomicReference<MemorySelectionRequest> seen = new AtomicReference<>();
        AgentMemorySelector selector = selector(request -> {
            seen.set(request);
            return new ContextSelection(List.of("e2"), 0.85, "currency matters");
        });

        assertThat(selector.select(JUDGE, "decide", this.candidates, 100)).get()
                .extracting(ContextSelection::ids).isEqualTo(List.of("e2"));
        assertThat(seen.get().agent()).isEqualTo(JUDGE);
        assertThat(seen.get().room()).isEqualTo(100);
    }

    @Test
    void aChoiceTheGuardRefusesIsNoOpinion() {
        assertThat(selector(request -> new ContextSelection(List.of("e7"), 0.9, "invented"))
                .select(JUDGE, "decide", this.candidates, 100)).isEmpty();
        assertThat(selector(request -> new ContextSelection(List.of("e1"), 0.5, "unsure"))
                .select(JUDGE, "decide", this.candidates, 100)).isEmpty();
        assertThat(selector(request -> new ContextSelection(List.of("e1", "e2"), 0.9, "too big"))
                .select(JUDGE, "decide", this.candidates, 60)).isEmpty();
        assertThat(selector(request -> null).select(JUDGE, "decide", this.candidates, 100)).isEmpty();
    }

    @Test
    void aFailingSelectorIsNoOpinion() {
        assertThat(selector(request -> {
            throw new IllegalStateException("the decision model is down");
        }).select(JUDGE, "decide", this.candidates, 100)).isEmpty();
    }

    private static AgentMemorySelector selector(
            java.util.function.Function<MemorySelectionRequest, ContextSelection> behaviour) {
        Agent<MemorySelectionRequest, ContextSelection> agent = new Agent<>() {
            @Override
            public AgentId id() {
                return AgentId.MEMORY_SELECTOR;
            }

            @Override
            public Class<MemorySelectionRequest> inputType() {
                return MemorySelectionRequest.class;
            }

            @Override
            public Class<ContextSelection> outputType() {
                return ContextSelection.class;
            }

            @Override
            public ContextSelection run(MemorySelectionRequest input, AgentSession session) {
                return behaviour.apply(input);
            }
        };
        return new AgentMemorySelector(agent);
    }
}
