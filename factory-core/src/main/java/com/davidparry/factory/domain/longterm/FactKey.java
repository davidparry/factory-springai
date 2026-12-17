package com.davidparry.factory.domain.longterm;

import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * What a statement is about: an entity, what is said of it, and the qualifiers that narrow where it
 * applies. Its {@link #subject()} is the canonical text a proposition is stored under: the entity,
 * then {@code :predicate} when there is one, then {@code [name=value;...]} with the qualifiers in
 * name order. Statements decide each other only under the same key, so a qualified statement, such
 * as an exception for one region, sits beside the unqualified rule instead of replacing it.
 *
 * <p>Every subject that names an entity first parses: the text before the first {@code :} is the
 * entity, the rest the predicate, and a closing {@code [...]} counts as qualifiers only when each of
 * its parts is a {@code name=value} pair. The subjects the factory writes, such as
 * {@code qa:<question>}, {@code spec:<repository>} and {@code requirements}, parse back to
 * themselves.
 *
 * @param predicate null when the subject has no {@code :}
 */
public record FactKey(String entity, String predicate, SortedMap<String, String> qualifiers) {

    private static final Pattern PART = Pattern.compile("[^\\[\\];=]+");

    public FactKey {
        if (entity == null || entity.isBlank() || entity.indexOf(':') >= 0) {
            throw new IllegalArgumentException("A fact key starts with an entity, without a colon, not '%s'"
                    .formatted(entity));
        }
        SortedMap<String, String> sorted = new TreeMap<>();
        if (qualifiers != null) {
            qualifiers.forEach((name, value) -> {
                if (name == null || value == null || !PART.matcher(name).matches()
                        || !PART.matcher(value).matches()) {
                    throw new IllegalArgumentException(
                            "A qualifier is a name and a value without brackets, semicolons or equals signs");
                }
                sorted.put(name, value);
            });
        }
        qualifiers = Collections.unmodifiableSortedMap(sorted);
    }

    public static FactKey of(String entity, String predicate) {
        return new FactKey(entity, predicate, null);
    }

    /** This key narrowed to where {@code name} is {@code value}. */
    public FactKey qualifiedBy(String name, String value) {
        SortedMap<String, String> narrowed = new TreeMap<>(this.qualifiers);
        narrowed.put(name, value);
        return new FactKey(this.entity, this.predicate, narrowed);
    }

    /** The key {@code subject} names; {@link #subject()} gives it back in canonical form. */
    public static FactKey parse(String subject) {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("A fact key is parsed from a subject");
        }
        String named = subject;
        SortedMap<String, String> qualifiers = new TreeMap<>();
        int open = subject.lastIndexOf('[');
        if (open > 0 && subject.endsWith("]")) {
            SortedMap<String, String> parsed = qualifiers(subject.substring(open + 1, subject.length() - 1));
            if (parsed != null) {
                qualifiers = parsed;
                named = subject.substring(0, open);
            }
        }
        int colon = named.indexOf(':');
        return colon < 0 ? new FactKey(named, null, qualifiers)
                : new FactKey(named.substring(0, colon), named.substring(colon + 1), qualifiers);
    }

    public String subject() {
        StringBuilder subject = new StringBuilder(this.entity);
        if (this.predicate != null) {
            subject.append(':').append(this.predicate);
        }
        if (!this.qualifiers.isEmpty()) {
            subject.append(this.qualifiers.entrySet().stream()
                    .map(qualifier -> qualifier.getKey() + "=" + qualifier.getValue())
                    .collect(Collectors.joining(";", "[", "]")));
        }
        return subject.toString();
    }

    /** The pairs in {@code text}, or null when any part of it is not a {@code name=value} pair. */
    private static SortedMap<String, String> qualifiers(String text) {
        SortedMap<String, String> pairs = new TreeMap<>();
        for (String part : text.split(";", -1)) {
            int equals = part.indexOf('=');
            if (equals < 0 || !PART.matcher(part.substring(0, equals)).matches()
                    || !PART.matcher(part.substring(equals + 1)).matches()) {
                return null;
            }
            pairs.put(part.substring(0, equals), part.substring(equals + 1));
        }
        return pairs;
    }

    @Override
    public String toString() {
        return subject();
    }
}
