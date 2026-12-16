package com.davidparry.factory.domain.run;

import java.time.Clock;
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
 * records who did on the work's board as a {@link ScreenAllowance}, then runs one pass. The
 * reviewer's name comes from the caller: the admin API passes the person its token names. The
 * allowance lives in this process, as the screen's verdict cache does. A run escalated by the screen
 * continues when those texts are allowed. Any other final status stays as it was recorded.
 * Rewriting or deleting a memory context is what stops a stored answer from reaching a later run.
 */
public final class ScreenOverride {

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final PromptScreen screen;

    private final RunDriver runs;

    private final Clock clock;

    public ScreenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs, Clock clock) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.runs = Objects.requireNonNull(runs, "runs");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Allows every requirements text, person-written answer and decision note on {@code work} that the
     * screen still refuses, records that {@code reviewer} did, then runs one pass.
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
        int allowed = board.requirements().map(this::allowIfRefused).orElse(0);
        for (MemoryEntry answer : board.written(MemoryId.PRIOR_QA)) {
            if (answer.producer().equals(Producer.human()) || ContextRunMemory.isCopy(answer.producer())) {
                allowed += allowIfRefused(answer.payload());
            }
        }
        for (String note : board.decisionNotes()) {
            allowed += allowIfRefused(note);
        }
        board.record(new ScreenAllowance(HumanLink.person(reviewer.strip()), allowed, this.clock.millis()));
        return this.runs.run(new RunRequest(work, List.of()));
    }

    /** One when the screen refused {@code text} and now allows it, otherwise none. */
    private int allowIfRefused(String text) {
        if (this.screen.inspect(text).isPresent()) {
            this.screen.allow(text);
            return 1;
        }
        return 0;
    }
}
