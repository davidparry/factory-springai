package com.davidparry.factory.domain.memory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.SessionProjector.Outcome;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class SessionProjectorTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-01T00:00:00Z"), ZoneOffset.UTC);

    private static final MemoryCodec CODEC = JsonFixtures.codec();

    private static final CompactSettings SETTINGS = new CompactSettings(List.of(MemoryId.PRIOR_QA), 200, 100);

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(CLOCK);

    /**
     * E1: the compactor kept only the newest entries that fit, so an old constraint left every
     * prompt behind a few oversized newer answers. The projection keeps every current answer.
     */
    @Test
    void anOldConstraintStaysInThePromptBehindOversizedNewerAnswers() {
        post("Q: data residency? A: EU only");
        post("Q: question 2? A: " + "long ".repeat(20));
        post("Q: question 3? A: " + "long ".repeat(20));
        post("Q: question 2? A: revised " + "long ".repeat(20));

        assertThat(projector(this.memory).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        assertThat(view().entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::sequence)
                .containsExactly(1L, 3L, 4L, 5L);
        assertThat(view().entries(WORK, MemoryId.PRIOR_QA).getFirst().payload()).isEqualTo("Q: data residency? A: EU only");
        assertThat(view().entries(WORK, MemoryId.PRIOR_QA).getLast().payload())
                .isEqualTo(SessionReducer.NARRATIVE_HEADING + " e2 by e4.");
        assertThat(this.memory.history(WORK)).as("nothing is hidden").noneMatch(MemoryEntry::hidden);
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).hasSize(4);
    }

    @Test
    void currentAnswersThatOverflowAreAllKeptAndNothingIsWritten() {
        post("Q: data residency? A: EU only");
        post("Q: question 2? A: " + "long ".repeat(20));
        post("Q: question 3? A: " + "long ".repeat(20));

        assertThat(projector(this.memory).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.NOTHING_TO_PROJECT);

        assertThat(view().entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .first().isEqualTo("Q: data residency? A: EU only");
        assertThat(this.memory.head(WORK)).isEqualTo(3);
    }

    /**
     * E3: the compactor hid entries one write at a time, then appended its summary, so a failed
     * append left a slice with one of three entries. A projection is one write or none.
     */
    @Test
    void aProjectionThatFailsToLandLeavesEveryEntryVisible() {
        InMemoryMemoryStore failing = new InMemoryMemoryStore(CLOCK) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
                if (producer.equals(SessionProjector.PRODUCER)) {
                    throw new IllegalStateException("the board is down");
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };
        for (String payload : List.of("Q: a? A: " + "one ".repeat(20), "Q: b? A: " + "two ".repeat(20),
                "Q: a? A: " + "three ".repeat(20))) {
            failing.append(WORK, failing.head(WORK), Producer.human(),
                    List.of(new NewEntry(MemoryId.PRIOR_QA, "String", payload)));
        }

        assertThatIllegalStateException().isThrownBy(() -> projector(failing).compact(WORK))
                .withMessage("the board is down");

        assertThat(failing.visible(WORK, MemoryId.PRIOR_QA)).hasSize(3);
        assertThat(failing.history(WORK)).hasSize(3).noneMatch(MemoryEntry::hidden);
        assertThat(new SessionView(failing, CODEC).projection(WORK, MemoryId.PRIOR_QA)).isEmpty();
    }

    @Test
    void aBoardThatMovedOnceIsProjectedAtItsNewHead() {
        AtomicInteger moves = new AtomicInteger();
        InMemoryMemoryStore moving = new InMemoryMemoryStore(CLOCK) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
                if (producer.equals(SessionProjector.PRODUCER) && moves.getAndIncrement() == 0) {
                    super.append(work, head(work), Producer.human(),
                            List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: c? A: arrived meanwhile")));
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };
        replacedAnswers(moving);

        assertThat(projector(moving).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        SessionProjection projection = new SessionView(moving, CODEC).projection(WORK, MemoryId.PRIOR_QA).orElseThrow();
        assertThat(projection.watermark()).isEqualTo(4);
        assertThat(projection.shown()).contains(4L);
        assertThat(moving.visible(WORK, MemoryId.SESSION_VIEW)).hasSize(1);
    }

    @Test
    void anEntryWrittenBetweenReadingTheHeadAndReadingTheBoardWaitsForTheNextTry() {
        AtomicInteger reads = new AtomicInteger();
        InMemoryMemoryStore racing = new InMemoryMemoryStore(CLOCK) {
            @Override
            public List<MemoryEntry> history(WorkId work) {
                if (reads.getAndIncrement() == 0) {
                    super.append(work, head(work), Producer.human(),
                            List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: c? A: arrived meanwhile")));
                }
                return super.history(work);
            }
        };
        replacedAnswers(racing);

        assertThat(projector(racing).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        assertThat(reads).as("the first try read the board once and its write did not land").hasValue(2);
        SessionProjection projection = new SessionView(racing, CODEC).projection(WORK, MemoryId.PRIOR_QA).orElseThrow();
        assertThat(projection.watermark()).isEqualTo(4);
        assertThat(projection.shown()).contains(4L);
        assertThat(racing.visible(WORK, MemoryId.SESSION_VIEW)).hasSize(1);
    }

    @Test
    void anEntryAnEarlierCompactorHidIsLeftOutOfTheProjection() {
        replacedAnswers(this.memory);
        this.memory.hide(WORK, this.memory.head(WORK), 2);

        assertThat(projector(this.memory).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        SessionProjection projection = view().projection(WORK, MemoryId.PRIOR_QA).orElseThrow();
        assertThat(projection.sources()).containsExactlyInAnyOrder(1L, 3L);
        assertThat(projection.watermark()).isEqualTo(4);
    }

    @Test
    void aProjectionNamingAnEntryTheBoardDoesNotShowIsRefusedAndNothingIsWritten() {
        replacedAnswers(this.memory);
        SessionProjector projector = new SessionProjector(this.memory, CODEC, String::length, SETTINGS,
                MemoryStore.MAX_PAYLOAD_BYTES, (slice, watermark, entries) -> Optional.of(SessionProjection.of(slice,
                        watermark, 1, List.of(new SessionProjection.Settled("qa:a", 3, List.of(99L))), List.of(),
                        List.of(), "")));

        assertThatIllegalStateException().isThrownBy(() -> projector.project(WORK, MemoryId.PRIOR_QA))
                .withMessage("A projection of prior-qa on work 'work-1' names entries the board does not show");
        assertThat(this.memory.head(WORK)).isEqualTo(3);
    }

    @Test
    void aBoardThatKeepsMovingIsLeftForALaterCall() {
        AtomicInteger tries = new AtomicInteger();
        InMemoryMemoryStore moving = new InMemoryMemoryStore(CLOCK) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
                if (producer.equals(SessionProjector.PRODUCER)) {
                    tries.incrementAndGet();
                    throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };
        replacedAnswers(moving);

        assertThat(projector(moving).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.MOVED);

        assertThat(tries).hasValue(SessionProjector.TRIES);
        assertThat(moving.history(WORK)).hasSize(3).noneMatch(MemoryEntry::hidden);
    }

    @Test
    void aSliceWithinItsThresholdIsLeftAlone() {
        post("Q: a? A: 1");
        post("Q: a? A: 2");

        assertThat(projector(this.memory).project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.UNDER_THRESHOLD);
        assertThat(this.memory.head(WORK)).isEqualTo(2);
    }

    @Test
    void anUnchangedProjectionIsNotPublishedAgain() {
        replacedAnswers(this.memory);
        SessionProjector projector = projector(this.memory);

        projector.compact(WORK);
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent("readiness"),
                List.of(new NewEntry(MemoryId.DECISIONS, "String", "NEEDS_CLARIFICATION")));

        assertThat(projector.project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.UNCHANGED);
        assertThat(this.memory.visible(WORK, MemoryId.SESSION_VIEW)).hasSize(1);
    }

    @Test
    void aNewlyReplacedAnswerPublishesTheNextProjection() {
        replacedAnswers(this.memory);
        SessionProjector projector = projector(this.memory);
        projector.compact(WORK);
        post("Q: b? A: " + "newer ".repeat(20));

        assertThat(projector.project(WORK, MemoryId.PRIOR_QA)).isEqualTo(Outcome.PUBLISHED);

        assertThat(this.memory.visible(WORK, MemoryId.SESSION_VIEW)).hasSize(2);
        assertThat(view().projection(WORK, MemoryId.PRIOR_QA).orElseThrow().replaced()).containsExactly(1L, 2L);
        assertThat(view().entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::sequence)
                .containsExactly(3L, 5L, 6L);
    }

    @Test
    void aProjectionOverTheByteLimitIsNotWritten() {
        replacedAnswers(this.memory);

        assertThat(new SessionProjector(this.memory, CODEC, String::length, SETTINGS, 64).project(WORK,
                MemoryId.PRIOR_QA)).isEqualTo(Outcome.TOO_LARGE);
        assertThat(this.memory.head(WORK)).isEqualTo(3);
    }

    @Test
    void itProjectsOnlyTheSlicesItIsGiven() {
        replacedAnswers(this.memory);

        new SessionProjector(this.memory, CODEC, String::length, CompactSettings.disabled()).compact(WORK);

        assertThat(this.memory.head(WORK)).isEqualTo(3);
        assertThatIllegalArgumentException().isThrownBy(() -> projector(this.memory).project(WORK, MemoryId.DECISIONS))
                .withMessage("The decisions slice is not one this projector compacts");
    }

    @Test
    void aProjectionTakesNoMoreThanABoardEntryHolds() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SessionProjector(this.memory, CODEC, String::length, SETTINGS, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new SessionProjector(this.memory, CODEC, String::length,
                SETTINGS, MemoryStore.MAX_PAYLOAD_BYTES + 1));
    }

    @Test
    void aProjectionReadsBackAsItWasWritten() {
        replacedAnswers(this.memory);
        projector(this.memory).compact(WORK);

        MemoryEntry stored = this.memory.latest(WORK, MemoryId.SESSION_VIEW).orElseThrow();
        SessionProjection projection = CODEC.decode(stored, SessionProjection.class);

        assertThat(stored.producer()).isEqualTo(SessionProjector.PRODUCER);
        assertThat(stored.type()).isEqualTo("SessionProjection");
        assertThat(projection).isEqualTo(view().projection(WORK, MemoryId.PRIOR_QA).orElseThrow());
        assertThat(projection.ledger()).extracting(SessionProjection.Settled::subject).containsExactly("qa:b", "qa:a");
    }

    /** Three entries: two answers to {@code a}, the newest replacing the oldest, and one to {@code b}. */
    private static void replacedAnswers(MemoryStore store) {
        for (String payload : List.of("Q: a? A: " + "one ".repeat(20), "Q: b? A: " + "two ".repeat(20),
                "Q: a? A: " + "three ".repeat(20))) {
            store.append(WORK, store.head(WORK), Producer.human(),
                    List.of(new NewEntry(MemoryId.PRIOR_QA, "String", payload)));
        }
    }

    private static SessionProjector projector(MemoryStore store) {
        return new SessionProjector(store, CODEC, String::length, SETTINGS);
    }

    private SessionView view() {
        return new SessionView(this.memory, CODEC);
    }

    private void post(String payload) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", payload)));
    }
}
