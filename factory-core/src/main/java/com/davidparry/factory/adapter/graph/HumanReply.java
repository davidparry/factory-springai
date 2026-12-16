package com.davidparry.factory.adapter.graph;

import java.util.Objects;

/**
 * What a person did about the wait a run is interrupted at, read from its board: answered the
 * readiness questions, decided the newest request, or let that request expire. The run resumes with
 * it at the interrupt node it waits at, and that node's edges then route from the board, as every
 * edge does. Its checkpoint keeps it as the node's output.
 *
 * @param request the request decided or let expire; empty for an answer
 * @param outcome the decision's outcome; empty unless decided
 * @param sequence the newest sequence on the board of the reply's slice: prior-qa for an answer and
 *        the decisions for a decision; 0 for an expiry
 */
record HumanReply(Kind kind, String request, String outcome, long sequence) {

    HumanReply {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(outcome, "outcome");
    }

    static HumanReply answered(long sequence) {
        return new HumanReply(Kind.ANSWERED, "", "", sequence);
    }

    static HumanReply decided(String request, String outcome, long sequence) {
        return new HumanReply(Kind.DECIDED, request, outcome, sequence);
    }

    static HumanReply expired(String request) {
        return new HumanReply(Kind.EXPIRED, request, "", 0);
    }

    enum Kind {
        ANSWERED, DECIDED, EXPIRED
    }
}
