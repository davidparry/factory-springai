package com.davidparry.factory.adapter.pass;

import java.util.Objects;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.Producer;

/**
 * An answer to the run's questions, kept on its blackboard: one a person gave this run, or one
 * a memory context kept from an earlier run.
 *
 * @param source {@code human}, or {@code context:<id>} for a copy a context held
 */
public record PriorAnswer(String text, String source) {

    static final String PERSON = "human";

    static final String CONTEXT = "context:";

    public PriorAnswer {
        Objects.requireNonNull(text, "text");
        source = source == null || source.isBlank() ? PERSON : source.strip();
    }

    /** An answer a person gave this run. */
    public static PriorAnswer person(String text) {
        return new PriorAnswer(text, PERSON);
    }

    /** The copy of {@code text} that context {@code context} holds. */
    public static PriorAnswer copied(ContextId context, String text) {
        return new PriorAnswer(text, CONTEXT + context.value());
    }

    /** Whether a person gave it to this run, rather than a context holding it. */
    public boolean fromPerson() {
        return PERSON.equals(this.source);
    }

    /** Who put it on the board: a person, or the context it was copied from. */
    public Producer producer() {
        return fromPerson() ? Producer.human() : Producer.source(this.source);
    }

    /** Leaves the text out: it is a person's free text. */
    @Override
    public String toString() {
        return "PriorAnswer[source=" + this.source + "]";
    }
}
