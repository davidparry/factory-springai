package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * Why one attempt at a step failed, classified by what a retry can do about it.
 *
 * <p>{@code reason} is a {@link ReasonCode}'s code, or {@code http-<status>}; {@code detail} is a
 * sanitised explanation. Neither may carry prompt or completion text, because both are stored on
 * the board and may be logged.
 */
public sealed interface StepFailure {

    /** A {@link ReasonCode}'s code, or {@code http-<status>}. */
    String reason();

    /** A sanitised explanation, never prompt or completion text; empty when there is none. */
    String detail();

    /** Whether this failure's reason is {@code code}. */
    default boolean is(ReasonCode code) {
        return code.code().equals(reason());
    }

    /** The provider or the network failed; the same request may succeed after a pause. */
    record Transient(String reason, String detail) implements StepFailure {

        public Transient {
            requireReason(reason);
            detail = detail == null ? "" : detail;
        }

        public Transient(ReasonCode reason, String detail) {
            this(reason.code(), detail);
        }
    }

    /** Someone wrote to the board while the step ran; rerunning on the new board can succeed at once. */
    record Conflict(String reason, String detail) implements StepFailure {

        public Conflict {
            requireReason(reason);
            detail = detail == null ? "" : detail;
        }

        public Conflict(ReasonCode reason, String detail) {
            this(reason.code(), detail);
        }
    }

    /** The model answered, but not usably; a retry with a note about what went wrong may fix it. */
    record Semantic(String reason, String detail) implements StepFailure {

        public Semantic {
            requireReason(reason);
            detail = detail == null ? "" : detail;
        }

        public Semantic(ReasonCode reason, String detail) {
            this(reason.code(), detail);
        }
    }

    /** Retrying cannot help: bad credentials, a refused request, a prompt that cannot fit. */
    record Fatal(String reason, String detail) implements StepFailure {

        public Fatal {
            requireReason(reason);
            detail = detail == null ? "" : detail;
        }

        public Fatal(ReasonCode reason, String detail) {
            this(reason.code(), detail);
        }
    }

    /** {@code transient}, {@code conflict}, {@code semantic} or {@code fatal}. */
    default String kind() {
        return switch (this) {
            case Transient t -> "transient";
            case Conflict c -> "conflict";
            case Semantic s -> "semantic";
            case Fatal f -> "fatal";
        };
    }

    /** Rebuilds a failure from a stored {@link #kind()}; an unknown kind reads as fatal. */
    static StepFailure of(String kind, String reason, String detail) {
        return switch (kind == null ? "" : kind) {
            case "transient" -> new Transient(reason, detail);
            case "conflict" -> new Conflict(reason, detail);
            case "semantic" -> new Semantic(reason, detail);
            default -> new Fatal(reason, detail);
        };
    }

    private static void requireReason(String reason) {
        Objects.requireNonNull(reason, "reason");
        if (reason.isBlank()) {
            throw new IllegalArgumentException("A step failure needs a reason code");
        }
    }
}
