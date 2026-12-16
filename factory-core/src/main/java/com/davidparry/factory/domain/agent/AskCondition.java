package com.davidparry.factory.domain.agent;

import java.util.Objects;
import java.util.Set;

/**
 * When a rule in a pack's {@code human} block asks a person. {@link Always} and {@link Output}
 * review a successful try; {@link Confirm} asks before design; {@link Failed} and {@link Tries}
 * decide on a failure.
 */
public sealed interface AskCondition {

    /** The failure kinds a {@link Tries} rule may count. */
    Set<String> COUNTABLE = Set.of("semantic", "transient");

    /** The side the condition asks on. */
    AskKind kind();

    /** {@code always}, {@code output}, {@code confirm}, {@code failed} or {@code tries}, as a pack writes it. */
    String code();

    /** After every successful try. */
    record Always() implements AskCondition {

        @Override
        public AskKind kind() {
            return AskKind.REVIEW;
        }

        @Override
        public String code() {
            return "always";
        }
    }

    /**
     * After a successful try whose output matches {@code schema}, a JSON Schema the loader compiled
     * into {@code check}.
     */
    record Output(String schema, OutputCheck check) implements AskCondition {

        public Output {
            Objects.requireNonNull(schema, "schema");
            Objects.requireNonNull(check, "check");
        }

        @Override
        public AskKind kind() {
            return AskKind.REVIEW;
        }

        @Override
        public String code() {
            return "output";
        }
    }

    /**
     * Before the first design step, on the asks the catalog step recorded in the spec catalog: design
     * does not start from them until a person confirms them. It is not checked after a try.
     */
    record Confirm() implements AskCondition {

        @Override
        public AskKind kind() {
            return AskKind.REVIEW;
        }

        @Override
        public String code() {
            return "confirm";
        }
    }

    /**
     * Where the step would otherwise end the run: failed, or escalated after failures in a row. For
     * readiness, also running out of clarification rounds.
     */
    record Failed() implements AskCondition {

        @Override
        public AskKind kind() {
            return AskKind.FAILURE;
        }

        @Override
        public String code() {
            return "failed";
        }
    }

    /**
     * On the {@code tries}-th failed try in a row since the last success or decision, counting only
     * failures of {@code kinds}. The step gets those tries whatever the global retry settings say.
     */
    record Tries(int tries, Set<String> kinds) implements AskCondition {

        public Tries {
            if (tries < 1) {
                throw new IllegalArgumentException("A tries rule needs at least 1 try, not " + tries);
            }
            kinds = kinds == null || kinds.isEmpty() ? COUNTABLE : Set.copyOf(kinds);
            if (!COUNTABLE.containsAll(kinds)) {
                throw new IllegalArgumentException("A tries rule counts only semantic and transient failures, not "
                        + kinds);
            }
        }

        @Override
        public AskKind kind() {
            return AskKind.FAILURE;
        }

        @Override
        public String code() {
            return "tries";
        }
    }
}
