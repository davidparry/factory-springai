package com.davidparry.factory.adapter.pass;

import java.util.List;

/**
 * Written once, when a run starts: when it started, for its deadline and its status, the memory
 * contexts it draws on and adds to when it completes, and the application it surveys. The
 * application is a local directory or a public git URL, and empty when the run names none.
 */
public record RunStart(long startedAtMillis, List<String> contexts, String application) {

    /** A start that names no application. */
    public RunStart(long startedAtMillis, List<String> contexts) {
        this(startedAtMillis, contexts, "");
    }

    public RunStart {
        if (startedAtMillis < 0) {
            throw new IllegalArgumentException("A run starts at a time");
        }
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        application = application == null ? "" : application.trim();
    }
}
