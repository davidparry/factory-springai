package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;

/**
 * Structured output of the requirements catalog agent. Each criterion is one business requirement.
 * The catalog step has each checkout's spec server write them under the ask it recorded the request
 * as, unless the agent wrote under that ask itself. Each overlap is a behavior of the request that a
 * requirement already in the catalog states, or states with a different outcome. It is not written;
 * a person decides it.
 */
public record CatalogDraft(List<Criterion> criteria, List<Overlap> overlaps) {

    public CatalogDraft {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
        overlaps = overlaps == null ? List.of() : List.copyOf(overlaps);
    }

    /** A draft that repeats and contradicts nothing in the catalog. */
    public CatalogDraft(List<Criterion> criteria) {
        this(criteria, List.of());
    }

    /** One line per criterion, {@code AC-1: ...}, in draft order. */
    public List<String> lines() {
        List<String> ids = ids();
        List<String> lines = new ArrayList<>();
        for (int index = 0; index < ids.size(); index++) {
            String text = this.criteria.get(index).text();
            lines.add(ids.get(index) + ": " + (text == null ? "" : text.strip()));
        }
        return List.copyOf(lines);
    }

    /**
     * The id each criterion is posted under, in draft order: the one it names, or {@code AC-n} by
     * its position when it names none.
     */
    public List<String> ids() {
        List<String> ids = new ArrayList<>();
        int number = 1;
        for (Criterion criterion : this.criteria) {
            ids.add(criterion.numbered() ? "AC-" + number : criterion.id().strip());
            number++;
        }
        return List.copyOf(ids);
    }

    /** One acceptance criterion as the catalog records it. */
    public record Criterion(String id, String text) {

        /** Whether this criterion names no id, so its position numbers it. */
        public boolean numbered() {
            return this.id == null || this.id.isBlank();
        }
    }

    /**
     * A behavior of the request that collides with a requirement already in the catalog: that
     * requirement's id, whether the request repeats or contradicts it, what the request says, and
     * the requirement's title and file as the catalog holds them.
     */
    public record Overlap(String requirement, Kind kind, String request, String title, String file) {
    }

    /** A duplicate states what the requirement already states; a conflict gives another outcome for the same situation. */
    public enum Kind {
        DUPLICATE, CONFLICT
    }
}
