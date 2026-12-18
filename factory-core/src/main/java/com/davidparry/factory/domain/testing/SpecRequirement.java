package com.davidparry.factory.domain.testing;

import java.util.List;

/**
 * A requirement this run wrote into a checkout's spec catalog, under the ask the catalog step recorded
 * or as one of the technical design's: the checkout, its id, its title and its acceptance criteria in
 * order. The scenarios cover each criterion, and the unit tests each requirement.
 */
public record SpecRequirement(String repository, String id, String title, List<String> criteria) {

    public SpecRequirement {
        repository = repository == null ? "" : repository;
        id = id == null ? "" : id;
        title = title == null ? "" : title;
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
    }
}
