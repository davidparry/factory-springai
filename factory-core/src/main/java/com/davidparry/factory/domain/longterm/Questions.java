package com.davidparry.factory.domain.longterm;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** The question in an answer written as {@code Q: ... A: ...}, and the subject a person's answer is filed under. */
final class Questions {

    static final String SUBJECT_PREFIX = "qa:";

    private Questions() {
    }

    /** What comes before {@code A:}, without a leading {@code Q:}; the whole text when there is no {@code A:}. */
    static String in(String text) {
        String stripped = text.strip();
        int answer = stripped.indexOf("A:");
        String question = answer > 0 ? stripped.substring(0, answer) : stripped;
        return question.replaceFirst("^\\s*Q:\\s*", "").strip();
    }

    /** {@code qa:} and the question, so wordings that differ only in case, spacing or end punctuation share it. */
    static String subjectOf(String text) {
        return SUBJECT_PREFIX + in(text).replaceAll("\\s+", " ").replaceAll("[\\s?.!]+$", "").toLowerCase(Locale.ROOT);
    }

    /** The question {@code proposition} answers: its subject when that is a question, otherwise from its text. */
    static String of(Proposition proposition) {
        String subject = proposition.subject();
        if (subject.startsWith(SUBJECT_PREFIX) && subject.length() > SUBJECT_PREFIX.length()) {
            return subject.substring(SUBJECT_PREFIX.length());
        }
        return in(proposition.text());
    }

    /** The question's words longer than two characters, lower-cased; the whole question when it has none. */
    static Set<String> wordsOf(Proposition proposition) {
        String lower = of(proposition).toLowerCase(Locale.ROOT);
        Set<String> words = new HashSet<>(Arrays.stream(lower.split("[^\\p{L}\\p{N}]+"))
                .filter(word -> word.length() > 2)
                .toList());
        return words.isEmpty() ? Set.of(lower) : words;
    }
}
