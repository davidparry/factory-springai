package com.davidparry.factory.adapter.pass;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.agent.api.event.AbstractAgentProcessEvent;
import com.embabel.agent.api.event.AgentProcessCompletedEvent;
import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgentProcessWaitingEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.core.AgentProcess;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.StatusNotice;

/**
 * What the factory does when a run reaches a point someone should hear about: when it starts waiting
 * for a person it sends the request's link and publishes the wait; when it completes it archives the
 * run, copies the person's answers into its memory contexts, leaves what it learned in long-term
 * memory, and publishes the outcome. A failure here is logged and never fails the run.
 */
public final class PassEvents implements AgenticEventListener {

    private static final Logger log = LoggerFactory.getLogger(PassEvents.class);

    private final RunStates states;

    private final HumanDesk desk;

    private final RunNotice notice;

    private final RunArchive archive;

    private final ContextPromotion promotion;

    private final RunLearning learning;

    private final JsonMapper json;

    public PassEvents(RunStates states, HumanDesk desk, RunNotice notice, RunArchive archive,
            ContextPromotion promotion, RunLearning learning, JsonMapper json) {
        this.states = Objects.requireNonNull(states, "states");
        this.desk = Objects.requireNonNull(desk, "desk");
        this.notice = Objects.requireNonNull(notice, "notice");
        this.archive = Objects.requireNonNull(archive, "archive");
        this.promotion = Objects.requireNonNull(promotion, "promotion");
        this.learning = Objects.requireNonNull(learning, "learning");
        this.json = Objects.requireNonNull(json, "json");
    }

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        if (!(event instanceof AbstractAgentProcessEvent processEvent)
                || !FactoryPass.NAME.equals(processEvent.getAgentProcess().getAgent().getName())) {
            return;
        }
        AgentProcess process = processEvent.getAgentProcess();
        try {
            switch (event) {
                case AgentProcessWaitingEvent waiting -> waited(process);
                case AgentProcessCompletedEvent completed -> completed(process);
                default -> {
                }
            }
        }
        catch (RuntimeException ex) {
            log.warn("Could not report run {} at {}: {}", process.getId(), event.getClass().getSimpleName(),
                    ex.toString());
        }
    }

    private void waited(AgentProcess process) {
        WorkId work = new WorkId(process.getId());
        Optional<StatusNotice.Request> request = this.desk.waiting(process);
        RunState state = this.states.of(process);
        this.notice.publish(new StatusNotice(work, RunStatus.WAITING, state.reason(), request.orElse(null)));
    }

    private void completed(AgentProcess process) {
        WorkId work = new WorkId(process.getId());
        RunState state = this.states.of(process);
        if (state.status() == RunStatus.COMPLETED) {
            this.promotion.promote(process);
            this.archive.store(work, summary(process, state));
            learn(process);
        }
        if (state.status() == RunStatus.COMPLETED || state.status() == RunStatus.ESCALATED) {
            this.notice.publish(new StatusNotice(work, state.status(), state.reason()));
        }
    }

    /** Long-term memory is the last thing a completion writes, so a backend that fails there keeps the rest. */
    private void learn(AgentProcess process) {
        try {
            this.learning.learned(process);
        }
        catch (RuntimeException ex) {
            log.warn("Could not leave run {} in long-term memory: {}", process.getId(), ex.toString());
        }
    }

    /** The run as JSON: its outcome and every object it still sees, by type, oldest first. */
    String summary(AgentProcess process, RunState state) {
        ObjectNode root = this.json.createObjectNode();
        root.put("work", process.getId());
        root.put("status", state.status().name());
        root.put("reason", state.reason());
        root.put("steps", state.stepsRun());
        root.put("tokens", state.tokensSpent());
        ArrayNode objects = root.putArray("objects");
        for (Object object : process.getObjects()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("type", object.getClass().getSimpleName());
            entry.put("value", object);
            objects.addPOJO(entry);
        }
        return this.json.writeValueAsString(root);
    }
}
