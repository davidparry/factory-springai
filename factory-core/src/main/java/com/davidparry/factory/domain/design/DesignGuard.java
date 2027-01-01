package com.davidparry.factory.domain.design;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.RequirementIds;

/**
 * Checks that the design-components agent's draft covers the requirements: it needs a component,
 * every component must cite a requirement id, and when the board holds requirements every cited id
 * has to appear in that text and every acceptance criterion that text defines, as
 * {@link RequirementIds#covered} reads it, has to be cited by some component. The later design
 * guards check their answers against this draft, so a criterion it covers stays traced through
 * every later output. A draft that breaks a rule fails the attempt as a semantic
 * {@code schema-invalid} failure. Whether a component does what the criterion it cites asks is not
 * checked.
 */
public final class DesignGuard implements OutputGuard<ComponentDraft> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("design-guard");

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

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
        Set<String> cited = new HashSet<>();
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
                cited.add(id.strip());
            }
        }
        List<String> uncited = requirements.map(RequirementIds::covered).orElse(Set.of()).stream()
                .filter(id -> !cited.contains(id)).toList();
        if (!uncited.isEmpty()) {
            throw rejected(String.join(", ", uncited) + (uncited.size() == 1 ? " is" : " are")
                    + " cited by no component; every criterion needs a component that covers it");
        }
        Set<String> options = new HashSet<>(Set.of(ComponentDraft.PRIMARY, ""));
        for (ComponentDraft.Alternative option : output.alternatives()) {
            if (!options.add(option.id())) {
                throw rejected("each alternative needs an id of its own, not \"" + option.id() + "\"");
            }
            verify(option.draft(), board);
        }
        return output;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
