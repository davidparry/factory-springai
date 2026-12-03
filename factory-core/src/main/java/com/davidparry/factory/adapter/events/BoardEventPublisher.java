package com.davidparry.factory.adapter.events;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.event.ActionExecutionResultEvent;
import com.embabel.agent.api.event.ActionExecutionStartEvent;
import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.ObjectAddedEvent;
import com.embabel.agent.api.event.ObjectBindingEvent;
import com.embabel.agent.api.event.ObjectBoundEvent;
import com.embabel.agent.api.event.AbstractAgentProcessEvent;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.observability.AppMeters;

/**
 * Publishes every object Embabel adds to a run's blackboard, encoded by {@link BoardEventCodec} and
 * keyed by the run's work. A failed send is logged and counted, never thrown: Embabel delivers its
 * events on the run's own thread, and a broker that is down must not stop the run.
 */
public abstract class BoardEventPublisher implements AgenticEventListener {

    static final String IT = "it";

    static final String RUN = "run";

    private static final Logger log = LoggerFactory.getLogger(BoardEventPublisher.class);

    private final String backend;

    private final BoardEventCodec codec;

    private final boolean includePayload;

    private final MeterRegistry registry;

    private final JsonMapper json;

    private final Map<String, String> actions = new ConcurrentHashMap<>();

    protected BoardEventPublisher(String backend, BoardEventCodec codec, boolean includePayload,
            MeterRegistry registry, JsonMapper json) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.includePayload = includePayload;
        this.registry = Objects.requireNonNull(registry, "registry");
        this.json = Objects.requireNonNull(json, "json");
    }

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        if (!(event instanceof AbstractAgentProcessEvent process)
                || !FactoryPass.NAME.equals(process.getAgentProcess().getAgent().getName())) {
            return;
        }
        switch (event) {
            case ActionExecutionStartEvent start -> this.actions.put(start.getProcessId(), start.getAction().getName());
            case ActionExecutionResultEvent result -> this.actions.remove(result.getProcessId());
            case ObjectAddedEvent added -> publish(process, IT, added);
            case ObjectBoundEvent bound -> publish(process, bound.getName(), bound);
            default -> {
            }
        }
    }

    /** Sends one encoded event under {@code key}, the work it belongs to. */
    protected abstract void send(String key, String body);

    private void publish(AbstractAgentProcessEvent process, String slice, ObjectBindingEvent binding) {
        Object value = binding.getValue();
        String action = this.actions.get(process.getProcessId());
        publish(new BoardEvent(BoardEvent.Kind.APPENDED, process.getProcessId(),
                process.getAgentProcess().getObjects().size(), slice, value.getClass().getSimpleName(),
                action == null ? RUN : "action:" + action, process.getTimestamp(), payload(value)));
    }

    /** Sends {@code event} keyed by its work, counting it as sent or failed; a failure is logged, never thrown. */
    public final void publish(BoardEvent event) {
        try {
            send(event.work(), this.codec.encode(event));
            count("sent");
        }
        catch (RuntimeException ex) {
            count("failed");
            log.warn("{} not published to {} ({})", event, this.backend, ex.toString());
        }
    }

    private String payload(Object value) {
        if (!this.includePayload) {
            return null;
        }
        try {
            return this.json.writeValueAsString(value);
        }
        catch (RuntimeException ex) {
            return null;
        }
    }

    private void count(String outcome) {
        this.registry.counter(AppMeters.MEMORY_EVENT, "backend", this.backend, "outcome", outcome).increment();
    }
}
