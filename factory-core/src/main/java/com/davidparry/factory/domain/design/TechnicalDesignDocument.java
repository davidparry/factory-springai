package com.davidparry.factory.domain.design;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The technical design written down so it can be read beside the requirements. It is produced only
 * when a change adds behavior the survey does not already contain, and every section is headed by
 * the requirement id that change cites, followed by the Given/When/Then scenario for that id.
 */
public record TechnicalDesignDocument(String text, List<String> requirementIds) {

    /** The file name, under the application's {@code design} directory. */
    public static final String FILE = "design/technical-design.md";

    public TechnicalDesignDocument {
        text = text == null ? "" : text;
        requirementIds = requirementIds == null ? List.of() : List.copyOf(requirementIds);
    }

    /**
     * The document for {@code design}, or empty when every change updates behavior the survey
     * already contains.
     */
    public static Optional<TechnicalDesignDocument> of(TechnicalDesign design) {
        if (design.changes().stream().noneMatch(TechnicalDesign.Change::addition)) {
            return Optional.empty();
        }
        StringBuilder text = new StringBuilder();
        text.append("# Technical design\n\n");
        text.append(design.applicationName()).append(". ").append(design.language()).append(". ")
                .append(design.build()).append(".\n");
        List<String> ids = new ArrayList<>();
        for (TechnicalDesign.Change change : design.changes()) {
            if (!ids.contains(change.requirementId())) {
                ids.add(change.requirementId());
            }
            text.append("\n## ").append(change.requirementId()).append("\n\n");
            text.append(change.id()).append(change.addition() ? " adds: " : " updates: ")
                    .append(change.summary()).append(".\n");
            for (TechnicalDesign.Scenario scenario : design.scenarios()) {
                if (scenario.requirementId().equals(change.requirementId())) {
                    text.append("\nGiven ").append(scenario.given()).append('\n');
                    text.append("When ").append(scenario.when()).append('\n');
                    text.append("Then ").append(scenario.then()).append('\n');
                }
            }
        }
        return Optional.of(new TechnicalDesignDocument(text.toString(), List.copyOf(ids)));
    }
}
