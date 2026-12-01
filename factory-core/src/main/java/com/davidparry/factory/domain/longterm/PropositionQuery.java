package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * A scoped read of long-term memory, after DICE's {@code PropositionQuery}. There is no query
 * without a context: build one with {@link #forContext(ContextId)}, then narrow it. Code that hands
 * a query to a model builds the scope first and lets the model only {@link #narrowedBy narrow} it.
 *
 * @param text words a proposition must contain at least one of, or {@code null} for no text filter;
 *        propositions containing more of them rank first
 */
public record PropositionQuery(ContextId contextId, Set<KnowledgeType> types, Set<PropositionStatus> statuses,
        int minLevel, int maxLevel, double minEffectiveConfidence, double minImportance, String text, Order orderBy,
        int limit) {

    public static final int DEFAULT_LIMIT = 20;

    public enum Order {
        EFFECTIVE_CONFIDENCE, IMPORTANCE, RECENCY
    }

    public PropositionQuery {
        Objects.requireNonNull(contextId, "a query is always scoped to a context");
        types = types == null || types.isEmpty() ? EnumSet.allOf(KnowledgeType.class) : EnumSet.copyOf(types);
        statuses = statuses == null || statuses.isEmpty() ? EnumSet.of(PropositionStatus.ACTIVE)
                : EnumSet.copyOf(statuses);
        types = Set.copyOf(types);
        statuses = Set.copyOf(statuses);
        if (minLevel < 0 || maxLevel < minLevel) {
            throw new IllegalArgumentException("A query needs 0 <= minLevel <= maxLevel");
        }
        text = text == null || text.isBlank() ? null : text.strip();
        Objects.requireNonNull(orderBy, "orderBy");
        if (limit < 1) {
            throw new IllegalArgumentException("A query returns at least one proposition");
        }
    }

    /** Active propositions of every type in the context, most confident first. */
    public static PropositionQuery forContext(ContextId contextId) {
        return new PropositionQuery(contextId, null, null, 0, Integer.MAX_VALUE, 0, 0, null,
                Order.EFFECTIVE_CONFIDENCE, DEFAULT_LIMIT);
    }

    public PropositionQuery withTypes(Set<KnowledgeType> types) {
        return new PropositionQuery(this.contextId, types, this.statuses, this.minLevel, this.maxLevel,
                this.minEffectiveConfidence, this.minImportance, this.text, this.orderBy, this.limit);
    }

    public PropositionQuery withStatuses(Set<PropositionStatus> statuses) {
        return new PropositionQuery(this.contextId, this.types, statuses, this.minLevel, this.maxLevel,
                this.minEffectiveConfidence, this.minImportance, this.text, this.orderBy, this.limit);
    }

    public PropositionQuery withLevels(int minLevel, int maxLevel) {
        return new PropositionQuery(this.contextId, this.types, this.statuses, minLevel, maxLevel,
                this.minEffectiveConfidence, this.minImportance, this.text, this.orderBy, this.limit);
    }

    public PropositionQuery withMinEffectiveConfidence(double minimum) {
        return new PropositionQuery(this.contextId, this.types, this.statuses, this.minLevel, this.maxLevel, minimum,
                this.minImportance, this.text, this.orderBy, this.limit);
    }

    public PropositionQuery withMinImportance(double minimum) {
        return new PropositionQuery(this.contextId, this.types, this.statuses, this.minLevel, this.maxLevel,
                this.minEffectiveConfidence, minimum, this.text, this.orderBy, this.limit);
    }

    public PropositionQuery withText(String text) {
        return new PropositionQuery(this.contextId, this.types, this.statuses, this.minLevel, this.maxLevel,
                this.minEffectiveConfidence, this.minImportance, text, this.orderBy, this.limit);
    }

    public PropositionQuery orderedBy(Order order) {
        return new PropositionQuery(this.contextId, this.types, this.statuses, this.minLevel, this.maxLevel,
                this.minEffectiveConfidence, this.minImportance, this.text, order, this.limit);
    }

    public PropositionQuery withLimit(int limit) {
        return new PropositionQuery(this.contextId, this.types, this.statuses, this.minLevel, this.maxLevel,
                this.minEffectiveConfidence, this.minImportance, this.text, this.orderBy, limit);
    }

    /**
     * This query further restricted by {@code narrower}: the context stays this one, types and
     * statuses are intersected, floors and the limit take the stricter value. The text and order
     * come from {@code narrower}. Nothing {@code narrower} says can widen the scope.
     */
    public PropositionQuery narrowedBy(PropositionQuery narrower) {
        Set<KnowledgeType> types = EnumSet.copyOf(this.types);
        types.retainAll(narrower.types());
        Set<PropositionStatus> statuses = EnumSet.copyOf(this.statuses);
        statuses.retainAll(narrower.statuses());
        if (types.isEmpty() || statuses.isEmpty()) {
            throw new IllegalArgumentException("The narrowed query would match nothing");
        }
        return new PropositionQuery(this.contextId, types, statuses, Math.max(this.minLevel, narrower.minLevel()),
                Math.min(this.maxLevel, narrower.maxLevel()),
                Math.max(this.minEffectiveConfidence, narrower.minEffectiveConfidence()),
                Math.max(this.minImportance, narrower.minImportance()), narrower.text(), narrower.orderBy(),
                Math.min(this.limit, narrower.limit()));
    }

    public boolean matches(Proposition proposition, Instant now) {
        return proposition.context().equals(this.contextId) && this.types.contains(proposition.type())
                && this.statuses.contains(proposition.status()) && proposition.level() >= this.minLevel
                && proposition.level() <= this.maxLevel
                && proposition.effectiveConfidence(now) >= this.minEffectiveConfidence
                && proposition.importance() >= this.minImportance && (this.text == null || hits(proposition) > 0);
    }

    /** How many of the query's words the proposition contains. */
    public int hits(Proposition proposition) {
        if (this.text == null) {
            return 0;
        }
        String haystack = proposition.text().toLowerCase(Locale.ROOT);
        return (int) words().stream().filter(haystack::contains).count();
    }

    /** Matching propositions in this query's order, most text hits first, at most {@link #limit()}. */
    public List<Proposition> select(List<Proposition> propositions, Instant now) {
        Comparator<Proposition> order = switch (this.orderBy) {
            case EFFECTIVE_CONFIDENCE -> Comparator.comparingDouble(p -> -p.effectiveConfidence(now));
            case IMPORTANCE -> Comparator.<Proposition>comparingDouble(p -> -p.importance())
                    .thenComparingDouble(p -> -p.effectiveConfidence(now));
            case RECENCY -> Comparator.comparing(Proposition::revised, Comparator.reverseOrder());
        };
        return propositions.stream()
                .filter(proposition -> matches(proposition, now))
                .sorted(Comparator.<Proposition>comparingInt(p -> -hits(p)).thenComparing(order)
                        .thenComparing(Proposition::id))
                .limit(this.limit)
                .toList();
    }

    /** Words longer than two letters; a text with none, such as {@code db}, is looked for whole. */
    private List<String> words() {
        String lower = this.text.toLowerCase(Locale.ROOT);
        List<String> words = Arrays.stream(lower.split("[^\\p{L}\\p{N}]+"))
                .filter(word -> word.length() > 2)
                .distinct()
                .toList();
        return words.isEmpty() ? List.of(lower) : words;
    }
}
