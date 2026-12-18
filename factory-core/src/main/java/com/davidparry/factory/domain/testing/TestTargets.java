package com.davidparry.factory.domain.testing;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** How the testing guards find a unit the factory tests and the requirements its checkout covers. */
final class TestTargets {

    private TestTargets() {
    }

    /** The unit {@code unit} of {@code repository}, when the factory sets up and runs its tests. */
    static Optional<ProjectFacts.Target> testable(ProjectFacts facts, String repository, String unit) {
        return facts.target(repository, unit).filter(found -> found.unit().testable());
    }

    /** The requirements written in a checkout with a unit the factory tests, which the tests have to cover. */
    static List<SpecRequirement> tested(ProjectFacts facts, List<SpecRequirement> requirements) {
        Set<String> repositories = facts.testable().stream().map(ProjectFacts.Target::repository)
            .collect(Collectors.toSet());
        return requirements.stream().filter(requirement -> repositories.contains(requirement.repository())).toList();
    }

    /** The requirement {@code id} written in {@code repository}. */
    static Optional<SpecRequirement> find(List<SpecRequirement> requirements, String repository, String id) {
        return requirements.stream()
            .filter(requirement -> requirement.repository().equals(repository) && requirement.id().equals(id))
            .findFirst();
    }

    /** The ids written in {@code repository}, for a message that asks for one of them. */
    static String ids(List<SpecRequirement> requirements, String repository) {
        List<String> ids = requirements.stream().filter(requirement -> requirement.repository().equals(repository))
            .map(SpecRequirement::id).toList();
        return ids.isEmpty() ? "none" : String.join(", ", ids);
    }
}
