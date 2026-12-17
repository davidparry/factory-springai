package com.davidparry.factory.contract;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.memory.CompactSettings;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.SessionProjection;
import com.davidparry.factory.domain.memory.SessionProjector;
import com.davidparry.factory.domain.memory.SessionProjector.Outcome;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.TokenEstimator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What a session projection needs from every {@link MemoryStore} adapter. A {@link SessionProjector}
 * on the store publishes a projection in the one write that checks the head it read, so the
 * projection lands whole or not at all and nothing is hidden; a write another writer beat is refused
 * by the store, storing nothing, and made again at the new head; a projection over the projector's
 * byte limit writes nothing; and a {@link SessionView} reads the newest projection back through the
 * store as it was written, the largest one a board entry holds included. Each memory backend's test
 * extends this class and supplies an empty store through {@link #newStore}.
 */
public abstract class SessionProjectionContract {

    protected static final Instant NOW = Instant.parse("2026-12-16T12:00:00Z");

    protected static final WorkId WORK = new WorkId("work-1");

    private static final MemoryCodec CODEC = new JsonMemoryCodec(JsonMapper.builder().build());

    private static final CompactSettings SETTINGS = new CompactSettings(List.of(MemoryId.PRIOR_QA), 200, 100);

    private static final String OLDEST = "Q: a? A: " + "one ".repeat(20);

    private MemoryStore memory;

    /** An empty store whose entries carry the time from {@code clock}. */
    protected abstract MemoryStore newStore(Clock clock);

    @BeforeEach
    void newBoard() {
        this.memory = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
        for (String text : List.of(OLDEST, "Q: b? A: " + "two ".repeat(20), "Q: a? A: " + "three ".repeat(20))) {
            answer(text);
        }
    }

    @Test
    void aProjectionLandsInOneWriteAndHidesNothing() {
        assertThat(projector(String::length).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        assertThat(this.memory.head(WORK)).isEqualTo(4);
        assertThat(this.memory.history(WORK)).hasSize(4).noneMatch(MemoryEntry::hidden);
        MemoryEntry published = this.memory.latest(WORK, MemoryId.SESSION_VIEW).orElseThrow();
        assertThat(published.producer()).isEqualTo(SessionProjector.PRODUCER);
        assertThat(published.recordedAt()).isEqualTo(NOW);
        assertThat(view().entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::sequence)
                .containsExactly(2L, 3L, 4L);
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).hasSize(3);
    }

    @Test
    void theProjectionReadsBackThroughTheStoreAsItWasWritten() {
        projector(String::length).compact(WORK);

        SessionProjection read = view().projection(WORK, MemoryId.PRIOR_QA).orElseThrow();

        assertThat(read.watermark()).isEqualTo(3);
        assertThat(read.shown()).containsExactly(2L, 3L);
        assertThat(read.replaced()).containsExactly(1L);
        assertThat(read).isEqualTo(CODEC.decode(this.memory.latest(WORK, MemoryId.SESSION_VIEW).orElseThrow(),
                SessionProjection.class));
        assertThat(projector(String::length).project(WORK, MemoryId.PRIOR_QA)).as("read back, it is unchanged")
                .isEqualTo(Outcome.UNCHANGED);
    }

    @Test
    void aWriteAnotherWriterBeatStoresNothingAndIsMadeAgainAtTheNewHead() {
        assertThat(projector(racing(1)).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        assertThat(this.memory.visible(WORK, MemoryId.SESSION_VIEW)).hasSize(1);
        assertThat(view().projection(WORK, MemoryId.PRIOR_QA).orElseThrow().watermark())
                .as("the write at the head read before the other writer was refused").isEqualTo(4);
        assertThat(view().entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .contains("Q: c? A: meanwhile 1");
    }

    @Test
    void aBoardThatKeepsMovingIsLeftAsItWas() {
        assertThat(projector(racing(Integer.MAX_VALUE)).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.MOVED);

        assertThat(this.memory.visible(WORK, MemoryId.SESSION_VIEW)).isEmpty();
        assertThat(this.memory.history(WORK)).noneMatch(MemoryEntry::hidden);
        assertThat(view().entries(WORK, MemoryId.PRIOR_QA)).isEqualTo(this.memory.visible(WORK, MemoryId.PRIOR_QA));
    }

    @Test
    void aProjectionOverTheLimitWritesNothing() {
        assertThat(new SessionProjector(this.memory, CODEC, String::length, SETTINGS, 64).project(WORK,
                MemoryId.PRIOR_QA)).isEqualTo(Outcome.TOO_LARGE);

        assertThat(this.memory.head(WORK)).isEqualTo(3);
    }

    @Test
    void theLargestProjectionABoardEntryHoldsIsStored() {
        int overhead = CODEC.encode(projection("")).getBytes(StandardCharsets.UTF_8).length;
        SessionProjection largest = projection("n".repeat(MemoryStore.MAX_PAYLOAD_BYTES - overhead));
        assertThat(CODEC.encode(largest).getBytes(StandardCharsets.UTF_8)).hasSize(MemoryStore.MAX_PAYLOAD_BYTES);

        this.memory.append(WORK, this.memory.head(WORK), SessionProjector.PRODUCER,
                List.of(CODEC.entry(MemoryId.SESSION_VIEW, largest)));

        assertThat(view().projection(WORK, MemoryId.PRIOR_QA)).contains(largest);
    }

    private static SessionProjection projection(String narrative) {
        return SessionProjection.of(MemoryId.PRIOR_QA, 3, 1,
                List.of(new SessionProjection.Settled("qa:b", 2, List.of()),
                        new SessionProjection.Settled("qa:a", 3, List.of(1L))),
                List.of(), List.of(), narrative);
    }

    /**
     * Weighs text by its length, and has another writer answer each time the projector weighs the
     * oldest answer, up to {@code moves} times. The projector weighs the slice after it read the head
     * and before it writes, so the store has to refuse that write at the head the projector read.
     */
    private TokenEstimator racing(int moves) {
        AtomicInteger moved = new AtomicInteger();
        return text -> {
            if (text.equals(OLDEST) && moved.get() < moves) {
                answer("Q: c? A: meanwhile " + moved.incrementAndGet());
            }
            return text.length();
        };
    }

    private void answer(String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", text)));
    }

    private SessionProjector projector(TokenEstimator estimator) {
        return new SessionProjector(this.memory, CODEC, estimator, SETTINGS);
    }

    private SessionView view() {
        return new SessionView(this.memory, CODEC);
    }
}
