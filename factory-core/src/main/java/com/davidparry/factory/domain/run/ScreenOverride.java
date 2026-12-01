package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Lets a named reviewer overrule the texts on one work that the {@link PromptScreen} still refuses,
 * then runs one pass. The allowance lives in this process, as the screen's verdict cache does. A
 * run escalated by the screen continues when those texts are allowed. Any other final status stays
 * as it was recorded. Rewriting or deleting a memory context is what stops a stored answer from
 * reaching a later run.
 */
public final class ScreenOverride {

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final PromptScreen screen;

    private final RunCoordinator runs;

    public ScreenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunCoordinator runs) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.runs = Objects.requireNonNull(runs, "runs");
    }

    /**
     * Allows every requirements text, person-written answer and decision note on {@code work} that the
     * screen still refuses, then runs one pass. {@code reviewer} is the person who overruled it.
     */
    public RunResult allow(WorkId work, String reviewer) {
        Objects.requireNonNull(work, "work");
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("A reviewer needs a name");
        }
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        if (board.state().isEmpty()) {
            throw new IllegalArgumentException("No run " + work.value());
        }
        board.requirements().ifPresent(this::allowIfRefused);
        for (MemoryEntry answer : board.written(MemoryId.PRIOR_QA)) {
            if (answer.producer().equals(Producer.human()) || ContextRunMemory.isCopy(answer.producer())) {
                allowIfRefused(answer.payload());
            }
        }
        board.decisionNotes().forEach(this::allowIfRefused);
        return this.runs.run(new RunRequest(work, List.of()));
    }

    private void allowIfRefused(String text) {
        if (this.screen.inspect(text).isPresent()) {
            this.screen.allow(text);
        }
    }
}
