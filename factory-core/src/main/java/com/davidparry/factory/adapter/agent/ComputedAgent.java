package com.davidparry.factory.adapter.agent;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;

/** An agent whose reply code computes. Its guard and its board write are those of any agent. */
final class ComputedAgent<I, O> implements Agent<I, O> {

    private final AgentSpec<I, O> spec;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final BoardWriter board;

    ComputedAgent(AgentSpec<I, O> spec, MemoryStore memory, MemoryCodec codec) {
        this.spec = spec;
        this.memory = memory;
        this.codec = codec;
        this.board = new BoardWriter(spec, memory, codec);
    }

    @Override
    public AgentId id() {
        return this.spec.id();
    }

    @Override
    public Class<I> inputType() {
        return this.spec.inputType();
    }

    @Override
    public Class<O> outputType() {
        return this.spec.outputType();
    }

    @Override
    public O run(I input, AgentSession session) {
        long head = this.memory.head(session.workId());
        O output = this.spec.guard().check(this.spec.options().computed().apply(input),
                new BoardView(this.memory, this.codec, session.workId())).output();
        this.board.write(output, session.workId(), head, session.attempt());
        return output;
    }
}
