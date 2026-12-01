package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.List;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;

/** Reads a completed run's board and proposes what is worth remembering in a context. */
@FunctionalInterface
public interface Proposer {

    /**
     * The propositions {@code board} offers {@code context}, stated at {@code now} and not yet
     * saved.
     */
    List<Proposition> propose(BoardView board, ContextId context, Instant now);
}
