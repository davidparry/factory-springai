package com.davidparry.factory.adapter.assurance;

import java.util.List;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.assurance.Assured;
import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.SecurityReviewPolicy;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * What assurance keeps on a run's board, in the {@code governance} slice, which is execution control
 * and is archived with the run: the mark that the run is assured, each judgment and each violation.
 * Security reports and the selection are the outputs of their steps.
 */
public final class AssuranceBoard {

    public static final MemoryId SLICE = MemoryId.GOVERNANCE;

    private AssuranceBoard() {
    }

    public static boolean assured(BoardView board) {
        return board.latest(SLICE, Assured.class).isPresent();
    }

    /** Whether this run accepts a critical proposal without a person; true when the board has no policy. */
    public static boolean autoApprove(BoardView board) {
        return board.latest(SLICE, SecurityReviewPolicy.class).map(SecurityReviewPolicy::autoApprove).orElse(true);
    }

    public static void record(RunBoard board, MemoryCodec codec, Object value) {
        board.appendAtHead(RunBoard.COORDINATOR, List.of(entry(codec, value)));
    }

    static NewEntry entry(MemoryCodec codec, Object value) {
        return codec.entry(SLICE, value);
    }

    /** Everything assurance recorded for the run, oldest first. */
    public static Summary summary(RunBoard board, MemoryCodec codec) {
        BoardView view = board.view();
        return new Summary(assured(view), view.all(SLICE, Judged.class), reports(board, codec),
                outputs(board, codec, Selection.class), view.all(SLICE, Violation.class));
    }

    /**
     * The report a successful security attempt stored. A reply the agent recorded as a
     * {@link SecurityReview} is wrapped with the checkpoint named in the step.
     */
    public static SecurityReport report(RunBoard board, RecordedAttempt recorded) {
        if (SecurityReview.class.getSimpleName().equals(recorded.attempt().outputType())) {
            return SecurityReport.of(checkpoint(recorded.attempt().step()),
                    board.output(recorded, SecurityReview.class));
        }
        return board.output(recorded, SecurityReport.class);
    }

    static List<SecurityReport> reports(RunBoard board, MemoryCodec codec) {
        String report = codec.typeOf(SecurityReport.class);
        String review = codec.typeOf(SecurityReview.class);
        return board.attempts().stream().filter(recorded -> recorded.attempt().succeeded()
                && (report.equals(recorded.attempt().outputType()) || review.equals(recorded.attempt().outputType())))
                .map(recorded -> report(board, recorded)).toList();
    }

    static <T> List<T> outputs(RunBoard board, MemoryCodec codec, Class<T> type) {
        String name = codec.typeOf(type);
        return board.attempts().stream().filter(recorded -> recorded.attempt().succeeded()
                && name.equals(recorded.attempt().outputType())).map((RecordedAttempt recorded) ->
                        board.output(recorded, type)).toList();
    }

    static String checkpoint(String step) {
        String key = step.contains("#") ? step.substring(0, step.indexOf('#')) : step;
        String prefix = AgentId.SECURITY_REVIEW.value() + ".";
        return key.startsWith(prefix) ? key.substring(prefix.length()) : SecurityReport.BASELINE;
    }

    public record Summary(boolean assured, List<Judged> judgments, List<SecurityReport> security,
            List<Selection> selections, List<Violation> violations) {
    }
}
