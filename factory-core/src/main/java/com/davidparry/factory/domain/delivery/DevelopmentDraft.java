package com.davidparry.factory.domain.delivery;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;

/**
 * The developer proposes Java source edits or explains one blocker. The journal's evidence is
 * attached by the factory after applying the proposal, never accepted from the model.
 */
public record DevelopmentDraft(List<Edit> edits, @Nullable Blocker blocker,
        @JsonProperty(required = false) @Nullable DeliveryEvidence evidence) {

    public DevelopmentDraft {
        edits = edits == null ? List.of() : List.copyOf(edits);
    }

    /** A complete replacement or new Java file and the requirements it implements. */
    public record Edit(String repository, String unit, String path, String content, List<String> requirementIds) {

        public Edit {
            requirementIds = requirementIds == null ? List.of() : List.copyOf(requirementIds);
        }
    }

    /** The artifact that blocks delivery, with a precise reference and the change it needs. */
    public record Blocker(Target target, String repository, String ref, String feedback) {
    }

    public enum Target {
        REQUIREMENT, SCENARIO, TEST
    }
}
