package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.ReadOrder;
import com.davidparry.factory.domain.memory.SessionView;

/**
 * Offers the board entries an agent's reads draw, as a prompt reads the board: the newest visible
 * entry for a latest read, and for an all read every visible entry, or the slice's newest
 * projection and what came after it. Reads come in pack order and each read's entries in its order,
 * newest first unless the pack says otherwise. A blank entry is not offered. Two entries are two
 * records, so the board keeps its repeats.
 */
public final class BoardCandidates implements CandidateSource {

    /** The blank line between two entries. */
    static final int ENTRY_OVERHEAD = 2;

    @Override
    public CandidateOffer offer(MemoryQuery query) {
        List<OfferedCandidate> offered = new ArrayList<>();
        long generation = 0;
        for (MemoryRead read : query.spec().reads()) {
            SessionView.SliceRead drawn = switch (read.mode()) {
                case LATEST -> new SessionView.SliceRead(
                        query.board().latest(query.work(), read.slice()).stream().toList(), 0);
                case ALL -> query.board().read(query.work(), read.slice());
            };
            generation = Math.max(generation, drawn.generation());
            Comparator<MemoryEntry> order = Comparator.comparingLong(MemoryEntry::sequence);
            drawn.entries().stream()
                    .filter(entry -> !entry.payload().isBlank())
                    .sorted(read.order() == ReadOrder.NEWEST_FIRST ? order.reversed() : order)
                    .forEach(entry -> {
                        String text = entry.payload().strip();
                        offered.add(new OfferedCandidate(new ContextCandidate("e" + entry.sequence(),
                                read.slice().value(), text, read.priority(), entry.sequence(),
                                query.estimator().estimate(text) + ENTRY_OVERHEAD), CandidateTraits.board()));
                    });
        }
        return new CandidateOffer(offered, generation);
    }

    @Override
    public boolean keepsRepeats() {
        return true;
    }
}
