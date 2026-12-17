package com.davidparry.factory.domain.memory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The question in an answer written as {@code Q: ... A: ...}, and the subject an answer is filed
 * under, so that answers to the same question share it: a session projection shows the newest of
 * them, and long-term memory lets the newest supersede the rest.
 */
public final class Questions {

    public static final String SUBJECT_PREFIX = "qa:";

    private Questions() {
    }

    /** What comes before {@code A:}, without a leading {@code Q:}; the whole text when there is no {@code A:}. */
    public static String in(String text) {
        String stripped = text.strip();
        int answer = stripped.indexOf("A:");
        String question = answer > 0 ? stripped.substring(0, answer) : stripped;
        return question.replaceFirst("^\\s*Q:\\s*", "").strip();
    }

    /** {@code qa:} and the question, so wordings that differ only in case, spacing or end punctuation share it. */
    public static String subjectOf(String text) {
        return SUBJECT_PREFIX + in(text).replaceAll("\\s+", " ").replaceAll("[\\s?.!]+$", "").toLowerCase(Locale.ROOT);
    }

    /** Whether {@code text} asks a question and gives no answer: it opens with {@code Q:} and nothing follows any {@code A:}. */
    public static boolean unanswered(String text) {
        String stripped = text.strip();
        if (!stripped.startsWith("Q:")) {
            return false;
        }
        int answer = stripped.indexOf("A:");
        return answer < 0 || stripped.substring(answer + 2).isBlank();
    }

    /** The question {@code subject} names when it is a {@code qa:} subject, otherwise the question in {@code text}. */
    public static String of(String subject, String text) {
        if (subject.startsWith(SUBJECT_PREFIX) && subject.length() > SUBJECT_PREFIX.length()) {
            return subject.substring(SUBJECT_PREFIX.length());
        }
        return in(text);
    }

    /** The question's words longer than two characters, lower-cased; the whole question when it has none. */
    public static Set<String> wordsOf(String question) {
        String lower = question.toLowerCase(Locale.ROOT);
        Set<String> words = new HashSet<>(Arrays.stream(lower.split("[^\\p{L}\\p{N}]+"))
                .filter(word -> word.length() > 2)
                .toList());
        return words.isEmpty() ? Set.of(lower) : words;
    }
}
