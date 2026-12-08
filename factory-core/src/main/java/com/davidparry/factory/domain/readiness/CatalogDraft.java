package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;

/**
 * Structured output of the requirements catalog agent: the acceptance criteria it wrote into the
 * checkout's {@code requirements/requirements.json}.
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
