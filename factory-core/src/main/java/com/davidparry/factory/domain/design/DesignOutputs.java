package com.davidparry.factory.domain.design;

import java.util.HashSet;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;

/** What the design guards read from the board: a step's newest successful output, and a draft's ids. */
final class DesignOutputs {

    private DesignOutputs() {
    }

    /** The output of {@code agent}'s newest successful attempt on {@code board}, or null if it has none. */
    static <T> T newest(BoardView board, MemoryCodec codec, AgentId agent, Class<T> type) {
        T found = null;
        String chosen = "";
        for (MemoryEntry entry : board.written(MemoryId.ATTEMPTS)) {
            StepAttempt attempt;
            try {
                attempt = board.decode(entry, StepAttempt.class);
            }
            catch (RuntimeException ex) {
                continue;
            }
            if (attempt.succeeded() && AgentId.ARCHITECTURE_SELECT.value().equals(attempt.agent())) {
                chosen = codec.decode(new MemoryEntry(entry.work(), entry.sequence(), entry.slice(),
                        attempt.outputType(), attempt.output(), entry.producer(), entry.recordedAt(), false),
                        Selection.class).chosen();
            }
            if (!attempt.succeeded() || !agent.value().equals(attempt.agent())
                    || !codec.typeOf(type).equals(attempt.outputType())) {
                continue;
            }
            found = codec.decode(new MemoryEntry(entry.work(), entry.sequence(), entry.slice(),
                    attempt.outputType(), attempt.output(), entry.producer(), entry.recordedAt(), false), type);
            chosen = "";
        }
        // The guards read the option code selected after this draft.
        return found instanceof ComponentDraft draft && !chosen.isEmpty() ? type.cast(draft.chosen(chosen)) : found;
    }

    /** Every requirement id a component of {@code draft} cites. */
    static Set<String> cited(ComponentDraft draft) {
        Set<String> ids = new HashSet<>();
        for (ComponentDraft.Component component : draft.components()) {
            ids.addAll(component.requirementIds());
        }
        return ids;
    }
}
