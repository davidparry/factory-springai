package com.davidparry.factory.domain.testing;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

/** Evidence for the decision model to distinguish intended TDD failures from existing defects. */
public record RedFailureReview(List<SpecRequirement> requirements, TestRun baseline, TestRun run,
        List<RedCheck.Expected> expected, List<RedTests.TestFile> files) {

    public List<String> preExistingFailures() {
        Set<String> failedBefore = this.baseline.outcomes().stream().filter(TestRun.Outcome::failed)
                .map(TestRun.Outcome::test).collect(Collectors.toSet());
        return this.run.outcomes().stream().filter(TestRun.Outcome::failed).map(TestRun.Outcome::test)
                .filter(failedBefore::contains).distinct().toList();
    }

    public String render() {
        StringBuilder text = new StringBuilder("Unit: ").append(this.run.summary())
                .append("\nBefore writing these tests: ").append(this.baseline.summary());
        text.append("\n\nFailing tests and observed evidence:\n");
        Set<String> cited = new TreeSet<>();
        for (TestRun.Outcome failure : this.run.outcomes()) {
            if (!failure.failed()) {
                continue;
            }
            Set<String> ids = new TreeSet<>();
            this.expected.stream().filter(test -> test.matches(failure)).forEach(test -> ids.addAll(test.requirementIds()));
            cited.addAll(ids);
            text.append("- ").append(failure.test()).append(" | baseline: ").append(before(failure))
                    .append(" | drafted requirement IDs: ").append(ids)
                    .append(" | observed: ").append(failure.type()).append(": ").append(failure.message());
            if (!failure.cause().isBlank()) {
                text.append(" | cause: ").append(failure.cause());
            }
            text.append('\n');
        }
        text.append("\nRequirements covered by those tests:\n");
        this.requirements.stream().filter(requirement -> requirement.repository().equals(this.run.repository())
                && cited.contains(requirement.id())).forEach(requirement -> text.append("- ")
                    .append(requirement.id()).append(": ").append(requirement.title()).append(" | ")
                    .append(requirement.criteria()).append('\n'));
        text.append("\nDrafted test sources:\n");
        this.files.forEach(file -> text.append("--- ").append(file.path()).append('\n').append(file.content()).append('\n'));
        return text.toString();
    }

    private String before(TestRun.Outcome failure) {
        return this.baseline.outcomes().stream().filter(outcome -> outcome.test().equals(failure.test()))
                .findFirst().map(TestRun.Outcome::outcome).orElse("not reported");
    }

    /** The model's semantic judgment does not replace the factory's test results. */
    public record Judgment(boolean allFailuresExpectedRed, @Nullable String explanation) {
    }
}
