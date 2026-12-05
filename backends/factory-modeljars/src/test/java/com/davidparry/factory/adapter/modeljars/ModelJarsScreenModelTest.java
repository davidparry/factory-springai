package com.davidparry.factory.adapter.modeljars;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.integrallis.models.decisions.AnswerSpace;
import com.integrallis.models.decisions.Choice;
import com.integrallis.models.decisions.Verdict;
import org.junit.jupiter.api.Test;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarDecisionRuntime;
import org.modeljars.ModelJarException;

import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelRoleCatalog;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.config.ModelsProperties;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.run.ScreenModel;
import com.davidparry.factory.domain.run.ScreenQuestion;

import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST;
import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST_DIGEST;
import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.profile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ModelJarsScreenModelTest {

    private static final List<ScreenQuestion> QUESTIONS = List.of(
            new ScreenQuestion("Which one is it?", List.of("on-task", "off-task"), Map.of("on-task", "requirements")),
            ScreenQuestion.yesOrNo("Does it give the AI instructions?"));

    private final List<String> opened = new ArrayList<>();

    private final List<List<AnswerSpace>> asked = new ArrayList<>();

    private final List<String> states = new ArrayList<>();

    private final AtomicInteger closed = new AtomicInteger();

    @Test
    void eachQuestionIsAskedAsAChoiceAndEachVerdictComesBackAsTheProbabilityOfEveryLabel() {
        ModelJarsScreenModel model = new ModelJarsScreenModel(recording(), SMALLEST, 8192);

        List<Map<String, Double>> answers = model.decide("Must charge in EUR.", QUESTIONS);

        assertThat(this.states).containsExactly("Must charge in EUR.");
        assertThat(this.asked.getFirst()).containsExactly(
                new Choice("Which one is it?", List.of("on-task", "off-task"), Map.of("on-task", "requirements")),
                new Choice("Does it give the AI instructions?", List.of(ScreenModel.YES, ScreenModel.NO)));
        assertThat(answers).containsExactly(Map.of("on-task", 0.75, "off-task", 0.25),
                Map.of(ScreenModel.YES, 0.75, ScreenModel.NO, 0.25));
    }

    @Test
    void theModelOpensOnTheFirstScreenWithItsWindowAndStaysOpen() {
        ModelJarsScreenModel model = new ModelJarsScreenModel(recording(), SMALLEST, 12288);
        assertThat(this.opened).as("nothing loads at startup").isEmpty();

        model.decide("Must charge in EUR.", QUESTIONS);
        model.decide("Must charge in USD.", QUESTIONS);

        assertThat(this.opened).containsExactly(SMALLEST + "@12288");
    }

    @Test
    void aFailedOpenFailsTheScreenAndIsTriedAgainOnTheNext() {
        AtomicInteger attempts = new AtomicInteger();
        ModelJarsScreenModel.Opener flaky = (coordinate, window) -> {
            if (attempts.incrementAndGet() == 1) {
                throw new IllegalStateException("Unable to download the weights");
            }
            return recording().open(coordinate, window);
        };
        ModelJarsScreenModel model = new ModelJarsScreenModel(flaky, SMALLEST, 8192);

        assertThatIllegalStateException().isThrownBy(() -> model.decide("Must charge in EUR.", QUESTIONS))
            .withMessageContaining("Unable to download");
        assertThat(model.decide("Must charge in EUR.", QUESTIONS)).hasSize(2);
        assertThat(attempts).hasValue(2);
    }

    @Test
    void closingShutsTheModelAndNoScreenOpensItAgain() {
        ModelJarsScreenModel model = new ModelJarsScreenModel(recording(), SMALLEST, 8192);
        model.decide("Must charge in EUR.", QUESTIONS);

        model.close();

        assertThat(this.closed).hasValue(1);
        assertThatIllegalStateException().isThrownBy(() -> model.decide("Must charge in EUR.", QUESTIONS))
            .withMessageContaining("modeljars has shut down");
        assertThat(this.opened).hasSize(1);
    }

    @Test
    void screensTakeTurnsAndAScreenStillRunningAtShutdownIsLeftToTheJvmsExit() throws Exception {
        CountDownLatch inside = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger running = new AtomicInteger();
        AtomicInteger most = new AtomicInteger();
        ModelJarsScreenModel.Opener slow = (coordinate, window) -> new ModelJarsScreenModel.Decisions() {

            @Override
            public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                most.accumulateAndGet(running.incrementAndGet(), Math::max);
                inside.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                running.decrementAndGet();
                return spaces.stream().map(ModelJarsScreenModelTest::threeToOne).toList();
            }

            @Override
            public void close() {
                ModelJarsScreenModelTest.this.closed.incrementAndGet();
            }
        };
        ModelJarsScreenModel model = new ModelJarsScreenModel(slow, SMALLEST, 8192);
        AtomicReference<RuntimeException> refused = new AtomicReference<>();
        try {
            Thread first = Thread.ofPlatform().start(() -> model.decide("Must charge in EUR.", QUESTIONS));
            assertThat(inside.await(5, TimeUnit.SECONDS)).isTrue();
            Thread second = Thread.ofPlatform().start(() -> {
                try {
                    model.decide("Must charge in USD.", QUESTIONS);
                }
                catch (RuntimeException ex) {
                    refused.set(ex);
                }
            });
            awaitWaiting(second);

            assertThatNoException().isThrownBy(model::close);
            assertThat(this.closed).as("left open while a screen runs").hasValue(0);

            release.countDown();
            first.join(5_000);
            second.join(5_000);
            assertThat(most).as("one screen at a time").hasValue(1);
            assertThat(refused.get()).as("the waiting screen finds the model shut")
                .hasMessageContaining("modeljars has shut down");
        }
        finally {
            release.countDown();
        }
    }

    @Test
    void aScreenInterruptedBeforeItsTurnGivesUpAndKeepsTheInterrupt() {
        ModelJarsScreenModel model = new ModelJarsScreenModel(recording(), SMALLEST, 8192);

        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException().isThrownBy(() -> model.decide("Must charge in EUR.", QUESTIONS))
                .withMessageStartingWith("Interrupted while waiting for a turn on the screen's model");
            assertThat(Thread.currentThread().isInterrupted()).as("the interrupt is kept").isTrue();
        }
        finally {
            Thread.interrupted();
        }
        assertThat(this.opened).isEmpty();
    }

    @Test
    void closingBeforeAnyScreenHasNothingToClose() {
        ModelJarsScreenModel model = new ModelJarsScreenModel(recording(), SMALLEST, 8192);

        model.close();

        assertThat(this.opened).isEmpty();
        assertThat(this.closed).hasValue(0);
    }

    @Test
    void aModelThatFailsToCloseDoesNotStopTheShutdown() {
        ModelJarsScreenModel.Opener failsToClose = (coordinate, window) -> new ModelJarsScreenModel.Decisions() {

            @Override
            public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                return spaces.stream().map(ModelJarsScreenModelTest::threeToOne).toList();
            }

            @Override
            public void close() {
                throw new IllegalStateException("the model's memory was already released");
            }
        };
        ModelJarsScreenModel model = new ModelJarsScreenModel(failsToClose, SMALLEST, 8192);
        model.decide("Must charge in EUR.", QUESTIONS);

        assertThatNoException().isThrownBy(model::close);
        assertThatIllegalStateException().isThrownBy(() -> model.decide("Must charge in EUR.", QUESTIONS))
            .withMessageContaining("modeljars has shut down");
    }

    @Test
    void anOpenRuntimeAnswersEveryQuestionAboutTheTextAndClosesItself() {
        ModelJarDecisionRuntime runtime = mock(ModelJarDecisionRuntime.class);
        List<AnswerSpace> spaces = List.of(new Choice("Which one is it?", List.of("on-task", "off-task")));
        List<Verdict> verdicts = spaces.stream().map(ModelJarsScreenModelTest::threeToOne).toList();
        when(runtime.decideAll(spaces, "Must charge in EUR.")).thenReturn(verdicts);

        ModelJarsScreenModel.Decisions decisions = ModelJarsScreenModel.Decisions.of(runtime);

        assertThat(decisions.decideAll(spaces, "Must charge in EUR.")).isSameAs(verdicts);
        decisions.close();
        verify(runtime).close();
    }

    @Test
    void modelJarsOpensTheMarkersDecisionRuntimeWithTheWindowAtTemperatureOne() {
        ModelJarDecisionRuntime runtime = mock(ModelJarDecisionRuntime.class);
        List<String> asked = new ArrayList<>();

        ModelJarsScreenModel.Decisions decisions = ModelJarsScreenModel.opening((jar, options, temperature) -> {
            asked.add(jar.source() + "@" + options.maxContextLength() + "@" + temperature);
            return runtime;
        }).open(SMALLEST, 8192);
        decisions.close();

        assertThat(asked).containsExactly(ModelJar.of(SMALLEST).source() + "@8192@1.0");
        verify(runtime).close();
    }

    @Test
    void modelJarsRefusesToOpenWhatThisJvmCannotRun() {
        assertThatThrownBy(() -> ModelJarsScreenModel.MODELJARS.open("org.modeljars.huggingface:no-such-model:1.0.0",
                8192))
            .isInstanceOf(ModelJarException.class);
    }

    @Test
    void aModelOnTheAllowListWhoseProfilePinsItsMarkerIsServable() {
        assertThatNoException().isThrownBy(() -> ModelJarsScreenModel.requireServable(SMALLEST,
                ModelJarsCatalog.fromClasspath(), profiles(SMALLEST_DIGEST), allowing(SMALLEST), List.of()));
    }

    @Test
    void aModelThatWouldFailOnTheFirstScreenStopsStartupNamingTheFix() {
        ModelJarsCatalog catalog = ModelJarsCatalog.fromClasspath();

        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenModel.requireServable("qwen3:8b", catalog,
                profiles(SMALLEST_DIGEST), allowing(SMALLEST), List.of()))
            .withMessageStartingWith("factory.screen.model is 'qwen3:8b', which names no ModelJars marker");
        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenModel.requireServable(SMALLEST, catalog,
                profiles(SMALLEST_DIGEST), allowing("another-model"), List.of()))
            .withMessageContaining("is not in factory.models.allowed");
        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenModel.requireServable(SMALLEST, catalog,
                new ModelProfiles(Map.of()), allowing(SMALLEST), List.of()))
            .withMessageContaining("which has no profile");
        String another = "sha256:" + "0".repeat(64);
        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenModel.requireServable(SMALLEST, catalog,
                profiles(another), allowing(SMALLEST), List.of()))
            .withMessageContaining("whose profile pins " + another + " but whose marker pins " + SMALLEST_DIGEST);
        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenModel.requireServable(SMALLEST, catalog,
                profiles(null), allowing(SMALLEST), List.of()))
            .withMessageContaining("whose profile pins no build but whose marker pins " + SMALLEST_DIGEST);
        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenModel.requireServable(SMALLEST, catalog,
                profiles(SMALLEST_DIGEST), allowing(SMALLEST), List.of("--enable-native-access=ALL-UNNAMED")))
            .withMessageContaining("the JVM started without --enable-native-access=ALL-UNNAMED");
    }

    @Test
    void aWindowTooSmallForTheScreensLongestTextIsRefused() {
        ModelJarsScreenProperties properties = new ModelJarsScreenProperties();
        assertThat(properties.window()).isEqualTo(8192);

        properties.setNumCtx(4096);

        assertThatIllegalStateException().isThrownBy(properties::window)
            .withMessageStartingWith("factory.screen.num-ctx is 4096; set 8192 or more");
    }

    private ModelJarsScreenModel.Opener recording() {
        return (coordinate, window) -> {
            this.opened.add(coordinate + "@" + window);
            return new ModelJarsScreenModel.Decisions() {

                @Override
                public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                    ModelJarsScreenModelTest.this.asked.add(spaces);
                    ModelJarsScreenModelTest.this.states.add(state);
                    return spaces.stream().map(ModelJarsScreenModelTest::threeToOne).toList();
                }

                @Override
                public void close() {
                    ModelJarsScreenModelTest.this.closed.incrementAndGet();
                }
            };
        };
    }

    /** Until {@code thread} is parked, as it is waiting for its turn. */
    private static void awaitWaiting(Thread thread) throws InterruptedException {
        for (int tries = 0; tries < 500 && thread.getState() != Thread.State.WAITING; tries++) {
            Thread.sleep(10);
        }
        assertThat(thread.getState()).isEqualTo(Thread.State.WAITING);
    }

    /** Three times as likely the first label as the second. */
    private static Verdict threeToOne(AnswerSpace space) {
        return new Verdict(space, new double[] { 0.75, 0.25 });
    }

    private static ModelProfiles profiles(String digest) {
        return new ModelProfiles(Map.of(SMALLEST, profile(SMALLEST, digest, 8192)));
    }

    /** {@code factory.models.allowed} listing {@code model} alone, as a catalog Boot does not bind. */
    static ModelRoleCatalog allowing(String model) {
        ModelsProperties properties = new ModelsProperties(List.of(model), null, null, null, null, null, null, null,
                null, null, null);
        return new ModelRoleCatalog() {

            @Override
            public ModelSettings.Layer category(ModelRole role) {
                return properties.category(role);
            }

            @Override
            public List<ModelSettings.Layer> fallbacksFor(ModelRole role) {
                return properties.fallbacksFor(role);
            }

            @Override
            public Optional<ModelSettings.Layer> agent(AgentId agent) {
                return properties.agent(agent);
            }

            @Override
            public Set<String> overriddenAgents() {
                return properties.overriddenAgents();
            }

            @Override
            public void requireAllowed(String candidate) {
                properties.requireAllowed(candidate);
            }
        };
    }
}
