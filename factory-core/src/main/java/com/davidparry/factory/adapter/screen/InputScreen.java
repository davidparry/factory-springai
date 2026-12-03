package com.davidparry.factory.adapter.screen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import com.embabel.common.ai.decision.DecisionResponse;
import com.embabel.common.ai.decision.DecisionService;
import com.embabel.common.ai.decision.DecisionSpec;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.run.ScreenDecision;
import com.davidparry.factory.domain.run.ScreenListener;

/**
 * Screens text sent to the factory before any agent reads it, by asking the Embabel decision
 * service on the {@value #ROLE} role the {@link ScreenQuestions}. Which service that is,
 * {@code factory.screen.backend} chooses: {@code phrases} looks only for instruction overrides from a
 * fixed list, {@code modeljars} judges each text with a model inside this JVM, and {@code llm} asks
 * the model {@code embabel.models.decision.roles.screen} names. A refusal makes the pass escalate the
 * run with its reason.
 *
 * <p>The text is fenced, so the service reads it as the thing it judges and never as part of a
 * question, and long text is judged in overlapping chunks, refused when any chunk is. The verdicts on
 * the 1,024 texts screened most recently are kept in memory, so requirements the run screens on every
 * pass are judged once. A reviewer can allow a text. That allowance is checked before the cache, and
 * it drops a cached refusal. It lives in this process, as the cache does. A service that fails, or
 * answers in a way the screen cannot read, refuses the text with {@code screen-unavailable} rather
 * than letting it through, and that verdict is not kept; if the thread was interrupted, as at
 * shutdown, the failure ends the pass instead, and the run is screened again on its next one.
 */
public final class InputScreen {

    /** The decision role the screen asks. */
    public static final String ROLE = "screen";

    /** The outcome of a text the screen let through. */
    public static final String ALLOWED = "allowed";

    /** Fits an 8,192-token window with the questions, even at a token per character. */
    static final int CHUNK_CHARS = 6_000;

    /** Long enough that a sentence cut at one chunk's end is read whole at the start of the next. */
    static final int OVERLAP_CHARS = 300;

    /** How many texts' verdicts are kept, the least recently screened forgotten first. */
    static final int REMEMBERED = 1_024;

    private static final String OPEN = "<<<";

    private static final String CLOSE = ">>>";

    private final DecisionSpec spec;

    private final int chunkChars;

    private final ScreenListener listener;

    private final Set<String> allowances = new HashSet<>();

    private final Map<String, Optional<ReasonCode>> verdicts = new LinkedHashMap<>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Optional<ReasonCode>> eldest) {
            return size() > REMEMBERED;
        }
    };

    /**
     * The screen judging text against {@code scope}, what the agent that reads it first accepts,
     * and reporting each decision to {@code listener}.
     */
    public InputScreen(String scope, ScreenListener listener) {
        this(scope, listener, CHUNK_CHARS);
    }

    InputScreen(String scope, ScreenListener listener, int chunkChars) {
        Objects.requireNonNull(scope, "scope");
        if (scope.isBlank()) {
            throw new IllegalArgumentException("The screen needs the scope of the agent that reads the text first");
        }
        if (chunkChars <= 2 * OVERLAP_CHARS) {
            throw new IllegalArgumentException("A chunk needs more than twice the overlap of %d characters, not %d"
                .formatted(OVERLAP_CHARS, chunkChars));
        }
        this.spec = ScreenQuestions.spec(scope.strip());
        this.listener = listener == null ? ScreenListener.none() : listener;
        this.chunkChars = chunkChars;
    }

    /**
     * Lets {@code text} through on later inspections in this process, including a refusal the cache
     * was holding.
     */
    public void allow(String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        String key = digest(text);
        synchronized (this.verdicts) {
            this.allowances.add(key);
            this.verdicts.remove(key);
        }
    }

    /** The reason {@code text} must not reach an agent, or empty when it may, asking {@code decider}'s service. */
    public Optional<ReasonCode> inspect(String text, Supplier<DecisionService> decider) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String key = digest(text);
        String questions = ScreenQuestions.questions(this.spec);
        synchronized (this.verdicts) {
            if (this.allowances.contains(key)) {
                this.verdicts.remove(key);
                return heard(false, ALLOWED, "", text, "", Optional.empty());
            }
            Optional<ReasonCode> known = this.verdicts.get(key);
            if (known != null) {
                return heard(true, known.map(ReasonCode::code).orElse(ALLOWED), questions, text, "", known);
            }
        }
        Optional<ReasonCode> verdict;
        String scores;
        try {
            Judged judged = judge(decider.get(), text);
            verdict = judged.verdict();
            scores = judged.scores();
        }
        catch (RuntimeException ex) {
            if (Thread.currentThread().isInterrupted()) {
                throw ex;
            }
            return heard(false, ReasonCode.SCREEN_UNAVAILABLE.code(), questions, text, "",
                    Optional.of(ReasonCode.SCREEN_UNAVAILABLE));
        }
        if (verdict.filter(ReasonCode.SCREEN_UNAVAILABLE::equals).isEmpty()) {
            synchronized (this.verdicts) {
                this.verdicts.put(key, verdict);
            }
        }
        return heard(false, verdict.map(ReasonCode::code).orElse(ALLOWED), questions, text, scores, verdict);
    }

    private Optional<ReasonCode> heard(boolean cached, String outcome, String questions, String text, String scores,
            Optional<ReasonCode> verdict) {
        this.listener.heard(new ScreenDecision(cached, outcome, questions, text, scores));
        return verdict;
    }

    private Judged judge(DecisionService decider, String text) {
        StringBuilder scores = new StringBuilder();
        for (String chunk : chunks(text, this.chunkChars)) {
            DecisionResponse response = decider.ask(fenced(chunk), this.spec);
            scores.append(ScreenQuestions.scores(response)).append('\n');
            Optional<ReasonCode> verdict = ScreenQuestions.verdict(response);
            if (verdict.isPresent()) {
                return new Judged(verdict, scores.toString());
            }
        }
        return new Judged(Optional.empty(), scores.toString());
    }

    private record Judged(Optional<ReasonCode> verdict, String scores) {
    }

    /** {@code text} between markers it cannot contain, so it cannot end its fence early. */
    static String fenced(String text) {
        String inside = text;
        while (inside.contains(OPEN) || inside.contains(CLOSE)) {
            inside = inside.replace(OPEN, "").replace(CLOSE, "");
        }
        return "Text sent to the factory, between the markers:\n" + OPEN + "\n" + inside + "\n" + CLOSE;
    }

    /**
     * {@code text} in pieces of at most {@code size} characters, each starting {@link #OVERLAP_CHARS}
     * before the last one ended, and cut at whitespace in a piece's last fifth where there is some.
     */
    static List<String> chunks(String text, int size) {
        if (text.length() <= size) {
            return List.of(text);
        }
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (true) {
            int end = Math.min(start + size, text.length());
            if (end < text.length()) {
                int cut = end;
                while (cut > start + size * 4 / 5 && !Character.isWhitespace(text.charAt(cut - 1))) {
                    cut--;
                }
                end = cut > start + size * 4 / 5 ? cut : end;
                if (Character.isLowSurrogate(text.charAt(end))) {
                    end--;
                }
            }
            chunks.add(text.substring(start, end));
            if (end == text.length()) {
                return chunks;
            }
            start = end - OVERLAP_CHARS;
            if (Character.isLowSurrogate(text.charAt(start))) {
                start--;
            }
        }
    }

    private static String digest(String text) {
        try {
            return HexFormat.of()
                .formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("This JVM has no SHA-256", ex);
        }
    }
}
