package com.davidparry.factory.domain.agent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** The {@code human} rules of every pack, by agent. An agent without rules never asks a person. */
public interface HumanRulebook {

    /** The rules of {@code agent}; none when its pack has no {@code human} block. */
    HumanRules rules(AgentId agent);

    /** Every agent with rules, and its rules. */
    Map<AgentId, HumanRules> all();


    /** {@code rules}, without the agents whose block is empty. */
    static HumanRulebook of(Map<AgentId, HumanRules> rules) {
        Map<AgentId, HumanRules> kept = new LinkedHashMap<>();
        Objects.requireNonNull(rules, "rules").forEach((agent, block) -> {
            if (!block.isEmpty()) {
                kept.put(agent, block);
            }
        });
        Map<AgentId, HumanRules> copy = Map.copyOf(kept);
        return new HumanRulebook() {

            @Override
            public HumanRules rules(AgentId agent) {
                return copy.getOrDefault(agent, HumanRules.none());
            }

            @Override
            public Map<AgentId, HumanRules> all() {
                return copy;
            }
        };
    }

    /** No agent asks a person. */
    static HumanRulebook none() {
        return of(Map.of());
    }
}
