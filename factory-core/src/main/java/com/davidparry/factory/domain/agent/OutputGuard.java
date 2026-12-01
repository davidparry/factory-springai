package com.davidparry.factory.domain.agent;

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
     * What the connector calls, with the work's board; by default the same check as
     * {@link #verify(Object)}. Override it for rules that depend on what else the board holds, such
     * as the requirements a component draft cites; the board includes slices the prompt never drew.
     */
    default O verify(O output, BoardView board) {
        return verify(output);
    }

    /** A guard that keeps every output unchanged. */
    @SuppressWarnings("unchecked")
    static <O> OutputGuard<O> none() {
        return (OutputGuard<O>) Identity.INSTANCE;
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
