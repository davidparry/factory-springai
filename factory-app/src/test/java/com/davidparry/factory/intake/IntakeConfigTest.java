package com.davidparry.factory.intake;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ThreadSleeper;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeInbox;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** The board inbox is recovered independently of the messages backend. */
class IntakeConfigTest {

    private static final WorkId WORK = new WorkId("alert-abc123-20261204T100000Z");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryRunIntake queue = new InMemoryRunIntake();

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final List<WorkId> ran = new CopyOnWriteArrayList<>();

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withUserConfiguration(IntakeConfig.class, IntakeController.class)
        .withBean(MemoryStore.class, () -> this.memory)
        .withBean(MemoryCodec.class, () -> this.codec)
        .withBean(PassLocks.class, PassLocks::none)
        .withBean(Sleeper.class, ThreadSleeper::new)
        .withBean(IntakePump.class, this::pump);

    @Test
    void theIntakeIsOffUnlessEnabled() {
        this.runner.run(context -> assertThat(context).doesNotHaveBean(IntakeController.class)
            .doesNotHaveBean(IntakeInbox.class)
            .doesNotHaveBean(IntakePoller.class));
    }

    @Test
    void localBrokerIntakeStillHasItsOwnPoller() {
        this.runner.withPropertyValues("factory.intake.enabled=true").run(context -> {
            assertThat(context).hasSingleBean(IntakeController.class).hasSingleBean(IntakeInbox.class)
                .hasBean("localIntakePoller").hasBean("httpIntakePoller");

            this.queue.send(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Alert X has been firing.", List.of()));

            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(this.ran).containsExactly(WORK));
        });
    }

    @Test
    void startupRecoversPendingHttpWorkEvenWithANonlocalMessagesBackend() {
        IntakeInbox previous = new IntakeInbox(this.memory, this.codec, pump(), PassLocks.none());
        IntakeMessage start = new IntakeMessage(WORK, IntakeMessage.Kind.START, "A pending alert.", List.of());
        assertThat(previous.enqueue(List.of(new IntakeInbox.Delivery("previous", start)))).containsExactly(true);

        this.runner.withPropertyValues("factory.intake.enabled=true", "factory.messages.backend=kafka")
            .run(context -> {
                assertThat(context).hasSingleBean(IntakeController.class).hasSingleBean(IntakePoller.class)
                    .doesNotHaveBean("localIntakePoller");

                await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                    assertThat(this.ran).containsExactly(WORK);
                    assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).singleElement()
                        .satisfies(entry -> assertThat(entry.payload()).isEqualTo("A pending alert."));
                });
            });
    }

    private IntakePump pump() {
        return new IntakePump(this.queue, this.memory, request -> {
            this.ran.add(request.work());
            return new RunResult(new RunState(RunStatus.COMPLETED, null, null, List.of(), 0, 0, 0, 0), 0);
        }, "Grace Hopper");
    }
}
