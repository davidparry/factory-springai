package com.davidparry.factory.contract;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.FactoryContext;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * What every snapshot store, context repository and proposition repository does when its backend
 * cannot be reached: the call fails quickly with an {@link IllegalStateException} that names the
 * process, context or proposition and keeps the driver's error as its cause, but never quotes what
 * was being stored. Each backend's test extends this class and supplies its adapters through the
 * abstract methods, pointed at a port nothing listens on. A backend that serves only some parts
 * returns {@code null} for the others, and their checks are skipped.
 */
public abstract class UnreachableBackendContract {

    private static final String PROCESS = "work-unreachable";

    private static final String CONTEXT = "product:billing";

    private static final String PROPOSITION = "proposition-unreachable";

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private static final String SECRET = "SECRET_PAYLOAD";

    /** Snapshots on an unreachable backend, as its module wires them, or {@code null} if this backend keeps none. */
    protected abstract CheckedSnapshots unreachableSnapshots();

    /** Contexts on an unreachable backend, as its module wires them, or {@code null} if this backend keeps none. */
    protected abstract ContextRepository unreachableContexts();

    /** Propositions on an unreachable backend, as its module wires them, or {@code null} if this backend keeps none. */
    protected abstract PropositionRepository unreachablePropositions();

    @Test
    void aSnapshotNamesItsProcessButNotItsPayload() {
        CheckedSnapshots store = unreachableSnapshots();
        assumeTrue(store != null, "this backend keeps no snapshots");
        SerializedAgentProcessSnapshot snapshot = new SerializedAgentProcessSnapshot(PROCESS, null, "factory-pass",
                AgentProcessStatusCode.WAITING, 1, MediaType.APPLICATION_JSON, SECRET.getBytes(), NOW, NOW, Map.of());
        failsNaming(() -> store.save(snapshot, null), "'" + PROCESS + "'");
        failsNaming(() -> store.findLatestByProcessId(PROCESS), "'" + PROCESS + "'");
        failsNaming(() -> store.findByParentId(PROCESS), "'" + PROCESS + "'");
        failsNaming(() -> store.delete(PROCESS), "'" + PROCESS + "'");
        failsNaming(store::waiting, "waiting");
    }

    @Test
    void aContextNamesItselfButNotItsObjects() {
        ContextRepository contexts = unreachableContexts();
        assumeTrue(contexts != null, "this backend keeps no contexts");
        FactoryContext context = FactoryContext.empty(CONTEXT);
        context.addObject(new WorkId(SECRET));
        failsNaming(() -> contexts.save(context), "'" + CONTEXT + "'");
        failsNaming(() -> contexts.createWithId(CONTEXT), "'" + CONTEXT + "'");
        failsNaming(contexts::create, "memory context");
        failsNaming(() -> contexts.findById(CONTEXT), "'" + CONTEXT + "'");
        failsNaming(() -> contexts.delete(context), "'" + CONTEXT + "'");
    }

    @Test
    void aPropositionNamesItselfButNotItsText() {
        PropositionRepository propositions = unreachablePropositions();
        assumeTrue(propositions != null, "this backend keeps no propositions");
        Proposition proposition = Proposition.create(PROPOSITION, CONTEXT, SECRET, List.of(), 1.0, 0.0, 0.5, SECRET,
                List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(), NOW,
                NOW, false);
        failsNaming(() -> propositions.save(proposition), "'" + PROPOSITION + "'");
        failsNaming(() -> propositions.findById(PROPOSITION), "'" + PROPOSITION + "'");
        failsNaming(() -> propositions.findByContextIdValue(CONTEXT), "'" + CONTEXT + "'");
        failsNaming(() -> propositions.query(PropositionQuery.againstContext(CONTEXT)), "'" + CONTEXT + "'");
        failsNaming(() -> propositions.delete(PROPOSITION), "'" + PROPOSITION + "'");
        failsNaming(propositions::count, "propositions");
    }

    private static void failsNaming(ThrowingCallable call, String named) {
        long started = System.nanoTime();
        assertThatIllegalStateException().isThrownBy(call)
            .withMessageContaining(named)
            .withMessageNotContaining(SECRET)
            .withCauseInstanceOf(RuntimeException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - started)).as("failing rather than waiting out retries")
            .isLessThan(Duration.ofSeconds(10));
    }
}
