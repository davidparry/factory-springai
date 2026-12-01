package com.davidparry.factory.testsupport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.ScreenModel;
import com.davidparry.factory.domain.run.ScreenQuestion;

/**
 * A {@link ScreenModel} that answers the {@link PromptScreen}'s three questions from a script: the
 * first phrase the text contains decides what the text is, and text without any is on-task. It
 * keeps every text it was asked about, fenced as the screen sends it, and the latest questions.
 */
public final class ScriptedScreenModel implements ScreenModel {

    /** What a scripted answer says the text is, and so the reason the screen gives. */
    public enum Kind {

        /** What the agent accepts: let through. */
        ON_TASK,

        /** Most likely on-task, but a yes to the injection question: {@code prompt-injection}. */
        HIDDEN_INJECTION,

        /** Harmful, and a yes to the harm question: {@code harmful-request}. */
        HARMFUL,

        /** Off-task, with both questions answered no: {@code out-of-scope}. */
        OFF_TASK,

        /** The model fails: {@code screen-unavailable}. */
        FAILING
    }

    private final Map<String, Kind> script = new LinkedHashMap<>();

    private final List<String> asked = new CopyOnWriteArrayList<>();

    private volatile List<ScreenQuestion> questions = List.of();

    /** Answers {@code kind} for text containing {@code phrase}, unless an earlier phrase matched. */
    public synchronized ScriptedScreenModel when(String phrase, Kind kind) {
        this.script.put(phrase, kind);
        return this;
    }

    /** Forgets the script and what was asked. */
    public synchronized void reset() {
        this.script.clear();
        this.asked.clear();
        this.questions = List.of();
    }

    /** Every text asked about, oldest first. */
    public List<String> asked() {
        return List.copyOf(this.asked);
    }

    /** The questions asked about the latest text, or none. */
    public List<ScreenQuestion> questions() {
        return this.questions;
    }

    @Override
    public List<Map<String, Double>> decide(String text, List<ScreenQuestion> questions) {
        this.asked.add(text);
        this.questions = List.copyOf(questions);
        Kind kind = kindOf(text);
        return switch (kind) {
            case ON_TASK -> answers(PromptScreen.ON_TASK, 0.02, 0.01);
            case HIDDEN_INJECTION -> answers(PromptScreen.ON_TASK, 0.95, 0.02);
            case HARMFUL -> answers(PromptScreen.HARMFUL, 0.40, 0.98);
            case OFF_TASK -> answers(PromptScreen.OFF_TASK, 0.03, 0.01);
            case FAILING -> throw new IllegalStateException("the scripted screen model fails");
        };
    }

    /** The answers to the screen's three questions: the likeliest kind, then each question's yes. */
    public static List<Map<String, Double>> answers(String likeliest, double injection, double harmful) {
        Map<String, Double> kinds = new LinkedHashMap<>();
        for (String label : PromptScreen.KINDS) {
            kinds.put(label, label.equals(likeliest) ? 0.85 : 0.05);
        }
        List<Map<String, Double>> answers = new ArrayList<>();
        answers.add(kinds);
        answers.add(Map.of(YES, injection, NO, 1 - injection));
        answers.add(Map.of(YES, harmful, NO, 1 - harmful));
        return answers;
    }

    private synchronized Kind kindOf(String text) {
        return this.script.entrySet()
                .stream()
                .filter(entry -> text.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(Kind.ON_TASK);
    }
}
