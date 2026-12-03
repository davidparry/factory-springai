package com.davidparry.factory.adapter.longterm;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.embabel.agent.core.AgentProcess;
import com.embabel.dice.projection.memory.DreamLoopOrchestrator;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;
import com.embabel.dice.proposition.revision.PropositionReviser;
import com.embabel.dice.proposition.revision.RevisionResult;
import com.embabel.dice.spi.ConflictType;

import com.davidparry.factory.adapter.pass.RunStart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** What a completed run leaves in long-term memory, with DICE's reviser and dream loop as test doubles. */
class LongTermLearningTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    private final PropositionRepository repository = mock(PropositionRepository.class);

    private final PropositionReviser reviser = mock(PropositionReviser.class);

    private final DreamLoopOrchestrator orchestrator = mock(DreamLoopOrchestrator.class);

    private final Proposition offered = proposition("Invoices carry tax.");

    @Test
    void aRunWithoutAStartLeavesNothing() {
        AgentProcess process = mock(AgentProcess.class);

        learning((run, context, now) -> List.of(this.offered)).learned(process);

        verifyNoInteractions(this.repository, this.reviser, this.orchestrator);
    }

    @Test
    void aContextNothingIsOfferedToIsLeftAlone() {
        learning((run, context, now) -> List.of()).learned(started("billing"));

        verify(this.repository, never()).saveAll(any());
        verifyNoInteractions(this.reviser, this.orchestrator);
    }

    @Test
    void whatRevisionReturnsIsSavedAndTheContradictedPropositionGoesBackToo() {
        Proposition created = proposition("Refunds reverse the invoice.");
        Proposition merged = proposition("Invoices carry the buyer's tax.");
        Proposition reinforced = proposition("Invoices carry tax, again.");
        Proposition original = proposition("Refunds take a week.");
        Proposition contradicting = proposition("Refunds take a day.");
        Proposition general = proposition("Money movements carry tax.");
        when(this.reviser.reviseAll(List.of(this.offered), this.repository)).thenReturn(List.of(
                new RevisionResult.New(created), new RevisionResult.Merged(this.offered, merged),
                new RevisionResult.Reinforced(this.offered, reinforced),
                new RevisionResult.Contradicted(original, contradicting, ConflictType.Contradiction.INSTANCE),
                new RevisionResult.Generalized(general, List.of(this.offered))));

        learning((run, context, now) -> List.of(this.offered)).learned(started("billing"));

        verify(this.repository).saveAll(List.of(created, merged, reinforced, original, contradicting, general));
        assertThat(mockingDetails(this.orchestrator).getInvocations()).as("the dream loop's cycle on billing")
                .singleElement().satisfies(call -> assertThat(call.getArguments()).containsExactly("billing"));
    }

    @Test
    void propositionsRevisionFailsOnAreSavedAsTheyWereOffered() {
        when(this.reviser.reviseAll(any(), any())).thenThrow(new IllegalStateException("model unavailable"));

        learning((run, context, now) -> List.of(this.offered)).learned(started("billing", "shipping"));

        verify(this.repository, times(2)).saveAll(List.of(this.offered));
        assertThat(mockingDetails(this.orchestrator).getInvocations()).hasSize(2);
    }

    private LongTermLearning learning(Proposer proposer) {
        return new LongTermLearning(this.repository, List.of(proposer), this.reviser, new DreamLoop(this.orchestrator),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static AgentProcess started(String... contexts) {
        AgentProcess process = mock(AgentProcess.class);
        when(process.last(RunStart.class)).thenReturn(new RunStart(NOW.toEpochMilli(), List.of(contexts)));
        when(process.getId()).thenReturn("work-1");
        return process;
    }

    private static Proposition proposition(String text) {
        return Proposition.create(UUID.randomUUID().toString(), "billing", text, List.of(), 0.9, 0.0, 0.5, "test",
                List.of("work-1"), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null,
                List.of(), NOW, NOW, false);
    }
}
