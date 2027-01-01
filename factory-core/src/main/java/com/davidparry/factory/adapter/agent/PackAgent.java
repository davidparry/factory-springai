package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.springframework.ai.converter.BeanOutputConverter;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The {@link Agent} an agent pack describes, on Spring AI's {@code ChatClient}: it reads the board's
 * head, has the agent's models answer, verifies the answer, writes the gated memories and then
 * reports each rule of the output guard that corrected the answer, and the output it kept. An
 * answer the output guard refuses is reported as a guardrail violation under the guard's rule.
 * {@link AgentRequests} builds each call, {@link ModelFailover} moves it between the agent's models,
 * {@link ReplyParser} reads the reply and {@link BoardWriter} records it.
 *
 * <p>The board's head is read before the memories are drawn and the write is made at that head, so
 * if anyone writes to the work while the model is thinking, the whole write is refused with a
 * {@code MemoryConflictException} instead of landing on a board the model never saw.
 */
public final class PackAgent<I, O> implements Agent<I, O> {

    private final AgentSpec<I, O> spec;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final ModelFailover<O> failover;

    private final BoardWriter board;

    private final AgentObserver observer;

    private volatile OutputGate gate = OutputGate.OPEN;

    /** {@code candidates} are the agent's models in its configured order, the primary first. */
    public PackAgent(AgentSpec<I, O> spec, List<ModelCandidate> candidates, MemoryStore memory, MemoryCodec codec,
            JsonMapper json, AgentRuntime runtime) {
        this(spec, candidates, memory, codec, json, runtime, SpecTools.NONE);
    }

    /** {@code specTools} are attached on a readiness pass after that work's repositories are checked out. */
    PackAgent(AgentSpec<I, O> spec, List<ModelCandidate> candidates, MemoryStore memory, MemoryCodec codec,
            JsonMapper json, AgentRuntime runtime, SpecTools specTools) {
        this.spec = Objects.requireNonNull(spec, "spec");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        Objects.requireNonNull(runtime, "runtime");
        this.observer = runtime.observer();
        BeanOutputConverter<O> converter = spec.outputType().equals(String.class) ? null
                : new BeanOutputConverter<>(spec.outputType());
        ReplyParser<O> parser = new ReplyParser<>(spec, converter, json, runtime.observer());
        this.failover = new ModelFailover<>(spec, candidates,
                new AgentRequests<>(spec, new SessionView(memory, codec), runtime.composer(), parser.converter(),
                        runtime.observer(), specTools, runtime.screen()),
                parser, runtime);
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
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(session, "session");
        WorkId work = session.workId();
        long head = this.memory.head(work);
        boolean nested = Replay.nest(this.spec.id().value());
        try {
            AttemptContext attempt = session.attempt();
            if (attempt != null) {
                Replay.attempt(attempt.number());
            }
            Replay.pack(this.spec.composedSystemPrompt());
            String task = this.spec.userMessage().apply(input);
            Guarded<O> first = guarded(input, task, session, head);
            OutputGate.Passed<O> passed = this.gate.pass(this.spec, task, session, first.checked().output(),
                    again -> guarded(input, again, session, head).checked().output());
            if (!this.spec.options().factoryRecords()) {
                this.board.write(passed.output(), work, head, session.attempt(), passed.records());
            }
            first.checked().corrections()
                    .forEach(rule -> this.observer.outputCorrected(this.spec.id(), first.model(), rule));
            this.observer.outputVerified(this.spec.id(), first.model(), passed.output());
            return passed.output();
        }
        finally {
            Replay.unnest(nested);
        }
    }

    /** Has the gate judge this agent's outputs from now on. */
    PackAgent<I, O> gated(OutputGate gate) {
        this.gate = gate;
        return this;
    }

    private Guarded<O> guarded(I input, String task, AgentSession session, long head) {
        BiConsumer<I, O> check = this.spec.options().evidenceCheck();
        ModelFailover.Answer<O> answer = this.failover.answer(task, session, head, check == null ? null : output -> {
            verifyMcp(session);
            try {
                check.accept(input, output);
            }
            catch (IllegalArgumentException rejected) {
                throw new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                        rejected.getMessage()));
            }
        });
        verifyMcp(session);
        try {
            return new Guarded<>(this.spec.guard().check(answer.output(),
                    new BoardView(this.memory, this.codec, session.workId())), answer.model());
        }
        catch (StepFailureException refused) {
            ReasonCode.of(refused.failure().reason())
                    .ifPresent(rule -> this.observer.guardrailViolated(this.spec.id(), answer.model(), rule));
            throw refused;
        }
    }

    private record Guarded<O>(OutputGuard.Checked<O> checked, String model) {
    }

    /**
     * An attempt that made an MCP call and is short one matching agent fails the step. An agent
     * that made no MCP call is already verified. The output guard is unchanged.
     */
    private static void verifyMcp(AgentSession session) {
        AttemptContext attempt = session.attempt();
        if (attempt != null && !attempt.report().mcpVerified()) {
            throw new StepFailureException(new StepFailure.Fatal(ReasonCode.MCP_UNVERIFIED,
                    "an MCP tool call did not carry this agent"));
        }
    }

    /** The agent's models in the order the router would try them now for {@code taskInput}. */
    List<ModelCandidate> order(String taskInput) {
        return this.failover.order(taskInput);
    }
}
