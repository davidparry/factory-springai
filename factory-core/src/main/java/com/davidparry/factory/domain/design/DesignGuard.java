package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Checks the design-components agent's draft: it needs a component, every component must cite a
 * requirement id, and when the board holds requirements every cited id has to appear in that text.
 * A draft that breaks a rule fails the attempt as a semantic {@code schema-invalid} failure.
 */
public final class DesignGuard implements OutputGuard<ComponentDraft> {

    /** Checks the draft alone: its cited ids are not compared with any requirements. */
    @Override
    public ComponentDraft verify(ComponentDraft output) {
        return verify(output, null);
    }

    /** Checks the draft, comparing its cited ids with the newest requirements on {@code board}. */
    @Override
    public ComponentDraft verify(ComponentDraft output, BoardView board) {
        Objects.requireNonNull(output, "draft");
        if (output.components().isEmpty()) {
            throw rejected("a draft needs a component");
        }
        Optional<String> requirements = board == null ? Optional.empty()
                : board.latest(MemoryId.REQUIREMENTS, String.class);
        for (ComponentDraft.Component component : output.components()) {
            if (component.requirementIds().isEmpty()) {
                throw rejected(component.id() + " cites no requirement");
            }
            if (requirements.isEmpty()) {
                continue;
            }
            for (String id : component.requirementIds()) {
                if (id.isBlank() || !requirements.get().contains(id)) {
                    throw rejected(id + " is not in the requirements");
                }
            }
        }
        return output;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
