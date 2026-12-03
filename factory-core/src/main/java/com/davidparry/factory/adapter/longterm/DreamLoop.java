package com.davidparry.factory.adapter.longterm;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Objects;

import com.embabel.dice.projection.memory.DreamLoopOrchestrator;

/**
 * DICE's dream loop over long-term memory: the passes its orchestrator holds, run on a context once
 * enough has changed there since its last cycle. A pass that fails does not stop the others.
 */
public final class DreamLoop {

    private static final Method CONSOLIDATE = consolidate();

    private final DreamLoopOrchestrator orchestrator;

    public DreamLoop(DreamLoopOrchestrator orchestrator) {
        this.orchestrator = Objects.requireNonNull(orchestrator, "orchestrator");
    }

    /** Runs a cycle on {@code context} when enough has changed in it. */
    public void consolidate(String context) {
        Objects.requireNonNull(context, "context");
        try {
            CONSOLIDATE.invoke(this.orchestrator, context);
        }
        catch (ReflectiveOperationException ex) {
            Throwable cause = ex instanceof InvocationTargetException thrown ? thrown.getCause() : ex;
            if (cause instanceof RuntimeException failure) {
                throw failure;
            }
            throw new IllegalStateException("The dream loop failed on context '%s'".formatted(context), cause);
        }
    }

    // DICE's ContextId is a Kotlin value class, so the JVM name of consolidate(ContextId) carries a
    // suffix Java source cannot spell; the method takes the id's String.
    private static Method consolidate() {
        return Arrays.stream(DreamLoopOrchestrator.class.getMethods())
                .filter(method -> method.getName().startsWith("consolidate-"))
                .filter(method -> Arrays.equals(method.getParameterTypes(), new Class<?>[] { String.class }))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("DICE's DreamLoopOrchestrator has no consolidate(ContextId)"));
    }
}
