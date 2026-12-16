package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * What {@link ReadinessCanary} hears from the factory's own agent calls: which models have answered
 * and when the last one did, and which models' guardrail refusals spiked. {@link CanarySettings#spike()}
 * refusals on one model within {@link CanarySettings#spikeWindow()}, schema failures among them, mark
 * it until the canary takes the mark. The canary's own calls go to an observer of their own, so they
 * are not heard here.
 */
public final class CanarySignals implements AgentObserver {

    private final Clock clock;

    private final int spike;

    private final Duration window;

    private final Set<String> used = new HashSet<>();

    private final Map<String, Deque<Instant>> refusals = new HashMap<>();

    private final Set<String> spiked = new HashSet<>();

    private Instant lastCall;

    public CanarySignals(Clock clock, CanarySettings settings) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.spike = settings.spike();
        this.window = settings.spikeWindow();
        this.lastCall = clock.instant();
    }

    @Override
    public synchronized void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
        this.used.add(model);
        this.lastCall = this.clock.instant();
    }

    @Override
    public synchronized void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
        Instant now = this.clock.instant();
        Deque<Instant> seen = this.refusals.computeIfAbsent(model, key -> new ArrayDeque<>());
        seen.addLast(now);
        while (!seen.peekFirst().isAfter(now.minus(this.window))) {
            seen.removeFirst();
        }
        if (seen.size() >= this.spike) {
            this.spiked.add(model);
            seen.clear();
        }
    }

    /** Whether the factory has called {@code model} since it started. */
    public synchronized boolean used(String model) {
        return this.used.contains(model);
    }

    /** Whether {@code model}'s refusals spiked since the last time this was asked; asking clears the mark. */
    public synchronized boolean takeSpike(String model) {
        return this.spiked.remove(model);
    }

    /** Whether no model has answered for {@code idleAfter} before {@code now}. */
    public synchronized boolean idle(Instant now, Duration idleAfter) {
        return !now.isBefore(this.lastCall.plus(idleAfter));
    }
}
