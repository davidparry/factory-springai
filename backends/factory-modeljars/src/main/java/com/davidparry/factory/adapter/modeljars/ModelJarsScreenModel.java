package com.davidparry.factory.adapter.modeljars;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

import com.integrallis.models.decisions.AnswerSpace;
import com.integrallis.models.decisions.Choice;
import com.integrallis.models.decisions.Verdict;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarDecisionRuntime;
import org.modeljars.ModelJarDescriptor;
import org.modeljars.ModelJars;
import org.modeljars.ModelLoadOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelRoleCatalog;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.run.ScreenModel;
import com.davidparry.factory.domain.run.ScreenQuestion;

/**
 * The screen's model, run inside this JVM by ModelJars as a decision runtime. It reads the text once
 * for all of the questions and answers each with a probability for every label, read off the logits
 * of the labels' letters, so it generates nothing and there is nothing to parse. It opens on the
 * first screen with the window {@code factory.screen.num-ctx} sets and stays open until shutdown.
 * Screens take turns, because the runtime keeps one point in the text it last read to resume from.
 */
public final class ModelJarsScreenModel implements ScreenModel, AutoCloseable {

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

    /** Opens a marker's decision runtime with these load options, at this temperature. */
    @FunctionalInterface
    interface DecisionRuntimes {

        ModelJarDecisionRuntime open(ModelJar jar, ModelLoadOptions options, double temperature);
    }

    /**
     * ModelJars itself, which checks the weights against the marker's SHA-256 before it loads them,
     * at temperature 1 so the probabilities are the model's own.
     */
    static final Opener MODELJARS = opening(ModelJars::openDecisionRuntime);

    private static final Logger log = LoggerFactory.getLogger(ModelJarsScreenModel.class);

    private static final String KEY = "factory.screen.model";

    private final Opener opener;

    private final String model;

    private final int window;

    private final ReentrantLock turns = new ReentrantLock(true);

    private Decisions decisions;

    private volatile boolean closed;

    ModelJarsScreenModel(Opener opener, String model, int window) {
        this.opener = Objects.requireNonNull(opener, "opener");
        this.model = Objects.requireNonNull(model, "model");
        this.window = window;
    }

    /** Opens the marker a coordinate names through {@code runtimes}, its context as long as the window, at temperature 1. */
    static Opener opening(DecisionRuntimes runtimes) {
        return (coordinate, window) -> Decisions.of(runtimes.open(ModelJar.of(coordinate),
                ModelLoadOptions.builder().maxContextLength(window).build(), 1.0));
    }

    /**
     * Refuses a model the screen may not run or could not open: one not named by the full coordinate of
     * a marker on the classpath, off {@code factory.models.allowed}, without a profile pinning the marker's
     * weights, or in a JVM started without the flags inference needs.
     */
    static void requireServable(String model, ModelJarsCatalog catalog, ModelProfiles profiles,
            ModelRoleCatalog allowList, List<String> missingJvmFlags) {
        ModelJarDescriptor marker = catalog.marker(model)
            .orElseThrow(() -> new IllegalStateException(
                    "%s is '%s', which names no ModelJars marker on the classpath; name a packaged marker by its full Maven coordinate, group:artifact:version"
                        .formatted(KEY, model)));
        allowList.requireAllowed(model);
        ModelProfile profile = profiles.find(model)
            .orElseThrow(() -> new IllegalStateException(
                    "%s is '%s', which has no profile; add one with the marker's digest to models/profiles.yml or factory.models.profiles.[%s]"
                        .formatted(KEY, model, model)));
        String digest = marker.sha256().map(ModelJarsSupport.DIGEST::concat).orElse(null);
        if (!Objects.equals(profile.digest(), digest)) {
            throw new IllegalStateException(
                    "%s is '%s', whose profile pins %s but whose marker pins %s; set the profile's digest to the marker's, in models/profiles.yml or factory.models.profiles.[%s]"
                        .formatted(KEY, model, profile.digest() == null ? "no build" : profile.digest(), digest,
                                model));
        }
        if (!missingJvmFlags.isEmpty()) {
            throw new IllegalStateException(
                    "%s is '%s', which modeljars runs inside this JVM, but the JVM started without %s; start java with %s, or set JDK_JAVA_OPTIONS to them"
                        .formatted(KEY, model, String.join(" and ", missingJvmFlags),
                                String.join(" ", ModelJarsSupport.JVM_FLAGS)));
        }
    }

    @Override
    public List<Map<String, Double>> decide(String text, List<ScreenQuestion> questions) {
        List<AnswerSpace> spaces = questions.stream()
            .<AnswerSpace>map(question -> new Choice(question.question(), question.labels(), question.criteria()))
            .toList();
        awaitTurn();
        try {
            return decisions().decideAll(spaces, text).stream().map(ModelJarsScreenModel::probabilities).toList();
        }
        catch (RuntimeException ex) {
            log.warn("{} could not screen a text of {} characters: {}", this.model, text.length(), ex.toString());
            throw ex;
        }
        finally {
            this.turns.unlock();
        }
    }

    /** Closes the model unless a screen is running on it, which is left to the JVM's exit. */
    @Override
    public void close() {
        this.closed = true;
        if (!this.turns.tryLock()) {
            log.warn("Left the screen's model {} open: a screen was still running on it at shutdown", this.model);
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

    private void awaitTurn() {
        try {
            this.turns.lockInterruptibly();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a turn on the screen's model " + this.model,
                    ex);
        }
    }

    private Decisions decisions() {
        if (this.closed) {
            throw new IllegalStateException("modeljars has shut down, so the screen's model " + this.model
                    + " cannot be opened");
        }
        if (this.decisions == null) {
            long started = System.nanoTime();
            this.decisions = this.opener.open(this.model, this.window);
            log.info("Opened the screen's model {} with a {}-token window in {} s", this.model, this.window,
                    (System.nanoTime() - started) / 1_000_000_000);
        }
        return this.decisions;
    }

    private static Map<String, Double> probabilities(Verdict verdict) {
        Map<String, Double> answer = new LinkedHashMap<>();
        for (String label : verdict.space().labels()) {
            answer.put(label, verdict.probabilityOf(label));
        }
        return answer;
    }

    private void closeQuietly(Decisions open) {
        try {
            open.close();
        }
        catch (RuntimeException ex) {
            log.warn("Closing the screen's model {} failed with {}", this.model, ex.getClass().getSimpleName());
        }
    }
}
