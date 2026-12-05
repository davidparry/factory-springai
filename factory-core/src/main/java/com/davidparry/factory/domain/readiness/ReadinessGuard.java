package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Rules the judge cannot override from the prompt. A READY verdict becomes NEEDS_CLARIFICATION
 * when it cites no acceptance criterion, {@link ReasonCode#READY_WITHOUT_CITATION}, or when the
 * newest requirements on the board hold criteria that contradict each other in a form
 * {@link CriteriaConflicts} reads, {@link ReasonCode#CONTRADICTORY_CRITERIA}. The downgraded
 * verdict lists what it is missing.
 */
public final class ReadinessGuard implements OutputGuard<ReadinessVerdict> {

    static final String CITATION_MISSING = "cited acceptance criterion";

    /** The citation rule alone, for a caller without a board. */
    @Override
    public ReadinessVerdict verify(ReadinessVerdict output) {
        return cited(output).output();
    }

    @Override
    public ReadinessVerdict verify(ReadinessVerdict output, BoardView board) {
        return check(output, board).output();
    }

    @Override
    public Checked<ReadinessVerdict> check(ReadinessVerdict output, BoardView board) {
        Checked<ReadinessVerdict> cited = cited(output);
        if (cited.output().status() != ReadinessStatus.READY) {
            return cited;
        }
        List<MemoryEntry> requirements = board.entries(MemoryId.REQUIREMENTS);
        if (requirements.isEmpty()) {
            return cited;
        }
        return CriteriaConflicts.first(requirements.getLast().payload())
                .map(conflict -> downgrade(output, conflict.question(), ReasonCode.CONTRADICTORY_CRITERIA))
                .orElse(cited);
    }

    private static Checked<ReadinessVerdict> cited(ReadinessVerdict output) {
        Objects.requireNonNull(output, "verdict");
        if (output.status() == ReadinessStatus.READY && output.criteriaChecklist().isEmpty()) {
            return downgrade(output, CITATION_MISSING, ReasonCode.READY_WITHOUT_CITATION);
        }
        return new Checked<>(output, List.of());
    }

    private static Checked<ReadinessVerdict> downgrade(ReadinessVerdict output, String missing, ReasonCode rule) {
        List<String> stillMissing = new ArrayList<>(output.missing());
        if (!stillMissing.contains(missing)) {
            stillMissing.add(missing);
        }
        return new Checked<>(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, output.confidence(),
                stillMissing, output.criteriaChecklist(), output.rationale()), List.of(rule));
    }
}
