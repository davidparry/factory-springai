package com.davidparry.factory.adapter.pass;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.embabel.agent.api.tool.ToolCallContext;
import com.embabel.agent.core.Agent;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.AgentProcessRepository;
import com.embabel.agent.core.Blackboard;
import com.embabel.agent.core.Budget;
import com.embabel.agent.core.Context;
import com.embabel.agent.core.EarlyTerminationPolicy;
import com.embabel.agent.core.Identities;
import com.embabel.agent.core.IoBinding;
import com.embabel.agent.core.ProcessOptions;
import com.embabel.agent.core.support.InMemoryBlackboard;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;

/**
 * Runs the factory's pass as Embabel processes named after their work. Starting a run creates its
 * process with the run's budget and limits, binds the requirements, copies in what its memory
 * contexts hold, and runs it on the caller's thread until it ends or waits. A run that exists is
 * returned as it stands, except one the screen escalated, which starts over from its blackboard so
 * an allowed text goes through. An answer resumes a run waiting for answers; resuming a run
 * waiting on a person settles the request with the decision recorded for it, or as expired.
 */
public final class EmbabelRuns implements Runs {

    private final AgentPlatform platform;

    private final AgentProcessRepository processes;

    private final ContextRepository contexts;

    private final PassLimits limits;

    private final Budget budget;

    private final RunStates states;

    private final RunLocks locks;

    private final Clock clock;

    public EmbabelRuns(AgentPlatform platform, AgentProcessRepository processes, ContextRepository contexts,
            PassLimits limits, Budget budget, RunStates states, RunLocks locks, Clock clock) {
        this.platform = Objects.requireNonNull(platform, "platform");
        this.processes = Objects.requireNonNull(processes, "processes");
        this.contexts = Objects.requireNonNull(contexts, "contexts");
        this.limits = Objects.requireNonNull(limits, "limits");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.states = Objects.requireNonNull(states, "states");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public RunResult start(RunRequest request, String requirements) {
        Objects.requireNonNull(request, "request");
        return this.locks.locked(request.work(), () -> {
            AgentProcess existing = this.platform.getAgentProcess(request.work().value());
            if (existing == null) {
                return run(create(request, requirements));
            }
            if (screenEscalation(existing)) {
                return run(restart(existing));
            }
            if (resumable(existing)) {
                return run(existing);
            }
            return this.states.result(existing);
        });
    }

    @Override
    public RunResult answer(WorkId work, String text) {
        Objects.requireNonNull(text, "text");
        return this.locks.locked(work, () -> {
            AgentProcess process = find(work);
            if (RunStates.waitingOn(process).orElse(null) instanceof QuestionsRequest questions) {
                questions.onResponse(QuestionsRequest.Answered.of(questions, text), process);
                return run(process);
            }
            process.addObject(PriorAnswer.person(text));
            this.processes.update(process);
            return this.states.result(process);
        });
    }

    @Override
    public RunResult resume(WorkId work) {
        return this.locks.locked(work, () -> {
            AgentProcess process = find(work);
            return resumable(process) ? run(process) : this.states.result(process);
        });
    }

    @Override
    public Optional<RunState> state(WorkId work) {
        return Optional.ofNullable(this.platform.getAgentProcess(work.value())).map(this.states::of);
    }

    @Override
    public Optional<RunGovernance> governance(WorkId work) {
        return Optional.ofNullable(this.platform.getAgentProcess(work.value()))
                .map(process -> process.last(RunGovernance.class));
    }

    @Override
    public Optional<List<Object>> board(WorkId work) {
        return Optional.ofNullable(this.platform.getAgentProcess(work.value())).map(AgentProcess::getObjects);
    }

    private AgentProcess find(WorkId work) {
        AgentProcess process = this.platform.getAgentProcess(work.value());
        if (process == null) {
            throw new IllegalArgumentException("No run for work " + work);
        }
        return process;
    }

    private RunResult run(AgentProcess process) {
        process.run();
        return this.states.result(process);
    }

    private AgentProcess create(RunRequest request, String requirements) {
        List<String> ids = request.contexts().stream().map(ContextId::value).toList();
        ProcessOptions options = options(request.work()).withContextId(ids.isEmpty() ? null : ids.getFirst());
        if (!request.owner().isBlank()) {
            options = options.withIdentities(new Identities(new RunOwner(request.owner()), null));
        }
        boolean blank = requirements == null || requirements.isBlank();
        AgentProcess process = this.platform.createAgentProcess(agent(), options, Map.of());
        if (!blank) {
            // The platform binds createAgentProcess's bindings without an event, which the board events would miss.
            process.bind(IoBinding.DEFAULT_BINDING, new RequirementsDocument(requirements));
        }
        process.addObject(new RunStart(this.clock.millis(), ids, request.application()));
        if (!request.owner().isBlank() || request.riskTier() != null) {
            process.addObject(new RunGovernance(request.owner(),
                    request.riskTier() == null ? RiskTier.LOW : request.riskTier()));
        }
        for (String id : ids.subList(Math.min(1, ids.size()), ids.size())) {
            Context context = this.contexts.findById(id);
            if (context != null) {
                context.populate(process);
            }
        }
        if (blank) {
            process.addObject(new Stage.Escalated("no-requirements"));
        }
        return process;
    }

    /**
     * A new process for a screen-escalated run, back at the screen, on a fresh blackboard holding
     * what the old one held but its stages and outcome: a copy would remember the goal the run reached.
     */
    private AgentProcess restart(AgentProcess old) {
        Blackboard fresh = new InMemoryBlackboard();
        for (Object entry : old.getObjects()) {
            if (!(entry instanceof Stage) && !(entry instanceof Outcome)) {
                fresh.addObject(entry);
            }
        }
        fresh.addObject(new Stage.Screening(1));
        return this.platform.createAgentProcess(agent(), options(new WorkId(old.getId())).withBlackboard(fresh),
                Map.of());
    }

    private ProcessOptions options(WorkId work) {
        List<EarlyTerminationPolicy> policies = new ArrayList<>();
        policies.add(this.budget.earlyTerminationPolicy());
        policies.addAll(this.limits.policies());
        return new ProcessOptions()
                .withToolCallContext(ToolCallContext.of(Map.of(WorkIdProcessIds.WORK, work.value())))
                .withBudget(this.budget)
                .withAdditionalEarlyTerminationPolicy(
                        EarlyTerminationPolicy.firstOf(policies.toArray(EarlyTerminationPolicy[]::new)));
    }

    private Agent agent() {
        return this.platform.agents().stream()
                .filter(agent -> FactoryPass.NAME.equals(agent.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The " + FactoryPass.NAME + " agent is not deployed"));
    }

    /** A run waiting on a person goes on once they have decided, or the request has expired. */
    private boolean resumable(AgentProcess process) {
        return switch (process.getStatus()) {
            case NOT_STARTED, RUNNING -> true;
            case WAITING, PAUSED -> RunStates.waitingOn(process)
                    .map(awaitable -> awaitable instanceof PersonRequest request
                            && request.settle(process, this.clock.millis()))
                    .orElse(true);
            default -> false;
        };
    }

    /** A screen refusal can be driven again once its texts are allowed. Every other end stays. */
    private boolean screenEscalation(AgentProcess process) {
        RunState state = this.states.of(process);
        return state.status() == RunStatus.ESCALATED && ReasonCode.of(state.reason()).filter(reason ->
                reason == ReasonCode.PROMPT_INJECTION || reason == ReasonCode.HARMFUL_REQUEST
                        || reason == ReasonCode.OUT_OF_SCOPE || reason == ReasonCode.SCREEN_UNAVAILABLE)
                .isPresent();
    }
}
