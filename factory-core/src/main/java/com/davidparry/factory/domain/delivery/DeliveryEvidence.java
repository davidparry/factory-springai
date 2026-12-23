package com.davidparry.factory.domain.delivery;

import java.util.List;

import org.jspecify.annotations.Nullable;

/** The actual before/after content of the changed Java files and the checkout snapshot it left. */
public record DeliveryEvidence(String fingerprint, List<Change> changes) {

    public DeliveryEvidence {
        changes = List.copyOf(changes);
    }

    /** A file observed on disk, with no before image for a new file. */
    public record Change(String repository, String unit, String path, @Nullable String before, String after,
            List<String> requirementIds) {

        public Change {
            requirementIds = List.copyOf(requirementIds);
        }
    }
}
