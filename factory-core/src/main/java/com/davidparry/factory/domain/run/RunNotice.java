package com.davidparry.factory.domain.run;

/**
 * Publishes a run's status when it waits for answers, completes or escalates. The local default
 * keeps each notice in the process; any other messages backend publishes it to one topic.
 */
public interface RunNotice {

    /** Publishes one status change. */
    void publish(StatusNotice notice);

    /** A notice that publishes nothing. */
    static RunNotice none() {
        return notice -> {
        };
    }
}
