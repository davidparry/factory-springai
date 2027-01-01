package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Writes a step's verified output to every slice its spec writes and, during a step, the attempt's
 * success record to the attempts slice and the manifest of its memory pack to the memory-packs
 * slice, in one append at the head read before the model was called. A board that moved since that
 * read refuses the whole append.
 */
final class BoardWriter {

    private final AgentSpec<?, ?> spec;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final Producer producer;

    BoardWriter(AgentSpec<?, ?> spec, MemoryStore memory, MemoryCodec codec) {
        this.spec = Objects.requireNonNull(spec, "spec");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.producer = Producer.agent(spec.id().value());
    }

    /** A step's record of success lands in the same append as its output, or neither lands. */
    void write(Object output, WorkId work, long head, AttemptContext attempt) {
        write(output, work, head, attempt, List.of());
    }

    /** The same write, with {@code records} ahead of the output in the same append. */
    void write(Object output, WorkId work, long head, AttemptContext attempt, List<NewEntry> records) {
        if (this.spec.writeMemories().isEmpty() && attempt == null) {
            return;
        }
        String type = this.codec.typeOf(this.spec.outputType());
        String payload = this.codec.encode(output);
        List<NewEntry> entries = new ArrayList<>(records);
        this.spec.writeMemories().forEach(slice -> entries.add(new NewEntry(slice, type, payload)));
        if (attempt != null) {
            entries.addAll(StepAttempt.succeeded(attempt, this.spec.id(), type, payload).entries(this.codec,
                    attempt.report().pack()));
        }
        BoardFence.append(this.memory, work, head, this.producer, entries);
    }
}
