package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLineage;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Connects a run to its memory contexts. At the first start the entries the {@link CopyPolicy}
 * picks from each context are copied onto the board under the producer {@code source:context:<id>},
 * with a {@link ContextLineage} in the same append that keeps each copy's producer, time and origin;
 * at completion the promoted slices' entries are added to every context the run publishes to, except
 * entries that were copies to begin with, each traced to the board entry it was, in one
 * {@link ContextRepository#addEntries} per context, under that context's lock, so runs completing at
 * once keep each other's entries and an edit checked against the context's version sees them.
 * Nothing moves between a board and a context any other way. The run's {@link RunDriver} screens the
 * copied answers on every pass, as it does the answers a person gives the run.
 */
public final class ContextRunMemory implements RunMemory {

    static final String PRODUCER_PREFIX = "context:";

    private final ContextRepository repository;

    private final ContextLocks locks;

    private final Clock clock;

    private final List<MemoryId> promoteSlices;

    private final CopyPolicy copies;

    public ContextRunMemory(ContextRepository repository, ContextLocks locks, Clock clock,
            List<MemoryId> promoteSlices, CopyPolicy copies) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.promoteSlices = List.copyOf(promoteSlices);
        this.copies = Objects.requireNonNull(copies, "copies");
    }

    public static Producer producerFor(ContextId id) {
        return Producer.source(PRODUCER_PREFIX + id.value());
    }

    public static boolean isCopy(Producer producer) {
        return producer.kind() == Producer.Kind.SOURCE && producer.name().startsWith(PRODUCER_PREFIX);
    }

    /**
     * A context already copied onto this board is not copied again, and what it holds still counts as
     * held for the contexts after it.
     */
    @Override
    public void started(RunBoard board, List<ContextId> contexts) {
        List<ContextEntry> held = new ArrayList<>();
        for (ContextId id : contexts) {
            List<ContextEntry> entries = this.repository.findById(id).map(MemoryContext::entries).orElse(List.of());
            Producer producer = producerFor(id);
            if (!board.hasEntriesFrom(producer)) {
                List<ContextEntry> copied = this.copies.copies(entries, held);
                if (!copied.isEmpty()) {
                    board.copyContext(producer, id, copied);
                }
            }
            held.addAll(entries);
        }
    }

    @Override
    public void completed(RunBoard board, List<ContextId> contexts) {
        if (contexts.isEmpty() || this.promoteSlices.isEmpty()) {
            return;
        }
        long now = this.clock.millis();
        List<ContextEntry> learned = this.promoteSlices.stream()
                .flatMap(slice -> board.written(slice).stream())
                .filter(entry -> !isCopy(entry.producer()))
                .sorted(Comparator.comparingLong(MemoryEntry::sequence))
                .map(entry -> ContextEntry.from(entry, now))
                .toList();
        for (ContextId id : contexts) {
            this.locks.withLock(id, () -> this.repository.addEntries(id, learned));
        }
    }
}
