package com.davidparry.factory.hitl;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.adapter.human.ApprovalResumeCoordinator;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.admin.HumanRequestController;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class HitlApiConfigTest {

    @Test
    void aFailedIndexReadDoesNotStopTheWorker() {
        ApprovalResumeCoordinator coordinator = mock(ApprovalResumeCoordinator.class);
        AtomicInteger polls = new AtomicInteger();
        doAnswer(call -> {
            if (polls.incrementAndGet() == 1) {
                throw new IllegalStateException("temporary index failure");
            }
            return null;
        }).when(coordinator).retryPending();
        ApprovalResumeWorker worker = new ApprovalResumeWorker(coordinator);

        assertThat(worker.isRunning()).isFalse();
        try {
            worker.start();
            worker.start();
            await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(polls.get()).isGreaterThan(1));
        }
        finally {
            worker.stop();
            worker.stop();
        }
        assertThat(worker.isRunning()).isFalse();
    }

    @Test
    void bothAnswerApisHaveAWorkerThatResumesStoredDecisionsEvenWithIntakeOff() {
        Clock clock = Clock.systemUTC();
        long now = clock.millis();
        MemoryStore memory = new InMemoryMemoryStore(clock);
        JsonMapper json = JsonMapper.builder().build();
        MemoryCodec codec = new JsonMemoryCodec(json);
        HumanDesk desk = new HumanDesk(memory, codec, new SecureRequestTokens(), HumanNotifier.none(),
                RunObserver.none(), clock, "https://hitl.example.test/r");
        WorkId work = new WorkId("REQ-1");
        RunBoard board = new RunBoard(memory, codec, work);
        HumanRequest request = new HumanRequest("first", "design.components", "design.components#1", "failure",
                "failed", 1, "schema-invalid", 1, 0, "Review", "", "{}", "{}", List.of("proceed"), List.of(),
                now, now + 60_000);
        board.record(request, List.of());
        board.record(new RunState(RunStatus.WAITING, request.waitingReason(), request.step(), List.of(),
                now, now, 0, 0));
        assertThat(desk.answer(work, request.id(), new HumanDesk.Submission("key", "fingerprint", "proceed", "", "{}"),
                "Ada")).isInstanceOf(HumanDesk.Decided.Recorded.class);

        AtomicInteger passes = new AtomicInteger();
        new ApplicationContextRunner().withUserConfiguration(HitlApiConfig.class, HitlController.class,
                HumanRequestController.class)
            .withPropertyValues("factory.intake.enabled=false")
            .withBean(MemoryStore.class, () -> memory)
            .withBean(MemoryCodec.class, () -> codec)
            .withBean(JsonMapper.class, () -> json)
            .withBean(HumanDesk.class, () -> desk)
            .withBean(AnswerReader.class, AnswerReader::new)
            .withBean(PassLocks.class, PassLocks::none)
            .withBean("applicationTaskExecutor", Executor.class, () -> Runnable::run)
            .withBean(RunDriver.class, () -> run -> {
                if (passes.incrementAndGet() == 1) {
                    throw new IllegalStateException("temporary failure");
                }
                RunState finished = new RunState(RunStatus.COMPLETED, null, null, List.of(), now, now, 0, 0);
                board.record(finished);
                return new RunResult(finished, 0);
            })
            .run(context -> {
                assertThat(context).hasSingleBean(ApprovalResumeCoordinator.class).hasSingleBean(HitlController.class)
                    .hasSingleBean(HumanRequestController.class);
                assertThat(context.getBean(ApprovalResumeWorker.class).isRunning()).isTrue();
                await().atMost(Duration.ofSeconds(10)).untilAsserted(
                        () -> assertThat(board.state()).get().extracting(RunState::status)
                            .isEqualTo(RunStatus.COMPLETED));
                assertThat(passes).hasValue(2);
            });
    }
}
