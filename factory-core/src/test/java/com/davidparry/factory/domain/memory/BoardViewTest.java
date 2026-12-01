package com.davidparry.factory.domain.memory;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class BoardViewTest {

    private static final WorkId WORK = new WorkId("work-1");

    private final InMemoryMemoryStore store = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final BoardView board = new BoardView(this.store, this.codec, WORK);

    @Test
    void latestIsTheNewestVisibleEntryOfTheRequestedType() {
        post(Producer.agent("readiness"), MemoryId.DECISIONS, verdict(ReadinessStatus.NEEDS_CLARIFICATION));
        post(Producer.agent("readiness"), MemoryId.DECISIONS, verdict(ReadinessStatus.READY));
        post(Producer.human(), MemoryId.DECISIONS, "Reviewer note: ship it");

        assertThat(this.board.latest(MemoryId.DECISIONS, ReadinessVerdict.class)).map(ReadinessVerdict::status)
                .contains(ReadinessStatus.READY);
        assertThat(this.board.latest(MemoryId.DECISIONS, String.class)).contains("Reviewer note: ship it");
        assertThat(this.board.entries(MemoryId.DECISIONS)).hasSize(3);
    }

    @Test
    void allIsEveryVisibleEntryOfTheTypeOldestFirst() {
        post(Producer.human(), MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(Producer.human(), MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        post(Producer.human(), MemoryId.PRIOR_QA, "Q: refunds? A: out of scope");
        this.store.hide(WORK, this.store.head(WORK), 2);

        assertThat(this.board.all(MemoryId.PRIOR_QA, String.class)).containsExactly("Q: scope? A: billing only",
                "Q: refunds? A: out of scope");
        assertThat(this.board.all(MemoryId.PRIOR_QA, ReadinessVerdict.class)).isEmpty();
    }

    @Test
    void anEmptySliceHasNothingToRead() {
        assertThat(this.board.work()).isEqualTo(WORK);
        assertThat(this.board.latest(MemoryId.REQUIREMENTS, String.class)).isEmpty();
        assertThat(this.board.all(MemoryId.REQUIREMENTS, String.class)).isEmpty();
        assertThat(this.board.entries(MemoryId.REQUIREMENTS)).isEmpty();
    }

    private void post(Producer producer, MemoryId slice, Object value) {
        this.store.append(WORK, this.store.head(WORK), producer, List.of(this.codec.entry(slice, value)));
    }

    private static ReadinessVerdict verdict(ReadinessStatus status) {
        return new ReadinessVerdict(status, 0.9, List.of(), List.of("AC-1"), "test");
    }
}
