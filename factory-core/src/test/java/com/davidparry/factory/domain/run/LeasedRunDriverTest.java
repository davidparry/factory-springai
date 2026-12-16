package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class LeasedRunDriverTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final RunResult WAITING = new RunResult(
            new RunState(RunStatus.WAITING, "awaiting-answers", "readiness", List.of(), 1, 2, 0, 1), 1);

    private final List<String> calls = new ArrayList<>();

    @Test
    void aPassRunsHoldingItsWorksTurnAndReturnsItsResult() {
        PassLocks locks = new RecordingLocks();
        RunDriver runs = request -> {
            this.calls.add("pass " + request.work().value());
            return WAITING;
        };

        RunResult result = new LeasedRunDriver(runs, locks).run(RunRequest.of(WORK));

        assertThat(result).isEqualTo(WAITING);
        assertThat(this.calls).containsExactly("take REQ-1", "pass REQ-1", "give REQ-1");
    }

    @Test
    void aPassThatFailsGivesItsTurnBackAndFails() {
        RunDriver runs = request -> {
            throw new IllegalStateException("the model is down");
        };

        assertThatIllegalStateException()
                .isThrownBy(() -> new LeasedRunDriver(runs, new RecordingLocks()).run(RunRequest.of(WORK)))
                .withMessage("the model is down");
        assertThat(this.calls).containsExactly("take REQ-1", "give REQ-1");
    }

    @Test
    void locksThatHoldNothingRunEachPassAtOnce() {
        RunDriver runs = request -> {
            this.calls.add("pass " + request.work().value());
            return WAITING;
        };

        assertThat(new LeasedRunDriver(runs, PassLocks.none()).run(RunRequest.of(WORK))).isEqualTo(WAITING);
        assertThat(this.calls).containsExactly("pass REQ-1");
    }

    @Test
    void itNeedsADriverAndLocks() {
        assertThatNullPointerException().isThrownBy(() -> new LeasedRunDriver(null, new RecordingLocks()))
                .withMessage("runs");
        assertThatNullPointerException().isThrownBy(() -> new LeasedRunDriver(request -> WAITING, null))
                .withMessage("locks");
    }

    @Test
    void aLeaseBoardIsReservedAndNamedForItsWork() {
        WorkId board = PassLocks.board(WORK);

        assertThat(board.value()).startsWith(PassLocks.PREFIX).isNotEqualTo(PassLocks.board(new WorkId("REQ-2")).value());
        assertThat(PassLocks.board(WORK)).isEqualTo(board);
        assertThat(PassLocks.reserved(board)).isTrue();
        assertThat(PassLocks.reserved(WORK)).isFalse();
        assertThatNullPointerException().isThrownBy(() -> PassLocks.board(null)).withMessage("work");
    }

    private final class RecordingLocks implements PassLocks {

        @Override
        public <T> T withLock(WorkId work, Supplier<T> pass) {
            LeasedRunDriverTest.this.calls.add("take " + work.value());
            try {
                return pass.get();
            }
            finally {
                LeasedRunDriverTest.this.calls.add("give " + work.value());
            }
        }
    }
}
