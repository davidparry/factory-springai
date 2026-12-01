package com.davidparry.factory.observability;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import io.micrometer.core.instrument.MeterRegistry;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Counts board writes by step and outcome, one count per append, hide or refused write.
 *
 * <p>The step is the agent id for agents and the producer kind for anyone else, because source
 * names are open-ended. A hide carries no producer, so its step is {@code hide}. Work ids and
 * payloads never become tags.
 */
public class MeteredMemoryListener implements MemoryListener {

    static final String HIDE_STEP = "hide";

    private final MeterRegistry registry;

    public MeteredMemoryListener(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public void onAppended(List<MemoryEntry> entries) {
        if (!entries.isEmpty()) {
            count(step(entries.getFirst().producer()), "appended");
        }
    }

    @Override
    public void onHidden(MemoryEntry entry) {
        count(HIDE_STEP, "hidden");
    }

    @Override
    public void onConflict(MemoryConflictException conflict) {
        count(conflict.producer().map(MeteredMemoryListener::step).orElse(HIDE_STEP), "conflict");
    }

    private void count(String step, String outcome) {
        this.registry.counter(AppMeters.MEMORY_WRITE, "step", step, "outcome", outcome).increment();
    }

    static String step(Producer producer) {
        if (producer.kind() == Producer.Kind.AGENT) {
            return producer.name();
        }
        return producer.kind().name().toLowerCase(Locale.ROOT);
    }
}
