package com.davidparry.factory.adapter.improvement;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.event.AbstractAgentProcessEvent;
import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgentProcessFinishedEvent;
import com.embabel.agent.api.event.AgentProcessPausedEvent;
import com.embabel.agent.api.event.AgentProcessStuckEvent;
import com.embabel.agent.api.event.AgentProcessWaitingEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.LlmResponseEvent;
import com.embabel.agent.api.event.ProcessKilledEvent;
import com.embabel.agent.core.AgentProcess;
import com.embabel.chat.Message;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.RunStates;
import com.davidparry.factory.adapter.tools.ToolTrace;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.ScreenDecision;
import com.davidparry.factory.domain.run.ScreenListener;

/**
 * Records each pass of a factory run for the improvement loop, from the events Embabel publishes: a
 * pass opens on its first recorded turn, each model reply, tool call and screen decision is a turn,
 * and the pass is left pending when the run waits, pauses or ends. A pass that recorded nothing is
 * discarded. Only {@code factory-pass} processes are recorded, so the improvement agent's own calls
 * can never queue another pass. Prompt text goes to the store, never the log.
 */
public final class ReplayRecorder implements AgenticEventListener, ToolTrace, ScreenListener {

    private static final Logger log = LoggerFactory.getLogger(ReplayRecorder.class);

    private final ImprovementStore store;

    private final ImprovementSignal signal;

    private final RunStates states;

    private final JsonMapper json;

    private final Clock clock;

    private final MeterRegistry meters;

    private final Set<String> agents;

    private final Map<String, UUID> passes = new ConcurrentHashMap<>();

    /** @param agents every pack's agent id; a model call under any other interaction id is the run's */
    public ReplayRecorder(ImprovementStore store, ImprovementSignal signal, RunStates states, JsonMapper json,
            Clock clock, MeterRegistry meters, Set<String> agents) {
        this.store = Objects.requireNonNull(store, "store");
        this.signal = Objects.requireNonNull(signal, "signal");
        this.states = Objects.requireNonNull(states, "states");
        this.json = Objects.requireNonNull(json, "json");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.meters = meters;
        this.agents = Set.copyOf(agents);
    }

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        if (!(event instanceof AbstractAgentProcessEvent process) || !recorded(process.getAgentProcess())) {
            return;
        }
        switch (event) {
            case LlmResponseEvent<?> response -> model(process.getAgentProcess(), response);
            case AgentProcessWaitingEvent waiting -> close(waiting.getAgentProcess());
            case AgentProcessPausedEvent paused -> close(paused.getAgentProcess());
            case AgentProcessStuckEvent stuck -> close(stuck.getAgentProcess());
            case ProcessKilledEvent killed -> close(killed.getAgentProcess());
            case AgentProcessFinishedEvent finished -> close(finished.getAgentProcess());
            default -> {
            }
        }
    }

    @Override
    public void called(String agent, String tool, String input, String raw, String shown) {
        AgentProcess process = AgentProcess.get();
        if (process == null || !recorded(process)) {
            return;
        }
        append(process, new TurnDraft(agent, attempt(process, agent), null, tool, TurnKind.TOOL,
                "input:\n" + empty(input) + "\nraw:\n" + empty(raw) + "\ncapped:\n" + empty(shown)));
    }

    @Override
    public void heard(ScreenDecision decision) {
        AgentProcess process = AgentProcess.get();
        if (process == null || !recorded(process)) {
            return;
        }
        append(process, new TurnDraft(null, null, null, null, TurnKind.SCREEN, "cached: " + decision.cached()
                + "\noutcome: " + decision.outcome() + "\nquestions:\n" + empty(decision.questions()) + "\nscores:\n"
                + empty(decision.scores()) + "\ntext:\n" + empty(decision.text())));
    }

    private void model(AgentProcess process, LlmResponseEvent<?> response) {
        String interaction = response.getRequest().getInteraction().getId();
        String agent = this.agents.contains(interaction) ? interaction : null;
        StringBuilder prompt = new StringBuilder();
        for (Message message : response.getRequest().getMessages()) {
            prompt.append(message.getRole()).append('\n').append(empty(message.getContent())).append("\n\n");
        }
        append(process, new TurnDraft(agent, attempt(process, agent), null,
                response.getRequest().getLlmMetadata().getName(), TurnKind.MODEL,
                "prompt:\n" + prompt + "\nreply:\n" + reply(response.getResponse())));
    }

    private String reply(Object response) {
        if (response instanceof String text) {
            return text;
        }
        try {
            return this.json.writeValueAsString(response);
        }
        catch (RuntimeException ex) {
            return String.valueOf(response);
        }
    }

    private void append(AgentProcess process, TurnDraft turn) {
        try {
            UUID pass = this.passes.computeIfAbsent(process.getId(),
                    id -> this.store.open(new WorkId(id), this.clock.instant()));
            if (pass != null) {
                this.store.append(pass, turn);
            }
        }
        catch (RuntimeException ex) {
            log.warn("A replay turn of run {} was not stored ({})", process.getId(), ex.toString());
        }
    }

    private void close(AgentProcess process) {
        UUID pass = this.passes.remove(process.getId());
        if (pass == null) {
            return;
        }
        try {
            if (this.store.turns(pass).isEmpty()) {
                this.store.discard(pass);
                return;
            }
            RunState state = this.states.of(process);
            String metrics = metrics(state);
            this.store.append(pass, new TurnDraft(null, null, null, null, TurnKind.METRICS, metrics));
            this.store.finish(pass, state.status(), metrics);
            this.signal.wake();
        }
        catch (RuntimeException ex) {
            log.warn("improvement pass {} could not be stored ({})", pass, ex.toString());
        }
    }

    private String metrics(RunState state) {
        StringBuilder out = new StringBuilder();
        out.append("status: ").append(state.status().code()).append('\n');
        out.append("reason: ").append(state.reason()).append('\n');
        out.append("steps: ").append(state.stepsRun()).append('\n');
        out.append("tokens: ").append(state.tokensSpent()).append('\n');
        if (this.meters != null) {
            for (Meter meter : this.meters.getMeters()) {
                if (meter.getId().getName().startsWith("app.ai.")) {
                    out.append(meter.getId().getName()).append('\n');
                }
            }
        }
        return out.toString();
    }

    /** The try a call belongs to: one past the tries {@code agent} has already recorded. */
    private static Integer attempt(AgentProcess process, String agent) {
        if (agent == null) {
            return null;
        }
        return (int) process.objectsOfType(StepAttempt.class).stream().filter(tried -> agent.equals(tried.agent()))
                .count() + 1;
    }

    private static boolean recorded(AgentProcess process) {
        return FactoryPass.NAME.equals(process.getAgent().getName());
    }

    private static String empty(String text) {
        return text == null ? "" : text;
    }
}
