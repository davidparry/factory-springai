package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoardMemoryJobsTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final List<ContextId> BILLING = List.of(new ContextId("product:billing"));

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC);

    private final MemoryCodec codec = JsonFixtures.codec();

    private final List<String> appends = new ArrayList<>();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock) {
        @Override
        public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
            BoardMemoryJobsTest.this.appends.add(work.value() + " " + entries.stream().map(NewEntry::slice).toList());
            return super.append(work, expectedHead, producer, entries);
        }
    };

    private final BoardMemoryJobs jobs = new BoardMemoryJobs(this.memory, this.codec, this.clock);

    @Test
    void anEndIsIndexedFirstThenRecordedWithItsJobInOneAppend() {
        RunBoard board = board();
        RunState ended = ended(RunStatus.FAILED);

        this.jobs.recordEnd(board, ended, BILLING);

        assertThat(this.appends).containsExactly("factory-memory-jobs [memory-jobs]", "REQ-1 [run-status, memory-jobs]");
        assertThat(this.jobs.indexed()).containsExactly(new BoardMemoryJobs.Indexed(1, WORK));
        assertThat(board.state()).contains(ended);
        assertThat(this.jobs.pending(WORK)).containsExactly(
                new BoardMemoryJobs.Pending(2, new MemoryJob(RunStatus.FAILED, List.of("product:billing"), 2_000)));
        assertThat(this.memory.history(WORK)).extracting(MemoryEntry::producer).containsOnly(RunBoard.COORDINATOR);
    }

    @Test
    void aJobMarkedDoneIsNoLongerPendingAndOneGivenUpKeepsWhy() {
        RunBoard board = board();
        this.jobs.recordEnd(board, ended(RunStatus.ESCALATED), BILLING);
        this.jobs.recordEnd(board, ended(RunStatus.COMPLETED), List.of());
        List<BoardMemoryJobs.Pending> pending = this.jobs.pending(WORK);

        this.jobs.done(WORK, pending.getFirst().sequence(), null);
        assertThat(this.jobs.pending(WORK)).extracting(BoardMemoryJobs.Pending::sequence)
                .containsExactly(pending.getLast().sequence());

        this.jobs.done(WORK, pending.getLast().sequence(), "java.lang.IllegalStateException: store down");
        assertThat(this.jobs.pending(WORK)).isEmpty();
        List<MemoryJobDone> marks = this.memory.visible(WORK, MemoryId.MEMORY_JOBS).stream()
                .filter(entry -> entry.type().equals(this.codec.typeOf(MemoryJobDone.class)))
                .map(entry -> this.codec.decode(entry, MemoryJobDone.class))
                .toList();
        assertThat(marks).containsExactly(new MemoryJobDone(pending.getFirst().sequence(), null, this.clock.millis()),
                new MemoryJobDone(pending.getLast().sequence(), "java.lang.IllegalStateException: store down",
                        this.clock.millis()));
        assertThat(this.memory.history(WORK).getLast().producer()).isEqualTo(BoardMemoryJobs.PRODUCER);
    }

    @Test
    void aClearedIndexEntryIsGoneAndClearingItAgainChangesNothing() {
        this.jobs.recordEnd(board(), ended(RunStatus.TERMINATED), BILLING);
        this.jobs.recordEnd(new RunBoard(this.memory, this.codec, new WorkId("REQ-2")), ended(RunStatus.FAILED), BILLING);
        BoardMemoryJobs.Indexed first = this.jobs.indexed().getFirst();

        this.jobs.clear(first);
        this.jobs.clear(first);

        assertThat(this.jobs.indexed()).extracting(BoardMemoryJobs.Indexed::work).containsExactly(new WorkId("REQ-2"));
    }

    @Test
    void anIndexWriteThatConflictsIsTriedAgainAndOneThatKeepsConflictingWritesNoEnd() {
        AtomicInteger conflicts = new AtomicInteger(1);
        AtomicInteger tries = new AtomicInteger();
        InMemoryMemoryStore busy = new InMemoryMemoryStore(this.clock) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
                if (work.equals(BoardMemoryJobs.WORK)) {
                    tries.incrementAndGet();
                    if (conflicts.getAndDecrement() > 0) {
                        throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
                    }
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };
        BoardMemoryJobs retrying = new BoardMemoryJobs(busy, this.codec, this.clock);
        RunBoard board = new RunBoard(busy, this.codec, WORK);

        retrying.recordEnd(board, ended(RunStatus.FAILED), BILLING);
        assertThat(tries).hasValue(2);
        assertThat(retrying.indexed()).hasSize(1);

        conflicts.set(BoardMemoryJobs.TRIES);
        tries.set(0);
        RunBoard other = new RunBoard(busy, this.codec, new WorkId("REQ-2"));
        assertThatThrownBy(() -> retrying.recordEnd(other, ended(RunStatus.FAILED), BILLING))
                .isInstanceOf(MemoryConflictException.class);
        assertThat(tries).hasValue(BoardMemoryJobs.TRIES);
        assertThat(other.state()).as("an end the index does not name is not written").isEmpty();
    }

    @Test
    void onlyTheIndexIsReserved() {
        assertThat(BoardMemoryJobs.reserved(BoardMemoryJobs.WORK)).isTrue();
        assertThat(BoardMemoryJobs.reserved(WORK)).isFalse();
    }

    @Test
    void noJobsRecordTheEndAlone() {
        RunBoard board = board();

        MemoryJobs.none().recordEnd(board, ended(RunStatus.COMPLETED), BILLING);

        assertThat(board.state()).contains(ended(RunStatus.COMPLETED));
        assertThat(this.memory.visible(WORK, MemoryId.MEMORY_JOBS)).isEmpty();
        assertThat(this.memory.history(BoardMemoryJobs.WORK)).isEmpty();
    }

    private RunBoard board() {
        return new RunBoard(this.memory, this.codec, WORK);
    }

    private static RunState ended(RunStatus status) {
        return new RunState(status, null, null, List.of("product:billing"), 1_000, 2_000, 0, 1);
    }
}
