package com.davidparry.factory.adapter.improvement;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.run.ScreenDecision;

/**
 * The pass the current thread is recording, and the store those rows go to. A factory pass binds a
 * frame in {@link com.davidparry.factory.adapter.improvement.ImprovementRunObserver}; model, tool
 * and screen calls append to it. An improvement agent's own calls are not recorded, and a thread
 * with no open pass records nothing. Prompt text is not logged.
 */
public final class Replay {

    private static volatile ImprovementStore store = ImprovementStore.none();

    private static final ThreadLocal<Deque<Frame>> FRAMES = ThreadLocal.withInitial(ArrayDeque::new);

    private Replay() {
    }

    /** Later recordings go to {@code next}. A null store records nothing. */
    public static void use(ImprovementStore next) {
        store = next == null ? ImprovementStore.none() : next;
    }

    /** Starts recording {@code passId} on this thread. */
    public static void open(UUID passId) {
        if (passId == null) {
            return;
        }
        FRAMES.get().push(new Frame(passId, null, null, null));
    }

    /** Stops recording on this thread. */
    public static void close() {
        FRAMES.remove();
    }

    /**
     * Records the next calls as {@code agent}'s, nested under the agent already on the thread.
     * Returns whether a frame was pushed, which {@link #unnest} needs.
     */
    public static boolean nest(String agent) {
        Frame current = current();
        if (current == null || agent == null) {
            return false;
        }
        FRAMES.get().push(new Frame(current.passId, agent, current.agent, current.attempt));
        return true;
    }

    /** Pops the frame {@link #nest} pushed when {@code nested} is true. */
    public static void unnest(boolean nested) {
        if (nested) {
            Deque<Frame> frames = FRAMES.get();
            if (!frames.isEmpty()) {
                frames.pop();
            }
        }
    }

    /** The attempt number later model and tool rows carry. */
    public static void attempt(int number) {
        Frame current = current();
        if (current != null) {
            current.attempt = number;
        }
    }

    /** One model turn: the prompt the model was given and the reply it sent back. */
    public static void model(String model, String prompt, String reply) {
        append(TurnKind.MODEL, model, "prompt:\n" + prompt + "\nreply:\n" + reply);
    }

    /** One tool call: the arguments, the result the tool returned, and the text the model was shown. */
    public static void tool(String name, String input, String raw, String capped) {
        append(TurnKind.TOOL, name, "input:\n" + nullToEmpty(input) + "\nraw:\n" + nullToEmpty(raw) + "\ncapped:\n"
                + nullToEmpty(capped));
    }

    /** One screen decision. */
    public static void screen(ScreenDecision decision) {
        Objects.requireNonNull(decision, "decision");
        Frame current = current();
        if (current == null) {
            return;
        }
        write(new TurnDraft(null, null, null, null, TurnKind.SCREEN, "cached: " + decision.cached() + "\noutcome: "
                + decision.outcome() + "\nquestions:\n" + nullToEmpty(decision.questions()) + "\nscores:\n"
                + nullToEmpty(decision.scores()) + "\ntext:\n" + nullToEmpty(decision.text())));
    }

    /** The context entries a call kept and the ones it left out. */
    public static void context(String model, List<String> included, List<String> omitted) {
        append(TurnKind.CONTEXT, model, "included: " + included + "\nomitted: " + omitted);
    }

    /** The pack text that was in force for the current agent. */
    public static void pack(String text) {
        append(TurnKind.PACK, null, nullToEmpty(text));
    }

    /** The pass's metric snapshot. */
    public static void metrics(String text) {
        Frame current = current();
        if (current == null) {
            return;
        }
        write(new TurnDraft(null, null, null, null, TurnKind.METRICS, nullToEmpty(text)));
    }

    private static void append(TurnKind kind, String model, String payload) {
        Frame current = current();
        if (current == null || improvementAgent(current.agent)) {
            return;
        }
        write(new TurnDraft(current.agent, current.attempt, current.parent, model, kind, payload));
    }

    private static void write(TurnDraft turn) {
        Frame current = current();
        if (current == null) {
            return;
        }
        store.append(current.passId, turn);
    }

    private static Frame current() {
        Deque<Frame> frames = FRAMES.get();
        return frames.isEmpty() ? null : frames.peek();
    }

    /** An improvement-workflow agent, whose calls must not be recorded, so it cannot enqueue itself. */
    public static boolean improvementAgent(String agent) {
        return agent != null && agent.startsWith("improvement.");
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }

    private static final class Frame {

        private final UUID passId;

        private final String agent;

        private final String parent;

        private Integer attempt;

        private Frame(UUID passId, String agent, String parent, Integer attempt) {
            this.passId = passId;
            this.agent = agent;
            this.parent = parent;
            this.attempt = attempt;
        }
    }
}
