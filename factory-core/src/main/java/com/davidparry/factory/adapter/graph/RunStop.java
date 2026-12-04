package com.davidparry.factory.adapter.graph;

import java.util.Objects;

import com.davidparry.factory.domain.run.HumanGate;

/**
 * Ends a pass on the graph in a final status. A node, an interceptor or a hook throws it, the run
 * fails with it, and {@link GraphRunDriver} records the stop it carries. It is how a run stops, not
 * a fault, so it has no stack trace.
 */
final class RunStop extends RuntimeException {

    private final transient HumanGate.Stop stop;

    RunStop(HumanGate.Stop stop) {
        super(Objects.requireNonNull(stop, "stop").status().code() + " " + stop.reason(), null, false, false);
        this.stop = stop;
    }

    HumanGate.Stop stop() {
        return this.stop;
    }
}
