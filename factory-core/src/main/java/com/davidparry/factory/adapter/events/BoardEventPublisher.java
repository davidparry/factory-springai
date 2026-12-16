package com.davidparry.factory.adapter.events;

import java.util.List;
import java.util.Objects;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.observability.AppMeters;

/**
 * Publishes every board change to one backend, keyed by work so a backend that orders by key keeps
 * each work's events in order. A send that fails or times out is logged and counted, never thrown:
 * the store has already accepted the write, and a publisher must not make it look refused. The run
 * engine's {@link MemoryId#CHECKPOINTS checkpoints}, each work's {@link MemoryId#PASS_LEASES pass
 * leases}, the factory's index of {@link MemoryId#PENDING_EVALUATION pending evaluations}, and the
 * {@link MemoryId#SESSIONS session directory} are its own bookkeeping and are not published.
 */
public abstract class BoardEventPublisher implements MemoryListener {

    private static final Logger log = LoggerFactory.getLogger(BoardEventPublisher.class);

    private final String backend;

    private final BoardEventCodec codec;

    private final boolean includePayload;

    private final MeterRegistry registry;

    protected BoardEventPublisher(String backend, BoardEventCodec codec, boolean includePayload,
            MeterRegistry registry) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.includePayload = includePayload;
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public void onAppended(List<MemoryEntry> entries) {
        entries.stream().filter(BoardEventPublisher::published)
                .forEach(entry -> publish(BoardEvent.appended(entry, this.includePayload)));
    }

    @Override
    public void onHidden(MemoryEntry entry) {
        if (published(entry)) {
            publish(BoardEvent.hidden(entry));
        }
    }

    private static boolean published(MemoryEntry entry) {
        return !entry.slice().equals(MemoryId.CHECKPOINTS) && !entry.slice().equals(MemoryId.PASS_LEASES)
                && !entry.slice().equals(MemoryId.PENDING_EVALUATION) && !entry.slice().equals(MemoryId.SESSIONS);
    }

    /**
     * Sends one encoded event under its work's key. It returns once the backend has it, and throws
     * when it fails or takes longer than the backend's own short send timeout.
     */
    protected abstract void send(String key, String body);

    private void publish(BoardEvent event) {
        try {
            send(event.work(), this.codec.encode(event));
            count("sent");
        }
        catch (RuntimeException ex) {
            count("failed");
            log.warn("{} not published to {} ({})", event, this.backend, ex.toString());
        }
    }

    private void count(String outcome) {
        this.registry.counter(AppMeters.MEMORY_EVENT, "backend", this.backend, "outcome", outcome).increment();
    }
}
