package com.davidparry.factory.a2a;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import org.a2aproject.sdk.server.agentexecution.AgentExecutor;
import org.a2aproject.sdk.server.agentexecution.RequestContext;
import org.a2aproject.sdk.server.tasks.AgentEmitter;
import org.a2aproject.sdk.server.tasks.TaskStore;
import org.a2aproject.sdk.spec.A2AError;
import org.a2aproject.sdk.spec.Task;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.checkpoint.CheckpointStore;

/**
 * Runs tasks on the executor it wraps, Spring AI Agent's adapter, one pass at a time for each task:
 * a message or a cancel that reaches a task while a pass is ending waits for it. A message that
 * waited for a pass which ended the task is not delivered. Cancelling a waiting task ends the task
 * and deletes its checkpoint. It does not end the run, which stays where the board has it and can
 * still be answered through {@code /api/runs}.
 */
final class TaskExecutor implements AgentExecutor {

    private final AgentExecutor delegate;

    private final CheckpointStore checkpoints;

    private final TaskStore tasks;

    private final Map<String, Turn> turns = new ConcurrentHashMap<>();

    TaskExecutor(AgentExecutor delegate, CheckpointStore checkpoints, TaskStore tasks) {
        this.delegate = delegate;
        this.checkpoints = checkpoints;
        this.tasks = tasks;
    }

    @Override
    public void execute(RequestContext context, AgentEmitter emitter) throws A2AError {
        inTurn(context.getTaskId(), () -> {
            Task task = this.tasks.get(context.getTaskId());
            if (task == null || !task.status().state().isFinal()) {
                this.delegate.execute(context, emitter);
            }
        });
    }

    @Override
    public void cancel(RequestContext context, AgentEmitter emitter) throws A2AError {
        inTurn(context.getTaskId(), () -> {
            this.delegate.cancel(context, emitter);
            this.checkpoints.delete(new RunIdentification(context.getContextId(), context.getTaskId()));
        });
    }

    private void inTurn(String task, Runnable work) {
        Turn turn = this.turns.compute(task, (id, waiting) -> (waiting == null ? new Turn() : waiting).join());
        turn.lock.lock();
        try {
            work.run();
        }
        finally {
            turn.lock.unlock();
            this.turns.compute(task, (id, waiting) -> waiting.leave());
        }
    }

    /** A task's lock, kept while a call holds it or waits for it. */
    private static final class Turn {

        private final ReentrantLock lock = new ReentrantLock();

        private int calls;

        Turn join() {
            this.calls++;
            return this;
        }

        Turn leave() {
            return --this.calls == 0 ? null : this;
        }
    }
}
