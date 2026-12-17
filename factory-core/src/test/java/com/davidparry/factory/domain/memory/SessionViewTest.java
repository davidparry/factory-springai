package com.davidparry.factory.domain.memory;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SessionViewTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final MemoryCodec CODEC = JsonFixtures.codec();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final SessionView view = new SessionView(this.memory, CODEC);

    @Test
    void withoutAProjectionAnAllReadIsTheVisibleEntriesSummariesIncluded() {
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 1");
        post(MemoryId.PRIOR_QA, BoardCompactor.SUMMARY_TYPE, "Compacted 1 earlier prior-qa entries.");
        post(MemoryId.PRIOR_QA, "String", "Q: b? A: 2");
        this.memory.hide(WORK, this.memory.head(WORK), 1);

        assertThat(this.view.entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .containsExactly("Compacted 1 earlier prior-qa entries.", "Q: b? A: 2");
        assertThat(this.view.projection(WORK, MemoryId.PRIOR_QA)).isEmpty();
    }

    @Test
    void aProjectionShowsItsEntriesThenItsNarrativeThenWhatCameAfterIt() {
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 1");
        post(MemoryId.PRIOR_QA, "String", "Q: b? A: 2");
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 3");
        publish(SessionProjection.of(MemoryId.PRIOR_QA, 3, 1,
                List.of(new SessionProjection.Settled("qa:b", 2, List.of()),
                        new SessionProjection.Settled("qa:a", 3, List.of(1L))),
                List.of(), List.of(), "e1 by e3."));
        post(MemoryId.PRIOR_QA, "String", "Q: c? A: 5");

        List<MemoryEntry> read = this.view.entries(WORK, MemoryId.PRIOR_QA);

        assertThat(read).extracting(MemoryEntry::sequence).containsExactly(2L, 3L, 4L, 5L);
        assertThat(read.get(2).type()).isEqualTo(SessionView.NARRATIVE_TYPE);
        assertThat(read.get(2).slice()).isEqualTo(MemoryId.PRIOR_QA);
        assertThat(read.get(2).payload()).isEqualTo("e1 by e3.");
        assertThat(read.get(2).producer()).isEqualTo(SessionProjector.PRODUCER);
        assertThat(read).extracting(MemoryEntry::payload).doesNotContain("Q: a? A: 1");
    }

    @Test
    void aProjectionWithoutANarrativeAddsNoEntryForIt() {
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 1");
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 2");
        publish(SessionProjection.of(MemoryId.PRIOR_QA, 2, 1,
                List.of(new SessionProjection.Settled("qa:a", 2, List.of(1L))), List.of(), List.of(), ""));

        assertThat(this.view.entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .containsExactly("Q: a? A: 2");
    }

    @Test
    void aProjectionThatNamesAnEntryHiddenSinceIsNotUsed() {
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 1");
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 2");
        publish(SessionProjection.of(MemoryId.PRIOR_QA, 2, 1,
                List.of(new SessionProjection.Settled("qa:a", 2, List.of(1L))), List.of(), List.of(), ""));
        this.memory.hide(WORK, this.memory.head(WORK), 2);

        assertThat(this.view.entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .containsExactly("Q: a? A: 1");
        assertThat(this.view.projection(WORK, MemoryId.PRIOR_QA)).as("still the newest on the board").isPresent();
    }

    @Test
    void theNewestProjectionOfTheSliceWinsAndOtherSlicesProjectionsAreIgnored() {
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 1");
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 2");
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 3");
        publish(SessionProjection.of(MemoryId.PRIOR_QA, 2, 1,
                List.of(new SessionProjection.Settled("qa:a", 2, List.of(1L))), List.of(), List.of(), ""));
        publish(SessionProjection.of(MemoryId.PRIOR_QA, 4, 1,
                List.of(new SessionProjection.Settled("qa:a", 3, List.of(1L, 2L))), List.of(), List.of(), ""));
        publish(SessionProjection.of(new MemoryId("notes"), 5, 1, List.of(), List.of(), List.of(), ""));
        post(MemoryId.SESSION_VIEW, "String", "not a projection");

        assertThat(this.view.entries(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .containsExactly("Q: a? A: 3");
        assertThat(this.view.projection(WORK, MemoryId.PRIOR_QA).orElseThrow().watermark()).isEqualTo(4);
    }

    /**
     * {@link SessionView#read} draws what an all read draws, at the board sequence of the projection
     * it read through, or at 0 when it read the slice as it is.
     */
    @Test
    void aSliceReadThroughAProjectionIsReadAtTheProjectionsSequence() {
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 1");
        post(MemoryId.PRIOR_QA, "String", "Q: a? A: 2");
        assertThat(this.view.read(WORK, MemoryId.PRIOR_QA).generation()).isZero();
        publish(SessionProjection.of(MemoryId.PRIOR_QA, 2, 1,
                List.of(new SessionProjection.Settled("qa:a", 2, List.of(1L))), List.of(), List.of(), ""));
        post(MemoryId.PRIOR_QA, "String", "Q: b? A: 4");

        SessionView.SliceRead read = this.view.read(WORK, MemoryId.PRIOR_QA);

        assertThat(read.generation()).isEqualTo(3);
        assertThat(read.entries()).isEqualTo(this.view.entries(WORK, MemoryId.PRIOR_QA))
                .extracting(MemoryEntry::payload).containsExactly("Q: a? A: 2", "Q: b? A: 4");
        this.memory.hide(WORK, this.memory.head(WORK), 2);
        assertThat(this.view.read(WORK, MemoryId.PRIOR_QA).generation())
                .as("a projection that is not used sets no generation").isZero();
    }

    @Test
    void aSessionGenerationIsABoardSequence() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SessionView.SliceRead(List.of(), -1))
                .withMessage("A session generation is a board sequence, not -1");
    }

    @Test
    void aLatestReadIsTheNewestVisibleEntry() {
        post(MemoryId.DECISIONS, "String", "first");
        post(MemoryId.DECISIONS, "String", "second");

        assertThat(this.view.latest(WORK, MemoryId.DECISIONS)).map(MemoryEntry::payload).contains("second");
        assertThat(this.view.latest(WORK, MemoryId.PRIOR_QA)).isEmpty();
    }

    private void publish(SessionProjection projection) {
        this.memory.append(WORK, this.memory.head(WORK), SessionProjector.PRODUCER,
                List.of(CODEC.entry(MemoryId.SESSION_VIEW, projection)));
    }

    private void post(MemoryId slice, String type, String payload) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(), List.of(new NewEntry(slice, type, payload)));
    }
}
