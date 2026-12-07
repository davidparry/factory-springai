package com.davidparry.factory.domain.readiness;

import java.util.List;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * What happens when a requirements verdict is READY. The accepted requirements are kept for the
 * application, in long-term memory and in the requirements file the next stage reads.
 */
public interface RequirementsOutcome {

    /** Records {@code board}'s accepted requirements for {@code contexts} and for the application. */
    void accepted(BoardView board, List<ContextId> contexts);

    /** Records nothing. Tests that drive the graph without a requirements folder use this. */
    static RequirementsOutcome none() {
        return (board, contexts) -> {
        };
    }
}
