package com.davidparry.factory.a2a;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;

import org.a2aproject.sdk.server.agentexecution.AgentExecutor;
import org.a2aproject.sdk.server.agentexecution.RequestContext;
import org.a2aproject.sdk.server.tasks.AgentEmitter;
import org.a2aproject.sdk.server.tasks.InMemoryTaskStore;
import org.a2aproject.sdk.spec.Task;
import org.a2aproject.sdk.spec.TaskState;
import org.a2aproject.sdk.spec.TaskStatus;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.ResumeState;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.checkpoint.CheckpointStore;

import static org.assertj.core.api.Assertions.assertThat;

/** One pass at a time for each task, and cancelling a waiting task deletes its checkpoint. */
class TaskExecutorTest {

    private final CountDownLatch started = new CountDownLatch(1);

    private final CountDownLatch release = new CountDownLatch(1);

    private final List<String> calls = new CopyOnWriteArrayList<>();

    private final List<RunIdentification> deleted = new CopyOnWriteArrayList<>();

    private final InMemoryTaskStore tasks = new InMemoryTaskStore();

    private final TaskExecutor executor = new TaskExecutor(new HoldingFirstPass(), new Forgetting(), this.tasks);

    @Test
    void aMessageOrACancelThatReachesATaskMidPassWaitsForThePassToEnd() throws Exception {
        Thread pass = Thread.ofVirtual().start(() -> this.executor.execute(context(), null));
        this.started.await();
        Thread message = Thread.ofVirtual().start(() -> this.executor.execute(context(), null));
        Thread cancel = Thread.ofVirtual().start(() -> this.executor.cancel(context(), null));
        waitUntilParked(message);
        waitUntilParked(cancel);

        assertThat(this.calls).containsExactly("execute");

        this.release.countDown();
        pass.join();
        message.join();
        cancel.join();
        assertThat(this.calls.getFirst()).isEqualTo("execute");
        assertThat(this.calls).containsExactlyInAnyOrder("execute", "execute", "cancel");
        assertThat(this.deleted).containsExactly(new RunIdentification("REQ-1", "task-1"));
    }

    @Test
    void aMessageThatWaitedForAPassWhichEndedTheTaskIsNotDelivered() {
        this.tasks.save(Task.builder().id("task-1").contextId("REQ-1")
            .status(new TaskStatus(TaskState.TASK_STATE_COMPLETED)).build(), false);

        this.executor.execute(context(), null);

        assertThat(this.calls).isEmpty();
    }

    @Test
    void cancellingAWaitingTaskCancelsItAndDeletesItsCheckpoint() {
        this.executor.cancel(context(), null);

        assertThat(this.calls).containsExactly("cancel");
        assertThat(this.deleted).containsExactly(new RunIdentification("REQ-1", "task-1"));
    }

    private static RequestContext context() {
        return new RequestContext.Builder().setTaskId("task-1").setContextId("REQ-1").build();
    }

    private static void waitUntilParked(Thread thread) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (thread.getState() != Thread.State.WAITING && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertThat(thread.getState()).isEqualTo(Thread.State.WAITING);
    }

    /** Holds the first pass until the test releases it; any later call returns at once. */
    private final class HoldingFirstPass implements AgentExecutor {

        @Override
        public void execute(RequestContext context, AgentEmitter emitter) {
            TaskExecutorTest.this.calls.add("execute");
            if (TaskExecutorTest.this.started.getCount() == 0) {
                return;
            }
            TaskExecutorTest.this.started.countDown();
            try {
                TaskExecutorTest.this.release.await();
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }

        @Override
        public void cancel(RequestContext context, AgentEmitter emitter) {
            TaskExecutorTest.this.calls.add("cancel");
        }
    }

    private final class Forgetting implements CheckpointStore {

        @Override
        public void save(RunIdentification runId, ResumeState snapshot) {
        }

        @Override
        public @Nullable ResumeState getLatestSnapshot(RunIdentification runId) {
            return null;
        }

        @Override
        public void delete(RunIdentification runId) {
            TaskExecutorTest.this.deleted.add(runId);
        }
    }
}
