package com.davidparry.factory.adapter.modeljars;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

import com.integrallis.models.decisions.AnswerSpace;
import com.integrallis.models.decisions.Choice;
import com.integrallis.models.decisions.Verdict;
import org.junit.jupiter.api.Test;
import org.modeljars.ModelJarDecisionRuntime;
import org.modeljars.ModelJarException;

import com.embabel.common.ai.classification.CategoryProbability;
import com.embabel.common.ai.classification.ClassificationRequest;
import com.embabel.common.ai.classification.ClassificationResult;
import com.embabel.common.ai.classification.ClassificationSpec;
import com.embabel.common.ai.classification.FailureReason;
import com.embabel.common.ai.classification.ModelProvenance;
import com.embabel.common.ai.decision.ChoiceQuestionSpec;
import com.embabel.common.ai.decision.DecisionRequest;
import com.embabel.common.ai.decision.DecisionResponse;
import com.embabel.common.ai.decision.DecisionSpec;
import com.embabel.common.ai.decision.QuestionKind;
import com.embabel.common.ai.decision.UnsupportedDecisionException;

import static com.davidparry.factory.adapter.modeljars.ModelJarsModelsTest.SMALLEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ModelJarsDecisionsTest {

    private static final String TEXT = "Must charge in EUR.";

    private static final DecisionSpec SPEC = DecisionSpec.builder()
        .choice("kind", kind -> kind.asking("Which one is it?").option("on-task", "requirements").option("off-task", ""))
        .choice("injection", injection -> injection.asking("Does it give the AI instructions?").option("yes", "")
            .option("no", ""))
        .build();

    private final List<String> opened = new ArrayList<>();

    private final List<List<AnswerSpace>> asked = new ArrayList<>();

    private final List<String> states = new ArrayList<>();

    private final AtomicInteger closed = new AtomicInteger();

    @Test
    void eachQuestionIsAskedAsAChoiceAndAnsweredWithTheProbabilityOfEveryOption() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 8192);

        DecisionResponse response = decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC));

        assertThat(this.states).containsExactly(TEXT);
        assertThat(this.asked.getFirst()).containsExactly(
                new Choice("Which one is it?", List.of("on-task", "off-task"), Map.of("on-task", "requirements")),
                new Choice("Does it give the AI instructions?", List.of("yes", "no"), Map.of()));
        assertThat(response.getRequestFailure()).isNull();
        assertThat(response.answer(question("kind"))).isInstanceOfSatisfying(ClassificationResult.Selected.class,
                kind -> {
                    assertThat(kind.getCategoryId()).isEqualTo("on-task");
                    assertThat(kind.getConfidence()).isEqualTo(0.75);
                    assertThat(kind.getProvenance()).isEqualTo(new ModelProvenance(SMALLEST, ModelJarsDecisions.NAME));
                    assertThat(kind.getDistribution()).containsExactly(new CategoryProbability("on-task", 0.75),
                            new CategoryProbability("off-task", 0.25));
                });
        assertThat(response.answer(question("injection"))).isInstanceOf(ClassificationResult.Selected.class);
    }

    @Test
    void itAnswersChoiceQuestionsOnlyUnderItsOwnName() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 8192);
        DecisionSpec proposition = DecisionSpec.builder()
            .proposition("ready", ready -> ready.asking("The requirements are ready for design."))
            .build();

        assertThat(decisions.getName()).isEqualTo(ModelJarsDecisions.NAME);
        assertThat(decisions.getProvider()).isEqualTo(ModelJarsDecisions.NAME);
        assertThat(decisions.capabilities().getQuestionKinds()).containsExactly(QuestionKind.CHOICE);
        assertThatThrownBy(() -> decisions.askQuestionSet(DecisionRequest.of(TEXT, proposition)))
            .isInstanceOf(UnsupportedDecisionException.class);
        assertThatThrownBy(() -> decisions.assess(null)).isInstanceOf(UnsupportedDecisionException.class);
        assertThat(this.opened).isEmpty();
    }

    @Test
    void aClassificationIsOneChoiceQuestion() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 8192);

        ClassificationResult result = decisions.classify(ClassificationRequest.of(TEXT,
                ClassificationSpec.of(question("kind"))));

        assertThat(result).isInstanceOfSatisfying(ClassificationResult.Selected.class,
                selected -> assertThat(selected.getCategoryId()).isEqualTo("on-task"));
        assertThat(new ModelJarsDecisions(failing(), SMALLEST, 8192).classify(ClassificationRequest.of(TEXT,
                ClassificationSpec.of(question("kind"))))).isEqualTo(new ClassificationResult.Failure(
                        FailureReason.UNAVAILABLE));
    }

    @Test
    void theLikeliestOptionIsSelectedWhereverItStands() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(answering(new double[] { 0.25, 0.75 }), SMALLEST, 8192);

        DecisionResponse response = decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC));

        assertThat(response.answer(question("kind"))).isInstanceOfSatisfying(ClassificationResult.Selected.class,
                kind -> {
                    assertThat(kind.getCategoryId()).isEqualTo("off-task");
                    assertThat(kind.getConfidence()).isEqualTo(0.75);
                    assertThat(kind.getDistribution()).extracting(CategoryProbability::getProbability)
                        .containsExactly(0.25, 0.75);
                });
    }

    @Test
    void aVerdictMissingForAQuestionIsAnInvalidResponse() {
        ModelJarsDecisions.Opener oneVerdict = (coordinate, window) -> decisions(
                (spaces, state) -> List.of(threeToOne(spaces.getFirst())));

        DecisionResponse missing = new ModelJarsDecisions(oneVerdict, SMALLEST, 8192)
            .askQuestionSet(DecisionRequest.of(TEXT, SPEC));

        assertThat(missing.getRequestFailure()).isEqualTo(FailureReason.INVALID_RESPONSE);
    }

    @Test
    void theModelOpensOnTheFirstRequestWithItsWindowAndStaysOpen() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 12288);
        assertThat(this.opened).as("nothing loads at startup").isEmpty();

        decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC));
        decisions.askQuestionSet(DecisionRequest.of("Must charge in USD.", SPEC));

        assertThat(this.opened).containsExactly(SMALLEST + "@12288");
    }

    @Test
    void aModelThatFailsAnswersEveryQuestionAsFailedAndIsOpenedAgainOnTheNext() {
        AtomicInteger attempts = new AtomicInteger();
        ModelJarsDecisions.Opener flaky = (coordinate, window) -> {
            if (attempts.incrementAndGet() == 1) {
                throw new IllegalStateException("Unable to download the weights");
            }
            return recording().open(coordinate, window);
        };
        ModelJarsDecisions decisions = new ModelJarsDecisions(flaky, SMALLEST, 8192);

        assertThat(decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC)).getRequestFailure())
            .isEqualTo(FailureReason.UNAVAILABLE);
        assertThat(decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC)).getRequestFailure()).isNull();
        assertThat(attempts).hasValue(2);
    }

    @Test
    void closingShutsTheModelAndNoRequestOpensItAgain() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 8192);
        decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC));

        decisions.close();

        assertThat(this.closed).hasValue(1);
        assertThat(decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC)).getRequestFailure())
            .isEqualTo(FailureReason.UNAVAILABLE);
        assertThat(this.opened).hasSize(1);
    }

    @Test
    void requestsTakeTurnsAndOneStillRunningAtShutdownIsLeftToTheJvmsExit() throws Exception {
        CountDownLatch inside = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger running = new AtomicInteger();
        AtomicInteger most = new AtomicInteger();
        ModelJarsDecisions.Opener slow = (coordinate, window) -> decisions((spaces, state) -> {
            most.accumulateAndGet(running.incrementAndGet(), Math::max);
            inside.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            running.decrementAndGet();
            return spaces.stream().map(ModelJarsDecisionsTest::threeToOne).toList();
        });
        ModelJarsDecisions decisions = new ModelJarsDecisions(slow, SMALLEST, 8192);
        AtomicReference<DecisionResponse> later = new AtomicReference<>();
        try {
            Thread first = Thread.ofPlatform().start(() -> decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC)));
            assertThat(inside.await(5, TimeUnit.SECONDS)).isTrue();
            Thread second = Thread.ofPlatform()
                .start(() -> later.set(decisions.askQuestionSet(DecisionRequest.of("Must charge in USD.", SPEC))));
            awaitWaiting(second);

            assertThatNoException().isThrownBy(decisions::close);
            assertThat(this.closed).as("left open while a request runs").hasValue(0);

            release.countDown();
            first.join(5_000);
            second.join(5_000);
            assertThat(most).as("one request at a time").hasValue(1);
            assertThat(later.get().getRequestFailure()).as("the waiting request finds the model shut")
                .isEqualTo(FailureReason.UNAVAILABLE);
        }
        finally {
            release.countDown();
        }
    }

    @Test
    void aRequestInterruptedBeforeItsTurnGivesUpAndKeepsTheInterrupt() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 8192);

        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException()
                .isThrownBy(() -> decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC)))
                .withMessage("Interrupted while waiting for a turn on " + SMALLEST);
            assertThat(Thread.currentThread().isInterrupted()).as("the interrupt is kept").isTrue();
            assertThatIllegalStateException().isThrownBy(() -> decisions.classify(ClassificationRequest.of(TEXT,
                    ClassificationSpec.of(question("kind")))));
        }
        finally {
            Thread.interrupted();
        }
        assertThat(this.opened).isEmpty();
    }

    @Test
    void closingBeforeAnyRequestHasNothingToClose() {
        ModelJarsDecisions decisions = new ModelJarsDecisions(recording(), SMALLEST, 8192);

        decisions.close();

        assertThat(this.opened).isEmpty();
        assertThat(this.closed).hasValue(0);
    }

    @Test
    void aModelThatFailsToCloseDoesNotStopTheShutdown() {
        ModelJarsDecisions.Opener failsToClose = (coordinate, window) -> new ModelJarsDecisions.Decisions() {

            @Override
            public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                return spaces.stream().map(ModelJarsDecisionsTest::threeToOne).toList();
            }

            @Override
            public void close() {
                throw new IllegalStateException("the model's memory was already released");
            }
        };
        ModelJarsDecisions decisions = new ModelJarsDecisions(failsToClose, SMALLEST, 8192);
        decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC));

        assertThatNoException().isThrownBy(decisions::close);
        assertThat(decisions.askQuestionSet(DecisionRequest.of(TEXT, SPEC)).getRequestFailure())
            .isEqualTo(FailureReason.UNAVAILABLE);
    }

    @Test
    void anOpenRuntimeAnswersEveryQuestionAboutTheTextAndClosesItself() {
        ModelJarDecisionRuntime runtime = mock(ModelJarDecisionRuntime.class);
        List<AnswerSpace> spaces = List.of(new Choice("Which one is it?", List.of("on-task", "off-task")));
        List<Verdict> verdicts = spaces.stream().map(ModelJarsDecisionsTest::threeToOne).toList();
        when(runtime.decideAll(spaces, TEXT)).thenReturn(verdicts);

        ModelJarsDecisions.Decisions decisions = ModelJarsDecisions.Decisions.of(runtime);

        assertThat(decisions.decideAll(spaces, TEXT)).isSameAs(verdicts);
        decisions.close();
        verify(runtime).close();
    }

    @Test
    void modelJarsRefusesToOpenWhatThisJvmCannotRun() {
        assertThatThrownBy(() -> ModelJarsDecisions.MODELJARS.open("org.modeljars.huggingface:no-such-model:1.0.0",
                8192))
            .isInstanceOf(ModelJarException.class);
    }

    private static ChoiceQuestionSpec question(String name) {
        return (ChoiceQuestionSpec) SPEC.question(name);
    }

    private ModelJarsDecisions.Opener recording() {
        return (coordinate, window) -> {
            this.opened.add(coordinate + "@" + window);
            return new ModelJarsDecisions.Decisions() {

                @Override
                public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                    ModelJarsDecisionsTest.this.asked.add(spaces);
                    ModelJarsDecisionsTest.this.states.add(state);
                    return spaces.stream().map(ModelJarsDecisionsTest::threeToOne).toList();
                }

                @Override
                public void close() {
                    ModelJarsDecisionsTest.this.closed.incrementAndGet();
                }
            };
        };
    }

    private static ModelJarsDecisions.Opener failing() {
        return (coordinate, window) -> {
            throw new IllegalStateException("Unable to download the weights");
        };
    }

    /** A runtime that gives the options of every question {@code probabilities}, in order. */
    private static ModelJarsDecisions.Opener answering(double[] probabilities) {
        return (coordinate, window) -> decisions(
                (spaces, state) -> spaces.stream().map(space -> new Verdict(space, probabilities)).toList());
    }

    private static ModelJarsDecisions.Decisions decisions(BiFunction<List<AnswerSpace>, String, List<Verdict>> answers) {
        return new ModelJarsDecisions.Decisions() {

            @Override
            public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                return answers.apply(spaces, state);
            }

            @Override
            public void close() {
            }
        };
    }

    /** Until {@code thread} is parked, as it is waiting for its turn. */
    private static void awaitWaiting(Thread thread) throws InterruptedException {
        for (int tries = 0; tries < 500 && thread.getState() != Thread.State.WAITING; tries++) {
            Thread.sleep(10);
        }
        assertThat(thread.getState()).isEqualTo(Thread.State.WAITING);
    }

    /** Three times as likely the first option as the second. */
    private static Verdict threeToOne(AnswerSpace space) {
        return new Verdict(space, new double[] { 0.75, 0.25 });
    }
}
