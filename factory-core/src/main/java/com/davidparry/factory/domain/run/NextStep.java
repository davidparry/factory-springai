package com.davidparry.factory.domain.run;

import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;

/** What the run policy says to do next: run a step, wait, complete the run or escalate it. */
public sealed interface NextStep {

    /** Run an agent on the input the policy chose for this step. */
    record Run<I, O>(StepKey key, AgentId agent, I input, Class<I> inputType, Class<O> outputType)
            implements NextStep {

        public Run {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(agent, "agent");
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(inputType, "inputType");
            Objects.requireNonNull(outputType, "outputType");
        }
    }

    /** Wait for new input: the pass ends as {@link RunStatus#WAITING} with {@code reason}. */
    record Wait(String reason) implements NextStep {
    }

    /** Complete the run: its memory is promoted, then it is recorded COMPLETED and archived. */
    record Complete() implements NextStep {
    }

    /** Hand the run to a person: it stops as {@link RunStatus#ESCALATED} with {@code reason}. */
    record Escalate(String reason) implements NextStep {
    }
}
