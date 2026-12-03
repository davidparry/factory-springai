package com.davidparry.factory.adapter.pass;

import java.util.List;

/**
 * Written once, when a run starts: when it started, for its deadline and its status, and the memory
 * contexts it draws on and adds to when it completes.
 */
public record RunStart(long startedAtMillis, List<String> contexts) {

    public RunStart {
        if (startedAtMillis < 0) {
            throw new IllegalArgumentException("A run starts at a time");
        }
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
    }
}
