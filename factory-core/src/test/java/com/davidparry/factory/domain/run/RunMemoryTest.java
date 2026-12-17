package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class RunMemoryTest {

    private static final List<ContextId> BILLING = List.of(new ContextId("product:billing"));

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-1"));

    private final List<String> heard = new ArrayList<>();

    @Test
    void everyMemoryHearsEachEndInListOrder() {
        RunMemory memory = RunMemory.all(List.of(recording("first"), recording("second")));

        memory.started(this.board, BILLING);
        memory.completed(this.board, BILLING);
        memory.finished(this.board, BILLING, RunStatus.FAILED);

        assertThat(this.heard).containsExactly("first started [product:billing]", "second started [product:billing]",
                "first completed [product:billing]", "second completed [product:billing]",
                "first finished failed [product:billing]", "second finished failed [product:billing]");
    }

    @Test
    void aMemoryThatThrowsStopsTheOnesAfterIt() {
        RunMemory failing = new RunMemory() {
            @Override
            public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
                throw new IllegalStateException("store down");
            }
        };
        RunMemory memory = RunMemory.all(List.of(failing, recording("after")));

        assertThatIllegalStateException().isThrownBy(() -> memory.finished(this.board, BILLING, RunStatus.COMPLETED));
        assertThat(this.heard).isEmpty();
    }

    @Test
    void noMemoryDoesNothingAtAnyEnd() {
        RunMemory none = RunMemory.none();

        none.started(this.board, BILLING);
        none.completed(this.board, BILLING);
        none.finished(this.board, BILLING, RunStatus.TERMINATED);

        assertThat(this.board.view().hasEntriesFrom(RunBoard.COORDINATOR)).isFalse();
    }

    private RunMemory recording(String name) {
        return new RunMemory() {
            @Override
            public void started(RunBoard board, List<ContextId> contexts) {
                RunMemoryTest.this.heard.add(name + " started " + contexts);
            }

            @Override
            public void completed(RunBoard board, List<ContextId> contexts) {
                RunMemoryTest.this.heard.add(name + " completed " + contexts);
            }

            @Override
            public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
                RunMemoryTest.this.heard.add(name + " finished " + status.code() + " " + contexts);
            }
        };
    }
}
