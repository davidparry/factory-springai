package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;

/**
 * Structured output of the requirements catalog agent. Each criterion is one business requirement.
 * The catalog step writes them into the checkout's {@code requirements/requirements.json} when the
 * tools did not.
 */
public record CatalogDraft(List<Criterion> criteria) {

    public CatalogDraft {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
    }

    /** One line per criterion, {@code AC-1: ...}, in draft order. */
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        int number = 1;
        for (Criterion criterion : this.criteria) {
            String text = criterion.text() == null ? "" : criterion.text().strip();
            String id = criterion.id() == null || criterion.id().isBlank() ? "AC-" + number : criterion.id().strip();
            lines.add(id + ": " + text);
            number++;
        }
        return List.copyOf(lines);
    }

    /** One acceptance criterion as the catalog records it. */
    public record Criterion(String id, String text) {
    }
}
