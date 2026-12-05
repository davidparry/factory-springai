package com.davidparry.factory.intake;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.davidparry.factory.adapter.agent.ThreadSleeper;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.SeenDeliveries;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** The intake is off unless enabled, and on local messages it drains the queue it fills. */
class IntakeConfigTest {

    private static final WorkId WORK = new WorkId("alert-abc123-20261204T100000Z");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryRunIntake queue = new InMemoryRunIntake();

    private final List<WorkId> ran = new CopyOnWriteArrayList<>();

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withUserConfiguration(IntakeConfig.class, IntakeController.class)
        .withBean(MemoryStore.class, () -> this.memory)
        .withBean(RunIntake.class, () -> this.queue)
        .withBean(Sleeper.class, ThreadSleeper::new)
        .withBean(IntakePump.class, () -> new IntakePump(this.queue, this.memory, request -> {
            this.ran.add(request.work());
            return new RunResult(new RunState(RunStatus.COMPLETED, null, null, List.of(), 0, 0, 0, 0), 0);
        }, "Grace Hopper"));

    @Test
    void theIntakeIsOffUnlessEnabled() {
        this.runner.run(context -> assertThat(context).doesNotHaveBean(IntakeController.class)
            .doesNotHaveBean(SeenDeliveries.class)
            .doesNotHaveBean(IntakePoller.class));
    }

    @Test
    void anEnabledIntakeOnLocalMessagesDrainsTheQueueItFills() {
        this.runner.withPropertyValues("factory.intake.enabled=true").run(context -> {
            assertThat(context).hasSingleBean(IntakeController.class).hasSingleBean(SeenDeliveries.class)
                .hasSingleBean(IntakePoller.class);

            this.queue.send(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Alert X has been firing.", List.of()));

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(this.ran).containsExactly(WORK));
        });
    }

    @Test
    void anotherMessagesBackendDrainsItsQueueWithItsOwnPoller() {
        this.runner.withPropertyValues("factory.intake.enabled=true", "factory.messages.backend=kafka")
            .run(context -> assertThat(context).hasSingleBean(IntakeController.class)
                .doesNotHaveBean(IntakePoller.class));
    }
}
