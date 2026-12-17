package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequirementsProposerTest {

    private static final WorkId WORK = new WorkId("billing");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final RequirementsProposer proposer = new RequirementsProposer("Billing");

    @Test
    void aReadyVerdictIsAPinnedFact() {
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent("readiness"), List.of(
                this.codec.entry(MemoryId.REQUIREMENTS, "REQ-1: Charge in EUR\nAC-1: the charge is in EUR."),
                this.codec.entry(MemoryId.DECISIONS, new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(),
                        List.of("AC-1"), "scripted"))));

        assertThat(this.proposer.propose(board(), new ContextId("billing"), Instant.EPOCH)).singleElement()
                .satisfies(proposition -> {
                    assertThat(proposition.type()).isEqualTo(KnowledgeType.SEMANTIC);
                    assertThat(proposition.pinned()).isTrue();
                    assertThat(proposition.decay()).isZero();
                    assertThat(proposition.subject()).isEqualTo("requirements:billing");
                    assertThat(proposition.authority()).isEqualTo(Authority.ACCEPTED_REQUIREMENT);
                    assertThat(proposition.text()).contains("\"id\": \"REQ-001\"").contains("the charge is in EUR.");
                });
    }

    @Test
    void aVerdictNoAgentWroteIsNotStored() {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("seed"), List.of(this.codec.entry(
                MemoryId.DECISIONS, new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"),
                        "scripted"))));

        assertThat(this.proposer.propose(board(), new ContextId("billing"), Instant.EPOCH)).isEmpty();
    }

    @Test
    void aBlankProjectIsRefused() {
        assertThatThrownBy(() -> new RequirementsProposer(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A requirements catalog needs a project");
        assertThatThrownBy(() -> new RequirementsProposer("  ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A requirements catalog needs a project");
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }
}
