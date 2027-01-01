package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Window, identity and missing-entry rules of the in-memory repositories. */
class InMemoryRepositoriesTest {

    @Test
    void contextsRefuseAZeroWindowADuplicateIdAndDropTheLeastRecentlyUsed() {
        assertThatIllegalArgumentException().isThrownBy(() -> new InMemoryContextRepository(0));
        InMemoryContextRepository contexts = new InMemoryContextRepository(1);
        MemoryContext first = contexts.create();
        assertThatIllegalStateException().isThrownBy(() -> contexts.createWithId(first.id()));
        MemoryContext second = contexts.create();
        assertThat(contexts.findById(first.id())).isEmpty();
        assertThat(contexts.findById(second.id())).isPresent();
        contexts.delete(second);
        assertThat(contexts.findById(second.id())).isEmpty();
        assertThat(contexts.addEntries(new ContextId("fresh"), List.of())).isZero();
    }

    @Test
    void propositionsRefuseAnUnknownIdASecondActiveSubjectAndIgnoreAMissingTouch() {
        InMemoryPropositionRepository repository = new InMemoryPropositionRepository();
        Instant now = Instant.parse("2026-12-30T12:00:00Z");
        ContextId billing = new ContextId("product:billing");
        Proposition saved = repository.save(Proposition.stated(billing, "s:currency", "EUR", KnowledgeType.SEMANTIC, 0.9,
                0.8, 0, false, null, "human:human", now));
        assertThatIllegalStateException().isThrownBy(() -> repository.save(saved.withId(UUID.randomUUID())));
        assertThatIllegalStateException().isThrownBy(() -> repository.save(Proposition.stated(billing, "s:currency",
                "USD", KnowledgeType.SEMANTIC, 0.9, 0.8, 0, false, null, "human:human", now)));
        repository.save(saved.withStatus(PropositionStatus.STALE));
        repository.touchAccessed(List.of(UUID.randomUUID()), now);
        assertThat(repository.findBySubject(billing, "s:currency")).isNotEmpty();
    }

    @Test
    void aBoardAppendNeedsAnEntryAndAHideNeedsAKnownSequence() {
        InMemoryMemoryStore store = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("REQ-7");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> store.append(work, 0, Producer.agent("readiness"), List.of()));
        store.append(work, 0, Producer.agent("readiness"),
                List.of(new NewEntry(MemoryId.DECISIONS, "String", "READY")));
        assertThatIllegalArgumentException().isThrownBy(() -> store.hide(work, 1, 9));
        assertThat(store.hide(work, 1, 1).hidden()).isTrue();
        assertThat(store.hide(work, 2, 1).hidden()).isTrue();
    }
}
