package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class DecisionProposerTest {

    private static final WorkId WORK = new WorkId("REQ-9");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final DecisionProposer proposer = new DecisionProposer(LongTermSettings.defaults());

    @Test
    void aVerdictNoAgentWroteIsNotADecision() {
        write(Producer.source("seed"));

        assertThat(this.proposer.propose(board(), new ContextId("billing"), Instant.EPOCH)).isEmpty();
    }

    /** Every verdict the judge gives on one work shares one origin group, so a repeat adds no independent evidence. */
    @Test
    void theAgentsNewestVerdictIsProposedPastOneSomeoneElseWrote() {
        long agents = write(Producer.agent("readiness"));
        write(Producer.source("seed"));

        assertThat(this.proposer.propose(board(), new ContextId("billing"), Instant.EPOCH)).singleElement()
                .satisfies(proposition -> {
                    assertThat(proposition.sources()).containsExactly(
                            new SourceRef(WORK, agents, "agent:readiness on REQ-9"));
                    assertThat(proposition.authority()).isEqualTo(Authority.AGENT_OBSERVATION);
                });
    }

    private long write(Producer producer) {
        return this.memory.append(WORK, this.memory.head(WORK), producer, List.of(this.codec.entry(MemoryId.DECISIONS,
                new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "scripted"))))
                .getFirst().sequence();
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }
}
