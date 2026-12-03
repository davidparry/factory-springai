package com.davidparry.factory.adapter.longterm;

import java.time.Instant;
import java.util.List;

import com.embabel.agent.core.AgentProcess;
import com.embabel.dice.proposition.Proposition;

/** What a completed run offers one of its contexts' long-term memory. */
@FunctionalInterface
public interface Proposer {

    /** The propositions {@code process} offers {@code context}, stated at {@code now} and not yet saved. */
    List<Proposition> propose(AgentProcess process, String context, Instant now);
}
