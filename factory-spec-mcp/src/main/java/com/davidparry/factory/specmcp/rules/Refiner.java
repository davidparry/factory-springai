package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Words;

/**
 * Wording review of one requirement, a rung above validation: the validator decides whether the spec is
 * usable, the refiner says how well it is written. Every finding is deterministic, so rewording until there
 * are none converges.
 */
public final class Refiner {

    private static final int FLAGS = Pattern.UNICODE_CHARACTER_CLASS;

    private static final int IGNORE_CASE = FLAGS | Pattern.CASE_INSENSITIVE;

    private static final Pattern AMBIGUOUS = Pattern.compile(
            "\\b(should|could|might|handles?|properly|appropriately|quickly|easily|robust|user-friendly|etc)\\b",
            IGNORE_CASE);

    private static final Pattern WHEN = Pattern.compile("\\bwhen\\b", FLAGS);

    private static final Pattern EDGE_CASE = Pattern.compile(
            "\\b(empty|blank|invalid|negative|error|missing|null|nan|exceptions?|rejected|refused|fails?|failure)\\b",
            IGNORE_CASE);

    private static final Pattern THEN_WORD = Pattern.compile("\\bthen\\b", IGNORE_CASE);

    private static final Pattern NUMBER = Pattern.compile("[0-9]");

    /** A matched pair of delimiters; a single quote against a letter or digit is an apostrophe. */
    private static final Pattern QUOTED_LITERAL = Pattern
        .compile("(?:\"[^\"]*\")|(?:^|[^A-Za-z0-9])(?:'[^']*'|`[^`]*`)(?:[^A-Za-z0-9]|\\z)", FLAGS);

    private static final Pattern SENTINEL_OUTCOME = Pattern
        .compile("\\b(nan|null|nil|none|undefined|true|false|empty|blank|zero)\\b", IGNORE_CASE);

    private static final Pattern ERROR_OUTCOME = Pattern.compile(
            "\\b(errors?|exceptions?|invalid|rejected|refused|denied|fail(?:s|ed|ure)?|throws?|thrown|rais(?:es?|ed))\\b",
            IGNORE_CASE);

    private static final Pattern PREDICATE_OUTCOME = Pattern
        .compile("\\b(valid|accepted|allowed|permitted|matches|matched)\\b", IGNORE_CASE);

    private static final Pattern TYPED_ERROR = Pattern.compile("\\b[A-Z][A-Za-z]*(?:Exception|Error)\\b", FLAGS);

    private Refiner() {
    }

    /** Every finding on {@code requirement}'s wording, empty when it reads clean. */
    public static List<String> review(Requirement requirement) {
        List<String> findings = new ArrayList<>();
        reviewStory(requirement.story, findings);
        requirement.acceptanceCriteria.forEach(criterion -> reviewCriterion(criterion, findings));
        if (!requirement.acceptanceCriteria.isEmpty() && requirement.acceptanceCriteria.stream()
            .noneMatch(criterion -> EDGE_CASE.matcher(criterion).find() || criterion.contains("\"\""))) {
            findings.add("criteria: only happy paths - add at least one edge case (empty, invalid, or error input)");
        }
        return findings;
    }

    private static void reviewStory(String story, List<String> findings) {
        String lower = Words.lower(story);
        if (!lower.contains("as a")) {
            findings.add("story: missing the actor - start with 'As a ...' so we know who this is for");
        }
        if (!lower.contains("so that")) {
            findings.add("story: missing the why - finish with 'so that ...' so the value is explicit");
        }
        for (String word : ambiguousWords(lower)) {
            findings.add("story: '" + word + "' is ambiguous - describe the observable behavior instead");
        }
    }

    private static void reviewCriterion(String criterion, List<String> findings) {
        String lower = Words.lower(criterion);
        if (WHEN.matcher(lower).results().count() > 1) {
            findings.add("criterion \"" + criterion
                    + "\": covers more than one action - split it so each criterion has a single When");
        }
        int then = -1;
        Matcher matcher = THEN_WORD.matcher(criterion);
        while (matcher.find()) {
            then = matcher.start();
        }
        if (then >= 0 && !outcomeIsConcrete(criterion.substring(then))) {
            findings.add("criterion \"" + criterion
                    + "\": the outcome is not concrete - state the exact expected value after 'then'");
        }
        for (String word : ambiguousWords(lower)) {
            findings.add("criterion \"" + criterion + "\": '" + word + "' is ambiguous - state exactly what happens");
        }
    }

    private static boolean outcomeIsConcrete(String outcome) {
        return List.of(NUMBER, QUOTED_LITERAL, SENTINEL_OUTCOME, ERROR_OUTCOME, PREDICATE_OUTCOME, TYPED_ERROR)
            .stream()
            .anyMatch(pattern -> pattern.matcher(outcome).find());
    }

    private static Set<String> ambiguousWords(String lower) {
        Set<String> words = new LinkedHashSet<>();
        AMBIGUOUS.matcher(lower).results().forEach(match -> words.add(match.group(1)));
        return words;
    }
}
