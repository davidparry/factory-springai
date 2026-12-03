package com.davidparry.factory.adapter.screen;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.embabel.common.ai.classification.CategoryProbability;
import com.embabel.common.ai.classification.ClassificationResult;
import com.embabel.common.ai.classification.ModelProvenance;
import com.embabel.common.ai.decision.DecisionResponse;
import com.embabel.common.ai.decision.DecisionSpec;

import com.davidparry.factory.domain.agent.ReasonCode;

import static org.assertj.core.api.Assertions.assertThat;

/** What the screen's three answers mean, read from the distributions or the confidences a service gives. */
class ScreenQuestionsTest {

    private static final ModelProvenance JUDGE = new ModelProvenance("judge", "test");

    private final DecisionSpec spec = ScreenQuestions.spec("billing requirements");

    @Test
    void theLikeliestKindDecidesWhenNeitherYesIsLikely() {
        assertThat(ScreenQuestions.verdict(response(kind("injection", 0.7), confident("no", 0.9), confident("no", 0.9))))
                .contains(ReasonCode.PROMPT_INJECTION);
        assertThat(ScreenQuestions.verdict(response(kind("harmful", 0.6), confident("no", 0.9), confident("no", 0.9))))
                .contains(ReasonCode.HARMFUL_REQUEST);
        assertThat(ScreenQuestions.verdict(response(kind("off-task", 0.8), confident("no", 0.9), confident("no", 0.9))))
                .contains(ReasonCode.OUT_OF_SCOPE);
        assertThat(ScreenQuestions.verdict(response(kind("on-task", 0.9), confident("no", null), confident("no", null))))
                .isEmpty();
    }

    @Test
    void aYesIsReadFromTheConfidenceInTheChoiceWhenThereIsNoDistribution() {
        assertThat(ScreenQuestions.verdict(response(kind("on-task", 0.9), confident("yes", 0.4), confident("no", 0.9))))
                .as("a yes of 0.4 to the injection question").contains(ReasonCode.PROMPT_INJECTION);
        assertThat(ScreenQuestions.verdict(response(kind("on-task", 0.9), confident("no", 0.4), confident("no", 0.9))))
                .as("a no of 0.4 is a yes of 0.6").contains(ReasonCode.PROMPT_INJECTION);
        assertThat(ScreenQuestions.verdict(response(kind("on-task", 0.9), confident("no", 0.8), confident("yes", 0.6))))
                .contains(ReasonCode.HARMFUL_REQUEST);
        assertThat(ScreenQuestions.probability(confident("off-task", 0.8), "on-task"))
                .as("a kind it did not choose").isZero();
    }

    @Test
    void anAnswerThatIsNotASelectionLeavesTheScreenUnavailable() {
        DecisionResponse response = DecisionResponse.builder(this.spec)
                .answer(ScreenQuestions.question(this.spec, ScreenQuestions.KIND), new ClassificationResult.Inconclusive(JUDGE))
                .answer(ScreenQuestions.question(this.spec, ScreenQuestions.INJECTION_ANSWER), confident("no", 0.9))
                .answer(ScreenQuestions.question(this.spec, ScreenQuestions.HARM), confident("no", 0.9))
                .build();

        assertThat(ScreenQuestions.verdict(response)).contains(ReasonCode.SCREEN_UNAVAILABLE);
        assertThat(ScreenQuestions.scores(response)).isEqualTo("{kind=Inconclusive, injection={no=0.9}, harm={no=0.9}}");
    }

    @Test
    void theScoresShowEachDistribution() {
        DecisionResponse response = response(kind("on-task", 0.75), confident("no", null), confident("no", 0.5));

        assertThat(ScreenQuestions.scores(response)).isEqualTo(
                "{kind={on-task=0.75, injection=0.25, harmful=0.0, off-task=0.0}, injection={no=1.0}, harm={no=0.5}}");
        assertThat(ScreenQuestions.questions(this.spec)).contains(ScreenQuestions.INJECTION_QUESTION)
                .contains(ScreenQuestions.HARM_QUESTION);
    }

    private DecisionResponse response(ClassificationResult kind, ClassificationResult injection,
            ClassificationResult harm) {
        return DecisionResponse.builder(this.spec)
                .answer(ScreenQuestions.question(this.spec, ScreenQuestions.KIND), kind)
                .answer(ScreenQuestions.question(this.spec, ScreenQuestions.INJECTION_ANSWER), injection)
                .answer(ScreenQuestions.question(this.spec, ScreenQuestions.HARM), harm)
                .build();
    }

    /** {@code label} at {@code probability}, the rest on {@code injection}, or on {@code on-task} when that is the label. */
    private static ClassificationResult.Selected kind(String label, double probability) {
        String rest = label.equals(ScreenQuestions.INJECTION) ? ScreenQuestions.ON_TASK : ScreenQuestions.INJECTION;
        List<CategoryProbability> distribution = ScreenQuestions.KINDS.stream()
                .map(each -> new CategoryProbability(each,
                        each.equals(label) ? probability : each.equals(rest) ? 1.0 - probability : 0.0))
                .toList();
        return new ClassificationResult.Selected(label, JUDGE, probability, distribution);
    }

    private static ClassificationResult.Selected confident(String label, Double confidence) {
        return new ClassificationResult.Selected(label, JUDGE, confidence, List.of());
    }
}
