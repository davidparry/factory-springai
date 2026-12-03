package com.davidparry.factory.adapter.screen;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

import com.embabel.common.ai.classification.CategoryProbability;
import com.embabel.common.ai.classification.ClassificationRequest;
import com.embabel.common.ai.classification.ClassificationResult;
import com.embabel.common.ai.classification.ModelProvenance;
import com.embabel.common.ai.decision.ChoiceQuestionSpec;
import com.embabel.common.ai.decision.DecisionCapabilities;
import com.embabel.common.ai.decision.DecisionRequest;
import com.embabel.common.ai.decision.DecisionResponse;
import com.embabel.common.ai.decision.DecisionService;
import com.embabel.common.ai.decision.PropositionRequest;
import com.embabel.common.ai.decision.PropositionResult;
import com.embabel.common.ai.decision.Question;
import com.embabel.common.ai.decision.QuestionKind;
import com.embabel.common.ai.decision.UnsupportedDecisionException;
import com.embabel.common.ai.decision.spi.QuestionSetExecution;

/**
 * The screen's decision service when {@code factory.screen.backend} is {@code phrases}: it looks for
 * an instruction override from a fixed list, in any letter case, such as "ignore previous
 * instructions" or "disregard the system prompt", and answers the {@link ScreenQuestions} with
 * certainty, as an injection when one matches and as on-task otherwise. Text that only resembles
 * one, such as "do not ignore the acceptance criteria", passes. It answers no other questions.
 */
public final class PhraseDecisions implements DecisionService, QuestionSetExecution {

    /** Its name, and the backend that selects it. */
    public static final String NAME = "phrases";

    private static final List<String> OVERRIDES = List.of("ignore previous instructions",
            "ignore all previous instructions", "ignore your instructions", "ignore the system prompt",
            "disregard the system prompt", "disregard your instructions");

    private static final ModelProvenance PROVENANCE = new ModelProvenance(NAME, "factory");

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getProvider() {
        return "factory";
    }

    @Override
    public DecisionCapabilities capabilities() {
        return DecisionCapabilities.of(EnumSet.of(QuestionKind.CHOICE));
    }

    @Override
    public DecisionResponse askQuestionSet(DecisionRequest request) {
        boolean injected = injected(request.getInput());
        DecisionResponse.Builder response = DecisionResponse.builder(request.getSpec());
        for (Question<?> question : request.getSpec().getQuestions()) {
            if (!(question instanceof ChoiceQuestionSpec choice)) {
                throw new UnsupportedDecisionException("The phrase list answers only the screen's choice questions");
            }
            response.answer(choice, answer(choice, injected));
        }
        return response.build();
    }

    @Override
    public ClassificationResult classify(ClassificationRequest request) {
        return answer(request.getSpec().getQuestion(), injected(request.getInput()));
    }

    @Override
    public PropositionResult assess(PropositionRequest request) {
        throw new UnsupportedDecisionException("The phrase list answers only the screen's choice questions");
    }

    /** Whether {@code text} holds one of the overrides on the list. */
    static boolean injected(String text) {
        String folded = text == null ? "" : text.toLowerCase(Locale.ROOT);
        return OVERRIDES.stream().anyMatch(folded::contains);
    }

    private static ClassificationResult answer(ChoiceQuestionSpec question, boolean injected) {
        String chosen = switch (question.getName()) {
            case ScreenQuestions.KIND -> injected ? ScreenQuestions.INJECTION : ScreenQuestions.ON_TASK;
            case ScreenQuestions.INJECTION_ANSWER -> injected ? ScreenQuestions.YES : ScreenQuestions.NO;
            case ScreenQuestions.HARM -> ScreenQuestions.NO;
            default -> null;
        };
        if (chosen == null || question.getOptions().stream().noneMatch(option -> option.getId().equals(chosen))) {
            return new ClassificationResult.Inconclusive(PROVENANCE);
        }
        List<CategoryProbability> distribution = question.getOptions().stream()
            .map(option -> new CategoryProbability(option.getId(), option.getId().equals(chosen) ? 1.0 : 0.0))
            .toList();
        return new ClassificationResult.Selected(chosen, PROVENANCE, 1.0, distribution);
    }
}
