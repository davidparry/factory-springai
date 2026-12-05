package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * The status change a {@link RunNotice} publishes when a run waits for answers, completes or
 * escalates. The payload is the work, the status and a reason code, never prompt text; a missing
 * reason is empty. A run waiting for a person also names the request it stops at. A run waiting
 * for answers lists its questions: the short missing items its readiness verdict named, never the
 * requirements, the prompt or the model's rationale.
 *
 * @param request the open request a waiting run stops at, or {@code null}
 * @param questions what a run that started waiting for answers asks in this round, or none
 */
public record StatusNotice(WorkId work, RunStatus status, String reason, Request request, List<String> questions) {

    /** A notice that names no request and asks nothing. */
    public StatusNotice(WorkId work, RunStatus status, String reason) {
        this(work, status, reason, null, List.of());
    }

    /** A notice that asks nothing. */
    public StatusNotice(WorkId work, RunStatus status, String reason, Request request) {
        this(work, status, reason, request, List.of());
    }

    public StatusNotice {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(status, "status");
        reason = reason == null ? "" : reason;
        questions = questions == null ? List.of() : List.copyOf(questions);
    }

    /**
     * The request a waiting run stops at: its id, kind, step and expiry. The link is there only on the
     * notice of the pass that opened the request, and only when its rule names the status topic.
     *
     * @param link the link to the request's page, or {@code null}
     */
    public record Request(String id, String kind, String step, long expiresAtMillis, String link) {

        public Request {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(step, "step");
        }

        /** Leaves the link out: it is a capability. */
        @Override
        public String toString() {
            return "Request[id=%s, kind=%s, step=%s, expiresAtMillis=%d]".formatted(this.id, this.kind, this.step,
                    this.expiresAtMillis);
        }
    }
}
