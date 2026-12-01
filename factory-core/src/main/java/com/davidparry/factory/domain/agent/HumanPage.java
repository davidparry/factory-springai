package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

/**
 * What a request shows and accepts: the page, the outcomes it offers, the JSON Schema an answer must
 * match, and the form hints for the page's fields.
 *
 * @param markdown the page as the pack wrote it, or the default for its side
 * @param template the page compiled to render HTML with each value inserted as escaped text
 * @param schema the answer's draft 2020-12 JSON Schema, with a required {@code outcome}
 * @param ui the form hints as an RJSF uiSchema
 */
public record HumanPage(String markdown, PageTemplate template, List<HumanOutcome> outcomes, String schema,
        String ui) {

    public HumanPage {
        Objects.requireNonNull(markdown, "markdown");
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(ui, "ui");
        outcomes = List.copyOf(outcomes);
        if (outcomes.isEmpty()) {
            throw new IllegalArgumentException("A request page offers at least one outcome");
        }
    }

    /** Renders a page as HTML. Values from the board go in as escaped text, never as markup. */
    @FunctionalInterface
    public interface PageTemplate {

        String render(PageValues values);
    }
}
