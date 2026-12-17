package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.memory.BoardView;

/**
 * Code-enforced filter after the model returns a typed result. The judge cannot override these
 * rules from the prompt.
 */
@FunctionalInterface
public interface OutputGuard<O> {

    /**
     * Returns the output to keep, corrected where a rule demands, or throws a
     * {@link StepFailureException} when a rule rejects it.
     */
    O verify(O output);

    /**
     * The same check as {@link #verify(Object)} by default, with the work's board. Override it for
     * rules that depend on what else the board holds, such as the requirements a component draft
     * cites; the board includes slices the prompt never drew.
     */
    default O verify(O output, BoardView board) {
        return verify(output);
    }

    /**
     * What the connector calls: {@link #verify(Object, BoardView)}, and the rules that corrected the
     * output on the way, so they can be counted. By default none did. A guard that corrects an
     * output overrides this to name its rules.
     */
    default Checked<O> check(O output, BoardView board) {
        return new Checked<>(verify(output, board), List.of());
    }

    /**
     * The checks this guard enforces, which a pack's {@code required-checks} and a profile's rules
     * name to bind themselves to it. By default none.
     */
    default Set<CheckId> checks() {
        return Set.of();
    }

    /** A guard that keeps every output unchanged. */
    @SuppressWarnings("unchecked")
    static <O> OutputGuard<O> none() {
        return (OutputGuard<O>) Identity.INSTANCE;
    }

    /** The output a guard kept, and the rules that changed it, in the order they fired. */
    record Checked<O>(O output, List<ReasonCode> corrections) {

        public Checked {
            Objects.requireNonNull(output, "output");
            corrections = List.copyOf(corrections);
        }
    }

    /** The guard {@link OutputGuard#none()} returns. */
    final class Identity implements OutputGuard<Object> {

        private static final Identity INSTANCE = new Identity();

        @Override
        public Object verify(Object output) {
            return output;
        }
    }
}
