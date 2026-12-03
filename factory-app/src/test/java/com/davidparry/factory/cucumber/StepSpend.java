package com.davidparry.factory.cucumber;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.LlmInvocationEvent;

/**
 * What each step's calls cost, at the prices Embabel put on them. A process records its calls under
 * the agent's name only, so the step comes from each call's interaction id, which is the agent id.
 */
final class StepSpend implements AgenticEventListener {

    private final Map<String, Double> dollars = new ConcurrentHashMap<>();

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        if (event instanceof LlmInvocationEvent invoked) {
            this.dollars.merge(key(invoked.getAgentProcess().getId(), invoked.getInteractionId()),
                    invoked.getInvocation().cost(), Double::sum);
        }
    }

    /** The US dollars {@code step}'s calls cost on the run of {@code work}. */
    double of(String work, String step) {
        return this.dollars.getOrDefault(key(work, step), 0.0);
    }

    private static String key(String work, String step) {
        return work + "|" + step;
    }
}
