package com.davidparry.factory.adapter.agent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.golden.GoldenCases;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

class ReadinessCanaryTest {

    private static final List<GoldenCase> CASES = ReadinessCanary.withVariants(GoldenCases.readiness());

    private static final CanarySettings SETTINGS = new CanarySettings(100_000, Duration.ofMinutes(30),
            Duration.ofHours(1), 3, Duration.ofMinutes(10), Duration.ofMinutes(1));

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-13T10:00:00Z"));

    private final ModelHealth health = new ModelHealth(this.clock);

    private final CanarySignals signals = new CanarySignals(this.clock, SETTINGS);

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final List<String> replayed = new ArrayList<>();

    private final ResolvedModel first = model("first-model", 32768);

    private final ResolvedModel second = model("second-model", 32768);

    @Test
    void theGoldenCasesAreReplayedWithTheirIdsMovedWhereTheyNameAny() {
        assertThat(CASES).extracting(GoldenCase::name).containsExactly("ready-cited", "needs-clarification",
                "ready-cited-renumbered-40");
        assertThat(CASES.get(2).requiredCitations()).containsExactly("AC-41");
    }

    @Test
    void aModelIsCheckedTheFirstTimeTheFactoryCallsItOnABoardOfItsOwn() {
        ReadinessCanary canary = canary(() -> List.of(this.first, this.second), meets(), SETTINGS);
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);

        assertThat(canary.tick(this.clock.instant())).isOne();

        assertThat(this.replayed).containsExactly("first-model/canary-ready-cited",
                "first-model/canary-needs-clarification", "first-model/canary-ready-cited-renumbered-40");
        assertThat(count("first-model", ReadinessCanary.PASSED)).isEqualTo(1);
        assertThat(this.registry.find(AppMeters.CANARY).tags("model", "second-model").counter())
                .as("a model the factory has not called waits for an idle factory").isNull();
        assertThat(canary.tick(this.clock.instant())).as("nothing has changed").isZero();
    }

    @Test
    void aVerdictThatMissesACaseTakesTheModelOutOfRoutingUntilACheckPassesIt() {
        AtomicBoolean drifted = new AtomicBoolean(true);
        ReadinessCanary.Judge meets = meets();
        ReadinessCanary canary = canary(() -> List.of(this.first), (model, board, observer) -> drifted.get()
                ? agent(input -> new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of(), "ready"))
                : meets.on(model, board, observer), SETTINGS);
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);

        canary.tick(this.clock.instant());

        assertThat(count("first-model", ReadinessCanary.FAILED)).isEqualTo(1);
        assertThat(this.health.dropped(this.first)).hasValueSatisfying(dropped -> {
            assertThat(dropped.reason()).isEqualTo("canary case ready-cited: the verdict was READY citing []");
            assertThat(dropped.since()).isEqualTo(this.clock.instant());
        });
        assertThat(this.health.cooling(this.first)).as("it is out, not behind the others").isEmpty();

        busy(Duration.ofMinutes(29));
        assertThat(canary.tick(this.clock.instant())).as("cool-down has not passed").isZero();
        busy(Duration.ofMinutes(1));
        assertThat(canary.tick(this.clock.instant())).isOne();
        assertThat(count("first-model", ReadinessCanary.FAILED)).isEqualTo(2);

        this.health.coolDown(this.first, Duration.ofHours(1), "rate-limited");
        busy(Duration.ofMinutes(30));
        assertThat(canary.tick(this.clock.instant())).as("a cooling model waits for its cooldown").isZero();
        busy(Duration.ofMinutes(30));
        drifted.set(false);
        assertThat(canary.tick(this.clock.instant())).isOne();
        assertThat(count("first-model", ReadinessCanary.PASSED)).isEqualTo(1);
        assertThat(this.health.dropped(this.first)).as("back in routing").isEmpty();
        busy(Duration.ofMinutes(30));
        assertThat(canary.tick(this.clock.instant())).as("a model in routing waits for a trigger").isZero();
    }

    @Test
    void aRefusedReplyFailsTheCheckButAnyOtherFailureIsAnError() {
        ResolvedModel third = model("third-model", 32768);
        ReadinessCanary canary = canary(() -> List.of(this.first, this.second, third), (model, board, observer) ->
                agent(input -> {
                    throw switch (model.model()) {
                        case "first-model" -> new StepFailureException(
                                new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID.code(), "not a verdict"));
                        case "second-model" -> new StepFailureException(
                                new StepFailure.Fatal(ReasonCode.PROVIDER_UNAVAILABLE.code(), "gone"));
                        default -> new IllegalStateException("the provider closed the connection");
                    };
                }), SETTINGS);
        for (String model : List.of("first-model", "second-model", "third-model")) {
            this.signals.modelTokens(AgentId.READINESS, model, new PromptUsage(10, 0, 0, 0), 5);
        }

        assertThat(canary.tick(this.clock.instant())).isEqualTo(3);

        assertThat(count("first-model", ReadinessCanary.FAILED)).isEqualTo(1);
        assertThat(this.health.dropped(this.first)).hasValueSatisfying(dropped -> assertThat(dropped.reason())
                .isEqualTo("canary case ready-cited: its reply was refused as schema-invalid"));
        assertThat(count("second-model", ReadinessCanary.ERROR)).isEqualTo(1);
        assertThat(count("third-model", ReadinessCanary.ERROR)).isEqualTo(1);
        assertThat(this.health.dropped(this.second)).as("the router answers for a model that does not answer").isEmpty();
        assertThat(this.health.dropped(third)).isEmpty();
    }

    @Test
    void aCoolingModelIsSkippedAndTheDailyTokensStopTheChecksUntilTheNextDay() {
        CanarySettings settings = new CanarySettings(100, Duration.ofMinutes(30), Duration.ofHours(1), 3,
                Duration.ofMinutes(10), Duration.ofMinutes(1));
        ReadinessCanary canary = canary(() -> List.of(this.first, this.second), meets(), settings);
        this.health.coolDown(this.second, Duration.ofHours(2), "rate-limited");
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);
        this.signals.modelTokens(AgentId.READINESS, "second-model", new PromptUsage(10, 0, 0, 0), 5);

        canary.tick(this.clock.instant());

        assertThat(count("second-model", ReadinessCanary.SKIPPED)).isEqualTo(1);
        assertThat(this.replayed).as("each case spent 60 tokens, so the third was over the 100")
                .containsExactly("first-model/canary-ready-cited", "first-model/canary-needs-clarification");
        assertThat(count("first-model", ReadinessCanary.SKIPPED)).isEqualTo(1);
        assertThat(canary.spentToday()).isEqualTo(120);
        assertThat(this.health.cooling(this.first)).isEmpty();

        this.clock.advance(Duration.ofDays(1));
        assertThat(canary.spentToday()).isZero();
        assertThat(canary.tick(this.clock.instant())).as("a day without calls is idle").isEqualTo(2);
        assertThat(count("first-model", ReadinessCanary.SKIPPED)).as("a new day's tokens ran out on the last case")
                .isEqualTo(2);
    }

    @Test
    void aModelWhoseProfileChangesIsCheckedAgain() {
        AtomicInteger window = new AtomicInteger(32768);
        ReadinessCanary canary = canary(() -> List.of(model("first-model", window.get())), meets(),
                SETTINGS);
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);
        canary.tick(this.clock.instant());

        window.set(65536);

        assertThat(canary.tick(this.clock.instant())).isOne();
        assertThat(count("first-model", ReadinessCanary.PASSED)).isEqualTo(2);
    }

    @Test
    void aSpikeOfRefusalsOnAModelHasItChecked() {
        ReadinessCanary canary = canary(() -> List.of(this.first), meets(), SETTINGS);
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);
        canary.tick(this.clock.instant());

        for (int i = 0; i < 3; i++) {
            this.signals.guardrailViolated(AgentId.DESIGN_RISKS, "first-model", ReasonCode.SCHEMA_INVALID);
        }

        assertThat(canary.tick(this.clock.instant())).isOne();
        assertThat(canary.tick(this.clock.instant())).as("taking the spike cleared it").isZero();
        assertThat(count("first-model", ReadinessCanary.PASSED)).isEqualTo(2);
    }

    @Test
    void anIdleFactoryHasEachModelCheckedOnceEachIdlePeriod() {
        ReadinessCanary canary = canary(() -> List.of(this.first, this.second), meets(), SETTINGS);

        assertThat(canary.tick(this.clock.instant())).as("the factory has just started").isZero();
        this.clock.advance(Duration.ofHours(1));
        assertThat(canary.tick(this.clock.instant())).isEqualTo(2);
        this.clock.advance(Duration.ofMinutes(59));
        assertThat(canary.tick(this.clock.instant())).isZero();
        this.clock.advance(Duration.ofMinutes(1));
        assertThat(canary.tick(this.clock.instant())).isEqualTo(2);
        assertThat(count("second-model", ReadinessCanary.PASSED)).isEqualTo(2);
    }

    @Test
    void itsThreadChecksUntilStoppedAndOutlastsAModelListThatFails() throws InterruptedException {
        AtomicInteger lists = new AtomicInteger();
        Supplier<List<ResolvedModel>> models = () -> {
            if (lists.getAndIncrement() == 0) {
                throw new IllegalStateException("the models are not resolved yet");
            }
            return List.of(this.first);
        };
        CanarySettings settings = new CanarySettings(SETTINGS.dailyTokens(), SETTINGS.coolDown(), SETTINGS.idleAfter(),
                SETTINGS.spike(), SETTINGS.spikeWindow(), Duration.ofMillis(5));
        ReadinessCanary canary = new ReadinessCanary(models, meets(), CASES, this.health, this.signals, this.registry,
                this.clock, settings, true);
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);

        assertThat(canary.isAutoStartup()).isTrue();
        canary.start();
        try {
            assertThat(canary.isRunning()).isTrue();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (count("first-model", ReadinessCanary.PASSED) == 0) {
                assertThat(System.nanoTime()).as("the model was never checked").isLessThan(deadline);
                Thread.sleep(5);
            }
        }
        finally {
            canary.stop();
        }
        assertThat(canary.isRunning()).isFalse();
        assertThat(lists.get()).isGreaterThan(1);
    }

    @Test
    void aStopThatACheckSwallowsStillEndsTheThread() throws InterruptedException {
        AtomicInteger lists = new AtomicInteger();
        ReadinessCanary[] canary = new ReadinessCanary[1];
        CountDownLatch stopped = new CountDownLatch(1);
        Supplier<List<ResolvedModel>> models = () -> {
            lists.incrementAndGet();
            canary[0].stop();
            Thread.interrupted();
            stopped.countDown();
            return List.of();
        };
        CanarySettings settings = new CanarySettings(SETTINGS.dailyTokens(), SETTINGS.coolDown(), SETTINGS.idleAfter(),
                SETTINGS.spike(), SETTINGS.spikeWindow(), Duration.ofMillis(5));
        canary[0] = new ReadinessCanary(models, meets(), CASES, this.health, this.signals, this.registry, this.clock,
                settings, true);

        canary[0].start();

        assertThat(stopped.await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(100);
        assertThat(lists.get()).as("the loop saw it was stopped once its pause ended").isOne();
        assertThat(canary[0].isRunning()).isFalse();
    }

    @Test
    void aCanaryThatIsOffDoesNotStart() {
        ReadinessCanary canary = canary(() -> List.of(this.first), meets(), SETTINGS);

        canary.start();

        assertThat(canary.isAutoStartup()).isFalse();
        assertThat(canary.isRunning()).isFalse();
        canary.stop();
    }

    private ReadinessCanary canary(Supplier<List<ResolvedModel>> models, ReadinessCanary.Judge judge,
            CanarySettings settings) {
        return new ReadinessCanary(models, judge, CASES, this.health, this.signals, this.registry, this.clock,
                settings, false);
    }

    /** A readiness that meets each case it is given, spending 60 tokens on it. */
    private ReadinessCanary.Judge meets() {
        return (model, board, observer) -> new Readiness((input, session) -> {
            assertThat(board.latest(session.workId(), MemoryId.REQUIREMENTS)).hasValueSatisfying(
                    entry -> assertThat(entry.payload()).isEqualTo(input.text()));
            this.replayed.add(model.model() + "/" + session.workId());
            observer.modelTokens(AgentId.READINESS, model.model(), new PromptUsage(50, 0, 0, 0), 10);
            GoldenCase golden = CASES.stream().filter(each -> each.requirements().equals(input.text()))
                    .findFirst().orElseThrow();
            return new ReadinessVerdict(golden.status(), 0.9, List.of(), golden.requiredCitations(), "met");
        });
    }

    private static Agent<RequirementsDocument, ReadinessVerdict> agent(
            Function<RequirementsDocument, ReadinessVerdict> answer) {
        return new Readiness((input, session) -> answer.apply(input));
    }

    /** Moves the clock on by {@code elapsed} while the factory keeps calling, so it is never idle. */
    private void busy(Duration elapsed) {
        this.clock.advance(elapsed);
        this.signals.modelTokens(AgentId.READINESS, "first-model", new PromptUsage(10, 0, 0, 0), 5);
    }

    private double count(String model, String outcome) {
        Counter counter = this.registry.find(AppMeters.CANARY).tags("model", model, "outcome", outcome).counter();
        return counter == null ? 0 : counter.count();
    }

    private static ResolvedModel model(String name, int window) {
        ModelProfile profile = ModelProfile.builder(name).contextWindow(window).maxOutputTokens(8192).build();
        return new ResolvedModel(ModelRole.DECISION, ModelProvider.OLLAMA, name, profile, 1024, 0.0, null);
    }

    private record Readiness(BiFunction<RequirementsDocument, AgentSession, ReadinessVerdict> answer)
            implements Agent<RequirementsDocument, ReadinessVerdict> {

        @Override
        public AgentId id() {
            return AgentId.READINESS;
        }

        @Override
        public Class<RequirementsDocument> inputType() {
            return RequirementsDocument.class;
        }

        @Override
        public Class<ReadinessVerdict> outputType() {
            return ReadinessVerdict.class;
        }

        @Override
        public ReadinessVerdict run(RequirementsDocument input, AgentSession session) {
            return this.answer.apply(input, session);
        }
    }
}
