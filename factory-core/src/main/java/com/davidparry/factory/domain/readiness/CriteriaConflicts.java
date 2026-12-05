package com.davidparry.factory.domain.readiness;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds acceptance criteria that contradict each other in a form code can read, so a READY verdict
 * on them is not kept whatever the judge says. Three forms count, between two {@code AC-n:}
 * criteria:
 * <ul>
 * <li>one says it is contrary to the other: {@code AC-3: Contrary to AC-1, ...};</li>
 * <li>the same statement, word for word, with and without {@code not} or {@code never};</li>
 * <li>the same statement with one quantity changed in the same unit, such as {@code within 30 days}
 * and {@code within 14 days}.</li>
 * </ul>
 * Criteria written from one template that differ in two quantities or more are examples, not
 * contradictions. Contradictions only a reader sees, such as free shipping from 50 EUR beside a
 * fee on every order, are the judge's to find.
 */
final class CriteriaConflicts {

    private static final Pattern CRITERION = Pattern.compile("\\b(AC-\\d+)\\s*:\\s*");

    private static final Pattern PARAGRAPH_END = Pattern.compile("\\n\\s*\\n");

    private static final Pattern CONTRARY = Pattern.compile("(?i)^contrary to (AC-\\d+)\\b");

    /** A currency sign before a number, or a number before a unit. */
    private static final Pattern QUANTITY = Pattern.compile("(?i)(?:([$€£])\\s?(\\d[\\d,]*(?:\\.\\d+)?))"
            + "|(?:\\b(\\d[\\d,]*(?:\\.\\d+)?)\\s*(%|percent\\b|(?:business )?days?\\b|weeks?\\b|months?\\b"
            + "|years?\\b|hours?\\b|minutes?\\b|seconds?\\b|milliseconds?\\b|ms\\b|EUR\\b|USD\\b|GBP\\b|euros?\\b"
            + "|dollars?\\b|cents?\\b|KB\\b|MB\\b|GB\\b|TB\\b|characters?\\b|items?\\b|attempts?\\b|times\\b"
            + "|retry\\b|retries\\b|requests?\\b))");

    /** A quantity's place among a criterion's words; no word is spelt this way. */
    private static final String QUANTITY_MARK = "#";

    private static final Set<String> NEGATIONS = Set.of("not", "never");

    /** Dropped with the negation that follows them, so {@code do not ship} reads as the opposite of {@code ship}. */
    private static final Set<String> AUXILIARIES = Set.of("do", "does", "did");

    private static final Map<String, String> UNITS = Map.of("$", "usd", "€", "eur", "£", "gbp", "percent", "%",
            "euro", "eur", "euros", "eur", "dollar", "usd", "dollars", "usd", "ms", "millisecond", "retries", "retry");

    private CriteriaConflicts() {
    }

    /** The first two criteria, in the order they are written, that contradict each other. */
    static Optional<Conflict> first(String requirements) {
        List<Criterion> criteria = criteria(requirements);
        Map<String, Criterion> byId = new HashMap<>();
        for (Criterion criterion : criteria) {
            byId.putIfAbsent(criterion.id(), criterion);
        }
        for (int later = 0; later < criteria.size(); later++) {
            Criterion criterion = criteria.get(later);
            Matcher contrary = CONTRARY.matcher(criterion.text());
            if (contrary.find() && byId.containsKey(contrary.group(1).toUpperCase(Locale.ROOT))) {
                return Optional.of(new Conflict(contrary.group(1).toUpperCase(Locale.ROOT), criterion.id()));
            }
            for (Criterion earlier : criteria.subList(0, later)) {
                if (opposite(earlier, criterion) || oneQuantityApart(earlier, criterion)) {
                    return Optional.of(new Conflict(earlier.id(), criterion.id()));
                }
            }
        }
        return Optional.empty();
    }

    private static boolean opposite(Criterion a, Criterion b) {
        return a.negated() != b.negated() && !a.statement().isEmpty() && a.statement().equals(b.statement());
    }

    private static boolean oneQuantityApart(Criterion a, Criterion b) {
        if (!a.template().equals(b.template())) {
            return false;
        }
        int apart = 0;
        for (int k = 0; k < a.quantities().size(); k++) {
            Quantity x = a.quantities().get(k);
            Quantity y = b.quantities().get(k);
            if (!x.unit().equals(y.unit())) {
                return false;
            }
            if (x.value().compareTo(y.value()) != 0) {
                apart++;
            }
        }
        return apart == 1;
    }

    /** Each {@code AC-n:} and its text, which runs to the next criterion or the end of its paragraph. */
    private static List<Criterion> criteria(String requirements) {
        Matcher found = CRITERION.matcher(requirements);
        List<String> ids = new ArrayList<>();
        List<Integer> marks = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        while (found.find()) {
            ids.add(found.group(1));
            marks.add(found.start());
            starts.add(found.end());
        }
        List<Criterion> criteria = new ArrayList<>();
        for (int k = 0; k < ids.size(); k++) {
            int end = k + 1 < ids.size() ? marks.get(k + 1) : requirements.length();
            String text = requirements.substring(starts.get(k), end);
            Matcher paragraph = PARAGRAPH_END.matcher(text);
            if (paragraph.find()) {
                text = text.substring(0, paragraph.start());
            }
            criteria.add(Criterion.of(ids.get(k), text.strip()));
        }
        return criteria;
    }

    /** Two criteria that contradict each other, {@code first} written before {@code second}. */
    record Conflict(String first, String second) {

        /** What the verdict is missing until someone settles it. */
        String question() {
            return "which of " + this.first + " and " + this.second + " holds";
        }
    }

    private record Quantity(BigDecimal value, String unit) {

        static Quantity of(String number, String unit) {
            String spelt = unit.toLowerCase(Locale.ROOT);
            String normal = UNITS.getOrDefault(spelt, spelt.endsWith("s") ? spelt.substring(0, spelt.length() - 1)
                    : spelt);
            return new Quantity(new BigDecimal(number.replace(",", "")).stripTrailingZeros(), normal);
        }

        String spelt() {
            return this.value.toPlainString() + " " + this.unit;
        }
    }

    /**
     * One criterion: its words with each quantity as {@link #QUANTITY_MARK}, its quantities in
     * order, and the statement it makes, its words with the quantities spelt out and without its
     * negations, which {@code negated} counts.
     */
    private record Criterion(String id, String text, List<String> template, List<Quantity> quantities,
            List<String> statement, boolean negated) {

        static Criterion of(String id, String text) {
            List<String> template = new ArrayList<>();
            List<Quantity> quantities = new ArrayList<>();
            Matcher quantity = QUANTITY.matcher(text);
            int from = 0;
            while (quantity.find()) {
                template.addAll(words(text.substring(from, quantity.start())));
                template.add(QUANTITY_MARK);
                quantities.add(quantity.group(1) != null ? Quantity.of(quantity.group(2), quantity.group(1))
                        : Quantity.of(quantity.group(3), quantity.group(4)));
                from = quantity.end();
            }
            template.addAll(words(text.substring(from)));
            List<String> statement = new ArrayList<>();
            int negations = 0;
            int next = 0;
            for (String word : template) {
                if (word.equals(QUANTITY_MARK)) {
                    statement.add(quantities.get(next++).spelt());
                }
                else if (NEGATIONS.contains(word)) {
                    negations++;
                    if (!statement.isEmpty() && AUXILIARIES.contains(statement.getLast())) {
                        statement.removeLast();
                    }
                }
                else if (!word.equals("always")) {
                    statement.add(word);
                }
            }
            return new Criterion(id, text, template, quantities, statement, negations % 2 == 1);
        }

        private static List<String> words(String text) {
            String plain = text.toLowerCase(Locale.ROOT)
                    .replace('’', '\'')
                    .replace("cannot", "can not")
                    .replace("can't", "can not")
                    .replace("won't", "will not")
                    .replace("n't", " not");
            return Arrays.stream(plain.split("[^\\p{L}\\p{N}]+")).filter(word -> !word.isEmpty()).toList();
        }
    }
}
