package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.Objects;

import com.embabel.agent.core.Blackboard;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.ContextUpdates;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Copies the answers a person gave a run into each memory context the run read, once the run
 * completes, so the next run on that context starts with them. An answer the context holds already
 * is not copied twice.
 */
public final class ContextPromotion {

    private final ContextRepository contexts;

    public ContextPromotion(ContextRepository contexts) {
        this.contexts = Objects.requireNonNull(contexts, "contexts");
    }

    /** Copies the person's answers on {@code board} into every context the run started from. */
    public void promote(Blackboard board) {
        List<String> answers = board.objectsOfType(PriorAnswer.class).stream()
                .filter(PriorAnswer::fromPerson)
                .map(PriorAnswer::text)
                .distinct()
                .toList();
        RunStart start = board.last(RunStart.class);
        if (answers.isEmpty() || start == null) {
            return;
        }
        for (String context : start.contexts()) {
            ContextId id = new ContextId(context);
            ContextUpdates.update(this.contexts, context, stored -> {
                List<String> held = stored.getObjects().stream()
                        .filter(PriorAnswer.class::isInstance)
                        .map(answer -> ((PriorAnswer) answer).text())
                        .toList();
                List<String> missing = answers.stream().filter(answer -> !held.contains(answer)).toList();
                missing.forEach(answer -> stored.addObject(PriorAnswer.copied(id, answer)));
                return !missing.isEmpty();
            });
        }
    }
}
