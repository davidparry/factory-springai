package com.davidparry.factory.adapter.pass;

import java.util.Optional;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;

/** Picks the model a step's prompt goes to, for the agent its pack names. */
@FunctionalInterface
public interface StepModels {

    PromptRunner prompt(OperationContext context, AgentPack pack);

    /**
     * The model {@code pack}'s next call would go to, or empty when none of its role's models is
     * free of a cooldown and a spent budget, or the role does not say.
     */
    default Optional<String> available(AgentPack pack) {
        return Optional.empty();
    }
}
