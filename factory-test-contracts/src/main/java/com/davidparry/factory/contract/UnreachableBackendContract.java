package com.davidparry.factory.contract;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * What every board, context, long-term memory and episode adapter does when its backend cannot be
 * reached: the call fails quickly with an {@link IllegalStateException} that names the work, context
 * or step and keeps the driver's error as its cause, but never quotes what was being stored. Each
 * backend's test extends this class and supplies its adapters through the four abstract methods,
 * pointed at a port nothing listens on, or a folder nothing can be written to. A backend that serves
 * only some parts returns {@code null} for the others, and their checks are skipped.
 */
public abstract class UnreachableBackendContract {

    private static final WorkId WORK = new WorkId("work-unreachable");

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private static final String SECRET = "SECRET_PAYLOAD";

    /** The board on an unreachable backend, or {@code null} if this backend keeps no board. */
    protected abstract MemoryStore unreachableMemoryStore();

    /** Contexts on an unreachable backend, or {@code null} if this backend keeps no contexts. */
    protected abstract ContextRepository unreachableContexts();

    /** Long-term memory on an unreachable backend, or {@code null} if this backend keeps none. */
    protected abstract PropositionRepository unreachablePropositions();

    /** Episodes on an unreachable backend, or {@code null} if this backend keeps none. */
    protected abstract EpisodeRepository unreachableEpisodes();

    @Test
    void theBoardNamesTheWorkButNotThePayload() {
        MemoryStore store = unreachableMemoryStore();
        assumeTrue(store != null, "this backend keeps no board");

        failsNaming(() -> store.append(WORK, 0, Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", SECRET))), "'work-unreachable'");
        failsNaming(() -> store.hide(WORK, 1, 1), "'work-unreachable'");
        failsNaming(() -> store.history(WORK), "'work-unreachable'");
        failsNaming(() -> store.head(WORK), "'work-unreachable'");
    }

    @Test
    void aContextNamesItselfButNotItsEntries() {
        ContextRepository contexts = unreachableContexts();
        assumeTrue(contexts != null, "this backend keeps no contexts");
        MemoryContext context = new MemoryContext(BILLING);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", SECRET, "human:human", NOW.toEpochMilli()));

        failsNaming(() -> contexts.addEntries(BILLING, context.entries()), "'product:billing'");
        failsNaming(() -> contexts.save(context), "'product:billing'");
        failsNaming(() -> contexts.createWithId(BILLING), "'product:billing'");
        failsNaming(contexts::create, "Memory context '");
        failsNaming(() -> contexts.findById(BILLING), "'product:billing'");
        failsNaming(() -> contexts.delete(context), "'product:billing'");
    }

    @Test
    void aPropositionNamesItsContextButNotItsText() {
        PropositionRepository propositions = unreachablePropositions();
        assumeTrue(propositions != null, "this backend keeps no long-term memory");
        Proposition stated = Proposition.stated(BILLING, "qa:currency", SECRET, KnowledgeType.SEMANTIC, 0.9, 0.5, 0,
                false, null, "human:human", NOW);

        failsNaming(() -> propositions.save(stated), "'product:billing'");
        java.util.UUID id = java.util.UUID.fromString("00000000-0000-0000-0000-000000000007");
        failsNaming(() -> propositions.save(stated.withId(id)), "'product:billing'");
        failsNaming(() -> propositions.findById(id), "Proposition " + id);
        failsNaming(() -> propositions.query(PropositionQuery.forContext(BILLING), NOW), "'product:billing'");
        failsNaming(() -> propositions.findBySubject(BILLING, "qa:currency"), "'product:billing'");
        failsNaming(() -> propositions.touchAccessed(List.of(id), NOW), "access times");
    }

    @Test
    void anEpisodeNamesItsStepButNotItsLesson() {
        EpisodeRepository episodes = unreachableEpisodes();
        assumeTrue(episodes != null, "this backend keeps no episodes");
        MemoryScope scope = new MemoryScope("acme", "factory", "Billing", null);
        Episode episode = new Episode(scope, AgentId.READINESS, 1, WORK, new StepKey("readiness#1"), 1, 1,
                EpisodeOutcome.FAILED, "fatal:refused", List.of(2L), SECRET, SECRET, List.of(BILLING), NOW);

        failsNaming(() -> episodes.record(episode), "'readiness#1'");
        failsNaming(() -> episodes.query(new EpisodeQuery(scope, AgentId.READINESS, 1, 3)), "'readiness'");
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
