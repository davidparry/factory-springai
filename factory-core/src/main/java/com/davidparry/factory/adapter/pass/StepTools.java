package com.davidparry.factory.adapter.pass;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;

import com.davidparry.factory.domain.agent.StepFailure;

/** Gives a step's prompt the tools {@code pack} lists, with the checks on how the model calls them. */
@FunctionalInterface
public interface StepTools {

    Equipped equip(PromptRunner runner, AgentPack pack, OperationContext context);

    /**
     * A prompt with its tools.
     *
     * @param shortfall once the model has answered, the failure when a pack tool ran fewer times than
     *        the pack requires
     */
    record Equipped(PromptRunner runner, Supplier<Optional<StepFailure>> shortfall) {

        public Equipped {
            Objects.requireNonNull(runner, "runner");
            Objects.requireNonNull(shortfall, "shortfall");
        }
    }
}
