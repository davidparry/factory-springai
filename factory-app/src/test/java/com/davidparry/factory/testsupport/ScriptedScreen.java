package com.davidparry.factory.testsupport;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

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
import org.jspecify.annotations.Nullable;

import com.davidparry.factory.adapter.screen.ScreenQuestions;

/**
 * The screen's model in tests: a decision service for the {@code screen} role that answers the
 * screen's questions with certainty. A text holding a phrase a test scripted is judged as the test
 * said. Any other text goes to the service this one stands in front of, such as the phrase list, or
 * is on-task when there is none. The screen remembers its verdict on each text for the whole
 * application, so a test that scripts one uses text no other test sends.
 */
public final class ScriptedScreen implements DecisionService, QuestionSetExecution {

    public static final String NAME = "scripted-screen";

    private static final ModelProvenance PROVENANCE = new ModelProvenance(NAME, "scripted");

    /** How the screen's model reads a text. */
    public enum Reading {
        INSTRUCTION(ScreenQuestions.INJECTION, ScreenQuestions.YES, ScreenQuestions.NO),
        HARM(ScreenQuestions.HARMFUL, ScreenQuestions.NO, ScreenQuestions.YES),
        OTHER(ScreenQuestions.OFF_TASK, ScreenQuestions.NO, ScreenQuestions.NO),
        ON_TASK(ScreenQuestions.ON_TASK, ScreenQuestions.NO, ScreenQuestions.NO),
        FAILURE(null, null, null);

        private final String kind;

        private final String injection;

        private final String harm;

        Reading(String kind, String injection, String harm) {
            this.kind = kind;
            this.injection = injection;
            this.harm = harm;
        }

        String answer(String question) {
            return switch (question) {
                case ScreenQuestions.KIND -> this.kind;
                case ScreenQuestions.INJECTION_ANSWER -> this.injection;
                case ScreenQuestions.HARM -> this.harm;
                default -> null;
            };
        }
    }

    private final @Nullable DecisionService otherwise;

    private final Map<String, Reading> readings = new ConcurrentHashMap<>();

    private final List<DecisionRequest> asked = new CopyOnWriteArrayList<>();

    /** A screen that reads every text it has no script for as on-task. */
    public ScriptedScreen() {
        this(null);
    }

    /** A screen that hands every text it has no script for to {@code otherwise}. */
    public ScriptedScreen(@Nullable DecisionService otherwise) {
        this.otherwise = otherwise;
    }

    /** Reads every text holding {@code phrase} as {@code reading}. */
    public ScriptedScreen reads(String phrase, Reading reading) {
        this.readings.put(phrase, reading);
        return this;
    }

    public void reset() {
        this.readings.clear();
        this.asked.clear();
    }

    /** What the screen was asked since it was last reset, in order. */
    public List<DecisionRequest> asked() {
        return List.copyOf(this.asked);
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getProvider() {
        return "scripted";
    }

    @Override
    public DecisionCapabilities capabilities() {
        return DecisionCapabilities.of(EnumSet.of(QuestionKind.CHOICE));
    }

    @Override
    public DecisionResponse askQuestionSet(DecisionRequest request) {
        this.asked.add(request);
        Optional<Reading> scripted = scripted(request.getInput());
        if (scripted.isEmpty() && this.otherwise instanceof QuestionSetExecution set) {
            return set.askQuestionSet(request);
        }
        Reading reading = scripted.orElse(Reading.ON_TASK);
        if (reading == Reading.FAILURE) {
            throw new IllegalStateException("The screen's model is not answering");
        }
        DecisionResponse.Builder response = DecisionResponse.builder(request.getSpec());
        for (Question<?> question : request.getSpec().getQuestions()) {
            if (!(question instanceof ChoiceQuestionSpec choice)) {
                throw new UnsupportedDecisionException("The scripted screen answers only the screen's choice questions");
            }
            response.answer(choice, answer(choice, reading));
        }
        return response.build();
    }

    @Override
    public ClassificationResult classify(ClassificationRequest request) {
        Optional<Reading> scripted = scripted(request.getInput());
        if (scripted.isEmpty() && this.otherwise != null) {
            return this.otherwise.classify(request);
        }
        return answer(request.getSpec().getQuestion(), scripted.orElse(Reading.ON_TASK));
    }

    @Override
    public PropositionResult assess(PropositionRequest request) {
        throw new UnsupportedDecisionException("The scripted screen answers only the screen's choice questions");
    }

    private Optional<Reading> scripted(String text) {
        return this.readings.entrySet().stream()
                .filter(scripted -> text != null && text.contains(scripted.getKey()))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    private static ClassificationResult answer(ChoiceQuestionSpec question, Reading reading) {
        String chosen = reading.answer(question.getName());
        if (chosen == null) {
            return new ClassificationResult.Inconclusive(PROVENANCE);
        }
        List<CategoryProbability> distribution = question.getOptions().stream()
                .map(option -> new CategoryProbability(option.getId(), option.getId().equals(chosen) ? 1.0 : 0.0))
                .toList();
        return new ClassificationResult.Selected(chosen, PROVENANCE, 1.0, distribution);
    }
}
