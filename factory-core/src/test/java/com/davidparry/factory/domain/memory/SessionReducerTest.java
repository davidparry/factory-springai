package com.davidparry.factory.domain.memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SessionReducerTest {

    private static final WorkId WORK = new WorkId("work-1");

    private final SessionReducer reducer = new SessionReducer(String::length, 800);

    @Test
    void whenNoAnswerWasReplacedThereIsNothingToProject() {
        assertThat(this.reducer.reduce(MemoryId.PRIOR_QA, 2,
                List.of(answer(1, "Q: currency? A: EUR"), answer(2, "Q: scope? A: billing")))).isEmpty();
        assertThat(this.reducer.reduce(MemoryId.PRIOR_QA, 0, List.of())).isEmpty();
    }

    @Test
    void theNewestAnswerToAQuestionSettlesItAndReplacesTheOlderOnes() {
        SessionProjection projection = this.reducer.reduce(MemoryId.PRIOR_QA, 3, List.of(
                answer(1, "Q: currency? A: EUR"), answer(2, "Q: scope? A: billing"), answer(3, "Q: Currency. A: USD")))
                .orElseThrow();

        assertThat(projection.ledger()).containsExactly(new SessionProjection.Settled("qa:scope", 2, List.of()),
                new SessionProjection.Settled("qa:currency", 3, List.of(1L)));
        assertThat(projection.shown()).containsExactly(2L, 3L);
        assertThat(projection.replaced()).containsExactly(1L);
        assertThat(projection.sources()).containsExactlyInAnyOrder(1L, 2L, 3L);
        assertThat(projection.narrative()).isEqualTo(SessionReducer.NARRATIVE_HEADING + " e1 by e3.");
        assertThat(projection.watermark()).isEqualTo(3);
        assertThat(projection.algorithm()).isEqualTo(SessionReducer.ALGORITHM);
        assertThat(projection.projects(MemoryId.PRIOR_QA)).isTrue();
    }

    @Test
    void aQuestionStaysOpenUntilAnAnswerFollowsIt() {
        SessionProjection projection = this.reducer.reduce(MemoryId.PRIOR_QA, 5, List.of(
                answer(1, "Q: region?"), answer(2, "Q: currency? A: EUR"), answer(3, "Q: currency? A: USD"),
                answer(4, "Q: owner? A:"), answer(5, "Q: region? A: eu-west-1"))).orElseThrow();

        assertThat(projection.open()).containsExactly(new SessionProjection.Open("qa:owner", 4));
        assertThat(projection.shown()).containsExactly(3L, 4L, 5L);
        SessionProjection two = this.reducer.reduce(MemoryId.PRIOR_QA, 4, List.of(
                answer(1, "Q: a? A: 1"), answer(2, "Q: a? A: 2"), answer(3, "Q: later?"), answer(4, "Q: earlier?")))
                .orElseThrow();
        assertThat(two.open()).containsExactly(new SessionProjection.Open("qa:later", 3),
                new SessionProjection.Open("qa:earlier", 4));
    }

    @Test
    void aQuestionAskedAgainKeepsTheAnswerItHad() {
        SessionProjection projection = this.reducer.reduce(MemoryId.PRIOR_QA, 4, List.of(
                answer(1, "Q: region? A: eu-west-1"), answer(2, "Q: region?"), answer(3, "Q: a? A: 1"),
                answer(4, "Q: a? A: 2"))).orElseThrow();

        assertThat(projection.shown()).as("the answer, the question asked again, and the newest a")
                .containsExactly(1L, 2L, 4L);
    }

    @Test
    void anEarlierCompactorsSummaryIsKeptAsItIs() {
        MemoryEntry summary = new MemoryEntry(WORK, 1, MemoryId.PRIOR_QA, BoardCompactor.SUMMARY_TYPE,
                "Compacted 3 earlier prior-qa entries.", BoardCompactor.PRODUCER, Instant.EPOCH, false);

        SessionProjection projection = this.reducer.reduce(MemoryId.PRIOR_QA, 3,
                List.of(summary, answer(2, "Q: a? A: 1"), answer(3, "Q: a? A: 2"))).orElseThrow();

        assertThat(projection.kept()).containsExactly(1L);
        assertThat(projection.shown()).containsExactly(1L, 3L);
    }

    @Test
    void theNarrativeNamesWhatFitsItsBoundAndCountsTheRest() {
        List<MemoryEntry> entries = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            entries.add(answer(i, "Q: question " + (i % 20) + "? A: answer " + i));
        }

        String narrative = new SessionReducer(String::length, 120).reduce(MemoryId.PRIOR_QA, 40, entries)
                .orElseThrow().narrative();

        assertThat(narrative).startsWith(SessionReducer.NARRATIVE_HEADING + " e").endsWith(" more.");
        assertThat(narrative.length()).isLessThanOrEqualTo(120);
        assertThat(new SessionReducer(String::length, 10).reduce(MemoryId.PRIOR_QA, 40, entries).orElseThrow()
                .narrative()).as("not even the heading fits").isEmpty();
    }

    @Test
    void theDigestNamesWhatTheProjectionHoldsButNotTheHeadItCovers() {
        List<MemoryEntry> entries = List.of(answer(1, "Q: a? A: 1"), answer(2, "Q: a? A: 2"));

        String atTwo = this.reducer.reduce(MemoryId.PRIOR_QA, 2, entries).orElseThrow().digest();
        String atNine = this.reducer.reduce(MemoryId.PRIOR_QA, 9, entries).orElseThrow().digest();
        String more = this.reducer.reduce(MemoryId.PRIOR_QA, 3,
                List.of(answer(1, "Q: a? A: 1"), answer(2, "Q: a? A: 2"), answer(3, "Q: b? A: 3"))).orElseThrow()
                .digest();

        assertThat(atNine).isEqualTo(atTwo).hasSize(64);
        assertThat(more).isNotEqualTo(atTwo);
    }

    @Test
    void anEntryOfAnotherSliceHiddenOrPastTheHeadIsRefused() {
        MemoryEntry decision = new MemoryEntry(WORK, 1, MemoryId.DECISIONS, "String", "READY", Producer.agent("readiness"),
                Instant.EPOCH, false);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> this.reducer.reduce(MemoryId.PRIOR_QA, 1, List.of(decision)));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> this.reducer.reduce(MemoryId.PRIOR_QA, 1, List.of(answer(1, "x").asHidden())));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> this.reducer.reduce(MemoryId.PRIOR_QA, 1, List.of(answer(2, "x"))));
        assertThatIllegalArgumentException().isThrownBy(() -> new SessionReducer(String::length, 0));
    }

    private static MemoryEntry answer(long sequence, String text) {
        return new MemoryEntry(WORK, sequence, MemoryId.PRIOR_QA, "String", text, Producer.human(), Instant.EPOCH,
                false);
    }
}
