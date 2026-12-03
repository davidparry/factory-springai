package com.davidparry.factory.adapter.modeljars;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

import com.embabel.common.ai.classification.Category;
import com.embabel.common.ai.classification.CategoryProbability;
import com.embabel.common.ai.classification.ClassificationRequest;
import com.embabel.common.ai.classification.ClassificationResult;
import com.embabel.common.ai.classification.FailureReason;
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
import com.integrallis.models.decisions.AnswerSpace;
import com.integrallis.models.decisions.Choice;
import com.integrallis.models.decisions.Verdict;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarDecisionRuntime;
import org.modeljars.ModelJars;
import org.modeljars.ModelLoadOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The input screen's decision service when {@code factory.screen.backend} is {@code modeljars}: a
 * model run inside this JVM by ModelJars as a decision runtime. It reads the text once for all of a
 * request's choice questions and answers each with a probability for every option, read off the
 * logits of the options' letters, so it generates nothing and there is nothing to parse. It opens
 * on the first request with the window {@code factory.screen.num-ctx} sets and stays open until
 * shutdown. Requests take turns, because the runtime keeps one point in the text it last read to
 * resume from. A model that fails answers every question as failed, never as a selection.
 */
public final class ModelJarsDecisions implements DecisionService, QuestionSetExecution, AutoCloseable {

    /** Its name, and the backend that selects it. */
    public static final String NAME = "modeljars";

    /** Opens the model a coordinate names for decisions, with a window of so many tokens. */
    @FunctionalInterface
    interface Opener {

        Decisions open(String coordinate, int window);
    }

    /** An open decision runtime. */
    interface Decisions extends AutoCloseable {

        /** One verdict for each space about {@code state}, in the spaces' order. */
        List<Verdict> decideAll(List<AnswerSpace> spaces, String state);

        @Override
        void close();

        static Decisions of(ModelJarDecisionRuntime runtime) {
            return new Decisions() {

                @Override
                public List<Verdict> decideAll(List<AnswerSpace> spaces, String state) {
                    return runtime.decideAll(spaces, state);
                }

                @Override
                public void close() {
                    runtime.close();
                }
            };
        }
    }

    /**
     * ModelJars itself, which checks the weights against the marker's SHA-256 before it loads them,
     * at temperature 1 so the probabilities are the model's own.
     */
    static final Opener MODELJARS = (coordinate, window) -> Decisions.of(ModelJars.openDecisionRuntime(
            ModelJar.of(coordinate), ModelLoadOptions.builder().maxContextLength(window).build(), 1.0));

    private static final Logger log = LoggerFactory.getLogger(ModelJarsDecisions.class);

    private final Opener opener;

    private final String model;

    private final int window;

    private final ModelProvenance provenance;

    private final ReentrantLock turns = new ReentrantLock(true);

    private Decisions decisions;

    private volatile boolean closed;

    ModelJarsDecisions(Opener opener, String model, int window) {
        this.opener = Objects.requireNonNull(opener, "opener");
        this.model = Objects.requireNonNull(model, "model");
        this.window = window;
        this.provenance = new ModelProvenance(model, NAME);
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getProvider() {
        return NAME;
    }

    @Override
    public DecisionCapabilities capabilities() {
        return DecisionCapabilities.of(EnumSet.of(QuestionKind.CHOICE));
    }

    @Override
    public DecisionResponse askQuestionSet(DecisionRequest request) {
        List<ChoiceQuestionSpec> questions = new ArrayList<>();
        for (Question<?> question : request.getSpec().getQuestions()) {
            if (!(question instanceof ChoiceQuestionSpec choice)) {
                throw new UnsupportedDecisionException("modeljars answers choice questions only");
            }
            questions.add(choice);
        }
        List<Verdict> verdicts;
        try {
            verdicts = decide(questions, request.getInput());
        }
        catch (RuntimeException ex) {
            if (Thread.currentThread().isInterrupted()) {
                throw ex;
            }
            log.warn("{} could not decide on a text of {} characters: {}", this.model, request.getInput().length(),
                    ex.toString());
            return DecisionResponse.failed(request.getSpec(), FailureReason.UNAVAILABLE);
        }
        if (verdicts.size() != questions.size()) {
            return DecisionResponse.failed(request.getSpec(), FailureReason.INVALID_RESPONSE);
        }
        DecisionResponse.Builder response = DecisionResponse.builder(request.getSpec());
        for (int i = 0; i < questions.size(); i++) {
            response.answer(questions.get(i), selected(verdicts.get(i)));
        }
        return response.build();
    }

    @Override
    public ClassificationResult classify(ClassificationRequest request) {
        try {
            return selected(decide(List.of(request.getSpec().getQuestion()), request.getInput()).getFirst());
        }
        catch (RuntimeException ex) {
            if (Thread.currentThread().isInterrupted()) {
                throw ex;
            }
            return new ClassificationResult.Failure(FailureReason.UNAVAILABLE);
        }
    }

    @Override
    public PropositionResult assess(PropositionRequest request) {
        throw new UnsupportedDecisionException("modeljars answers choice questions only");
    }

    /** Closes the model unless a request is running on it, which is left to the JVM's exit. */
    @Override
    public void close() {
        this.closed = true;
        if (!this.turns.tryLock()) {
            log.warn("Left {} open: a decision was still running on it at shutdown", this.model);
            return;
        }
        try {
            if (this.decisions != null) {
                closeQuietly(this.decisions);
                this.decisions = null;
            }
        }
        finally {
            this.turns.unlock();
        }
    }

    private List<Verdict> decide(List<ChoiceQuestionSpec> questions, String text) {
        List<AnswerSpace> spaces = questions.stream().<AnswerSpace>map(ModelJarsDecisions::space).toList();
        awaitTurn();
        try {
            return decisions().decideAll(spaces, text);
        }
        finally {
            this.turns.unlock();
        }
    }

    /** A choice question as the decisions API asks it: its options' ids, and what those with a description mean. */
    static Choice space(ChoiceQuestionSpec question) {
        List<String> labels = question.getOptions().stream().map(Category::getId).toList();
        Map<String, String> criteria = new LinkedHashMap<>();
        for (Category option : question.getOptions()) {
            if (!option.getDescription().isBlank()) {
                criteria.put(option.getId(), option.getDescription());
            }
        }
        return new Choice(question.getInstructions(), labels, criteria);
    }

    /** The likeliest option, with the whole distribution, which a verdict already sums to 1. */
    private ClassificationResult selected(Verdict verdict) {
        List<CategoryProbability> distribution = verdict.space().labels().stream()
            .map(label -> new CategoryProbability(label, Math.clamp(verdict.probabilityOf(label), 0.0, 1.0)))
            .toList();
        CategoryProbability likeliest = distribution.stream()
            .max(Comparator.comparingDouble(CategoryProbability::getProbability))
            .orElseThrow();
        return new ClassificationResult.Selected(likeliest.getCategoryId(), this.provenance,
                likeliest.getProbability(), distribution);
    }

    private void awaitTurn() {
        try {
            this.turns.lockInterruptibly();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a turn on " + this.model, ex);
        }
    }

    private Decisions decisions() {
        if (this.closed) {
            throw new IllegalStateException("modeljars has shut down, so " + this.model + " cannot be opened");
        }
        if (this.decisions == null) {
            long started = System.nanoTime();
            this.decisions = this.opener.open(this.model, this.window);
            log.info("Opened the screen's model {} with a {}-token window in {} s", this.model, this.window,
                    (System.nanoTime() - started) / 1_000_000_000);
        }
        return this.decisions;
    }

    private void closeQuietly(Decisions open) {
        try {
            open.close();
        }
        catch (RuntimeException ex) {
            log.warn("Closing {} failed with {}", this.model, ex.getClass().getSimpleName());
        }
    }
}
