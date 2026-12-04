package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Connects a run to its memory contexts. At the first start each context's entries are copied onto
 * the board under the producer {@code source:context:<id>}; at completion the promoted slices'
 * entries are added to every context, except entries that were copies to begin with, in one
 * {@link ContextRepository#addEntries} per context so runs completing at once keep each other's
 * entries. Nothing moves between a board and a context any other way. The run's {@link RunDriver}
 * screens the copied answers on every pass, as it does the answers a person gives the run.
 */
public final class ContextRunMemory implements RunMemory {

    static final String PRODUCER_PREFIX = "context:";

    private final ContextRepository repository;

    private final Clock clock;

    private final List<MemoryId> promoteSlices;

    public ContextRunMemory(ContextRepository repository, Clock clock, List<MemoryId> promoteSlices) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.promoteSlices = List.copyOf(promoteSlices);
    }

    public static Producer producerFor(ContextId id) {
        return Producer.source(PRODUCER_PREFIX + id.value());
    }

    public static boolean isCopy(Producer producer) {
        return producer.kind() == Producer.Kind.SOURCE && producer.name().startsWith(PRODUCER_PREFIX);
    }

    /** A context already copied onto this board is not copied again. */
    @Override
    public void started(RunBoard board, List<ContextId> contexts) {
        for (ContextId id : contexts) {
            Producer producer = producerFor(id);
            if (board.hasEntriesFrom(producer)) {
                continue;
            }
            Optional<MemoryContext> context = this.repository.findById(id);
            List<NewEntry> copies = context.map(MemoryContext::entries).orElse(List.of()).stream()
                    .map(entry -> new NewEntry(entry.slice(), entry.type(), entry.payload()))
                    .toList();
            if (!copies.isEmpty()) {
                board.appendAtHead(producer, copies);
            }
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
            this.repository.addEntries(id, learned);
        }
    }
}
